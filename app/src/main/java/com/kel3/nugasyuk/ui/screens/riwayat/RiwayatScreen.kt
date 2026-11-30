package com.kel3.nugasyuk.ui.screens.riwayat

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import com.kel3.nugasyuk.data.local.entity.FocusSessionEntity
import com.kel3.nugasyuk.data.local.entity.TugasEntity
import com.kel3.nugasyuk.ui.components.KelasColorOption
import com.kel3.nugasyuk.ui.theme.LabelGreen
import com.kel3.nugasyuk.ui.theme.LabelGreenBg
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private enum class ChartMetricMode {
    TUGAS,
    FOKUS
}

private enum class HistoryTabMode {
    TUGAS,
    FOKUS
}

private sealed class DeleteHistoryDialogState {
    data class SingleTugas(val item: CompletedTugasItem) : DeleteHistoryDialogState()
    data object AllTugas : DeleteHistoryDialogState()
    data class SingleFokus(val item: FocusSessionItem) : DeleteHistoryDialogState()
    data object AllFokus : DeleteHistoryDialogState()
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RiwayatScreen(
    onNavigateToDetailKelas: (Int) -> Unit,
    viewModel: RiwayatViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsState()
    var chartMetric by remember { mutableStateOf(ChartMetricMode.TUGAS) }
    var historyTab by remember { mutableStateOf(HistoryTabMode.TUGAS) }
    var deleteDialogState by remember { mutableStateOf<DeleteHistoryDialogState?>(null) }

    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    val dateOnlyFmt = remember { SimpleDateFormat("d MMM yyyy", Locale("id", "ID")) }
    val dateTimeFmt = remember { SimpleDateFormat("d MMM yyyy • HH.mm", Locale("id", "ID")) }

    val animatedRingProgress by animateFloatAsState(
        targetValue = state.progressFraction,
        animationSpec = tween(durationMillis = 500),
        label = "AcademicRing"
    )

    // Dialog Konfirmasi Hapus Riwayat (Satuan / Semua)
    deleteDialogState?.let { dialog ->
        val (title, bodyText) = when (dialog) {
            is DeleteHistoryDialogState.SingleTugas -> Pair(
                "Hapus Riwayat Tugas?",
                "Riwayat tugas \"${dialog.item.tugas.judulTugas}\" akan dihapus permanen."
            )
            is DeleteHistoryDialogState.AllTugas -> Pair(
                "Hapus Semua Riwayat Tugas?",
                "Semua (${state.riwayatTugasList.size}) riwayat tugas yang sudah selesai akan dihapus permanen."
            )
            is DeleteHistoryDialogState.SingleFokus -> Pair(
                "Hapus Riwayat Fokus?",
                "Sesi fokus \"${dialog.item.displayNamaKelas}\" (${dialog.item.session.durasiMenit} menit) akan dihapus permanen."
            )
            is DeleteHistoryDialogState.AllFokus -> Pair(
                "Hapus Semua Riwayat Fokus?",
                "Semua (${state.riwayatFokusList.size}) riwayat sesi fokus akan dihapus permanen."
            )
        }

        AlertDialog(
            onDismissRequest = { deleteDialogState = null },
            title = { Text(text = title, fontWeight = FontWeight.Bold) },
            text = { Text(text = bodyText) },
            confirmButton = {
                TextButton(
                    onClick = {
                        when (dialog) {
                            is DeleteHistoryDialogState.SingleTugas -> {
                                viewModel.deleteSingleTugasHistory(dialog.item.tugas)
                                scope.launch { snackbarHostState.showSnackbar("Riwayat tugas dihapus") }
                            }
                            is DeleteHistoryDialogState.AllTugas -> {
                                viewModel.deleteAllTugasHistory()
                                scope.launch { snackbarHostState.showSnackbar("Semua riwayat tugas dihapus") }
                            }
                            is DeleteHistoryDialogState.SingleFokus -> {
                                viewModel.deleteSingleFocusHistory(dialog.item.session)
                                scope.launch { snackbarHostState.showSnackbar("Riwayat sesi fokus dihapus") }
                            }
                            is DeleteHistoryDialogState.AllFokus -> {
                                viewModel.deleteAllFocusHistory()
                                scope.launch { snackbarHostState.showSnackbar("Semua riwayat fokus dihapus") }
                            }
                        }
                        deleteDialogState = null
                    }
                ) {
                    Text(
                        text = "Hapus",
                        color = MaterialTheme.colorScheme.error,
                        fontWeight = FontWeight.Bold
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { deleteDialogState = null }) {
                    Text("Batal")
                }
            }
        )
    }

    Scaffold(
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        containerColor = MaterialTheme.colorScheme.background
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .background(MaterialTheme.colorScheme.background),
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            // 1. HEADER
            item {
                Column {
                    Text(
                        text = "NugasYuk!",
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "Riwayat & Statistik",
                        fontSize = 23.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Text(
                        text = "Pantau progres belajar dan pencapaian tugasmu.",
                        fontSize = 13.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // 2. SECTION: RINGKASAN AKADEMIK (HERO CARD)
            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "Ringkasan Akademik",
                        fontSize = 17.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onBackground
                    )

                    val heroBg = if (state.isDarkMode) {
                        MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f)
                    } else {
                        MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
                    }

                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = heroBg,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.2f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 18.dp, vertical = 18.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier.size(76.dp)
                            ) {
                                val ringColor = MaterialTheme.colorScheme.primary
                                val trackColor = ringColor.copy(alpha = 0.22f)
                                val innerCircleColor = ringColor.copy(alpha = 0.16f)

                                Canvas(modifier = Modifier.fillMaxSize()) {
                                    val strokeWidth = 7.dp.toPx()
                                    drawCircle(
                                        color = innerCircleColor,
                                        radius = (size.minDimension / 2f) - strokeWidth
                                    )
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
                                        sweepAngle = 360f * animatedRingProgress,
                                        useCenter = false,
                                        style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
                                    )
                                }

                                Icon(
                                    imageVector = Icons.Rounded.Check,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(28.dp)
                                )
                            }

                            Spacer(modifier = Modifier.width(18.dp))

                            Column(modifier = Modifier.weight(1f)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        imageVector = Icons.Rounded.LocalFireDepartment,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(20.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = "Streak: ${state.streakDays} Hari",
                                        fontSize = 17.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }

                                Spacer(modifier = Modifier.height(6.dp))

                                Text(
                                    text = "${state.summaryLabel}: ${state.completedCount}/${state.totalCount} Selesai",
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )

                                Spacer(modifier = Modifier.height(4.dp))

                                Text(
                                    text = state.motivationalMessage,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                    }
                }
            }

            // 3. SECTION: STATISTIK PENGERJAAN TUGAS & FOKUS (GRAFIK 7 HARI TERAKHIR)
            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "Statistik Pengerjaan Tugas",
                        fontSize = 17.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onBackground
                    )

                    SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                        SegmentedButton(
                            selected = chartMetric == ChartMetricMode.TUGAS,
                            onClick = { chartMetric = ChartMetricMode.TUGAS },
                            shape = SegmentedButtonDefaults.itemShape(index = 0, count = 2),
                            icon = {}
                        ) {
                            Text(
                                text = "Grafik Tugas",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                        SegmentedButton(
                            selected = chartMetric == ChartMetricMode.FOKUS,
                            onClick = { chartMetric = ChartMetricMode.FOKUS },
                            shape = SegmentedButtonDefaults.itemShape(index = 1, count = 2),
                            icon = {}
                        ) {
                            Text(
                                text = "Grafik Fokus",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                    }

                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                StatMiniPill(
                                    label = "Tepat Waktu",
                                    value = "${state.totalTepatWaktu}",
                                    accentColor = LabelGreen,
                                    modifier = Modifier.weight(1f)
                                )
                                StatMiniPill(
                                    label = "Terlambat",
                                    value = "${state.totalTerlambat}",
                                    accentColor = MaterialTheme.colorScheme.error,
                                    modifier = Modifier.weight(1f)
                                )
                                StatMiniPill(
                                    label = "Total Fokus",
                                    value = "${state.totalFocusMinutesAllTime}m",
                                    accentColor = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.weight(1f)
                                )
                            }

                            val values = state.weeklyStats.map { point ->
                                if (chartMetric == ChartMetricMode.TUGAS) point.tasksCompletedCount else point.focusMinutes
                            }
                            val maxVal = (values.maxOrNull() ?: 1).coerceAtLeast(1)
                            val barColor = if (chartMetric == ChartMetricMode.TUGAS) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                LabelGreen
                            }

                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Text(
                                    text = if (chartMetric == ChartMetricMode.TUGAS) {
                                        "Tugas Selesai (7 Hari Terakhir)"
                                    } else {
                                        "Menit Fokus Pomodoro (7 Hari Terakhir)"
                                    },
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.Bottom
                                ) {
                                    state.weeklyStats.forEach { dayPoint ->
                                        val rawVal = if (chartMetric == ChartMetricMode.TUGAS) {
                                            dayPoint.tasksCompletedCount
                                        } else {
                                            dayPoint.focusMinutes
                                        }
                                        val ratio = (rawVal.toFloat() / maxVal.toFloat()).coerceIn(0f, 1f)
                                        val animatedBarRatio by animateFloatAsState(
                                            targetValue = ratio,
                                            animationSpec = tween(durationMillis = 450),
                                            label = "BarHeight_${dayPoint.dayLabel}"
                                        )

                                        Column(
                                            horizontalAlignment = Alignment.CenterHorizontally,
                                            modifier = Modifier.weight(1f)
                                        ) {
                                            Box(
                                                modifier = Modifier.height(16.dp),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                if (rawVal > 0) {
                                                    Text(
                                                        text = if (chartMetric == ChartMetricMode.TUGAS) "$rawVal" else "${rawVal}m",
                                                        fontSize = 10.sp,
                                                        fontWeight = FontWeight.Bold,
                                                        color = barColor,
                                                        maxLines = 1,
                                                        softWrap = false
                                                    )
                                                }
                                            }

                                            Spacer(modifier = Modifier.height(4.dp))

                                            Box(
                                                modifier = Modifier.height(84.dp),
                                                contentAlignment = Alignment.BottomCenter
                                            ) {
                                                Box(
                                                    modifier = Modifier
                                                        .width(22.dp)
                                                        .height((84f * animatedBarRatio).coerceAtLeast(6f).dp)
                                                        .clip(RoundedCornerShape(topStart = 6.dp, topEnd = 6.dp))
                                                        .background(
                                                            if (rawVal > 0) barColor
                                                            else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)
                                                        )
                                                )
                                            }

                                            Spacer(modifier = Modifier.height(8.dp))

                                            Text(
                                                text = dayPoint.dayLabel,
                                                fontSize = 11.sp,
                                                fontWeight = if (dayPoint.isToday) FontWeight.Bold else FontWeight.Normal,
                                                color = if (dayPoint.isToday) barColor else MaterialTheme.colorScheme.onSurfaceVariant,
                                                maxLines = 1,
                                                softWrap = false
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // 4. SECTION: RIWAYAT PENGERJAAN TUGAS & SESI FOKUS + TOMBOL HAPUS SEMUA
            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Riwayat Pengerjaan Tugas",
                            fontSize = 17.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onBackground
                        )

                        val canDeleteAll = if (historyTab == HistoryTabMode.TUGAS) {
                            state.riwayatTugasList.isNotEmpty()
                        } else {
                            state.riwayatFokusList.isNotEmpty()
                        }

                        if (canDeleteAll) {
                            TextButton(
                                onClick = {
                                    deleteDialogState = if (historyTab == HistoryTabMode.TUGAS) {
                                        DeleteHistoryDialogState.AllTugas
                                    } else {
                                        DeleteHistoryDialogState.AllFokus
                                    }
                                },
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.DeleteSweep,
                                    contentDescription = "Hapus Semua Riwayat",
                                    tint = MaterialTheme.colorScheme.error,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = "Hapus Semua",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.error
                                )
                            }
                        }
                    }

                    SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                        SegmentedButton(
                            selected = historyTab == HistoryTabMode.TUGAS,
                            onClick = { historyTab = HistoryTabMode.TUGAS },
                            shape = SegmentedButtonDefaults.itemShape(index = 0, count = 2),
                            icon = {}
                        ) {
                            Text(
                                text = "Tugas (${state.riwayatTugasList.size})",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                        SegmentedButton(
                            selected = historyTab == HistoryTabMode.FOKUS,
                            onClick = { historyTab = HistoryTabMode.FOKUS },
                            shape = SegmentedButtonDefaults.itemShape(index = 1, count = 2),
                            icon = {}
                        ) {
                            Text(
                                text = "Fokus (${state.riwayatFokusList.size})",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                    }
                }
            }

            if (historyTab == HistoryTabMode.TUGAS) {
                if (state.riwayatTugasList.isEmpty()) {
                    item {
                        EmptyHistoryCard(
                            icon = Icons.Outlined.TaskAlt,
                            message = "Belum ada tugas yang selesai. Centang tugas di menu Kelasku untuk melihat riwayat dan status ketepatan waktumu."
                        )
                    }
                } else {
                    items(state.riwayatTugasList, key = { it.tugas.id }) { item ->
                        val statusText = if (item.isTepatWaktu) "Tepat Waktu" else "Terlambat"
                        val statusColor = if (item.isTepatWaktu) LabelGreen else MaterialTheme.colorScheme.error
                        val statusBg = if (item.isTepatWaktu) {
                            if (state.isDarkMode) LabelGreen.copy(alpha = 0.2f) else LabelGreenBg
                        } else {
                            MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.65f)
                        }

                        Surface(
                            onClick = {
                                if (item.isKelasDeleted) {
                                    scope.launch {
                                        snackbarHostState.showSnackbar("Mata kuliah untuk tugas ini telah dihapus")
                                    }
                                } else {
                                    onNavigateToDetailKelas(item.tugas.kelasId)
                                }
                            },
                            shape = RoundedCornerShape(16.dp),
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(start = 16.dp, top = 12.dp, bottom = 12.dp, end = 6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(26.dp)
                                        .clip(RoundedCornerShape(6.dp))
                                        .background(
                                            if (item.isKelasDeleted) MaterialTheme.colorScheme.outline
                                            else MaterialTheme.colorScheme.primary
                                        ),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Check,
                                        contentDescription = null,
                                        tint = Color.White,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }

                                Spacer(modifier = Modifier.width(12.dp))

                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = item.tugas.judulTugas,
                                        fontSize = 14.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Spacer(modifier = Modifier.height(2.dp))
                                    Text(
                                        text = item.namaKelas,
                                        fontSize = 11.5.sp,
                                        fontWeight = FontWeight.Medium,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        color = if (item.isKelasDeleted) {
                                            MaterialTheme.colorScheme.onSurfaceVariant
                                        } else {
                                            MaterialTheme.colorScheme.primary
                                        }
                                    )
                                    Spacer(modifier = Modifier.height(2.dp))
                                    Text(
                                        text = "Diselesaikan: ${dateOnlyFmt.format(Date(item.completedAtMillis))}",
                                        fontSize = 11.5.sp,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }

                                Spacer(modifier = Modifier.width(6.dp))

                                Surface(
                                    shape = CircleShape,
                                    color = statusBg
                                ) {
                                    Text(
                                        text = statusText,
                                        fontSize = 10.5.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = statusColor,
                                        maxLines = 1,
                                        softWrap = false,
                                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                                    )
                                }

                                IconButton(
                                    onClick = { deleteDialogState = DeleteHistoryDialogState.SingleTugas(item) }
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.DeleteOutline,
                                        contentDescription = "Hapus riwayat tugas",
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            } else {
                if (state.riwayatFokusList.isEmpty()) {
                    item {
                        EmptyHistoryCard(
                            icon = Icons.Outlined.Timer,
                            message = "Belum ada sesi Pomodoro yang selesai. Mulai sesi belajarmu di menu Fokus!"
                        )
                    }
                } else {
                    items(state.riwayatFokusList, key = { it.session.id }) { item ->
                        val session = item.session
                        val (accent, bg) = KelasColorOption.getStyle("BLUE", state.isDarkMode)
                        Surface(
                            onClick = {
                                if (item.isKelasDeleted) {
                                    scope.launch {
                                        snackbarHostState.showSnackbar("Mata kuliah untuk sesi fokus ini telah dihapus")
                                    }
                                } else {
                                    session.kelasId?.let { kId -> onNavigateToDetailKelas(kId) }
                                }
                            },
                            shape = RoundedCornerShape(16.dp),
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(start = 16.dp, top = 12.dp, bottom = 12.dp, end = 6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(34.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(bg),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Timer,
                                        contentDescription = null,
                                        tint = accent,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }

                                Spacer(modifier = Modifier.width(12.dp))

                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = item.displayNamaKelas,
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        color = if (item.isKelasDeleted) {
                                            MaterialTheme.colorScheme.onSurfaceVariant
                                        } else {
                                            MaterialTheme.colorScheme.onSurface
                                        }
                                    )
                                    Spacer(modifier = Modifier.height(2.dp))
                                    Text(
                                        text = dateTimeFmt.format(Date(session.completedAt)),
                                        fontSize = 11.5.sp,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }

                                Surface(
                                    shape = CircleShape,
                                    color = MaterialTheme.colorScheme.primaryContainer
                                ) {
                                    Text(
                                        text = "+${session.durasiMenit} Menit",
                                        fontSize = 10.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.primary,
                                        maxLines = 1,
                                        softWrap = false,
                                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                                    )
                                }

                                IconButton(
                                    onClick = { deleteDialogState = DeleteHistoryDialogState.SingleFokus(item) }
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.DeleteOutline,
                                        contentDescription = "Hapus riwayat fokus",
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            item { Spacer(modifier = Modifier.height(12.dp)) }
        }
    }
}

@Composable
private fun StatMiniPill(
    label: String,
    value: String,
    accentColor: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = accentColor.copy(alpha = 0.1f),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = value,
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold,
                color = accentColor
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = label,
                fontSize = 11.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun EmptyHistoryCard(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    message: String
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(26.dp)
            )
            Spacer(modifier = Modifier.width(12.dp))
            Text(
                text = message,
                fontSize = 12.5.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}