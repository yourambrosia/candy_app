/**
 * StepWidgetReceiver.kt
 * 
 * AppWidgetProvider receiver for the step counter home screen widget.
 */
package com.hello.candy.widget

import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver

class StepWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = StepWidget()
}
