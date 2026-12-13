/**
 * ThemeSettings.kt
 * 
 * Data store helper for managing app theme settings (e.g., dynamic color, dark mode).
 */
package com.hello.candy.data

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.hello.candy.ui.IndicatorStyle
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore by preferencesDataStore(name = "settings")

enum class AppTheme { LIGHT, DARK, SYSTEM }
enum class AppLanguage { ENGLISH, RUSSIAN, SYSTEM }

class ThemeSettings(private val context: Context) {
    private val prefs = context.getSharedPreferences("settings_fast", Context.MODE_PRIVATE)

    companion object {
        val THEME_KEY = stringPreferencesKey("app_theme")
        val DYNAMIC_COLOR_KEY = androidx.datastore.preferences.core.booleanPreferencesKey("dynamic_color_enabled")
        val LANGUAGE_KEY = stringPreferencesKey("app_language")
        val LOCATION_ENABLED_KEY = androidx.datastore.preferences.core.booleanPreferencesKey("location_enabled")
        val FLOATING_BOTTOM_BAR_KEY = androidx.datastore.preferences.core.booleanPreferencesKey("floating_bottom_bar_enabled")
        val VIBRATION_BOTTOM_BAR_KEY = androidx.datastore.preferences.core.booleanPreferencesKey("vibration_bottom_bar")
        val VIBRATION_TOP_BAR_KEY = androidx.datastore.preferences.core.booleanPreferencesKey("vibration_top_bar")
        val VIBRATION_BUTTONS_KEY = androidx.datastore.preferences.core.booleanPreferencesKey("vibration_buttons")
        val GOAL_NOTIFICATION_KEY = androidx.datastore.preferences.core.booleanPreferencesKey("goal_notification_enabled")
        val USER_HEIGHT_CM_KEY = androidx.datastore.preferences.core.intPreferencesKey("user_height_cm")
        val USER_WEIGHT_KG_KEY = androidx.datastore.preferences.core.intPreferencesKey("user_weight_kg")
        val ONBOARDING_COMPLETED_KEY = androidx.datastore.preferences.core.booleanPreferencesKey("onboarding_completed")
        val INDICATOR_STYLE_KEY = stringPreferencesKey("indicator_style")
        val WAVE_AMPLITUDE_KEY = floatPreferencesKey("wave_amplitude")
        val WAVE_FREQUENCY_KEY = floatPreferencesKey("wave_frequency")
        val RING_STROKE_WIDTH_KEY = floatPreferencesKey("ring_stroke_width")
    }

    fun getInitialTheme(): AppTheme {
        val themeName = prefs.getString("app_theme", null) ?: return AppTheme.SYSTEM
        return runCatching { AppTheme.valueOf(themeName) }.getOrDefault(AppTheme.SYSTEM)
    }

    fun getInitialDynamicColor(): Boolean {
        return prefs.getBoolean("dynamic_color_enabled", true)
    }

    fun getInitialFloatingBottomBar(): Boolean {
        return prefs.getBoolean("floating_bottom_bar_enabled", true)
    }

    fun getInitialLanguage(): AppLanguage {
        val langName = prefs.getString("app_language", null) ?: return AppLanguage.SYSTEM
        return runCatching { AppLanguage.valueOf(langName) }.getOrDefault(AppLanguage.SYSTEM)
    }

    fun getInitialVibrationBottomBar(): Boolean {
        return prefs.getBoolean("vibration_bottom_bar", true)
    }

    fun getInitialVibrationTopBar(): Boolean {
        return prefs.getBoolean("vibration_top_bar", true)
    }

    fun getInitialVibrationButtons(): Boolean {
        return prefs.getBoolean("vibration_buttons", true)
    }

    fun getInitialGoalNotification(): Boolean {
        return prefs.getBoolean("goal_notification_enabled", true)
    }

    fun getInitialUserHeightCm(): Int {
        return prefs.getInt("user_height_cm", StepMetrics.DEFAULT_HEIGHT_CM).coerceIn(100, 250)
    }

    fun getInitialUserWeightKg(): Int {
        return prefs.getInt("user_weight_kg", StepMetrics.DEFAULT_WEIGHT_KG).coerceIn(25, 300)
    }

    fun getInitialOnboardingCompleted(): Boolean {
        return prefs.getBoolean("onboarding_completed", false)
    }

    fun getInitialIndicatorStyle(): IndicatorStyle {
        val name = prefs.getString("indicator_style", null) ?: return IndicatorStyle.WAVY_THUMB
        return runCatching { IndicatorStyle.valueOf(name) }.getOrDefault(IndicatorStyle.WAVY_THUMB)
    }

    fun getInitialWaveAmplitude(): Float {
        return prefs.getFloat("wave_amplitude", 5f).coerceIn(0f, 14f)
    }

    fun getInitialWaveFrequency(): Float {
        return prefs.getFloat("wave_frequency", 17f).coerceIn(8f, 36f)
    }

    fun getInitialRingStrokeWidth(): Float {
        return prefs.getFloat("ring_stroke_width", 7f).coerceIn(4f, 14f)
    }

    val themeFlow: Flow<AppTheme> = context.dataStore.data.map { preferences ->
        val themeName = preferences[THEME_KEY] ?: prefs.getString("app_theme", null) ?: AppTheme.SYSTEM.name
        runCatching { AppTheme.valueOf(themeName) }.getOrDefault(AppTheme.SYSTEM)
    }

    val dynamicColorFlow: Flow<Boolean> = context.dataStore.data.map { preferences ->
        preferences[DYNAMIC_COLOR_KEY] ?: prefs.getBoolean("dynamic_color_enabled", true)
    }

    val floatingBottomBarFlow: Flow<Boolean> = context.dataStore.data.map { preferences ->
        preferences[FLOATING_BOTTOM_BAR_KEY] ?: prefs.getBoolean("floating_bottom_bar_enabled", true)
    }

    val languageFlow: Flow<AppLanguage> = context.dataStore.data.map { preferences ->
        val langName = preferences[LANGUAGE_KEY] ?: prefs.getString("app_language", null) ?: AppLanguage.SYSTEM.name
        runCatching { AppLanguage.valueOf(langName) }.getOrDefault(AppLanguage.SYSTEM)
    }

    val locationEnabledFlow: Flow<Boolean> = context.dataStore.data.map { preferences ->
        preferences[LOCATION_ENABLED_KEY] ?: false
    }

    val vibrationBottomBarFlow: Flow<Boolean> = context.dataStore.data.map { preferences ->
        preferences[VIBRATION_BOTTOM_BAR_KEY] ?: prefs.getBoolean("vibration_bottom_bar", true)
    }

    val vibrationTopBarFlow: Flow<Boolean> = context.dataStore.data.map { preferences ->
        preferences[VIBRATION_TOP_BAR_KEY] ?: prefs.getBoolean("vibration_top_bar", true)
    }

    val vibrationButtonsFlow: Flow<Boolean> = context.dataStore.data.map { preferences ->
        preferences[VIBRATION_BUTTONS_KEY] ?: prefs.getBoolean("vibration_buttons", true)
    }

    val goalNotificationFlow: Flow<Boolean> = context.dataStore.data.map { preferences ->
        preferences[GOAL_NOTIFICATION_KEY] ?: prefs.getBoolean("goal_notification_enabled", true)
    }

    val userHeightCmFlow: Flow<Int> = context.dataStore.data.map { preferences ->
        (preferences[USER_HEIGHT_CM_KEY] ?: prefs.getInt("user_height_cm", StepMetrics.DEFAULT_HEIGHT_CM)).coerceIn(100, 250)
    }

    val userWeightKgFlow: Flow<Int> = context.dataStore.data.map { preferences ->
        (preferences[USER_WEIGHT_KG_KEY] ?: prefs.getInt("user_weight_kg", StepMetrics.DEFAULT_WEIGHT_KG)).coerceIn(25, 300)
    }

    val onboardingCompletedFlow: Flow<Boolean> = context.dataStore.data.map { preferences ->
        preferences[ONBOARDING_COMPLETED_KEY] ?: prefs.getBoolean("onboarding_completed", false)
    }

    suspend fun setTheme(theme: AppTheme) {
        prefs.edit().putString("app_theme", theme.name).apply()
        context.dataStore.edit { preferences ->
            preferences[THEME_KEY] = theme.name
        }
    }

    suspend fun setDynamicColor(enabled: Boolean) {
        prefs.edit().putBoolean("dynamic_color_enabled", enabled).apply()
        context.dataStore.edit { preferences ->
            preferences[DYNAMIC_COLOR_KEY] = enabled
        }
    }

    suspend fun setFloatingBottomBarEnabled(enabled: Boolean) {
        prefs.edit().putBoolean("floating_bottom_bar_enabled", enabled).apply()
        context.dataStore.edit { preferences ->
            preferences[FLOATING_BOTTOM_BAR_KEY] = enabled
        }
    }

    suspend fun setLanguage(language: AppLanguage) {
        prefs.edit().putString("app_language", language.name).apply()
        context.dataStore.edit { preferences ->
            preferences[LANGUAGE_KEY] = language.name
        }
    }

    suspend fun setLocationEnabled(enabled: Boolean) {
        context.dataStore.edit { preferences ->
            preferences[LOCATION_ENABLED_KEY] = enabled
        }
    }

    suspend fun setVibrationBottomBar(enabled: Boolean) {
        prefs.edit().putBoolean("vibration_bottom_bar", enabled).apply()
        context.dataStore.edit { preferences ->
            preferences[VIBRATION_BOTTOM_BAR_KEY] = enabled
        }
    }

    suspend fun setVibrationTopBar(enabled: Boolean) {
        prefs.edit().putBoolean("vibration_top_bar", enabled).apply()
        context.dataStore.edit { preferences ->
            preferences[VIBRATION_TOP_BAR_KEY] = enabled
        }
    }

    suspend fun setVibrationButtons(enabled: Boolean) {
        prefs.edit().putBoolean("vibration_buttons", enabled).apply()
        context.dataStore.edit { preferences ->
            preferences[VIBRATION_BUTTONS_KEY] = enabled
        }
    }

    suspend fun setGoalNotificationEnabled(enabled: Boolean) {
        prefs.edit().putBoolean("goal_notification_enabled", enabled).apply()
        context.dataStore.edit { preferences ->
            preferences[GOAL_NOTIFICATION_KEY] = enabled
        }
    }

    suspend fun setUserHeightCm(heightCm: Int) {
        val clamped = heightCm.coerceIn(100, 250)
        prefs.edit().putInt("user_height_cm", clamped).apply()
        context.dataStore.edit { preferences ->
            preferences[USER_HEIGHT_CM_KEY] = clamped
        }
    }

    suspend fun setUserWeightKg(weightKg: Int) {
        val clamped = weightKg.coerceIn(25, 300)
        prefs.edit().putInt("user_weight_kg", clamped).apply()
        context.dataStore.edit { preferences ->
            preferences[USER_WEIGHT_KG_KEY] = clamped
        }
    }

    suspend fun setOnboardingCompleted(done: Boolean) {
        prefs.edit().putBoolean("onboarding_completed", done).apply()
        context.dataStore.edit { preferences ->
            preferences[ONBOARDING_COMPLETED_KEY] = done
        }
    }

    suspend fun setIndicatorStyle(style: IndicatorStyle) {
        prefs.edit().putString("indicator_style", style.name).apply()
        context.dataStore.edit { preferences ->
            preferences[INDICATOR_STYLE_KEY] = style.name
        }
    }

    suspend fun setWaveAmplitude(value: Float) {
        val clamped = value.coerceIn(0f, 14f)
        prefs.edit().putFloat("wave_amplitude", clamped).apply()
        context.dataStore.edit { preferences ->
            preferences[WAVE_AMPLITUDE_KEY] = clamped
        }
    }

    suspend fun setWaveFrequency(value: Float) {
        val clamped = value.coerceIn(8f, 36f)
        prefs.edit().putFloat("wave_frequency", clamped).apply()
        context.dataStore.edit { preferences ->
            preferences[WAVE_FREQUENCY_KEY] = clamped
        }
    }

    suspend fun setRingStrokeWidth(value: Float) {
        val clamped = value.coerceIn(4f, 14f)
        prefs.edit().putFloat("ring_stroke_width", clamped).apply()
        context.dataStore.edit { preferences ->
            preferences[RING_STROKE_WIDTH_KEY] = clamped
        }
    }
}
