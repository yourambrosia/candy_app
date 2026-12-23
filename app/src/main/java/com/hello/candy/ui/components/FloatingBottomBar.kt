/**
 * FloatingBottomBar.kt
 *
 * Floating pill-shaped Material 3 Expressive navigation bar with scroll-reactive hide/show,
 * spring-expanding active pill, and shaped jumping icon badges.
 */
package com.hello.candy.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.toShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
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

data class TabItem(val title: String, val icon: ImageVector)

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun FloatingBottomBar(
    tabs: List<TabItem>,
    selectedTab: Int,
    onTabSelected: (Int) -> Unit,
    visible: Boolean = true,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()

    val containerColor = MaterialTheme.colorScheme.surfaceContainerHigh
    val selectedBgColor = MaterialTheme.colorScheme.primaryContainer
    val selectedTextColor = MaterialTheme.colorScheme.onPrimaryContainer
    val unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant

    val hideProgress by animateFloatAsState(
        targetValue = if (visible) 0f else 1f,
        animationSpec = spring(dampingRatio = 0.72f, stiffness = Spring.StiffnessMediumLow),
        label = "floating_bar_visibility"
    )

    val tabShapes = remember {
        listOf(
            MaterialShapes.Cookie9Sided,
            MaterialShapes.Sunny,
            MaterialShapes.Clover4Leaf,
            MaterialShapes.Cookie6Sided,
            MaterialShapes.Cookie7Sided,
            MaterialShapes.Gem,
            MaterialShapes.Pentagon
        )
    }
    val tabShapeIndices = remember(tabs.size) {
        MutableList(tabs.size) { i -> mutableIntStateOf(i % tabShapes.size) }
    }

    fun pickRandomShapeForTab(index: Int) {
        val current = tabShapeIndices[index].intValue
        var next = tabShapes.indices.random()
        if (tabShapes.size > 1 && next == current) {
            next = (current + 1 + kotlin.random.Random.nextInt(tabShapes.size - 1)) % tabShapes.size
        }
        tabShapeIndices[index].intValue = next
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 24.dp, vertical = 8.dp)
            .graphicsLayer {
                translationY = hideProgress * 120.dp.toPx()
                val s = 1f - 0.1f * hideProgress
                scaleX = s
                scaleY = s
                alpha = (1f - hideProgress * 1.15f).coerceIn(0f, 1f)
            },
        contentAlignment = Alignment.Center
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .height(62.dp),
            shape = CircleShape,
            color = containerColor,
            tonalElevation = 6.dp,
            shadowElevation = 8.dp
        ) {
            val itemLefts = remember(tabs.size) { FloatArray(tabs.size) }
            val itemRights = remember(tabs.size) { FloatArray(tabs.size) }
            val pressScales = remember(tabs.size) { List(tabs.size) { Animatable(1f) } }
            val tiltCycle = remember { intArrayOf(0, 1, 2, 1, 0, -1, -2, -1) }
            val tiltPhases = remember(tabs.size) { MutableList(tabs.size) { mutableIntStateOf(0) } }
            val currentSelectedTab by rememberUpdatedState(selectedTab)
            val currentOnTabSelected by rememberUpdatedState(onTabSelected)

            fun hitTabIndex(x: Float): Int? {
                for (i in tabs.indices) {
                    if (x >= itemLefts[i] && x <= itemRights[i]) return i
                }
                var bestIdx: Int? = null
                var bestDist = Float.MAX_VALUE
                for (i in tabs.indices) {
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
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 6.dp, vertical = 6.dp)
                    .pointerInput(tabs.size) {
                        awaitEachGesture {
                            val down = awaitFirstDown(requireUnconsumed = false)
                            var moved = false
                            while (true) {
                                val event = awaitPointerEvent()
                                val change = event.changes.firstOrNull { it.id == down.id } ?: break
                                if (!change.pressed) {
                                    if (!moved) {
                                        val tapped = hitTabIndex(change.position.x)
                                        if (tapped != null) {
                                            HapticHelper.performBottomBarHaptic(context, haptic)
                                            scope.launch {
                                                pressScales[tapped].snapTo(0.90f)
                                                pressScales[tapped].animateTo(1f, spring(dampingRatio = 0.45f, stiffness = Spring.StiffnessMedium))
                                            }
                                            if (tapped == currentSelectedTab) {
                                                tiltPhases[tapped].intValue = (tiltPhases[tapped].intValue + 1) % tiltCycle.size
                                            } else {
                                                tiltPhases[tapped].intValue = 0
                                            }
                                            pickRandomShapeForTab(tapped)
                                            currentOnTabSelected(tapped)
                                        }
                                    }
                                    break
                                }
                                if (abs(change.position.x - down.position.x) > viewConfiguration.touchSlop * 0.6f) {
                                    moved = true
                                    change.consume()
                                }
                                if (moved) {
                                    val hovered = hitTabIndex(change.position.x)
                                    if (hovered != null && hovered != currentSelectedTab) {
                                        HapticHelper.performBottomBarHaptic(context, haptic)
                                        pickRandomShapeForTab(hovered)
                                        currentOnTabSelected(hovered)
                                    }
                                }
                            }
                        }
                    },
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceEvenly
            ) {
                tabs.forEachIndexed { index, tab ->
                    val isSelected = selectedTab == index
                    val animatedBgColor by animateColorAsState(
                        targetValue = if (isSelected) selectedBgColor else Color.Transparent,
                        animationSpec = tween(240),
                        label = "tabBg_$index"
                    )
                    val animatedTextColor by animateColorAsState(
                        targetValue = if (isSelected) selectedTextColor else unselectedTextColor,
                        animationSpec = tween(240),
                        label = "tabText_$index"
                    )
                    val horizontalPad by animateDpAsState(
                        targetValue = if (isSelected) 16.dp else 12.dp,
                        animationSpec = spring(dampingRatio = 0.58f, stiffness = Spring.StiffnessMediumLow),
                        label = "tabPad_$index"
                    )

                    val badgeJump = remember { Animatable(0f) }
                    val pressScale = pressScales[index]
                    var tiltPhase by tiltPhases[index]
                    val tiltAngle by animateFloatAsState(
                        targetValue = tiltCycle[tiltPhase] * 22.5f,
                        animationSpec = spring(dampingRatio = 0.48f, stiffness = Spring.StiffnessMedium),
                        label = "tabTilt_$index"
                    )
                    val badgeShape = tabShapes[tabShapeIndices[index].intValue].toShape()

                    LaunchedEffect(isSelected) {
                        if (isSelected) {
                            badgeJump.snapTo(-5f)
                            badgeJump.animateTo(0f, spring(dampingRatio = 0.4f, stiffness = Spring.StiffnessMedium))
                        } else {
                            tiltPhase = 0
                        }
                    }

                    Box(
                        modifier = Modifier
                            .onGloballyPositioned { coords ->
                                val pos = coords.positionInParent()
                                itemLefts[index] = pos.x
                                itemRights[index] = pos.x + coords.size.width
                            }
                            .graphicsLayer {
                                scaleX = pressScale.value
                                scaleY = pressScale.value
                            }
                            .clip(CircleShape)
                            .background(animatedBgColor)
                            .padding(horizontal = horizontalPad, vertical = 9.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            if (isSelected) {
                                Box(
                                    modifier = Modifier
                                        .size(28.dp)
                                        .graphicsLayer {
                                            translationY = badgeJump.value.dp.toPx()
                                            rotationZ = tiltAngle
                                        }
                                        .clip(badgeShape)
                                        .background(MaterialTheme.colorScheme.primary),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = tab.icon,
                                        contentDescription = tab.title,
                                        tint = MaterialTheme.colorScheme.onPrimary,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                            Text(
                                text = tab.title,
                                color = animatedTextColor,
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                            )
                        }
                    }
                }
            }
        }
    }
}
