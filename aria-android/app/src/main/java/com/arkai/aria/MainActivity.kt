package com.arkai.aria

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.testTagsAsResourceId
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import com.arkai.aria.automation.DailyAggregatorWorker
import com.arkai.aria.data.UserPreferences
import com.arkai.aria.navigation.AriaNavGraph
import com.arkai.aria.startup.AppStartupInitializer
import com.arkai.aria.ui.theme.AriaTheme
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject

/**
 * Single Activity architecture.
 *
 * Responsibilities:
 *   - Host the Compose NavGraph
 *   - Apply theme from UserPreferences
 *   - Delegate startup logic to AppStartupInitializer
 *   - Schedule background workers
 *
 * MainActivity should never touch Room, repositories, or domain logic directly.
 */
@AndroidEntryPoint
@androidx.compose.ui.ExperimentalComposeUiApi
class MainActivity : ComponentActivity() {

    @Inject lateinit var userPreferences: UserPreferences
    @Inject lateinit var startupInitializer: AppStartupInitializer

    override fun onCreate(savedInstanceState: Bundle?) {
        val splashScreen = installSplashScreen()
        super.onCreate(savedInstanceState)

        enableEdgeToEdge()

        // All one-time data setup is delegated — MainActivity stays UI-only
        startupInitializer.init()

        // Schedule Brain 1 daily worker (idempotent — KEEP policy)
        DailyAggregatorWorker.schedule(applicationContext)

        setContent {
            val themeMode by userPreferences.themeMode.collectAsState(initial = "dark")

            AriaTheme(themeMode = themeMode) {
                Surface(
                    modifier = Modifier.fillMaxSize().semantics { testTagsAsResourceId = true }
                ) {
                    AriaNavGraph()
                }
            }
        }
    }
}
