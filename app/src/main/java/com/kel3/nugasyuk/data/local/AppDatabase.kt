package com.kel3.nugasyuk.data.local

import androidx.room.Database
import androidx.room.RoomDatabase
import com.kel3.nugasyuk.data.local.dao.UserDao
import com.kel3.nugasyuk.data.local.entity.UserEntity

@Database(
    entities = [UserEntity::class],
    version = 1,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun userDao(): UserDao
}