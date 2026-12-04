package com.example

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.ui.Modifier
import com.example.firebase.configureAppCheck
import com.example.ui.TuneAiRoot
import com.example.ui.theme.GlassBgStart
import com.example.ui.theme.TuneAITheme

class MainActivity : ComponentActivity() {

    private val adminDeepLinkTrigger = mutableIntStateOf(0)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // STEP 1: Configure Firebase App Check before any UI, ViewModels, or Firebase operations.
        configureAppCheck(this, intent)

        if (isAdminDeepLink(intent)) {
            adminDeepLinkTrigger.intValue += 1
        }

        val darkScrim = 0xFF050A1F.toInt()
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(darkScrim),
            navigationBarStyle = SystemBarStyle.dark(darkScrim)
        )

        setContent {
            TuneAITheme {
                Surface(
                    color = GlassBgStart,
                    modifier = Modifier.fillMaxSize()
                ) {
                    TuneAiRoot(
                        isDarkTheme = true,
                        adminDeepLinkSignal = adminDeepLinkTrigger.intValue,
                        onToggleTheme = {}
                    )
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        if (isAdminDeepLink(intent)) {
            adminDeepLinkTrigger.intValue += 1
        }
    }

    private fun isAdminDeepLink(intent: Intent?): Boolean {
        val data = intent?.data ?: return false
        val isCustomScheme = data.scheme.equals("r4music", ignoreCase = true) &&
            data.host.equals("admin", ignoreCase = true)
        val isPathAdmin = data.path.orEmpty().trimEnd('/').endsWith("/admin", ignoreCase = true)
        return isCustomScheme || isPathAdmin
    }
}
