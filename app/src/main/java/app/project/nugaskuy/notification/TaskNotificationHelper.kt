package app.project.nugaskuy.notification

import android.Manifest
import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import app.project.nugaskuy.MainActivity
import app.project.nugaskuy.R
import app.project.nugaskuy.data.local.dao.ProduktifDao
import app.project.nugaskuy.data.local.entity.AgendaEntity
import app.project.nugaskuy.data.local.entity.KelasEntity
import app.project.nugaskuy.data.local.entity.NotifikasiEntity
import app.project.nugaskuy.data.local.entity.TugasEntity
import app.project.nugaskuy.data.preferences.SessionManager
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.first
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class TaskNotificationHelper @Inject constructor(
    @ApplicationContext private val context: Context,
    private val produktifDao: ProduktifDao,
    private val sessionManager: SessionManager
) {
    companion object {
        const val CHANNEL_TASK_ID = "nugasyuk_task_reminders_v2"
        const val CHANNEL_TASK_NO_VIBRATE_ID = "nugasyuk_task_reminders_no_vibrate_v2"
        const val EXTRA_TUGAS_ID = "extra_tugas_id"
        const val EXTRA_REMINDER_TYPE = "extra_reminder_type"
        const val EXTRA_KELAS_ID = "extra_kelas_id"
        const val EXTRA_AGENDA_ID = "extra_agenda_id"
        const val EXTRA_AGENDA_DAY = "extra_agenda_day"

        const val TYPE_H1 = "DEADLINE_H1"
        const val TYPE_H3 = "DEADLINE_H3"
        const val TYPE_OVERDUE = "OVERDUE"
        const val TYPE_COMPLETED = "TUGAS_SELESAI"
        const val TYPE_KELAS_REMINDER = "KELAS_REMINDER"
        const val TYPE_AGENDA_REMINDER = "AGENDA_REMINDER"

        private const val HOURS_24_MILLIS = 24L * 60L * 60L * 1000L
        private const val HOURS_3_MILLIS = 3L * 60L * 60L * 1000L
        private const val MINUTES_BEFORE_CLASS = 15
    }

    init {
        createTaskNotificationChannel()
    }

    fun createTaskNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

            val channelWithVibrate = NotificationChannel(
                CHANNEL_TASK_ID,
                "Pengingat & Histori Tugas",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "Notifikasi pengingat deadline H-1, H-3 jam, tugas terlewat, tugas selesai, jadwal kelas, dan agenda (dengan getar)"
                enableVibration(true)
                vibrationPattern = longArrayOf(0L, 250L, 120L, 250L)
                setShowBadge(true)
            }

            val channelNoVibrate = NotificationChannel(
                CHANNEL_TASK_NO_VIBRATE_ID,
                "Pengingat & Histori Tugas (Tanpa Getar)",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "Notifikasi pengingat tugas, jadwal kelas, dan agenda tanpa getaran perangkat"
                vibrationPattern = null
                enableVibration(false)
                setShowBadge(true)
            }

            manager.createNotificationChannel(channelWithVibrate)
            manager.createNotificationChannel(channelNoVibrate)
        }
    }

    /**
     * Menjadwalkan pengingat H-1 Hari, H-3 Jam, dan Overdue untuk suatu tugas.
     * Juga langsung mengecek apabila deadline sudah dekat saat tugas dibuat/diedit.
     */
    suspend fun scheduleTaskReminders(tugas: TugasEntity, namaKelas: String) {
        cancelTaskReminders(tugas.id)
        if (tugas.isSelesai) return

        val now = System.currentTimeMillis()
        val deadline = tugas.deadlineTimestamp
        val timeFmt = SimpleDateFormat("HH.mm", Locale("id", "ID"))
        val dueClock = timeFmt.format(Date(deadline))

        val triggerH1 = deadline - HOURS_24_MILLIS
        val triggerH3 = deadline - HOURS_3_MILLIS

        // 1. Jadwalkan atau picu H-1 Hari
        if (triggerH1 > now) {
            setExactOrInexactAlarm(tugas.id, TYPE_H1, 100_000 + tugas.id, triggerH1)
        } else if (deadline - now > HOURS_3_MILLIS) {
            recordAndNotify(
                userId = tugas.userId,
                uniqueKey = "${TYPE_H1}_TUGAS_${tugas.id}",
                judul = "Deadline Besok / Kurang dari 24 Jam",
                pesan = "Tugas \"${tugas.judulTugas}\" ($namaKelas) jatuh tempo pukul $dueClock.",
                tipe = TYPE_H1,
                kelasId = tugas.kelasId,
                tugasId = tugas.id,
                notifId = 200_000 + tugas.id
            )
        }

        // 2. Jadwalkan atau picu H-3 Jam
        if (triggerH3 > now) {
            setExactOrInexactAlarm(tugas.id, TYPE_H3, 300_000 + tugas.id, triggerH3)
        } else if (deadline > now) {
            recordAndNotify(
                userId = tugas.userId,
                uniqueKey = "${TYPE_H3}_TUGAS_${tugas.id}",
                judul = "Mendesak! Kurang dari 3 Jam Lagi",
                pesan = "Segera selesaikan \"${tugas.judulTugas}\" ($namaKelas) sebelum pukul $dueClock!",
                tipe = TYPE_H3,
                kelasId = tugas.kelasId,
                tugasId = tugas.id,
                notifId = 400_000 + tugas.id
            )
        }

        // 3. Jadwalkan atau picu Overdue (Tepat saat tenggat berakhir)
        if (deadline > now) {
            setExactOrInexactAlarm(tugas.id, TYPE_OVERDUE, 500_000 + tugas.id, deadline)
        } else {
            recordAndNotify(
                userId = tugas.userId,
                uniqueKey = "${TYPE_OVERDUE}_TUGAS_${tugas.id}",
                judul = "Tugas Melewati Tenggat!",
                pesan = "Tugas \"${tugas.judulTugas}\" ($namaKelas) telah melewati batas waktu pengumpulan.",
                tipe = TYPE_OVERDUE,
                kelasId = tugas.kelasId,
                tugasId = tugas.id,
                notifId = 600_000 + tugas.id
            )
        }
    }

    fun cancelTaskReminders(tugasId: Int) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        listOf(
            TYPE_H1 to (100_000 + tugasId),
            TYPE_H3 to (300_000 + tugasId),
            TYPE_OVERDUE to (500_000 + tugasId)
        ).forEach { (type, reqCode) ->
            val intent = Intent(context, TaskReminderReceiver::class.java).apply {
                putExtra(EXTRA_TUGAS_ID, tugasId)
                putExtra(EXTRA_REMINDER_TYPE, type)
            }
            val pi = PendingIntent.getBroadcast(
                context,
                reqCode,
                intent,
                PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
            )
            if (pi != null) {
                alarmManager.cancel(pi)
                pi.cancel()
            }
        }
    }

    /**
     * Menjadwalkan pengingat kelas mingguan 15 menit sebelum jadwal mulai.
     */
    fun scheduleKelasReminder(kelas: KelasEntity) {
        cancelKelasReminder(kelas.id)
        if (!kelas.isAktif || !kelas.reminderKelasAktif) return

        val hari = kelas.jadwalHari ?: return
        val jamMulai = kelas.jadwalJamMulai ?: return
        val parts = jamMulai.split(":")
        val hour = parts.getOrNull(0)?.toIntOrNull() ?: return
        val minute = parts.getOrNull(1)?.toIntOrNull() ?: return

        val targetCalendarDay = if (hari == 7) Calendar.SUNDAY else hari + 1
        val now = System.currentTimeMillis()

        val cal = Calendar.getInstance().apply {
            set(Calendar.DAY_OF_WEEK, targetCalendarDay)
            set(Calendar.HOUR_OF_DAY, hour)
            set(Calendar.MINUTE, minute)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
            add(Calendar.MINUTE, -MINUTES_BEFORE_CLASS)
            if (timeInMillis <= now) {
                add(Calendar.WEEK_OF_YEAR, 1)
            }
        }

        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val intent = Intent(context, KelasReminderReceiver::class.java).apply {
            putExtra(EXTRA_KELAS_ID, kelas.id)
        }
        val pendingIntent = PendingIntent.getBroadcast(
            context,
            800_000 + kelas.id,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && !alarmManager.canScheduleExactAlarms()) {
            alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, cal.timeInMillis, pendingIntent)
        } else {
            alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, cal.timeInMillis, pendingIntent)
        }
    }

    fun cancelKelasReminder(kelasId: Int) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val intent = Intent(context, KelasReminderReceiver::class.java).apply {
            putExtra(EXTRA_KELAS_ID, kelasId)
        }
        val pi = PendingIntent.getBroadcast(
            context,
            800_000 + kelasId,
            intent,
            PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
        )
        if (pi != null) {
            alarmManager.cancel(pi)
            pi.cancel()
        }
    }

    /**
     * Menjadwalkan pengingat agenda sekali jalan atau rutinan mingguan.
     * Request code memakai rentang 900_000+ agar tidak bentrok dengan Tugas (100k–700k) & Kelas (800k).
     */
    fun scheduleAgendaReminder(agenda: AgendaEntity) {
        cancelAgendaReminder(agenda.id)
        if (agenda.isSelesai) return

        val now = System.currentTimeMillis()
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager

        if (agenda.isRutinan) {
            val baseCal = Calendar.getInstance().apply { timeInMillis = agenda.tanggalTimestamp }
            val hour = baseCal.get(Calendar.HOUR_OF_DAY)
            val minute = baseCal.get(Calendar.MINUTE)

            val days = agenda.hariRutinan.split(",")
                .mapNotNull { it.trim().toIntOrNull() }
                .distinct()

            days.forEach { dayOfWeek ->
                val triggerCal = Calendar.getInstance().apply {
                    set(Calendar.DAY_OF_WEEK, dayOfWeek)
                    set(Calendar.HOUR_OF_DAY, hour)
                    set(Calendar.MINUTE, minute)
                    set(Calendar.SECOND, 0)
                    set(Calendar.MILLISECOND, 0)
                    if (timeInMillis <= now) {
                        add(Calendar.WEEK_OF_YEAR, 1)
                    }
                }
                setAgendaAlarm(
                    agendaId = agenda.id,
                    dayOfWeek = dayOfWeek,
                    requestCode = 900_000 + (agenda.id * 10) + dayOfWeek,
                    triggerAtMillis = triggerCal.timeInMillis,
                    alarmManager = alarmManager
                )
            }
        } else {
            if (agenda.tanggalTimestamp <= now) return
            setAgendaAlarm(
                agendaId = agenda.id,
                dayOfWeek = 0,
                requestCode = 900_000 + (agenda.id * 10),
                triggerAtMillis = agenda.tanggalTimestamp,
                alarmManager = alarmManager
            )
        }
    }

    fun cancelAgendaReminder(agendaId: Int) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        // day = 0 untuk agenda sekali jalan, 1..7 untuk Calendar.DAY_OF_WEEK (rutinan)
        (0..7).forEach { day ->
            val reqCode = 900_000 + (agendaId * 10) + day
            val intent = Intent(context, AgendaReminderReceiver::class.java).apply {
                putExtra(EXTRA_AGENDA_ID, agendaId)
                putExtra(EXTRA_AGENDA_DAY, day)
            }
            val pi = PendingIntent.getBroadcast(
                context,
                reqCode,
                intent,
                PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
            )
            if (pi != null) {
                alarmManager.cancel(pi)
                pi.cancel()
            }
        }
    }

    private fun setAgendaAlarm(
        agendaId: Int,
        dayOfWeek: Int,
        requestCode: Int,
        triggerAtMillis: Long,
        alarmManager: AlarmManager
    ) {
        val intent = Intent(context, AgendaReminderReceiver::class.java).apply {
            putExtra(EXTRA_AGENDA_ID, agendaId)
            putExtra(EXTRA_AGENDA_DAY, dayOfWeek)
        }
        val pendingIntent = PendingIntent.getBroadcast(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && !alarmManager.canScheduleExactAlarms()) {
            alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMillis, pendingIntent)
        } else {
            alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMillis, pendingIntent)
        }
    }

    suspend fun onTaskCompleted(tugas: TugasEntity, namaKelas: String, completedAt: Long) {
        cancelTaskReminders(tugas.id)
        val isOnTime = completedAt <= tugas.deadlineTimestamp
        val statusLabel = if (isOnTime) "tepat waktu" else "meski melewati tenggat"

        recordAndNotify(
            userId = tugas.userId,
            uniqueKey = "${TYPE_COMPLETED}_TUGAS_${tugas.id}_$completedAt",
            judul = "Tugas Selesai!",
            pesan = "Kamu menyelesaikan \"${tugas.judulTugas}\" ($namaKelas) $statusLabel.",
            tipe = TYPE_COMPLETED,
            kelasId = tugas.kelasId,
            tugasId = tugas.id,
            notifId = 700_000 + tugas.id
        )
    }

    suspend fun recordAndNotify(
        userId: Int,
        uniqueKey: String,
        judul: String,
        pesan: String,
        tipe: String,
        kelasId: Int?,
        tugasId: Int?,
        notifId: Int
    ) {
        // Cek preferensi pengguna di Pengaturan Notifikasi
        val isAllowed = if (tipe == TYPE_COMPLETED) {
            sessionManager.notifTugasSelesai.first()
        } else {
            sessionManager.notifTenggatTugas.first()
        }
        if (!isAllowed) return

        val isVibrationEnabled = sessionManager.notifGetarPerangkat.first()

        // Bersihkan histori notifikasi lebih dari 30 hari
        val thirtyDaysAgo = System.currentTimeMillis() - (30L * 24L * 60L * 60L * 1000L)
        produktifDao.deleteOldNotifikasi(userId, thirtyDaysAgo)

        // Simpan ke database Histori Notifikasi (isRead = false -> memunculkan titik merah)
        produktifDao.insertNotifikasi(
            NotifikasiEntity(
                userId = userId,
                uniqueKey = uniqueKey,
                judul = judul,
                pesan = pesan,
                tipe = tipe,
                kelasId = kelasId,
                tugasId = tugasId,
                isRead = false,
                createdAt = System.currentTimeMillis()
            )
        )

        // Ambil total notifikasi yang belum dibaca untuk ditampilkan di badge angka launcher
        val unreadCount = produktifDao.getUnreadNotifikasiCount(userId).first()

        showSystemNotification(
            notifId = notifId,
            title = judul,
            body = pesan,
            vibrateEnabled = isVibrationEnabled,
            badgeCount = unreadCount
        )
    }

    private fun setExactOrInexactAlarm(tugasId: Int, type: String, requestCode: Int, triggerAtMillis: Long) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val intent = Intent(context, TaskReminderReceiver::class.java).apply {
            putExtra(EXTRA_TUGAS_ID, tugasId)
            putExtra(EXTRA_REMINDER_TYPE, type)
        }
        val pendingIntent = PendingIntent.getBroadcast(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && !alarmManager.canScheduleExactAlarms()) {
            alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMillis, pendingIntent)
        } else {
            alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMillis, pendingIntent)
        }
    }

    private fun showSystemNotification(
        notifId: Int,
        title: String,
        body: String,
        vibrateEnabled: Boolean,
        badgeCount: Int
    ) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) return
        }

        val openAppIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val pendingIntent = PendingIntent.getActivity(
            context,
            notifId,
            openAppIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val channelId = if (vibrateEnabled) CHANNEL_TASK_ID else CHANNEL_TASK_NO_VIBRATE_ID

        val builder = NotificationCompat.Builder(context, channelId)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setNumber(badgeCount.coerceAtLeast(1))
            .setBadgeIconType(NotificationCompat.BADGE_ICON_SMALL)
            .setAutoCancel(true)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setContentIntent(pendingIntent)

        if (vibrateEnabled) {
            builder.setVibrate(longArrayOf(0L, 250L, 120L, 250L))
        } else {
            builder.setVibrate(null)
        }

        try {
            NotificationManagerCompat.from(context).notify(notifId, builder.build())
        } catch (_: SecurityException) {
        }
    }
}