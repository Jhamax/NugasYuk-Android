package com.kel3.nugasyuk.data.local

import androidx.room.Database
import androidx.room.RoomDatabase
import com.kel3.nugasyuk.data.local.dao.ProduktifDao
import com.kel3.nugasyuk.data.local.dao.UserDao
import com.kel3.nugasyuk.data.local.entity.CatatanEntity
import com.kel3.nugasyuk.data.local.entity.FocusSessionEntity
import com.kel3.nugasyuk.data.local.entity.KelasEntity
import com.kel3.nugasyuk.data.local.entity.NotifikasiEntity
import com.kel3.nugasyuk.data.local.entity.TugasEntity
import com.kel3.nugasyuk.data.local.entity.UserEntity

@Database(
    entities = [
        UserEntity::class,
        KelasEntity::class,
        TugasEntity::class,
        CatatanEntity::class,
        FocusSessionEntity::class,
        NotifikasiEntity::class
    ],
    version = 6,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun userDao(): UserDao
    abstract fun produktifDao(): ProduktifDao
}