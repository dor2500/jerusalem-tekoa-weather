package com.dor2500.jerusalemweather.domain

import com.dor2500.jerusalemweather.data.model.ClothingIconType
import com.dor2500.jerusalemweather.data.model.DailyForecastItem
import com.dor2500.jerusalemweather.data.model.LocationId
import com.dor2500.jerusalemweather.data.model.LocationWeather
import com.dor2500.jerusalemweather.data.model.WeatherCondition
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ClothingRuleEngineTest {

    private fun weather(
        temp: Double,
        feelsLike: Double = temp,
        wind: Int = 10,
        rainChance: Int = 0,
        minDay: Double = temp - 3,
        maxDay: Double = temp + 2
    ) = LocationWeather(
        location = LocationId.JERUSALEM,
        temperatureC = temp,
        feelsLikeC = feelsLike,
        humidityPercent = 65,
        windSpeedKmh = wind,
        windDescriptionHebrew = "רוח",
        rainChancePercent = rainChance,
        rainRateMm = 0.0,
        condition = WeatherCondition.PARTLY_CLOUDY,
        conditionHebrew = "מעונן חלקית",
        isDay = true,
        observedAtLabel = "14:00",
        hourly = emptyList(),
        daily = listOf(
            DailyForecastItem("היום", "03/12", minDay, maxDay, rainChance, WeatherCondition.PARTLY_CLOUDY, "")
        )
    )

    @Test
    fun `freezing weather recommends heavy coat, scarf beanie and thermal layers`() {
        val advice = ClothingRuleEngine.recommend(weather(temp = 5.0, feelsLike = 2.0, wind = 28))
        val icons = advice.layers.map { it.icon }
        assertTrue(icons.contains(ClothingIconType.HEAVY_COAT))
        assertTrue(icons.contains(ClothingIconType.SCARF_BEANIE))
        assertNotNull(advice.windNote)
    }

    @Test
    fun `rainy windy weather warns against umbrella and recommends rain coat`() {
        val advice = ClothingRuleEngine.recommend(weather(temp = 11.0, wind = 32, rainChance = 70))
        val icons = advice.layers.map { it.icon }
        assertTrue(icons.contains(ClothingIconType.RAIN_COAT))
        assertTrue(advice.rainNote?.contains("70%") == true)
        assertTrue(advice.rainNote?.contains("32 קמ״ש") == true)
    }

    @Test
    fun `warm day with big evening drop adds evening layer note`() {
        val advice = ClothingRuleEngine.recommend(
            weather(temp = 23.0, minDay = 12.0, maxDay = 24.0, wind = 8, rainChance = 0)
        )
        val icons = advice.layers.map { it.icon }
        assertTrue(icons.contains(ClothingIconType.T_SHIRT))
        assertTrue(icons.contains(ClothingIconType.LONG_SLEEVE))
        assertNotNull(advice.eveningNote)
        assertNull(advice.rainNote)
    }

    @Test
    fun `heatwave recommends t-shirt and sunglasses`() {
        val advice = ClothingRuleEngine.recommend(weather(temp = 31.0))
        val icons = advice.layers.map { it.icon }
        assertTrue(icons.contains(ClothingIconType.T_SHIRT))
        assertTrue(icons.contains(ClothingIconType.SUNGLASSES))
    }
}
