package app.project.nugaskuy.data.local

import androidx.room.Database
import androidx.room.RoomDatabase
import app.project.nugaskuy.data.local.dao.ProduktifDao
import app.project.nugaskuy.data.local.dao.UserDao
import app.project.nugaskuy.data.local.entity.AgendaEntity
import app.project.nugaskuy.data.local.entity.CatatanEntity
import app.project.nugaskuy.data.local.entity.FocusSessionEntity
import app.project.nugaskuy.data.local.entity.KelasEntity
import app.project.nugaskuy.data.local.entity.NotifikasiEntity
import app.project.nugaskuy.data.local.entity.TugasEntity
import app.project.nugaskuy.data.local.entity.UserEntity

@Database(
    entities = [
        UserEntity::class,
        KelasEntity::class,
        TugasEntity::class,
        CatatanEntity::class,
        FocusSessionEntity::class,
        NotifikasiEntity::class,
        AgendaEntity::class
    ],
    version = 11,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun userDao(): UserDao
    abstract fun produktifDao(): ProduktifDao
}