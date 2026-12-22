package app.project.nugaskuy.ui.components

import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.text.Html
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import android.widget.Toast
import androidx.core.content.FileProvider
import app.project.nugaskuy.data.local.entity.CatatanEntity
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

fun exportCatatanToPdfAndShare(
    context: Context,
    catatan: CatatanEntity,
    kategoriLabel: String
) {
    try {
        val pageWidth = 595   // Ukuran A4 (points)
        val pageHeight = 842
        val margin = 48
        val maxWidth = pageWidth - (margin * 2)
        val bottomLimit = pageHeight - margin

        val pdfDocument = PdfDocument()
        var pageNumber = 1
        var pageInfo = PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNumber).create()
        var page = pdfDocument.startPage(pageInfo)
        var canvas = page.canvas

        val titlePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.BLACK
            textSize = 18f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val metaPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.DKGRAY
            textSize = 10.5f
        }
        val bodyPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.BLACK
            textSize = 12f
        }
        val linePaint = Paint().apply {
            color = Color.LTGRAY
            strokeWidth = 1f
        }

        var currentY = margin.toFloat()

        // Judul catatan
        val titleText = catatan.judulCatatan.ifBlank { "Catatan Tanpa Judul" }
        val titleLayout = StaticLayout.Builder
            .obtain(titleText, 0, titleText.length, titlePaint, maxWidth)
            .setAlignment(Layout.Alignment.ALIGN_NORMAL)
            .build()
        canvas.save()
        canvas.translate(margin.toFloat(), currentY)
        titleLayout.draw(canvas)
        canvas.restore()
        currentY += titleLayout.height + 6f

        // Metadata (Kategori & Tanggal Update)
        val dateFmt = SimpleDateFormat("EEEE, dd MMM yyyy • HH.mm", Locale("id", "ID"))
        val metaText = "$kategoriLabel  •  Diperbarui: ${dateFmt.format(Date(catatan.updatedAt))}"
        val metaLayout = StaticLayout.Builder
            .obtain(metaText, 0, metaText.length, metaPaint, maxWidth)
            .setAlignment(Layout.Alignment.ALIGN_NORMAL)
            .build()
        canvas.save()
        canvas.translate(margin.toFloat(), currentY)
        metaLayout.draw(canvas)
        canvas.restore()
        currentY += metaLayout.height + 10f

        // Garis pemisah header
        canvas.drawLine(margin.toFloat(), currentY, (pageWidth - margin).toFloat(), currentY, linePaint)
        currentY += 16f

        // Isi catatan (Rich Text HTML jika tersedia)
        val spannedBody: CharSequence = if (catatan.isiHtml.isNotBlank()) {
            Html.fromHtml(catatan.isiHtml, Html.FROM_HTML_MODE_COMPACT).trimEnd()
        } else {
            catatan.isiCatatan
        }

        val bodyLayout = StaticLayout.Builder
            .obtain(spannedBody, 0, spannedBody.length, bodyPaint, maxWidth)
            .setAlignment(Layout.Alignment.ALIGN_NORMAL)
            .setLineSpacing(4f, 1.15f)
            .build()

        // Render per baris agar otomatis pindah halaman jika catatan panjang
        var lineIndex = 0
        while (lineIndex < bodyLayout.lineCount) {
            val lineTop = bodyLayout.getLineTop(lineIndex)
            val lineBottom = bodyLayout.getLineBottom(lineIndex)
            val lineHeight = (lineBottom - lineTop).toFloat()

            if (currentY + lineHeight > bottomLimit) {
                pdfDocument.finishPage(page)
                pageNumber++
                pageInfo = PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNumber).create()
                page = pdfDocument.startPage(pageInfo)
                canvas = page.canvas
                currentY = margin.toFloat()
            }

            canvas.save()
            canvas.clipRect(
                margin.toFloat(),
                currentY,
                (pageWidth - margin).toFloat(),
                currentY + lineHeight
            )
            canvas.translate(margin.toFloat(), currentY - lineTop)
            bodyLayout.draw(canvas)
            canvas.restore()

            currentY += lineHeight
            lineIndex++
        }

        pdfDocument.finishPage(page)

        // Simpan ke cacheDir/exports/
        val exportDir = File(context.cacheDir, "exports").apply { mkdirs() }
        val safeName = titleText.replace(Regex("[^a-zA-Z0-9_-]"), "_").take(30).ifBlank { "catatan" }
        val pdfFile = File(exportDir, "NugasYuk_${safeName}.pdf")

        FileOutputStream(pdfFile).use { out ->
            pdfDocument.writeTo(out)
        }
        pdfDocument.close()

        // Buka share sheet Android
        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            pdfFile
        )
        val shareIntent = Intent(Intent.ACTION_SEND).apply {
            type = "application/pdf"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, titleText)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(shareIntent, "Bagikan / Simpan Catatan PDF"))
    } catch (e: Exception) {
        Toast.makeText(context, "Gagal mengekspor PDF: ${e.localizedMessage}", Toast.LENGTH_SHORT).show()
    }
}