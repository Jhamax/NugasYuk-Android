package com.kel3.nugasyuk.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "tugas")
data class TugasEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Int = 0,
    val userId: Int,
    val kelasId: Int,
    val judulTugas: String,
    val deadlineTimestamp: Long, // Waktu deadline dalam milidetik
    val isSelesai: Boolean = false
)