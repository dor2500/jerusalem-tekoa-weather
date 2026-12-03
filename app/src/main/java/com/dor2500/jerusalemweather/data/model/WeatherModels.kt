package com.dor2500.jerusalemweather.data.model

import kotlinx.serialization.Serializable

/**
 * Supported mountain locations for the app.
 */
@Serializable
enum class LocationId(
    val hebrewName: String,
    val subtitle: String,
    val elevationMeters: Int
) {
    JERUSALEM("ירושלים", "תחנת 02ws (ירושמיים)", 810),
    TEKOA("תקוע", "גוש עציון • Open-Meteo", 672)
}

/**
 * Normalized atmospheric state used for UI badges, icons, and AGSL shader uniforms.
 */
@Serializable
enum class WeatherCondition {
    CLEAR,
    PARTLY_CLOUDY,
    CLOUDY,
    RAIN,
    STORM,
    COLD_WIND
}

/**
 * Clothing item types rendered with custom animated vector/canvas icons.
 */
@Serializable
enum class ClothingIconType {
    T_SHIRT,
    LONG_SLEEVE,
    HOODIE,
    COAT,
    HEAVY_COAT,
    RAIN_COAT,
    UMBRELLA,
    SCARF_BEANIE,
    SUNGLASSES
}

@Serializable
data class ClothingLayer(
    val icon: ClothingIconType,
    val label: String
)

@Serializable
data class ClothingAdvice(
    val headline: String,
    val subtext: String,
    val layers: List<ClothingLayer>,
    val windNote: String? = null,
    val rainNote: String? = null,
    val eveningNote: String? = null
)

@Serializable
data class HourlyForecastItem(
    val hourLabel: String,
    val tempC: Double,
    val rainChancePercent: Int,
    val condition: WeatherCondition,
    val windKmh: Int = 0
)

@Serializable
data class DailyForecastItem(
    val dayLabel: String,
    val dateLabel: String,
    val minTempC: Double,
    val maxTempC: Double,
    val rainChancePercent: Int,
    val condition: WeatherCondition,
    val summaryHebrew: String
)

@Serializable
data class LocationWeather(
    val location: LocationId,
    val temperatureC: Double,
    val feelsLikeC: Double,
    val humidityPercent: Int,
    val windSpeedKmh: Int,
    val windDescriptionHebrew: String,
    val rainChancePercent: Int,
    val rainRateMm: Double,
    val condition: WeatherCondition,
    val conditionHebrew: String,
    val isDay: Boolean,
    val observedAtLabel: String,
    val sourceClothingNote: String? = null,
    val hourly: List<HourlyForecastItem>,
    val daily: List<DailyForecastItem>
)

@Serializable
data class WeatherBundle(
    val jerusalem: LocationWeather,
    val tekoa: LocationWeather,
    val fetchedAtEpochMillis: Long,
    val isFromCache: Boolean = false,
    val errorMessage: String? = null
)
