/**
 * PeriodToggleGroup.kt
 *
 * Segmented pill toggle for switching Day / Week / Month periods.
 */
package com.hello.candy.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.hello.candy.ui.utils.HapticHelper

@Composable
fun PeriodToggleGroup(
    selectedPeriodIdx: Int,
    onPeriodSelected: (Int) -> Unit,
    tabsList: List<String>,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val tabWidth = 44.dp
    val tabWidthPx = with(LocalDensity.current) { tabWidth.toPx() }
    val pillOffsetAnim = remember { Animatable(selectedPeriodIdx * tabWidthPx) }

    LaunchedEffect(selectedPeriodIdx) {
        pillOffsetAnim.animateTo(
            targetValue = selectedPeriodIdx * tabWidthPx,
            animationSpec = tween(durationMillis = 250)
        )
    }

    Box(
        modifier = modifier
            .clip(CircleShape)
            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
            .padding(3.dp)
            .width(tabWidth * 3)
    ) {
        Box(
            modifier = Modifier
                .graphicsLayer {
                    translationX = pillOffsetAnim.value
                }
                .size(width = tabWidth, height = 32.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.primary)
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            tabsList.forEachIndexed { index, period ->
                val isSelected = selectedPeriodIdx == index
                Box(
                    modifier = Modifier
                        .width(tabWidth)
                        .height(32.dp)
                        .clip(CircleShape)
                        .clickable {
                            HapticHelper.performTopBarHaptic(context, haptic)
                            onPeriodSelected(index)
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = period,
                        color = if (isSelected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                        fontWeight = FontWeight.Bold,
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
            }
        }
    }
}
