package com.kel3.nugasyuk.data.repository

import com.kel3.nugasyuk.data.local.dao.UserDao
import com.kel3.nugasyuk.data.local.entity.UserEntity
import com.kel3.nugasyuk.data.preferences.SessionManager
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

    suspend fun logout() {
        sessionManager.clearSession()
    }
}