package app.project.nugaskuy.data.preferences

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

private val Context.dataStore by preferencesDataStore(name = "nugasyuk_prefs")

@Singleton
class SessionManager @Inject constructor(
    @ApplicationContext private val context: Context
) {
    companion object {
        private val KEY_USER_ID = intPreferencesKey("logged_in_user_id")
        private val KEY_DARK_MODE = booleanPreferencesKey("is_dark_mode")
        private val KEY_NOTIF_TENGGAT_TUGAS = booleanPreferencesKey("notif_tenggat_tugas")
        private val KEY_NOTIF_TUGAS_SELESAI = booleanPreferencesKey("notif_tugas_selesai")
        private val KEY_NOTIF_FOKUS_POMODORO = booleanPreferencesKey("notif_fokus_pomodoro")
        private val KEY_NOTIF_GETAR_PERANGKAT = booleanPreferencesKey("notif_getar_perangkat")

        private fun tutorialKeyForUser(userId: Int) =
            booleanPreferencesKey("has_seen_tutorial_user_$userId")
    }

    val loggedInUserId: Flow<Int?> = context.dataStore.data.map { prefs ->
        val id = prefs[KEY_USER_ID] ?: -1
        if (id != -1) id else null
    }

    val isDarkMode: Flow<Boolean> = context.dataStore.data.map { prefs ->
        prefs[KEY_DARK_MODE] ?: false
    }

    val notifTenggatTugas: Flow<Boolean> = context.dataStore.data.map {
        it[KEY_NOTIF_TENGGAT_TUGAS] ?: true
    }

    val notifTugasSelesai: Flow<Boolean> = context.dataStore.data.map {
        it[KEY_NOTIF_TUGAS_SELESAI] ?: true
    }

    val notifFokusPomodoro: Flow<Boolean> = context.dataStore.data.map {
        it[KEY_NOTIF_FOKUS_POMODORO] ?: true
    }

    val notifGetarPerangkat: Flow<Boolean> = context.dataStore.data.map {
        it[KEY_NOTIF_GETAR_PERANGKAT] ?: true
    }

    fun hasSeenTutorial(userId: Int): Flow<Boolean> = context.dataStore.data.map { prefs ->
        prefs[tutorialKeyForUser(userId)] ?: false
    }

    suspend fun setHasSeenTutorial(userId: Int, seen: Boolean) {
        context.dataStore.edit { prefs ->
            prefs[tutorialKeyForUser(userId)] = seen
        }
    }

    suspend fun saveUserSession(userId: Int) {
        context.dataStore.edit { prefs ->
            prefs[KEY_USER_ID] = userId
        }
    }

    suspend fun clearSession() {
        context.dataStore.edit { prefs ->
            prefs.remove(KEY_USER_ID)
        }
    }

    suspend fun setDarkMode(enabled: Boolean) {
        context.dataStore.edit { prefs ->
            prefs[KEY_DARK_MODE] = enabled
        }
    }

    suspend fun setNotifTenggatTugas(enabled: Boolean) {
        context.dataStore.edit { it[KEY_NOTIF_TENGGAT_TUGAS] = enabled }
    }

    suspend fun setNotifTugasSelesai(enabled: Boolean) {
        context.dataStore.edit { it[KEY_NOTIF_TUGAS_SELESAI] = enabled }
    }

    suspend fun setNotifFokusPomodoro(enabled: Boolean) {
        context.dataStore.edit { it[KEY_NOTIF_FOKUS_POMODORO] = enabled }
    }

    suspend fun setNotifGetarPerangkat(enabled: Boolean) {
        context.dataStore.edit { it[KEY_NOTIF_GETAR_PERANGKAT] = enabled }
    }
}