package com.kel3.nugasyuk.data.local.dao

import androidx.room.*
import com.kel3.nugasyuk.data.local.entity.KelasEntity
import com.kel3.nugasyuk.data.local.entity.TugasEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface ProduktifDao {
    // --- KELAS ---
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertKelas(kelas: KelasEntity)

    @Query("SELECT * FROM kelas WHERE userId = :userId ORDER BY id DESC")
    fun getKelasByUser(userId: Int): Flow<List<KelasEntity>>

    // --- TUGAS ---
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTugas(tugas: TugasEntity)

    @Query("SELECT * FROM tugas WHERE userId = :userId ORDER BY deadlineTimestamp ASC")
    fun getTugasByUser(userId: Int): Flow<List<TugasEntity>>

    @Query("UPDATE tugas SET isSelesai = :isSelesai WHERE id = :tugasId")
    suspend fun updateStatusTugas(tugasId: Int, isSelesai: Boolean)
}