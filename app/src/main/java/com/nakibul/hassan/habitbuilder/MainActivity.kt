package com.nakibul.hassan.habitbuilder

import android.app.UiModeManager
import android.graphics.Color
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.lifecycleScope
import com.nakibul.hassan.habitbuilder.data.SettingsRepository
import com.nakibul.hassan.habitbuilder.data.ThemeChoice
import com.nakibul.hassan.habitbuilder.ui.navigation.AppRoot
import com.nakibul.hassan.habitbuilder.ui.theme.HabitBuilderTheme
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import javax.inject.Inject

@AndroidEntryPoint
class MainActivity : ComponentActivity() {
    @Inject lateinit var settings: SettingsRepository

    override fun onCreate(savedInstanceState: Bundle?) {
        val splash = installSplashScreen()
        // The start screen stays until the saved choices are loaded, so the app never flashes the wrong theme.
        var first by mutableStateOf<Pair<ThemeChoice, Boolean>?>(null)
        splash.setKeepOnScreenCondition { first == null }
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        lifecycleScope.launch { first = settings.current().theme to settings.welcomeDone.first() }
        setContent {
            val (firstTheme, skipWelcome) = first ?: return@setContent
            val saved by settings.settings.collectAsStateWithLifecycle(null)
            val choice = saved?.theme ?: firstTheme
            val dark = when (choice) {
                ThemeChoice.LIGHT -> false
                ThemeChoice.DARK -> true
                ThemeChoice.SYSTEM -> isSystemInDarkTheme()
            }
            LaunchedEffect(dark) {
                val bars = SystemBarStyle.auto(Color.TRANSPARENT, Color.TRANSPARENT) { dark }
                enableEdgeToEdge(bars, bars)
            }
            LaunchedEffect(choice) { applyToStartScreen(choice) }
            HabitBuilderTheme(dark) { AppRoot(skipWelcome, { lifecycleScope.launch { settings.finishWelcome() } }) }
        }
    }

    /** Android 12 and newer also use the chosen theme for the start screen. */
    private fun applyToStartScreen(choice: ThemeChoice) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return
        getSystemService(UiModeManager::class.java).setApplicationNightMode(
            when (choice) {
                ThemeChoice.LIGHT -> UiModeManager.MODE_NIGHT_NO
                ThemeChoice.DARK -> UiModeManager.MODE_NIGHT_YES
                ThemeChoice.SYSTEM -> UiModeManager.MODE_NIGHT_AUTO
            },
        )
    }
}
