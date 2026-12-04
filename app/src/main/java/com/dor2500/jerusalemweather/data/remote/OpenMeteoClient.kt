package com.dor2500.jerusalemweather.data.remote

import com.dor2500.jerusalemweather.data.model.DailyForecastItem
import com.dor2500.jerusalemweather.data.model.HourlyForecastItem
import com.dor2500.jerusalemweather.data.model.LocationId
import com.dor2500.jerusalemweather.data.model.LocationWeather
import com.dor2500.jerusalemweather.data.model.WeatherCondition
import io.ktor.client.HttpClient
import io.ktor.client.request.get
import io.ktor.client.statement.bodyAsText
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import java.util.Locale

/**
 * Open-Meteo API client for Tekoa (Gush Etzion, ~672m elevation).
 */
class OpenMeteoClient(
    private val httpClient: HttpClient,
    private val json: Json = ZeroTwoWsScraper.DefaultJson
) {
    suspend fun fetchTekoaWeather(): LocationWeather {
        val raw = httpClient.get(TEKOA_FORECAST_URL).bodyAsText()
        return parseResponse(raw)
    }

    fun parseResponse(rawJson: String): LocationWeather {
        val dto = json.decodeFromString<OpenMeteoResponse>(rawJson)
        val cur = dto.current
        val isDay = cur.isDay == 1
        val windSpeed = cur.windSpeed10m.toInt()
        val condition = mapWmoCode(cur.weatherCode, windSpeed)

        val currentTimePrefix = cur.time.take(13)
        val startIndex = dto.hourly.time
            .indexOfFirst { it.startsWith(currentTimePrefix) }
            .coerceAtLeast(0)

        val hourlyItems = (startIndex until minOf(startIndex + 12, dto.hourly.time.size)).map { idx ->
            val timeStr = dto.hourly.time[idx]
            val hourLabel = timeStr.substringAfter("T", "00:00").take(5)
            val hCode = dto.hourly.weatherCode.getOrElse(idx) { cur.weatherCode }
            HourlyForecastItem(
                hourLabel = hourLabel,
                tempC = dto.hourly.temperature2m.getOrElse(idx) { cur.temperature2m },
                rainChancePercent = dto.hourly.precipitationProbability.getOrElse(idx) { 0 },
                condition = mapWmoCode(hCode, windSpeed),
                windKmh = windSpeed
            )
        }

        val dailyItems = dto.daily.time.indices.map { idx ->
            val dateIso = dto.daily.time[idx]
            val minT = dto.daily.temperature2mMin.getOrElse(idx) { cur.temperature2m }
            val maxT = dto.daily.temperature2mMax.getOrElse(idx) { cur.temperature2m }
            val rainMax = dto.daily.precipitationProbabilityMax.getOrElse(idx) { 0 }
            val dayCond = if (rainMax >= 45) WeatherCondition.RAIN else condition
            DailyForecastItem(
                dayLabel = formatHebrewDay(dateIso),
                dateLabel = formatShortDate(dateIso),
                minTempC = minT,
                maxTempC = maxT,
                rainChancePercent = rainMax,
                condition = dayCond,
                summaryHebrew = buildDailySummary(minT, maxT, rainMax)
            )
        }

        val currentRainChance = hourlyItems.firstOrNull()?.rainChancePercent
            ?: if (cur.precipitation > 0.0) 80 else 0

        return LocationWeather(
            location = LocationId.TEKOA,
            temperatureC = cur.temperature2m,
            feelsLikeC = cur.apparentTemperature,
            humidityPercent = cur.relativeHumidity2m,
            windSpeedKmh = windSpeed,
            windDescriptionHebrew = windDescription(windSpeed),
            rainChancePercent = currentRainChance,
            rainRateMm = cur.precipitation,
            condition = condition,
            conditionHebrew = wmoToHebrew(cur.weatherCode, isDay),
            isDay = isDay,
            observedAtLabel = cur.time.substringAfter("T", cur.time),
            sourceClothingNote = null,
            feelsLikeLabel = "מורגש: ${cur.apparentTemperature.toInt()}°",
            parseStatus = "Open-Meteo • 31.6536°N, 35.2294°E",
            hourly = hourlyItems,
            daily = dailyItems
        )
    }

    private fun mapWmoCode(code: Int, windSpeed: Int): WeatherCondition = when (code) {
        in 95..99 -> WeatherCondition.STORM
        in 51..67, in 80..82 -> WeatherCondition.RAIN
        in 71..77, in 85..86 -> WeatherCondition.STORM
        3 -> if (windSpeed >= 28) WeatherCondition.COLD_WIND else WeatherCondition.CLOUDY
        1, 2 -> if (windSpeed >= 30) WeatherCondition.COLD_WIND else WeatherCondition.PARTLY_CLOUDY
        else -> if (windSpeed >= 30) WeatherCondition.COLD_WIND else WeatherCondition.CLEAR
    }

    private fun wmoToHebrew(code: Int, isDay: Boolean): String = when (code) {
        0 -> if (isDay) "שמיים בהירים" else "לילה בהיר"
        1, 2 -> "מעונן חלקית"
        3 -> "מעונן"
        45, 48 -> "ערפל בהרים"
        in 51..57 -> "טפטוף"
        in 61..67, in 80..82 -> "גשם"
        in 71..77, in 85..86 -> "שלג / משקעים קפואים"
        in 95..99 -> "סופת רעמים"
        else -> "מעונן חלקית"
    }

    private fun windDescription(speed: Int): String = when {
        speed >= 35 -> "רוח מדברית ערה"
        speed >= 20 -> "רוח ערה"
        else -> "רוח קלה"
    }

    private fun formatHebrewDay(dateIso: String): String = try {
        val date = LocalDate.parse(dateIso)
        when (date.dayOfWeek.value) {
            1 -> "ב׳"
            2 -> "ג׳"
            3 -> "ד׳"
            4 -> "ה׳"
            5 -> "ו׳"
            6 -> "ש׳"
            7 -> "א׳"
            else -> dateIso
        }
    } catch (_: Exception) {
        dateIso
    }

    private fun formatShortDate(dateIso: String): String = try {
        val date = LocalDate.parse(dateIso)
        date.format(DateTimeFormatter.ofPattern("dd/MM", Locale.getDefault()))
    } catch (_: Exception) {
        dateIso
    }

    private fun buildDailySummary(minT: Double, maxT: Double, rainMax: Int): String = when {
        rainMax >= 50 -> "גשם צפוי (${rainMax}%) • ${minT.toInt()}°–${maxT.toInt()}°"
        maxT - minT >= 8 -> "פער גדול בין יום ללילה • ${minT.toInt()}°–${maxT.toInt()}°"
        else -> "יציב בהר • ${minT.toInt()}°–${maxT.toInt()}°"
    }

    companion object {
        const val TEKOA_FORECAST_URL =
            "https://api.open-meteo.com/v1/forecast?latitude=31.6514&longitude=35.2286" +
                "&current=temperature_2m,relative_humidity_2m,apparent_temperature,precipitation,weather_code,wind_speed_10m,is_day" +
                "&hourly=temperature_2m,precipitation_probability,weather_code" +
                "&daily=temperature_2m_max,temperature_2m_min,precipitation_probability_max" +
                "&timezone=Asia%2FJerusalem&forecast_days=5"
    }
}

@Serializable
data class OpenMeteoResponse(
    val current: OpenMeteoCurrent,
    val hourly: OpenMeteoHourly = OpenMeteoHourly(),
    val daily: OpenMeteoDaily = OpenMeteoDaily()
)

@Serializable
data class OpenMeteoCurrent(
    val time: String = "",
    @SerialName("temperature_2m") val temperature2m: Double = 15.0,
    @SerialName("relative_humidity_2m") val relativeHumidity2m: Int = 60,
    @SerialName("apparent_temperature") val apparentTemperature: Double = 15.0,
    val precipitation: Double = 0.0,
    @SerialName("weather_code") val weatherCode: Int = 0,
    @SerialName("wind_speed_10m") val windSpeed10m: Double = 10.0,
    @SerialName("is_day") val isDay: Int = 1
)

@Serializable
data class OpenMeteoHourly(
    val time: List<String> = emptyList(),
    @SerialName("temperature_2m") val temperature2m: List<Double> = emptyList(),
    @SerialName("precipitation_probability") val precipitationProbability: List<Int> = emptyList(),
    @SerialName("weather_code") val weatherCode: List<Int> = emptyList()
)

@Serializable
data class OpenMeteoDaily(
    val time: List<String> = emptyList(),
    @SerialName("temperature_2m_max") val temperature2mMax: List<Double> = emptyList(),
    @SerialName("temperature_2m_min") val temperature2mMin: List<Double> = emptyList(),
    @SerialName("precipitation_probability_max") val precipitationProbabilityMax: List<Int> = emptyList()
)
