package com.anandgaur.lensiq.data.local

import androidx.room.Database
import androidx.room.RoomDatabase

@Database(entities = [PhotoEntity::class], version = 1, exportSchema = false)
abstract class LensIQDatabase : RoomDatabase() {
    abstract fun photoDao(): PhotoDao
}
