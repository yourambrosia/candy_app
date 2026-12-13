/**
 * GoalNotificationHelper.kt
 *
 * Sends a once-per-day congratulatory notification when the user reaches their daily step goal,
 * respecting the toggle in Settings and Android 13+ notification permissions.
 */
package com.hello.candy.service

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import com.hello.candy.MainActivity
import com.hello.candy.R
import com.hello.candy.data.StepMetrics
import com.hello.candy.widget.WidgetLocaleHelper

object GoalNotificationHelper {
    private const val GOAL_CHANNEL_ID = "goal_reached_channel"
    private const val GOAL_NOTIFICATION_ID = 2
    private const val KEY_LAST_GOAL_NOTIFIED_DATE = "last_goal_notified_date"

    fun checkAndNotifyGoalReached(
        context: Context,
        previousSteps: Int,
        currentSteps: Int,
        goal: Int,
        todayDate: String
    ) {
        if (goal <= 0 || currentSteps < goal) return
        if (!StepMetrics.isGoalNotificationEnabled(context)) return

        val prefs = context.getSharedPreferences("steps_prefs", Context.MODE_PRIVATE)
        val lastNotifiedDate = prefs.getString(KEY_LAST_GOAL_NOTIFIED_DATE, null)
        // Only notify once per calendar day when crossing (or reaching) the daily goal
        if (lastNotifiedDate == todayDate && previousSteps >= goal) return
        if (lastNotifiedDate == todayDate) return

        // Mark today as notified right away so subsequent step events won't re-trigger
        prefs.edit().putString(KEY_LAST_GOAL_NOTIFIED_DATE, todayDate).apply()

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) {
            return
        }

        val localized = WidgetLocaleHelper.localizedContext(context)
        val manager = context.getSystemService(NotificationManager::class.java) ?: return

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                GOAL_CHANNEL_ID,
                localized.getString(R.string.goal_notification_channel_name),
                NotificationManager.IMPORTANCE_DEFAULT
            )
            manager.createNotificationChannel(channel)
        }

        val intent = Intent(context, MainActivity::class.java)
        val pendingIntent = PendingIntent.getActivity(
            context,
            GOAL_NOTIFICATION_ID,
            intent,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )

        val title = localized.getString(R.string.goal_notification_title)
        val body = localized.getString(R.string.goal_notification_body, currentSteps)

        val notification = NotificationCompat.Builder(context, GOAL_CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notification_candy)
            .setContentTitle(title)
            .setContentText(body)
            .setContentIntent(pendingIntent)
            .setAutoCancel(true)
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .build()

        manager.notify(GOAL_NOTIFICATION_ID, notification)
    }
}
