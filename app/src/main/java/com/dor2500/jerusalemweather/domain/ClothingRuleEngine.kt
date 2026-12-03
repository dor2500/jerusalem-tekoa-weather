package com.dor2500.jerusalemweather.domain

import com.dor2500.jerusalemweather.data.model.ClothingAdvice
import com.dor2500.jerusalemweather.data.model.ClothingIconType
import com.dor2500.jerusalemweather.data.model.ClothingLayer
import com.dor2500.jerusalemweather.data.model.LocationId
import com.dor2500.jerusalemweather.data.model.LocationWeather

/**
 * Generates witty, practical Hebrew clothing recommendations tailored for
 * Jerusalem and Tekoa's mountain climate (wind chill, rapid evening drops, and rain).
 */
object ClothingRuleEngine {

    fun recommend(weather: LocationWeather): ClothingAdvice {
        val effectiveTemp = minOf(weather.temperatureC, weather.feelsLikeC)
        val isRainy = weather.rainChancePercent >= 45 || weather.rainRateMm > 0.0
        val isWindy = weather.windSpeedKmh >= 22
        val placeTag = if (weather.location == LocationId.JERUSALEM) "ירושלים" else "תקוע"

        val todayMin = weather.daily.firstOrNull()?.minTempC ?: (weather.temperatureC - 4.0)
        val todayMax = weather.daily.firstOrNull()?.maxTempC ?: weather.temperatureC
        val eveningDrop = (todayMax - todayMin) >= 6.5 || (weather.temperatureC >= 16.0 && todayMin <= 11.0)

        val layers = mutableListOf<ClothingLayer>()
        val headline: String
        val subtext: String

        when {
            effectiveTemp >= 28.0 -> {
                headline = "חם אש — קצר, מאוורר ובלי התחכמויות"
                subtext = "ב$placeTag השמש עובדת שעות נוספות. קחו מים ומשקפי שמש."
                layers += ClothingLayer(ClothingIconType.T_SHIRT, "חולצה קצרה קלילה")
                layers += ClothingLayer(ClothingIconType.SUNGLASSES, "משקפי שמש וכובע")
            }
            effectiveTemp >= 22.0 -> {
                headline = "נעים פלוס — קצר תופס, אבל אל תתלהבו"
                subtext = "ביום כיף בחולצה קצרה, בערב $placeTag יודעת להפתיע עם משב קריר."
                layers += ClothingLayer(ClothingIconType.T_SHIRT, "חולצה קצרה")
                if (eveningDrop) {
                    layers += ClothingLayer(ClothingIconType.LONG_SLEEVE, "שכבה דקה לערב")
                }
            }
            effectiveTemp >= 16.0 -> {
                headline = "מזג אוויר של שיטת הבצל"
                subtext = "בשמש מרגיש אביב, בצל מרגיש סתיו. שילוב של ארוך דק וסווטשירט יסגור את הפינה."
                layers += ClothingLayer(ClothingIconType.LONG_SLEEVE, "חולצה ארוכה דקה")
                layers += ClothingLayer(ClothingIconType.HOODIE, "קפוצ׳ון / סווטשירט")
            }
            effectiveTemp >= 11.0 -> {
                headline = "קריר בהרים — סוודר או ז׳קט חובה"
                subtext = "ב$placeTag ה${weather.feelsLikeC.toInt()}° מרגישים רציניים יותר בצל וברוח."
                layers += ClothingLayer(ClothingIconType.LONG_SLEEVE, "שכבת בסיס ארוכה")
                layers += ClothingLayer(ClothingIconType.COAT, "ז׳קט או מעיל קל")
            }
            effectiveTemp >= 6.0 -> {
                headline = "קר מאוד! מעיל חם ושתי שכבות מתחת"
                subtext = "לא לצאת ב״רק קפוצ׳ון״ — הרוח של $placeTag תנצח אתכם תוך 4 דקות."
                layers += ClothingLayer(ClothingIconType.HOODIE, "סוודר / פליז חם")
                layers += ClothingLayer(ClothingIconType.HEAVY_COAT, "מעיל חורף טוב")
            }
            else -> {
                headline = "קפוא בחוץ! מצב ארקטי בהרים"
                subtext = "שלוש שכבות, מעיל כבד, צעיף וכובע צמר. הבוילר בבית מחכה לכם."
                layers += ClothingLayer(ClothingIconType.HOODIE, "שכבה תרמית + סוודר")
                layers += ClothingLayer(ClothingIconType.HEAVY_COAT, "מעיל חורף כבד")
                layers += ClothingLayer(ClothingIconType.SCARF_BEANIE, "כובע צמר וצעיף")
            }
        }

        val rainNote = if (isRainy) {
            if (layers.none { it.icon == ClothingIconType.RAIN_COAT }) {
                layers += ClothingLayer(ClothingIconType.RAIN_COAT, "מעיל גשם אטום")
            }
            if (!isWindy) {
                layers += ClothingLayer(ClothingIconType.UMBRELLA, "מטרייה")
                "סיכוי לגשם (${weather.rainChancePercent}%) — אל תשכחו מטרייה."
            } else {
                "גשם + רוח חזקה (${weather.windSpeedKmh} קמ״ש) — עדיף מעיל גשם עם כובע, מטרייה תתהפך."
            }
        } else null

        val windNote = if (isWindy) {
            "רוח של ${weather.windSpeedKmh} קמ״ש — סגרו רוכסן עד למעלה."
        } else null

        val eveningNote = if (eveningDrop && effectiveTemp >= 14.0) {
            "צניחת טמפרטורה בערב (עד ${todayMin.toInt()}°) — קחו שכבה חמה לדרך חזור."
        } else null

        return ClothingAdvice(
            headline = headline,
            subtext = subtext,
            layers = layers.distinctBy { it.icon },
            windNote = windNote,
            rainNote = rainNote,
            eveningNote = eveningNote
        )
    }
}
