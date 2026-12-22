package app.project.nugaskuy.notification

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import app.project.nugaskuy.data.local.dao.ProduktifDao
import dagger.hilt.EntryPoint
import dagger.hilt.InstallIn
import dagger.hilt.android.EntryPointAccessors
import dagger.hilt.components.SingletonComponent
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class KelasReminderReceiver : BroadcastReceiver() {

    @EntryPoint
    @InstallIn(SingletonComponent::class)
    interface KelasReminderEntryPoint {
        fun produktifDao(): ProduktifDao
        fun taskNotificationHelper(): TaskNotificationHelper
    }

    override fun onReceive(context: Context, intent: Intent) {
        val kelasId = intent.getIntExtra(TaskNotificationHelper.EXTRA_KELAS_ID, -1)
        if (kelasId <= 0) return

        val pendingResult = goAsync()
        val appContext = context.applicationContext
        val entryPoint = EntryPointAccessors.fromApplication(appContext, KelasReminderEntryPoint::class.java)
        val dao = entryPoint.produktifDao()
        val helper = entryPoint.taskNotificationHelper()

        CoroutineScope(Dispatchers.IO).launch {
            try {
                val kelas = dao.getKelasByIdSync(kelasId) ?: return@launch
                if (!kelas.isAktif || !kelas.reminderKelasAktif) return@launch

                val jamMulai = kelas.jadwalJamMulai ?: return@launch
                val infoRuang = if (!kelas.ruangan.isNullOrBlank()) " di ${kelas.ruangan}" else ""
                val dayStamp = SimpleDateFormat("yyyyMMdd", Locale.US).format(Date())

                helper.recordAndNotify(
                    userId = kelas.userId,
                    uniqueKey = "${TaskNotificationHelper.TYPE_KELAS_REMINDER}_${kelas.id}_$dayStamp",
                    judul = "Kelas Dimulai 15 Menit Lagi!",
                    pesan = "${kelas.namaKelas} dimulai pukul $jamMulai$infoRuang.",
                    tipe = TaskNotificationHelper.TYPE_KELAS_REMINDER,
                    kelasId = kelas.id,
                    tugasId = null,
                    notifId = 900_000 + kelas.id
                )

                // Jadwalkan ulang otomatis untuk minggu depan
                helper.scheduleKelasReminder(kelas)
            } finally {
                pendingResult.finish()
            }
        }
    }
}