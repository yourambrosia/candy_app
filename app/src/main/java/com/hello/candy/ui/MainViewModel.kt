/**
 * MainViewModel.kt
 *
 * ViewModel holding UI state, user preferences, step history, and backup logic.
 */
package com.hello.candy.ui

import android.content.Context
import android.net.Uri
import androidx.compose.runtime.State
import androidx.compose.runtime.mutableStateOf
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.hello.candy.data.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.*

data class WaveSettings(
    val freq: Float,
    val amp: Float,
    val res: Float,
    val style: IndicatorStyle
)

class MainViewModel(
    private val repository: StepRepository,
    private val database: StepDatabase,
    private val themeSettings: ThemeSettings,
    private val healthConnectManager: HealthConnectManager? = null
) : ViewModel() {
    val theme: StateFlow<AppTheme> = themeSettings.themeFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), themeSettings.getInitialTheme())

    fun setTheme(appTheme: AppTheme) {
        viewModelScope.launch { themeSettings.setTheme(appTheme) }
    }

    val dynamicColor: StateFlow<Boolean> = themeSettings.dynamicColorFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), themeSettings.getInitialDynamicColor())

    fun setDynamicColor(enabled: Boolean) {
        viewModelScope.launch { themeSettings.setDynamicColor(enabled) }
    }

    val floatingBottomBarEnabled: StateFlow<Boolean> = themeSettings.floatingBottomBarFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), themeSettings.getInitialFloatingBottomBar())

    fun setFloatingBottomBarEnabled(enabled: Boolean) {
        viewModelScope.launch { themeSettings.setFloatingBottomBarEnabled(enabled) }
    }

    val language: StateFlow<AppLanguage> = themeSettings.languageFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), themeSettings.getInitialLanguage())

    fun setLanguage(appLanguage: AppLanguage) {
        viewModelScope.launch {
            themeSettings.setLanguage(appLanguage)
            repository.triggerWidgetUpdate()
        }
    }

    val vibrationBottomBar: StateFlow<Boolean> = themeSettings.vibrationBottomBarFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), themeSettings.getInitialVibrationBottomBar())

    fun setVibrationBottomBar(enabled: Boolean) {
        viewModelScope.launch { themeSettings.setVibrationBottomBar(enabled) }
    }

    val vibrationTopBar: StateFlow<Boolean> = themeSettings.vibrationTopBarFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), themeSettings.getInitialVibrationTopBar())

    fun setVibrationTopBar(enabled: Boolean) {
        viewModelScope.launch { themeSettings.setVibrationTopBar(enabled) }
    }

    val vibrationButtons: StateFlow<Boolean> = themeSettings.vibrationButtonsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), themeSettings.getInitialVibrationButtons())

    fun setVibrationButtons(enabled: Boolean) {
        viewModelScope.launch { themeSettings.setVibrationButtons(enabled) }
    }

    fun setAllVibrationEnabled(enabled: Boolean) {
        viewModelScope.launch {
            themeSettings.setVibrationBottomBar(enabled)
            themeSettings.setVibrationTopBar(enabled)
            themeSettings.setVibrationButtons(enabled)
        }
    }

    val goalNotificationEnabled: StateFlow<Boolean> = themeSettings.goalNotificationFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), themeSettings.getInitialGoalNotification())

    fun setGoalNotificationEnabled(enabled: Boolean) {
        viewModelScope.launch { themeSettings.setGoalNotificationEnabled(enabled) }
    }

    val userHeightCm: StateFlow<Int> = themeSettings.userHeightCmFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), themeSettings.getInitialUserHeightCm())

    fun setUserHeightCm(heightCm: Int) {
        viewModelScope.launch {
            themeSettings.setUserHeightCm(heightCm)
            repository.triggerWidgetUpdate()
        }
    }

    val userWeightKg: StateFlow<Int> = themeSettings.userWeightKgFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), themeSettings.getInitialUserWeightKg())

    fun setUserWeightKg(weightKg: Int) {
        viewModelScope.launch {
            themeSettings.setUserWeightKg(weightKg)
            repository.triggerWidgetUpdate()
        }
    }

    val onboardingCompleted: StateFlow<Boolean> = themeSettings.onboardingCompletedFlow
        .stateIn(viewModelScope, SharingStarted.Eagerly, themeSettings.getInitialOnboardingCompleted())

    fun completeOnboarding(
        heightCm: Int,
        weightKg: Int,
        goal: Int,
        goalNotification: Boolean,
        floatingBar: Boolean,
        vibrationBottomBar: Boolean,
        vibrationTopBar: Boolean,
        vibrationButtons: Boolean
    ) {
        viewModelScope.launch {
            themeSettings.setUserHeightCm(heightCm)
            themeSettings.setUserWeightKg(weightKg)
            themeSettings.setGoalNotificationEnabled(goalNotification)
            themeSettings.setFloatingBottomBarEnabled(floatingBar)
            themeSettings.setVibrationBottomBar(vibrationBottomBar)
            themeSettings.setVibrationTopBar(vibrationTopBar)
            themeSettings.setVibrationButtons(vibrationButtons)
            repository.updateGoal(goal.coerceIn(500, 99999))
            themeSettings.setOnboardingCompleted(true)
            repository.triggerWidgetUpdate()
        }
    }

    fun restartOnboarding() {
        viewModelScope.launch { themeSettings.setOnboardingCompleted(false) }
    }

    private val hourlyFromDate = java.time.LocalDate.now().minusDays(8).toString()

    val hourlyByDate: StateFlow<Map<String, IntArray>> = database.stepDao().getHourlySince(hourlyFromDate)
        .map { rows ->
            rows.groupBy { it.date }.mapValues { (_, list) ->
                IntArray(24).also { arr ->
                    list.forEach { if (it.hour in 0..23) arr[it.hour] = it.steps }
                }
            }
        }
        .flowOn(Dispatchers.Default)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyMap())

    val locationPoints: StateFlow<List<LocationPoint>> = database.locationDao().getAllPoints()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val visitedPlaces: StateFlow<List<VisitedPlace>> = database.locationDao().getAllVisitedPlaces()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val isLocationEnabled: StateFlow<Boolean> = themeSettings.locationEnabledFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), false)

    fun toggleLocationEnabled() {
        viewModelScope.launch {
            val current = isLocationEnabled.value
            themeSettings.setLocationEnabled(!current)
        }
    }

    fun clearLocationHistory() {
        viewModelScope.launch {
            database.locationDao().clearPoints()
            database.locationDao().clearVisitedPlaces()
        }
    }

    fun exportDataJson(context: Context, uri: Uri, onSuccess: () -> Unit, onError: (String) -> Unit) {
        viewModelScope.launch(Dispatchers.IO) {
            try {
                val entries = repository.getStepHistory().first()
                val points = locationPoints.value
                val places = visitedPlaces.value

                val jsonObject = JSONObject().apply {
                    put("version", 1)
                    put("exportedAt", System.currentTimeMillis())

                    val entriesArray = JSONArray()
                    for (e in entries) {
                        entriesArray.put(JSONObject().apply {
                            put("date", e.date)
                            put("steps", e.steps)
                            put("goal", e.goal)
                        })
                    }
                    put("entries", entriesArray)

                    val pointsArray = JSONArray()
                    for (p in points) {
                        pointsArray.put(JSONObject().apply {
                            put("id", p.id)
                            put("latitude", p.latitude)
                            put("longitude", p.longitude)
                            put("timestamp", p.timestamp)
                        })
                    }
                    put("locationPoints", pointsArray)

                    val placesArray = JSONArray()
                    for (pl in places) {
                        placesArray.put(JSONObject().apply {
                            put("id", pl.id)
                            put("address", pl.address)
                            put("latitude", pl.latitude)
                            put("longitude", pl.longitude)
                            put("arrivalTime", pl.arrivalTime)
                            put("departureTime", pl.departureTime)
                        })
                    }
                    put("visitedPlaces", placesArray)
                }

                context.contentResolver.openOutputStream(uri)?.use { os ->
                    os.write(jsonObject.toString(2).toByteArray(Charsets.UTF_8))
                }
                withContext(Dispatchers.Main) { onSuccess() }
            } catch (e: Exception) {
                withContext(Dispatchers.Main) { onError(e.localizedMessage ?: "Export failed") }
            }
        }
    }

    fun importDataJson(context: Context, uri: Uri, onSuccess: (Int) -> Unit, onError: (String) -> Unit) {
        viewModelScope.launch(Dispatchers.IO) {
            try {
                val jsonStr = context.contentResolver.openInputStream(uri)?.use { isStream ->
                    isStream.bufferedReader(Charsets.UTF_8).readText()
                } ?: throw IllegalArgumentException("Cannot open file")

                val jsonObject = JSONObject(jsonStr)

                val importedEntries = mutableListOf<StepEntry>()
                if (jsonObject.has("entries")) {
                    val array = jsonObject.getJSONArray("entries")
                    for (i in 0 until array.length()) {
                        val obj = array.getJSONObject(i)
                        importedEntries.add(
                            StepEntry(
                                date = obj.getString("date"),
                                steps = obj.getInt("steps"),
                                goal = obj.optInt("goal", 6000)
                            )
                        )
                    }
                }

                val importedPoints = mutableListOf<LocationPoint>()
                if (jsonObject.has("locationPoints")) {
                    val array = jsonObject.getJSONArray("locationPoints")
                    for (i in 0 until array.length()) {
                        val obj = array.getJSONObject(i)
                        importedPoints.add(
                            LocationPoint(
                                id = obj.optLong("id", 0L),
                                latitude = obj.getDouble("latitude"),
                                longitude = obj.getDouble("longitude"),
                                timestamp = obj.getLong("timestamp")
                            )
                        )
                    }
                }

                if (importedEntries.isNotEmpty()) {
                    database.stepDao().insertEntries(importedEntries)
                }
                if (importedPoints.isNotEmpty()) {
                    database.locationDao().insertPoints(importedPoints)
                }

                withContext(Dispatchers.Main) {
                    onSuccess(importedEntries.size)
                }
            } catch (e: Exception) {
                withContext(Dispatchers.Main) {
                    onError(e.localizedMessage ?: "Import failed")
                }
            }
        }
    }

    fun deleteRouteByDate(dateStr: String) {
        viewModelScope.launch {
            val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
            val date = sdf.parse(dateStr) ?: return@launch
            val calendar = Calendar.getInstance().apply {
                time = date
                set(Calendar.HOUR_OF_DAY, 0)
                set(Calendar.MINUTE, 0)
                set(Calendar.SECOND, 0)
                set(Calendar.MILLISECOND, 0)
            }
            val startTimestamp = calendar.timeInMillis
            calendar.apply {
                set(Calendar.HOUR_OF_DAY, 23)
                set(Calendar.MINUTE, 59)
                set(Calendar.SECOND, 59)
                set(Calendar.MILLISECOND, 999)
            }
            val endTimestamp = calendar.timeInMillis

            database.locationDao().deletePointsInRange(startTimestamp, endTimestamp)
            database.locationDao().deleteVisitedPlacesInRange(startTimestamp, endTimestamp)
        }
    }

    private val _isPaused = mutableStateOf(repository.isPaused())
    val isPaused: State<Boolean> = _isPaused

    fun togglePause() {
        val newState = !repository.isPaused()
        repository.setPaused(newState)
        _isPaused.value = newState
    }

    val history: StateFlow<List<StepEntry>> = repository.getStepHistory()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val todayEntry: StateFlow<StepEntry?> = repository.getStepHistory()
        .map { entries -> entries.find { it.date == repository.getTodayDate() } }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    fun getAllTimeRecord(): Int = repository.getAllTimeRecord()
    fun updateAllTimeRecord(steps: Int) = repository.updateAllTimeRecord(steps)

    private val _isWalking = mutableStateOf(false)
    val isWalking: State<Boolean> = _isWalking

    private val _isForcedWalking = mutableStateOf(false)
    val isForcedWalking: State<Boolean> = _isForcedWalking

    // Wave Design Global State
    private val _waveFrequency = MutableStateFlow(themeSettings.getInitialWaveFrequency())
    val waveFrequency: StateFlow<Float> = _waveFrequency.asStateFlow()

    private val _waveAmplitude = MutableStateFlow(themeSettings.getInitialWaveAmplitude())
    val waveAmplitude: StateFlow<Float> = _waveAmplitude.asStateFlow()

    private val _ringStrokeWidth = MutableStateFlow(themeSettings.getInitialRingStrokeWidth())
    val ringStrokeWidth: StateFlow<Float> = _ringStrokeWidth.asStateFlow()

    private val _waveResolution = MutableStateFlow(0.5f)
    val waveResolution: StateFlow<Float> = _waveResolution.asStateFlow()

    private val _indicatorStyle = MutableStateFlow(themeSettings.getInitialIndicatorStyle())
    val indicatorStyle: StateFlow<IndicatorStyle> = _indicatorStyle.asStateFlow()

    private val _showDesignTool = MutableStateFlow(false)
    val showDesignTool: StateFlow<Boolean> = _showDesignTool.asStateFlow()

    // History for Undo/Redo
    private val historyList = mutableListOf<WaveSettings>()
    private var historyIndex = -1

    init {
        saveToHistory()
    }

    private fun saveToHistory() {
        val current = WaveSettings(_waveFrequency.value, _waveAmplitude.value, _waveResolution.value, _indicatorStyle.value)
        if (historyIndex >= 0 && historyList[historyIndex] == current) return

        // Remove forward history if we are in the middle
        while (historyList.size > historyIndex + 1) {
            historyList.removeAt(historyList.size - 1)
        }
        historyList.add(current)
        historyIndex = historyList.size - 1
    }

    fun onValueChangeFinished() {
        saveToHistory()
        persistRingSliders()
    }

    fun undo() {
        if (historyIndex > 0) {
            historyIndex--
            applySettings(historyList[historyIndex])
        }
    }

    fun redo() {
        if (historyIndex < historyList.size - 1) {
            historyIndex++
            applySettings(historyList[historyIndex])
        }
    }

    private fun applySettings(settings: WaveSettings) {
        _waveFrequency.value = settings.freq
        _waveAmplitude.value = settings.amp
        _waveResolution.value = settings.res
        _indicatorStyle.value = settings.style
        persistRingSliders()
        viewModelScope.launch { themeSettings.setIndicatorStyle(settings.style) }
    }

    fun updateWaveFrequency(value: Float, persist: Boolean = false) {
        val clamped = value.coerceIn(8f, 36f)
        _waveFrequency.value = clamped
        if (persist) {
            viewModelScope.launch { themeSettings.setWaveFrequency(clamped) }
        }
    }

    fun updateWaveAmplitude(value: Float, persist: Boolean = false) {
        val clamped = value.coerceIn(0f, 14f)
        _waveAmplitude.value = clamped
        if (persist) {
            viewModelScope.launch { themeSettings.setWaveAmplitude(clamped) }
        }
    }

    fun updateRingStrokeWidth(value: Float, persist: Boolean = false) {
        val clamped = value.coerceIn(4f, 14f)
        _ringStrokeWidth.value = clamped
        if (persist) {
            viewModelScope.launch { themeSettings.setRingStrokeWidth(clamped) }
        }
    }

    fun persistRingSliders() {
        val freq = _waveFrequency.value
        val amp = _waveAmplitude.value
        val stroke = _ringStrokeWidth.value
        viewModelScope.launch {
            themeSettings.setWaveFrequency(freq)
            themeSettings.setWaveAmplitude(amp)
            themeSettings.setRingStrokeWidth(stroke)
        }
    }

    fun updateWaveResolution(value: Float) { _waveResolution.value = value }

    fun updateIndicatorStyle(value: IndicatorStyle) {
        _indicatorStyle.value = value
        saveToHistory()
        viewModelScope.launch { themeSettings.setIndicatorStyle(value) }
    }

    fun applyRingPreset(amp: Float, freq: Float, stroke: Float, style: IndicatorStyle) {
        val clampedAmp = amp.coerceIn(0f, 14f)
        val clampedFreq = freq.coerceIn(8f, 36f)
        val clampedStroke = stroke.coerceIn(4f, 14f)
        _waveAmplitude.value = clampedAmp
        _waveFrequency.value = clampedFreq
        _ringStrokeWidth.value = clampedStroke
        _indicatorStyle.value = style
        saveToHistory()
        viewModelScope.launch {
            themeSettings.setWaveAmplitude(clampedAmp)
            themeSettings.setWaveFrequency(clampedFreq)
            themeSettings.setRingStrokeWidth(clampedStroke)
            themeSettings.setIndicatorStyle(style)
        }
    }

    fun resetRingDesign() {
        applyRingPreset(amp = 5f, freq = 17f, stroke = 7f, style = IndicatorStyle.FLOWER_THUMB)
    }

    fun setShowDesignTool(show: Boolean) { _showDesignTool.value = show }

    fun toggleForcedWalking() {
        val newState = !_isForcedWalking.value
        _isForcedWalking.value = newState
        _isWalking.value = newState || (System.currentTimeMillis() - repository.getLastStepTime() < 15000 && !isPaused.value)
    }

    init {
        viewModelScope.launch {
            var lastSteps = -1
            while (true) {
                val currentSteps = todayEntry.value?.steps ?: 0
                if (lastSteps != -1 && currentSteps > lastSteps) {
                    repository.updateLastStepTime()
                }
                lastSteps = currentSteps

                val lastTime = repository.getLastStepTime()
                val isActuallyWalking = (System.currentTimeMillis() - lastTime < 15000) && !isPaused.value
                _isWalking.value = isActuallyWalking || _isForcedWalking.value

                delay(2000)
            }
        }
    }

    fun updateGoal(goal: Int) {
        val clampedGoal = goal.coerceAtLeast(500)
        viewModelScope.launch { repository.updateGoal(clampedGoal) }
    }

    fun addStepsTest(steps: Int) {
        viewModelScope.launch { repository.addStepsTest(steps) }
    }

    // Health Connect
    val healthConnectAvailability: StateFlow<HealthConnectAvailability> = MutableStateFlow(
        healthConnectManager?.getAvailability() ?: HealthConnectAvailability.NOT_SUPPORTED
    ).asStateFlow()

    private val _isHealthConnectConnected = MutableStateFlow(false)
    val isHealthConnectConnected: StateFlow<Boolean> = _isHealthConnectConnected.asStateFlow()

    private val _isHealthConnectSyncing = MutableStateFlow(false)
    val isHealthConnectSyncing: StateFlow<Boolean> = _isHealthConnectSyncing.asStateFlow()

    private val _healthConnectSyncProgress = MutableStateFlow<Pair<Int, Int>?>(null)
    val healthConnectSyncProgress: StateFlow<Pair<Int, Int>?> = _healthConnectSyncProgress.asStateFlow()

    fun checkHealthConnectPermissions() {
        val manager = healthConnectManager ?: return
        viewModelScope.launch {
            _isHealthConnectConnected.value = manager.hasReadPermission()
        }
    }

    fun onHealthConnectPermissionsResult(granted: Set<String>) {
        val manager = healthConnectManager ?: return
        viewModelScope.launch {
            _isHealthConnectConnected.value = manager.hasReadPermission()
        }
    }

    fun syncFromHealthConnect(
        daysBack: Int = 365,
        onComplete: (HealthConnectSyncResult) -> Unit
    ) {
        val manager = healthConnectManager ?: run {
            onComplete(HealthConnectSyncResult(false, message = "Health Connect not available"))
            return
        }

        if (_isHealthConnectSyncing.value) return

        viewModelScope.launch(Dispatchers.IO) {
            _isHealthConnectSyncing.value = true
            _healthConnectSyncProgress.value = Pair(0, daysBack)

            val result = manager.importStepsFromHealthConnect(
                dao = database.stepDao(),
                daysBack = daysBack,
                onProgress = { current, total ->
                    _healthConnectSyncProgress.value = Pair(current, total)
                }
            )

            if (result.success) {
                // If write permission is granted, write today's steps to Health Connect
                if (manager.hasWritePermission()) {
                    val todaySteps = database.stepDao().getEntryByDate(repository.getTodayDate())?.steps ?: 0
                    if (todaySteps > 0) {
                        manager.writeTodaySteps(todaySteps)
                    }
                }

                // If today's steps or record steps changed, update widgets & fast cache
                val todayEntry = repository.getTodayEntry()
                repository.updateAllTimeRecord(todayEntry.steps)
                repository.triggerWidgetUpdate()
            }

            _isHealthConnectSyncing.value = false
            _healthConnectSyncProgress.value = null

            withContext(Dispatchers.Main) {
                onComplete(result)
            }
        }
    }

    fun openHealthConnectPlayStore(context: Context) {
        healthConnectManager?.openHealthConnectPlayStore(context)
    }

    fun openHealthConnectSettings(context: Context) {
        healthConnectManager?.openHealthConnectSettings(context)
    }

    fun getHealthConnectPermissionContract() =
        healthConnectManager?.createPermissionRequestContract()

    fun getHealthConnectRequiredPermissions() =
        healthConnectManager?.requiredPermissions ?: emptySet()
}
