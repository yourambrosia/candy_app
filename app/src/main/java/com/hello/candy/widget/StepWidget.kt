/**
 * StepWidget.kt
 *
 * Single adaptive Material You home screen widget that transforms across
 * 1x1, 1x2, 2x1, 2x2, 2x3, 3x3, 4x1, and 4x2 grid sizes using SizeMode.Exact.
 */
package com.hello.candy.widget

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.GlanceTheme
import androidx.glance.Image
import androidx.glance.ImageProvider
import androidx.glance.LocalSize
import androidx.glance.action.actionStartActivity
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.SizeMode
import androidx.glance.appwidget.cornerRadius
import androidx.glance.appwidget.provideContent
import androidx.glance.background
import androidx.glance.layout.Alignment
import androidx.glance.layout.Box
import androidx.glance.layout.Column
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.layout.size
import androidx.glance.layout.width
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import com.hello.candy.MainActivity
import com.hello.candy.R
import com.hello.candy.data.StepMetrics
import java.util.Locale

class StepWidget : GlanceAppWidget() {

    override val sizeMode: SizeMode = SizeMode.Exact

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val snapshot = WidgetMaterialYou.loadTodayAndWeek(context)
        val colors = WidgetMaterialYou.resolveColors(context)
        val res = WidgetLocaleHelper.localizedContext(context)

        provideContent {
            GlanceTheme {
                AdaptiveStepWidgetContent(snapshot, colors, res)
            }
        }
    }
}

@Composable
private fun AdaptiveStepWidgetContent(
    snapshot: WidgetSnapshot,
    colors: MaterialYouWidgetColors,
    res: Context
) {
    val size = LocalSize.current
    val isNarrow = size.width < 115.dp
    val isCompactHeight = size.height < 105.dp
    val isWide = size.width >= 220.dp
    val isTall = size.height >= 215.dp

    val containerPadding = when {
        isNarrow && isCompactHeight -> 6.dp
        isCompactHeight || isNarrow -> 10.dp
        else -> 14.dp
    }

    Box(
        modifier = GlanceModifier
            .fillMaxSize()
            .clickable(actionStartActivity<MainActivity>())
            .background(GlanceTheme.colors.widgetBackground)
            .cornerRadius(24.dp)
            .padding(containerPadding),
        contentAlignment = Alignment.Center
    ) {
        when {
            isNarrow && isCompactHeight -> Widget1x1(snapshot, colors)
            isCompactHeight && !isWide -> Widget2x1(snapshot, colors)
            isCompactHeight && isWide -> Widget4x1(snapshot, colors, res)
            isNarrow && !isCompactHeight -> Widget1x2(snapshot, colors)
            !isWide && !isTall -> Widget2x2(snapshot, colors)
            !isWide && isTall -> Widget2x3(snapshot, colors, res)
            isWide && !isTall -> Widget4x2(snapshot, colors, res)
            else -> Widget3x3(snapshot, colors, res)
        }
    }
}

@Composable
private fun Widget1x1(
    snapshot: WidgetSnapshot,
    colors: MaterialYouWidgetColors
) {
    val ring = WidgetMaterialYou.createSmoothRingBitmap(
        sizePx = 180,
        progressRatio = snapshot.todayProgress,
        activeColor = colors.primary,
        trackColor = colors.track,
        strokeRatio = 0.11f,
        openBottom = true
    )
    Box(
        modifier = GlanceModifier.size(62.dp),
        contentAlignment = Alignment.Center
    ) {
        Image(
            provider = ImageProvider(ring),
            contentDescription = null,
            modifier = GlanceModifier.fillMaxSize()
        )
        Text(
            text = formatCompactSteps(snapshot.todaySteps),
            style = TextStyle(
                color = GlanceTheme.colors.primary,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold
            ),
            maxLines = 1
        )
    }
}

@Composable
private fun Widget2x1(
    snapshot: WidgetSnapshot,
    colors: MaterialYouWidgetColors
) {
    val pct = (snapshot.todayProgress * 100).toInt()
    val ring = WidgetMaterialYou.createSmoothRingBitmap(
        sizePx = 168,
        progressRatio = snapshot.todayProgress,
        activeColor = colors.primary,
        trackColor = colors.track,
        strokeRatio = 0.12f,
        openBottom = false
    )

    Row(
        modifier = GlanceModifier.fillMaxSize(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = GlanceModifier.size(56.dp),
            contentAlignment = Alignment.Center
        ) {
            Image(
                provider = ImageProvider(ring),
                contentDescription = null,
                modifier = GlanceModifier.fillMaxSize()
            )
            Text(
                text = "$pct%",
                style = TextStyle(
                    color = GlanceTheme.colors.primary,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold
                ),
                maxLines = 1
            )
        }
        Spacer(modifier = GlanceModifier.width(12.dp))
        Column(
            modifier = GlanceModifier.defaultWeight(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = WidgetMaterialYou.formatGrouped(snapshot.todaySteps),
                style = TextStyle(
                    color = GlanceTheme.colors.primary,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold
                ),
                maxLines = 1
            )
        }
    }
}

@Composable
private fun Widget4x1(
    snapshot: WidgetSnapshot,
    colors: MaterialYouWidgetColors,
    res: Context
) {
    val pct = (snapshot.todayProgress * 100).toInt()
    val ring = WidgetMaterialYou.createSmoothRingBitmap(
        sizePx = 168,
        progressRatio = snapshot.todayProgress,
        activeColor = colors.primary,
        trackColor = colors.track,
        strokeRatio = 0.12f,
        openBottom = false
    )
    val bars = WidgetMaterialYou.createWeeklyBarsBitmap(
        widthPx = 300,
        heightPx = 120,
        days = snapshot.last7Days,
        activeColor = colors.primary,
        trackColor = colors.track,
        avgLineColor = colors.avgLine,
        avgSteps = snapshot.avgDailySteps
    )

    Row(
        modifier = GlanceModifier.fillMaxSize(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = GlanceModifier.size(58.dp),
            contentAlignment = Alignment.Center
        ) {
            Image(
                provider = ImageProvider(ring),
                contentDescription = null,
                modifier = GlanceModifier.fillMaxSize()
            )
            Text(
                text = "$pct%",
                style = TextStyle(
                    color = GlanceTheme.colors.primary,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold
                ),
                maxLines = 1
            )
        }
        Spacer(modifier = GlanceModifier.width(10.dp))
        Column(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = WidgetMaterialYou.formatGrouped(snapshot.todaySteps),
                style = TextStyle(
                    color = GlanceTheme.colors.primary,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold
                ),
                maxLines = 1
            )
        }
        Spacer(modifier = GlanceModifier.width(10.dp))
        Column(
            modifier = GlanceModifier.defaultWeight(),
            horizontalAlignment = Alignment.End,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Image(
                provider = ImageProvider(bars),
                contentDescription = null,
                modifier = GlanceModifier.fillMaxWidth().height(46.dp)
            )
            Text(
                text = res.getString(
                    R.string.widget_avg_short,
                    WidgetMaterialYou.formatGrouped(snapshot.avgDailySteps)
                ),
                style = TextStyle(
                    color = GlanceTheme.colors.primary,
                    fontSize = 9.sp,
                    fontWeight = FontWeight.Medium
                ),
                maxLines = 1
            )
        }
    }
}

@Composable
private fun Widget1x2(
    snapshot: WidgetSnapshot,
    colors: MaterialYouWidgetColors
) {
    val pct = (snapshot.todayProgress * 100).toInt()
    val ring = WidgetMaterialYou.createSmoothRingBitmap(
        sizePx = 192,
        progressRatio = snapshot.todayProgress,
        activeColor = colors.primary,
        trackColor = colors.track,
        strokeRatio = 0.11f,
        openBottom = false
    )

    Column(
        modifier = GlanceModifier.fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = GlanceModifier.size(68.dp),
            contentAlignment = Alignment.Center
        ) {
            Image(
                provider = ImageProvider(ring),
                contentDescription = null,
                modifier = GlanceModifier.fillMaxSize()
            )
            Text(
                text = "$pct%",
                style = TextStyle(
                    color = GlanceTheme.colors.primary,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold
                ),
                maxLines = 1
            )
        }
        Spacer(modifier = GlanceModifier.height(10.dp))
        Text(
            text = WidgetMaterialYou.formatGrouped(snapshot.todaySteps),
            style = TextStyle(
                color = GlanceTheme.colors.primary,
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold
            ),
            maxLines = 1
        )
    }
}

@Composable
private fun Widget2x2(
    snapshot: WidgetSnapshot,
    colors: MaterialYouWidgetColors
) {
    val ring = WidgetMaterialYou.createSmoothRingBitmap(
        sizePx = 360,
        progressRatio = snapshot.todayProgress,
        activeColor = colors.primary,
        trackColor = colors.track,
        strokeRatio = 0.095f,
        openBottom = true
    )

    Box(
        modifier = GlanceModifier.size(136.dp),
        contentAlignment = Alignment.Center
    ) {
        Image(
            provider = ImageProvider(ring),
            contentDescription = null,
            modifier = GlanceModifier.fillMaxSize()
        )
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = WidgetMaterialYou.formatGrouped(snapshot.todaySteps),
                style = TextStyle(
                    color = GlanceTheme.colors.primary,
                    fontSize = 24.sp,
                    fontWeight = FontWeight.Bold
                ),
                maxLines = 1
            )
        }
    }
}

@Composable
private fun Widget2x3(
    snapshot: WidgetSnapshot,
    colors: MaterialYouWidgetColors,
    res: Context
) {
    val ring = WidgetMaterialYou.createSmoothRingBitmap(
        sizePx = 340,
        progressRatio = snapshot.todayProgress,
        activeColor = colors.primary,
        trackColor = colors.track,
        strokeRatio = 0.095f,
        openBottom = true
    )
    val todayPct = (snapshot.todayProgress * 100).toInt()
    val avgPct = (snapshot.avgProgress * 100).toInt()

    Column(
        modifier = GlanceModifier.fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = GlanceModifier.size(130.dp),
            contentAlignment = Alignment.Center
        ) {
            Image(
                provider = ImageProvider(ring),
                contentDescription = null,
                modifier = GlanceModifier.fillMaxSize()
            )
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = WidgetMaterialYou.formatGrouped(snapshot.todaySteps),
                    style = TextStyle(
                        color = GlanceTheme.colors.primary,
                        fontSize = 23.sp,
                        fontWeight = FontWeight.Bold
                    ),
                    maxLines = 1
                )
            }
        }

        Spacer(modifier = GlanceModifier.height(14.dp))
        HorizontalDivider(colors)
        Spacer(modifier = GlanceModifier.height(14.dp))

        StatRow(
            label = res.getString(R.string.widget_total_today_caps),
            value = "$todayPct%"
        )
        Spacer(modifier = GlanceModifier.height(10.dp))
        StatRow(
            label = res.getString(R.string.widget_7d_avg_caps),
            value = "$avgPct%"
        )
    }
}

@Composable
private fun Widget4x2(
    snapshot: WidgetSnapshot,
    colors: MaterialYouWidgetColors,
    res: Context
) {
    Column(
        modifier = GlanceModifier.fillMaxSize(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            modifier = GlanceModifier.fillMaxWidth(),
            verticalAlignment = Alignment.Bottom
        ) {
            Column(modifier = GlanceModifier.defaultWeight()) {
                Text(
                    text = "${WidgetMaterialYou.formatGrouped(snapshot.totalWeeklySteps)} ${res.getString(R.string.steps_label)}",
                    style = TextStyle(
                        color = GlanceTheme.colors.primary,
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold
                    ),
                    maxLines = 1
                )
                Text(
                    text = res.getString(R.string.widget_this_week),
                    style = TextStyle(
                        color = GlanceTheme.colors.onSurfaceVariant,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Medium
                    ),
                    maxLines = 1
                )
            }
            Text(
                text = WidgetMaterialYou.formatGrouped(snapshot.todaySteps),
                style = TextStyle(
                    color = GlanceTheme.colors.onSurface,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold
                ),
                maxLines = 1
            )
        }

        Spacer(modifier = GlanceModifier.height(10.dp))

        Row(
            modifier = GlanceModifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = GlanceModifier.defaultWeight()) {
                WeeklyBarsSection(
                    snapshot = snapshot,
                    colors = colors,
                    barHeight = 64.dp
                )
            }
            Spacer(modifier = GlanceModifier.width(12.dp))
            Text(
                text = res.getString(
                    R.string.widget_avg_short,
                    WidgetMaterialYou.formatGrouped(snapshot.avgDailySteps)
                ),
                style = TextStyle(
                    color = GlanceTheme.colors.primary,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium
                ),
                maxLines = 1
            )
        }
    }
}

@Composable
private fun Widget3x3(
    snapshot: WidgetSnapshot,
    colors: MaterialYouWidgetColors,
    res: Context
) {
    val pct = (snapshot.todayProgress * 100).toInt()
    val ring = WidgetMaterialYou.createSmoothRingBitmap(
        sizePx = 260,
        progressRatio = snapshot.todayProgress,
        activeColor = colors.primary,
        trackColor = colors.track,
        strokeRatio = 0.105f,
        openBottom = false
    )
    val (heightCm, weightKg) = StepMetrics.getFastHeightAndWeight(res.applicationContext ?: res)
    val km = StepMetrics.stepsToKm(snapshot.todaySteps, heightCm).toFloat()
    val kcal = StepMetrics.stepsToKcal(snapshot.todaySteps, heightCm, weightKg).toInt()

    Column(
        modifier = GlanceModifier.fillMaxSize(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            modifier = GlanceModifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = GlanceModifier.size(94.dp),
                contentAlignment = Alignment.Center
            ) {
                Image(
                    provider = ImageProvider(ring),
                    contentDescription = null,
                    modifier = GlanceModifier.fillMaxSize()
                )
                Text(
                    text = "$pct%",
                    style = TextStyle(
                        color = GlanceTheme.colors.primary,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold
                    ),
                    maxLines = 1
                )
            }
            Spacer(modifier = GlanceModifier.width(14.dp))
            Column(modifier = GlanceModifier.defaultWeight()) {
                Text(
                    text = WidgetMaterialYou.formatGrouped(snapshot.todaySteps),
                    style = TextStyle(
                        color = GlanceTheme.colors.primary,
                        fontSize = 28.sp,
                        fontWeight = FontWeight.Bold
                    ),
                    maxLines = 1
                )
                Spacer(modifier = GlanceModifier.height(2.dp))
                Text(
                    text = "${WidgetLocaleHelper.formatDistance(res, km, true)} | ${res.getString(R.string.kcal_value, kcal)}",
                    style = TextStyle(
                        color = GlanceTheme.colors.onSurfaceVariant,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Normal
                    ),
                    maxLines = 1
                )
            }
        }

        Spacer(modifier = GlanceModifier.height(14.dp))
        HorizontalDivider(colors)
        Spacer(modifier = GlanceModifier.height(12.dp))

        Row(
            modifier = GlanceModifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = GlanceModifier.defaultWeight()) {
                Text(
                    text = res.getString(R.string.widget_this_week),
                    style = TextStyle(
                        color = GlanceTheme.colors.onSurfaceVariant,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Medium
                    ),
                    maxLines = 1
                )
                Text(
                    text = "${WidgetMaterialYou.formatGrouped(snapshot.totalWeeklySteps)} ${res.getString(R.string.steps_label)}",
                    style = TextStyle(
                        color = GlanceTheme.colors.onSurface,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold
                    ),
                    maxLines = 1
                )
            }
            Text(
                text = res.getString(
                    R.string.widget_avg_short,
                    WidgetMaterialYou.formatGrouped(snapshot.avgDailySteps)
                ),
                style = TextStyle(
                    color = GlanceTheme.colors.primary,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium
                ),
                maxLines = 1
            )
        }

        Spacer(modifier = GlanceModifier.height(10.dp))
        WeeklyBarsSection(
            snapshot = snapshot,
            colors = colors,
            barHeight = 72.dp
        )
    }
}

@Composable
private fun WeeklyBarsSection(
    snapshot: WidgetSnapshot,
    colors: MaterialYouWidgetColors,
    barHeight: Dp
) {
    val bars = WidgetMaterialYou.createWeeklyBarsBitmap(
        widthPx = 420,
        heightPx = 150,
        days = snapshot.last7Days,
        activeColor = colors.primary,
        trackColor = colors.track,
        avgLineColor = colors.avgLine,
        avgSteps = snapshot.avgDailySteps
    )

    Column(modifier = GlanceModifier.fillMaxWidth()) {
        Image(
            provider = ImageProvider(bars),
            contentDescription = null,
            modifier = GlanceModifier.fillMaxWidth().height(barHeight)
        )
        Spacer(modifier = GlanceModifier.height(6.dp))
        Row(
            modifier = GlanceModifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            snapshot.last7Days.forEach { day ->
                Box(
                    modifier = GlanceModifier.defaultWeight(),
                    contentAlignment = Alignment.Center
                ) {
                    if (day.isToday) {
                        Box(
                            modifier = GlanceModifier
                                .size(20.dp)
                                .background(GlanceTheme.colors.onSurface)
                                .cornerRadius(10.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = day.dayLabel,
                                style = TextStyle(
                                    color = GlanceTheme.colors.surface,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold
                                ),
                                maxLines = 1
                            )
                        }
                    } else {
                        Text(
                            text = day.dayLabel,
                            style = TextStyle(
                                color = GlanceTheme.colors.onSurfaceVariant,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Medium
                            ),
                            maxLines = 1
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun StatRow(label: String, value: String) {
    Row(
        modifier = GlanceModifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = TextStyle(
                color = GlanceTheme.colors.onSurfaceVariant,
                fontSize = 10.sp,
                fontWeight = FontWeight.Medium
            ),
            modifier = GlanceModifier.defaultWeight(),
            maxLines = 1
        )
        Text(
            text = value,
            style = TextStyle(
                color = GlanceTheme.colors.primary,
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold
            ),
            maxLines = 1
        )
    }
}

@Composable
private fun HorizontalDivider(colors: MaterialYouWidgetColors) {
    Box(
        modifier = GlanceModifier
            .fillMaxWidth()
            .height(1.dp)
            .background(androidx.glance.unit.ColorProvider(androidx.compose.ui.graphics.Color(colors.track)))
    ) {}
}

private fun formatCompactSteps(steps: Int): String = when {
    steps >= 10000 -> String.format(Locale.US, "%dk", steps / 1000)
    steps >= 1000 -> String.format(Locale.US, "%.1fk", steps / 1000f)
    else -> steps.toString()
}
