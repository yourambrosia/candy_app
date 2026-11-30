/**
 * LocationTrackingService.kt
 * 
 * A foreground service tracking the user's location, applying a Kalman Filter 
 * to smooth GPS data and save visited places.
 */
package com.hello.candy.service

import android.app.*
import android.content.Context
import android.content.Intent
import android.location.Geocoder
import android.location.Location
import android.os.Build
import android.os.IBinder
import android.os.Looper
import androidx.core.app.NotificationCompat
import com.hello.candy.MainActivity
import com.hello.candy.R
import com.hello.candy.data.*
import com.google.android.gms.location.*
import kotlinx.coroutines.*
import java.util.*

class LocationTrackingService : Service() {
    private lateinit var fusedLocationClient: FusedLocationProviderClient
    private lateinit var locationCallback: LocationCallback
    private lateinit var database: StepDatabase
    private lateinit var stepRepository: StepRepository
    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    private var lastLocation: Location? = null
    private var stayStartTime: Long = 0
    private var stayLocation: Location? = null
    private val STAY_RADIUS_METERS = 20f
    private val STAY_DURATION_MILLIS = 7 * 60 * 1000L // 7 minutes
    private val MIN_ACCURACY_METERS = 40f
    private val kalmanFilter = LocationKalmanFilter()

    override fun onCreate() {
        super.onCreate()
        fusedLocationClient = LocationServices.getFusedLocationProviderClient(this)
        database = StepDatabase.getDatabase(this)
        stepRepository = StepRepository(database.stepDao(), this)
        createNotificationChannel()
        startForeground(NOTIFICATION_ID, createNotification(getString(R.string.tracking_location)))

        locationCallback = object : LocationCallback() {
            override fun onLocationResult(locationResult: LocationResult) {
                locationResult.lastLocation?.let { location ->
                    processLocation(location)
                }
            }
        }
        startLocationUpdates()
    }

    private fun startLocationUpdates() {
        // Use Google's built-in displacement filter (setMinUpdateDistanceMeters)
        // This only requests updates when the user actually moves at least 2 meters.
        val locationRequest = LocationRequest.Builder(Priority.PRIORITY_HIGH_ACCURACY, 5000)
            .setMinUpdateIntervalMillis(2000)
            .setMinUpdateDistanceMeters(2.0f)
            .build()

        try {
            fusedLocationClient.requestLocationUpdates(
                locationRequest,
                locationCallback,
                Looper.getMainLooper()
            )
        } catch (e: SecurityException) {
            stopSelf()
        }
    }

    private fun processLocation(location: Location) {
        // Filter out GPS drift when stationary (phone is lying still or user is sitting)
        // If no steps were registered in the last 2 minutes, discard the location update
        val lastStepTime = stepRepository.getLastStepTime()
        val timeSinceLastStep = System.currentTimeMillis() - lastStepTime
        if (timeSinceLastStep > 120000L) {
            return
        }

        // Filter out inaccurate points (prevent GPS jumping inside buildings)
        if (location.accuracy > MIN_ACCURACY_METERS) {
            return
        }

        // Velocity filter: check if the speed is physically possible for a human (max 6.0 m/s = 21.6 km/h)
        val lastLoc = lastLocation
        if (lastLoc != null) {
            val dist = location.distanceTo(lastLoc)
            val timeDiffSec = (location.time - lastLoc.time) / 1000.0
            if (timeDiffSec > 0) {
                val speed = dist / timeDiffSec
                if (speed > 6.0) { // Discard jumps greater than 21.6 km/h
                    return
                }
            }
        }
        lastLocation = location

        // Apply Kalman Filter to smooth out jittering and jumps
        val (smoothedLat, smoothedLng) = kalmanFilter.filter(
            location.latitude,
            location.longitude,
            location.accuracy,
            location.time
        )

        serviceScope.launch {
            database.locationDao().insertPoint(
                LocationPoint(latitude = smoothedLat, longitude = smoothedLng)
            )

            val smoothedLocation = Location(location).apply {
                latitude = smoothedLat
                longitude = smoothedLng
            }
            checkStayDetection(smoothedLocation)
        }
    }

    private suspend fun checkStayDetection(currentLocation: Location) {
        if (stayLocation == null) {
            stayLocation = currentLocation
            stayStartTime = System.currentTimeMillis()
            return
        }

        val distance = currentLocation.distanceTo(stayLocation!!)
        if (distance > STAY_RADIUS_METERS) {
            val duration = System.currentTimeMillis() - stayStartTime
            if (duration >= STAY_DURATION_MILLIS) {
                saveVisitedPlace(stayLocation!!, stayStartTime, System.currentTimeMillis())
            }
            stayLocation = currentLocation
            stayStartTime = System.currentTimeMillis()
        }
    }

    private suspend fun saveVisitedPlace(location: Location, arrival: Long, departure: Long) {
        val address = try {
            val geocoder = Geocoder(this, Locale.getDefault())
            val addresses = geocoder.getFromLocation(location.latitude, location.longitude, 1)
            if (!addresses.isNullOrEmpty()) {
                val addr = addresses[0]
                "${addr.thoroughfare ?: getString(R.string.unknown_street)}, ${addr.locality ?: getString(R.string.unknown_city)}"
            } else getString(R.string.unknown_location)
        } catch (e: Exception) {
            getString(R.string.unknown_location)
        }

        database.locationDao().insertVisitedPlace(
            VisitedPlace(
                address = address,
                arrivalTime = arrival,
                departureTime = departure,
                latitude = location.latitude,
                longitude = location.longitude
            )
        )
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                getString(R.string.location_channel_name),
                NotificationManager.IMPORTANCE_LOW
            )
            val manager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            manager.createNotificationChannel(channel)
        }
    }

    private fun createNotification(content: String): Notification {
        val intent = Intent(this, MainActivity::class.java)
        val pendingIntent = PendingIntent.getActivity(
            this, 0, intent, PendingIntent.FLAG_IMMUTABLE
        )

        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setContentTitle(getString(R.string.route_tracking_title, getString(R.string.app_name)))
            .setContentText(content)
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setContentIntent(pendingIntent)
            .setOngoing(true)
            .build()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onDestroy() {
        super.onDestroy()
        fusedLocationClient.removeLocationUpdates(locationCallback)
        serviceScope.cancel()
    }

    companion object {
        private const val NOTIFICATION_ID = 101
        private const val CHANNEL_ID = "location_tracking_channel"
    }
}

class LocationKalmanFilter(private val minAccuracy: Float = 1f) {
    private var timestamp: Long = 0
    private var latitude: Double = 0.0
    private var longitude: Double = 0.0
    private var variance: Float = -1f // -1 indicates uninitialized state

    fun filter(lat: Double, lng: Double, accuracy: Float, timeStampMs: Long): Pair<Double, Double> {
        var acc = accuracy
        if (acc < minAccuracy) acc = minAccuracy

        if (variance < 0) {
            timestamp = timeStampMs
            latitude = lat
            longitude = lng
            variance = acc * acc
        } else {
            val duration = timeStampMs - timestamp
            if (duration > 0) {
                variance += duration * 0.00008f // Process noise (Q)
                timestamp = timeStampMs
            }

            // Kalman Gain (K)
            val k = variance / (variance + acc * acc)
            latitude += k * (lat - latitude)
            longitude += k * (lng - longitude)
            variance *= (1f - k)
        }
        return Pair(latitude, longitude)
    }
}