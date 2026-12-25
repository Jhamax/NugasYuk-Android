package app.project.nugaskuy.notification

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import app.project.nugaskuy.data.local.dao.ProduktifDao
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import javax.inject.Inject

@AndroidEntryPoint
class AgendaReminderReceiver : BroadcastReceiver() {

    @Inject
    lateinit var produktifDao: ProduktifDao

    @Inject
    lateinit var taskNotificationHelper: TaskNotificationHelper

    override fun onReceive(context: Context, intent: Intent) {
        val agendaId = intent.getIntExtra(TaskNotificationHelper.EXTRA_AGENDA_ID, -1)
        if (agendaId == -1) return

        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val agenda = produktifDao.getAgendaByIdSync(agendaId) ?: return@launch
                if (agenda.isSelesai) return@launch
                val kategoriLabel = if (agenda.kategori.equals("PRIBADI", true)) "(Pribadi)" else agenda.kategori
                val labelKategori = if (agenda.isRutinan) "Rutinan • $kategoriLabel" else kategoriLabel
                val pesan = if (agenda.catatan.isNotBlank()) {
                    "($labelKategori) ${agenda.catatan}"
                } else {
                    "Waktunya agenda $labelKategori."
                }

                taskNotificationHelper.recordAndNotify(
                    userId = agenda.userId,
                    uniqueKey = "${TaskNotificationHelper.TYPE_AGENDA_REMINDER}_${agenda.id}_${System.currentTimeMillis()}",
                    judul = agenda.judul,
                    pesan = pesan,
                    tipe = TaskNotificationHelper.TYPE_AGENDA_REMINDER,
                    kelasId = null,
                    tugasId = null,
                    notifId = 950_000 + agenda.id
                )

                // Jika rutinan, jadwalkan ulang untuk minggu depan
                if (agenda.isRutinan) {
                    taskNotificationHelper.scheduleAgendaReminder(agenda)
                }
            } finally {
                pendingResult.finish()
            }
        }
    }
}