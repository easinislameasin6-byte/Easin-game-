package com.example.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "game_saves")
data class GameSaveEntity(
    @PrimaryKey val id: Int = 1,
    val payloadJson: String,
    val updatedAtMillis: Long = System.currentTimeMillis()
)
