package app.project.nugaskuy.data.local.dao

import androidx.room.*
import app.project.nugaskuy.data.local.entity.AgendaEntity
import app.project.nugaskuy.data.local.entity.CatatanEntity
import app.project.nugaskuy.data.local.entity.FocusSessionEntity
import app.project.nugaskuy.data.local.entity.KelasEntity
import app.project.nugaskuy.data.local.entity.NotifikasiEntity
import app.project.nugaskuy.data.local.entity.TugasEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface ProduktifDao {

    // --- KELAS ---
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertKelas(kelas: KelasEntity): Long

    @Update
    suspend fun updateKelas(kelas: KelasEntity)

    @Delete
    suspend fun deleteKelas(kelas: KelasEntity)

    @Query("SELECT * FROM kelas WHERE userId = :userId ORDER BY id DESC")
    fun getKelasByUser(userId: Int): Flow<List<KelasEntity>>

    @Query("SELECT * FROM kelas WHERE userId = :userId")
    suspend fun getKelasByUserSync(userId: Int): List<KelasEntity>

    @Query("SELECT * FROM kelas WHERE id = :kelasId LIMIT 1")
    fun getKelasById(kelasId: Int): Flow<KelasEntity?>

    @Query("SELECT * FROM kelas WHERE id = :kelasId LIMIT 1")
    suspend fun getKelasByIdSync(kelasId: Int): KelasEntity?

    @Query("DELETE FROM kelas WHERE userId = :userId")
    suspend fun deleteAllKelasByUser(userId: Int)

    // --- TUGAS ---
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTugas(tugas: TugasEntity): Long

    @Update
    suspend fun updateTugas(tugas: TugasEntity)

    @Delete
    suspend fun deleteTugas(tugas: TugasEntity)

    @Query("SELECT * FROM tugas WHERE id = :tugasId LIMIT 1")
    suspend fun getTugasByIdSync(tugasId: Int): TugasEntity?

    @Query("SELECT * FROM tugas WHERE userId = :userId ORDER BY deadlineTimestamp ASC")
    fun getTugasByUser(userId: Int): Flow<List<TugasEntity>>

    @Query("SELECT * FROM tugas WHERE kelasId = :kelasId ORDER BY isSelesai ASC, deadlineTimestamp ASC")
    fun getTugasByKelas(kelasId: Int): Flow<List<TugasEntity>>

    @Query("SELECT * FROM tugas WHERE kelasId = :kelasId AND isSelesai = 0")
    suspend fun getActiveTugasByKelasSync(kelasId: Int): List<TugasEntity>

    @Query("DELETE FROM tugas WHERE kelasId = :kelasId AND isSelesai = 0")
    suspend fun deleteActiveTugasByKelas(kelasId: Int)

    @Query("DELETE FROM tugas WHERE userId = :userId AND isSelesai = 1")
    suspend fun deleteAllCompletedTugas(userId: Int)

    @Query("DELETE FROM tugas WHERE userId = :userId")
    suspend fun deleteAllTugasByUser(userId: Int)

    @Query("UPDATE tugas SET isSelesai = :isSelesai, completedTimestamp = :completedAt WHERE id = :tugasId")
    suspend fun updateStatusTugas(tugasId: Int, isSelesai: Boolean, completedAt: Long?)

    // --- CATATAN ---
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCatatan(catatan: CatatanEntity)

    @Update
    suspend fun updateCatatan(catatan: CatatanEntity)

    @Delete
    suspend fun deleteCatatan(catatan: CatatanEntity)

    @Query("DELETE FROM catatan WHERE kelasId = :kelasId")
    suspend fun deleteCatatanByKelas(kelasId: Int)

    @Query("DELETE FROM catatan WHERE userId = :userId")
    suspend fun deleteAllCatatanByUser(userId: Int)

    @Query("SELECT * FROM catatan WHERE userId = :userId ORDER BY updatedAt DESC")
    fun getCatatanByUser(userId: Int): Flow<List<CatatanEntity>>

    @Query("SELECT * FROM catatan WHERE userId = :userId")
    suspend fun getCatatanByUserSync(userId: Int): List<CatatanEntity>

    @Query("SELECT * FROM catatan WHERE kelasId = :kelasId ORDER BY updatedAt DESC")
    fun getCatatanByKelas(kelasId: Int): Flow<List<CatatanEntity>>

    @Query("SELECT * FROM catatan WHERE id = :catatanId LIMIT 1")
    suspend fun getCatatanById(catatanId: Int): CatatanEntity?

    // --- SESI FOKUS (POMODORO) ---
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertFocusSession(session: FocusSessionEntity)

    @Delete
    suspend fun deleteFocusSession(session: FocusSessionEntity)

    @Query("DELETE FROM focus_sessions WHERE userId = :userId")
    suspend fun deleteAllFocusSessions(userId: Int)

    @Query("SELECT * FROM focus_sessions WHERE userId = :userId ORDER BY completedAt DESC")
    fun getFocusSessionsByUser(userId: Int): Flow<List<FocusSessionEntity>>

    // --- NOTIFIKASI & HISTORI ---
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertNotifikasi(notifikasi: NotifikasiEntity)

    @Query("SELECT * FROM notifikasi WHERE userId = :userId ORDER BY createdAt DESC")
    fun getNotifikasiByUser(userId: Int): Flow<List<NotifikasiEntity>>

    @Query("SELECT COUNT(*) FROM notifikasi WHERE userId = :userId AND isRead = 0")
    fun getUnreadNotifikasiCount(userId: Int): Flow<Int>

    @Query("UPDATE notifikasi SET isRead = 1 WHERE id = :notifId")
    suspend fun markNotifikasiAsRead(notifId: Int)

    @Query("UPDATE notifikasi SET isRead = 1 WHERE id IN (:notifIds)")
    suspend fun markSelectedNotifikasiAsRead(notifIds: List<Int>)

    @Query("UPDATE notifikasi SET isRead = 1 WHERE userId = :userId")
    suspend fun markAllNotifikasiAsRead(userId: Int)

    @Query("DELETE FROM notifikasi WHERE id IN (:notifIds)")
    suspend fun deleteSelectedNotifikasi(notifIds: List<Int>)

    @Query("DELETE FROM notifikasi WHERE userId = :userId")
    suspend fun deleteAllNotifikasi(userId: Int)

    @Query("DELETE FROM notifikasi WHERE userId = :userId AND createdAt < :thresholdMillis")
    suspend fun deleteOldNotifikasi(userId: Int, thresholdMillis: Long)

    // --- AGENDA / TO-DO PENGINGAT (UH, UTS, UAS, UMUM) ---
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAgenda(agenda: AgendaEntity): Long

    @Update
    suspend fun updateAgenda(agenda: AgendaEntity)

    @Delete
    suspend fun deleteAgenda(agenda: AgendaEntity)

    @Query("SELECT * FROM agenda WHERE userId = :userId ORDER BY isSelesai ASC, tanggalTimestamp ASC")
    fun getAgendaByUser(userId: Int): Flow<List<AgendaEntity>>

    @Query("SELECT * FROM agenda WHERE id = :agendaId LIMIT 1")
    suspend fun getAgendaByIdSync(agendaId: Int): AgendaEntity?

    @Query("UPDATE agenda SET isSelesai = :isSelesai WHERE id = :agendaId")
    suspend fun updateStatusAgenda(agendaId: Int, isSelesai: Boolean)

    @Query("DELETE FROM agenda WHERE userId = :userId")
    suspend fun deleteAllAgendaByUser(userId: Int)
}