package app.project.nugaskuy.ui.asisten

import android.app.Activity
import android.content.Intent
import android.speech.RecognizerIntent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.project.nugaskuy.R
import app.project.nugaskuy.ui.components.exportCatatanToPdfAndShare
import java.text.SimpleDateFormat
import java.util.*

private val ASISTEN_HARI_OPTIONS = listOf(
    Calendar.MONDAY to "Sen",
    Calendar.TUESDAY to "Sel",
    Calendar.WEDNESDAY to "Rab",
    Calendar.THURSDAY to "Kam",
    Calendar.FRIDAY to "Jum",
    Calendar.SATURDAY to "Sab",
    Calendar.SUNDAY to "Min"
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AsistenScreen(
    viewModel: AsistenViewModel,
    onBack: () -> Unit,
    onNavigateAction: (AsistenAction) -> Unit
) {
    val context = LocalContext.current
    val messages by viewModel.messages.collectAsState()
    val pendingAction by viewModel.pendingNavAction.collectAsState()
    val exportCatatanEvent by viewModel.exportCatatanEvent.collectAsState()
    val showTambahAgendaDialog by viewModel.showTambahAgendaDialog.collectAsState()
    var inputText by remember { mutableStateOf("") }
    val listState = rememberLazyListState()

    val quickChips = listOf(
        // Hari Ini, Agenda & Kalender
        "Aktivitas Hari Ini",
        "Daftar Agenda",
        "Agenda Rutinan",
        "Tambah Agenda",
        "Buka Kalender",
        "Tips Produktif",

        // Kelas & Tugas
        "Daftar Kelas",
        "Daftar Tugas",
        "Tugas Hari Ini",
        "Tugas Besok",
        "Tugas Terlewat",
        "Jadwal Hari Ini",
        "Jadwal Besok",
        "Statistik Tugas",

        // Catatan & Lampiran
        "Daftar Catatan",
        "Catatan Umum",
        "Lampiran PDF",
        "Ekspor Catatan",

        // Aksi Cepat
        "Tambah Kelas",
        "Tambah Tugas",
        "Tambah Catatan",
        "Selesaikan Tugas",
        "Mulai Fokus",
        "Rekap Fokus",
        "Cek Notifikasi",
        "Tandai Semua Dibaca",

        // Panduan & Bantuan
        "Fitur NugasYuk",
        "Cara Pakai Pomodoro",
        "Mode Gelap",
        "Tentang NugasYuk",
        "Laporkan Bug"
    )

    val voiceLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            val spoken = result.data
                ?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)
                ?.firstOrNull()
            if (!spoken.isNullOrBlank()) {
                inputText = spoken
                viewModel.sendMessage(spoken)
                inputText = ""
            }
        }
    }

    LaunchedEffect(pendingAction) {
        pendingAction?.let { action ->
            onNavigateAction(action)
            viewModel.clearPendingAction()
        }
    }

    LaunchedEffect(exportCatatanEvent) {
        val payload = exportCatatanEvent ?: return@LaunchedEffect
        exportCatatanToPdfAndShare(context, payload.first, payload.second)
        viewModel.clearExportCatatanEvent()
    }

    LaunchedEffect(messages.size) {
        if (messages.isNotEmpty()) {
            listState.animateScrollToItem(messages.lastIndex)
        }
    }

    if (showTambahAgendaDialog) {
        AsistenTambahAgendaDialog(
            onDismiss = { viewModel.dismissTambahAgendaDialog() },
            onSave = { judul, kategori, tanggalMillis, catatan, isRutinan, hariRutinan ->
                viewModel.tambahAgenda(judul, kategori, tanggalMillis, catatan, isRutinan, hariRutinan)
            }
        )
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Image(
                            painter = painterResource(id = R.drawable.ic_nugasyuk),
                            contentDescription = "Logo NugasYuk",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .size(28.dp)
                                .clip(CircleShape)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Asisten NugasYuk!", fontWeight = FontWeight.SemiBold)
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Kembali")
                    }
                }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .imePadding()
        ) {
            LazyColumn(
                state = listState,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                contentPadding = PaddingValues(vertical = 12.dp)
            ) {
                items(messages, key = { it.id }) { msg ->
                    ChatBubbleItem(
                        message = msg,
                        onActionClick = { viewModel.executeAction(it) }
                    )
                }
            }

            // Quick Chips
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 12.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                quickChips.forEach { label ->
                    AssistChip(
                        onClick = { viewModel.sendMessage(label) },
                        label = { Text(label) },
                        leadingIcon = {
                            Image(
                                painter = painterResource(id = R.drawable.ic_nugasyuk),
                                contentDescription = "Ikon NugasYuk",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .size(AssistChipDefaults.IconSize)
                                    .clip(CircleShape)
                            )
                        }
                    )
                }
            }

            // Input Bar + Voice Mic
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedTextField(
                    value = inputText,
                    onValueChange = { inputText = it },
                    modifier = Modifier.weight(1f),
                    placeholder = { Text("Tanya jadwal, agenda, catatan, tips...") },
                    singleLine = true,
                    shape = RoundedCornerShape(24.dp),
                    trailingIcon = {
                        IconButton(
                            onClick = {
                                val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                                    putExtra(
                                        RecognizerIntent.EXTRA_LANGUAGE_MODEL,
                                        RecognizerIntent.LANGUAGE_MODEL_FREE_FORM
                                    )
                                    putExtra(RecognizerIntent.EXTRA_LANGUAGE, Locale("id", "ID"))
                                    putExtra(RecognizerIntent.EXTRA_PROMPT, "Tanyakan ke Asisten NugasYuk!")
                                }
                                runCatching { voiceLauncher.launch(intent) }
                            }
                        ) {
                            Icon(Icons.Default.Mic, contentDescription = "Tanya pakai suara")
                        }
                    }
                )
                Spacer(modifier = Modifier.width(8.dp))
                FilledIconButton(
                    onClick = {
                        viewModel.sendMessage(inputText)
                        inputText = ""
                    }
                ) {
                    Icon(Icons.AutoMirrored.Filled.Send, contentDescription = "Kirim")
                }
            }
        }
    }
}

@Composable
private fun ChatBubbleItem(
    message: ChatMessage,
    onActionClick: (AsistenAction) -> Unit
) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = if (message.isUser) Alignment.End else Alignment.Start
    ) {
        Surface(
            color = if (message.isUser) {
                MaterialTheme.colorScheme.primary
            } else {
                MaterialTheme.colorScheme.surfaceVariant
            },
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier.widthIn(max = 300.dp)
        ) {
            Text(
                text = message.text,
                color = if (message.isUser) {
                    MaterialTheme.colorScheme.onPrimary
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                },
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                style = MaterialTheme.typography.bodyMedium
            )
        }

        if (message.cards.isNotEmpty()) {
            Spacer(modifier = Modifier.height(6.dp))
            Column(
                verticalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.fillMaxWidth(0.92f)
            ) {
                message.cards.forEach { card ->
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onActionClick(card.action) },
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = card.title,
                                    fontWeight = FontWeight.SemiBold,
                                    style = MaterialTheme.typography.bodyMedium,
                                    modifier = Modifier.weight(1f)
                                )
                                card.badge?.let { badge ->
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = badge,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (badge == "Hapus" || badge == "Terlewat") {
                                            MaterialTheme.colorScheme.error
                                        } else {
                                            MaterialTheme.colorScheme.primary
                                        }
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = card.subtitle,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }

        if (message.quickActions.isNotEmpty()) {
            Spacer(modifier = Modifier.height(6.dp))
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                message.quickActions.forEach { (label, action) ->
                    val isDestructive = label.contains("Hapus", ignoreCase = true)
                    OutlinedButton(
                        onClick = { onActionClick(action) },
                        shape = RoundedCornerShape(20.dp),
                        border = if (isDestructive) {
                            BorderStroke(1.dp, MaterialTheme.colorScheme.error)
                        } else {
                            ButtonDefaults.outlinedButtonBorder
                        },
                        colors = if (isDestructive) {
                            ButtonDefaults.outlinedButtonColors(
                                contentColor = MaterialTheme.colorScheme.error
                            )
                        } else {
                            ButtonDefaults.outlinedButtonColors()
                        },
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp)
                    ) {
                        Text(label, style = MaterialTheme.typography.labelMedium)
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AsistenTambahAgendaDialog(
    onDismiss: () -> Unit,
    onSave: (
        judul: String,
        kategori: String,
        tanggalMillis: Long,
        catatan: String,
        isRutinan: Boolean,
        hariRutinan: String
    ) -> Unit
) {
    var judul by remember { mutableStateOf("") }
    var kategori by remember { mutableStateOf("PRIBADI") }
    var catatan by remember { mutableStateOf("") }
    var isRutinan by remember { mutableStateOf(false) }
    var selectedHari by remember { mutableStateOf(setOf(Calendar.MONDAY)) }
    var selectedTanggalMillis by remember {
        mutableLongStateOf(
            Calendar.getInstance().apply {
                add(Calendar.HOUR_OF_DAY, 1)
                set(Calendar.MINUTE, 0)
                set(Calendar.SECOND, 0)
            }.timeInMillis
        )
    }
    var showDatePicker by remember { mutableStateOf(false) }
    var showTimePicker by remember { mutableStateOf(false) }

    val dateShortFmt = remember { SimpleDateFormat("dd MMM yyyy", Locale("id", "ID")) }
    val timeFmt = remember { SimpleDateFormat("HH.mm", Locale("id", "ID")) }

    if (showDatePicker) {
        val datePickerState = rememberDatePickerState(initialSelectedDateMillis = selectedTanggalMillis)
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(onClick = {
                    datePickerState.selectedDateMillis?.let { pickedUtc ->
                        val utcCal = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
                            timeInMillis = pickedUtc
                        }
                        val localCal = Calendar.getInstance().apply {
                            timeInMillis = selectedTanggalMillis
                            set(Calendar.YEAR, utcCal.get(Calendar.YEAR))
                            set(Calendar.MONTH, utcCal.get(Calendar.MONTH))
                            set(Calendar.DAY_OF_MONTH, utcCal.get(Calendar.DAY_OF_MONTH))
                        }
                        selectedTanggalMillis = localCal.timeInMillis
                    }
                    showDatePicker = false
                }) { Text("Pilih") }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) { Text("Batal") }
            }
        ) {
            DatePicker(state = datePickerState)
        }
    }

    if (showTimePicker) {
        val currentCal = Calendar.getInstance().apply { timeInMillis = selectedTanggalMillis }
        val timePickerState = rememberTimePickerState(
            initialHour = currentCal.get(Calendar.HOUR_OF_DAY),
            initialMinute = currentCal.get(Calendar.MINUTE),
            is24Hour = true
        )
        AlertDialog(
            onDismissRequest = { showTimePicker = false },
            title = { Text("Pilih Jam Agenda", fontWeight = FontWeight.Bold) },
            text = { TimePicker(state = timePickerState) },
            confirmButton = {
                TextButton(onClick = {
                    val updated = Calendar.getInstance().apply {
                        timeInMillis = selectedTanggalMillis
                        set(Calendar.HOUR_OF_DAY, timePickerState.hour)
                        set(Calendar.MINUTE, timePickerState.minute)
                        set(Calendar.SECOND, 0)
                    }
                    selectedTanggalMillis = updated.timeInMillis
                    showTimePicker = false
                }) { Text("Pilih") }
            },
            dismissButton = {
                TextButton(onClick = { showTimePicker = false }) { Text("Batal") }
            }
        )
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Tambah Agenda Baru", fontWeight = FontWeight.Bold) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = judul,
                    onValueChange = { judul = it },
                    label = { Text("Judul Agenda") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                Text("Kategori", fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    listOf("UH" to "UH", "UTS" to "UTS", "UAS" to "UAS", "PRIBADI" to "(pribadi)").forEach { (key, lbl) ->
                        FilterChip(
                            selected = kategori == key,
                            onClick = { kategori = key },
                            label = { Text(lbl, fontSize = 11.sp, maxLines = 1, softWrap = false) }
                        )
                    }
                }

                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 6.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Rutinan Mingguan", fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                            Text(
                                "Otomatis berulang di hari yang dipilih",
                                fontSize = 11.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(checked = isRutinan, onCheckedChange = { isRutinan = it })
                    }
                }

                if (isRutinan) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        ASISTEN_HARI_OPTIONS.forEach { (dayConst, label) ->
                            val selected = selectedHari.contains(dayConst)
                            FilterChip(
                                selected = selected,
                                onClick = {
                                    selectedHari = if (selected) {
                                        if (selectedHari.size > 1) selectedHari - dayConst else selectedHari
                                    } else {
                                        selectedHari + dayConst
                                    }
                                },
                                label = { Text(label, fontSize = 11.sp) }
                            )
                        }
                    }
                    OutlinedButton(
                        onClick = { showTimePicker = true },
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Outlined.Schedule, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(timeFmt.format(Date(selectedTanggalMillis)), fontSize = 12.sp)
                    }
                } else {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = { showDatePicker = true },
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.weight(1.3f)
                        ) {
                            Icon(Icons.Outlined.CalendarMonth, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(dateShortFmt.format(Date(selectedTanggalMillis)), fontSize = 12.sp, maxLines = 1)
                        }
                        OutlinedButton(
                            onClick = { showTimePicker = true },
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Outlined.Schedule, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(timeFmt.format(Date(selectedTanggalMillis)), fontSize = 12.sp, maxLines = 1)
                        }
                    }
                }

                OutlinedTextField(
                    value = catatan,
                    onValueChange = { catatan = it },
                    label = { Text("Catatan / Materi (Opsional)") },
                    minLines = 2,
                    maxLines = 3,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val hariCsv = selectedHari.sorted().joinToString(",")
                    onSave(judul, kategori, selectedTanggalMillis, catatan, isRutinan, hariCsv)
                },
                enabled = judul.isNotBlank() && (!isRutinan || selectedHari.isNotEmpty())
            ) {
                Text("Tambah")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Batal") }
        }
    )
}