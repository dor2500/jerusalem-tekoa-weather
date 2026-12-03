package com.dor2500.jerusalemweather.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.dor2500.jerusalemweather.data.model.ClothingAdvice
import com.dor2500.jerusalemweather.data.model.LocationId
import com.dor2500.jerusalemweather.data.model.LocationWeather
import com.dor2500.jerusalemweather.data.model.WeatherBundle
import com.dor2500.jerusalemweather.data.repository.WeatherRepository
import com.dor2500.jerusalemweather.domain.ClothingRuleEngine
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class WeatherScreenState(
    val selectedLocation: LocationId = LocationId.JERUSALEM,
    val bundle: WeatherBundle,
    val isRefreshing: Boolean = false,
    val isDetailExpanded: Boolean = false
) {
    val activeWeather: LocationWeather
        get() = when (selectedLocation) {
            LocationId.JERUSALEM -> bundle.jerusalem
            LocationId.TEKOA -> bundle.tekoa
        }

    val activeAdvice: ClothingAdvice
        get() = ClothingRuleEngine.recommend(activeWeather)
}

/**
 * ViewModel driving the Jerusalem & Tekoa weather screen with live refresh and offline cache fallback.
 */
class WeatherViewModel(application: Application) : AndroidViewModel(application) {
    private val repository = WeatherRepository.createDefault(application)

    private val _uiState = MutableStateFlow(
        WeatherScreenState(
            bundle = repository.getCachedOrSample(),
            isRefreshing = true
        )
    )
    val uiState: StateFlow<WeatherScreenState> = _uiState.asStateFlow()

    init {
        refresh()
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
}
