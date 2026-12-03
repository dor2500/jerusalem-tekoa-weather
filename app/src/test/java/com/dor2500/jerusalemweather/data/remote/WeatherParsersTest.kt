package com.dor2500.jerusalemweather.data.remote

import com.dor2500.jerusalemweather.data.model.LocationId
import com.dor2500.jerusalemweather.data.model.WeatherCondition
import io.ktor.client.HttpClient
import io.ktor.client.engine.okhttp.OkHttp
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class WeatherParsersTest {

    private val scraper = ZeroTwoWsScraper(HttpClient(OkHttp))
    private val openMeteo = OpenMeteoClient(HttpClient(OkHttp))

    @Test
    fun `parseHtmlSnapshot extracts temperature, wind, humidity and clothing from saved HTML`() {
        val sampleHtml = """
            <!doctype html>
            <html lang="he">
            <body>
              <div id="tempdivvalue">10.4°C</div>
              <div id="feelslikevalue">7.9°</div>
              <div id="humvalue">91%</div>
              <div id="windvalue">28 קמ"ש</div>
              <div id="windstatus"><div class="wind_icon" title="רוח ערה בהרים">רוח ערה</div></div>
              <div id="rainchance">65%</div>
              <div class="cloth_title">מעיל גשם, שתי שכבות מתחת</div>
              <div id="updated_time">ה׳ 14:10</div>
            </body>
            </html>
        """.trimIndent()

        val result = scraper.parseHtmlSnapshot(sampleHtml)

        assertEquals(LocationId.JERUSALEM, result.location)
        assertEquals(10.4, result.temperatureC, 0.01)
        assertEquals(7.9, result.feelsLikeC, 0.01)
        assertEquals(91, result.humidityPercent)
        assertEquals(28, result.windSpeedKmh)
        assertEquals("רוח ערה בהרים", result.windDescriptionHebrew)
        assertEquals(65, result.rainChancePercent)
        assertEquals(WeatherCondition.RAIN, result.condition)
        assertEquals("מעיל גשם, שתי שכבות מתחת", result.sourceClothingNote)
        assertEquals("ה׳ 14:10", result.observedAtLabel)
    }

    @Test
    fun `parseJsonPayload strips HTML fragments from windstatus and parses forecast`() {
        val sampleJson = """
            {
              "jws": {
                "current": {
                  "date1": " ה  14:08  3/12/26",
                  "time": "14:08:16",
                  "temp": "9.6",
                  "temp2": "10.9",
                  "hum": "96",
                  "windspd": "18",
                  "windchill": "8.7",
                  "rainrate": "0",
                  "rainchance": "60",
                  "cloudiness": "8",
                  "islight": "1"
                },
                "feelslike": { "state": "windchill", "value": "9.1" },
                "windstatus": {
                  "lang1": "<a href='javascript:void()' class='info'><div title='רוח קלה' class='wind_icon light_wind '></div><span class='info'>רוח קלה</span></a>"
                },
                "forecastHours": [
                  { "time": "15", "wind": "40", "icon": "n4_rain2.svg", "temp": "11", "rain": "60", "cloth_title1": "מעיל, שתי שכבות מתחת" }
                ],
                "forecastDays": [
                  {
                    "day_name0": "Fri",
                    "day_name1": " ו ",
                    "date": "04/12",
                    "TempLow": "9",
                    "TempHigh": "11",
                    "windDaySpd": "40",
                    "icon": "n4_sun_rain.svg",
                    "rainFrom": "15",
                    "rainTo": "30",
                    "lang1": "<b>הפוגה בבוקר</b>, ערב גשום",
                    "TempHighClothTitle1": "מעיל גשם"
                  }
                ]
              }
            }
        """.trimIndent()

        val result = scraper.parseJsonPayload(sampleJson)

        assertEquals(10.9, result.temperatureC, 0.01)
        assertEquals(9.1, result.feelsLikeC, 0.01)
        assertEquals("רוח קלה", result.windDescriptionHebrew)
        assertEquals(1, result.hourly.size)
        assertEquals("15:00", result.hourly.first().hourLabel)
        assertEquals(1, result.daily.size)
        assertEquals("הפוגה בבוקר, ערב גשום", result.daily.first().summaryHebrew)
        assertTrue(result.sourceClothingNote?.contains("מעיל") == true)
    }

    @Test
    fun `openMeteo parseResponse maps Tekoa current and hourly data`() {
        val sampleOpenMeteo = """
            {
              "current": {
                "time": "2026-12-03T14:00",
                "temperature_2m": 12.4,
                "relative_humidity_2m": 80,
                "apparent_temperature": 7.4,
                "precipitation": 0.0,
                "weather_code": 2,
                "wind_speed_10m": 32.0,
                "is_day": 1
              },
              "hourly": {
                "time": ["2026-12-03T14:00", "2026-12-03T15:00"],
                "temperature_2m": [12.4, 11.9],
                "precipitation_probability": [10, 20],
                "weather_code": [2, 3]
              },
              "daily": {
                "time": ["2026-12-03"],
                "temperature_2m_max": [12.5],
                "temperature_2m_min": [10.4],
                "precipitation_probability_max": [20]
              }
            }
        """.trimIndent()

        val result = openMeteo.parseResponse(sampleOpenMeteo)

        assertEquals(LocationId.TEKOA, result.location)
        assertEquals(12.4, result.temperatureC, 0.01)
        assertEquals(7.4, result.feelsLikeC, 0.01)
        assertEquals(32, result.windSpeedKmh)
        assertEquals(WeatherCondition.COLD_WIND, result.condition)
        assertEquals(2, result.hourly.size)
        assertEquals(1, result.daily.size)
    }
}
