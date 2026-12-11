package app.project.nugaskuy.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import app.project.nugaskuy.data.preferences.SessionManager
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import javax.inject.Inject

enum class CoachMarkTargetId {
    TAB_KELASKU,       // Step 1: Tab Kelasku di BottomNav
    ADD_KELAS_BTN,     // Step 2: Tombol + di KelaskuScreen
    KELAS_LIST_AREA,   // Step 3: Area Daftar Kelas (Tugas & Catatan)
    POMODORO_TIMER,    // Step 4: Timer & Pemilih Kelas Pomodoro
    POMODORO_CATATAN,  // Step 5: Bagian Catatan Cepat di Fokus
    PROFIL_AND_NOTIF   // Step 6: Edit Profil & Notifikasi di ProfilScreen
}

class CoachMarkState {
    var currentStep by mutableStateOf<Int?>(null)
    val targets = mutableStateMapOf<CoachMarkTargetId, Rect>()

    fun startIntro() {
        currentStep = 0
    }

    fun startWalkthrough() {
        currentStep = 1
    }

    fun nextStep() {
        val step = currentStep ?: return
        currentStep = if (step < 6) step + 1 else null
    }

    fun dismiss() {
        currentStep = null
    }
}

val LocalCoachMarkState = compositionLocalOf<CoachMarkState?> { null }

fun Modifier.coachMarkTarget(targetId: CoachMarkTargetId): Modifier = composed {
    val state = LocalCoachMarkState.current
    if (state == null) {
        this
    } else {
        DisposableEffect(targetId) {
            onDispose { state.targets.remove(targetId) }
        }
        this.onGloballyPositioned { coordinates ->
            if (coordinates.isAttached) {
                val bounds = coordinates.boundsInRoot()
                if (!bounds.isEmpty) {
                    state.targets[targetId] = bounds
                }
            }
        }
    }
}

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class CoachMarkViewModel @Inject constructor(
    private val sessionManager: SessionManager
) : ViewModel() {

    val shouldShowTutorial: StateFlow<Boolean> = sessionManager.loggedInUserId
        .flatMapLatest { userId ->
            if (userId == null) {
                flowOf(false)
            } else {
                sessionManager.hasSeenTutorial(userId).map { seen -> !seen }
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), false)

    fun markTutorialCompleted() {
        viewModelScope.launch {
            val userId = sessionManager.loggedInUserId.firstOrNull() ?: return@launch
            sessionManager.setHasSeenTutorial(userId, true)
        }
    }
}

private data class CoachStepInfo(
    val stepNumber: Int,
    val title: String,
    val message: String,
    val icon: ImageVector,
    val targetId: CoachMarkTargetId?
)

@Composable
fun CoachMarkOverlay(
    state: CoachMarkState,
    onStepAction: (Int) -> Unit,
    onCompleteOrSkip: () -> Unit
) {
    val step = state.currentStep ?: return

    val stepInfo = when (step) {
        1 -> CoachStepInfo(
            stepNumber = 1,
            title = "Buka Menu Kelasku",
            message = "Langkah pertama, ketuk tab Kelasku di bilah bawah ini untuk mengelola seluruh mata kuliahmu.",
            icon = Icons.Rounded.Book,
            targetId = CoachMarkTargetId.TAB_KELASKU
        )
        2 -> CoachStepInfo(
            stepNumber = 2,
            title = "Tambah Mata Kuliah Baru",
            message = "Tekan tombol + di kanan atas ini untuk menambahkan mata kuliah, nama dosen, dan warna label.",
            icon = Icons.Rounded.AddCircleOutline,
            targetId = CoachMarkTargetId.ADD_KELAS_BTN
        )
        3 -> CoachStepInfo(
            stepNumber = 3,
            title = "Atur Tugas & Catatan Kuliah",
            message = "Ketuk kartu mata kuliah di area ini untuk menambahkan daftar Tugas (pengingat H-1 & H-3 jam otomatis) serta Catatan kuliah.",
            icon = Icons.Rounded.AssignmentTurnedIn,
            targetId = CoachMarkTargetId.KELAS_LIST_AREA
        )
        4 -> CoachStepInfo(
            stepNumber = 4,
            title = "Fokus Belajar dengan Pomodoro",
            message = "Pilih mata kuliah targetmu, lalu tekan Mulai Fokus untuk menjalankan timer belajar Pomodoro tanpa distraksi.",
            icon = Icons.Rounded.Timer,
            targetId = CoachMarkTargetId.POMODORO_TIMER
        )
        5 -> CoachStepInfo(
            stepNumber = 5,
            title = "Catatan Cepat di Mode Fokus",
            message = "Gunakan bagian Catatan Cepat di bawah ini untuk menulis rangkuman materi atau target belajarmu selama sesi Pomodoro.",
            icon = Icons.Rounded.EditNote,
            targetId = CoachMarkTargetId.POMODORO_CATATAN
        )
        6 -> CoachStepInfo(
            stepNumber = 6,
            title = "Edit Profil & Pusat Notifikasi",
            message = "Terakhir, di halaman Profil kamu bisa mengubah foto/data akun, mengatur tema, serta membuka pusat Notifikasi di kanan atas.",
            icon = Icons.Rounded.ManageAccounts,
            targetId = CoachMarkTargetId.PROFIL_AND_NOTIF
        )
        else -> null
    }

    // STEP 0: Dialog Sambutan Awal ("Ikuti Tutorial" atau "Skip")
    if (step == 0) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.72f))
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = {}
                ),
            contentAlignment = Alignment.Center
        ) {
            Surface(
                shape = RoundedCornerShape(24.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)),
                tonalElevation = 8.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp)
            ) {
                Column(
                    modifier = Modifier.padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Box(
                        modifier = Modifier
                            .size(72.dp)
                            .clip(RoundedCornerShape(20.dp))
                            .background(MaterialTheme.colorScheme.primaryContainer),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Assistant,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(38.dp)
                        )
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    Text(
                        text = "Selamat Datang di NugasYuk!",
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center,
                        color = MaterialTheme.colorScheme.onSurface
                    )

                    Spacer(modifier = Modifier.height(8.dp))

                    Text(
                        text = "Hai! Aku asisten virtualmu. Mau ikuti tur singkat 1 menit untuk mengenal fitur Kelasku, Tugas & Catatan, Fokus Pomodoro, hingga Profil?",
                        fontSize = 13.5.sp,
                        lineHeight = 20.sp,
                        textAlign = TextAlign.Center,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    Spacer(modifier = Modifier.height(22.dp))

                    Button(
                        onClick = { onStepAction(0) },
                        shape = CircleShape,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.PlayArrow,
                            contentDescription = null,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Ikuti Tutorial",
                            fontSize = 14.5.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    TextButton(
                        onClick = onCompleteOrSkip,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "Skip",
                            fontSize = 13.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
        return
    }

    // STEP 1 - 6: Spotlight Overlay + Kartu Asisten
    if (stepInfo != null) {
        val targetRect = stepInfo.targetId?.let { state.targets[it] }
        val density = LocalDensity.current
        val configuration = LocalConfiguration.current
        val screenHeightPx = with(density) { configuration.screenHeightDp.dp.toPx() }
        val paddingPx = with(density) { 8.dp.toPx() }
        val cornerRadiusPx = with(density) { 16.dp.toPx() }
        val primaryColor = MaterialTheme.colorScheme.primary

        val placeCardAbove = targetRect != null && targetRect.center.y > (screenHeightPx * 0.52f)

        Box(
            modifier = Modifier
                .fillMaxSize()
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = {}
                )
        ) {
            // Lapisan Gelap dengan Lubang Sorotan (Spotlight Cutout)
            Canvas(
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
            ) {
                drawRect(color = Color.Black.copy(alpha = 0.74f))

                if (targetRect != null && !targetRect.isEmpty) {
                    val left = (targetRect.left - paddingPx).coerceAtLeast(0f)
                    val top = (targetRect.top - paddingPx).coerceAtLeast(0f)
                    val right = (targetRect.right + paddingPx).coerceAtMost(size.width)
                    val bottom = (targetRect.bottom + paddingPx).coerceAtMost(size.height)
                    val spotlightSize = Size(
                        width = (right - left).coerceAtLeast(1f),
                        height = (bottom - top).coerceAtLeast(1f)
                    )

                    drawRoundRect(
                        color = Color.Transparent,
                        topLeft = Offset(left, top),
                        size = spotlightSize,
                        cornerRadius = CornerRadius(cornerRadiusPx, cornerRadiusPx),
                        blendMode = BlendMode.Clear
                    )

                    drawRoundRect(
                        color = primaryColor,
                        topLeft = Offset(left, top),
                        size = spotlightSize,
                        cornerRadius = CornerRadius(cornerRadiusPx, cornerRadiusPx),
                        style = Stroke(width = 3.dp.toPx())
                    )
                }
            }

            // Kartu Gelembung Asisten
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 20.dp, vertical = 28.dp),
                contentAlignment = when {
                    targetRect == null -> Alignment.Center
                    placeCardAbove -> Alignment.TopCenter
                    else -> Alignment.BottomCenter
                }
            ) {
                val cardOffsetModifier = if (targetRect != null) {
                    if (placeCardAbove) {
                        val bottomMarginDp = with(density) {
                            (screenHeightPx - targetRect.top + paddingPx + 14.dp.toPx())
                                .coerceAtLeast(16f)
                                .toDp()
                        }
                        Modifier.padding(bottom = bottomMarginDp)
                    } else {
                        val topMarginDp = with(density) {
                            (targetRect.bottom + paddingPx + 14.dp.toPx())
                                .coerceAtMost(screenHeightPx * 0.62f)
                                .toDp()
                        }
                        Modifier.padding(top = topMarginDp)
                    }
                } else {
                    Modifier
                }

                AnimatedContent(
                    targetState = stepInfo,
                    transitionSpec = { fadeIn() togetherWith fadeOut() },
                    label = "CoachCardTransition",
                    modifier = cardOffsetModifier
                ) { info ->
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.5f)),
                        shadowElevation = 10.dp,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(18.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Box(
                                        modifier = Modifier
                                            .size(34.dp)
                                            .clip(CircleShape)
                                            .background(MaterialTheme.colorScheme.primaryContainer),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = info.icon,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                    Spacer(modifier = Modifier.width(10.dp))
                                    Text(
                                        text = "Asisten • Langkah ${info.stepNumber}/6",
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }

                                TextButton(
                                    onClick = onCompleteOrSkip,
                                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)
                                ) {
                                    Text(
                                        text = "Skip",
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.height(8.dp))

                            Text(
                                text = info.title,
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )

                            Spacer(modifier = Modifier.height(4.dp))

                            Text(
                                text = info.message,
                                fontSize = 13.sp,
                                lineHeight = 18.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )

                            Spacer(modifier = Modifier.height(14.dp))

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.End
                            ) {
                                Button(
                                    onClick = { onStepAction(info.stepNumber) },
                                    shape = CircleShape,
                                    contentPadding = PaddingValues(horizontal = 20.dp, vertical = 10.dp)
                                ) {
                                    Text(
                                        text = if (info.stepNumber == 6) "Selesai" else "Lanjut",
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}