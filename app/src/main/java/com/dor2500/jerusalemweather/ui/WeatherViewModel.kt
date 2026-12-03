package com.dor2500.jerusalemweather.ui

import android.app.Application
import android.content.Intent
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.dor2500.jerusalemweather.BuildConfig
import com.dor2500.jerusalemweather.data.model.ClothingAdvice
import com.dor2500.jerusalemweather.data.model.LocationId
import com.dor2500.jerusalemweather.data.model.LocationWeather
import com.dor2500.jerusalemweather.data.model.WeatherBundle
import com.dor2500.jerusalemweather.data.remote.ApkInstallLaunchResult
import com.dor2500.jerusalemweather.data.remote.GitHubReleaseInfo
import com.dor2500.jerusalemweather.data.remote.GitHubUpdateClient
import com.dor2500.jerusalemweather.data.repository.WeatherRepository
import com.dor2500.jerusalemweather.domain.ClothingRuleEngine
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.io.File

sealed interface UpdateCheckState {
    data object Idle : UpdateCheckState
    data object Checking : UpdateCheckState
    data class UpToDate(val currentVersion: String) : UpdateCheckState
    data class Available(
        val release: GitHubReleaseInfo,
        val currentVersion: String
    ) : UpdateCheckState
    data class Downloading(
        val release: GitHubReleaseInfo,
        val progress: Float
    ) : UpdateCheckState
    data class ReadyToInstall(
        val release: GitHubReleaseInfo,
        val apkFile: File,
        val needsInstallPermission: Boolean = false
    ) : UpdateCheckState
    data class Error(
        val message: String,
        val releaseUrl: String = GitHubUpdateClient.RELEASES_PAGE_URL
    ) : UpdateCheckState
}

data class WeatherScreenState(
    val selectedLocation: LocationId = LocationId.JERUSALEM,
    val bundle: WeatherBundle,
    val isRefreshing: Boolean = false,
    val isDetailExpanded: Boolean = false,
    val showUpdateDialog: Boolean = false,
    val updateState: UpdateCheckState = UpdateCheckState.Idle
) {
    val activeWeather: LocationWeather
        get() = when (selectedLocation) {
            LocationId.JERUSALEM -> bundle.jerusalem
            LocationId.TEKOA -> bundle.tekoa
        }

    val activeAdvice: ClothingAdvice
        get() = ClothingRuleEngine.recommend(activeWeather)

    val hasUpdateAvailable: Boolean
        get() = updateState is UpdateCheckState.Available ||
            updateState is UpdateCheckState.ReadyToInstall
}

/**
 * ViewModel driving the Jerusalem & Tekoa weather screen with live refresh,
 * offline cache fallback, and GitHub Releases in-app updates.
 */
class WeatherViewModel(application: Application) : AndroidViewModel(application) {
    private val repository = WeatherRepository.createDefault(application)
    private val updateClient = GitHubUpdateClient()

    private val _uiState = MutableStateFlow(
        WeatherScreenState(
            bundle = repository.getCachedOrSample(),
            isRefreshing = true
        )
    )
    val uiState: StateFlow<WeatherScreenState> = _uiState.asStateFlow()

    init {
        refresh()
        checkForUpdates(silent = true)
    }

    fun selectLocation(location: LocationId) {
        _uiState.update { it.copy(selectedLocation = location) }
    }

    fun setDetailExpanded(expanded: Boolean) {
        _uiState.update { it.copy(isDetailExpanded = expanded) }
    }

    fun refresh() {
        viewModelScope.launch {
            _uiState.update { it.copy(isRefreshing = true) }
            val fresh = repository.getWeather(forceRefresh = true)
            _uiState.update {
                it.copy(
                    bundle = fresh,
                    isRefreshing = false
                )
            }
        }
    }

    fun openUpdateDialog() {
        _uiState.update { it.copy(showUpdateDialog = true) }
        val current = _uiState.value.updateState
        if (current is UpdateCheckState.Idle || current is UpdateCheckState.Error) {
            checkForUpdates(silent = false)
        }
    }

    fun dismissUpdateDialog() {
        _uiState.update { it.copy(showUpdateDialog = false) }
    }

    fun checkForUpdates(silent: Boolean = false) {
        viewModelScope.launch {
            if (!silent || _uiState.value.updateState is UpdateCheckState.Idle) {
                _uiState.update { it.copy(updateState = UpdateCheckState.Checking) }
            }
            val currentVersion = BuildConfig.VERSION_NAME
            runCatching { updateClient.fetchLatestRelease() }
                .onSuccess { release ->
                    val newer = GitHubUpdateClient.isNewerVersion(release.tagName, currentVersion)
                    _uiState.update {
                        it.copy(
                            updateState = if (newer) {
                                UpdateCheckState.Available(release, currentVersion)
                            } else {
                                UpdateCheckState.UpToDate(currentVersion)
                            }
                        )
                    }
                }
                .onFailure { err ->
                    if (silent) {
                        _uiState.update { it.copy(updateState = UpdateCheckState.Idle) }
                    } else {
                        _uiState.update {
                            it.copy(
                                updateState = UpdateCheckState.Error(
                                    message = err.localizedMessage ?: "לא ניתן לבדוק עדכונים כרגע"
                                )
                            )
                        }
                    }
                }
        }
    }

    fun downloadAndInstallUpdate() {
        val state = _uiState.value.updateState
        val release = when (state) {
            is UpdateCheckState.Available -> state.release
            is UpdateCheckState.ReadyToInstall -> {
                installApk(state.release, state.apkFile)
                return
            }
            else -> return
        }
        val asset = release.apkAsset
        if (asset == null) {
            openReleasesInBrowser(release.htmlUrl)
            return
        }

        viewModelScope.launch {
            _uiState.update { it.copy(updateState = UpdateCheckState.Downloading(release, 0f)) }
            runCatching {
                updateClient.downloadApk(getApplication(), asset) { progress ->
                    _uiState.update {
                        if (it.updateState is UpdateCheckState.Downloading) {
                            it.copy(updateState = UpdateCheckState.Downloading(release, progress))
                        } else {
                            it
                        }
                    }
                }
            }.onSuccess { apkFile ->
                installApk(release, apkFile)
            }.onFailure { err ->
                _uiState.update {
                    it.copy(
                        updateState = UpdateCheckState.Error(
                            message = err.localizedMessage ?: "הורדת קובץ העדכון נכשלה",
                            releaseUrl = release.htmlUrl
                        )
                    )
                }
            }
        }
    }

    fun openReleasesInBrowser(url: String = GitHubUpdateClient.RELEASES_PAGE_URL) {
        val app = getApplication<Application>()
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url)).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        app.startActivity(intent)
    }

    private fun installApk(release: GitHubReleaseInfo, apkFile: File) {
        val app = getApplication<Application>()
        when (val result = updateClient.launchApkInstaller(app, apkFile)) {
            ApkInstallLaunchResult.LaunchedInstaller -> {
                _uiState.update {
                    it.copy(
                        updateState = UpdateCheckState.ReadyToInstall(
                            release = release,
                            apkFile = apkFile,
                            needsInstallPermission = false
                        )
                    )
                }
            }
            is ApkInstallLaunchResult.NeedsUnknownSourcesPermission -> {
                _uiState.update {
                    it.copy(
                        updateState = UpdateCheckState.ReadyToInstall(
                            release = release,
                            apkFile = apkFile,
                            needsInstallPermission = true
                        )
                    )
                }
                app.startActivity(result.settingsIntent)
            }
        }
    }
}
