package com.kel3.nugasyuk.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "catatan")
data class CatatanEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Int = 0,
    val userId: Int,
    val kelasId: Int,
    val judulCatatan: String,
    val isiCatatan: String,
    val createdAt: Long = System.currentTimeMillis()
)