/**
 * StepTrackerService.kt
 * 
 * A foreground service that uses the device's step counter sensor to track 
 * the user's steps in the background.
 */
package com.hello.candy.service

import android.app.*
import android.content.Context
import android.content.Intent
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.os.Build
import android.os.IBinder
import android.util.Log
import android.content.pm.ServiceInfo
import androidx.core.app.NotificationCompat
import com.hello.candy.MainActivity
import com.hello.candy.R
import com.hello.candy.data.StepDatabase
import com.hello.candy.data.StepRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class StepTrackerService : Service(), SensorEventListener {
    private lateinit var sensorManager: SensorManager
    private var stepSensor: Sensor? = null
    private lateinit var repository: StepRepository
    private val serviceScope = CoroutineScope(Dispatchers.IO + SupervisorJob())

    private val CHANNEL_ID = "step_tracker_channel"
    private val NOTIFICATION_ID = 1
    private val TAG = "StepTrackerService"

    override fun onCreate() {
        super.onCreate()
        val database = StepDatabase.getDatabase(this)
        repository = StepRepository(database.stepDao(), this)
        
        sensorManager = getSystemService(Context.SENSOR_SERVICE) as SensorManager
        stepSensor = sensorManager.getDefaultSensor(Sensor.TYPE_STEP_COUNTER)

        createNotificationChannel()
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                // API 34+ strictly requires the correct type for sensor services
                startForeground(
                    NOTIFICATION_ID,
                    createNotification(0),
                    ServiceInfo.FOREGROUND_SERVICE_TYPE_HEALTH
                )
            } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                startForeground(
                    NOTIFICATION_ID,
                    createNotification(0),
                    ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC
                )
            } else {
                startForeground(NOTIFICATION_ID, createNotification(0))
            }
        } catch (e: Exception) {
            // Most likely ACTIVITY_RECOGNITION is not granted (API 34+ health type)
            Log.e(TAG, "startForeground failed, stopping service", e)
            stopSelf()
            return
        }

        if (stepSensor == null) {
            // Device has no hardware step counter, nothing to track
            Log.w(TAG, "TYPE_STEP_COUNTER sensor is not available, stopping service")
            stopSelf()
            return
        }
        sensorManager.registerListener(this, stepSensor, SensorManager.SENSOR_DELAY_UI)


        // Start periodic notification updates
        serviceScope.launch {
            repository.getStepHistory().collect { entries ->
                val today = repository.getTodayDate()
                val todaySteps = entries.find { it.date == today }?.steps ?: 0
                updateNotification(todaySteps)
            }
        }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        return START_STICKY
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onSensorChanged(event: SensorEvent?) {
        if (event?.sensor?.type == Sensor.TYPE_STEP_COUNTER) {
            val currentSteps = event.values[0].toLong()
            val prefs = getSharedPreferences("steps_prefs", Context.MODE_PRIVATE)
            // Legacy value was stored as Float under "last_sensor_value"
            val legacy = prefs.getFloat("last_sensor_value", -1f)
            val lastSteps = prefs.getLong(
                "last_sensor_value_long",
                if (legacy >= 0f) legacy.toLong() else -1L
            )

            if (lastSteps != -1L) {
                var delta = currentSteps - lastSteps
                if (delta < 0) {
                    // Reboot or sensor reset detected: counter restarted from zero
                    delta = currentSteps
                }

                if (!repository.isPaused() && delta > 0) {
                    val count = delta.coerceAtMost(Int.MAX_VALUE.toLong()).toInt()
                    serviceScope.launch {
                        repository.addSteps(count)
                    }
                }
            }

            prefs.edit().putLong("last_sensor_value_long", currentSteps).apply()
        }
    }

    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) {}

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                getString(R.string.step_channel_name),
                NotificationManager.IMPORTANCE_LOW
            )
            val manager = getSystemService(NotificationManager::class.java)
            manager.createNotificationChannel(channel)
        }
    }

    private fun createNotification(steps: Int): Notification {
        val intent = Intent(this, MainActivity::class.java)
        val pendingIntent = PendingIntent.getActivity(
            this, 0, intent,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )

        val localized = com.hello.candy.widget.WidgetLocaleHelper.localizedContext(this)
        val title = localized.getString(R.string.step_tracker_title)
        val text = localized.getString(R.string.step_tracker_text, steps)

        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setContentTitle(title)
            .setContentText(text)
            .setSmallIcon(R.drawable.ic_launcher_foreground) // Use default icon
            .setContentIntent(pendingIntent)
            .setOngoing(true)
            .build()
    }

    private fun updateNotification(steps: Int) {
        val notification = createNotification(steps)
        val manager = getSystemService(NotificationManager::class.java)
        manager.notify(NOTIFICATION_ID, notification)
    }

    override fun onDestroy() {
        super.onDestroy()
        sensorManager.unregisterListener(this)
    }
}
