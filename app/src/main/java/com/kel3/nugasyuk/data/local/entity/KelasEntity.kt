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
    val semester: String, // contoh: "Semester 2 • 2025/2026"
    val iconName: String = "CODE", // "CODE", "DATABASE", "BOOK", "EDIT", "CALCULATOR", "WEB"
    val warnaLabel: String = "BLUE", // "BLUE", "GREEN", "YELLOW", "RED"
    val isAktif: Boolean = true
)