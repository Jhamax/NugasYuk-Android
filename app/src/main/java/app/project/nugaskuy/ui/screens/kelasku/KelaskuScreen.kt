package app.project.nugaskuy.ui.screens.kelasku

import android.graphics.BitmapFactory
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import app.project.nugaskuy.data.local.LocalMediaStorage
import app.project.nugaskuy.data.local.entity.KelasEntity
import app.project.nugaskuy.ui.components.CoachMarkTargetId
import app.project.nugaskuy.ui.components.KelasColorOption
import app.project.nugaskuy.ui.components.KelasIconOption
import app.project.nugaskuy.ui.components.KelasLogoBox
import app.project.nugaskuy.ui.components.SEMESTER_OPTIONS
import app.project.nugaskuy.ui.components.coachMarkTarget
import java.io.File
import java.util.Locale

private val HARI_OPTIONS = listOf(
    1 to "Senin",
    2 to "Selasa",
    3 to "Rabu",
    4 to "Kamis",
    5 to "Jumat",
    6 to "Sabtu",
    7 to "Minggu"
)

fun getNamaHari(hari: Int?): String? = HARI_OPTIONS.firstOrNull { it.first == hari }?.second

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun KelaskuScreen(
    openAddSheetInitially: Boolean = false,
    onAddSheetConsumed: () -> Unit = {},
    onNavigateToDetailKelas: (Int) -> Unit,
    viewModel: KelaskuViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsState()
    var showAddSheet by remember { mutableStateOf(false) }

    LaunchedEffect(openAddSheetInitially) {
        if (openAddSheetInitially) {
            showAddSheet = true
            onAddSheetConsumed()
        }
    }

    if (showAddSheet) {
        KelasFormBottomSheet(
            existingKelas = null,
            isDark = state.isDarkMode,
            onDismiss = { showAddSheet = false },
            onSave = { sem, nama, dosen, icon, logoUri, warna, hari, jamMulai, jamSelesai, ruangan, reminderAktif ->
                viewModel.tambahKelas(
                    semester = sem,
                    namaKelas = nama,
                    namaDosen = dosen,
                    iconName = icon,
                    logoUri = logoUri,
                    warnaLabel = warna,
                    jadwalHari = hari,
                    jadwalJamMulai = jamMulai,
                    jadwalJamSelesai = jamSelesai,
                    ruangan = ruangan,
                    reminderKelasAktif = reminderAktif
                )
                showAddSheet = false
            }
        )
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // 1. HEADER
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "NugasYuk!",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = "Halaman Kelasku",
                        fontSize = 24.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                }

                FilledIconButton(
                    onClick = { showAddSheet = true },
                    shape = RoundedCornerShape(14.dp),
                    colors = IconButtonDefaults.filledIconButtonColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary
                    ),
                    modifier = Modifier
                        .size(46.dp)
                        .coachMarkTarget(CoachMarkTargetId.ADD_KELAS_BTN)
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = "Tambah Kelas")
                }
            }
        }

        // 2. SEARCH BAR
        item {
            OutlinedTextField(
                value = state.searchQuery,
                onValueChange = viewModel::onSearchChange,
                placeholder = { Text("Cari Kelas...", fontSize = 14.sp) },
                leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
                trailingIcon = {
                    if (state.searchQuery.isNotEmpty()) {
                        IconButton(onClick = { viewModel.onSearchChange("") }) {
                            Icon(Icons.Rounded.Close, contentDescription = "Hapus")
                        }
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    unfocusedContainerColor = MaterialTheme.colorScheme.surface,
                    focusedContainerColor = MaterialTheme.colorScheme.surface,
                    unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
                ),
                modifier = Modifier.fillMaxWidth()
            )
        }

        // 3. FILTER DROPDOWN (Status & Semester)
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                FilterDropdownBox(
                    label = "Status: ${state.selectedStatus}",
                    options = listOf("Aktif", "Selesai", "Semua"),
                    onSelect = viewModel::onStatusChange,
                    modifier = Modifier.weight(1f)
                )
                FilterDropdownBox(
                    label = if (state.selectedSemester == "Semua") "Semester: Semua" else state.selectedSemester,
                    options = state.availableSemesters,
                    onSelect = viewModel::onSemesterChange,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        // 4. FILTER CHIP WARNA (All Colors + 8 Warna Label)
        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                item {
                    val isAllSelected = state.selectedColorFilter == null
                    Surface(
                        onClick = { viewModel.selectAllColors() },
                        shape = CircleShape,
                        color = if (isAllSelected) MaterialTheme.colorScheme.primary
                        else MaterialTheme.colorScheme.surface,
                        border = if (!isAllSelected) {
                            BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))
                        } else null
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Palette,
                                contentDescription = null,
                                tint = if (isAllSelected) MaterialTheme.colorScheme.onPrimary
                                else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(14.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "All Colors",
                                fontSize = 12.sp,
                                fontWeight = if (isAllSelected) FontWeight.Bold else FontWeight.Medium,
                                color = if (isAllSelected) MaterialTheme.colorScheme.onPrimary
                                else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                items(items = KelasColorOption.entries) { colorOpt ->
                    val isSelected = state.selectedColorFilter == colorOpt.key
                    val (_, bg) = KelasColorOption.getStyle(colorOpt.key, state.isDarkMode)
                    Surface(
                        onClick = { viewModel.onColorToggle(colorOpt.key) },
                        shape = CircleShape,
                        color = bg,
                        border = if (isSelected) BorderStroke(1.5.dp, colorOpt.accent) else null
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(8.dp)
                                    .clip(CircleShape)
                                    .background(colorOpt.accent)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = colorOpt.label,
                                fontSize = 12.sp,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                color = colorOpt.accent
                            )
                        }
                    }
                }
            }
        }

        // 5. SUBHEADER ATAU EMPTY STATE / DAFTAR KELAS
        if (state.filteredKelas.isEmpty()) {
            item {
                Spacer(modifier = Modifier.height(16.dp))
                Box(modifier = Modifier.coachMarkTarget(CoachMarkTargetId.KELAS_LIST_AREA)) {
                    EmptyKelasState(onTambahClick = { showAddSheet = true })
                }
            }
        } else {
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Daftar Mata Kuliah",
                        fontSize = 17.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Text(
                        text = "${state.filteredKelas.size} kelas",
                        fontSize = 13.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            itemsIndexed(state.filteredKelas, key = { _, item -> item.kelas.id }) { index, item ->
                Box(
                    modifier = if (index == 0) {
                        Modifier.coachMarkTarget(CoachMarkTargetId.KELAS_LIST_AREA)
                    } else {
                        Modifier
                    }
                ) {
                    KelaskuCardItem(
                        item = item,
                        isDark = state.isDarkMode,
                        onClick = { onNavigateToDetailKelas(item.kelas.id) }
                    )
                }
            }
        }
    }
}

@Composable
private fun FilterDropdownBox(
    label: String,
    options: List<String>,
    onSelect: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    var expanded by remember { mutableStateOf(false) }

    Box(modifier = modifier) {
        Surface(
            onClick = { expanded = true },
            shape = RoundedCornerShape(12.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = label,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Medium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Icon(
                    imageVector = Icons.Rounded.KeyboardArrowDown,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
            }
        }

        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            options.forEach { option ->
                DropdownMenuItem(
                    text = { Text(option, fontSize = 13.sp) },
                    onClick = {
                        onSelect(option)
                        expanded = false
                    }
                )
            }
        }
    }
}

@Composable
private fun KelaskuCardItem(
    item: KelasCardModel,
    isDark: Boolean,
    onClick: () -> Unit
) {
    val (accent, _) = KelasColorOption.getStyle(item.kelas.warnaLabel, isDark)
    val namaHari = getNamaHari(item.kelas.jadwalHari)
    val jamMulai = item.kelas.jadwalJamMulai
    val jamSelesai = item.kelas.jadwalJamSelesai

    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.Top) {
                KelasLogoBox(
                    iconName = item.kelas.iconName,
                    logoUri = item.kelas.logoUri,
                    warnaLabel = item.kelas.warnaLabel,
                    isDark = isDark,
                    boxSize = 46.dp,
                    iconSize = 24.dp,
                    cornerRadius = 12.dp
                )

                Spacer(modifier = Modifier.width(14.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = item.kelas.namaKelas,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = item.kelas.semester,
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Icon(
                    imageVector = Icons.Rounded.ChevronRight,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Outlined.Person,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = item.kelas.namaDosen,
                    fontSize = 13.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            // Info Jadwal Kelas jika diisi
            if (namaHari != null || !jamMulai.isNullOrBlank()) {
                Spacer(modifier = Modifier.height(6.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Schedule,
                        contentDescription = null,
                        tint = accent,
                        modifier = Modifier.size(15.dp)
                    )
                    val jadwalText = buildString {
                        if (namaHari != null) append(namaHari)
                        if (!jamMulai.isNullOrBlank()) {
                            if (isNotEmpty()) append(" • ")
                            append(jamMulai)
                            if (!jamSelesai.isNullOrBlank()) append(" - $jamSelesai")
                        }
                        if (!item.kelas.ruangan.isNullOrBlank()) {
                            append(" (${item.kelas.ruangan})")
                        }
                    }
                    Text(
                        text = jadwalText,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium,
                        color = accent,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    if (item.kelas.reminderKelasAktif) {
                        Icon(
                            imageVector = Icons.Rounded.NotificationsActive,
                            contentDescription = "Pengingat aktif",
                            tint = accent,
                            modifier = Modifier.size(14.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = if (item.totalTugas == 0) "Belum ada tugas"
                    else "${item.tugasSelesai} dari ${item.totalTugas} tugas",
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = "${item.progressPercent}% Tuntas",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    color = accent
                )
            }

            Spacer(modifier = Modifier.height(6.dp))

            LinearProgressIndicator(
                progress = { item.progressPercent / 100f },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(CircleShape),
                color = accent,
                trackColor = accent.copy(alpha = 0.2f)
            )
        }
    }
}

@Composable
private fun EmptyKelasState(onTambahClick: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 24.dp, vertical = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Box(
            modifier = Modifier
                .size(100.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.primaryContainer),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Outlined.MenuBook,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(48.dp)
            )
        }

        Spacer(modifier = Modifier.height(20.dp))

        Text(
            text = "Belum ada kelas.\nYuk tambahkan!",
            fontSize = 20.sp,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center,
            color = MaterialTheme.colorScheme.onBackground
        )

        Spacer(modifier = Modifier.height(8.dp))

        Text(
            text = "Simpan kelas, tugas, dan catatan kuliah dalam satu tempat yang rapi.",
            fontSize = 13.sp,
            textAlign = TextAlign.Center,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        Spacer(modifier = Modifier.height(24.dp))

        Button(
            onClick = onTambahClick,
            shape = RoundedCornerShape(14.dp),
            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
            modifier = Modifier
                .fillMaxWidth()
                .height(50.dp)
        ) {
            Icon(Icons.Rounded.Add, contentDescription = null)
            Spacer(modifier = Modifier.width(8.dp))
            Text("Tambah Kelas", fontWeight = FontWeight.Bold, fontSize = 15.sp)
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun KelasFormBottomSheet(
    existingKelas: KelasEntity?,
    isDark: Boolean,
    onDismiss: () -> Unit,
    onSave: (
        semester: String,
        namaKelas: String,
        namaDosen: String,
        iconName: String,
        logoUri: String?,
        warnaLabel: String,
        jadwalHari: Int?,
        jadwalJamMulai: String?,
        jadwalJamSelesai: String?,
        ruangan: String?,
        reminderKelasAktif: Boolean
    ) -> Unit
) {
    val context = LocalContext.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val isEditMode = existingKelas != null

    var selectedSemester by remember {
        mutableStateOf(
            if (existingKelas != null && SEMESTER_OPTIONS.contains(existingKelas.semester)) {
                existingKelas.semester
            } else {
                SEMESTER_OPTIONS[0]
            }
        )
    }
    var semesterExpanded by remember { mutableStateOf(false) }

    var namaMatkul by remember { mutableStateOf(existingKelas?.namaKelas ?: "") }
    var dosenPengampu by remember { mutableStateOf(existingKelas?.namaDosen ?: "") }
    var selectedIcon by remember { mutableStateOf(existingKelas?.iconName ?: "CODE") }
    var uploadedLogoPath by remember { mutableStateOf(existingKelas?.logoUri) }
    var selectedColor by remember { mutableStateOf(existingKelas?.warnaLabel ?: "BLUE") }

    // State Jadwal & Reminder
    var jadwalHari by remember { mutableStateOf(existingKelas?.jadwalHari) }
    var hariExpanded by remember { mutableStateOf(false) }
    var jadwalJamMulai by remember { mutableStateOf(existingKelas?.jadwalJamMulai ?: "") }
    var jadwalJamSelesai by remember { mutableStateOf(existingKelas?.jadwalJamSelesai ?: "") }
    var ruangan by remember { mutableStateOf(existingKelas?.ruangan ?: "") }
    var reminderAktif by remember { mutableStateOf(existingKelas?.reminderKelasAktif ?: false) }

    var showStartTimePicker by remember { mutableStateOf(false) }
    var showEndTimePicker by remember { mutableStateOf(false) }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            val savedPath = LocalMediaStorage.saveCompressedLogo(context, uri)
            if (savedPath != null) {
                uploadedLogoPath = savedPath
            }
        }
    }

    if (showStartTimePicker) {
        val parts = jadwalJamMulai.split(":")
        val timePickerState = rememberTimePickerState(
            initialHour = parts.getOrNull(0)?.toIntOrNull() ?: 8,
            initialMinute = parts.getOrNull(1)?.toIntOrNull() ?: 0,
            is24Hour = true
        )
        AlertDialog(
            onDismissRequest = { showStartTimePicker = false },
            title = { Text("Pilih Jam Mulai", fontWeight = FontWeight.Bold) },
            text = { TimePicker(state = timePickerState) },
            confirmButton = {
                TextButton(onClick = {
                    jadwalJamMulai = String.format(Locale.US, "%02d:%02d", timePickerState.hour, timePickerState.minute)
                    showStartTimePicker = false
                }) { Text("Pilih") }
            },
            dismissButton = {
                TextButton(onClick = { showStartTimePicker = false }) { Text("Batal") }
            }
        )
    }

    if (showEndTimePicker) {
        val parts = jadwalJamSelesai.split(":")
        val timePickerState = rememberTimePickerState(
            initialHour = parts.getOrNull(0)?.toIntOrNull() ?: 9,
            initialMinute = parts.getOrNull(1)?.toIntOrNull() ?: 40,
            is24Hour = true
        )
        AlertDialog(
            onDismissRequest = { showEndTimePicker = false },
            title = { Text("Pilih Jam Selesai", fontWeight = FontWeight.Bold) },
            text = { TimePicker(state = timePickerState) },
            confirmButton = {
                TextButton(onClick = {
                    jadwalJamSelesai = String.format(Locale.US, "%02d:%02d", timePickerState.hour, timePickerState.minute)
                    showEndTimePicker = false
                }) { Text("Pilih") }
            },
            dismissButton = {
                TextButton(onClick = { showEndTimePicker = false }) { Text("Batal") }
            }
        )
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp, vertical = 8.dp)
                .verticalScroll(rememberScrollState())
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = if (isEditMode) "Edit Kelas" else "Tambah Kelas",
                        fontSize = 22.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = if (isEditMode) "Perbarui informasi mata kuliahmu."
                        else "Mulai perjalanan belajar yang lebih teratur.",
                        fontSize = 13.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Rounded.Close, contentDescription = "Tutup")
                }
            }

            Spacer(modifier = Modifier.height(18.dp))

            Text("Semester", fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
            Spacer(modifier = Modifier.height(6.dp))
            Box {
                OutlinedTextField(
                    value = selectedSemester,
                    onValueChange = {},
                    readOnly = true,
                    trailingIcon = { Icon(Icons.Rounded.KeyboardArrowDown, null) },
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                Box(
                    modifier = Modifier
                        .matchParentSize()
                        .clickable { semesterExpanded = true }
                )
                DropdownMenu(
                    expanded = semesterExpanded,
                    onDismissRequest = { semesterExpanded = false }
                ) {
                    SEMESTER_OPTIONS.forEach { sem ->
                        DropdownMenuItem(
                            text = { Text(sem) },
                            onClick = {
                                selectedSemester = sem
                                semesterExpanded = false
                            }
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            Text("Nama Mata Kuliah", fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
            Spacer(modifier = Modifier.height(6.dp))
            OutlinedTextField(
                value = namaMatkul,
                onValueChange = { namaMatkul = it },
                placeholder = { Text("Contoh: Praktikum Dasar Pemrograman") },
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(modifier = Modifier.height(14.dp))

            Text("Dosen Pengampu", fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
            Spacer(modifier = Modifier.height(6.dp))
            OutlinedTextField(
                value = dosenPengampu,
                onValueChange = { dosenPengampu = it },
                placeholder = { Text("Contoh: Bp. M. Deden") },
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(modifier = Modifier.height(18.dp))

            // JADWAL KELAS & REMINDER (OPSIONAL)
            Text("Jadwal Kelas (Opsional)", fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
            Spacer(modifier = Modifier.height(8.dp))

            Box {
                OutlinedTextField(
                    value = getNamaHari(jadwalHari) ?: "Pilih Hari Kuliah",
                    onValueChange = {},
                    readOnly = true,
                    leadingIcon = { Icon(Icons.Outlined.CalendarToday, contentDescription = null, modifier = Modifier.size(18.dp)) },
                    trailingIcon = { Icon(Icons.Rounded.KeyboardArrowDown, null) },
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                Box(
                    modifier = Modifier
                        .matchParentSize()
                        .clickable { hariExpanded = true }
                )
                DropdownMenu(
                    expanded = hariExpanded,
                    onDismissRequest = { hariExpanded = false }
                ) {
                    DropdownMenuItem(
                        text = { Text("Kosongkan Hari") },
                        onClick = {
                            jadwalHari = null
                            reminderAktif = false
                            hariExpanded = false
                        }
                    )
                    HorizontalDivider()
                    HARI_OPTIONS.forEach { (hariInt, namaHari) ->
                        DropdownMenuItem(
                            text = { Text(namaHari) },
                            onClick = {
                                jadwalHari = hariInt
                                hariExpanded = false
                            }
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = { showStartTimePicker = true },
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Outlined.Schedule, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = if (jadwalJamMulai.isBlank()) "Jam Mulai" else jadwalJamMulai,
                        fontSize = 13.sp,
                        maxLines = 1
                    )
                }
                OutlinedButton(
                    onClick = { showEndTimePicker = true },
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Outlined.Schedule, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = if (jadwalJamSelesai.isBlank()) "Jam Selesai" else jadwalJamSelesai,
                        fontSize = 13.sp,
                        maxLines = 1
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            OutlinedTextField(
                value = ruangan,
                onValueChange = { ruangan = it },
                placeholder = { Text("Ruangan (Contoh: Lab 3 / Gedung B)") },
                leadingIcon = { Icon(Icons.Outlined.Room, contentDescription = null, modifier = Modifier.size(18.dp)) },
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(modifier = Modifier.height(8.dp))

            val canEnableReminder = jadwalHari != null && jadwalJamMulai.isNotBlank()
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Pengingat 15 Menit Sebelum Kelas", fontWeight = FontWeight.Medium, fontSize = 13.sp)
                    Text(
                        text = if (canEnableReminder) "Notifikasi otomatis berulang setiap minggu."
                        else "Pilih hari & jam mulai untuk mengaktifkan.",
                        fontSize = 11.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Switch(
                    checked = reminderAktif && canEnableReminder,
                    onCheckedChange = { reminderAktif = it },
                    enabled = canEnableReminder
                )
            }

            Spacer(modifier = Modifier.height(16.dp))

            Text("Pilih Logo Kelas", fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
            Text(
                "Pilih ikon bawaan atau unggah foto logo (otomatis dikompres 256x256 px).",
                fontSize = 12.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(10.dp))

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                val previewBitmap = remember(uploadedLogoPath) {
                    if (!uploadedLogoPath.isNullOrBlank()) {
                        val f = File(uploadedLogoPath!!)
                        if (f.exists()) BitmapFactory.decodeFile(f.absolutePath)?.asImageBitmap() else null
                    } else null
                }
                val (accentColor, _) = KelasColorOption.getStyle(selectedColor, isDark)

                if (previewBitmap != null) {
                    Box(
                        modifier = Modifier
                            .size(54.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .border(
                                BorderStroke(
                                    2.dp,
                                    if (isDark) accentColor else MaterialTheme.colorScheme.primary
                                ),
                                RoundedCornerShape(12.dp)
                            )
                    ) {
                        Image(
                            bitmap = previewBitmap,
                            contentDescription = "Preview Logo",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                }

                OutlinedButton(
                    onClick = {
                        photoPickerLauncher.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                        )
                    },
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Outlined.AddPhotoAlternate, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = if (uploadedLogoPath != null) "Ganti Foto Logo" else "Upload Foto Logo",
                        fontSize = 13.sp
                    )
                }

                if (uploadedLogoPath != null) {
                    IconButton(onClick = { uploadedLogoPath = null }) {
                        Icon(
                            Icons.Outlined.Delete,
                            contentDescription = "Hapus Foto",
                            tint = MaterialTheme.colorScheme.error
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                KelasIconOption.entries.forEach { opt ->
                    val active = uploadedLogoPath == null && selectedIcon == opt.key
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .aspectRatio(1f)
                            .clip(RoundedCornerShape(12.dp))
                            .background(
                                if (active) MaterialTheme.colorScheme.primaryContainer
                                else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                            )
                            .border(
                                width = if (active) 2.dp else 0.dp,
                                color = if (active) MaterialTheme.colorScheme.primary else Color.Transparent,
                                shape = RoundedCornerShape(12.dp)
                            )
                            .clickable {
                                uploadedLogoPath = null
                                selectedIcon = opt.key
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = opt.icon,
                            contentDescription = opt.key,
                            tint = if (active) MaterialTheme.colorScheme.primary
                            else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            Text("Warna Label", fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
            Spacer(modifier = Modifier.height(10.dp))
            LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                items(items = KelasColorOption.entries) { colorOpt ->
                    val active = selectedColor == colorOpt.key
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(colorOpt.accent)
                            .border(
                                width = if (active) 2.5.dp else 0.dp,
                                color = if (active) MaterialTheme.colorScheme.onSurface else Color.Transparent,
                                shape = CircleShape
                            )
                            .clickable { selectedColor = colorOpt.key },
                        contentAlignment = Alignment.Center
                    ) {
                        if (active) {
                            Icon(
                                imageVector = Icons.Rounded.Check,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(24.dp))

            Button(
                onClick = {
                    onSave(
                        selectedSemester,
                        namaMatkul,
                        dosenPengampu,
                        selectedIcon,
                        uploadedLogoPath,
                        selectedColor,
                        jadwalHari,
                        jadwalJamMulai.takeIf { it.isNotBlank() },
                        jadwalJamSelesai.takeIf { it.isNotBlank() },
                        ruangan.trim().takeIf { it.isNotBlank() },
                        reminderAktif && canEnableReminder
                    )
                },
                enabled = namaMatkul.isNotBlank() && dosenPengampu.isNotBlank(),
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
            ) {
                Text(
                    text = if (isEditMode) "Simpan Perubahan" else "Simpan Kelas",
                    fontWeight = FontWeight.Bold,
                    fontSize = 16.sp
                )
            }

            Spacer(modifier = Modifier.height(24.dp))
        }
    }
}