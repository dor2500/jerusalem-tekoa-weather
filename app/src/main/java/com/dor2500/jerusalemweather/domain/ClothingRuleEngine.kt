package com.dor2500.jerusalemweather.domain

import com.dor2500.jerusalemweather.data.model.ClothingAdvice
import com.dor2500.jerusalemweather.data.model.ClothingIconType
import com.dor2500.jerusalemweather.data.model.ClothingLayer
import com.dor2500.jerusalemweather.data.model.LocationId
import com.dor2500.jerusalemweather.data.model.LocationWeather
import kotlin.math.roundToInt

/**
 * Generates factual Hebrew clothing recommendations.
 * For Jerusalem, verbatim 02ws.co.il clothing text is preserved as the primary headline.
 * For Tekoa, factual Open-Meteo temperature/wind/rain thresholds are used.
 */
object ClothingRuleEngine {

    fun recommend(weather: LocationWeather): ClothingAdvice {
        val effectiveTemp = minOf(weather.temperatureC, weather.feelsLikeC)
        val isRainy = weather.rainChancePercent >= 45 || weather.rainRateMm > 0.0
        val isWindy = weather.windSpeedKmh >= 22

        val todayMin = weather.daily.firstOrNull()?.minTempC ?: (weather.temperatureC - 4.0)
        val todayMax = weather.daily.firstOrNull()?.maxTempC ?: weather.temperatureC
        val eveningDrop = (todayMax - todayMin) >= 6.5 || (weather.temperatureC >= 16.0 && todayMin <= 11.0)

        val layers = mutableListOf<ClothingLayer>()
        val derivedHeadline: String
        val derivedSubtext: String

        when {
            effectiveTemp >= 28.0 -> {
                derivedHeadline = "ביגוד קצר וקל"
                derivedSubtext = "טמפרטורה מורגשת ${weather.feelsLikeC.roundToInt()}°."
                layers += ClothingLayer(ClothingIconType.T_SHIRT, "חולצה קצרה")
                layers += ClothingLayer(ClothingIconType.SUNGLASSES, "משקפי שמש")
            }
            effectiveTemp >= 22.0 -> {
                derivedHeadline = "חולצה קצרה, שכבה דקה לערב"
                derivedSubtext = "טמפרטורה מורגשת ${weather.feelsLikeC.roundToInt()}°."
                layers += ClothingLayer(ClothingIconType.T_SHIRT, "חולצה קצרה")
                if (eveningDrop) {
                    layers += ClothingLayer(ClothingIconType.LONG_SLEEVE, "שכבה דקה לערב")
                }
            }
            effectiveTemp >= 16.0 -> {
                derivedHeadline = "חולצה ארוכה ושכבה קלה"
                derivedSubtext = "טמפרטורה מורגשת ${weather.feelsLikeC.roundToInt()}°."
                layers += ClothingLayer(ClothingIconType.LONG_SLEEVE, "חולצה ארוכה")
                layers += ClothingLayer(ClothingIconType.HOODIE, "סווטשירט")
            }
            effectiveTemp >= 11.0 -> {
                derivedHeadline = "מעיל קל ושכבה ארוכה מתחת"
                derivedSubtext = "טמפרטורה מורגשת ${weather.feelsLikeC.roundToInt()}°."
                layers += ClothingLayer(ClothingIconType.LONG_SLEEVE, "חולצה ארוכה")
                layers += ClothingLayer(ClothingIconType.COAT, "מעיל קל / ז׳קט")
            }
            effectiveTemp >= 6.0 -> {
                derivedHeadline = "מעיל חורף, שתי שכבות מתחת"
                derivedSubtext = "טמפרטורה מורגשת ${weather.feelsLikeC.roundToInt()}°."
                layers += ClothingLayer(ClothingIconType.HOODIE, "סוודר / פליז")
                layers += ClothingLayer(ClothingIconType.HEAVY_COAT, "מעיל חורף")
            }
            else -> {
                derivedHeadline = "מעיל כבד, 3 שכבות, צעיף וכובע"
                derivedSubtext = "טמפרטורה מורגשת ${weather.feelsLikeC.roundToInt()}°."
                layers += ClothingLayer(ClothingIconType.HOODIE, "שכבה תרמית וסוודר")
                layers += ClothingLayer(ClothingIconType.HEAVY_COAT, "מעיל חורף כבד")
                layers += ClothingLayer(ClothingIconType.SCARF_BEANIE, "צעיף וכובע")
            }
        }

        val rainNote = if (isRainy) {
            if (layers.none { it.icon == ClothingIconType.RAIN_COAT }) {
                layers += ClothingLayer(ClothingIconType.RAIN_COAT, "מעיל גשם")
            }
            if (!isWindy) {
                layers += ClothingLayer(ClothingIconType.UMBRELLA, "מטרייה")
                "סיכוי למשקעים: ${weather.rainChancePercent}%."
            } else {
                "גשם (${weather.rainChancePercent}%) ורוח ${weather.windSpeedKmh} קמ״ש."
            }
        } else null

        val windNote = if (isWindy) {
            "רוח: ${weather.windSpeedKmh} קמ״ש."
        } else null

        val eveningNote = if (eveningDrop && effectiveTemp >= 14.0) {
            "מינימום צפוי: ${todayMin.roundToInt()}°."
        } else null

        val finalHeadline = if (weather.location == LocationId.JERUSALEM && !weather.sourceClothingNote.isNullOrBlank()) {
            weather.sourceClothingNote
        } else {
            derivedHeadline
        }

        val finalSubtext = if (weather.location == LocationId.JERUSALEM && !weather.forecastSummaryHebrew.isNullOrBlank()) {
            weather.forecastSummaryHebrew
        } else {
            derivedSubtext
        }

        return ClothingAdvice(
            headline = finalHeadline,
            subtext = finalSubtext,
            layers = layers.distinctBy { it.icon },
            windNote = windNote,
            rainNote = rainNote,
            eveningNote = eveningNote
        )
    }
}
