package com.example.widget

import android.appwidget.AppWidgetManager
import android.content.Context
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver

class AshitaTenkiWidgetReceiver : GlanceAppWidgetReceiver() {

    override val glanceAppWidget: GlanceAppWidget = AshitaTenkiWidget()

    override fun onEnabled(context: Context) {
        super.onEnabled(context)
        WeatherWidgetSyncWorker.schedulePeriodic(context)
        WeatherWidgetSyncWorker.triggerImmediateSync(context)
    }

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        super.onUpdate(context, appWidgetManager, appWidgetIds)
        WeatherWidgetSyncWorker.schedulePeriodic(context)
    }
}
