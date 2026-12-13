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
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.hello.candy.ui.utils.HapticHelper
import kotlinx.coroutines.launch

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

    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        tabsList.forEachIndexed { index, period ->
            val isSelected = selectedPeriodIdx == index
            val pressScale = remember { Animatable(1f) }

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
                    .width(itemWidth)
                    .height(itemHeight)
                    .graphicsLayer {
                        scaleX = pressScale.value
                        scaleY = pressScale.value
                    }
                    .clip(shape)
                    .background(bgColor)
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null
                    ) {
                        HapticHelper.performTopBarHaptic(context, haptic)
                        scope.launch {
                            pressScale.snapTo(0.88f)
                            pressScale.animateTo(1f, spring(dampingRatio = 0.45f, stiffness = Spring.StiffnessMedium))
                        }
                        onPeriodSelected(index)
                    },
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
