package com.kel3.nugasyuk.data.local.dao

import androidx.room.*
import com.kel3.nugasyuk.data.local.entity.CatatanEntity
import com.kel3.nugasyuk.data.local.entity.KelasEntity
import com.kel3.nugasyuk.data.local.entity.TugasEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface ProduktifDao {
    // --- KELAS ---
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertKelas(kelas: KelasEntity)

    @Update
    suspend fun updateKelas(kelas: KelasEntity)

    @Delete
    suspend fun deleteKelas(kelas: KelasEntity)

    @Query("SELECT * FROM kelas WHERE userId = :userId ORDER BY id DESC")
    fun getKelasByUser(userId: Int): Flow<List<KelasEntity>>

    @Query("SELECT * FROM kelas WHERE id = :kelasId LIMIT 1")
    fun getKelasById(kelasId: Int): Flow<KelasEntity?>

    // --- TUGAS ---
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTugas(tugas: TugasEntity)

    @Delete
    suspend fun deleteTugas(tugas: TugasEntity)

    @Query("SELECT * FROM tugas WHERE userId = :userId ORDER BY deadlineTimestamp ASC")
    fun getTugasByUser(userId: Int): Flow<List<TugasEntity>>

    @Query("SELECT * FROM tugas WHERE kelasId = :kelasId ORDER BY isSelesai ASC, deadlineTimestamp ASC")
    fun getTugasByKelas(kelasId: Int): Flow<List<TugasEntity>>

    @Query("UPDATE tugas SET isSelesai = :isSelesai, completedTimestamp = :completedAt WHERE id = :tugasId")
    suspend fun updateStatusTugas(tugasId: Int, isSelesai: Boolean, completedAt: Long?)

    // --- CATATAN ---
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCatatan(catatan: CatatanEntity)

    @Update
    suspend fun updateCatatan(catatan: CatatanEntity)

    @Delete
    suspend fun deleteCatatan(catatan: CatatanEntity)

    @Query("SELECT * FROM catatan WHERE kelasId = :kelasId ORDER BY createdAt DESC")
    fun getCatatanByKelas(kelasId: Int): Flow<List<CatatanEntity>>
}