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

class TaskReminderReceiver : BroadcastReceiver() {

    @EntryPoint
    @InstallIn(SingletonComponent::class)
    interface TaskReminderEntryPoint {
        fun produktifDao(): ProduktifDao
        fun taskNotificationHelper(): TaskNotificationHelper
    }

    override fun onReceive(context: Context, intent: Intent) {
        val tugasId = intent.getIntExtra(TaskNotificationHelper.EXTRA_TUGAS_ID, -1)
        val reminderType = intent.getStringExtra(TaskNotificationHelper.EXTRA_REMINDER_TYPE) ?: return
        if (tugasId <= 0) return

        val pendingResult = goAsync()
        val appContext = context.applicationContext
        val entryPoint = EntryPointAccessors.fromApplication(appContext, TaskReminderEntryPoint::class.java)
        val dao = entryPoint.produktifDao()
        val helper = entryPoint.taskNotificationHelper()

        CoroutineScope(Dispatchers.IO).launch {
            try {
                val tugas = dao.getTugasByIdSync(tugasId) ?: return@launch
                if (tugas.isSelesai) return@launch

                val kelas = dao.getKelasByIdSync(tugas.kelasId)
                val namaKelas = kelas?.namaKelas ?: "Mata Kuliah"
                val timeFmt = SimpleDateFormat("HH.mm", Locale("id", "ID"))
                val dueClock = timeFmt.format(Date(tugas.deadlineTimestamp))

                val (judul, pesan, notifId) = when (reminderType) {
                    TaskNotificationHelper.TYPE_H1 -> Triple(
                        "Besok Deadline (H-1)",
                        "Tugas \"${tugas.judulTugas}\" ($namaKelas) jatuh tempo besok pukul $dueClock.",
                        200_000 + tugas.id
                    )
                    TaskNotificationHelper.TYPE_H3 -> Triple(
                        "Pengingat H-3 Jam!",
                        "3 jam lagi batas pengumpulan \"${tugas.judulTugas}\" ($namaKelas) pukul $dueClock.",
                        400_000 + tugas.id
                    )
                    else -> Triple(
                        "Tugas Melewati Tenggat!",
                        "Tugas \"${tugas.judulTugas}\" ($namaKelas) telah melewati waktu tenggat.",
                        600_000 + tugas.id
                    )
                }

                helper.recordAndNotify(
                    userId = tugas.userId,
                    uniqueKey = "${reminderType}_TUGAS_${tugas.id}",
                    judul = judul,
                    pesan = pesan,
                    tipe = reminderType,
                    kelasId = tugas.kelasId,
                    tugasId = tugas.id,
                    notifId = notifId
                )
            } finally {
                pendingResult.finish()
            }
        }
    }
}