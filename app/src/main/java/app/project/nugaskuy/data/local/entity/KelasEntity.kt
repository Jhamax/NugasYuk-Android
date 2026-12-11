package app.project.nugaskuy.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "kelas")
data class KelasEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Int = 0,
    val userId: Int,
    val namaKelas: String,
    val namaDosen: String,
    val semester: String, // contoh: "Semester 1" s.d. "Semester 8"
    val iconName: String = "CODE",
    val logoUri: String? = null, // Path file lokal foto logo (256x256 px)
    val warnaLabel: String = "BLUE",
    val isAktif: Boolean = true
)