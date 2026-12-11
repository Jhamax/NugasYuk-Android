package app.project.nugaskuy.data.local

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.provider.OpenableColumns
import java.io.File
import java.io.FileOutputStream
import java.util.UUID
import kotlin.math.max

object LocalMediaStorage {

    /**
     * Mengompresi foto logo kelas menjadi maksimal 256x256 px (JPEG 80%)
     * dan menyimpannya ke internal storage aplikasi agar permanen & ringan.
     */
    fun saveCompressedLogo(context: Context, uri: Uri): String? {
        return try {
            val inputStream = context.contentResolver.openInputStream(uri) ?: return null
            val original = BitmapFactory.decodeStream(inputStream)
            inputStream.close()
            if (original == null) return null

            val maxDim = 256
            val scale = maxDim.toFloat() / max(original.width, original.height).toFloat()
            val targetW = if (scale < 1f) (original.width * scale).toInt().coerceAtLeast(1) else original.width
            val targetH = if (scale < 1f) (original.height * scale).toInt().coerceAtLeast(1) else original.height

            val resized = Bitmap.createScaledBitmap(original, targetW, targetH, true)
            val dir = File(context.filesDir, "class_logos").apply { if (!exists()) mkdirs() }
            val outFile = File(dir, "logo_${UUID.randomUUID()}.jpg")

            FileOutputStream(outFile).use { out ->
                resized.compress(Bitmap.CompressFormat.JPEG, 80, out)
            }
            if (resized != original) original.recycle()
            resized.recycle()

            outFile.absolutePath
        } catch (e: Exception) {
            e.printStackTrace()
            null
        }
    }

    /**
     * Menyimpan lampiran gambar catatan (maksimal 1080px, JPEG 82%)
     */
    fun saveNoteImage(context: Context, uri: Uri): String? {
        return try {
            val inputStream = context.contentResolver.openInputStream(uri) ?: return null
            val original = BitmapFactory.decodeStream(inputStream)
            inputStream.close()
            if (original == null) return null

            val maxDim = 1080
            val scale = maxDim.toFloat() / max(original.width, original.height).toFloat()
            val targetW = if (scale < 1f) (original.width * scale).toInt().coerceAtLeast(1) else original.width
            val targetH = if (scale < 1f) (original.height * scale).toInt().coerceAtLeast(1) else original.height

            val resized = Bitmap.createScaledBitmap(original, targetW, targetH, true)
            val dir = File(context.filesDir, "note_images").apply { if (!exists()) mkdirs() }
            val outFile = File(dir, "img_${UUID.randomUUID()}.jpg")

            FileOutputStream(outFile).use { out ->
                resized.compress(Bitmap.CompressFormat.JPEG, 82, out)
            }
            if (resized != original) original.recycle()
            resized.recycle()

            outFile.absolutePath
        } catch (e: Exception) {
            e.printStackTrace()
            null
        }
    }

    /**
     * Menyalin dokumen/file lampiran catatan ke internal storage aplikasi
     */
    fun saveNoteAttachmentFile(context: Context, uri: Uri): Pair<String, String>? {
        return try {
            var fileName = "Lampiran_${System.currentTimeMillis()}"
            context.contentResolver.query(uri, null, null, null, null)?.use { cursor ->
                val nameIndex = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                if (cursor.moveToFirst() && nameIndex >= 0) {
                    fileName = cursor.getString(nameIndex) ?: fileName
                }
            }

            val dir = File(context.filesDir, "note_files").apply { if (!exists()) mkdirs() }
            val safeName = fileName.replace("[^a-zA-Z0-9._-]".toRegex(), "_")
            val outFile = File(dir, "${System.currentTimeMillis()}_$safeName")

            context.contentResolver.openInputStream(uri)?.use { input ->
                FileOutputStream(outFile).use { output ->
                    input.copyTo(output)
                }
            } ?: return null

            fileName to outFile.absolutePath
        } catch (e: Exception) {
            e.printStackTrace()
            null
        }
    }
    fun saveProfilePhoto(context: Context, uri: Uri): String? {
        return try {
            val inputStream = context.contentResolver.openInputStream(uri) ?: return null
            val original = BitmapFactory.decodeStream(inputStream)
            inputStream.close()
            if (original == null) return null

            val maxDim = 512
            val scale = maxDim.toFloat() / max(original.width, original.height).toFloat()
            val targetW = if (scale < 1f) (original.width * scale).toInt().coerceAtLeast(1) else original.width
            val targetH = if (scale < 1f) (original.height * scale).toInt().coerceAtLeast(1) else original.height

            val resized = Bitmap.createScaledBitmap(original, targetW, targetH, true)
            val dir = File(context.filesDir, "profile_photos").apply { if (!exists()) mkdirs() }
            val outFile = File(dir, "avatar_${UUID.randomUUID()}.jpg")

            FileOutputStream(outFile).use { out ->
                resized.compress(Bitmap.CompressFormat.JPEG, 85, out)
            }
            if (resized != original) original.recycle()
            resized.recycle()

            outFile.absolutePath
        } catch (e: Exception) {
            e.printStackTrace()
            null
        }
    }

}