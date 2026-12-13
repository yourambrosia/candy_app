/**
 * PeriodToggleGroup.kt
 *
 * Android 16 Material 3 Expressive connected squishy button group for switching
 * Day / Week / Month views with width morphing, corner rounding, and spring bounce.
 */
package com.hello.candy.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInParent
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.hello.candy.ui.utils.HapticHelper
import kotlinx.coroutines.launch
import kotlin.math.abs

@Composable
fun PeriodToggleGroup(
    selectedPeriodIdx: Int,
    onPeriodSelected: (Int) -> Unit,
    tabsList: List<String>,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()

    val itemLefts = remember(tabsList.size) { FloatArray(tabsList.size) }
    val itemRights = remember(tabsList.size) { FloatArray(tabsList.size) }
    val pressScales = remember(tabsList.size) { List(tabsList.size) { Animatable(1f) } }
    val currentSelected by rememberUpdatedState(selectedPeriodIdx)
    val currentOnSelected by rememberUpdatedState(onPeriodSelected)

    fun hitPeriodIndex(x: Float): Int? {
        for (i in tabsList.indices) {
            if (x >= itemLefts[i] && x <= itemRights[i]) return i
        }
        var bestIdx: Int? = null
        var bestDist = Float.MAX_VALUE
        for (i in tabsList.indices) {
            if (itemRights[i] > itemLefts[i]) {
                val d = abs(x - (itemLefts[i] + itemRights[i]) * 0.5f)
                if (d < bestDist) {
                    bestDist = d
                    bestIdx = i
                }
            }
        }
        return bestIdx
    }

    Row(
        modifier = modifier.pointerInput(tabsList.size) {
            awaitEachGesture {
                val down = awaitFirstDown(requireUnconsumed = false)
                var moved = false
                while (true) {
                    val event = awaitPointerEvent()
                    val change = event.changes.firstOrNull { it.id == down.id } ?: break
                    if (!change.pressed) {
                        if (!moved) {
                            val tapped = hitPeriodIndex(change.position.x)
                            if (tapped != null) {
                                HapticHelper.performTopBarHaptic(context, haptic)
                                scope.launch {
                                    pressScales[tapped].snapTo(0.88f)
                                    pressScales[tapped].animateTo(1f, spring(dampingRatio = 0.45f, stiffness = Spring.StiffnessMedium))
                                }
                                currentOnSelected(tapped)
                            }
                        }
                        break
                    }
                    if (abs(change.position.x - down.position.x) > viewConfiguration.touchSlop * 0.6f) {
                        moved = true
                        change.consume()
                    }
                    if (moved) {
                        val hovered = hitPeriodIndex(change.position.x)
                        if (hovered != null && hovered != currentSelected) {
                            HapticHelper.performTopBarHaptic(context, haptic)
                            currentOnSelected(hovered)
                        }
                    }
                }
            }
        },
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        tabsList.forEachIndexed { index, period ->
            val isSelected = selectedPeriodIdx == index
            val pressScale = pressScales[index]

            val itemWidth by animateDpAsState(
                targetValue = if (isSelected) 54.dp else 38.dp,
                animationSpec = spring(dampingRatio = 0.55f, stiffness = Spring.StiffnessMediumLow),
                label = "period_w_$index"
            )
            val itemHeight by animateDpAsState(
                targetValue = if (isSelected) 38.dp else 32.dp,
                animationSpec = spring(dampingRatio = 0.55f, stiffness = Spring.StiffnessMediumLow),
                label = "period_h_$index"
            )
            val cornerRadius by animateDpAsState(
                targetValue = if (isSelected) 9.dp else 16.dp,
                animationSpec = spring(dampingRatio = 0.6f, stiffness = Spring.StiffnessMedium),
                label = "period_c_$index"
            )
            val bgColor by animateColorAsState(
                targetValue = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceContainerHigh,
                animationSpec = tween(200),
                label = "period_bg_$index"
            )
            val fgColor by animateColorAsState(
                targetValue = if (isSelected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                animationSpec = tween(200),
                label = "period_fg_$index"
            )

            val shape = RoundedCornerShape(cornerRadius)

            Box(
                modifier = Modifier
                    .onGloballyPositioned { coords ->
                        val pos = coords.positionInParent()
                        itemLefts[index] = pos.x
                        itemRights[index] = pos.x + coords.size.width
                    }
                    .width(itemWidth)
                    .height(itemHeight)
                    .graphicsLayer {
                        scaleX = pressScale.value
                        scaleY = pressScale.value
                    }
                    .clip(shape)
                    .background(bgColor),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = period,
                    color = fgColor,
                    fontWeight = FontWeight.Bold,
                    style = MaterialTheme.typography.labelLarge
                )
            }
        }
    }
}
