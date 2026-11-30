/**
 * ThemeSettings.kt
 * 
 * Data store helper for managing app theme settings (e.g., dynamic color, dark mode).
 */
package com.hello.candy.data

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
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
}
