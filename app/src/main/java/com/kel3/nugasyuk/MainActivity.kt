package com.kel3.nugasyuk

import android.os.Bundle
import androidx.fragment.app.FragmentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import com.kel3.nugasyuk.data.preferences.SessionManager
import com.kel3.nugasyuk.ui.navigation.AppNavigation
import com.kel3.nugasyuk.ui.theme.NugasYukTheme
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject

@AndroidEntryPoint
class MainActivity : FragmentActivity() {

    @Inject
    lateinit var sessionManager: SessionManager

    override fun onCreate(savedInstanceState: Bundle?) {
        val splashScreen = installSplashScreen()
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        var isSessionChecked = false
        splashScreen.setKeepOnScreenCondition { !isSessionChecked }

        setContent {
            val loggedInUserId by sessionManager.loggedInUserId.collectAsState(initial = -99)
            val isDarkMode by sessionManager.isDarkMode.collectAsState(initial = false)

            if (loggedInUserId != -99) {
                isSessionChecked = true
                NugasYukTheme(darkTheme = isDarkMode) {
                    AppNavigation(isLoggedIn = loggedInUserId != null)
                }
            }
        }
    }
}