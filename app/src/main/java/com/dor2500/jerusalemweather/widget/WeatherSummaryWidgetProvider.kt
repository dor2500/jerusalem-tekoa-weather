package com.dor2500.jerusalemweather.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.Context
import android.content.Intent
import android.widget.RemoteViews
import com.dor2500.jerusalemweather.MainActivity
import com.dor2500.jerusalemweather.R
import com.dor2500.jerusalemweather.data.repository.WeatherRepository
import kotlin.math.roundToInt

/**
 * Home screen widget displaying cached Jerusalem & Tekoa temperatures and clothing headline.
 */
class WeatherSummaryWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        val repo = WeatherRepository.createDefault(context)
        val snapshot = repo.readWidgetSnapshot()

        appWidgetIds.forEach { widgetId ->
            val views = RemoteViews(context.packageName, R.layout.widget_weather_summary)
            if (snapshot != null) {
                views.setTextViewText(
                    R.id.widget_temps,
                    "ירושלים ${snapshot.jerusalemTempC.roundToInt()}°  •  תקוע ${snapshot.tekoaTempC.roundToInt()}°"
                )
                views.setTextViewText(R.id.widget_headline, snapshot.jerusalemHeadline)
            } else {
                views.setTextViewText(R.id.widget_temps, "ירושלים • תקוע")
                views.setTextViewText(R.id.widget_headline, "לחצו לפתיחת תחזית הלבוש")
            }

            val intent = Intent(context, MainActivity::class.java)
            val pendingIntent = PendingIntent.getActivity(
                context,
                0,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            views.setOnClickPendingIntent(R.id.widget_root, pendingIntent)
            appWidgetManager.updateAppWidget(widgetId, views)
        }
    }
}
