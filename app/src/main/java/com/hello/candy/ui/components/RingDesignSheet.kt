/**
 * RingDesignSheet.kt
 *
 * Material 3 Expressive bottom sheet for customizing the home step progress ring
 * with a live animated preview, one-tap presets, tip styles, and fine-tuning sliders.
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
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.material3.toShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.graphics.shapes.RoundedPolygon
import com.hello.candy.R
import com.hello.candy.ui.IndicatorStyle
import com.hello.candy.ui.MainViewModel
import com.hello.candy.ui.utils.HapticHelper
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.roundToInt

private data class RingPreset(
    val titleRes: Int,
    val amp: Float,
    val freq: Float,
    val stroke: Float,
    val style: IndicatorStyle,
    val polygon: RoundedPolygon
)

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun RingDesignSheet(
    viewModel: MainViewModel,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    val waveAmp by viewModel.waveAmplitude.collectAsState()
    val waveFreq by viewModel.waveFrequency.collectAsState()
    val waveRes by viewModel.waveResolution.collectAsState()
    val ringStrokeWidth by viewModel.ringStrokeWidth.collectAsState()
    val indicatorStyle by viewModel.indicatorStyle.collectAsState()

    val presets = remember {
        listOf(
            RingPreset(
                titleRes = R.string.ring_preset_candy,
                amp = 5f,
                freq = 17f,
                stroke = 7f,
                style = IndicatorStyle.FLOWER_THUMB,
                polygon = MaterialShapes.Sunny
            ),
            RingPreset(
                titleRes = R.string.ring_preset_pulse,
                amp = 8f,
                freq = 26f,
                stroke = 6f,
                style = IndicatorStyle.FLOWER_THUMB,
                polygon = MaterialShapes.Cookie9Sided
            ),
            RingPreset(
                titleRes = R.string.ring_preset_bold,
                amp = 11f,
                freq = 12f,
                stroke = 10f,
                style = IndicatorStyle.WAVY_THUMB,
                polygon = MaterialShapes.Clover4Leaf
            ),
            RingPreset(
                titleRes = R.string.ring_preset_smooth,
                amp = 0f,
                freq = 17f,
                stroke = 8f,
                style = IndicatorStyle.STATIC_THUMB,
                polygon = MaterialShapes.Circle
            )
        )
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .navigationBarsPadding()
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.ring_design_title),
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = stringResource(R.string.ring_design_subtitle),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Spacer(modifier = Modifier.width(8.dp))
                FilledTonalButton(
                    onClick = {
                        HapticHelper.performButtonHaptic(context, haptic)
                        viewModel.resetRingDesign()
                    },
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Refresh,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = stringResource(R.string.ring_design_reset),
                        style = MaterialTheme.typography.labelLarge
                    )
                }
            }

            // Live animated preview card
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(24.dp),
                color = MaterialTheme.colorScheme.surfaceContainerHigh
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 16.dp),
                    contentAlignment = Alignment.Center
                ) {
                    ExpressiveCircularProgress(
                        progress = { 0.72f },
                        isWalking = true,
                        modifier = Modifier.size(136.dp),
                        color = MaterialTheme.colorScheme.primary,
                        trackColor = MaterialTheme.colorScheme.surfaceVariant,
                        strokeWidth = ringStrokeWidth.dp,
                        amplitude = waveAmp.dp,
                        frequency = waveFreq,
                        resolution = waveRes,
                        indicatorStyle = indicatorStyle
                    )
                    Text(
                        text = "7 200",
                        style = MaterialTheme.typography.titleLarge.copy(fontFeatureSettings = "tnum"),
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }

            // Ready-made styles (2x2 grid)
            Text(
                text = stringResource(R.string.ring_presets_label),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary,
                fontWeight = FontWeight.SemiBold
            )
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                presets.chunked(2).forEach { rowPresets ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        rowPresets.forEach { preset ->
                            val selected = indicatorStyle == preset.style &&
                                abs(waveAmp - preset.amp) < 0.6f &&
                                abs(waveFreq - preset.freq) < 1f &&
                                abs(ringStrokeWidth - preset.stroke) < 0.6f
                            RingPresetTile(
                                preset = preset,
                                selected = selected,
                                onClick = {
                                    HapticHelper.performButtonHaptic(context, haptic)
                                    viewModel.applyRingPreset(
                                        amp = preset.amp,
                                        freq = preset.freq,
                                        stroke = preset.stroke,
                                        style = preset.style
                                    )
                                },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }

            // Tip selector chips
            Text(
                text = stringResource(R.string.ring_tip_label),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary,
                fontWeight = FontWeight.SemiBold
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                val tipOptions = listOf(
                    IndicatorStyle.FLOWER_THUMB to stringResource(R.string.style_flower),
                    IndicatorStyle.WAVY_THUMB to stringResource(R.string.style_wavy),
                    IndicatorStyle.STATIC_THUMB to stringResource(R.string.style_static),
                    IndicatorStyle.GAP to stringResource(R.string.style_none)
                )
                tipOptions.forEach { (style, label) ->
                    val isSelected = indicatorStyle == style
                    val cornerRadius by animateDpAsState(
                        targetValue = if (isSelected) 10.dp else 18.dp,
                        animationSpec = spring(dampingRatio = 0.6f, stiffness = Spring.StiffnessMedium),
                        label = "tipCorner_$style"
                    )
                    val bgColor by animateColorAsState(
                        targetValue = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceContainerHigh,
                        animationSpec = tween(180),
                        label = "tipBg_$style"
                    )
                    val fgColor by animateColorAsState(
                        targetValue = if (isSelected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                        animationSpec = tween(180),
                        label = "tipFg_$style"
                    )
                    val chipScale = remember { Animatable(1f) }

                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(40.dp)
                            .graphicsLayer {
                                scaleX = chipScale.value
                                scaleY = chipScale.value
                            }
                            .clip(RoundedCornerShape(cornerRadius))
                            .background(bgColor)
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null
                            ) {
                                HapticHelper.performButtonHaptic(context, haptic)
                                scope.launch {
                                    chipScale.snapTo(0.92f)
                                    chipScale.animateTo(1f, spring(dampingRatio = 0.48f, stiffness = Spring.StiffnessMedium))
                                }
                                viewModel.updateIndicatorStyle(style)
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = label,
                            color = fgColor,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.padding(horizontal = 4.dp)
                        )
                    }
                }
            }

            // Fine-tuning sliders
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(22.dp),
                color = MaterialTheme.colorScheme.surfaceContainerHigh
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 18.dp, vertical = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    SliderRow(
                        label = stringResource(R.string.ring_wave_height_label),
                        valueText = "${waveAmp.roundToInt()} dp",
                        value = waveAmp,
                        onValueChange = { viewModel.updateWaveAmplitude(it) },
                        onValueChangeFinished = { viewModel.onValueChangeFinished() },
                        valueRange = 0f..14f
                    )
                    SliderRow(
                        label = stringResource(R.string.ring_wave_count_label),
                        valueText = "${waveFreq.roundToInt()}",
                        value = waveFreq,
                        enabled = waveAmp > 0.5f,
                        onValueChange = { viewModel.updateWaveFrequency(it) },
                        onValueChangeFinished = { viewModel.onValueChangeFinished() },
                        valueRange = 8f..36f
                    )
                    SliderRow(
                        label = stringResource(R.string.ring_thickness_label),
                        valueText = "${ringStrokeWidth.roundToInt()} dp",
                        value = ringStrokeWidth,
                        onValueChange = { viewModel.updateRingStrokeWidth(it) },
                        onValueChangeFinished = { viewModel.onValueChangeFinished() },
                        valueRange = 4f..14f
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun RingPresetTile(
    preset: RingPreset,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val scope = rememberCoroutineScope()
    val scale = remember { Animatable(1f) }
    val cornerRadius by animateDpAsState(
        targetValue = if (selected) 14.dp else 22.dp,
        animationSpec = spring(dampingRatio = 0.58f, stiffness = Spring.StiffnessMedium),
        label = "presetCorner"
    )
    val bgColor by animateColorAsState(
        targetValue = if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainerHigh,
        animationSpec = tween(200),
        label = "presetBg"
    )
    val fgColor by animateColorAsState(
        targetValue = if (selected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface,
        animationSpec = tween(200),
        label = "presetFg"
    )
    val dotBg by animateColorAsState(
        targetValue = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceContainerHighest,
        animationSpec = tween(200),
        label = "presetDotBg"
    )
    val badgeShape = preset.polygon.toShape()

    Row(
        modifier = modifier
            .graphicsLayer {
                scaleX = scale.value
                scaleY = scale.value
            }
            .clip(RoundedCornerShape(cornerRadius))
            .background(bgColor)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null
            ) {
                scope.launch {
                    scale.snapTo(0.94f)
                    scale.animateTo(1f, spring(dampingRatio = 0.48f, stiffness = Spring.StiffnessMedium))
                }
                onClick()
            }
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Box(
            modifier = Modifier
                .size(22.dp)
                .clip(badgeShape)
                .background(dotBg)
        )
        Text(
            text = stringResource(preset.titleRes),
            style = MaterialTheme.typography.titleSmall,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            color = fgColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun SliderRow(
    label: String,
    valueText: String,
    value: Float,
    valueRange: ClosedFloatingPointRange<Float>,
    onValueChange: (Float) -> Unit,
    onValueChangeFinished: () -> Unit,
    enabled: Boolean = true
) {
    Column {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                color = if (enabled) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f)
            )
            Text(
                text = valueText,
                style = MaterialTheme.typography.labelLarge.copy(fontFeatureSettings = "tnum"),
                fontWeight = FontWeight.Bold,
                color = if (enabled) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f)
            )
        }
        Slider(
            value = value,
            onValueChange = onValueChange,
            onValueChangeFinished = onValueChangeFinished,
            valueRange = valueRange,
            enabled = enabled
        )
    }
}
