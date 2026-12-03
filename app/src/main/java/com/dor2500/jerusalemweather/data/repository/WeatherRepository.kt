package com.dor2500.jerusalemweather.data.repository

import android.content.Context
import com.dor2500.jerusalemweather.data.model.DailyForecastItem
import com.dor2500.jerusalemweather.data.model.HourlyForecastItem
import com.dor2500.jerusalemweather.data.model.LocationId
import com.dor2500.jerusalemweather.data.model.LocationWeather
import com.dor2500.jerusalemweather.data.model.WeatherBundle
import com.dor2500.jerusalemweather.data.model.WeatherCondition
import com.dor2500.jerusalemweather.data.remote.OpenMeteoClient
import com.dor2500.jerusalemweather.data.remote.ZeroTwoWsScraper
import com.dor2500.jerusalemweather.domain.ClothingRuleEngine
import io.ktor.client.HttpClient
import io.ktor.client.engine.okhttp.OkHttp
import io.ktor.client.plugins.HttpTimeout
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

/**
 * Coordinates parallel fetching for Jerusalem (02ws) and Tekoa (Open-Meteo),
 * caches successful responses locally, and exposes widget-ready snapshot hooks.
 */
class WeatherRepository(
    private val context: Context,
    private val scraper: ZeroTwoWsScraper,
    private val openMeteoClient: OpenMeteoClient,
    private val json: Json = ZeroTwoWsScraper.DefaultJson
) {
    private val prefs by lazy {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    }

    suspend fun getWeather(forceRefresh: Boolean = true): WeatherBundle {
        val cached = readCachedBundle()
        if (!forceRefresh && cached != null) {
            return cached.copy(isFromCache = true)
        }

        return try {
            val (jerusalem, tekoa) = coroutineScope {
                val jDeferred = async { runCatching { scraper.fetchJerusalemWeather() } }
                val tDeferred = async { runCatching { openMeteoClient.fetchTekoaWeather() } }
                jDeferred.await() to tDeferred.await()
            }

            val jWeather = jerusalem.getOrNull()
            val tWeather = tekoa.getOrNull()

            when {
                jWeather != null && tWeather != null -> {
                    val fresh = WeatherBundle(
                        jerusalem = jWeather,
                        tekoa = tWeather,
                        fetchedAtEpochMillis = System.currentTimeMillis(),
                        isFromCache = false,
                        errorMessage = null
                    )
                    saveCachedBundle(fresh)
                    saveWidgetSnapshot(fresh)
                    fresh
                }
                jWeather != null || tWeather != null -> {
                    val fallback = cached ?: sampleBundle()
                    val partial = WeatherBundle(
                        jerusalem = jWeather ?: fallback.jerusalem,
                        tekoa = tWeather ?: fallback.tekoa,
                        fetchedAtEpochMillis = System.currentTimeMillis(),
                        isFromCache = true,
                        errorMessage = "חלק מהנתונים נטענו מהמטמון המקומי"
                    )
                    saveCachedBundle(partial)
                    saveWidgetSnapshot(partial)
                    partial
                }
                else -> {
                    val err = jerusalem.exceptionOrNull()?.localizedMessage
                        ?: tekoa.exceptionOrNull()?.localizedMessage
                        ?: "אין חיבור לרשת"
                    (cached ?: sampleBundle()).copy(
                        isFromCache = true,
                        errorMessage = "מצב לא מקוון: מוצגים נתונים שמורים ($err)"
                    )
                }
            }
        } catch (e: Exception) {
            (cached ?: sampleBundle()).copy(
                isFromCache = true,
                errorMessage = "מצב לא מקוון: ${e.localizedMessage ?: "שגיאת רשת"}"
            )
        }
    }

    fun getCachedOrSample(): WeatherBundle = readCachedBundle()?.copy(isFromCache = true) ?: sampleBundle()

    /**
     * Reads the latest widget-ready summary persisted for home screen widgets.
     */
    fun readWidgetSnapshot(): WidgetWeatherSnapshot? {
        val raw = prefs.getString(KEY_WIDGET_SNAPSHOT, null) ?: return null
        return runCatching { json.decodeFromString<WidgetWeatherSnapshot>(raw) }.getOrNull()
    }

    private fun saveCachedBundle(bundle: WeatherBundle) {
        runCatching {
            prefs.edit().putString(KEY_CACHED_BUNDLE, json.encodeToString(bundle)).apply()
        }
    }

    private fun readCachedBundle(): WeatherBundle? {
        val raw = prefs.getString(KEY_CACHED_BUNDLE, null) ?: return null
        return runCatching { json.decodeFromString<WeatherBundle>(raw) }.getOrNull()
    }

    private fun saveWidgetSnapshot(bundle: WeatherBundle) {
        val jAdvice = ClothingRuleEngine.recommend(bundle.jerusalem)
        val tAdvice = ClothingRuleEngine.recommend(bundle.tekoa)
        val snapshot = WidgetWeatherSnapshot(
            jerusalemTempC = bundle.jerusalem.temperatureC,
            jerusalemHeadline = jAdvice.headline,
            tekoaTempC = bundle.tekoa.temperatureC,
            tekoaHeadline = tAdvice.headline,
            updatedAtMillis = bundle.fetchedAtEpochMillis
        )
        runCatching {
            prefs.edit().putString(KEY_WIDGET_SNAPSHOT, json.encodeToString(snapshot)).apply()
        }
    }

    companion object {
        private const val PREFS_NAME = "jerusalem_tekoa_weather_cache"
        private const val KEY_CACHED_BUNDLE = "cached_bundle_v1"
        private const val KEY_WIDGET_SNAPSHOT = "widget_snapshot_v1"

        fun createDefault(context: Context): WeatherRepository {
            val client = HttpClient(OkHttp) {
                install(HttpTimeout) {
                    requestTimeoutMillis = 15_000
                    connectTimeoutMillis = 10_000
                }
            }
            return WeatherRepository(
                context = context.applicationContext,
                scraper = ZeroTwoWsScraper(client),
                openMeteoClient = OpenMeteoClient(client)
            )
        }

        fun sampleBundle(): WeatherBundle {
            val jHourly = listOf(
                HourlyForecastItem("14:00", 11.0, 60, WeatherCondition.RAIN, 24),
                HourlyForecastItem("16:00", 10.0, 50, WeatherCondition.CLOUDY, 22),
                HourlyForecastItem("18:00", 9.0, 35, WeatherCondition.COLD_WIND, 20),
                HourlyForecastItem("20:00", 8.5, 25, WeatherCondition.CLOUDY, 18),
                HourlyForecastItem("22:00", 8.0, 20, WeatherCondition.PARTLY_CLOUDY, 16)
            )
            val jDaily = listOf(
                DailyForecastItem("היום", "03/12", 8.0, 12.0, 60, WeatherCondition.RAIN, "גשום וקריר — מעיל ושתי שכבות"),
                DailyForecastItem("ו׳", "04/12", 9.0, 13.0, 30, WeatherCondition.PARTLY_CLOUDY, "הפוגה בבוקר, גשם קל בהמשך"),
                DailyForecastItem("ש׳", "05/12", 10.0, 14.0, 20, WeatherCondition.PARTLY_CLOUDY, "נעים יותר בהרים")
            )
            val tHourly = listOf(
                HourlyForecastItem("14:00", 12.4, 15, WeatherCondition.COLD_WIND, 30),
                HourlyForecastItem("16:00", 11.5, 10, WeatherCondition.PARTLY_CLOUDY, 26),
                HourlyForecastItem("18:00", 10.2, 5, WeatherCondition.CLEAR, 22),
                HourlyForecastItem("20:00", 9.5, 5, WeatherCondition.CLEAR, 18),
                HourlyForecastItem("22:00", 9.0, 5, WeatherCondition.CLEAR, 15)
            )
            val tDaily = listOf(
                DailyForecastItem("היום", "03/12", 9.0, 13.0, 15, WeatherCondition.COLD_WIND, "רוחות ערות בהר • 9°–13°"),
                DailyForecastItem("ו׳", "04/12", 10.0, 14.0, 10, WeatherCondition.PARTLY_CLOUDY, "יציב בהר • 10°–14°"),
                DailyForecastItem("ש׳", "05/12", 9.5, 13.5, 40, WeatherCondition.RAIN, "עננות וגשם מקומי • 10°–14°")
            )
            return WeatherBundle(
                jerusalem = LocationWeather(
                    location = LocationId.JERUSALEM,
                    temperatureC = 10.9,
                    feelsLikeC = 8.8,
                    humidityPercent = 92,
                    windSpeedKmh = 18,
                    windDescriptionHebrew = "רוח בינונית",
                    rainChancePercent = 60,
                    rainRateMm = 0.0,
                    condition = WeatherCondition.RAIN,
                    conditionHebrew = "גשום וקריר",
                    isDay = true,
                    observedAtLabel = "נתוני דוגמה",
                    sourceClothingNote = "מעיל, שתי שכבות מתחת",
                    hourly = jHourly,
                    daily = jDaily
                ),
                tekoa = LocationWeather(
                    location = LocationId.TEKOA,
                    temperatureC = 12.4,
                    feelsLikeC = 7.4,
                    humidityPercent = 80,
                    windSpeedKmh = 30,
                    windDescriptionHebrew = "רוח מדברית ערה",
                    rainChancePercent = 15,
                    rainRateMm = 0.0,
                    condition = WeatherCondition.COLD_WIND,
                    conditionHebrew = "רוחות קרירות",
                    isDay = true,
                    observedAtLabel = "נתוני דוגמה",
                    sourceClothingNote = null,
                    hourly = tHourly,
                    daily = tDaily
                ),
                fetchedAtEpochMillis = System.currentTimeMillis(),
                isFromCache = true,
                errorMessage = null
            )
        }
    }
}

@kotlinx.serialization.Serializable
data class WidgetWeatherSnapshot(
    val jerusalemTempC: Double,
    val jerusalemHeadline: String,
    val tekoaTempC: Double,
    val tekoaHeadline: String,
    val updatedAtMillis: Long
)
