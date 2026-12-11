package app.project.nugaskuy.ui.screens.fokus

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.media.RingtoneManager
import android.os.Build
import android.speech.tts.TextToSpeech
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import app.project.nugaskuy.MainActivity
import app.project.nugaskuy.R
import app.project.nugaskuy.data.preferences.SessionManager
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import java.util.Locale
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class PomodoroFeedbackManager @Inject constructor(
    @ApplicationContext private val context: Context,
    private val sessionManager: SessionManager
) {
    companion object {
        private const val CHANNEL_COUNTDOWN_ID = "nugasyuk_pomodoro_countdown"
        private const val CHANNEL_MILESTONE_ID = "nugasyuk_pomodoro_milestone"
        private const val CHANNEL_COMPLETE_ID = "nugasyuk_pomodoro_complete_v2"
        private const val CHANNEL_COMPLETE_NO_VIBRATE_ID = "nugasyuk_pomodoro_complete_no_vibrate_v2"
        private const val NOTIF_COUNTDOWN_ID = 4101
        private const val NOTIF_MILESTONE_ID = 4102
        private const val NOTIF_COMPLETE_ID = 4103
    }

    private val prefsScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    @Volatile
    private var isPomodoroNotifEnabled: Boolean = true

    @Volatile
    private var isVibrationEnabled: Boolean = true

    private var tts: TextToSpeech? = null
    private var isTtsReady = false
    private var pendingSpeech: String? = null

    init {
        createNotificationChannels()
        initTts()
        observeNotificationPrefs()
    }

    private fun observeNotificationPrefs() {
        prefsScope.launch {
            sessionManager.notifFokusPomodoro.collect { enabled ->
                isPomodoroNotifEnabled = enabled
                if (!enabled) {
                    cancelCountdownNotification()
                }
            }
        }
        prefsScope.launch {
            sessionManager.notifGetarPerangkat.collect { enabled ->
                isVibrationEnabled = enabled
            }
        }
    }

    private fun initTts() {
        tts = TextToSpeech(context) { status ->
            if (status == TextToSpeech.SUCCESS) {
                val indonesian = Locale("id", "ID")
                val result = tts?.setLanguage(indonesian)
                if (result == TextToSpeech.LANG_MISSING_DATA || result == TextToSpeech.LANG_NOT_SUPPORTED) {
                    tts?.setLanguage(Locale.getDefault())
                }
                tts?.setSpeechRate(1.0f)
                isTtsReady = true
                pendingSpeech?.let { text ->
                    speakInternal(text)
                    pendingSpeech = null
                }
            }
        }
    }

    fun speak(message: String) {
        if (isTtsReady) {
            speakInternal(message)
        } else {
            pendingSpeech = message
        }
    }

    private fun speakInternal(message: String) {
        tts?.speak(message, TextToSpeech.QUEUE_FLUSH, null, "pomodoro_${System.currentTimeMillis()}")
    }

    private fun createNotificationChannels() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

            val countdownChannel = NotificationChannel(
                CHANNEL_COUNTDOWN_ID,
                "Hitung Mundur Pomodoro",
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = "Menampilkan sisa waktu sesi fokus atau istirahat secara real-time"
                setShowBadge(false)
            }

            val milestoneChannel = NotificationChannel(
                CHANNEL_MILESTONE_ID,
                "Pengingat Interval Pomodoro",
                NotificationManager.IMPORTANCE_DEFAULT
            ).apply {
                description = "Pengingat berkala sisa waktu sesi fokus atau istirahat"
                setSound(null, null)
                enableVibration(false)
            }

            val completeChannel = NotificationChannel(
                CHANNEL_COMPLETE_ID,
                "Sesi Pomodoro Selesai",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "Pemberitahuan ketika sesi fokus atau istirahat selesai (dengan getar)"
                enableVibration(true)
                vibrationPattern = longArrayOf(0L, 250L, 120L, 250L)
            }

            val completeNoVibrateChannel = NotificationChannel(
                CHANNEL_COMPLETE_NO_VIBRATE_ID,
                "Sesi Pomodoro Selesai (Tanpa Getar)",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "Pemberitahuan sesi Pomodoro selesai tanpa getaran perangkat"
                vibrationPattern = null
                enableVibration(false)
            }

            manager.createNotificationChannel(countdownChannel)
            manager.createNotificationChannel(milestoneChannel)
            manager.createNotificationChannel(completeChannel)
            manager.createNotificationChannel(completeNoVibrateChannel)
        }
    }

    private fun hasNotificationPermission(): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
    }

    private fun createOpenAppPendingIntent(): PendingIntent {
        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        return PendingIntent.getActivity(
            context,
            0,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    fun updateCountdownNotification(
        mode: PomodoroMode,
        remainingSeconds: Int,
        totalSeconds: Int,
        currentCycle: Int,
        maxCycles: Int,
        kelasName: String?
    ) {
        if (!isPomodoroNotifEnabled || !hasNotificationPermission()) return

        val mins = remainingSeconds / 60
        val secs = remainingSeconds % 60
        val timeFormatted = String.format(Locale.US, "%02d:%02d", mins, secs)

        val title = if (mode == PomodoroMode.FOKUS) {
            "Mode Fokus • Sesi $currentCycle/$maxCycles ($timeFormatted)"
        } else {
            "Mode Istirahat • Sesi $currentCycle/$maxCycles ($timeFormatted)"
        }

        val subtitle = if (!kelasName.isNullOrBlank() && mode == PomodoroMode.FOKUS) {
            "Target: $kelasName • Tetap konsentrasi!"
        } else if (mode == PomodoroMode.FOKUS) {
            "Hitung mundur sesi fokus sedang berjalan"
        } else {
            "Istirahat sejenak untuk memulihkan energi"
        }

        val notification = NotificationCompat.Builder(context, CHANNEL_COUNTDOWN_ID)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle(title)
            .setContentText(subtitle)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setSilent(true)
            .setProgress(totalSeconds, (totalSeconds - remainingSeconds).coerceIn(0, totalSeconds), false)
            .setContentIntent(createOpenAppPendingIntent())
            .setCategory(NotificationCompat.CATEGORY_PROGRESS)
            .build()

        try {
            NotificationManagerCompat.from(context).notify(NOTIF_COUNTDOWN_ID, notification)
        } catch (_: SecurityException) {
        }
    }

    fun showMilestoneReminder(
        mode: PomodoroMode,
        remainingMinutes: Int,
        speakEnabled: Boolean
    ) {
        val spokenMessage = if (mode == PomodoroMode.FOKUS) {
            if (remainingMinutes == 5) {
                "Sisa waktu fokus 5 menit lagi"
            } else {
                "Waktu fokus tersisa $remainingMinutes menit lagi"
            }
        } else {
            if (remainingMinutes == 1) {
                "Istirahat 1 menit lagi, bersiap kembali fokus"
            } else {
                "Istirahat $remainingMinutes menit lagi"
            }
        }

        if (speakEnabled) {
            speak(spokenMessage)
        }

        if (!isPomodoroNotifEnabled || !hasNotificationPermission()) return

        val title = if (mode == PomodoroMode.FOKUS) {
            "Pengingat Fokus • $remainingMinutes Menit Lagi"
        } else {
            "Pengingat Istirahat • $remainingMinutes Menit Lagi"
        }

        val notification = NotificationCompat.Builder(context, CHANNEL_MILESTONE_ID)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle(title)
            .setContentText(spokenMessage)
            .setAutoCancel(true)
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setContentIntent(createOpenAppPendingIntent())
            .build()

        try {
            NotificationManagerCompat.from(context).notify(NOTIF_MILESTONE_ID, notification)
        } catch (_: SecurityException) {
        }
    }

    fun cancelCountdownNotification() {
        NotificationManagerCompat.from(context).cancel(NOTIF_COUNTDOWN_ID)
        NotificationManagerCompat.from(context).cancel(NOTIF_MILESTONE_ID)
    }

    fun showCompletedNotification(
        completedMode: PomodoroMode,
        currentCycle: Int,
        maxCycles: Int,
        speakEnabled: Boolean
    ) {
        cancelCountdownNotification()

        val finishedSpeech = if (completedMode == PomodoroMode.FOKUS) {
            "Mode fokus sudah selesai"
        } else {
            "Mode istirahat sudah selesai"
        }

        if (speakEnabled) {
            speak(finishedSpeech)
        }

        if (!isPomodoroNotifEnabled || !hasNotificationPermission()) return

        val title = if (completedMode == PomodoroMode.FOKUS) {
            "Mode Fokus Selesai! (Sesi $currentCycle/$maxCycles)"
        } else {
            "Mode Istirahat Selesai!"
        }

        val body = if (completedMode == PomodoroMode.FOKUS) {
            "Kerja bagus! Waktunya istirahat sejenak sebelum sesi berikutnya."
        } else {
            "Waktu istirahat sudah habis. Siap kembali fokus belajar?"
        }

        val defaultSoundUri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
        val channelId = if (isVibrationEnabled) CHANNEL_COMPLETE_ID else CHANNEL_COMPLETE_NO_VIBRATE_ID

        val builder = NotificationCompat.Builder(context, channelId)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle(title)
            .setContentText(body)
            .setAutoCancel(true)
            .setSound(defaultSoundUri)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setContentIntent(createOpenAppPendingIntent())

        if (isVibrationEnabled) {
            builder.setVibrate(longArrayOf(0L, 250L, 120L, 250L))
        } else {
            builder.setVibrate(null)
        }

        try {
            NotificationManagerCompat.from(context).notify(NOTIF_COMPLETE_ID, builder.build())
        } catch (_: SecurityException) {
        }
    }

    fun shutdown() {
        tts?.stop()
        tts?.shutdown()
    }
}