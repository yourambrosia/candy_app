/**
 * HealthConnectManager.kt
 * 
 * Helper for interacting with Android Health Connect.
 * Allows importing steps history from other apps (Samsung Health, Google Fit, Garmin, etc.)
 * and synchronizing daily steps.
 */
package com.hello.candy.data

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.health.connect.client.HealthConnectClient
import androidx.health.connect.client.PermissionController
import androidx.health.connect.client.permission.HealthPermission
import androidx.health.connect.client.records.StepsRecord
import androidx.health.connect.client.request.AggregateRequest
import androidx.health.connect.client.time.TimeRangeFilter
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter

enum class HealthConnectAvailability {
    AVAILABLE,
    NOT_INSTALLED,
    UPDATE_REQUIRED,
    NOT_SUPPORTED
}

data class HealthConnectSyncResult(
    val success: Boolean,
    val daysImported: Int = 0,
    val message: String = ""
)

class HealthConnectManager(private val context: Context) {

    private val client: HealthConnectClient? by lazy {
        if (isAvailable()) {
            runCatching { HealthConnectClient.getOrCreate(context) }.getOrNull()
        } else {
            null
        }
    }

    val requiredPermissions = setOf(
        HealthPermission.getReadPermission(StepsRecord::class),
        HealthPermission.getWritePermission(StepsRecord::class)
    )

    fun getAvailability(): HealthConnectAvailability {
        val status = HealthConnectClient.getSdkStatus(context)
        return when (status) {
            HealthConnectClient.SDK_AVAILABLE -> HealthConnectAvailability.AVAILABLE
            HealthConnectClient.SDK_UNAVAILABLE_PROVIDER_UPDATE_REQUIRED -> HealthConnectAvailability.UPDATE_REQUIRED
            HealthConnectClient.SDK_UNAVAILABLE -> {
                if (android.os.Build.VERSION.SDK_INT <= android.os.Build.VERSION_CODES.TIRAMISU) {
                    HealthConnectAvailability.NOT_INSTALLED
                } else {
                    HealthConnectAvailability.NOT_SUPPORTED
                }
            }
            else -> HealthConnectAvailability.NOT_SUPPORTED
        }
    }

    fun isAvailable(): Boolean {
        return HealthConnectClient.getSdkStatus(context) == HealthConnectClient.SDK_AVAILABLE
    }

    suspend fun hasReadPermission(): Boolean {
        val c = client ?: return false
        return runCatching {
            val granted = c.permissionController.getGrantedPermissions()
            granted.contains(HealthPermission.getReadPermission(StepsRecord::class))
        }.getOrDefault(false)
    }

    suspend fun hasWritePermission(): Boolean {
        val c = client ?: return false
        return runCatching {
            val granted = c.permissionController.getGrantedPermissions()
            granted.contains(HealthPermission.getWritePermission(StepsRecord::class))
        }.getOrDefault(false)
    }

    fun createPermissionRequestContract() = PermissionController.createRequestPermissionResultContract()

    fun openHealthConnectPlayStore(context: Context) {
        val intent = Intent(Intent.ACTION_VIEW).apply {
            data = Uri.parse("https://play.google.com/store/apps/details?id=com.google.android.apps.healthdata")
            setPackage("com.android.vending")
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        runCatching {
            context.startActivity(intent)
        }.onFailure {
            val webIntent = Intent(
                Intent.ACTION_VIEW,
                Uri.parse("https://play.google.com/store/apps/details?id=com.google.android.apps.healthdata")
            ).apply { addFlags(Intent.FLAG_ACTIVITY_NEW_TASK) }
            runCatching { context.startActivity(webIntent) }
        }
    }

    fun openHealthConnectSettings(context: Context) {
        val intent = Intent(HealthConnectClient.ACTION_HEALTH_CONNECT_SETTINGS).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        runCatching {
            context.startActivity(intent)
        }
    }

    /**
     * Imports steps from Health Connect for the last [daysBack] days.
     * Merges with existing database entries (never overwrites with a lower step count).
     */
    suspend fun importStepsFromHealthConnect(
        dao: StepDao,
        daysBack: Int = 365,
        onProgress: ((currentDay: Int, totalDays: Int) -> Unit)? = null
    ): HealthConnectSyncResult {
        val c = client ?: return HealthConnectSyncResult(false, message = "Health Connect not available")
        if (!hasReadPermission()) {
            return HealthConnectSyncResult(false, message = "Permissions not granted")
        }

        val zoneId = ZoneId.systemDefault()
        val today = LocalDate.now(zoneId)
        val dateFormatter = DateTimeFormatter.ofPattern("yyyy-MM-dd")
        var importedDaysCount = 0

        val latestGoal = dao.getLatestGoal() ?: 6000

        try {
            for (i in (daysBack - 1) downTo 0) {
                val targetDate = today.minusDays(i.toLong())
                val dateStr = targetDate.format(dateFormatter)

                val startOfDay = targetDate.atStartOfDay(zoneId).toInstant()
                val endOfDay = if (i == 0) {
                    Instant.now()
                } else {
                    targetDate.plusDays(1).atStartOfDay(zoneId).toInstant()
                }

                if (startOfDay.isBefore(endOfDay)) {
                    val response = c.aggregate(
                        AggregateRequest(
                            metrics = setOf(StepsRecord.COUNT_TOTAL),
                            timeRangeFilter = TimeRangeFilter.between(startOfDay, endOfDay)
                        )
                    )

                    val hcSteps = response[StepsRecord.COUNT_TOTAL]?.toInt() ?: 0

                    if (hcSteps > 0) {
                        val existingEntry = dao.getEntryByDate(dateStr)
                        val existingSteps = existingEntry?.steps ?: 0
                        val goal = existingEntry?.goal ?: latestGoal

                        if (hcSteps > existingSteps) {
                            dao.insertOrUpdate(
                                StepEntry(
                                    date = dateStr,
                                    steps = hcSteps,
                                    goal = goal
                                )
                            )
                            importedDaysCount++
                        }
                    }
                }

                onProgress?.invoke(daysBack - i, daysBack)
            }

            return HealthConnectSyncResult(true, daysImported = importedDaysCount)
        } catch (e: Exception) {
            return HealthConnectSyncResult(false, message = e.localizedMessage ?: "Sync error")
        }
    }

    /**
     * Optional export: writes today's step count to Health Connect.
     */
    suspend fun writeTodaySteps(steps: Int): Boolean {
        val c = client ?: return false
        if (steps <= 0) return true
        if (!hasWritePermission()) return false

        return runCatching {
            val zoneId = ZoneId.systemDefault()
            val today = LocalDate.now(zoneId)
            val startOfDay = today.atStartOfDay(zoneId).toInstant()
            val now = Instant.now()
            if (startOfDay.isBefore(now)) {
                val zoneOffset = zoneId.rules.getOffset(now)
                val record = StepsRecord(
                    count = steps.toLong(),
                    startTime = startOfDay,
                    endTime = now,
                    startZoneOffset = zoneOffset,
                    endZoneOffset = zoneOffset
                )
                c.insertRecords(listOf(record))
            }
            true
        }.getOrDefault(false)
    }
}
