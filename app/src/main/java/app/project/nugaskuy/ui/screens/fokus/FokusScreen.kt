package app.project.nugaskuy.ui.screens.fokus

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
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
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.hilt.navigation.compose.hiltViewModel
import app.project.nugaskuy.data.local.entity.CatatanEntity
import app.project.nugaskuy.ui.components.CoachMarkTargetId
import app.project.nugaskuy.ui.components.KelasColorOption
import app.project.nugaskuy.ui.components.LocalCoachMarkState
import app.project.nugaskuy.ui.components.coachMarkTarget
import app.project.nugaskuy.ui.theme.LabelGreen
import app.project.nugaskuy.ui.theme.LabelGreenBg
import java.text.SimpleDateFormat
import java.util.*
import app.project.nugaskuy.ui.components.exportCatatanToPdfAndShare

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun FokusScreen(
    onOpenCatatanDetail: (kelasId: Int, catatanId: Int) -> Unit,
    onOpenCatatanEditor: (kelasId: Int, catatanId: Int?) -> Unit,
    viewModel: FokusViewModel = hiltViewModel()
) {
    val context = LocalContext.current
    val state by viewModel.uiState.collectAsState()
    val listState = rememberLazyListState()
    val coachMarkState = LocalCoachMarkState.current

    // Auto-scroll ke bagian Catatan Cepat (item index 4) saat Coach Mark masuk Langkah 5
    LaunchedEffect(coachMarkState?.currentStep) {
        if (coachMarkState?.currentStep == 5) {
            listState.animateScrollToItem(index = 4)
        } else if (coachMarkState?.currentStep == 4) {
            listState.animateScrollToItem(index = 0)
        }
    }

    var showDurationDialog by remember { mutableStateOf(false) }
    var showKelasSelectorSheet by remember { mutableStateOf(false) }
    var showConfirmReset by remember { mutableStateOf(false) }
    var catatanToDelete by remember { mutableStateOf<CatatanEntity?>(null) }
    var sortMenuExpanded by remember { mutableStateOf(false) }
    var filterKelasMenuExpanded by remember { mutableStateOf(false) }

    // Launcher Izin Notifikasi Android 13+
    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { _ ->
        viewModel.toggleStartPause()
    }

    val onStartOrPauseClicked = {
        if (!state.isRunning && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (granted) {
                viewModel.toggleStartPause()
            } else {
                notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        } else {
            viewModel.toggleStartPause()
        }
    }

    // Dialog Atur Pomodoro (Atur Sesi, Durasi Sesi Fokus, Durasi Istirahat, & Pengingat Suara)
    if (showDurationDialog) {
        var tempSessions by remember { mutableIntStateOf(state.maxCycles) }
        var tempFocus by remember { mutableIntStateOf(state.focusDurationMinutes) }
        var tempBreak by remember { mutableIntStateOf(state.breakDurationMinutes) }
        var tempVoiceReminder by remember { mutableStateOf(state.isVoiceReminderEnabled) }

        AlertDialog(
            onDismissRequest = { showDurationDialog = false },
            title = { Text("Atur Pomodoro", fontWeight = FontWeight.Bold) },
            text = {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 300.dp)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("Atur Sesi", fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            listOf(1, 2, 3, 4).forEach { count ->
                                FilterChip(
                                    selected = tempSessions == count,
                                    onClick = { tempSessions = count },
                                    label = { Text("$count Sesi", fontSize = 12.sp) }
                                )
                            }
                        }
                    }

                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("Durasi Sesi Fokus", fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            listOf(15, 25, 45, 60).forEach { mins ->
                                FilterChip(
                                    selected = tempFocus == mins,
                                    onClick = { tempFocus = mins },
                                    label = { Text("${mins}m", fontSize = 12.sp) }
                                )
                            }
                        }
                    }

                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("Durasi Istirahat", fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            listOf(5, 10, 15).forEach { mins ->
                                FilterChip(
                                    selected = tempBreak == mins,
                                    onClick = { tempBreak = mins },
                                    label = { Text("${mins}m", fontSize = 12.sp) }
                                )
                            }
                        }
                    }

                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Pengingat Suara Berkala",
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = "Suara mulai, sisa waktu & selesai",
                                fontSize = 11.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(
                            checked = tempVoiceReminder,
                            onCheckedChange = { tempVoiceReminder = it }
                        )
                    }
                }
            },
            confirmButton = {
                Button(onClick = {
                    viewModel.setPomodoroSettings(
                        totalSessions = tempSessions,
                        focusMins = tempFocus,
                        breakMins = tempBreak,
                        voiceReminderEnabled = tempVoiceReminder
                    )
                    showDurationDialog = false
                }) { Text("Terapkan") }
            },
            dismissButton = {
                TextButton(onClick = { showDurationDialog = false }) { Text("Batal") }
            }
        )
    }

    // Dialog Konfirmasi Atur Ulang Timer
    if (showConfirmReset) {
        AlertDialog(
            onDismissRequest = { showConfirmReset = false },
            title = { Text("Atur Ulang Timer?", fontWeight = FontWeight.Bold) },
            text = { Text("Waktu sesi saat ini akan dikembalikan ke awal.") },
            confirmButton = {
                Button(onClick = {
                    viewModel.resetTimer()
                    showConfirmReset = false
                }) { Text("Ya, Atur Ulang") }
            },
            dismissButton = {
                TextButton(onClick = { showConfirmReset = false }) { Text("Batal") }
            }
        )
    }

    // Dialog Pilih Mata Kuliah Fokus (Scrollable untuk Portrait & Landscape)
    if (showKelasSelectorSheet) {
        AlertDialog(
            onDismissRequest = { showKelasSelectorSheet = false },
            title = { Text("Fokus untuk Mata Kuliah", fontWeight = FontWeight.Bold) },
            text = {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 240.dp)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Surface(
                        onClick = {
                            viewModel.selectKelasTarget(null)
                            showKelasSelectorSheet = false
                        },
                        shape = RoundedCornerShape(10.dp),
                        color = if (state.selectedKelas == null) MaterialTheme.colorScheme.primaryContainer
                        else MaterialTheme.colorScheme.surface,
                        border = BorderStroke(
                            1.dp,
                            if (state.selectedKelas == null) MaterialTheme.colorScheme.primary
                            else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
                        ),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "Belajar Umum (Tanpa Kelas Spesifik)",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Medium,
                            modifier = Modifier.padding(12.dp)
                        )
                    }

                    state.kelasList.forEach { kelasItem ->
                        val isSelected = state.selectedKelas?.id == kelasItem.id
                        Surface(
                            onClick = {
                                viewModel.selectKelasTarget(kelasItem)
                                showKelasSelectorSheet = false
                            },
                            shape = RoundedCornerShape(10.dp),
                            color = if (isSelected) MaterialTheme.colorScheme.primaryContainer
                            else MaterialTheme.colorScheme.surface,
                            border = BorderStroke(
                                1.dp,
                                if (isSelected) MaterialTheme.colorScheme.primary
                                else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
                            ),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = "${kelasItem.namaKelas} • ${kelasItem.semester}",
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Medium,
                                modifier = Modifier.padding(12.dp)
                            )
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showKelasSelectorSheet = false }) { Text("Tutup") }
            }
        )
    }

    // Dialog Konfirmasi Hapus Catatan
    catatanToDelete?.let { catatan ->
        AlertDialog(
            onDismissRequest = { catatanToDelete = null },
            title = { Text("Hapus Catatan?", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.error) },
            text = { Text("Catatan \"${catatan.judulCatatan}\" akan dihapus permanen.") },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.hapusCatatan(catatan)
                        catatanToDelete = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                ) { Text("Hapus") }
            },
            dismissButton = {
                TextButton(onClick = { catatanToDelete = null }) { Text("Batal") }
            }
        )
    }

    val minutes = state.remainingSeconds / 60
    val seconds = state.remainingSeconds % 60
    val timeText = String.format(Locale.US, "%02d:%02d", minutes, seconds)

    val rawProgress = if (state.totalSeconds > 0) {
        state.remainingSeconds.toFloat() / state.totalSeconds.toFloat()
    } else 0f

    val animatedProgress by animateFloatAsState(
        targetValue = rawProgress,
        animationSpec = tween(durationMillis = 350),
        label = "PomodoroRing"
    )

    val ringColor = if (state.mode == PomodoroMode.FOKUS) {
        MaterialTheme.colorScheme.primary
    } else {
        LabelGreen
    }

    val dateFmt = remember { SimpleDateFormat("dd MMM yyyy • HH.mm", Locale("id", "ID")) }

    val isFilterOrSearchActive = state.searchQuery.isNotBlank() ||
            state.filterType != CatatanFilterType.SEMUA ||
            state.sortOrder != CatatanSortOrder.TERBARU

    val displayedCatatan = if (isFilterOrSearchActive || state.showAllCatatan) {
        state.filteredCatatanList
    } else {
        state.filteredCatatanList.take(5)
    }

    LazyColumn(
        state = listState,
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // 1. HEADER & RINGKASAN FOKUS HARI INI (index 0)
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "NugasYuk!",
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "Fokus Study (Pomodoro)",
                        fontSize = 23.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Text(
                        text = "Satu sesi lebih dekat ke tujuanmu.",
                        fontSize = 13.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                // Tombol "Atur + Icon" & Badge Akumulasi Fokus Hari Ini
                Column(
                    horizontalAlignment = Alignment.End,
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Surface(
                        onClick = { showDurationDialog = true },
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = "Atur",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Icon(
                                Icons.Outlined.Tune,
                                contentDescription = "Atur Pomodoro",
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }

                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.primaryContainer
                    ) {
                        Text(
                            text = "Hari ini: ${state.todayFocusMinutes}m",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                }
            }
        }

        // 2. BANNER STATUS SESI & TARGET MATA KULIAH (index 1)
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                val (bannerIcon, bannerText, bannerBg, bannerTint) = when {
                    state.isSessionJustFinished && state.mode == PomodoroMode.FOKUS -> {
                        listOf(
                            Icons.Rounded.CheckCircle,
                            "Sesi Fokus Selesai! Waktunya Istirahat.",
                            if (state.isDarkMode) LabelGreen.copy(alpha = 0.22f) else LabelGreenBg,
                            LabelGreen
                        )
                    }
                    state.isSessionJustFinished && state.mode == PomodoroMode.ISTIRAHAT -> {
                        listOf(
                            Icons.Rounded.Bolt,
                            "Waktu Istirahat Selesai! Siap Fokus Lagi.",
                            MaterialTheme.colorScheme.primaryContainer,
                            MaterialTheme.colorScheme.primary
                        )
                    }
                    state.isRunning && state.mode == PomodoroMode.FOKUS -> {
                        listOf(
                            Icons.Rounded.Timer,
                            "Sesi Fokus sedang berlangsung... Tetap konsentrasi!",
                            MaterialTheme.colorScheme.primaryContainer,
                            MaterialTheme.colorScheme.primary
                        )
                    }
                    state.isRunning && state.mode == PomodoroMode.ISTIRAHAT -> {
                        listOf(
                            Icons.Rounded.LocalCafe,
                            "Sedang istirahat sejenak... Rilekskan pikiranmu.",
                            if (state.isDarkMode) LabelGreen.copy(alpha = 0.22f) else LabelGreenBg,
                            LabelGreen
                        )
                    }
                    else -> {
                        listOf(
                            Icons.Outlined.TrackChanges,
                            if (state.mode == PomodoroMode.FOKUS) "Siap memulai sesi fokus ${state.focusDurationMinutes} menit."
                            else "Siap istirahat ${state.breakDurationMinutes} menit.",
                            MaterialTheme.colorScheme.surface,
                            MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = bannerBg as androidx.compose.ui.graphics.Color,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = bannerIcon as androidx.compose.ui.graphics.vector.ImageVector,
                            contentDescription = null,
                            tint = bannerTint as androidx.compose.ui.graphics.Color,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = bannerText as String,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }

                // Selector Mata Kuliah Target
                Surface(
                    onClick = { showKelasSelectorSheet = true },
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(
                                Icons.Outlined.MenuBook,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = state.selectedKelas?.namaKelas ?: "Target: Belajar Umum (Klik untuk pilih kelas)",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Medium,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Icon(
                            Icons.Rounded.KeyboardArrowDown,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }

        // 3. CIRCULAR TIMER & INDIKATOR SIKLUS (index 2 - TARGET COACH MARK STEP 4)
        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 4.dp)
                    .coachMarkTarget(CoachMarkTargetId.POMODORO_TIMER),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier.size(220.dp)
                ) {
                    val trackColor = ringColor.copy(alpha = 0.16f)
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val strokeWidth = 16.dp.toPx()
                        drawArc(
                            color = trackColor,
                            startAngle = -90f,
                            sweepAngle = 360f,
                            useCenter = false,
                            style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
                        )
                        drawArc(
                            color = ringColor,
                            startAngle = -90f,
                            sweepAngle = 360f * animatedProgress,
                            useCenter = false,
                            style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
                        )
                    }

                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = timeText,
                            fontSize = 46.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = if (state.mode == PomodoroMode.FOKUS) "Sesi Fokus" else "Sesi Istirahat",
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Medium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                Text(
                    text = if (state.isSessionJustFinished) {
                        "Sesi ${state.currentCycle} dari ${state.maxCycles} (SELESAI)"
                    } else {
                        "Sesi ${state.currentCycle} dari ${state.maxCycles}"
                    },
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = ringColor
                )

                Spacer(modifier = Modifier.height(6.dp))

                // Titik Indikator Siklus
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    for (i in 1..state.maxCycles) {
                        val active = i <= state.currentCycle
                        Box(
                            modifier = Modifier
                                .size(if (i == state.currentCycle) 9.dp else 7.dp)
                                .clip(CircleShape)
                                .background(
                                    if (active) ringColor
                                    else MaterialTheme.colorScheme.outlineVariant
                                )
                        )
                    }
                }

                Spacer(modifier = Modifier.height(18.dp))

                // Tombol Kontrol Utama
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    val primaryButtonLabel = when {
                        state.isRunning -> "Jeda"
                        state.isSessionJustFinished && state.mode == PomodoroMode.FOKUS -> "Mulai Istirahat"
                        state.isSessionJustFinished && state.mode == PomodoroMode.ISTIRAHAT -> "Mulai Fokus"
                        state.remainingSeconds < state.totalSeconds -> "Lanjutkan"
                        state.mode == PomodoroMode.FOKUS -> "Mulai Fokus"
                        else -> "Mulai Istirahat"
                    }

                    Button(
                        onClick = onStartOrPauseClicked,
                        shape = CircleShape,
                        colors = ButtonDefaults.buttonColors(containerColor = ringColor),
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 0.dp),
                        modifier = Modifier
                            .weight(1.55f)
                            .height(48.dp)
                    ) {
                        Icon(
                            imageVector = if (state.isRunning) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                            contentDescription = null,
                            modifier = Modifier.size(19.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = primaryButtonLabel,
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.5.sp,
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    OutlinedButton(
                        onClick = {
                            if (state.isRunning) showConfirmReset = true else viewModel.resetTimer()
                        },
                        shape = CircleShape,
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                    ) {
                        Text(
                            text = "Atur Ulang",
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 13.sp,
                            maxLines = 1,
                            softWrap = false
                        )
                    }

                    FilledTonalIconButton(
                        onClick = { viewModel.nextCycleOrPhase() },
                        modifier = Modifier.size(48.dp)
                    ) {
                        Icon(Icons.Rounded.Sync, contentDescription = "Ganti Sesi")
                    }
                }
            }
        }

        // 4. PILIH MODE (FOKUS VS ISTIRAHAT) (index 3)
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Pilih mode",
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onBackground
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    val isFocusSelected = state.mode == PomodoroMode.FOKUS
                    Surface(
                        onClick = { viewModel.switchMode(PomodoroMode.FOKUS) },
                        shape = RoundedCornerShape(16.dp),
                        color = if (isFocusSelected) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f)
                        else MaterialTheme.colorScheme.surface,
                        border = BorderStroke(
                            width = if (isFocusSelected) 1.5.dp else 1.dp,
                            color = if (isFocusSelected) MaterialTheme.colorScheme.primary
                            else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
                        ),
                        modifier = Modifier.weight(1f)
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Icon(
                                Icons.Outlined.Timer,
                                contentDescription = null,
                                tint = if (isFocusSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = "Mode Fokus (${state.focusDurationMinutes}m)",
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (isFocusSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = "${state.focusDurationMinutes} menit konsentrasi",
                                fontSize = 11.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    val isBreakSelected = state.mode == PomodoroMode.ISTIRAHAT
                    Surface(
                        onClick = { viewModel.switchMode(PomodoroMode.ISTIRAHAT) },
                        shape = RoundedCornerShape(16.dp),
                        color = if (isBreakSelected) {
                            if (state.isDarkMode) LabelGreen.copy(alpha = 0.22f) else LabelGreenBg
                        } else MaterialTheme.colorScheme.surface,
                        border = BorderStroke(
                            width = if (isBreakSelected) 1.5.dp else 1.dp,
                            color = if (isBreakSelected) LabelGreen
                            else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
                        ),
                        modifier = Modifier.weight(1f)
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Icon(
                                Icons.Outlined.LocalCafe,
                                contentDescription = null,
                                tint = if (isBreakSelected) LabelGreen else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = "Mode Istirahat (${state.breakDurationMinutes}m)",
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (isBreakSelected) LabelGreen else MaterialTheme.colorScheme.onSurface
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = "${state.breakDurationMinutes} menit isi energi",
                                fontSize = 11.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }

        // 5. CATATAN CEPAT (index 4 - TARGET COACH MARK STEP 5)
        item {
            Column(
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.coachMarkTarget(CoachMarkTargetId.POMODORO_CATATAN)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Catatan Cepat",
                            fontSize = 17.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        Text(
                            text = if (state.totalCatatanCount > 0) {
                                "Catatan Umum & Kelas (${state.totalCatatanCount})"
                            } else {
                                "Tersimpan ke Catatan Umum atau Kelas"
                            },
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    FilledTonalButton(
                        onClick = {
                            // Jika target fokus = Belajar Umum (null), kirim 0 agar otomatis Catatan Umum
                            val targetKelasId = state.selectedKelas?.id ?: 0
                            onOpenCatatanEditor(targetKelasId, null)
                        },
                        shape = CircleShape,
                        colors = ButtonDefaults.filledTonalButtonColors(
                            containerColor = MaterialTheme.colorScheme.primaryContainer,
                            contentColor = MaterialTheme.colorScheme.primary
                        )
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Catatan Baru", fontWeight = FontWeight.Bold, fontSize = 12.sp)
                    }
                }

                // Search Bar & Filter Chips (muncul jika sudah ada minimal 1 catatan)
                if (state.totalCatatanCount > 0) {
                    OutlinedTextField(
                        value = state.searchQuery,
                        onValueChange = viewModel::onSearchQueryChange,
                        placeholder = {
                            Text(
                                text = "Cari judul, isi, atau nama kelas...",
                                fontSize = 13.sp
                            )
                        },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Rounded.Search,
                                contentDescription = "Cari Catatan",
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(20.dp)
                            )
                        },
                        trailingIcon = {
                            if (state.searchQuery.isNotEmpty()) {
                                IconButton(onClick = { viewModel.onSearchQueryChange("") }) {
                                    Icon(
                                        imageVector = Icons.Rounded.Close,
                                        contentDescription = "Hapus Pencarian",
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            unfocusedContainerColor = MaterialTheme.colorScheme.surface,
                            focusedContainerColor = MaterialTheme.colorScheme.surface,
                            unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)
                        ),
                        modifier = Modifier.fillMaxWidth()
                    )

                    // Baris Filter Kategori + Filter Per Kelas + Urutkan
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        // Chip: Semua
                        item {
                            FilterChip(
                                selected = state.filterType == CatatanFilterType.SEMUA,
                                onClick = { viewModel.setFilterType(CatatanFilterType.SEMUA) },
                                label = { Text("Semua", fontSize = 12.sp) }
                            )
                        }

                        // Chip: Catatan Umum
                        item {
                            FilterChip(
                                selected = state.filterType == CatatanFilterType.UMUM,
                                onClick = { viewModel.setFilterType(CatatanFilterType.UMUM) },
                                leadingIcon = {
                                    Icon(
                                        imageVector = Icons.Outlined.AutoStories,
                                        contentDescription = null,
                                        modifier = Modifier.size(15.dp)
                                    )
                                },
                                label = { Text("Umum", fontSize = 12.sp) }
                            )
                        }

                        // Chip: Catatan Kelas (dengan dropdown pilih kelas spesifik jika ada kelas)
                        item {
                            val selectedFilterKelasName = state.kelasList
                                .find { it.id == state.selectedFilterKelasId }?.namaKelas
                            val kelasChipLabel = when {
                                state.filterType == CatatanFilterType.KELAS && selectedFilterKelasName != null ->
                                    selectedFilterKelasName
                                else -> "Kelas"
                            }

                            Box {
                                FilterChip(
                                    selected = state.filterType == CatatanFilterType.KELAS,
                                    onClick = {
                                        if (state.kelasList.isNotEmpty()) {
                                            filterKelasMenuExpanded = true
                                        } else {
                                            viewModel.setFilterType(CatatanFilterType.KELAS)
                                        }
                                    },
                                    leadingIcon = {
                                        Icon(
                                            imageVector = Icons.Outlined.MenuBook,
                                            contentDescription = null,
                                            modifier = Modifier.size(15.dp)
                                        )
                                    },
                                    trailingIcon = if (state.kelasList.isNotEmpty()) {
                                        {
                                            Icon(
                                                imageVector = Icons.Rounded.ArrowDropDown,
                                                contentDescription = null,
                                                modifier = Modifier.size(16.dp)
                                            )
                                        }
                                    } else null,
                                    label = {
                                        Text(
                                            text = kelasChipLabel,
                                            fontSize = 12.sp,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                )

                                DropdownMenu(
                                    expanded = filterKelasMenuExpanded,
                                    onDismissRequest = { filterKelasMenuExpanded = false }
                                ) {
                                    DropdownMenuItem(
                                        text = {
                                            Text(
                                                text = "Semua Catatan Kelas",
                                                fontWeight = if (state.filterType == CatatanFilterType.KELAS && state.selectedFilterKelasId == null) {
                                                    FontWeight.Bold
                                                } else FontWeight.Normal
                                            )
                                        },
                                        onClick = {
                                            viewModel.setFilterKelasId(null)
                                            filterKelasMenuExpanded = false
                                        }
                                    )
                                    HorizontalDivider()
                                    state.kelasList.forEach { kelasItem ->
                                        DropdownMenuItem(
                                            text = {
                                                Text(
                                                    text = kelasItem.namaKelas,
                                                    fontWeight = if (state.selectedFilterKelasId == kelasItem.id) {
                                                        FontWeight.Bold
                                                    } else FontWeight.Normal
                                                )
                                            },
                                            onClick = {
                                                viewModel.setFilterKelasId(kelasItem.id)
                                                filterKelasMenuExpanded = false
                                            }
                                        )
                                    }
                                }
                            }
                        }

                        // Chip: Ada Lampiran
                        item {
                            FilterChip(
                                selected = state.filterType == CatatanFilterType.BERLAMPIRAN,
                                onClick = { viewModel.setFilterType(CatatanFilterType.BERLAMPIRAN) },
                                leadingIcon = {
                                    Icon(
                                        imageVector = Icons.Outlined.AttachFile,
                                        contentDescription = null,
                                        modifier = Modifier.size(15.dp)
                                    )
                                },
                                label = { Text("Lampiran", fontSize = 12.sp) }
                            )
                        }

                        // Chip: Urutkan
                        item {
                            Box {
                                AssistChip(
                                    onClick = { sortMenuExpanded = true },
                                    leadingIcon = {
                                        Icon(
                                            imageVector = Icons.Rounded.Sort,
                                            contentDescription = "Urutkan",
                                            modifier = Modifier.size(16.dp)
                                        )
                                    },
                                    label = { Text(state.sortOrder.label, fontSize = 12.sp) }
                                )

                                DropdownMenu(
                                    expanded = sortMenuExpanded,
                                    onDismissRequest = { sortMenuExpanded = false }
                                ) {
                                    CatatanSortOrder.entries.forEach { order ->
                                        DropdownMenuItem(
                                            text = {
                                                Text(
                                                    text = order.label,
                                                    fontWeight = if (state.sortOrder == order) FontWeight.Bold else FontWeight.Normal
                                                )
                                            },
                                            onClick = {
                                                viewModel.setSortOrder(order)
                                                sortMenuExpanded = false
                                            }
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // Info jumlah hasil ketika filter/pencarian aktif
                    if (isFilterOrSearchActive) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Menampilkan ${state.filteredCatatanList.size} dari ${state.totalCatatanCount} catatan",
                                fontSize = 11.5.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = "Reset",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.clickable { viewModel.resetCatatanFilters() }
                            )
                        }
                    }
                }
            }
        }

        // 6. DAFTAR HASIL CATATAN (index 5)
        if (state.totalCatatanCount == 0) {
            item {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable {
                            val targetKelasId = state.selectedKelas?.id ?: 0
                            onOpenCatatanEditor(targetKelasId, null)
                        }
                ) {
                    Row(
                        modifier = Modifier.padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            Icons.Outlined.EditNote,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(28.dp)
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Text(
                            text = "Belum ada catatan. Klik '+ Catatan Baru' untuk menulis catatan umum atau rangkuman mata kuliah saat belajar.",
                            fontSize = 13.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        } else if (displayedCatatan.isEmpty()) {
            item {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.SearchOff,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(30.dp)
                        )
                        Text(
                            text = "Tidak ada catatan yang cocok dengan pencarian atau filter ini.",
                            fontSize = 13.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        TextButton(onClick = { viewModel.resetCatatanFilters() }) {
                            Text("Reset Pencarian & Filter", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        } else {
            items(items = displayedCatatan, key = { it.id }) { catatan ->
                val isCatatanUmum = catatan.kelasId == 0
                val kelasTerkait = if (!isCatatanUmum) state.kelasList.find { it.id == catatan.kelasId } else null
                val (accent, bg) = if (isCatatanUmum) {
                    MaterialTheme.colorScheme.primary to MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f)
                } else {
                    KelasColorOption.getStyle(kelasTerkait?.warnaLabel ?: "BLUE", state.isDarkMode)
                }
                val imgCount = catatan.imageUris.split("|").count { it.isNotBlank() }
                val fileCount = catatan.fileAttachments.split("|").count { it.isNotBlank() }

                Surface(
                    onClick = { onOpenCatatanDetail(catatan.kelasId, catatan.id) },
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.weight(1f)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(32.dp)
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(bg),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = if (isCatatanUmum) Icons.Outlined.AutoStories else Icons.Outlined.Description,
                                        contentDescription = null,
                                        tint = accent,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                                Spacer(modifier = Modifier.width(10.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = catatan.judulCatatan,
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = if (isCatatanUmum) {
                                            "Catatan Umum"
                                        } else {
                                            kelasTerkait?.namaKelas ?: "Mata Kuliah"
                                        },
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = accent
                                    )
                                }
                            }

                            Row {
                                IconButton(
                                    onClick = {
                                        val labelKategori = if (isCatatanUmum) {
                                            "Catatan Umum"
                                        } else {
                                            kelasTerkait?.namaKelas ?: "Mata Kuliah"
                                        }
                                        exportCatatanToPdfAndShare(
                                            context = context,
                                            catatan = catatan,
                                            kategoriLabel = labelKategori
                                        )
                                    },
                                    modifier = Modifier.size(28.dp)
                                ) {
                                    Icon(
                                        Icons.Rounded.PictureAsPdf,
                                        contentDescription = "Ekspor ke PDF",
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(17.dp)
                                    )
                                }
                                IconButton(
                                    onClick = { onOpenCatatanEditor(catatan.kelasId, catatan.id) },
                                    modifier = Modifier.size(28.dp)
                                ) {
                                    Icon(
                                        Icons.Outlined.Edit,
                                        contentDescription = "Edit Catatan",
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(17.dp)
                                    )
                                }
                                IconButton(
                                    onClick = { catatanToDelete = catatan },
                                    modifier = Modifier.size(28.dp)
                                ) {
                                    Icon(
                                        Icons.Outlined.DeleteOutline,
                                        contentDescription = "Hapus Catatan",
                                        tint = MaterialTheme.colorScheme.error,
                                        modifier = Modifier.size(17.dp)
                                    )
                                }
                            }
                        }

                        if (catatan.isiCatatan.isNotBlank()) {
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = catatan.isiCatatan,
                                fontSize = 12.sp,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        Spacer(modifier = Modifier.height(8.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = dateFmt.format(Date(catatan.updatedAt)),
                                fontSize = 11.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            if (imgCount > 0 || fileCount > 0) {
                                Text(
                                    text = buildString {
                                        if (imgCount > 0) append("🖼 $imgCount ")
                                        if (fileCount > 0) append("📎 $fileCount")
                                    }.trim(),
                                    fontSize = 11.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }

            // Tombol Lihat Semua / Tampilkan Lebih Sedikit (jika catatan > 5 & tidak sedang filter)
            if (!isFilterOrSearchActive && state.filteredCatatanList.size > 5) {
                item {
                    OutlinedButton(
                        onClick = { viewModel.toggleShowAllCatatan() },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = if (state.showAllCatatan) {
                                "Tampilkan Lebih Sedikit"
                            } else {
                                "Lihat Semua (${state.filteredCatatanList.size} Catatan)"
                            },
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }
        }

        item { Spacer(modifier = Modifier.height(12.dp)) }
    }
}