package app.project.nugaskuy

import android.os.Bundle
import androidx.fragment.app.FragmentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import app.project.nugaskuy.data.preferences.SessionManager
import app.project.nugaskuy.ui.navigation.AppNavigation
import app.project.nugaskuy.ui.theme.NugasYukTheme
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