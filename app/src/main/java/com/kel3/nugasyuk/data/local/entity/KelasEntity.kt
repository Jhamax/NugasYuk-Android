package com.kel3.nugasyuk.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "kelas")
data class KelasEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Int = 0,
    val userId: Int,
    val namaKelas: String,
    val namaDosen: String,
    val semester: String,
    val warnaLabel: String // "BLUE", "GREEN", "YELLOW", "RED"
)