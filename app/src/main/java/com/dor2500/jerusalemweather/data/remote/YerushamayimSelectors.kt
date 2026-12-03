package com.dor2500.jerusalemweather.data.remote

/**
 * Isolated CSS selectors and endpoints for 02ws.co.il (Yerushamayim) HTML snapshot parsing
 * so DOM changes can be updated in under a minute.
 */
object YerushamayimSelectors {
    const val BASE_URL = "https://www.02ws.co.il/"
    const val LIVE_JSON_URL = "https://www.02ws.co.il/02wsjson.txt"

    const val TEMPERATURE = "#tempdivvalue, .tempvalue, [data-temp]"
    const val FEELS_LIKE = "#feelslikevalue, .feelslike"
    const val HUMIDITY = "#humvalue, .humidity"
    const val WIND_SPEED = "#windvalue, .windspeed"
    const val WIND_DESCRIPTION_ATTR = ".wind_icon[title], #windstatus[title]"
    const val WIND_DESCRIPTION_TEXT = "#windstatus, .wind_icon"
    const val RAIN_CHANCE = "#rainchance, .rainchance"
    const val CLOTHING_NOTE = ".cloth_title, #cloth_title"
    const val OBSERVED_AT = "#updated_time, .date1"
}
