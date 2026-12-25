package app.project.nugaskuy.ui.screens.profil

import android.content.Context
import android.content.Intent
import android.graphics.BitmapFactory
import android.net.Uri
import android.os.Build
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.Crossfade
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material.icons.outlined.*
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.core.graphics.drawable.toBitmap
import androidx.core.net.toUri
import androidx.hilt.navigation.compose.hiltViewModel
import app.project.nugaskuy.R
import app.project.nugaskuy.ui.components.CoachMarkTargetId
import app.project.nugaskuy.ui.components.coachMarkTarget
import app.project.nugaskuy.ui.screens.auth.AuthViewModel
import java.io.File
import app.project.nugaskuy.BuildConfig

private enum class ProfilSubScreen {
    MAIN,
    EDIT_PROFIL,
    PENGATURAN_NOTIFIKASI,
    TENTANG_APLIKASI,
    TIPS_PRODUKTIF
}

private const val NUGASYUK_REPO_URL = "https://github.com/Jhamax/NugasYuk-Android"
private const val NUGASYUK_README_URL = "https://github.com/Jhamax/NugasYuk-Android/#readme"
private const val NUGASYUK_ISSUES_URL = "https://github.com/Jhamax/NugasYuk-Android/issues/new"
private const val NUGASYUK_BUG_EMAIL = "nugasyuksupport@gmail.com"

@Composable
fun ProfilScreen(
    onOpenNotifikasi: () -> Unit,
    onLogout: () -> Unit,
    viewModel: ProfilViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsState()
    val editState by viewModel.editState.collectAsState()
    val deleteState by viewModel.deleteState.collectAsState()

    var activeSubScreen by rememberSaveable { mutableStateOf(ProfilSubScreen.MAIN) }
    var showLogoutDialog by remember { mutableStateOf(false) }
    var showDeleteAccountDialog by remember { mutableStateOf(false) }
    var deleteConfirmationInput by remember { mutableStateOf("") }
    var showVersionDialog by remember { mutableStateOf(false) }
    var showDeveloperDialog by remember { mutableStateOf(false) }
    var showReportBugDialog by remember { mutableStateOf(false) }

    val isGuestAccount = state.user?.email == AuthViewModel.GUEST_EMAIL

    BackHandler(enabled = activeSubScreen != ProfilSubScreen.MAIN) {
        viewModel.resetEditState()
        activeSubScreen = ProfilSubScreen.MAIN
    }

    Crossfade(targetState = activeSubScreen, label = "ProfilSubScreenCrossfade") { screen ->
        when (screen) {
            ProfilSubScreen.MAIN -> {
                ProfilMainContent(
                    state = state,
                    isGuestAccount = isGuestAccount,
                    onOpenNotifikasi = onOpenNotifikasi,
                    onToggleDarkMode = viewModel::toggleDarkMode,
                    onOpenPengaturanNotifikasi = { activeSubScreen = ProfilSubScreen.PENGATURAN_NOTIFIKASI },
                    onOpenEditProfil = {
                        viewModel.resetEditState()
                        activeSubScreen = ProfilSubScreen.EDIT_PROFIL
                    },
                    onOpenTipsProduktif = { activeSubScreen = ProfilSubScreen.TIPS_PRODUKTIF },
                    onOpenTentangAplikasi = { activeSubScreen = ProfilSubScreen.TENTANG_APLIKASI },
                    onOpenVersiInfo = { showVersionDialog = true },
                    onOpenPengembangInfo = { showDeveloperDialog = true },
                    onOpenLaporkanMasalah = { showReportBugDialog = true },
                    onRequestLogout = { showLogoutDialog = true }
                )
            }

            ProfilSubScreen.EDIT_PROFIL -> {
                EditProfilContent(
                    state = state,
                    editState = editState,
                    isGuestAccount = isGuestAccount,
                    onOpenNotifikasi = onOpenNotifikasi,
                    onBack = {
                        viewModel.resetEditState()
                        activeSubScreen = ProfilSubScreen.MAIN
                    },
                    onSave = { context, nama, pass, confirmPass, photoUri ->
                        viewModel.updateProfil(context, nama, pass, confirmPass, photoUri)
                    },
                    onSuccessHandled = {
                        viewModel.resetEditState()
                        activeSubScreen = ProfilSubScreen.MAIN
                    },
                    onRequestDeleteAccount = {
                        deleteConfirmationInput = ""
                        viewModel.resetDeleteState()
                        showDeleteAccountDialog = true
                    }
                )
            }

            ProfilSubScreen.PENGATURAN_NOTIFIKASI -> {
                PengaturanNotifikasiContent(
                    state = state,
                    onOpenNotifikasi = onOpenNotifikasi,
                    onBack = { activeSubScreen = ProfilSubScreen.MAIN },
                    onToggleTenggatTugas = viewModel::toggleNotifTenggatTugas,
                    onToggleTugasSelesai = viewModel::toggleNotifTugasSelesai,
                    onToggleFokusPomodoro = viewModel::toggleNotifFokusPomodoro,
                    onToggleGetarPerangkat = viewModel::toggleNotifGetarPerangkat
                )
            }

            ProfilSubScreen.TENTANG_APLIKASI -> {
                TentangAplikasiContent(
                    unreadNotifCount = state.unreadNotifCount,
                    onOpenNotifikasi = onOpenNotifikasi,
                    onBack = { activeSubScreen = ProfilSubScreen.MAIN }
                )
            }

            ProfilSubScreen.TIPS_PRODUKTIF -> {
                TipsProduktifScreen(
                    unreadNotifCount = state.unreadNotifCount,
                    onOpenNotifikasi = onOpenNotifikasi,
                    onNavigateBack = { activeSubScreen = ProfilSubScreen.MAIN }
                )
            }
        }
    }

    // Dialog Konfirmasi Keluar Akun
    if (showLogoutDialog) {
        AlertDialog(
            onDismissRequest = { showLogoutDialog = false },
            icon = {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.Logout,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.error
                )
            },
            title = {
                Text(
                    text = "Keluar dari Akun?",
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Text(
                    text = "Data tugas, kelas, dan catatanmu tetap tersimpan aman secara lokal di perangkat ini. Kamu bisa masuk kembali kapan saja.",
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showLogoutDialog = false
                        viewModel.logout(onLogout)
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.error
                    )
                ) {
                    Text("Keluar", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showLogoutDialog = false }) {
                    Text("Batal")
                }
            }
        )
    }

    // Dialog Konfirmasi Hapus Akun Permanen / Reset Akun Tamu
    if (showDeleteAccountDialog) {
        val targetPhrase = if (isGuestAccount) {
            ProfilViewModel.RESET_GUEST_PHRASE
        } else {
            ProfilViewModel.DELETE_ACCOUNT_PHRASE
        }
        val isPhraseMatched = deleteConfirmationInput.trim() == targetPhrase

        AlertDialog(
            onDismissRequest = {
                if (!deleteState.isDeleting) {
                    showDeleteAccountDialog = false
                    viewModel.resetDeleteState()
                }
            },
            icon = {
                Icon(
                    imageVector = Icons.Rounded.DeleteForever,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.error,
                    modifier = Modifier.size(32.dp)
                )
            },
            title = {
                Text(
                    text = if (isGuestAccount) "Reset Data Akun Tamu?" else "Hapus Akun Permanen?",
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.error,
                    textAlign = TextAlign.Center
                )
            },
            text = {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = if (isGuestAccount) {
                            "Seluruh kelas, tugas, catatan, riwayat Pomodoro, dan notifikasi pada Mode Tamu akan dihapus permanen. Saat masuk Mode Tamu lagi nanti, sesi akan dimulai dari awal."
                        } else {
                            "Tindakan ini tidak dapat dibatalkan! Akun beserta seluruh kelas, tugas, catatan, riwayat Pomodoro, dan notifikasi di perangkat ini akan dihapus permanen."
                        },
                        fontSize = 12.5.sp,
                        lineHeight = 18.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    Text(
                        text = "Untuk melanjutkan, ketik kalimat berikut dengan tepat:",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface
                    )

                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.45f),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.4f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = targetPhrase,
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.error,
                            modifier = Modifier.padding(10.dp)
                        )
                    }

                    OutlinedTextField(
                        value = deleteConfirmationInput,
                        onValueChange = { deleteConfirmationInput = it },
                        placeholder = {
                            Text(
                                text = "Ketik kalimat konfirmasi di sini...",
                                fontSize = 12.sp
                            )
                        },
                        enabled = !deleteState.isDeleting,
                        shape = RoundedCornerShape(12.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = MaterialTheme.colorScheme.error,
                            cursorColor = MaterialTheme.colorScheme.error
                        ),
                        modifier = Modifier.fillMaxWidth()
                    )

                    if (deleteState.errorMessage != null) {
                        Text(
                            text = deleteState.errorMessage!!,
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.error,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.deleteCurrentAccountPermanently(
                            confirmationInput = deleteConfirmationInput,
                            onAccountDeleted = {
                                showDeleteAccountDialog = false
                                onLogout()
                            }
                        )
                    },
                    enabled = isPhraseMatched && !deleteState.isDeleting,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.error,
                        disabledContainerColor = MaterialTheme.colorScheme.error.copy(alpha = 0.35f)
                    )
                ) {
                    if (deleteState.isDeleting) {
                        CircularProgressIndicator(
                            color = MaterialTheme.colorScheme.onError,
                            strokeWidth = 2.dp,
                            modifier = Modifier.size(18.dp)
                        )
                    } else {
                        Text(
                            text = if (isGuestAccount) "Reset Data Tamu" else "Hapus Permanen",
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        showDeleteAccountDialog = false
                        viewModel.resetDeleteState()
                    },
                    enabled = !deleteState.isDeleting
                ) {
                    Text("Batal")
                }
            }
        )
    }

    // Dialog Informasi Versi Aplikasi (GitHub / Release)
    if (showVersionDialog) {
        val context = LocalContext.current
        AlertDialog(
            onDismissRequest = { showVersionDialog = false },
            icon = {
                Icon(
                    imageVector = Icons.Rounded.FormatListBulleted,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary
                )
            },
            title = {
                Text(
                    text = "Versi Aplikasi v${BuildConfig.VERSION_NAME}",
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Text(
                    text = "Rilis proyek akademik NugasYuk (offline-first). Catatan rilis dan kode sumber dikelola melalui GitHub tim pengembang.",
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showVersionDialog = false
                        openExternalLink(context, NUGASYUK_REPO_URL)
                    }
                ) {
                    Icon(
                        imageVector = Icons.Rounded.OpenInNew,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Buka di GitHub", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showVersionDialog = false }) {
                    Text("Tutup")
                }
            }
        )
    }

    // Dialog Informasi Pengembang (Tim 3)
    if (showDeveloperDialog) {
        val context = LocalContext.current
        AlertDialog(
            onDismissRequest = { showDeveloperDialog = false },
            icon = {
                Icon(
                    imageVector = Icons.Rounded.Groups,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary
                )
            },
            title = {
                Text(
                    text = "Pengembang • Tim 3",
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Teknik Informatika — UIN Sunan Gunung Djati Bandung",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = "Dikembangkan oleh Tim 3 untuk mata kuliah praktikum/proyek pengembangan aplikasi mobile berbasis Android.",
                        fontSize = 12.5.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        showDeveloperDialog = false
                        openExternalLink(context, NUGASYUK_README_URL)
                    }
                ) {
                    Icon(
                        imageVector = Icons.Rounded.OpenInNew,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Repo GitHub", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeveloperDialog = false }) {
                    Text("Tutup")
                }
            }
        )
    }

    // Dialog Laporkan Masalah / Bug
    if (showReportBugDialog) {
        val context = LocalContext.current
        AlertDialog(
            onDismissRequest = { showReportBugDialog = false },
            icon = {
                Icon(
                    imageVector = Icons.Rounded.BugReport,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary
                )
            },
            title = {
                Text(
                    text = "Laporkan Masalah / Bug",
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Menemukan error, tampilan kurang pas, atau punya saran fitur? Pilih jalur laporan di bawah ini:",
                        fontSize = 13.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = "• GitHub Issues: Format laporan otomatis terisi di browser.\n• Kirim Email: Langsung membuka Gmail ke $NUGASYUK_BUG_EMAIL dengan format siap kirim.",
                        fontSize = 12.sp,
                        lineHeight = 18.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        showReportBugDialog = false
                        openGitHubBugReport(context)
                    }
                ) {
                    Icon(
                        imageVector = Icons.Rounded.OpenInNew,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("GitHub Issues", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        showReportBugDialog = false
                        sendBugReportEmail(context)
                    }
                ) {
                    Text("Kirim Email", fontWeight = FontWeight.SemiBold)
                }
            }
        )
    }
}

private fun openExternalLink(context: Context, url: String) {
    try {
        val intent = Intent(Intent.ACTION_VIEW, url.toUri()).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(intent)
    } catch (_: Exception) {
    }
}

private fun getBugReportDeviceInfo(): String {
    val manufacturer = Build.MANUFACTURER.replaceFirstChar { it.uppercase() }
    return "$manufacturer ${Build.MODEL} (Android ${Build.VERSION.RELEASE})"
}

private fun openGitHubBugReport(context: Context) {
    val appVersion = "v${BuildConfig.VERSION_NAME}"
    val deviceName = getBugReportDeviceInfo()
    val title = "[Keluhan / Saran / Bug] - "
    val body = """
        Halo Tim NugasYuk,

        Saya ingin menyampaikan:
        - **Jenis laporan:** [Keluhan / Saran / Bug]
        - **Versi aplikasi:** $appVersion
        - **Perangkat:** $deviceName

        ### Deskripsi
        [Tuliskan masalah atau saran Anda di sini]

        ### Langkah memunculkan ulang (jika bug)
        1. 
        2. 
    """.trimIndent()

    val urlWithParams = NUGASYUK_ISSUES_URL.toUri().buildUpon()
        .appendQueryParameter("title", title)
        .appendQueryParameter("body", body)
        .build()
        .toString()

    openExternalLink(context, urlWithParams)
}

private fun sendBugReportEmail(context: Context) {
    val appVersion = "v${BuildConfig.VERSION_NAME}"
    val deviceName = getBugReportDeviceInfo()
    val subject = "[Keluhan / Saran / Bug] - NugasYuk"
    val body = """
        Halo Tim NugasYuk,

        Saya ingin menyampaikan:
        • Jenis laporan: [Keluhan/Saran/Bug]
        • Versi aplikasi: $appVersion
        • Perangkat: $deviceName

        Deskripsi:
        [Tuliskan masalah atau saran Anda di sini]

        Terima kasih.
    """.trimIndent()

    val gmailIntent = Intent(Intent.ACTION_SENDTO).apply {
        data = "mailto:".toUri()
        setPackage("com.google.android.gm")
        putExtra(Intent.EXTRA_EMAIL, arrayOf(NUGASYUK_BUG_EMAIL))
        putExtra(Intent.EXTRA_SUBJECT, subject)
        putExtra(Intent.EXTRA_TEXT, body)
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }

    try {
        context.startActivity(gmailIntent)
    } catch (_: Exception) {
        val fallbackIntent = Intent(Intent.ACTION_SENDTO).apply {
            data = "mailto:".toUri()
            putExtra(Intent.EXTRA_EMAIL, arrayOf(NUGASYUK_BUG_EMAIL))
            putExtra(Intent.EXTRA_SUBJECT, subject)
            putExtra(Intent.EXTRA_TEXT, body)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        try {
            context.startActivity(Intent.createChooser(fallbackIntent, "Kirim laporan lewat..."))
        } catch (_: Exception) {
            Toast.makeText(context, "Tidak ada aplikasi email ditemukan di perangkat ini.", Toast.LENGTH_SHORT).show()
        }
    }
}

// =========================================================================
// 1. HALAMAN PROFIL & PENGATURAN (MAIN)
// =========================================================================

@Composable
private fun ProfilMainContent(
    state: ProfilUiState,
    isGuestAccount: Boolean,
    onOpenNotifikasi: () -> Unit,
    onToggleDarkMode: (Boolean) -> Unit,
    onOpenPengaturanNotifikasi: () -> Unit,
    onOpenEditProfil: () -> Unit,
    onOpenTipsProduktif: () -> Unit,
    onOpenTentangAplikasi: () -> Unit,
    onOpenVersiInfo: () -> Unit,
    onOpenPengembangInfo: () -> Unit,
    onOpenLaporkanMasalah: () -> Unit,
    onRequestLogout: () -> Unit
) {
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            ProfilTopHeader(
                title = "Halaman Profil & Pengaturan",
                showBackButton = false,
                unreadNotifCount = state.unreadNotifCount,
                onBack = {},
                onOpenNotifikasi = onOpenNotifikasi
            )
        }

        // Kartu Avatar & Identitas Mahasiswa
        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 8.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                ProfilAvatar(
                    fotoUri = state.user?.fotoUri,
                    previewUri = null,
                    size = 96.dp
                )

                Spacer(modifier = Modifier.height(12.dp))

                Text(
                    text = state.user?.namaLengkap ?: "Mahasiswa NugasYuk",
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onBackground,
                    textAlign = TextAlign.Center,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )

                Spacer(modifier = Modifier.height(2.dp))

                Text(
                    text = when {
                        isGuestAccount -> "NugasYuk! • Mode Tamu"
                        !state.user?.nim.isNullOrBlank() -> "NugasYuk! • ${state.user?.nim}"
                        else -> "NugasYuk!"
                    },
                    fontSize = 12.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.primary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )

                Text(
                    text = if (isGuestAccount) {
                        "Akun lokal sementara di perangkat ini"
                    } else {
                        state.user?.email?.takeIf { it.isNotBlank() } ?: "Ubah dan atur sesukamu"
                    },
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        // Section: Preferensi Aplikasi
        item {
            SectionTitle("Preferensi Aplikasi")
        }

        item {
            ProfilSwitchCard(
                icon = Icons.Rounded.DarkMode,
                title = "Mode Gelap",
                subtitle = "Beralih ke mode gelap atau terang",
                checked = state.isDarkMode,
                onCheckedChange = onToggleDarkMode
            )
        }

        // TARGET COACH MARK: Pengaturan Notifikasi & Edit Profil
        item {
            Column(
                verticalArrangement = Arrangement.spacedBy(14.dp),
                modifier = Modifier.coachMarkTarget(CoachMarkTargetId.PROFIL_AND_NOTIF)
            ) {
                ProfilMenuCard(
                    icon = Icons.Rounded.NotificationsActive,
                    title = "Pengaturan Notifikasi",
                    subtitle = "Kelola pengingat tugas & Fokus Pomodoro",
                    onClick = onOpenPengaturanNotifikasi
                )

                ProfilMenuCard(
                    icon = Icons.Rounded.ManageAccounts,
                    title = "Edit Profil",
                    subtitle = if (isGuestAccount) {
                        "Ubah nama, foto, atau reset data akun tamu"
                    } else {
                        "Mengubah nama, foto, sandi, atau hapus akun"
                    },
                    onClick = onOpenEditProfil
                )
            }
        }

        item {
            ProfilMenuCard(
                icon = Icons.Rounded.Lightbulb,
                title = "Tips Produktif",
                subtitle = "Kumpulan tips belajar dan manajemen waktu",
                onClick = onOpenTipsProduktif
            )
        }

        // Section: Informasi Aplikasi
        item {
            Spacer(modifier = Modifier.height(4.dp))
            SectionTitle("Informasi Aplikasi")
        }

        item {
            ProfilMenuCard(
                icon = Icons.Rounded.Info,
                title = "Tentang NugasYuk",
                subtitle = "Lisensi pengguna & kebijakan privasi",
                onClick = onOpenTentangAplikasi
            )
        }

        item {
            ProfilInfoValueCard(
                icon = Icons.Rounded.FormatListBulleted,
                title = "Versi Aplikasi",
                subtitle = "NugasYuk v${BuildConfig.VERSION_NAME} • GitHub Release",
                trailingValue = "v${BuildConfig.VERSION_NAME}",
                onClick = onOpenVersiInfo
            )
        }

        item {
            ProfilInfoValueCard(
                icon = Icons.Rounded.Groups,
                title = "Pengembang",
                subtitle = "Teknik Informatika UIN Bandung",
                trailingValue = "Tim 3",
                onClick = onOpenPengembangInfo
            )
        }

        item {
            ProfilMenuCard(
                icon = Icons.Rounded.BugReport,
                title = "Laporkan Masalah / Bug",
                subtitle = "Kirim kendala, error, atau saran ke Tim 3",
                onClick = onOpenLaporkanMasalah
            )
        }

        // Tombol Keluar Akun
        item {
            Spacer(modifier = Modifier.height(6.dp))
            OutlinedButton(
                onClick = onRequestLogout,
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.6f)),
                colors = ButtonDefaults.outlinedButtonColors(
                    contentColor = MaterialTheme.colorScheme.error
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.Logout,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "Keluar dari Akun",
                    fontSize = 14.5.sp,
                    fontWeight = FontWeight.Bold
                )
            }
            Spacer(modifier = Modifier.height(12.dp))
        }
    }
}

// =========================================================================
// 2. HALAMAN EDIT PROFIL + ZONA BERBAHAYA (HAPUS AKUN / RESET TAMU)
// =========================================================================

@Composable
private fun EditProfilContent(
    state: ProfilUiState,
    editState: EditProfilActionState,
    isGuestAccount: Boolean,
    onOpenNotifikasi: () -> Unit,
    onBack: () -> Unit,
    onSave: (Context, String, String, String, Uri?) -> Unit,
    onSuccessHandled: () -> Unit,
    onRequestDeleteAccount: () -> Unit
) {
    val context = LocalContext.current
    var namaLengkap by remember(state.user?.id) {
        mutableStateOf(state.user?.namaLengkap.orEmpty())
    }
    var newPassword by remember { mutableStateOf("") }
    var confirmPassword by remember { mutableStateOf("") }
    var passVisible by remember { mutableStateOf(false) }
    var confirmPassVisible by remember { mutableStateOf(false) }
    var selectedPhotoUri by remember { mutableStateOf<Uri?>(null) }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        if (uri != null) {
            selectedPhotoUri = uri
        }
    }

    LaunchedEffect(editState.successMessage) {
        if (editState.successMessage != null) {
            onSuccessHandled()
        }
    }

    val fieldContainerColor = if (state.isDarkMode) {
        MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f)
    } else {
        MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .imePadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 16.dp)
    ) {
        ProfilTopHeader(
            title = "Edit Profil",
            showBackButton = true,
            unreadNotifCount = state.unreadNotifCount,
            onBack = onBack,
            onOpenNotifikasi = onOpenNotifikasi
        )

        Spacer(modifier = Modifier.height(20.dp))

        Box(
            modifier = Modifier.fillMaxWidth(),
            contentAlignment = Alignment.Center
        ) {
            Box(
                modifier = Modifier
                    .size(106.dp)
                    .clickable { photoPickerLauncher.launch("image/*") },
                contentAlignment = Alignment.Center
            ) {
                ProfilAvatar(
                    fotoUri = state.user?.fotoUri,
                    previewUri = selectedPhotoUri,
                    size = 100.dp
                )

                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary),
                    shadowElevation = 2.dp,
                    modifier = Modifier
                        .size(34.dp)
                        .align(Alignment.BottomEnd)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Rounded.PhotoCamera,
                            contentDescription = "Ubah Foto Profil",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(18.dp))

        Text(
            text = "Perbarui Informasi Profil Anda\nUntuk Akurasi Data",
            fontSize = 18.sp,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onBackground,
            lineHeight = 24.sp
        )

        Spacer(modifier = Modifier.height(16.dp))

        Surface(
            shape = RoundedCornerShape(18.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Nama Lengkap",
                            fontSize = 13.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "${namaLengkap.length}/${AuthViewModel.MAX_NAMA_LENGTH}",
                            fontSize = 11.5.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    OutlinedTextField(
                        value = namaLengkap,
                        onValueChange = {
                            if (it.length <= AuthViewModel.MAX_NAMA_LENGTH) namaLengkap = it
                        },
                        placeholder = { Text("Contoh Nama Mahasiswa", fontSize = 13.sp) },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Outlined.Person,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary
                            )
                        },
                        singleLine = true,
                        shape = RoundedCornerShape(24.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedContainerColor = fieldContainerColor,
                            unfocusedContainerColor = fieldContainerColor,
                            focusedBorderColor = MaterialTheme.colorScheme.primary,
                            unfocusedBorderColor = Color.Transparent
                        ),
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                if (!isGuestAccount) {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = "Kata Sandi Baru",
                            fontSize = 13.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        OutlinedTextField(
                            value = newPassword,
                            onValueChange = {
                                if (it.length <= AuthViewModel.MAX_PASSWORD_LENGTH) newPassword = it
                            },
                            placeholder = { Text("Kosongkan jika tidak diubah", fontSize = 13.sp) },
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Outlined.Lock,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary
                                )
                            },
                            trailingIcon = {
                                IconButton(onClick = { passVisible = !passVisible }) {
                                    Icon(
                                        imageVector = if (passVisible) Icons.Default.Visibility else Icons.Default.VisibilityOff,
                                        contentDescription = "Toggle Sandi"
                                    )
                                }
                            },
                            singleLine = true,
                            visualTransformation = if (passVisible) VisualTransformation.None else PasswordVisualTransformation(),
                            shape = RoundedCornerShape(24.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedContainerColor = fieldContainerColor,
                                unfocusedContainerColor = fieldContainerColor,
                                focusedBorderColor = MaterialTheme.colorScheme.primary,
                                unfocusedBorderColor = Color.Transparent
                            ),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }

                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = "Konfirmasi Sandi Baru",
                            fontSize = 13.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        OutlinedTextField(
                            value = confirmPassword,
                            onValueChange = {
                                if (it.length <= AuthViewModel.MAX_PASSWORD_LENGTH) confirmPassword = it
                            },
                            placeholder = { Text("Konfirmasi Sandi Baru Anda", fontSize = 13.sp) },
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Outlined.Lock,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary
                                )
                            },
                            trailingIcon = {
                                IconButton(onClick = { confirmPassVisible = !confirmPassVisible }) {
                                    Icon(
                                        imageVector = if (confirmPassVisible) Icons.Default.Visibility else Icons.Default.VisibilityOff,
                                        contentDescription = "Toggle Konfirmasi Sandi"
                                    )
                                }
                            },
                            singleLine = true,
                            visualTransformation = if (confirmPassVisible) VisualTransformation.None else PasswordVisualTransformation(),
                            shape = RoundedCornerShape(24.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedContainerColor = fieldContainerColor,
                                unfocusedContainerColor = fieldContainerColor,
                                focusedBorderColor = MaterialTheme.colorScheme.primary,
                                unfocusedBorderColor = Color.Transparent
                            ),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }

                if (editState.errorMessage != null) {
                    Text(
                        text = editState.errorMessage,
                        color = MaterialTheme.colorScheme.error,
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.Medium
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(22.dp))

        Button(
            onClick = {
                onSave(context, namaLengkap, newPassword, confirmPassword, selectedPhotoUri)
            },
            enabled = !editState.isSaving,
            shape = RoundedCornerShape(28.dp),
            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
            modifier = Modifier
                .fillMaxWidth()
                .height(50.dp)
        ) {
            if (editState.isSaving) {
                CircularProgressIndicator(
                    color = MaterialTheme.colorScheme.onPrimary,
                    strokeWidth = 2.5.dp,
                    modifier = Modifier.size(22.dp)
                )
            } else {
                Text(
                    text = "Simpan Perubahan Profil",
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        OutlinedButton(
            onClick = onBack,
            enabled = !editState.isSaving,
            shape = RoundedCornerShape(28.dp),
            border = BorderStroke(1.2.dp, MaterialTheme.colorScheme.primary),
            colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.primary),
            modifier = Modifier
                .fillMaxWidth()
                .height(50.dp)
        ) {
            Text(
                text = "Batal",
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold
            )
        }

        // --- ZONA BERBAHAYA: HAPUS AKUN PERMANEN / RESET AKUN TAMU ---
        Spacer(modifier = Modifier.height(26.dp))
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))
        Spacer(modifier = Modifier.height(18.dp))

        Surface(
            shape = RoundedCornerShape(16.dp),
            color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.25f),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.45f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.WarningAmber,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.error,
                        modifier = Modifier.size(20.dp)
                    )
                    Text(
                        text = "Zona Berbahaya",
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.error
                    )
                }

                Text(
                    text = if (isGuestAccount) {
                        "Menghapus dan mengatur ulang seluruh kelas, tugas, catatan, serta riwayat Pomodoro pada Mode Tamu ke kondisi awal."
                    } else {
                        "Menghapus akun beserta seluruh kelas, tugas, catatan, dan riwayat Pomodoro secara permanen dari perangkat ini."
                    },
                    fontSize = 12.sp,
                    lineHeight = 17.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Spacer(modifier = Modifier.height(4.dp))

                OutlinedButton(
                    onClick = onRequestDeleteAccount,
                    enabled = !editState.isSaving,
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.error),
                    colors = ButtonDefaults.outlinedButtonColors(
                        contentColor = MaterialTheme.colorScheme.error
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(46.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.DeleteForever,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = if (isGuestAccount) "Reset Data Akun Tamu" else "Hapus Akun Permanen",
                        fontSize = 13.5.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(20.dp))
    }
}

// =========================================================================
// 3. HALAMAN PENGATURAN NOTIFIKASI
// =========================================================================

@Composable
private fun PengaturanNotifikasiContent(
    state: ProfilUiState,
    onOpenNotifikasi: () -> Unit,
    onBack: () -> Unit,
    onToggleTenggatTugas: (Boolean) -> Unit,
    onToggleTugasSelesai: (Boolean) -> Unit,
    onToggleFokusPomodoro: (Boolean) -> Unit,
    onToggleGetarPerangkat: (Boolean) -> Unit
) {
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            ProfilTopHeader(
                title = "Pengaturan Notifikasi",
                showBackButton = true,
                unreadNotifCount = state.unreadNotifCount,
                onBack = onBack,
                onOpenNotifikasi = onOpenNotifikasi
            )
        }

        item {
            Spacer(modifier = Modifier.height(4.dp))
            SectionTitle("Notifikasi Tugas")
        }

        item {
            NotifikasiToggleCard(
                title = "Pengingat Tenggat & Terlambat",
                subtitle = "\"Ingatkan saat tugas H-1, H-3 jam, atau melewati batas waktu\"",
                checked = state.notifTenggatTugas,
                onCheckedChange = onToggleTenggatTugas
            )
        }

        item {
            NotifikasiToggleCard(
                title = "Notifikasi Tugas Selesai",
                subtitle = "\"Tampilkan pemberitahuan ketika tugas berhasil diselesaikan\"",
                checked = state.notifTugasSelesai,
                onCheckedChange = onToggleTugasSelesai
            )
        }

        item {
            Spacer(modifier = Modifier.height(4.dp))
            SectionTitle("Notifikasi Fokus")
        }

        item {
            NotifikasiToggleCard(
                title = "Notifikasi Fokus Pomodoro",
                subtitle = "\"Tampilkan hitung mundur, pengingat berkala, & sesi selesai\"",
                checked = state.notifFokusPomodoro,
                onCheckedChange = onToggleFokusPomodoro
            )
        }

        item {
            Spacer(modifier = Modifier.height(4.dp))
            SectionTitle("Opsi Suara & Getar")
        }

        item {
            NotifikasiToggleCard(
                title = "Getar Perangkat",
                subtitle = "\"Aktifkan getaran saat pengingat tugas atau Pomodoro berbunyi\"",
                checked = state.notifGetarPerangkat,
                onCheckedChange = onToggleGetarPerangkat
            )
        }

        item { Spacer(modifier = Modifier.height(12.dp)) }
    }
}

// =========================================================================
// 4. HALAMAN TENTANG APLIKASI (NUGASYUK!)
// =========================================================================

@Composable
private fun TentangAplikasiContent(
    unreadNotifCount: Int,
    onOpenNotifikasi: () -> Unit,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val appLogoBitmap = remember {
        ContextCompat.getDrawable(context, R.mipmap.ic_launcher_round)
            ?.toBitmap(width = 256, height = 256)
            ?.asImageBitmap()
    }

    var isLisensiExpanded by rememberSaveable { mutableStateOf(true) }
    var isPrivasiExpanded by rememberSaveable { mutableStateOf(true) }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            ProfilTopHeader(
                title = "Tentang NugasYuk",
                showBackButton = true,
                unreadNotifCount = unreadNotifCount,
                onBack = onBack,
                onOpenNotifikasi = onOpenNotifikasi
            )
        }

        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 8.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                if (appLogoBitmap != null) {
                    Image(
                        bitmap = appLogoBitmap,
                        contentDescription = "Logo NugasYuk",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(104.dp)
                            .clip(CircleShape)
                    )
                } else {
                    Box(
                        modifier = Modifier
                            .size(92.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.primary),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.School,
                            contentDescription = "Logo NugasYuk",
                            tint = MaterialTheme.colorScheme.onPrimary,
                            modifier = Modifier.size(48.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                Text(
                    text = "NugasYuk!",
                    fontSize = 22.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )

                Spacer(modifier = Modifier.height(12.dp))

                Text(
                    text = "\"NugasYuk adalah aplikasi produktivitas mahasiswa berbasis offline-first yang dirancang untuk membantu mengelola jadwal kuliah, tugas, dan sesi belajar fokus secara terintegrasi dalam satu platform modern dan efisien.\"",
                    fontSize = 13.5.sp,
                    fontWeight = FontWeight.Medium,
                    color = MaterialTheme.colorScheme.primary,
                    textAlign = TextAlign.Center,
                    lineHeight = 20.sp,
                    modifier = Modifier.padding(horizontal = 8.dp)
                )
            }
        }

        item {
            ExpandableInfoCard(
                icon = Icons.Outlined.Person,
                title = "Lisensi Pengguna",
                body = "\"NugasYuk dikembangkan sebagai proyek akademik (UAS) Teknik Informatika UIN Sunan Gunung Djati Bandung. Seluruh hak cipta dilindungi. Aplikasi ini disediakan untuk keperluan produktivitas mahasiswa dan dapat digunakan secara bebas secara offline.\"",
                expanded = isLisensiExpanded,
                onToggle = { isLisensiExpanded = !isLisensiExpanded }
            )
        }

        item {
            ExpandableInfoCard(
                icon = Icons.Outlined.VerifiedUser,
                title = "Kebijakan Privasi",
                body = "\"NugasYuk menggunakan pendekatan offline-first dengan penyimpanan lokal berbasis Room Database. Kami tidak mengumpulkan, meretas, atau membagikan data pribadi, tugas, maupun catatan Anda ke server eksternal manapun. Semua data sepenuhnya berada di dalam kendali perangkat Anda.\"",
                expanded = isPrivasiExpanded,
                onToggle = { isPrivasiExpanded = !isPrivasiExpanded }
            )
        }

        item { Spacer(modifier = Modifier.height(12.dp)) }
    }
}

// =========================================================================
// KOMPONEN PENDUKUNG (REUSABLE)
// =========================================================================

@Composable
private fun ProfilTopHeader(
    title: String,
    showBackButton: Boolean,
    unreadNotifCount: Int,
    onBack: () -> Unit,
    onOpenNotifikasi: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (showBackButton) {
            IconButton(
                onClick = onBack,
                modifier = Modifier
                    .padding(end = 6.dp)
                    .size(36.dp)
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                    contentDescription = "Kembali",
                    tint = MaterialTheme.colorScheme.onBackground
                )
            }
        }

        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = "NugasYuk!",
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = title,
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onBackground,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }

        IconButton(onClick = onOpenNotifikasi) {
            BadgedBox(
                badge = {
                    if (unreadNotifCount > 0) {
                        Badge(containerColor = MaterialTheme.colorScheme.error) {
                            Text(
                                text = if (unreadNotifCount > 9) "9+" else "$unreadNotifCount",
                                fontSize = 10.sp
                            )
                        }
                    }
                }
            ) {
                Icon(
                    imageVector = Icons.Outlined.Notifications,
                    contentDescription = "Notifikasi",
                    tint = MaterialTheme.colorScheme.onBackground
                )
            }
        }
    }
}

@Composable
private fun SectionTitle(text: String) {
    Text(
        text = text,
        fontSize = 16.5.sp,
        fontWeight = FontWeight.Bold,
        color = MaterialTheme.colorScheme.onBackground
    )
}

@Composable
private fun ProfilAvatar(
    fotoUri: String?,
    previewUri: Uri?,
    size: Dp
) {
    val context = LocalContext.current

    val bitmap = remember(fotoUri, previewUri) {
        when {
            previewUri != null -> {
                try {
                    context.contentResolver.openInputStream(previewUri)?.use { stream ->
                        BitmapFactory.decodeStream(stream)?.asImageBitmap()
                    }
                } catch (_: Exception) {
                    null
                }
            }
            !fotoUri.isNullOrBlank() -> {
                val file = File(fotoUri)
                if (file.exists()) {
                    BitmapFactory.decodeFile(file.absolutePath)?.asImageBitmap()
                } else null
            }
            else -> null
        }
    }

    Box(
        modifier = Modifier
            .size(size)
            .clip(CircleShape)
            .background(MaterialTheme.colorScheme.primaryContainer)
            .border(2.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f), CircleShape),
        contentAlignment = Alignment.Center
    ) {
        if (bitmap != null) {
            Image(
                bitmap = bitmap,
                contentDescription = "Foto Profil",
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        } else {
            Icon(
                imageVector = Icons.Rounded.Person,
                contentDescription = "Avatar Default",
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(size * 0.52f)
            )
        }
    }
}

@Composable
private fun ProfilSwitchCard(
    icon: ImageVector,
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(20.dp)
                )
            }

            Spacer(modifier = Modifier.width(14.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    fontSize = 14.5.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = subtitle,
                    fontSize = 11.5.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Switch(
                checked = checked,
                onCheckedChange = onCheckedChange,
                colors = SwitchDefaults.colors(
                    checkedThumbColor = MaterialTheme.colorScheme.onPrimary,
                    checkedTrackColor = MaterialTheme.colorScheme.primary
                )
            )
        }
    }
}

@Composable
private fun ProfilMenuCard(
    icon: ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(20.dp)
                )
            }

            Spacer(modifier = Modifier.width(14.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    fontSize = 14.5.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = subtitle,
                    fontSize = 11.5.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Icon(
                imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun ProfilInfoValueCard(
    icon: ImageVector,
    title: String,
    subtitle: String,
    trailingValue: String,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(20.dp)
                )
            }

            Spacer(modifier = Modifier.width(14.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    fontSize = 14.5.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = subtitle,
                    fontSize = 11.5.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Text(
                text = trailingValue,
                fontSize = 13.5.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(modifier = Modifier.width(4.dp))
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(18.dp)
            )
        }
    }
}

@Composable
private fun NotifikasiToggleCard(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    fontSize = 14.5.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(modifier = Modifier.height(3.dp))
                Text(
                    text = subtitle,
                    fontSize = 11.5.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    lineHeight = 16.sp
                )
            }

            Spacer(modifier = Modifier.width(12.dp))

            Switch(
                checked = checked,
                onCheckedChange = onCheckedChange,
                colors = SwitchDefaults.colors(
                    checkedThumbColor = MaterialTheme.colorScheme.onPrimary,
                    checkedTrackColor = MaterialTheme.colorScheme.primary
                )
            )
        }
    }
}

@Composable
private fun ExpandableInfoCard(
    icon: ImageVector,
    title: String,
    body: String,
    expanded: Boolean,
    onToggle: () -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Surface(
            onClick = onToggle,
            shape = RoundedCornerShape(14.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.width(12.dp))
                Text(
                    text = title,
                    fontSize = 14.5.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.weight(1f)
                )
                Icon(
                    imageVector = if (expanded) Icons.Rounded.KeyboardArrowUp else Icons.Rounded.KeyboardArrowDown,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        AnimatedVisibility(visible = expanded) {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = body,
                    fontSize = 12.5.sp,
                    color = MaterialTheme.colorScheme.primary,
                    lineHeight = 19.sp,
                    modifier = Modifier.padding(16.dp)
                )
            }
        }
    }
}