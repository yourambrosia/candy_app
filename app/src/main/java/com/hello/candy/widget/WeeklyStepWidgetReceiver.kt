/**
 * WeeklyStepWidgetReceiver.kt
 * 
 * AppWidgetProvider receiver for the 7-day weekly activity history widget.
 */
package com.hello.candy.widget

import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver

class WeeklyStepWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = WeeklyStepWidget()
}

