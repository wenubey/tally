package com.wenubey.tally

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.wenubey.tally.core.designsystem.TallyTheme
import com.wenubey.tally.core.designsystem.isDark
import com.wenubey.tally.data.SettingsRepository
import com.wenubey.tally.data.ThemeMode
import com.wenubey.tally.navigation.TallyNavHost
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import org.koin.compose.viewmodel.koinViewModel

/** App-wide state the Activity needs before any screen: the chosen theme. */
class MainViewModel(settingsRepository: SettingsRepository) : ViewModel() {
    val themeMode: StateFlow<ThemeMode?> = settingsRepository.settings
        .map<_, ThemeMode?> { it.themeMode }
        .stateIn(viewModelScope, SharingStarted.Eagerly, null)
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val viewModel: MainViewModel = koinViewModel()
            val themeMode by viewModel.themeMode.collectAsStateWithLifecycle()
            // Wait for the stored theme (a few ms) so a dark-mode user never sees a light flash.
            val mode = themeMode ?: return@setContent
            val dark = mode.isDark()
            // System bar icons follow the app's theme, which can differ from the device's.
            DisposableEffect(dark) {
                val transparent = Color.Transparent.toArgb()
                enableEdgeToEdge(
                    statusBarStyle = SystemBarStyle.auto(transparent, transparent) { dark },
                    navigationBarStyle = SystemBarStyle.auto(transparent, transparent) { dark },
                )
                onDispose { }
            }
            TallyTheme(themeMode = mode) {
                TallyNavHost(versionName = BuildConfig.VERSION_NAME)
            }
        }
    }
}
