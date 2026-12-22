package app.project.nugaskuy.ui.screens.kelasku

import android.graphics.BitmapFactory
import android.graphics.Typeface
import android.text.Editable
import android.text.Html
import android.text.Layout
import android.text.Spanned
import android.text.TextWatcher
import android.text.style.AlignmentSpan
import android.text.style.BackgroundColorSpan
import android.text.style.ForegroundColorSpan
import android.text.style.RelativeSizeSpan
import android.text.style.StyleSpan
import android.text.style.UnderlineSpan
import android.util.TypedValue
import android.view.Gravity
import android.widget.EditText
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.material.icons.automirrored.filled.FormatAlignLeft
import androidx.compose.material.icons.automirrored.filled.FormatAlignRight
import androidx.compose.material.icons.automirrored.filled.FormatIndentIncrease
import androidx.compose.material.icons.automirrored.filled.FormatListBulleted
import androidx.compose.material.icons.filled.FormatAlignCenter
import androidx.compose.material.icons.filled.FormatAlignJustify
import androidx.compose.material.icons.filled.FormatBold
import androidx.compose.material.icons.filled.FormatColorFill
import androidx.compose.material.icons.filled.FormatColorText
import androidx.compose.material.icons.filled.FormatItalic
import androidx.compose.material.icons.filled.FormatListNumbered
import androidx.compose.material.icons.filled.FormatUnderlined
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
import androidx.hilt.navigation.compose.hiltViewModel
import app.project.nugaskuy.data.local.LocalMediaStorage
import java.io.File
import android.app.Activity
import android.content.Intent
import android.speech.RecognizerIntent
import android.widget.Toast

private enum class HeadingOption(val label: String, val scale: Float) {
    NORMAL("Normal", 1.0f),
    H1("H1", 1.6f),
    H2("H2", 1.4f),
    H3("H3", 1.25f),
    H4("H4", 1.12f)
}

private enum class ListType {
    NUMBERED,
    BULLET,
    DASH
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CatatanEditorScreen(
    onBack: () -> Unit,
    viewModel: CatatanEditorViewModel = hiltViewModel()
) {
    val context = LocalContext.current
    val state by viewModel.uiState.collectAsState()
    val isEditMode = state.existingCatatan != null

    LaunchedEffect(state.isSavedOrDeleted) {
        if (state.isSavedOrDeleted) onBack()
    }

    var judul by remember { mutableStateOf("") }
    var selectedKelasId by remember { mutableIntStateOf(0) } // 0 = Catatan Umum
    var kelasDropdownExpanded by remember { mutableStateOf(false) }
    var imagePaths by remember { mutableStateOf<List<String>>(emptyList()) }
    var fileAttachments by remember { mutableStateOf<List<Pair<String, String>>>(emptyList()) }
    var initializedFromDb by remember { mutableStateOf(false) }

    // Reference ke Android EditText untuk Rich Text Formatting
    var richEditTextRef by remember { mutableStateOf<EditText?>(null) }

    // UI States untuk dropdown, preview gambar, & konfirmasi
    var selectedHeading by remember { mutableStateOf(HeadingOption.NORMAL) }
    var headingMenuExpanded by remember { mutableStateOf(false) }
    var showTextColorPicker by remember { mutableStateOf(false) }
    var showBgColorPicker by remember { mutableStateOf(false) }
    var showConfirmSaveEdit by remember { mutableStateOf(false) }
    var showConfirmDelete by remember { mutableStateOf(false) }
    var previewImagePath by remember { mutableStateOf<String?>(null) }

    // Dialog Pratinjau Gambar Ukuran Penuh
    previewImagePath?.let { imgPath ->
        FullScreenImageDialog(
            imagePath = imgPath,
            onDismiss = { previewImagePath = null }
        )
    }

    // Muat data awal jika sedang mode Edit Catatan atau Baru
    LaunchedEffect(state.isLoaded, state.existingCatatan) {
        if (state.isLoaded && !initializedFromDb) {
            selectedKelasId = state.initialKelasId
            val cat = state.existingCatatan
            if (cat != null) {
                judul = cat.judulCatatan
                imagePaths = cat.imageUris.split("|").filter { it.isNotBlank() }
                fileAttachments = cat.fileAttachments.split("|")
                    .filter { it.contains("::") }
                    .map {
                        val parts = it.split("::", limit = 2)
                        parts[0] to parts[1]
                    }
                richEditTextRef?.let { et ->
                    val spanned = if (cat.isiHtml.isNotBlank()) {
                        Html.fromHtml(cat.isiHtml, Html.FROM_HTML_MODE_COMPACT)
                    } else {
                        cat.isiCatatan
                    }
                    et.setText(spanned)
                }
            }
            initializedFromDb = true
        }
    }

    // Launcher Upload Gambar
    val imagePickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            val savedPath = LocalMediaStorage.saveNoteImage(context, uri)
            if (savedPath != null) {
                imagePaths = imagePaths + savedPath
            }
        }
    }

    // Launcher Upload File Dokumen
    val filePickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            val saved = LocalMediaStorage.saveNoteAttachmentFile(context, uri)
            if (saved != null) {
                fileAttachments = fileAttachments + saved
            }
        }
    }
// Launcher Voice-to-Text (Dikte Suara -> Teks)
    val voiceInputLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            val spokenText = result.data
                ?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)
                ?.firstOrNull()
                ?.trim()
            if (!spokenText.isNullOrBlank()) {
                richEditTextRef?.let { et ->
                    val editable = et.text
                    val cursor = et.selectionStart.coerceIn(0, editable.length)
                    val needSpace = cursor > 0 && !editable[cursor - 1].isWhitespace()
                    val textToInsert = if (needSpace) " $spokenText" else spokenText
                    editable.insert(cursor, textToInsert)
                    et.setSelection((cursor + textToInsert.length).coerceAtMost(editable.length))
                }
            }
        }
    }

    val launchVoiceToText = {
        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, "id-ID")
            putExtra(RecognizerIntent.EXTRA_PROMPT, "Bicara untuk mendikte catatan...")
        }
        try {
            voiceInputLauncher.launch(intent)
        } catch (_: Exception) {
            Toast.makeText(
                context,
                "Fitur Voice-to-Text tidak tersedia di perangkat ini",
                Toast.LENGTH_SHORT
            ).show()
        }
    }

    // Fungsi simpan final
    val executeSave = {
        val et = richEditTextRef
        val plain = et?.text?.toString().orEmpty()
        val html = et?.text?.let { Html.toHtml(it, Html.TO_HTML_PARAGRAPH_LINES_CONSECUTIVE) }.orEmpty()
        viewModel.simpanCatatan(
            targetKelasId = selectedKelasId,
            judul = judul,
            plainText = plain,
            htmlContent = html,
            imagePaths = imagePaths,
            fileAttachments = fileAttachments
        )
    }

    // Dialog Konfirmasi Simpan Edit Catatan
    if (showConfirmSaveEdit) {
        AlertDialog(
            onDismissRequest = { showConfirmSaveEdit = false },
            title = { Text("Simpan Perubahan Catatan?", fontWeight = FontWeight.Bold) },
            text = { Text("Apakah Anda yakin ingin menyimpan pembaruan pada catatan \"$judul\"?") },
            confirmButton = {
                Button(onClick = {
                    showConfirmSaveEdit = false
                    executeSave()
                }) { Text("Ya, Simpan") }
            },
            dismissButton = {
                TextButton(onClick = { showConfirmSaveEdit = false }) { Text("Batal") }
            }
        )
    }

    // Dialog Konfirmasi Hapus Catatan
    if (showConfirmDelete) {
        AlertDialog(
            onDismissRequest = { showConfirmDelete = false },
            title = { Text("Hapus Catatan?", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.error) },
            text = { Text("Catatan \"$judul\" beserta lampirannya akan dihapus permanen.") },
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

    val textColorOnSurface = MaterialTheme.colorScheme.onSurface.toArgb()
    val hintColorOnSurface = MaterialTheme.colorScheme.onSurfaceVariant.toArgb()

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = if (isEditMode) "Edit Catatan" else "Catatan Baru",
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.Rounded.ArrowBack, contentDescription = "Kembali")
                    }
                },
                actions = {
                    if (isEditMode) {
                        IconButton(onClick = { showConfirmDelete = true }) {
                            Icon(
                                Icons.Outlined.DeleteOutline,
                                contentDescription = "Hapus Catatan",
                                tint = MaterialTheme.colorScheme.error
                            )
                        }
                    }
                    Button(
                        onClick = {
                            if (isEditMode) {
                                showConfirmSaveEdit = true
                            } else {
                                executeSave()
                            }
                        },
                        enabled = judul.isNotBlank() && selectedKelasId >= 0,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.padding(end = 12.dp)
                    ) {
                        Icon(Icons.Rounded.Check, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Simpan", fontWeight = FontWeight.Bold)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                )
            )
        },
        bottomBar = {
            Surface(
                color = MaterialTheme.colorScheme.surface,
                tonalElevation = 4.dp,
                shadowElevation = 6.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .imePadding()
                    .navigationBarsPadding()
            ) {
                Column {
                    if (showTextColorPicker) {
                        ColorPaletteBar(
                            title = "Warna Teks:",
                            isBackground = false,
                            onSelectColor = { colorInt ->
                                richEditTextRef?.let { applyColorSpan(it, colorInt, isBackground = false) }
                                showTextColorPicker = false
                            },
                            onClearColor = {
                                richEditTextRef?.let { clearColorSpan(it, isBackground = false) }
                                showTextColorPicker = false
                            }
                        )
                    }

                    if (showBgColorPicker) {
                        ColorPaletteBar(
                            title = "Background Teks:",
                            isBackground = true,
                            onSelectColor = { colorInt ->
                                richEditTextRef?.let { applyColorSpan(it, colorInt, isBackground = true) }
                                showBgColorPicker = false
                            },
                            onClearColor = {
                                richEditTextRef?.let { clearColorSpan(it, isBackground = true) }
                                showBgColorPicker = false
                            }
                        )
                    }

                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))

                    LazyRow(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 8.dp, vertical = 6.dp),
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        // 1. Heading H1, H2, H3, H4
                        item {
                            Box {
                                FilterChip(
                                    selected = selectedHeading != HeadingOption.NORMAL,
                                    onClick = { headingMenuExpanded = true },
                                    label = {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Text(selectedHeading.label, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                                            Icon(Icons.Rounded.ArrowDropDown, contentDescription = null, modifier = Modifier.size(16.dp))
                                        }
                                    }
                                )
                                DropdownMenu(
                                    expanded = headingMenuExpanded,
                                    onDismissRequest = { headingMenuExpanded = false }
                                ) {
                                    HeadingOption.entries.forEach { opt ->
                                        DropdownMenuItem(
                                            text = {
                                                Text(
                                                    text = if (opt == HeadingOption.NORMAL) "Teks Normal" else "Heading ${opt.label.drop(1)} (${opt.label})",
                                                    fontWeight = if (opt != HeadingOption.NORMAL) FontWeight.Bold else FontWeight.Normal
                                                )
                                            },
                                            onClick = {
                                                selectedHeading = opt
                                                headingMenuExpanded = false
                                                richEditTextRef?.let { applyHeading(it, opt) }
                                            }
                                        )
                                    }
                                }
                            }
                        }

                        // 2. Bold, Italic, Underline
                        item {
                            ToolbarIconButton(
                                icon = Icons.Filled.FormatBold,
                                desc = "Bold",
                                onClick = { richEditTextRef?.let { toggleStyleSpan(it, Typeface.BOLD) } }
                            )
                        }
                        item {
                            ToolbarIconButton(
                                icon = Icons.Filled.FormatItalic,
                                desc = "Italic",
                                onClick = { richEditTextRef?.let { toggleStyleSpan(it, Typeface.ITALIC) } }
                            )
                        }
                        item {
                            ToolbarIconButton(
                                icon = Icons.Filled.FormatUnderlined,
                                desc = "Underline",
                                onClick = { richEditTextRef?.let { toggleUnderlineSpan(it) } }
                            )
                        }

                        // 3. Warna Teks & Background Teks
                        item {
                            ToolbarIconButton(
                                icon = Icons.Filled.FormatColorText,
                                desc = "Warna Teks",
                                tint = if (showTextColorPicker) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                                onClick = {
                                    showTextColorPicker = !showTextColorPicker
                                    showBgColorPicker = false
                                }
                            )
                        }
                        item {
                            ToolbarIconButton(
                                icon = Icons.Filled.FormatColorFill,
                                desc = "Background Teks",
                                tint = if (showBgColorPicker) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                                onClick = {
                                    showBgColorPicker = !showBgColorPicker
                                    showTextColorPicker = false
                                }
                            )
                        }

                        // 4. Justify (Kiri, Tengah, Kanan, Rata Kanan-Kiri)
                        item {
                            ToolbarIconButton(
                                icon = Icons.AutoMirrored.Filled.FormatAlignLeft,
                                desc = "Rata Kiri",
                                onClick = { richEditTextRef?.let { applyAlignment(it, Layout.Alignment.ALIGN_NORMAL, Gravity.START) } }
                            )
                        }
                        item {
                            ToolbarIconButton(
                                icon = Icons.Filled.FormatAlignCenter,
                                desc = "Rata Tengah",
                                onClick = { richEditTextRef?.let { applyAlignment(it, Layout.Alignment.ALIGN_CENTER, Gravity.CENTER_HORIZONTAL) } }
                            )
                        }
                        item {
                            ToolbarIconButton(
                                icon = Icons.AutoMirrored.Filled.FormatAlignRight,
                                desc = "Rata Kanan",
                                onClick = { richEditTextRef?.let { applyAlignment(it, Layout.Alignment.ALIGN_OPPOSITE, Gravity.END) } }
                            )
                        }
                        item {
                            ToolbarIconButton(
                                icon = Icons.Filled.FormatAlignJustify,
                                desc = "Rata Kanan Kiri",
                                onClick = { richEditTextRef?.let { applyJustify(it) } }
                            )
                        }

                        // 5. Tab (Indentasi / Sub-List Induk-Anak)
                        item {
                            ToolbarIconButton(
                                icon = Icons.AutoMirrored.Filled.FormatIndentIncrease,
                                desc = "Tab / Sub-List",
                                onClick = { richEditTextRef?.let { insertTab(it) } }
                            )
                        }

                        // 6. Smart List (Angka Berurut, Buletan, Strip)
                        item {
                            ToolbarIconButton(
                                icon = Icons.Filled.FormatListNumbered,
                                desc = "List Angka",
                                onClick = { richEditTextRef?.let { toggleOrApplyList(it, ListType.NUMBERED) } }
                            )
                        }
                        item {
                            ToolbarIconButton(
                                icon = Icons.AutoMirrored.Filled.FormatListBulleted,
                                desc = "List Buletan",
                                onClick = { richEditTextRef?.let { toggleOrApplyList(it, ListType.BULLET) } }
                            )
                        }
                        item {
                            AssistChip(
                                onClick = { richEditTextRef?.let { toggleOrApplyList(it, ListType.DASH) } },
                                label = { Text("- List", fontSize = 11.sp, fontWeight = FontWeight.Bold) }
                            )
                        }

                        // 7. Upload Gambar & Upload File
                        item {
                            ToolbarIconButton(
                                icon = Icons.Outlined.AddPhotoAlternate,
                                desc = "Upload Gambar",
                                tint = MaterialTheme.colorScheme.primary,
                                onClick = {
                                    imagePickerLauncher.launch(
                                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                    )
                                }
                            )
                        }
                        item {
                            ToolbarIconButton(
                                icon = Icons.Outlined.AttachFile,
                                desc = "Upload File",
                                tint = MaterialTheme.colorScheme.primary,
                                onClick = {
                                    filePickerLauncher.launch(arrayOf("*/*"))
                                }
                            )
                        }
                        item {
                            ToolbarIconButton(
                                icon = Icons.Rounded.Mic,
                                desc = "Voice to Text",
                                tint = MaterialTheme.colorScheme.primary,
                                onClick = launchVoiceToText
                            )
                        }
                    }
                }
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
                .padding(innerPadding)
                .padding(horizontal = 20.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Spacer(modifier = Modifier.height(4.dp))

            // PILIH KATEGORI: CATATAN UMUM ATAU MATA KULIAH
            val selectedKelasObj = state.availableKelas.find { it.id == selectedKelasId }
            val selectedKategoriLabel = if (selectedKelasId == 0) {
                "Catatan Umum (Belajar Mandiri)"
            } else {
                selectedKelasObj?.namaKelas ?: "Catatan Umum (Belajar Mandiri)"
            }

            ExposedDropdownMenuBox(
                expanded = kelasDropdownExpanded,
                onExpandedChange = { kelasDropdownExpanded = !kelasDropdownExpanded }
            ) {
                OutlinedTextField(
                    value = selectedKategoriLabel,
                    onValueChange = {},
                    readOnly = true,
                    label = { Text("Kategori / Mata Kuliah") },
                    leadingIcon = {
                        Icon(
                            imageVector = if (selectedKelasId == 0) Icons.Outlined.AutoStories else Icons.Outlined.MenuBook,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(20.dp)
                        )
                    },
                    trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = kelasDropdownExpanded) },
                    shape = RoundedCornerShape(14.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        unfocusedContainerColor = MaterialTheme.colorScheme.surface,
                        focusedContainerColor = MaterialTheme.colorScheme.surface
                    ),
                    modifier = Modifier
                        .menuAnchor()
                        .fillMaxWidth()
                )
                ExposedDropdownMenu(
                    expanded = kelasDropdownExpanded,
                    onDismissRequest = { kelasDropdownExpanded = false }
                ) {
                    // Opsi Catatan Umum selalu tersedia
                    DropdownMenuItem(
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Outlined.AutoStories,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(18.dp)
                            )
                        },
                        text = {
                            Text(
                                text = "Catatan Umum (Belajar Mandiri)",
                                fontWeight = if (selectedKelasId == 0) FontWeight.Bold else FontWeight.Normal
                            )
                        },
                        onClick = {
                            selectedKelasId = 0
                            kelasDropdownExpanded = false
                        }
                    )

                    if (state.availableKelas.isNotEmpty()) {
                        HorizontalDivider()
                        state.availableKelas.forEach { kelasItem ->
                            DropdownMenuItem(
                                leadingIcon = {
                                    Icon(
                                        imageVector = Icons.Outlined.MenuBook,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(18.dp)
                                    )
                                },
                                text = {
                                    Text(
                                        text = "${kelasItem.namaKelas} (${kelasItem.semester})",
                                        fontWeight = if (selectedKelasId == kelasItem.id) FontWeight.Bold else FontWeight.Normal
                                    )
                                },
                                onClick = {
                                    selectedKelasId = kelasItem.id
                                    kelasDropdownExpanded = false
                                }
                            )
                        }
                    }
                }
            }

            // INPUT JUDUL CATATAN
            OutlinedTextField(
                value = judul,
                onValueChange = { judul = it },
                placeholder = {
                    Text(
                        if (selectedKelasId == 0) "Judul Catatan Umum..." else "Judul Catatan Kuliah...",
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold
                    )
                },
                textStyle = LocalTextStyle.current.copy(
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold
                ),
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    unfocusedContainerColor = MaterialTheme.colorScheme.surface,
                    focusedContainerColor = MaterialTheme.colorScheme.surface,
                    unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
                ),
                modifier = Modifier.fillMaxWidth()
            )

            // RUANG KETIK RICH TEXT YANG LUAS
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .defaultMinSize(minHeight = 340.dp)
            ) {
                AndroidView(
                    factory = { ctx ->
                        EditText(ctx).apply {
                            background = null
                            gravity = Gravity.TOP or Gravity.START
                            hint = "Tulis catatan belajarmu di sini secara leluasa...\nGunakan toolbar di bawah untuk Heading, Bold, List, Warna, atau lampirkan gambar & file."
                            setTextSize(TypedValue.COMPLEX_UNIT_SP, 15f)
                            setTextColor(textColorOnSurface)
                            setHintTextColor(hintColorOnSurface)
                            setPadding(40, 36, 40, 48)
                            minLines = 14
                            isVerticalScrollBarEnabled = false
                            attachSmartListWatcher(this)
                            richEditTextRef = this
                        }
                    },
                    update = { et ->
                        et.setTextColor(textColorOnSurface)
                        et.setHintTextColor(hintColorOnSurface)
                        if (richEditTextRef == null) {
                            richEditTextRef = et
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .defaultMinSize(minHeight = 340.dp)
                )
            }

            // PREVIEW LAMPIRAN GAMBAR (Klik untuk memperbesar)
            if (imagePaths.isNotEmpty()) {
                Text(
                    text = "Lampiran Gambar (${imagePaths.size})",
                    fontSize = 14.sp,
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
                                .size(110.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(12.dp))
                                .clickable { previewImagePath = path }
                        ) {
                            if (bmp != null) {
                                Image(
                                    bitmap = bmp,
                                    contentDescription = "Lampiran Gambar",
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize()
                                )
                            }
                            Surface(
                                onClick = { imagePaths = imagePaths - path },
                                shape = CircleShape,
                                color = Color.Black.copy(alpha = 0.65f),
                                modifier = Modifier
                                    .align(Alignment.TopEnd)
                                    .padding(6.dp)
                                    .size(24.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        Icons.Rounded.Close,
                                        contentDescription = "Hapus Gambar",
                                        tint = Color.White,
                                        modifier = Modifier.size(14.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // PREVIEW LAMPIRAN FILE DOKUMEN (Klik untuk membuka dengan aplikasi eksternal)
            if (fileAttachments.isNotEmpty()) {
                Text(
                    text = "Lampiran File (${fileAttachments.size})",
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    fileAttachments.forEach { pair ->
                        val (fileName, filePath) = pair
                        Surface(
                            onClick = { openAttachmentWithExternalApp(context, fileName, filePath) },
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    Icons.Outlined.InsertDriveFile,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(20.dp)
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
                                IconButton(
                                    onClick = { fileAttachments = fileAttachments - pair },
                                    modifier = Modifier.size(28.dp)
                                ) {
                                    Icon(
                                        Icons.Rounded.Close,
                                        contentDescription = "Hapus File",
                                        tint = MaterialTheme.colorScheme.error,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(24.dp))
        }
    }
}

@Composable
private fun ToolbarIconButton(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    desc: String,
    tint: Color = MaterialTheme.colorScheme.onSurface,
    onClick: () -> Unit
) {
    IconButton(onClick = onClick, modifier = Modifier.size(36.dp)) {
        Icon(imageVector = icon, contentDescription = desc, tint = tint, modifier = Modifier.size(20.dp))
    }
}

@Composable
private fun ColorPaletteBar(
    title: String,
    isBackground: Boolean,
    onSelectColor: (Int) -> Unit,
    onClearColor: () -> Unit
) {
    val palette = if (isBackground) {
        listOf(
            Color(0xFFFEF08A),
            Color(0xFFBBF7D0),
            Color(0xFFBAE6FD),
            Color(0xFFFBCFE8),
            Color(0xFFE9D5FF),
            Color(0xFFFED7AA)
        )
    } else {
        listOf(
            Color(0xFFEF4444),
            Color(0xFF2563EB),
            Color(0xFF16A34A),
            Color(0xFFD97706),
            Color(0xFF9333EA),
            Color(0xFF0D9488)
        )
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text(text = title, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
        palette.forEach { color ->
            Box(
                modifier = Modifier
                    .size(24.dp)
                    .clip(CircleShape)
                    .background(color)
                    .border(1.dp, MaterialTheme.colorScheme.outlineVariant, CircleShape)
                    .clickable { onSelectColor(color.toArgb()) }
            )
        }
        Spacer(modifier = Modifier.weight(1f))
        TextButton(onClick = onClearColor, contentPadding = PaddingValues(horizontal = 8.dp)) {
            Text("Reset", fontSize = 11.sp)
        }
    }
}

// --- HELPER FORMATTING RICH TEXT & SMART LIST ---

private val NUMBER_PREFIX_REGEX = Regex("""^(\s*)(\d+)\.\s""")
private val BULLET_PREFIX_REGEX = Regex("""^(\s*)•\s""")
private val DASH_PREFIX_REGEX = Regex("""^(\s*)-\s""")

private data class ParsedListLine(
    val indent: String,
    val type: ListType,
    val number: Int?,
    val prefixLength: Int,
    val content: String
)

private fun parseListLine(line: String): ParsedListLine? {
    NUMBER_PREFIX_REGEX.find(line)?.let { match ->
        val indent = match.groupValues[1]
        val num = match.groupValues[2].toIntOrNull() ?: 1
        val prefixLen = match.value.length
        return ParsedListLine(indent, ListType.NUMBERED, num, prefixLen, line.substring(prefixLen))
    }
    BULLET_PREFIX_REGEX.find(line)?.let { match ->
        val indent = match.groupValues[1]
        val prefixLen = match.value.length
        return ParsedListLine(indent, ListType.BULLET, null, prefixLen, line.substring(prefixLen))
    }
    DASH_PREFIX_REGEX.find(line)?.let { match ->
        val indent = match.groupValues[1]
        val prefixLen = match.value.length
        return ParsedListLine(indent, ListType.DASH, null, prefixLen, line.substring(prefixLen))
    }
    return null
}

private fun toggleOrApplyList(editText: EditText, targetType: ListType) {
    val editable: Editable = editText.text ?: return
    val textStr = editable.toString()
    val cursor = editText.selectionStart.coerceAtLeast(0)
    val lineStart = textStr.lastIndexOf('\n', (cursor - 1).coerceAtLeast(0)).let { if (it == -1) 0 else it + 1 }
    val lineEnd = textStr.indexOf('\n', cursor).let { if (it == -1) textStr.length else it }
    val currentLine = textStr.substring(lineStart, lineEnd)
    val parsed = parseListLine(currentLine)

    if (parsed != null) {
        if (parsed.type == targetType) {
            editable.replace(lineStart, lineStart + parsed.prefixLength, parsed.indent)
        } else {
            val newPrefix = when (targetType) {
                ListType.NUMBERED -> "${parsed.indent}${detectNextNumberForIndent(textStr, lineStart, parsed.indent)}. "
                ListType.BULLET -> "${parsed.indent}• "
                ListType.DASH -> "${parsed.indent}- "
            }
            editable.replace(lineStart, lineStart + parsed.prefixLength, newPrefix)
        }
        return
    }

    val leadingSpaces = currentLine.takeWhile { it == ' ' }
    val newPrefix = when (targetType) {
        ListType.NUMBERED -> "${leadingSpaces}${detectNextNumberForIndent(textStr, lineStart, leadingSpaces)}. "
        ListType.BULLET -> "${leadingSpaces}• "
        ListType.DASH -> "${leadingSpaces}- "
    }
    editable.replace(lineStart, lineStart + leadingSpaces.length, newPrefix)
}

private fun detectNextNumberForIndent(fullText: String, currentLineStart: Int, targetIndent: String): Int {
    if (currentLineStart <= 0) return 1
    val prevLineEnd = currentLineStart - 1
    val prevLineStart = fullText.lastIndexOf('\n', (prevLineEnd - 1).coerceAtLeast(0)).let { if (it == -1) 0 else it + 1 }
    if (prevLineStart > prevLineEnd) return 1

    val prevLine = fullText.substring(prevLineStart, prevLineEnd)
    val prevParsed = parseListLine(prevLine)
    return if (prevParsed != null && prevParsed.type == ListType.NUMBERED && prevParsed.indent == targetIndent) {
        (prevParsed.number ?: 0) + 1
    } else {
        1
    }
}

private fun attachSmartListWatcher(editText: EditText) {
    editText.addTextChangedListener(object : TextWatcher {
        private var isInternalChange = false
        private var justInsertedNewlineAt = -1

        override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}

        override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
            if (isInternalChange || s == null) return
            if (count == 1 && start < s.length && s[start] == '\n') {
                justInsertedNewlineAt = start
            } else {
                justInsertedNewlineAt = -1
            }
        }

        override fun afterTextChanged(s: Editable?) {
            if (isInternalChange || s == null || justInsertedNewlineAt < 0) return
            val newlinePos = justInsertedNewlineAt
            justInsertedNewlineAt = -1

            val textStr = s.toString()
            val prevLineStart = textStr.lastIndexOf('\n', (newlinePos - 1).coerceAtLeast(0))
                .let { if (it == -1) 0 else it + 1 }
            if (prevLineStart > newlinePos) return

            val prevLine = textStr.substring(prevLineStart, newlinePos)
            val parsed = parseListLine(prevLine) ?: return

            isInternalChange = true
            try {
                if (parsed.content.isBlank()) {
                    s.delete(prevLineStart, newlinePos + 1)
                } else {
                    val nextPrefix = when (parsed.type) {
                        ListType.NUMBERED -> "${parsed.indent}${(parsed.number ?: 1) + 1}. "
                        ListType.BULLET -> "${parsed.indent}• "
                        ListType.DASH -> "${parsed.indent}- "
                    }
                    val insertPos = (newlinePos + 1).coerceAtMost(s.length)
                    s.insert(insertPos, nextPrefix)
                }
            } finally {
                isInternalChange = false
            }
        }
    })
}

private fun insertTab(editText: EditText) {
    val editable: Editable = editText.text ?: return
    val textStr = editable.toString()
    val cursor = editText.selectionStart.coerceAtLeast(0)
    val lineStart = textStr.lastIndexOf('\n', (cursor - 1).coerceAtLeast(0)).let { if (it == -1) 0 else it + 1 }
    val lineEnd = textStr.indexOf('\n', cursor).let { if (it == -1) textStr.length else it }
    val currentLine = textStr.substring(lineStart, lineEnd)
    val parsed = parseListLine(currentLine)

    if (parsed != null) {
        val childIndent = parsed.indent + "    "
        val childPrefix = when (parsed.type) {
            ListType.NUMBERED -> "${childIndent}1. "
            ListType.BULLET -> "${childIndent}• "
            ListType.DASH -> "${childIndent}- "
        }
        editable.replace(lineStart, lineStart + parsed.prefixLength, childPrefix)
    } else {
        editable.insert(cursor, "    ")
    }
}

private fun toggleStyleSpan(editText: EditText, style: Int) {
    val start = editText.selectionStart.coerceAtLeast(0)
    val end = editText.selectionEnd.coerceAtLeast(0)
    val editable: Editable = editText.text ?: return
    if (start == end) {
        editable.insert(start, " ")
        editable.setSpan(StyleSpan(style), start, start + 1, Spanned.SPAN_EXCLUSIVE_INCLUSIVE)
        return
    }
    val existing = editable.getSpans(start, end, StyleSpan::class.java).filter { it.style == style }
    if (existing.isNotEmpty()) {
        existing.forEach { editable.removeSpan(it) }
    } else {
        editable.setSpan(StyleSpan(style), start, end, Spanned.SPAN_EXCLUSIVE_INCLUSIVE)
    }
}

private fun toggleUnderlineSpan(editText: EditText) {
    val start = editText.selectionStart.coerceAtLeast(0)
    val end = editText.selectionEnd.coerceAtLeast(0)
    val editable: Editable = editText.text ?: return
    if (start == end) {
        editable.insert(start, " ")
        editable.setSpan(UnderlineSpan(), start, start + 1, Spanned.SPAN_EXCLUSIVE_INCLUSIVE)
        return
    }
    val existing = editable.getSpans(start, end, UnderlineSpan::class.java)
    if (existing.isNotEmpty()) {
        existing.forEach { editable.removeSpan(it) }
    } else {
        editable.setSpan(UnderlineSpan(), start, end, Spanned.SPAN_EXCLUSIVE_INCLUSIVE)
    }
}

private fun applyHeading(editText: EditText, heading: HeadingOption) {
    val editable: Editable = editText.text ?: return
    val textStr = editable.toString()
    val cursor = editText.selectionStart.coerceAtLeast(0)
    val lineStart = textStr.lastIndexOf('\n', (cursor - 1).coerceAtLeast(0)).let { if (it == -1) 0 else it + 1 }
    val lineEnd = textStr.indexOf('\n', cursor).let { if (it == -1) textStr.length else it }

    if (lineStart >= lineEnd) return

    editable.getSpans(lineStart, lineEnd, RelativeSizeSpan::class.java).forEach { editable.removeSpan(it) }
    if (heading != HeadingOption.NORMAL) {
        editable.setSpan(RelativeSizeSpan(heading.scale), lineStart, lineEnd, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
        editable.setSpan(StyleSpan(Typeface.BOLD), lineStart, lineEnd, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
    }
}

private fun applyColorSpan(editText: EditText, colorInt: Int, isBackground: Boolean) {
    val start = editText.selectionStart.coerceAtLeast(0)
    val end = editText.selectionEnd.coerceAtLeast(0)
    val editable: Editable = editText.text ?: return
    if (start == end) return

    if (isBackground) {
        editable.getSpans(start, end, BackgroundColorSpan::class.java).forEach { editable.removeSpan(it) }
        editable.setSpan(BackgroundColorSpan(colorInt), start, end, Spanned.SPAN_EXCLUSIVE_INCLUSIVE)
    } else {
        editable.getSpans(start, end, ForegroundColorSpan::class.java).forEach { editable.removeSpan(it) }
        editable.setSpan(ForegroundColorSpan(colorInt), start, end, Spanned.SPAN_EXCLUSIVE_INCLUSIVE)
    }
}

private fun clearColorSpan(editText: EditText, isBackground: Boolean) {
    val start = editText.selectionStart.coerceAtLeast(0)
    val end = editText.selectionEnd.coerceAtLeast(0)
    val editable: Editable = editText.text ?: return
    if (start == end) return

    if (isBackground) {
        editable.getSpans(start, end, BackgroundColorSpan::class.java).forEach { editable.removeSpan(it) }
    } else {
        editable.getSpans(start, end, ForegroundColorSpan::class.java).forEach { editable.removeSpan(it) }
    }
}

private fun applyAlignment(editText: EditText, alignment: Layout.Alignment, fallbackGravity: Int) {
    val editable: Editable = editText.text ?: return
    val textStr = editable.toString()
    val cursor = editText.selectionStart.coerceAtLeast(0)
    val lineStart = textStr.lastIndexOf('\n', (cursor - 1).coerceAtLeast(0)).let { if (it == -1) 0 else it + 1 }
    val lineEnd = textStr.indexOf('\n', cursor).let { if (it == -1) textStr.length else it }

    editText.gravity = Gravity.TOP or fallbackGravity
    if (lineStart < lineEnd) {
        editable.getSpans(lineStart, lineEnd, AlignmentSpan::class.java).forEach { editable.removeSpan(it) }
        editable.setSpan(AlignmentSpan.Standard(alignment), lineStart, lineEnd, Spanned.SPAN_INCLUSIVE_INCLUSIVE)
    }
}

private fun applyJustify(editText: EditText) {
    if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.Q) {
        editText.justificationMode = android.graphics.text.LineBreaker.JUSTIFICATION_MODE_INTER_WORD
    } else if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.O) {
        @Suppress("WrongConstant")
        editText.justificationMode = 1
    }
    applyAlignment(editText, Layout.Alignment.ALIGN_NORMAL, Gravity.START)
}