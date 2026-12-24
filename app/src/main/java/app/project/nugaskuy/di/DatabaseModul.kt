package app.project.nugaskuy.di

import android.content.Context
import androidx.room.Room
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import app.project.nugaskuy.data.local.AppDatabase
import app.project.nugaskuy.data.local.dao.ProduktifDao
import app.project.nugaskuy.data.local.dao.UserDao
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

private val MIGRATION_6_7 = object : Migration(6, 7) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE tugas ADD COLUMN pdfUri TEXT")
        db.execSQL("ALTER TABLE tugas ADD COLUMN pdfName TEXT")
        db.execSQL("ALTER TABLE tugas ADD COLUMN driveUrl TEXT")
    }
}

private val MIGRATION_7_8 = object : Migration(7, 8) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE kelas ADD COLUMN jadwalHari INTEGER")
        db.execSQL("ALTER TABLE kelas ADD COLUMN jadwalJamMulai TEXT")
        db.execSQL("ALTER TABLE kelas ADD COLUMN jadwalJamSelesai TEXT")
        db.execSQL("ALTER TABLE kelas ADD COLUMN ruangan TEXT")
        db.execSQL("ALTER TABLE kelas ADD COLUMN reminderKelasAktif INTEGER NOT NULL DEFAULT 0")
    }
}

private val MIGRATION_8_9 = object : Migration(8, 9) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE tugas ADD COLUMN imageUri TEXT")
    }
}

private val MIGRATION_9_10 = object : Migration(9, 10) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS `agenda` (
                `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                `userId` INTEGER NOT NULL,
                `judul` TEXT NOT NULL,
                `kategori` TEXT NOT NULL,
                `tanggalTimestamp` INTEGER NOT NULL,
                `catatan` TEXT NOT NULL,
                `isSelesai` INTEGER NOT NULL,
                `isRutinan` INTEGER NOT NULL,
                `hariRutinan` TEXT NOT NULL
            )
            """.trimIndent()
        )
    }
}

private val MIGRATION_10_11 = object : Migration(10, 11) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE agenda ADD COLUMN isRutinan INTEGER NOT NULL DEFAULT 0")
        db.execSQL("ALTER TABLE agenda ADD COLUMN hariRutinan TEXT NOT NULL DEFAULT ''")
    }
}

@Module
@InstallIn(SingletonComponent::class)
object DatabaseModule {

    @Provides
    @Singleton
    fun provideDatabase(@ApplicationContext context: Context): AppDatabase {
        return Room.databaseBuilder(
            context,
            AppDatabase::class.java,
            "nugasyuk_database"
        )
            .addMigrations(
                MIGRATION_6_7,
                MIGRATION_7_8,
                MIGRATION_8_9,
                MIGRATION_9_10,
                MIGRATION_10_11
            )
            .build()
    }

    @Provides
    fun provideUserDao(database: AppDatabase): UserDao = database.userDao()

    @Provides
    fun provideProduktifDao(database: AppDatabase): ProduktifDao = database.produktifDao()
}