package com.dor2500.jerusalemweather.data.remote

import com.dor2500.jerusalemweather.data.model.DailyForecastItem
import com.dor2500.jerusalemweather.data.model.HourlyForecastItem
import com.dor2500.jerusalemweather.data.model.LocationId
import com.dor2500.jerusalemweather.data.model.LocationWeather
import com.dor2500.jerusalemweather.data.model.WeatherCondition
import com.dor2500.jerusalemweather.data.model.YerushamayimAlert
import io.ktor.client.HttpClient
import io.ktor.client.request.get
import io.ktor.client.request.header
import io.ktor.client.statement.bodyAsText
import io.ktor.http.HttpHeaders
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import org.jsoup.Jsoup
import java.net.URLDecoder

/**
 * Fetches and parses live weather data from 02ws.co.il (Yerushamayim),
 * combining the site's live JSON feed with Jsoup HTML fragment sanitization
 * and HTML snapshot fallback parsing.
 */
class ZeroTwoWsScraper(
    private val httpClient: HttpClient,
    private val json: Json = DefaultJson
) {
    suspend fun fetchJerusalemWeather(): LocationWeather {
        val raw = httpClient.get(LIVE_JSON_URL) {
            header(HttpHeaders.UserAgent, BROWSER_USER_AGENT)
            header(HttpHeaders.Accept, "application/json, text/plain, */*")
            header(HttpHeaders.AcceptLanguage, "he-IL,he;q=0.9,en-US;q=0.8,en;q=0.7")
            header(HttpHeaders.Referrer, "https://www.02ws.co.il/")
        }.bodyAsText()
        return parseJsonPayload(raw)
    }

    /**
     * Parses the live `02wsjson.txt` payload and strips embedded HTML snippets via Jsoup.
     */
    fun parseJsonPayload(rawJson: String): LocationWeather {
        val root = json.decodeFromString<ZeroTwoWsRoot>(rawJson)
        val jws = root.jws
        val cur = jws.current

        val parseIssues = mutableListOf<String>()
        val temp = cur.temp2.toDoubleOrNull() ?: cur.temp.toDoubleOrNull() ?: run {
            parseIssues += "temp"
            15.0
        }
        val feelsLike = jws.feelslike?.value?.toDoubleOrNull()
            ?: cur.windchill.toDoubleOrNull()
            ?: temp
        val feelsLikeState = jws.feelslike?.state?.trim()?.ifBlank { null }
        val feelsLikeLabel = when (feelsLikeState) {
            "windchill" -> "מד הקור (Windchill): ${feelsLike.toInt()}°"
            "heatindex" -> "מד החום: ${feelsLike.toInt()}°"
            else -> "מד הקור / מורגש: ${feelsLike.toInt()}°"
        }
        val humidity = cur.hum.toIntOrNull() ?: run {
            parseIssues += "hum"
            60
        }
        val windSpeed = cur.windspd.toDoubleOrNull()?.toInt() ?: 0
        val rainRate = cur.rainrate.toDoubleOrNull() ?: 0.0
        val rainChance = cur.rainchance.toIntOrNull() ?: 0
        val isDay = cur.islight == "1"

        val windDesc = jws.windstatus?.lang1
            ?.let { stripHtml(it) }
            ?.ifBlank { null }
            ?: defaultWindDescription(windSpeed)

        val hourly = jws.forecastHours.take(12).map { hour ->
            val hTemp = hour.temp.toDoubleOrNull() ?: temp
            val hRain = hour.rain.toIntOrNull() ?: 0
            val hWind = hour.wind.toDoubleOrNull()?.toInt() ?: windSpeed
            HourlyForecastItem(
                hourLabel = "${hour.time.padStart(2, '0')}:00",
                tempC = hTemp,
                rainChancePercent = hRain,
                condition = mapCondition(
                    rainChance = hRain,
                    rainRate = if (hRain >= 60) 0.5 else 0.0,
                    windSpeed = hWind,
                    cloudiness = cur.cloudiness.toIntOrNull() ?: 4,
                    iconHint = hour.icon
                ),
                windKmh = hWind,
                clothTitle = hour.clothTitle1.trim().ifBlank { null },
                clothImageUrl = resolveAssetUrl(hour.cloth)
            )
        }

        val daily = jws.forecastDays.take(5).map { day ->
            val low = day.tempLow.toDoubleOrNull() ?: temp
            val high = day.tempHigh.toDoubleOrNull() ?: temp
            val rainMax = maxOf(
                day.rainFrom.toIntOrNull() ?: 0,
                day.rainTo.toIntOrNull() ?: 0
            )
            DailyForecastItem(
                dayLabel = day.dayName1.trim().ifEmpty { day.dayName0 },
                dateLabel = day.date,
                minTempC = low,
                maxTempC = high,
                rainChancePercent = rainMax,
                condition = mapCondition(
                    rainChance = rainMax,
                    rainRate = 0.0,
                    windSpeed = day.windDaySpd.toIntOrNull() ?: 15,
                    cloudiness = 4,
                    iconHint = day.icon
                ),
                summaryHebrew = stripHtml(day.lang1).ifBlank { day.tempHighClothTitle1.trim() },
                dayClothTitle = day.tempHighClothTitle1.trim().ifBlank { null },
                nightClothTitle = day.tempNightClothTitle1.trim().ifBlank { null }
            )
        }

        val condition = mapCondition(
            rainChance = rainChance,
            rainRate = rainRate,
            windSpeed = windSpeed,
            cloudiness = cur.cloudiness.toIntOrNull() ?: 3,
            iconHint = jws.forecastHours.firstOrNull()?.icon.orEmpty()
        )

        val firstHour = jws.forecastHours.firstOrNull()
        val firstDay = jws.forecastDays.firstOrNull()
        val sourceCloth = firstHour?.clothTitle1?.trim()?.ifBlank { null }
            ?: firstDay?.tempHighClothTitle1?.trim()?.ifBlank { null }
        if (sourceCloth == null) parseIssues += "cloth_title1"

        val sourceClothImg = resolveAssetUrl(firstHour?.cloth)
            ?: resolveAssetUrl(firstDay?.tempHighCloth)
        val sourceWeatherIcon = resolveAssetUrl(firstDay?.icon)
            ?: firstHour?.icon?.takeIf { it.isNotBlank() }?.let { "https://www.02ws.co.il/images/icons/day/$it" }

        val forecastSummary = firstDay?.lang1?.let { stripHtml(it) }?.ifBlank { null }
        val alerts = jws.messages?.alerts.orEmpty().mapNotNull { alert ->
            val title = decodeUrlSafe(alert.title1)
            val desc = decodeUrlSafe(alert.desc1)
            if (title.isBlank() && desc.isBlank()) null else YerushamayimAlert(title, desc)
        }

        val parseStatus = if (parseIssues.isEmpty()) {
            "02wsjson.txt • נתוני אמת תקינים"
        } else {
            "02wsjson.txt • שדות חסרים: ${parseIssues.joinToString(", ")}"
        }

        return LocationWeather(
            location = LocationId.JERUSALEM,
            temperatureC = temp,
            feelsLikeC = feelsLike,
            humidityPercent = humidity,
            windSpeedKmh = windSpeed,
            windDescriptionHebrew = windDesc,
            rainChancePercent = rainChance,
            rainRateMm = rainRate,
            condition = condition,
            conditionHebrew = conditionToHebrew(condition, isDay),
            isDay = isDay,
            observedAtLabel = stripHtml(cur.date1).ifBlank { cur.time },
            sourceClothingNote = sourceCloth,
            sourceClothingImageUrl = sourceClothImg,
            sourceWeatherIconUrl = sourceWeatherIcon,
            feelsLikeLabel = feelsLikeLabel,
            forecastSummaryHebrew = forecastSummary,
            alerts = alerts,
            parseStatus = parseStatus,
            hourly = hourly,
            daily = daily
        )
    }

    /**
     * Parses a saved HTML snapshot of a 02ws weather card using Jsoup CSS selectors.
     * Useful for testing HTML extraction and supporting HTML fallback snapshots.
     */
    fun parseHtmlSnapshot(html: String): LocationWeather {
        val doc = Jsoup.parse(html)
        val tempText = doc.selectFirst(YerushamayimSelectors.TEMPERATURE)?.text().orEmpty()
        val temp = Regex("""-?\d+(\.\d+)?""").find(tempText)?.value?.toDoubleOrNull() ?: 14.0

        val feelsText = doc.selectFirst(YerushamayimSelectors.FEELS_LIKE)?.text().orEmpty()
        val feelsLike = Regex("""-?\d+(\.\d+)?""").find(feelsText)?.value?.toDoubleOrNull() ?: temp

        val humText = doc.selectFirst(YerushamayimSelectors.HUMIDITY)?.text().orEmpty()
        val humidity = Regex("""\d+""").find(humText)?.value?.toIntOrNull() ?: 65

        val windText = doc.selectFirst(YerushamayimSelectors.WIND_SPEED)?.text().orEmpty()
        val windSpeed = Regex("""\d+""").find(windText)?.value?.toIntOrNull() ?: 15

        val windDesc = doc.selectFirst(YerushamayimSelectors.WIND_DESCRIPTION_ATTR)?.attr("title")?.trim()
            ?.ifBlank { null }
            ?: doc.selectFirst(YerushamayimSelectors.WIND_DESCRIPTION_TEXT)?.text()?.trim()?.ifBlank { null }
            ?: defaultWindDescription(windSpeed)

        val rainText = doc.selectFirst(YerushamayimSelectors.RAIN_CHANCE)?.text().orEmpty()
        val rainChance = Regex("""\d+""").find(rainText)?.value?.toIntOrNull() ?: 0

        val clothNote = doc.selectFirst(YerushamayimSelectors.CLOTHING_NOTE)?.text()?.trim()?.ifBlank { null }
        val observedAt = doc.selectFirst(YerushamayimSelectors.OBSERVED_AT)?.text()?.trim()?.ifBlank { "עכשיו" } ?: "עכשיו"

        val condition = mapCondition(
            rainChance = rainChance,
            rainRate = 0.0,
            windSpeed = windSpeed,
            cloudiness = 4,
            iconHint = ""
        )

        return LocationWeather(
            location = LocationId.JERUSALEM,
            temperatureC = temp,
            feelsLikeC = feelsLike,
            humidityPercent = humidity,
            windSpeedKmh = windSpeed,
            windDescriptionHebrew = windDesc,
            rainChancePercent = rainChance,
            rainRateMm = 0.0,
            condition = condition,
            conditionHebrew = conditionToHebrew(condition, isDay = true),
            isDay = true,
            observedAtLabel = observedAt,
            sourceClothingNote = clothNote,
            hourly = emptyList(),
            daily = emptyList()
        )
    }

    internal fun stripHtml(raw: String): String {
        if (!raw.contains('<') && !raw.contains('&')) return raw.trim()
        return Jsoup.parse(raw).text().trim()
    }

    private fun decodeUrlSafe(raw: String): String {
        if (raw.isBlank()) return ""
        return runCatching { URLDecoder.decode(raw, "UTF-8").trim() }.getOrDefault(raw.trim())
    }

    private fun resolveAssetUrl(path: String?): String? {
        val trimmed = path?.trim()?.ifBlank { null } ?: return null
        return if (trimmed.startsWith("http")) trimmed else "${YerushamayimSelectors.BASE_URL}${trimmed.removePrefix("/")}"
    }

    private fun mapCondition(
        rainChance: Int,
        rainRate: Double,
        windSpeed: Int,
        cloudiness: Int,
        iconHint: String
    ): WeatherCondition {
        val hint = iconHint.lowercase()
        return when {
            rainRate > 2.0 || hint.contains("storm") || hint.contains("thunder") -> WeatherCondition.STORM
            rainRate > 0.0 || rainChance >= 45 || hint.contains("rain") -> WeatherCondition.RAIN
            windSpeed >= 30 -> WeatherCondition.COLD_WIND
            cloudiness >= 7 || hint.contains("overcast") -> WeatherCondition.CLOUDY
            cloudiness >= 4 || hint.contains("partly") || hint.contains("mostly") -> WeatherCondition.PARTLY_CLOUDY
            else -> WeatherCondition.CLEAR
        }
    }

    private fun conditionToHebrew(condition: WeatherCondition, isDay: Boolean): String = when (condition) {
        WeatherCondition.CLEAR -> if (isDay) "בהיר וצלול" else "לילה בהיר"
        WeatherCondition.PARTLY_CLOUDY -> "מעונן חלקית"
        WeatherCondition.CLOUDY -> "מעונן"
        WeatherCondition.RAIN -> "גשום"
        WeatherCondition.STORM -> "סוער וגשום"
        WeatherCondition.COLD_WIND -> "רוחות קרירות"
    }

    private fun defaultWindDescription(windSpeed: Int): String = when {
        windSpeed >= 35 -> "רוח חזקה"
        windSpeed >= 18 -> "רוח בינונית"
        else -> "רוח קלה"
    }

    companion object {
        const val LIVE_JSON_URL = "https://www.02ws.co.il/02wsjson.txt"
        const val BROWSER_USER_AGENT =
            "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/131.0.0.0 Safari/537.36"

        val DefaultJson = Json {
            ignoreUnknownKeys = true
            isLenient = true
            coerceInputValues = true
        }
    }
}

@Serializable
data class ZeroTwoWsRoot(
    val jws: JwsPayload
)

@Serializable
data class JwsPayload(
    val current: JwsCurrent,
    val feelslike: JwsFeelsLike? = null,
    val windstatus: JwsWindStatus? = null,
    @SerialName("Messages") val messages: JwsMessages? = null,
    val forecastHours: List<JwsForecastHour> = emptyList(),
    val forecastDays: List<JwsForecastDay> = emptyList()
)

@Serializable
data class JwsMessages(
    val alerts: List<JwsAlert> = emptyList()
)

@Serializable
data class JwsAlert(
    val title1: String = "",
    val desc1: String = ""
)

@Serializable
data class JwsCurrent(
    val date1: String = "",
    val time: String = "",
    val temp: String = "",
    val temp2: String = "",
    val hum: String = "",
    val windspd: String = "",
    val windchill: String = "",
    val rainrate: String = "0",
    val rainchance: String = "0",
    val cloudiness: String = "3",
    val islight: String = "1"
)

@Serializable
data class JwsFeelsLike(
    val state: String = "",
    val value: String = ""
)

@Serializable
data class JwsWindStatus(
    val lang1: String = ""
)

@Serializable
data class JwsForecastHour(
    val time: String = "",
    val wind: String = "0",
    val icon: String = "",
    val temp: String = "",
    val rain: String = "0",
    val cloth: String = "",
    @SerialName("cloth_title1") val clothTitle1: String = ""
)

@Serializable
data class JwsForecastDay(
    @SerialName("day_name0") val dayName0: String = "",
    @SerialName("day_name1") val dayName1: String = "",
    val date: String = "",
    @SerialName("TempLow") val tempLow: String = "",
    @SerialName("TempHigh") val tempHigh: String = "",
    val windDaySpd: String = "0",
    val icon: String = "",
    val rainFrom: String = "0",
    val rainTo: String = "0",
    val lang1: String = "",
    @SerialName("TempHighCloth") val tempHighCloth: String = "",
    @SerialName("TempHighClothTitle1") val tempHighClothTitle1: String = "",
    @SerialName("TempNightClothTitle1") val tempNightClothTitle1: String = ""
)
