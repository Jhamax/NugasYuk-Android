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
            .addMigrations(MIGRATION_6_7, MIGRATION_7_8)
            .fallbackToDestructiveMigration()
            .build()
    }

    @Provides
    fun provideUserDao(database: AppDatabase): UserDao = database.userDao()
    @Provides
    fun provideProduktifDao(database: AppDatabase): ProduktifDao = database.produktifDao()
}