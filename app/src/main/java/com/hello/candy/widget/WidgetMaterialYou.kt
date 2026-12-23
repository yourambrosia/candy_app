/**
 * WidgetMaterialYou.kt
 *
 * Shared Material You palette resolution, data loading, and smooth bitmap drawing helpers
 * for Candy's adaptive home screen widget.
 */
package com.hello.candy.widget

import android.content.Context
import android.content.res.Configuration
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.DashPathEffect
import android.graphics.Paint
import android.graphics.RectF
import android.os.Build
import androidx.core.content.ContextCompat
import androidx.core.graphics.ColorUtils
import com.hello.candy.data.StepDatabase
import com.hello.candy.data.StepRepository
import kotlinx.coroutines.flow.first
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

data class DayData(
    val dayLabel: String,
    val steps: Int,
    val goal: Int,
    val isToday: Boolean,
    val isGoalMet: Boolean = steps >= goal
)

data class MaterialYouWidgetColors(
    val primary: Int,
    val onPrimary: Int,
    val track: Int,
    val avgLine: Int
)

data class WidgetSnapshot(
    val todaySteps: Int,
    val todayGoal: Int,
    val last7Days: List<DayData>,
    val totalWeeklySteps: Int,
    val avgDailySteps: Int
) {
    val todayProgress: Float
        get() = (todaySteps.toFloat() / todayGoal.coerceAtLeast(1)).coerceIn(0f, 1f)

    val avgProgress: Float
        get() = (avgDailySteps.toFloat() / todayGoal.coerceAtLeast(1)).coerceIn(0f, 1f)
}

object WidgetMaterialYou {

    fun resolveColors(context: Context): MaterialYouWidgetColors {
        val isDark = (context.resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK) ==
            Configuration.UI_MODE_NIGHT_YES

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val primary = ContextCompat.getColor(
                context,
                if (isDark) android.R.color.system_accent1_200 else android.R.color.system_accent1_600
            )
            val onPrimary = ContextCompat.getColor(
                context,
                if (isDark) android.R.color.system_accent1_800 else android.R.color.system_accent1_0
            )
            val track = ContextCompat.getColor(
                context,
                if (isDark) android.R.color.system_neutral2_700 else android.R.color.system_neutral2_200
            )
            return MaterialYouWidgetColors(
                primary = primary,
                onPrimary = onPrimary,
                track = track,
                avgLine = ColorUtils.setAlphaComponent(primary, if (isDark) 130 else 145)
            )
        }

        // Candy Periwinkle-Blue Material You fallback for Android < 12
        return if (isDark) {
            MaterialYouWidgetColors(
                primary = 0xFFAFC6FF.toInt(),
                onPrimary = 0xFF0D2F5F.toInt(),
                track = 0xFF3E424B.toInt(),
                avgLine = ColorUtils.setAlphaComponent(0xFFAFC6FF.toInt(), 130)
            )
        } else {
            MaterialYouWidgetColors(
                primary = 0xFF415F91.toInt(),
                onPrimary = 0xFFFFFFFF.toInt(),
                track = 0xFFD8DCE6.toInt(),
                avgLine = ColorUtils.setAlphaComponent(0xFF415F91.toInt(), 145)
            )
        }
    }

    suspend fun loadTodayAndWeek(context: Context): WidgetSnapshot {
        val cachedToday = WidgetDataCache.getTodayData(context)
        val cachedWeekly = WidgetDataCache.getWeeklyData(context)

        val last7Days = if (!cachedWeekly.isNullOrEmpty()) {
            cachedWeekly
        } else {
            val database = StepDatabase.getDatabase(context)
            val repository = StepRepository(database.stepDao(), context)
            val history = repository.getStepHistory().first()
            val dateFormatter = DateTimeFormatter.ofPattern("yyyy-MM-dd")
            val today = LocalDate.now()
            val dayLetters = WidgetLocaleHelper.getDayOfWeekNarrowLetters(context)

            val computed = (6 downTo 0).map { offset ->
                val date = today.minusDays(offset.toLong())
                val dateStr = date.format(dateFormatter)
                val entry = history.find { it.date == dateStr }
                val steps = entry?.steps ?: 0
                val goal = entry?.goal ?: 6000
                DayData(
                    dayLabel = dayLetters[date.dayOfWeek.value - 1],
                    steps = steps,
                    goal = goal,
                    isToday = offset == 0,
                    isGoalMet = steps >= goal
                )
            }
            WidgetDataCache.saveWeeklyData(context, computed)
            computed
        }

        val fallbackToday = last7Days.lastOrNull()
        val todaySteps = if (cachedToday.isInitialized) cachedToday.steps else (fallbackToday?.steps ?: 0)
        val todayGoal = if (cachedToday.isInitialized) cachedToday.goal else (fallbackToday?.goal ?: 6000)

        val updatedDays = if (last7Days.isNotEmpty()) {
            last7Days.dropLast(1) + last7Days.last().copy(
                steps = todaySteps,
                goal = todayGoal,
                isGoalMet = todaySteps >= todayGoal
            )
        } else {
            emptyList()
        }

        val totalWeekly = updatedDays.sumOf { it.steps }
        val nonZeroDays = updatedDays.count { it.steps > 0 }
        val avgDaily = if (nonZeroDays > 0) totalWeekly / nonZeroDays else 0

        return WidgetSnapshot(
            todaySteps = todaySteps,
            todayGoal = todayGoal.coerceAtLeast(1),
            last7Days = updatedDays,
            totalWeeklySteps = totalWeekly,
            avgDailySteps = avgDaily
        )
    }

    /**
     * Smooth clean Material You circular progress ring with rounded caps.
     */
    fun createSmoothRingBitmap(
        sizePx: Int = 360,
        progressRatio: Float,
        activeColor: Int,
        trackColor: Int,
        strokeRatio: Float = 0.095f,
        openBottom: Boolean = false
    ): Bitmap {
        val bitmap = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        val strokePx = (sizePx * strokeRatio).coerceAtLeast(8f)
        val halfStroke = strokePx / 2f + 2f
        val oval = RectF(halfStroke, halfStroke, sizePx - halfStroke, sizePx - halfStroke)

        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeCap = Paint.Cap.ROUND
            strokeJoin = Paint.Join.ROUND
            strokeWidth = strokePx
        }

        val startAngle = if (openBottom) 128f else -90f
        val fullSweep = if (openBottom) 284f else 360f

        paint.color = trackColor
        if (openBottom) {
            canvas.drawArc(oval, startAngle, fullSweep, false, paint)
        } else {
            canvas.drawCircle(sizePx / 2f, sizePx / 2f, oval.width() / 2f, paint)
        }

        val progress = progressRatio.coerceIn(0f, 1f)
        if (progress > 0.005f) {
            paint.color = activeColor
            canvas.drawArc(oval, startAngle, fullSweep * progress, false, paint)
        }

        return bitmap
    }

    /**
     * Clean 7-day rounded vertical pill bar chart with subtle dotted average line.
     */
    fun createWeeklyBarsBitmap(
        widthPx: Int = 420,
        heightPx: Int = 150,
        days: List<DayData>,
        activeColor: Int,
        trackColor: Int,
        avgLineColor: Int,
        avgSteps: Int
    ): Bitmap {
        val bitmap = Bitmap.createBitmap(widthPx, heightPx, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        if (days.isEmpty()) return bitmap

        val maxSteps = maxOf(
            days.maxOf { it.steps },
            avgSteps,
            1000
        ).coerceAtLeast(1)

        val padX = 8f
        val padTop = 10f
        val padBottom = 6f
        val chartH = (heightPx - padTop - padBottom).coerceAtLeast(24f)
        val slotW = (widthPx - padX * 2f) / days.size
        val barW = (slotW * 0.42f).coerceIn(10f, 34f)
        val radius = barW / 2f

        // Subtle dotted horizontal average line behind bars
        if (avgSteps > 0) {
            val avgY = padTop + chartH * (1f - (avgSteps.toFloat() / maxSteps).coerceIn(0.08f, 0.94f))
            val linePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.STROKE
                strokeWidth = 3f
                color = avgLineColor
                pathEffect = DashPathEffect(floatArrayOf(8f, 8f), 0f)
            }
            canvas.drawLine(padX, avgY, widthPx - padX, avgY, linePaint)
        }

        val trackPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.FILL
            color = trackColor
        }
        val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.FILL
            color = activeColor
        }

        days.forEachIndexed { idx, day ->
            val cx = padX + slotW * (idx + 0.5f)
            val left = cx - barW / 2f
            val right = cx + barW / 2f
            val bottom = padTop + chartH

            canvas.drawRoundRect(RectF(left, padTop, right, bottom), radius, radius, trackPaint)

            val frac = (day.steps.toFloat() / maxSteps).coerceIn(0f, 1f)
            if (frac > 0.01f) {
                val fillH = (chartH * frac).coerceAtLeast(barW)
                val top = (bottom - fillH).coerceAtLeast(padTop)
                canvas.drawRoundRect(RectF(left, top, right, bottom), radius, radius, fillPaint)
            }
        }

        return bitmap
    }

    fun formatGrouped(n: Int): String = String.format(Locale.US, "%,d", n)
}
