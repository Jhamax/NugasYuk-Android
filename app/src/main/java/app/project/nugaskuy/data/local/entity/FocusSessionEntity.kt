package app.project.nugaskuy.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "focus_sessions")
data class FocusSessionEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Int = 0,
    val userId: Int,
    val kelasId: Int? = null,
    val namaKelas: String? = null,
    val durasiMenit: Int,
    val completedAt: Long = System.currentTimeMillis()
)