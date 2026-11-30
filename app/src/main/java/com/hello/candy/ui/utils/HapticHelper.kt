/**
 * HapticHelper.kt
 * 
 * Utility for providing haptic feedback (vibrations) across the Candy app UI.
 */
package com.hello.candy.ui.utils

import android.content.Context
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import androidx.compose.ui.hapticfeedback.HapticFeedback
import androidx.compose.ui.hapticfeedback.HapticFeedbackType

object HapticHelper {
    
    fun isBottomBarVibrationEnabled(context: Context): Boolean {
        return context.getSharedPreferences("settings_fast", Context.MODE_PRIVATE)
            .getBoolean("vibration_bottom_bar", true)
    }

    fun isTopBarVibrationEnabled(context: Context): Boolean {
        return context.getSharedPreferences("settings_fast", Context.MODE_PRIVATE)
            .getBoolean("vibration_top_bar", true)
    }

    fun isButtonsVibrationEnabled(context: Context): Boolean {
        return context.getSharedPreferences("settings_fast", Context.MODE_PRIVATE)
            .getBoolean("vibration_buttons", true)
    }

    /**
     * Haptic feedback for Bottom Navigation Bar actions
     */
    fun performBottomBarHaptic(context: Context, hapticFeedback: HapticFeedback? = null) {
        if (!isBottomBarVibrationEnabled(context)) return
        performHeavyHaptic(context, hapticFeedback)
    }

    /**
     * Haptic feedback for Top Bar actions & Period switcher (D/W/M)
     */
    fun performTopBarHaptic(context: Context, hapticFeedback: HapticFeedback? = null) {
        if (!isTopBarVibrationEnabled(context)) return
        performMediumHaptic(context, hapticFeedback)
    }

    /**
     * Haptic feedback for General Buttons, Switches, Dialogs & Controls
     */
    fun performButtonHaptic(context: Context, hapticFeedback: HapticFeedback? = null) {
        if (!isButtonsVibrationEnabled(context)) return
        performLightHaptic(context, hapticFeedback)
    }

    /**
     * High Significance / Heavy Haptic Feedback
     */
    fun performHeavyHaptic(context: Context, hapticFeedback: HapticFeedback? = null) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val vibrator = getVibrator(context)
            if (vibrator?.hasVibrator() == true) {
                vibrator.vibrate(VibrationEffect.createPredefined(VibrationEffect.EFFECT_HEAVY_CLICK))
                return
            }
        }
        hapticFeedback?.performHapticFeedback(HapticFeedbackType.LongPress)
    }

    /**
     * Medium Significance Haptic Feedback
     */
    fun performMediumHaptic(context: Context, hapticFeedback: HapticFeedback? = null) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val vibrator = getVibrator(context)
            if (vibrator?.hasVibrator() == true) {
                vibrator.vibrate(VibrationEffect.createPredefined(VibrationEffect.EFFECT_CLICK))
                return
            }
        }
        hapticFeedback?.performHapticFeedback(HapticFeedbackType.LongPress)
    }

    /**
     * Light Significance Haptic Feedback
     */
    fun performLightHaptic(context: Context, hapticFeedback: HapticFeedback? = null) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val vibrator = getVibrator(context)
            if (vibrator?.hasVibrator() == true) {
                vibrator.vibrate(VibrationEffect.createPredefined(VibrationEffect.EFFECT_TICK))
                return
            }
        }
        hapticFeedback?.performHapticFeedback(HapticFeedbackType.TextHandleMove)
    }

    private fun getVibrator(context: Context): Vibrator? {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val vibratorManager = context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
            vibratorManager?.defaultVibrator
        } else {
            @Suppress("DEPRECATION")
            context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
        }
    }
}
