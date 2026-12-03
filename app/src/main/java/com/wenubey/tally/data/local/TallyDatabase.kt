package com.wenubey.tally.data.local

import androidx.room.Database
import androidx.room.RoomDatabase

@Database(
    entities = [GameEntity::class, PlayerEntity::class, ScoreEntryEntity::class],
    version = 1,
    exportSchema = true,
)
abstract class TallyDatabase : RoomDatabase() {
    abstract fun gameDao(): GameDao
}
