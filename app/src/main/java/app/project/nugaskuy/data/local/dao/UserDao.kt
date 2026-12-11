package app.project.nugaskuy.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import app.project.nugaskuy.data.local.entity.UserEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface UserDao {
    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertUser(user: UserEntity): Long

    @Query("SELECT * FROM users WHERE (email = :identifier OR nim = :identifier) AND passwordHash = :passwordHash LIMIT 1")
    suspend fun login(identifier: String, passwordHash: String): UserEntity?

    @Query("SELECT COUNT(*) FROM users WHERE email = :email OR nim = :nim")
    suspend fun checkUserExists(email: String, nim: String): Int

    @Query("SELECT * FROM users WHERE id = :userId LIMIT 1")
    fun getUserById(userId: Int): Flow<UserEntity?>

    @Query("SELECT * FROM users WHERE id = :userId LIMIT 1")
    suspend fun getUserByIdSync(userId: Int): UserEntity?

    @Query("SELECT * FROM users ORDER BY id DESC")
    fun getAllUsers(): Flow<List<UserEntity>>

    @Query("UPDATE users SET namaLengkap = :namaLengkap, passwordHash = :passwordHash, fotoUri = :fotoUri WHERE id = :userId")
    suspend fun updateUserProfile(
        userId: Int,
        namaLengkap: String,
        passwordHash: String,
        fotoUri: String?
    )

    @Query("DELETE FROM users WHERE id = :userId")
    suspend fun deleteUserById(userId: Int)
}