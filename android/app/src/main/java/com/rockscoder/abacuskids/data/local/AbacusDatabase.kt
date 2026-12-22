package com.rockscoder.abacuskids.data.local

import androidx.room.Database
import androidx.room.RoomDatabase

@Database(entities = [ChildProfileEntity::class], version = 1, exportSchema = true)
abstract class AbacusDatabase : RoomDatabase() {
    abstract fun childProfileDao(): ChildProfileDao
}
