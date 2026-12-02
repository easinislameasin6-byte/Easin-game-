package com.example.cloud

import android.app.Activity
import android.content.Context
import androidx.credentials.ClearCredentialStateRequest
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.credentials.exceptions.GetCredentialException
import androidx.credentials.exceptions.NoCredentialException
import com.example.R
import com.google.android.libraries.identity.googleid.GetGoogleIdOption
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.GoogleAuthProvider
import com.google.firebase.firestore.FieldValue
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext

sealed interface AuthResult {
    data class Success(val user: FirebaseUser) : AuthResult
    data object NoSavedCredential : AuthResult
    data object Cancelled : AuthResult
    data class Failure(val messageBn: String) : AuthResult
}

class AuthRepository(private val context: Context) {
    private val auth: FirebaseAuth = FirebaseAuth.getInstance()
    private val db by lazy { firestoreInstance(context) }

    fun observeAuthState(): Flow<FirebaseUser?> = callbackFlow {
        val listener = FirebaseAuth.AuthStateListener { firebaseAuth ->
            trySend(firebaseAuth.currentUser)
        }
        auth.addAuthStateListener(listener)
        trySend(auth.currentUser)
        awaitClose { auth.removeAuthStateListener(listener) }
    }

    fun currentUser(): FirebaseUser? = auth.currentUser

    /**
     * Silent auto sign-in at app startup using authorized Google accounts (separate request).
     */
    suspend fun attemptAutoSignIn(activity: Activity): AuthResult {
        auth.currentUser?.let { existing ->
            syncUserProfile(existing)
            return AuthResult.Success(existing)
        }
        val serverClientId = context.getString(R.string.default_web_client_id)
        val credentialManager = CredentialManager.create(activity)
        val googleIdOption = GetGoogleIdOption.Builder()
            .setFilterByAuthorizedAccounts(true)
            .setServerClientId(serverClientId)
            .setAutoSelectEnabled(true)
            .build()
        val request = GetCredentialRequest.Builder()
            .addCredentialOption(googleIdOption)
            .build()

        return try {
            val result = credentialManager.getCredential(activity, request)
            handleCredential(result.credential)
        } catch (e: CancellationException) {
            throw e
        } catch (_: NoCredentialException) {
            AuthResult.NoSavedCredential
        } catch (_: GetCredentialCancellationException) {
            AuthResult.Cancelled
        } catch (_: GetCredentialException) {
            AuthResult.NoSavedCredential
        }
    }

    /**
     * Interactive Google Sign-In picker allowing the user to pick ANY Google account on device.
     */
    suspend fun signInWithGoogle(activity: Activity): AuthResult {
        val serverClientId = context.getString(R.string.default_web_client_id)
        val credentialManager = CredentialManager.create(activity)
        val signInOption = GetSignInWithGoogleOption.Builder(serverClientId)
            .build()
        val request = GetCredentialRequest.Builder()
            .addCredentialOption(signInOption)
            .build()

        return try {
            val result = credentialManager.getCredential(activity, request)
            handleCredential(result.credential)
        } catch (e: CancellationException) {
            throw e
        } catch (_: GetCredentialCancellationException) {
            android.util.Log.w("AuthRepository", "Interactive Google Sign-In was cancelled by user or credential configuration.")
            AuthResult.Cancelled
        } catch (_: NoCredentialException) {
            AuthResult.Failure("এই ডিভাইসে কোনো গুগল অ্যাকাউন্ট পাওয়া যায়নি। ডিভাইসে একটি গুগল অ্যাকাউন্ট যোগ করুন।")
        } catch (e: GetCredentialException) {
            AuthResult.Failure("গুগল লগইন সম্পন্ন করা যায়নি: ${e.localizedMessage ?: "আবার চেষ্টা করুন"}")
        } catch (e: Exception) {
            AuthResult.Failure("লগইনে সমস্যা হয়েছে: ${e.localizedMessage ?: "আবার চেষ্টা করুন"}")
        }
    }

    private suspend fun handleCredential(credential: androidx.credentials.Credential): AuthResult {
        if (credential !is CustomCredential ||
            credential.type != GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL
        ) {
            return AuthResult.Failure("সঠিক গুগল পরিচয়পত্র পাওয়া যায়নি।")
        }
        return try {
            val googleCred = GoogleIdTokenCredential.createFrom(credential.data)
            val firebaseCredential = GoogleAuthProvider.getCredential(googleCred.idToken, null)
            val authResult = auth.signInWithCredential(firebaseCredential).await()
            val user = authResult.user ?: return AuthResult.Failure("ব্যবহারকারীর তথ্য লোড করা যায়নি।")
            syncUserProfile(user)
            AuthResult.Success(user)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            AuthResult.Failure("Firebase লগইন ব্যর্থ হয়েছে: ${e.localizedMessage ?: "আবার চেষ্টা করুন"}")
        }
    }

    private suspend fun syncUserProfile(user: FirebaseUser) {
        val path = "users/${user.uid}"
        val docRef = db.collection("users").document(user.uid)
        val displayName = (user.displayName?.takeIf { it.isNotBlank() }
            ?: user.email?.substringBefore("@")
            ?: "ইয়াসিনের খেলোয়াড়").take(80)
        val email = (user.email ?: "").take(120)
        try {
            val snapshot = docRef.get().await()
            if (!snapshot.exists()) {
                val createMap = mapOf(
                    "uid" to user.uid,
                    "displayName" to displayName,
                    "email" to email,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                docRef.set(createMap).await()
            } else {
                val updateMap = mapOf(
                    "displayName" to displayName,
                    "email" to email,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                docRef.update(updateMap).await()
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
        }
    }

    suspend fun signOut() {
        withContext(NonCancellable) {
            runCatching {
                CredentialManager.create(context).clearCredentialState(ClearCredentialStateRequest())
            }
            auth.signOut()
        }
    }
}
