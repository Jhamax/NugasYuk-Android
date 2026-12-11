package app.project.nugaskuy.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "catatan")
data class CatatanEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Int = 0,
    val userId: Int,
    val kelasId: Int,
    val judulCatatan: String,
    val isiCatatan: String, // Ringkasan plain text untuk preview kartu
    val isiHtml: String = "", // Konten terformat lengkap (HTML)
    val imageUris: String = "", // Dipisahkan tanda '|'
    val fileAttachments: String = "", // Format "namaFile::uriString" dipisahkan tanda '|'
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)