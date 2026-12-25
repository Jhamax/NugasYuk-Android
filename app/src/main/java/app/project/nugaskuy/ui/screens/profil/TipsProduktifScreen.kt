package app.project.nugaskuy.ui.screens.profil

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.filled.Bed
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.EditNote
import androidx.compose.material.icons.filled.LayersClear
import androidx.compose.material.icons.filled.ListAlt
import androidx.compose.material.icons.filled.LocalDrink
import androidx.compose.material.icons.filled.Psychology
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.EventNote
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.PhoneAndroid
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.SelfImprovement
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.random.Random

enum class TipKategori(val label: String) {
    SEMUA("Semua"),
    FOKUS("Fokus"),
    WAKTU("Waktu"),
    UJIAN("Ujian"),
    KESEHATAN("Kesehatan")
}

data class TipItem(
    val id: Int,
    val judul: String,
    val deskripsi: String,
    val aksiCepat: String,
    val kategori: TipKategori,
    val icon: ImageVector
)

@Composable
fun TipsProduktifScreen(
    unreadNotifCount: Int = 0,
    onOpenNotifikasi: () -> Unit = {},
    onNavigateBack: () -> Unit
) {
    val daftarTips = remember {
        listOf(
            TipItem(
                id = 1,
                judul = "Teknik Pomodoro",
                deskripsi = "Fokus selama 25 menit, lalu istirahat 5 menit. Ulangi 4 kali sebelum istirahat panjang.",
                aksiCepat = "Pakai tab Fokus di NugasYuk! untuk mulai 1 sesi 25 menit tanpa gangguan.",
                kategori = TipKategori.FOKUS,
                icon = Icons.Default.Timer
            ),
            TipItem(
                id = 2,
                judul = "Prioritas Eisenhower",
                deskripsi = "Bagi tugas ke 4 kuadran: Penting-Mendesak, Penting-Tidak Mendesak, Mendesak-Kurang Penting, dan Tunda.",
                aksiCepat = "Tandai tugas dengan deadline besok sebagai prioritas HIGH.",
                kategori = TipKategori.WAKTU,
                icon = Icons.Default.ListAlt
            ),
            TipItem(
                id = 3,
                judul = "Active Recall",
                deskripsi = "Uji dirimu sendiri tanpa melihat catatan. Otak lebih cepat menyerap materi saat dipaksa mengingat.",
                aksiCepat = "Tutup buku, lalu tulis 3 poin penting materi yang baru saja dibaca.",
                kategori = TipKategori.UJIAN,
                icon = Icons.Default.Psychology
            ),
            TipItem(
                id = 4,
                judul = "Aturan 2 Menit",
                deskripsi = "Kalau sebuah tugas kecil bisa selesai kurang dari 2 menit, langsung kerjakan detik itu juga.",
                aksiCepat = "Cek list tugasmu—langsung bereskan 1 hal paling ringan sekarang.",
                kategori = TipKategori.WAKTU,
                icon = Icons.Default.Bolt
            ),
            TipItem(
                id = 5,
                judul = "Hindari Multitasking",
                deskripsi = "Otak tidak dirancang fokus pada dua hal berat sekaligus. Pindah-pindah tugas justru bikin lama selesai.",
                aksiCepat = "Tutup tab browser yang tidak relevan dan selesaikan 1 tugas sampai tuntas.",
                kategori = TipKategori.FOKUS,
                icon = Icons.Default.LayersClear
            ),
            TipItem(
                id = 6,
                judul = "Tidur yang Cukup",
                deskripsi = "Otak memproses dan menyimpan ingatan saat tidur. Begadang justru menurunkan fokus dan daya ingat besoknya.",
                aksiCepat = "Stop belajar maksimal jam 23.00 dan jauhkan HP 30 menit sebelum tidur.",
                kategori = TipKategori.KESEHATAN,
                icon = Icons.Default.Bed
            ),
            TipItem(
                id = 7,
                judul = "Minum Air Putih",
                deskripsi = "Dehidrasi ringan saja bisa bikin kepala cepat pusing, ngantuk, dan susah konsentrasi belajar.",
                aksiCepat = "Siapkan 1 botol minum di meja belajar dan minum tiap selesai 1 sesi fokus.",
                kategori = TipKategori.KESEHATAN,
                icon = Icons.Default.LocalDrink
            ),
            TipItem(
                id = 8,
                judul = "Teknik Feynman",
                deskripsi = "Pelajari materi dengan cara menjelaskannya ulang pakai bahasa sederhana, seolah mengajari teman.",
                aksiCepat = "Pilih 1 konsep sulit, lalu jelaskan dalam 3 kalimat tanpa istilah rumit.",
                kategori = TipKategori.UJIAN,
                icon = Icons.Rounded.Groups
            ),
            TipItem(
                id = 9,
                judul = "Time Blocking",
                deskripsi = "Alokasikan blok jam tertentu di kalender untuk tugas spesifik, bukan cuma menulis daftar to-do panjang.",
                aksiCepat = "Tentukan 1 jam tetap sore atau malam ini khusus untuk mencicil tugas besar.",
                kategori = TipKategori.WAKTU,
                icon = Icons.Rounded.Schedule
            ),
            TipItem(
                id = 10,
                judul = "Mode Jangan Ganggu (DND)",
                deskripsi = "Satu notifikasi media sosial bisa memutus konsentrasi dan butuh belasan menit untuk fokus kembali.",
                aksiCepat = "Aktifkan mode DND atau taruh HP di luar jangkauan tangan saat belajar.",
                kategori = TipKategori.FOKUS,
                icon = Icons.Rounded.PhoneAndroid
            ),
            TipItem(
                id = 11,
                judul = "Spaced Repetition",
                deskripsi = "Mengulang materi di hari ke-1, ke-3, dan ke-7 jauh lebih awet di ingatan dibanding SKS semalam suntuk.",
                aksiCepat = "Sisihkan 10 menit tiap malam untuk sekilas membaca ulang catatan kuliah hari ini.",
                kategori = TipKategori.UJIAN,
                icon = Icons.Rounded.EventNote
            ),
            TipItem(
                id = 12,
                judul = "Pecah Tugas Besar",
                deskripsi = "Tugas seperti makalah atau proyek akhir sering terasa berat karena dilihat sebagai satu beban utuh.",
                aksiCepat = "Pecah jadi sub-target kecil: cari referensi → bikin kerangka → tulis pendahuluan.",
                kategori = TipKategori.WAKTU,
                icon = Icons.Rounded.Flag
            ),
            TipItem(
                id = 13,
                judul = "Catatan Ringkas Sendiri",
                deskripsi = "Menyalin bulat-bulat dari slide kurang efektif. Merangkum dengan bahasamu sendiri melatih pemahaman.",
                aksiCepat = "Setelah kelas selesai, tulis 1 paragraf kesimpulan di menu catatan kelas.",
                kategori = TipKategori.UJIAN,
                icon = Icons.Default.EditNote
            ),
            TipItem(
                id = 14,
                judul = "Istirahat Mata 20-20-20",
                deskripsi = "Tiap 20 menit menatap layar, alihkan pandangan ke objek sejauh 20 kaki (~6 meter) selama 20 detik.",
                aksiCepat = "Berdiri sebentar, lihat ke luar jendela, dan regangkan bahu setiap jam.",
                kategori = TipKategori.KESEHATAN,
                icon = Icons.Rounded.SelfImprovement
            ),
            TipItem(
                id = 15,
                judul = "Aturan 3 Tugas Utama",
                deskripsi = "Daripada memaksa 10 hal sekaligus lalu stres, pilih maksimal 3 target paling penting yang wajib selesai hari ini.",
                aksiCepat = "Tentukan 3 tugas utama sebelum mulai hari, sisanya jadikan bonus.",
                kategori = TipKategori.FOKUS,
                icon = Icons.Rounded.MenuBook
            )
        )
    }

    var selectedKategori by remember { mutableStateOf(TipKategori.SEMUA) }
    var expandedTipId by remember { mutableStateOf<Int?>(null) }
    var spotlightIndex by remember { mutableIntStateOf(Random.nextInt(daftarTips.size)) }

    val filteredTips = remember(selectedKategori, daftarTips) {
        if (selectedKategori == TipKategori.SEMUA) {
            daftarTips
        } else {
            daftarTips.filter { it.kategori == selectedKategori }
        }
    }

    val spotlightTip = daftarTips[spotlightIndex]

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Header seragam dengan semua halaman di tab Profil
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = onNavigateBack,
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

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "NugasYuk!",
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = "Tips Produktif",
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

        // Kartu Sorotan Interaktif (Acak Tips)
        item {
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.25f),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.AutoAwesome,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = "Rekomendasi Untukmu",
                                fontSize = 12.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }

                        IconButton(
                            onClick = {
                                if (daftarTips.size > 1) {
                                    var next = Random.nextInt(daftarTips.size)
                                    while (next == spotlightIndex) {
                                        next = Random.nextInt(daftarTips.size)
                                    }
                                    spotlightIndex = next
                                }
                            },
                            modifier = Modifier.size(28.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Shuffle,
                                contentDescription = "Acak Tips",
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }

                    Text(
                        text = spotlightTip.judul,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onBackground
                    )

                    Text(
                        text = spotlightTip.aksiCepat,
                        fontSize = 12.5.sp,
                        lineHeight = 18.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        // Filter Kategori
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                TipKategori.entries.forEach { kategori ->
                    val isSelected = selectedKategori == kategori
                    FilterChip(
                        selected = isSelected,
                        onClick = { selectedKategori = kategori },
                        label = {
                            Text(
                                text = kategori.label,
                                fontSize = 12.5.sp,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                            )
                        },
                        shape = RoundedCornerShape(12.dp),
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MaterialTheme.colorScheme.primary,
                            selectedLabelColor = MaterialTheme.colorScheme.onPrimary
                        ),
                        border = FilterChipDefaults.filterChipBorder(
                            enabled = true,
                            selected = isSelected,
                            borderColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)
                        )
                    )
                }
            }
        }

        // Judul Bagian
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (selectedKategori == TipKategori.SEMUA) {
                        "Semua Tips Belajar"
                    } else {
                        "Tips ${selectedKategori.label}"
                    },
                    fontSize = 16.5.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Text(
                    text = "${filteredTips.size} tips",
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        // Daftar Kartu Tips
        items(filteredTips, key = { it.id }) { tip ->
            TipCard(
                tip = tip,
                expanded = expandedTipId == tip.id,
                onClick = {
                    expandedTipId = if (expandedTipId == tip.id) null else tip.id
                }
            )
        }

        item { Spacer(modifier = Modifier.height(12.dp)) }
    }
}

@Composable
private fun TipCard(
    tip: TipItem,
    expanded: Boolean,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(
            1.dp,
            if (expanded) {
                MaterialTheme.colorScheme.primary.copy(alpha = 0.6f)
            } else {
                MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
            }
        ),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(46.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = tip.icon,
                        contentDescription = tip.judul,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(24.dp)
                    )
                }

                Spacer(modifier = Modifier.width(14.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = tip.judul,
                            fontSize = 14.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.weight(1f, fill = false),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.4f)
                        ) {
                            Text(
                                text = tip.kategori.label,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(4.dp))

                    Text(
                        text = tip.deskripsi,
                        fontSize = 12.sp,
                        lineHeight = 17.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Spacer(modifier = Modifier.width(6.dp))

                Icon(
                    imageVector = if (expanded) {
                        Icons.Rounded.KeyboardArrowUp
                    } else {
                        Icons.Rounded.KeyboardArrowDown
                    },
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(20.dp)
                )
            }

            AnimatedVisibility(visible = expanded) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.2f),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 12.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.Top,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.CheckCircle,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier
                                .padding(top = 1.dp)
                                .size(16.dp)
                        )
                        Text(
                            text = "Coba sekarang: ${tip.aksiCepat}",
                            fontSize = 12.sp,
                            lineHeight = 17.sp,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }
        }
    }
}