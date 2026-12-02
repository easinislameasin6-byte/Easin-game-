package com.example.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface GameSaveDao {
    @Query("SELECT * FROM game_saves WHERE id = 1")
    fun observeSave(): Flow<GameSaveEntity?>

    @Query("SELECT * FROM game_saves WHERE id = 1")
    suspend fun getSave(): GameSaveEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertSave(save: GameSaveEntity)

    @Query("DELETE FROM game_saves")
    suspend fun clearSaves()
}
