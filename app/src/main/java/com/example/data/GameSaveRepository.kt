package com.example.data

import com.example.businessSystem.BusinessPortfolio
import com.example.mapEditor.MapEditorEngine
import com.example.mapEditor.WorldMapState
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

data class GameSnapshot(
    val portfolio: BusinessPortfolio = BusinessPortfolio(),
    val mapState: WorldMapState = MapEditorEngine.createDefaultWorldMap(),
    val yasinX: Float = 3.5f,
    val yasinY: Float = 3.2f
)

class GameSaveRepository(private val dao: GameSaveDao) {
    private val moshi: Moshi = Moshi.Builder()
        .addLast(KotlinJsonAdapterFactory())
        .build()
    private val adapter = moshi.adapter(GameSnapshot::class.java)

    val savedSnapshotFlow: Flow<GameSnapshot?> = dao.observeSave().map { entity ->
        entity?.let { runCatching { adapter.fromJson(it.payloadJson) }.getOrNull() }
    }

    suspend fun loadSnapshot(): GameSnapshot {
        val entity = dao.getSave() ?: return GameSnapshot()
        val loaded = runCatching { adapter.fromJson(entity.payloadJson) }.getOrNull() ?: return GameSnapshot()
        return loaded.copy(mapState = MapEditorEngine.migrateOldSaveIfMissingCivic(loaded.mapState))
    }

    suspend fun saveSnapshot(snapshot: GameSnapshot) {
        val json = adapter.toJson(snapshot)
        dao.upsertSave(GameSaveEntity(id = 1, payloadJson = json, updatedAtMillis = System.currentTimeMillis()))
    }

    suspend fun resetGame(): GameSnapshot {
        dao.clearSaves()
        val fresh = GameSnapshot()
        saveSnapshot(fresh)
        return fresh
    }
}
