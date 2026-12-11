package app.project.nugaskuy.ui.screens.notifikasi

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.outlined.*
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import app.project.nugaskuy.data.local.entity.NotifikasiEntity
import app.project.nugaskuy.notification.TaskNotificationHelper
import app.project.nugaskuy.ui.theme.*
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private enum class NotifFilterTab {
    SEMUA,
    BELUM_DIBACA,
    SUDAH_DIBACA
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)
@Composable
fun NotifikasiScreen(
    onBack: () -> Unit,
    onNavigateToDetailKelas: (Int) -> Unit,
    onNavigateToRiwayat: () -> Unit,
    viewModel: NotifikasiViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsState()
    var activeFilter by remember { mutableStateOf(NotifFilterTab.SEMUA) }
    var showClearAllDialog by remember { mutableStateOf(false) }
    var showDeleteSelectedDialog by remember { mutableStateOf(false) }

    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    val filteredList = remember(state.allNotifikasi, activeFilter) {
        when (activeFilter) {
            NotifFilterTab.SEMUA -> state.allNotifikasi
            NotifFilterTab.BELUM_DIBACA -> state.allNotifikasi.filter { !it.isRead }
            NotifFilterTab.SUDAH_DIBACA -> state.allNotifikasi.filter { it.isRead }
        }
    }

    val dateTimeFmt = remember { SimpleDateFormat("d MMM yyyy • HH.mm", Locale("id", "ID")) }

    // Dialog Konfirmasi Hapus Notifikasi yang Dipilih (Selection Mode)
    if (showDeleteSelectedDialog) {
        val selectedCount = state.selectedIds.size
        AlertDialog(
            onDismissRequest = { showDeleteSelectedDialog = false },
            icon = {
                Icon(
                    imageVector = Icons.Outlined.DeleteOutline,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.error
                )
            },
            title = {
                Text(
                    text = "Hapus $selectedCount Notifikasi?",
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Text(
                    text = "$selectedCount notifikasi yang dipilih akan dihapus secara permanen.",
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showDeleteSelectedDialog = false
                        viewModel.deleteSelected()
                        scope.launch {
                            snackbarHostState.showSnackbar("$selectedCount notifikasi dihapus")
                        }
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.error
                    )
                ) {
                    Text("Hapus", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteSelectedDialog = false }) {
                    Text("Batal")
                }
            }
        )
    }

    // Dialog Konfirmasi Hapus Semua Notifikasi
    if (showClearAllDialog) {
        AlertDialog(
            onDismissRequest = { showClearAllDialog = false },
            icon = {
                Icon(
                    imageVector = Icons.Outlined.DeleteSweep,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.error
                )
            },
            title = {
                Text(
                    text = "Hapus Semua Notifikasi?",
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Text(
                    text = "Semua ${state.allNotifikasi.size} riwayat notifikasi akan dihapus secara permanen.",
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showClearAllDialog = false
                        viewModel.deleteAllNotifikasi()
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.error
                    )
                ) {
                    Text("Hapus Semua", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showClearAllDialog = false }) {
                    Text("Batal")
                }
            }
        )
    }

    Scaffold(
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        topBar = {
            TopAppBar(
                title = {
                    if (state.isSelectionMode) {
                        Text(
                            text = "${state.selectedIds.size} dipilih",
                            fontWeight = FontWeight.Bold,
                            fontSize = 18.sp
                        )
                    } else {
                        Column {
                            Text(
                                text = "Notifikasi",
                                fontWeight = FontWeight.Bold,
                                fontSize = 19.sp
                            )
                            Text(
                                text = if (state.unreadCount > 0) "${state.unreadCount} belum dibaca" else "Semua notifikasi telah dibaca",
                                fontSize = 12.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                },
                navigationIcon = {
                    IconButton(onClick = {
                        if (state.isSelectionMode) viewModel.exitSelectionMode() else onBack()
                    }) {
                        Icon(
                            imageVector = if (state.isSelectionMode) Icons.Rounded.Close else Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = "Kembali"
                        )
                    }
                },
                actions = {
                    if (state.isSelectionMode) {
                        TextButton(onClick = { viewModel.selectAllItems() }) {
                            Text("Pilih Semua", fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                        }
                    } else {
                        if (state.unreadCount > 0) {
                            TextButton(onClick = { viewModel.markAllAsRead() }) {
                                Text("Baca Semua", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                        if (state.allNotifikasi.isNotEmpty()) {
                            IconButton(onClick = { viewModel.toggleSelectionMode() }) {
                                Icon(
                                    imageVector = Icons.Outlined.Checklist,
                                    contentDescription = "Pilih Notifikasi"
                                )
                            }
                            IconButton(onClick = { showClearAllDialog = true }) {
                                Icon(
                                    imageVector = Icons.Outlined.DeleteSweep,
                                    contentDescription = "Hapus Semua Notifikasi",
                                    tint = MaterialTheme.colorScheme.error
                                )
                            }
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                )
            )
        },
        bottomBar = {
            if (state.isSelectionMode && state.selectedIds.isNotEmpty()) {
                Surface(
                    color = MaterialTheme.colorScheme.surface,
                    shadowElevation = 8.dp
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .navigationBarsPadding()
                            .padding(horizontal = 20.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Button(
                            onClick = { viewModel.markSelectedAsRead() },
                            shape = CircleShape,
                            modifier = Modifier
                                .weight(1f)
                                .height(46.dp)
                        ) {
                            Icon(Icons.Rounded.DoneAll, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Tandai Dibaca", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                        }

                        // Tampilkan dialog konfirmasi sebelum menghapus notifikasi terpilih
                        OutlinedButton(
                            onClick = { showDeleteSelectedDialog = true },
                            shape = CircleShape,
                            colors = ButtonDefaults.outlinedButtonColors(
                                contentColor = MaterialTheme.colorScheme.error
                            ),
                            modifier = Modifier
                                .weight(0.8f)
                                .height(46.dp)
                        ) {
                            Icon(Icons.Outlined.DeleteOutline, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Hapus", fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                        }
                    }
                }
            }
        },
        containerColor = MaterialTheme.colorScheme.background
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Filter Tab (Semua / Belum Dibaca / Sudah Dibaca)
            item {
                SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                    SegmentedButton(
                        selected = activeFilter == NotifFilterTab.SEMUA,
                        onClick = { activeFilter = NotifFilterTab.SEMUA },
                        shape = SegmentedButtonDefaults.itemShape(0, 3),
                        icon = {}
                    ) {
                        Text("Semua (${state.allNotifikasi.size})", fontSize = 11.5.sp, maxLines = 1, softWrap = false)
                    }
                    SegmentedButton(
                        selected = activeFilter == NotifFilterTab.BELUM_DIBACA,
                        onClick = { activeFilter = NotifFilterTab.BELUM_DIBACA },
                        shape = SegmentedButtonDefaults.itemShape(1, 3),
                        icon = {}
                    ) {
                        Text("Belum (${state.unreadCount})", fontSize = 11.5.sp, maxLines = 1, softWrap = false)
                    }
                    SegmentedButton(
                        selected = activeFilter == NotifFilterTab.SUDAH_DIBACA,
                        onClick = { activeFilter = NotifFilterTab.SUDAH_DIBACA },
                        shape = SegmentedButtonDefaults.itemShape(2, 3),
                        icon = {}
                    ) {
                        val readCount = state.allNotifikasi.size - state.unreadCount
                        Text("Dibaca ($readCount)", fontSize = 11.5.sp, maxLines = 1, softWrap = false)
                    }
                }
            }

            if (filteredList.isEmpty()) {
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
                                .padding(28.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.NotificationsNone,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary.copy(alpha = 0.6f),
                                modifier = Modifier.size(40.dp)
                            )
                            Spacer(modifier = Modifier.height(10.dp))
                            Text(
                                text = "Belum ada notifikasi di kategori ini",
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 14.sp
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "Pengingat deadline tugas (H-1 & H-3 jam) serta tugas selesai akan tercatat otomatis di sini.",
                                fontSize = 12.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            } else {
                items(items = filteredList, key = { it.id }) { notif ->
                    val isSelected = state.selectedIds.contains(notif.id)
                    NotifikasiItemCard(
                        notif = notif,
                        isDark = state.isDarkMode,
                        isSelectionMode = state.isSelectionMode,
                        isSelected = isSelected,
                        formattedTime = dateTimeFmt.format(Date(notif.createdAt)),
                        onClick = {
                            if (state.isSelectionMode) {
                                viewModel.toggleSelectItem(notif.id)
                            } else {
                                if (!notif.isRead) {
                                    viewModel.markAsRead(notif.id)
                                }
                                if (notif.tipe == TaskNotificationHelper.TYPE_COMPLETED) {
                                    onNavigateToRiwayat()
                                } else if (notif.kelasId != null && notif.kelasId > 0) {
                                    if (state.existingKelasIds.contains(notif.kelasId)) {
                                        onNavigateToDetailKelas(notif.kelasId)
                                    } else {
                                        scope.launch {
                                            snackbarHostState.showSnackbar("Mata kuliah untuk notifikasi ini telah dihapus")
                                        }
                                    }
                                }
                            }
                        },
                        onLongClick = {
                            if (!state.isSelectionMode) {
                                viewModel.enterSelectionWithItem(notif.id)
                            }
                        }
                    )
                }
            }

            item { Spacer(modifier = Modifier.height(16.dp)) }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun NotifikasiItemCard(
    notif: NotifikasiEntity,
    isDark: Boolean,
    isSelectionMode: Boolean,
    isSelected: Boolean,
    formattedTime: String,
    onClick: () -> Unit,
    onLongClick: () -> Unit
) {
    val (iconVector, accentColor, iconBg) = when (notif.tipe) {
        TaskNotificationHelper.TYPE_H3, TaskNotificationHelper.TYPE_OVERDUE -> Triple(
            Icons.Rounded.WarningAmber,
            LabelRed,
            if (isDark) LabelRed.copy(alpha = 0.22f) else LabelRedBg
        )
        TaskNotificationHelper.TYPE_H1 -> Triple(
            Icons.Rounded.Schedule,
            LabelYellow,
            if (isDark) LabelYellow.copy(alpha = 0.22f) else LabelYellowBg
        )
        else -> Triple(
            Icons.Rounded.CheckCircle,
            LabelGreen,
            if (isDark) LabelGreen.copy(alpha = 0.22f) else LabelGreenBg
        )
    }

    val cardBg = when {
        isSelected -> MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f)
        !notif.isRead -> MaterialTheme.colorScheme.primaryContainer.copy(alpha = if (isDark) 0.25f else 0.35f)
        else -> MaterialTheme.colorScheme.surface
    }

    val borderStroke = when {
        isSelected -> BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary)
        !notif.isRead -> BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.45f))
        else -> BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
    }

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = cardBg,
        border = borderStroke,
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .combinedClickable(
                onClick = onClick,
                onLongClick = onLongClick
            )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.Top
        ) {
            if (isSelectionMode) {
                Checkbox(
                    checked = isSelected,
                    onCheckedChange = { onClick() },
                    modifier = Modifier.padding(end = 6.dp)
                )
            }

            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(iconBg),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = iconVector,
                    contentDescription = null,
                    tint = accentColor,
                    modifier = Modifier.size(22.dp)
                )
            }

            Spacer(modifier = Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = notif.judul,
                        fontSize = 14.sp,
                        fontWeight = if (!notif.isRead) FontWeight.Bold else FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )

                    if (!notif.isRead) {
                        Spacer(modifier = Modifier.width(8.dp))
                        Box(
                            modifier = Modifier
                                .size(9.dp)
                                .clip(CircleShape)
                                .background(LabelRed)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(4.dp))

                Text(
                    text = notif.pesan,
                    fontSize = 12.5.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis
                )

                Spacer(modifier = Modifier.height(6.dp))

                Text(
                    text = formattedTime,
                    fontSize = 11.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f)
                )
            }
        }
    }
}