package app.project.nugaskuy.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "tugas")
data class TugasEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Int = 0,
    val userId: Int,
    val kelasId: Int,
    val judulTugas: String,
    val deskripsi: String = "",
    val prioritas: String = "MEDIUM", // "HIGH", "MEDIUM", "LOW"
    val deadlineTimestamp: Long,
    val isSelesai: Boolean = false,
    val completedTimestamp: Long? = null,
    val pdfUri: String? = null,
    val pdfName: String? = null,
    val driveUrl: String? = null,
    val imageUri: String? = null
)