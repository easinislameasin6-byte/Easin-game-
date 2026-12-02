package com.example.cloud

import android.content.Context
import androidx.annotation.Keep
import com.example.data.GameSnapshot
import com.example.mapEditor.MapEditorEngine
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.tasks.await

@Keep
@IgnoreExtraProperties
data class CloudTownSaveDto(
    @DocumentId val id: String = "",
    val userId: String = "",
    val payloadJson: String = "",
    val cash: Long = 0L,
    val day: Int = 1,
    val population: Int = 0,
    val structuresCount: Int = 0,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

sealed interface CloudSaveUiState {
    data object Idle : CloudSaveUiState
    data class Synced(val snapshot: GameSnapshot?) : CloudSaveUiState
    data class Error(val messageBn: String) : CloudSaveUiState
}

class CloudSaveRepository(private val context: Context) {
    private val db by lazy { firestoreInstance(context) }
    private val auth: FirebaseAuth = FirebaseAuth.getInstance()
    private val moshi: Moshi = Moshi.Builder()
        .addLast(KotlinJsonAdapterFactory())
        .build()
    private val adapter = moshi.adapter(GameSnapshot::class.java)

    private fun requireUid(): String =
        auth.currentUser?.uid ?: throw IllegalStateException("ব্যবহারকারী লগইন করা নেই।")

    private fun primarySavePath(uid: String) = "users/$uid/town_saves/primary"

    suspend fun loadCloudSnapshot(uid: String): Result<GameSnapshot?> {
        val path = primarySavePath(uid)
        return try {
            val snap = db.collection("users")
                .document(uid)
                .collection("town_saves")
                .document("primary")
                .get()
                .await()
            if (!snap.exists()) {
                Result.success(null)
            } else {
                val dto = snap.toObject(
                    CloudTownSaveDto::class.java,
                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                )
                val json = dto?.payloadJson
                if (json.isNullOrBlank()) {
                    Result.success(null)
                } else {
                    val parsed = runCatching { adapter.fromJson(json) }.getOrNull()
                    val migrated = parsed?.let {
                        it.copy(mapState = MapEditorEngine.migrateOldSaveIfMissingCivic(it.mapState))
                    }
                    Result.success(migrated)
                }
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.GET, path)
            Result.failure(e)
        }
    }

    suspend fun saveCloudSnapshot(
        uid: String,
        snapshot: GameSnapshot,
        population: Int
    ): Result<Unit> {
        val path = primarySavePath(uid)
        return try {
            val currentUid = requireUid()
            if (currentUid != uid) {
                return Result.failure(IllegalStateException("অ্যাকাউন্ট পরিবর্তিত হয়েছে।"))
            }
            val payloadJson = adapter.toJson(snapshot)
            if (payloadJson.length !in 2..500000) {
                return Result.failure(IllegalArgumentException("ডেটার আকার সীমার বাইরে।"))
            }
            val cash = snapshot.portfolio.cash.toLong().coerceIn(0L, 1_000_000_000L)
            val day = snapshot.portfolio.day.coerceIn(1, 1_000_000)
            val pop = population.coerceIn(0, 1000)
            val structuresCount = snapshot.mapState.structures.size.coerceIn(0, 1000)

            val docRef = db.collection("users")
                .document(uid)
                .collection("town_saves")
                .document("primary")

            val existingSnap = docRef.get().await()
            if (!existingSnap.exists()) {
                val createMap = mapOf(
                    "userId" to uid,
                    "payloadJson" to payloadJson,
                    "cash" to cash,
                    "day" to day,
                    "population" to pop,
                    "structuresCount" to structuresCount,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                docRef.set(createMap).await()
            } else {
                val updateMap = mapOf(
                    "payloadJson" to payloadJson,
                    "cash" to cash,
                    "day" to day,
                    "population" to pop,
                    "structuresCount" to structuresCount,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                docRef.update(updateMap).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    fun observeTownSaves(uid: String): Flow<CloudSaveUiState> = callbackFlow {
        val path = "users/$uid/town_saves"
        val registration = db.collection("users")
            .document(uid)
            .collection("town_saves")
            .addSnapshotListener { snap, error ->
                if (error != null) {
                    handleFirestoreError(error, OperationType.LIST, path)
                    trySend(CloudSaveUiState.Error(error.localizedMessage ?: "ক্লাউড সিঙ্ক ব্যর্থ"))
                    return@addSnapshotListener
                }
                val primary = snap?.documents?.firstOrNull { it.id == "primary" }
                val dto = primary?.toObject(
                    CloudTownSaveDto::class.java,
                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                )
                val parsed = dto?.payloadJson?.takeIf { it.isNotBlank() }?.let { json ->
                    runCatching { adapter.fromJson(json) }.getOrNull()?.let {
                        it.copy(mapState = MapEditorEngine.migrateOldSaveIfMissingCivic(it.mapState))
                    }
                }
                trySend(CloudSaveUiState.Synced(parsed))
            }
        awaitClose { registration.remove() }
    }.catch { error ->
        val firestoreErr = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (error is CancellationException && firestoreErr == null) throw error
        handleFirestoreError(firestoreErr ?: error, OperationType.LIST, "users/$uid/town_saves")
        emit(CloudSaveUiState.Error(firestoreErr?.localizedMessage ?: error.localizedMessage ?: "সিঙ্ক ত্রুটি"))
    }
}
