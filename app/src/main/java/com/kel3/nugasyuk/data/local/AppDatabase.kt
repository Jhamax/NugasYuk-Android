package com.kel3.nugasyuk.data.local

import androidx.room.Database
import androidx.room.RoomDatabase
import com.kel3.nugasyuk.data.local.dao.ProduktifDao
import com.kel3.nugasyuk.data.local.dao.UserDao
import com.kel3.nugasyuk.data.local.entity.CatatanEntity
import com.kel3.nugasyuk.data.local.entity.KelasEntity
import com.kel3.nugasyuk.data.local.entity.TugasEntity
import com.kel3.nugasyuk.data.local.entity.UserEntity

@Database(
    entities = [UserEntity::class, KelasEntity::class, TugasEntity::class, CatatanEntity::class],
    version = 3,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun userDao(): UserDao
    abstract fun produktifDao(): ProduktifDao
}