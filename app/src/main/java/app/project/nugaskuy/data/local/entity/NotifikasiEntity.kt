package app.project.nugaskuy.data.local.entity

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "notifikasi",
    indices = [Index(value = ["uniqueKey"], unique = true)]
)
data class NotifikasiEntity(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val userId: Int,
    val uniqueKey: String,
    val judul: String,
    val pesan: String,
    val tipe: String, // "DEADLINE_H1", "DEADLINE_H3", "OVERDUE", "TUGAS_SELESAI"
    val kelasId: Int? = null,
    val tugasId: Int? = null,
    val isRead: Boolean = false,
    val createdAt: Long = System.currentTimeMillis()
)