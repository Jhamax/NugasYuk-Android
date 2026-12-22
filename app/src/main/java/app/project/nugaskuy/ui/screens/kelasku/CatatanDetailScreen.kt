package app.project.nugaskuy.ui.screens.kelasku

import android.content.Context
import android.content.Intent
import android.graphics.BitmapFactory
import android.text.Html
import android.util.TypedValue
import android.webkit.MimeTypeMap
import android.widget.TextView
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.content.FileProvider
import androidx.hilt.navigation.compose.hiltViewModel
import java.io.File
import java.text.SimpleDateFormat
import java.util.*
import app.project.nugaskuy.ui.components.exportCatatanToPdfAndShare


@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CatatanDetailScreen(
    onBack: () -> Unit,
    onEditCatatan: (kelasId: Int, catatanId: Int) -> Unit,
    viewModel: CatatanEditorViewModel = hiltViewModel()
) {
    val context = LocalContext.current
    val state by viewModel.uiState.collectAsState()
    val catatan = state.existingCatatan

    LaunchedEffect(state.isSavedOrDeleted) {
        if (state.isSavedOrDeleted) onBack()
    }

    // Muat ulang data terbaru ketika kembali dari Edit Catatan
    val lifecycleOwner = androidx.lifecycle.compose.LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = androidx.lifecycle.LifecycleEventObserver { _, event ->
            if (event == androidx.lifecycle.Lifecycle.Event.ON_RESUME) {
                viewModel.reloadCatatan()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    var previewImagePath by remember { mutableStateOf<String?>(null) }
    var showConfirmDelete by remember { mutableStateOf(false) }

    // Full-screen Image Preview Dialog
    previewImagePath?.let { imgPath ->
        FullScreenImageDialog(
            imagePath = imgPath,
            onDismiss = { previewImagePath = null }
        )
    }

    if (showConfirmDelete && catatan != null) {
        AlertDialog(
            onDismissRequest = { showConfirmDelete = false },
            title = { Text("Hapus Catatan?", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.error) },
            text = { Text("Catatan \"${catatan.judulCatatan}\" akan dihapus permanen.") },
            confirmButton = {
                Button(
                    onClick = {
                        showConfirmDelete = false
                        viewModel.hapusCatatan()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                ) { Text("Hapus") }
            },
            dismissButton = {
                TextButton(onClick = { showConfirmDelete = false }) { Text("Batal") }
            }
        )
    }

    val dateFmt = remember { SimpleDateFormat("EEEE, dd MMM yyyy • HH.mm", Locale("id", "ID")) }
    val textColorOnSurface = MaterialTheme.colorScheme.onSurface.toArgb()

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Detail Catatan", fontSize = 18.sp, fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.Rounded.ArrowBack, contentDescription = "Kembali")
                    }
                },
                actions = {
                    if (catatan != null) {
                        val labelKategori = if (catatan.kelasId == 0) {
                            "Catatan Umum"
                        } else {
                            state.availableKelas.find { it.id == catatan.kelasId }?.namaKelas ?: "Mata Kuliah"
                        }

                        IconButton(
                            onClick = {
                                exportCatatanToPdfAndShare(
                                    context = context,
                                    catatan = catatan,
                                    kategoriLabel = labelKategori
                                )
                            }
                        ) {
                            Icon(
                                Icons.Rounded.PictureAsPdf,
                                contentDescription = "Ekspor ke PDF",
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }

                        IconButton(onClick = { showConfirmDelete = true }) {
                            Icon(
                                Icons.Outlined.DeleteOutline,
                                contentDescription = "Hapus Catatan",
                                tint = MaterialTheme.colorScheme.error
                            )
                        }
                        FilledTonalButton(
                            onClick = { onEditCatatan(catatan.kelasId, catatan.id) },
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.padding(end = 12.dp)
                        ) {
                            Icon(Icons.Outlined.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Edit", fontWeight = FontWeight.Bold)
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                )
            )
        }
    ) { innerPadding ->
        if (catatan == null) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
                contentAlignment = Alignment.Center
            ) {
                if (!state.isLoaded) CircularProgressIndicator()
                else Text("Catatan tidak ditemukan.")
            }
        } else {
            val isCatatanUmum = catatan.kelasId == 0
            val kategoriLabel = if (isCatatanUmum) {
                "Catatan Umum"
            } else {
                state.availableKelas.find { it.id == catatan.kelasId }?.namaKelas ?: "Mata Kuliah"
            }

            val imagePaths = remember(catatan.imageUris) {
                catatan.imageUris.split("|").filter { it.isNotBlank() }
            }
            val fileAttachments = remember(catatan.fileAttachments) {
                catatan.fileAttachments.split("|")
                    .filter { it.contains("::") }
                    .map {
                        val parts = it.split("::", limit = 2)
                        parts[0] to parts[1]
                    }
            }

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .background(MaterialTheme.colorScheme.background)
                    .padding(innerPadding)
                    .padding(horizontal = 20.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Spacer(modifier = Modifier.height(4.dp))

                // Badge Kategori, Judul, & Waktu Update
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Icon(
                                imageVector = if (isCatatanUmum) Icons.Outlined.AutoStories else Icons.Outlined.MenuBook,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = kategoriLabel,
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }

                    Text(
                        text = catatan.judulCatatan,
                        fontSize = 22.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Text(
                        text = "Diperbarui: ${dateFmt.format(Date(catatan.updatedAt))}",
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.Medium
                    )
                }

                // Isi Catatan (Mendukung tampilan Rich Text HTML)
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    AndroidView(
                        factory = { ctx ->
                            TextView(ctx).apply {
                                setTextSize(TypedValue.COMPLEX_UNIT_SP, 15f)
                                setTextColor(textColorOnSurface)
                                setLineSpacing(6f, 1.15f)
                                setPadding(44, 40, 44, 44)
                            }
                        },
                        update = { tv ->
                            tv.setTextColor(textColorOnSurface)
                            tv.text = if (catatan.isiHtml.isNotBlank()) {
                                Html.fromHtml(catatan.isiHtml, Html.FROM_HTML_MODE_COMPACT).trimEnd()
                            } else {
                                catatan.isiCatatan
                            }
                        },
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                // Lampiran Gambar (Klik untuk memperbesar)
                if (imagePaths.isNotEmpty()) {
                    Text(
                        text = "Lampiran Gambar (${imagePaths.size})",
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        items(imagePaths) { path ->
                            val bmp = remember(path) {
                                val file = File(path)
                                if (file.exists()) BitmapFactory.decodeFile(file.absolutePath)?.asImageBitmap() else null
                            }
                            Box(
                                modifier = Modifier
                                    .size(120.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(12.dp))
                                    .clickable { previewImagePath = path }
                            ) {
                                if (bmp != null) {
                                    Image(
                                        bitmap = bmp,
                                        contentDescription = "Lihat Gambar",
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier.fillMaxSize()
                                    )
                                }
                            }
                        }
                    }
                }

                // Lampiran File Dokumen (Klik untuk membuka)
                if (fileAttachments.isNotEmpty()) {
                    Text(
                        text = "Lampiran File (${fileAttachments.size})",
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        fileAttachments.forEach { (fileName, filePath) ->
                            Surface(
                                onClick = { openAttachmentWithExternalApp(context, fileName, filePath) },
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.surface,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        Icons.Outlined.InsertDriveFile,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(22.dp)
                                    )
                                    Spacer(modifier = Modifier.width(10.dp))
                                    Text(
                                        text = fileName,
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.Medium,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Icon(
                                        Icons.Rounded.OpenInNew,
                                        contentDescription = "Buka File",
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(24.dp))
            }
        }
    }
}

@Composable
fun FullScreenImageDialog(
    imagePath: String,
    onDismiss: () -> Unit
) {
    val bmp = remember(imagePath) {
        val f = File(imagePath)
        if (f.exists()) BitmapFactory.decodeFile(f.absolutePath)?.asImageBitmap() else null
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.92f))
                .clickable { onDismiss() },
            contentAlignment = Alignment.Center
        ) {
            if (bmp != null) {
                Image(
                    bitmap = bmp,
                    contentDescription = "Pratinjau Gambar",
                    contentScale = ContentScale.Fit,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp)
                )
            }
            IconButton(
                onClick = onDismiss,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(16.dp)
                    .clip(CircleShape)
                    .background(Color.White.copy(alpha = 0.2f))
            ) {
                Icon(Icons.Rounded.Close, contentDescription = "Tutup", tint = Color.White)
            }
        }
    }
}

fun openAttachmentWithExternalApp(context: Context, fileName: String, filePath: String) {
    try {
        val file = File(filePath)
        if (!file.exists()) {
            Toast.makeText(context, "File tidak ditemukan di penyimpanan", Toast.LENGTH_SHORT).show()
            return
        }
        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            file
        )
        val ext = fileName.substringAfterLast('.', "").lowercase(Locale.ROOT)
        val mimeType = MimeTypeMap.getSingleton().getMimeTypeFromExtension(ext) ?: "*/*"

        val intent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(uri, mimeType)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(intent, "Buka $fileName dengan"))
    } catch (_: Exception) {
        Toast.makeText(context, "Tidak ada aplikasi pembuka file ini", Toast.LENGTH_SHORT).show()
    }
}