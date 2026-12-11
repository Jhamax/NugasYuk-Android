package app.project.nugaskuy.data.repository

import app.project.nugaskuy.data.local.dao.UserDao
import app.project.nugaskuy.data.local.entity.UserEntity
import app.project.nugaskuy.data.preferences.SessionManager
import kotlinx.coroutines.flow.Flow
import java.security.MessageDigest
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class AuthRepository @Inject constructor(
    private val userDao: UserDao,
    private val sessionManager: SessionManager
) {
    val loggedInUserId: Flow<Int?> = sessionManager.loggedInUserId

    fun getAllUsers(): Flow<List<UserEntity>> = userDao.getAllUsers()

    private fun hashPassword(password: String): String {
        val bytes = MessageDigest.getInstance("SHA-256").digest(password.toByteArray())
        return bytes.joinToString("") { "%02x".format(it) }
    }

    suspend fun register(
        namaLengkap: String,
        nim: String,
        email: String,
        password: String
    ): Result<Unit> {
        return try {
            val exists = userDao.checkUserExists(email.trim(), nim.trim()) > 0
            if (exists) {
                return Result.failure(Exception("Email atau NIM sudah terdaftar!"))
            }

            val newUser = UserEntity(
                namaLengkap = namaLengkap.trim(),
                nim = nim.trim(),
                email = email.trim(),
                passwordHash = hashPassword(password)
            )
            val userId = userDao.insertUser(newUser).toInt()
            sessionManager.saveUserSession(userId)
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(Exception(e.message ?: "Gagal mendaftarkan akun"))
        }
    }

    suspend fun login(identifier: String, password: String): Result<Unit> {
        return try {
            val user = userDao.login(identifier.trim(), hashPassword(password))
            if (user != null) {
                sessionManager.saveUserSession(user.id)
                Result.success(Unit)
            } else {
                Result.failure(Exception("Email/NIM atau Password salah!"))
            }
        } catch (e: Exception) {
            Result.failure(Exception(e.message ?: "Terjadi kesalahan saat masuk"))
        }
    }

    suspend fun loginWithUserId(userId: Int): Result<Unit> {
        return try {
            val user = userDao.getUserByIdSync(userId)
            if (user != null) {
                sessionManager.saveUserSession(user.id)
                Result.success(Unit)
            } else {
                Result.failure(Exception("Akun tidak ditemukan di perangkat ini"))
            }
        } catch (e: Exception) {
            Result.failure(Exception(e.message ?: "Gagal beralih akun"))
        }
    }

    suspend fun logout() {
        sessionManager.clearSession()
    }

    fun getUserById(userId: Int): Flow<UserEntity?> = userDao.getUserById(userId)

    suspend fun updateProfile(
        userId: Int,
        namaLengkap: String,
        newPassword: String?,
        fotoUri: String?
    ): Result<Unit> {
        return try {
            val existingUser = userDao.getUserByIdSync(userId)
                ?: return Result.failure(Exception("Data pengguna tidak ditemukan"))

            val updatedPasswordHash = if (!newPassword.isNullOrBlank()) {
                hashPassword(newPassword)
            } else {
                existingUser.passwordHash
            }

            userDao.updateUserProfile(
                userId = userId,
                namaLengkap = namaLengkap.trim(),
                passwordHash = updatedPasswordHash,
                fotoUri = fotoUri
            )
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(Exception(e.message ?: "Gagal memperbarui profil"))
        }
    }

    suspend fun deleteAccount(userId: Int): Result<Unit> {
        return try {
            userDao.deleteUserById(userId)
            sessionManager.clearSession()
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(Exception(e.message ?: "Gagal menghapus akun"))
        }
    }
}