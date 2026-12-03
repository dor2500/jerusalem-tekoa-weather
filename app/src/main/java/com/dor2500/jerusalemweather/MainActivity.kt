package com.dor2500.jerusalemweather

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.dor2500.jerusalemweather.ui.WeatherScreen
import com.dor2500.jerusalemweather.ui.WeatherViewModel
import com.dor2500.jerusalemweather.ui.theme.JerusalemWeatherTheme

/**
 * Entry point hosting the edge-to-edge Compose UI for Jerusalem & Tekoa weather.
 */
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            JerusalemWeatherTheme {
                val vm: WeatherViewModel = viewModel()
                val state by vm.uiState.collectAsStateWithLifecycle()
                WeatherScreen(
                    state = state,
                    onSelectLocation = vm::selectLocation,
                    onRefresh = vm::refresh,
                    onSetDetailExpanded = vm::setDetailExpanded,
                    onOpenUpdateDialog = vm::openUpdateDialog,
                    onDismissUpdateDialog = vm::dismissUpdateDialog,
                    onCheckForUpdates = { vm.checkForUpdates(silent = false) },
                    onDownloadAndInstallUpdate = vm::downloadAndInstallUpdate,
                    onOpenReleasesInBrowser = vm::openReleasesInBrowser
                )
            }
        }
    }
}
