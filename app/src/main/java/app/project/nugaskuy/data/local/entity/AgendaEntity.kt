package app.project.nugaskuy.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "agenda")
data class AgendaEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Int = 0,
    val userId: Int,
    val judul: String,
    val kategori: String = "PRIBADI", // "UH", "UTS", "UAS", "PRIBADI"
    val tanggalTimestamp: Long,
    val catatan: String = "",
    val isSelesai: Boolean = false,
    val isRutinan: Boolean = false,
    val hariRutinan: String = "" // Format Calendar.DAY_OF_WEEK dipisah koma, contoh: "2,4,6" (Sen, Rab, Jum)
)