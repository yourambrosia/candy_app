/**
 * CircularStepWidgetReceiver.kt
 * 
 * AppWidgetProvider receiver for the circular progress activity ring widget.
 */
package com.hello.candy.widget

import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver

class CircularStepWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = CircularStepWidget()
}

