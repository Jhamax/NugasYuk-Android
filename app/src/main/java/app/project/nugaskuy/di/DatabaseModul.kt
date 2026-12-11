package app.project.nugaskuy.di

import android.content.Context
import androidx.room.Room
import app.project.nugaskuy.data.local.AppDatabase
import app.project.nugaskuy.data.local.dao.ProduktifDao
import app.project.nugaskuy.data.local.dao.UserDao
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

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
        ).fallbackToDestructiveMigration().build()
    }

    @Provides
    fun provideUserDao(database: AppDatabase): UserDao = database.userDao()
    @Provides
    fun provideProduktifDao(database: AppDatabase): ProduktifDao = database.produktifDao()
}