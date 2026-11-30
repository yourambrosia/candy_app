package com.hello.candy.widget

import android.content.Context
import com.hello.candy.R
import android.os.Build
import com.hello.candy.data.AppLanguage
import com.hello.candy.data.ThemeSettings
import java.util.Locale

object WidgetLocaleHelper {

    fun getTargetLocale(context: Context): Locale {
        val themeSettings = ThemeSettings(context)
        val appLanguage = themeSettings.getInitialLanguage()
        return when (appLanguage) {
            AppLanguage.ENGLISH -> Locale("en")
            AppLanguage.RUSSIAN -> Locale("ru")
            AppLanguage.SYSTEM -> {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
                    android.content.res.Resources.getSystem().configuration.locales[0]
                } else {
                    @Suppress("DEPRECATION")
                    android.content.res.Resources.getSystem().configuration.locale
                }
            }
        }
    }

    /** Context whose resources follow the language chosen inside the app (for services/widgets). */
    fun localizedContext(context: Context): Context {
        val config = android.content.res.Configuration(context.resources.configuration)
        config.setLocale(getTargetLocale(context))
        return context.createConfigurationContext(config)
    }

    fun isRussian(context: Context): Boolean {
        return getTargetLocale(context).language.startsWith("ru")
    }

    fun formatStepsOutOfGoal(context: Context, goal: Int): String {
        return localizedContext(context).getString(R.string.out_of_goal, goal)
    }

    fun formatStepsOutOfGoalWithWord(context: Context, goal: Int): String {
        return localizedContext(context).getString(R.string.out_of_goal_steps, goal)
    }

    fun formatStepsWithWord(context: Context, steps: Int): String {
        return localizedContext(context).getString(R.string.steps_count, steps)
    }

    fun getTodayStepsLabel(context: Context): String {
        return localizedContext(context).getString(R.string.today_steps_label)
    }

    fun getDistanceLabel(context: Context): String {
        return localizedContext(context).getString(R.string.distance_label)
    }

    fun getCaloriesLabel(context: Context): String {
        return localizedContext(context).getString(R.string.calories_label)
    }

    fun getActiveLabel(context: Context): String {
        return localizedContext(context).getString(R.string.active_label)
    }

    fun formatDistance(context: Context, km: Float, formatTwoDecimals: Boolean = false): String {
        val pattern = if (formatTwoDecimals) "%.2f" else "%.1f"
        val unit = localizedContext(context).getString(R.string.unit_km)
        return "${String.format(Locale.US, pattern, km)} $unit"
    }

    fun formatCalories(context: Context, kcal: Int): String {
        val unit = localizedContext(context).getString(R.string.unit_kcal)
        return "$kcal $unit"
    }

    fun formatActiveTime(context: Context, minutes: Int): String {
        val unit = localizedContext(context).getString(R.string.unit_min)
        return "$minutes $unit"
    }

    fun getWeeklyTotalLabel(context: Context, totalSteps: Int): String {
        return localizedContext(context).getString(R.string.week_total_steps, totalSteps)
    }

    fun getDayOfWeekNarrowLetters(context: Context): List<String> {
        return if (isRussian(context)) {
            listOf("П", "В", "С", "Ч", "П", "С", "В")
        } else {
            listOf("M", "T", "W", "T", "F", "S", "S")
        }
    }

    fun getRemainingStatus(context: Context, steps: Int, goal: Int): String {
        val remaining = goal - steps
        return if (remaining <= 0) {
            localizedContext(context).getString(R.string.goal_reached)
        } else {
            localizedContext(context).getString(R.string.remaining_to_go, remaining)
        }
    }

    fun getRemainingStatusShort(context: Context, steps: Int, goal: Int): String {
        val remaining = goal - steps
        return if (remaining <= 0) {
            localizedContext(context).getString(R.string.done_emoji)
        } else {
            localizedContext(context).getString(R.string.remaining_left, remaining)
        }
    }

    fun getStepsTitle(context: Context): String {
        return localizedContext(context).getString(R.string.steps_label)
    }
}
