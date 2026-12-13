/**
 * ExpressiveComponents.kt
 *
 * Reusable Android 16 Material 3 Expressive components:
 * - RollingStepCounter: per-digit spring rolling odometer with tabular numerals
 * - MorphIconButton: shape-morphing button with idle spin and tap squish physics
 * - GoalConfettiBurst: radial Material-shape confetti celebration when a goal is reached
 */
package com.hello.candy.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.toPath
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Matrix
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.graphics.shapes.Morph
import androidx.graphics.shapes.RoundedPolygon
import kotlinx.coroutines.launch
import java.util.Locale
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun RollingStepCounter(
    value: Int,
    style: TextStyle,
    color: Color = Color.Unspecified,
    fontWeight: FontWeight? = null,
    formatWithCommas: Boolean = false,
    modifier: Modifier = Modifier
) {
    var prevValue by remember { mutableIntStateOf(value) }
    val increasing = value >= prevValue
    SideEffect { prevValue = value }

    val text = remember(value, formatWithCommas) {
        if (formatWithCommas) String.format(Locale.US, "%,d", value) else value.toString()
    }
    val tabularStyle = remember(style) {
        style.copy(fontFeatureSettings = "tnum")
    }

    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically
    ) {
        text.forEachIndexed { index, ch ->
            val placeFromRight = text.length - 1 - index
            key(placeFromRight) {
                if (!ch.isDigit()) {
                    Text(
                        text = ch.toString(),
                        style = tabularStyle,
                        color = color,
                        fontWeight = fontWeight
                    )
                } else {
                    AnimatedContent(
                        targetState = ch,
                        transitionSpec = {
                            val dir = if (increasing) 1 else -1
                            (slideInVertically(
                                spring(dampingRatio = 0.68f, stiffness = Spring.StiffnessMediumLow)
                            ) { h -> h * dir } + fadeIn(tween(160))).togetherWith(
                                slideOutVertically(
                                    spring(dampingRatio = 0.75f, stiffness = Spring.StiffnessMediumLow)
                                ) { h -> -h * dir } + fadeOut(tween(130))
                            )
                        },
                        label = "digit_$placeFromRight"
                    ) { digit ->
                        Text(
                            text = digit.toString(),
                            style = tabularStyle,
                            color = color,
                            fontWeight = fontWeight
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun MorphIconButton(
    toggled: Boolean,
    onClick: () -> Unit,
    icon: ImageVector,
    toggledIcon: ImageVector = icon,
    restingPolygon: RoundedPolygon = MaterialShapes.Cookie9Sided,
    toggledPolygon: RoundedPolygon = MaterialShapes.Square,
    containerColor: Color = MaterialTheme.colorScheme.secondaryContainer,
    toggledContainerColor: Color = MaterialTheme.colorScheme.primaryContainer,
    contentColor: Color = MaterialTheme.colorScheme.onSecondaryContainer,
    toggledContentColor: Color = MaterialTheme.colorScheme.onPrimaryContainer,
    size: Dp = 48.dp,
    iconSize: Dp = 23.dp,
    contentDescription: String? = null,
    modifier: Modifier = Modifier
) {
    val scope = rememberCoroutineScope()
    val morph = remember(restingPolygon, toggledPolygon) {
        Morph(restingPolygon, toggledPolygon)
    }
    val morphProgress by animateFloatAsState(
        targetValue = if (toggled) 1f else 0f,
        animationSpec = spring(dampingRatio = 0.52f, stiffness = Spring.StiffnessLow),
        label = "btn_morph"
    )
    val bgColor by animateColorAsState(
        targetValue = if (toggled) toggledContainerColor else containerColor,
        animationSpec = tween(220),
        label = "btn_bg"
    )
    val fgColor by animateColorAsState(
        targetValue = if (toggled) toggledContentColor else contentColor,
        animationSpec = tween(220),
        label = "btn_fg"
    )

    val tapBounce = remember { Animatable(1f) }
    val tapSpin = remember { Animatable(0f) }

    val infiniteTransition = rememberInfiniteTransition(label = "morph_btn_idle")
    val idleSpin by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 28000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "morph_btn_spin"
    )

    val rawPath = remember { Path() }
    val drawPath = remember { Path() }
    val scaleMatrix = remember { Matrix() }

    Box(
        modifier = modifier
            .size(size)
            .graphicsLayer {
                scaleX = tapBounce.value
                scaleY = tapBounce.value
            }
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null
            ) {
                scope.launch {
                    tapBounce.snapTo(0.84f)
                    tapBounce.animateTo(1f, spring(dampingRatio = 0.42f, stiffness = Spring.StiffnessMedium))
                }
                scope.launch {
                    tapSpin.animateTo(
                        tapSpin.value + 40f,
                        spring(dampingRatio = 0.55f, stiffness = Spring.StiffnessLow)
                    )
                }
                onClick()
            },
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val d = this.size.minDimension
            val cx = this.size.width / 2f
            val cy = this.size.height / 2f

            rawPath.rewind()
            morph.toPath(progress = morphProgress.coerceIn(0f, 1f), path = rawPath)
            drawPath.rewind()
            drawPath.addPath(rawPath)
            scaleMatrix.reset()
            scaleMatrix.scale(x = d, y = d)
            drawPath.transform(scaleMatrix)
            val boundsCenter = drawPath.getBounds().center
            drawPath.translate(Offset(cx - boundsCenter.x, cy - boundsCenter.y))

            val rot = (idleSpin + tapSpin.value) * (1f - morphProgress)
            rotate(degrees = rot, pivot = Offset(cx, cy)) {
                drawPath(path = drawPath, color = bgColor)
            }
        }

        AnimatedContent(
            targetState = toggled,
            transitionSpec = {
                (scaleIn(spring(dampingRatio = 0.6f, stiffness = Spring.StiffnessMedium)) + fadeIn(tween(150)))
                    .togetherWith(scaleOut(tween(100)) + fadeOut(tween(100)))
            },
            label = "morph_btn_icon"
        ) { isToggled ->
            Icon(
                imageVector = if (isToggled) toggledIcon else icon,
                contentDescription = contentDescription,
                tint = fgColor,
                modifier = Modifier.size(iconSize)
            )
        }
    }
}

private data class ConfettiParticle(
    val angleRad: Float,
    val speedFactor: Float,
    val sizeDp: Float,
    val spinDir: Float,
    val basePath: Path,
    val colorIndex: Int
)

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun GoalConfettiBurst(
    burstKey: Int,
    modifier: Modifier = Modifier
) {
    val progress = remember { Animatable(1f) }

    LaunchedEffect(burstKey) {
        if (burstKey > 0) {
            progress.snapTo(0f)
            progress.animateTo(1f, tween(durationMillis = 1350, easing = FastOutSlowInEasing))
        }
    }

    val particles = remember {
        val shapes = listOf(
            MaterialShapes.Pill,
            MaterialShapes.Sunny,
            MaterialShapes.Gem,
            MaterialShapes.Clover4Leaf,
            MaterialShapes.Cookie9Sided,
            MaterialShapes.Clover8Leaf,
            MaterialShapes.Circle
        )
        val unitPaths = shapes.map { poly ->
            Morph(poly, poly).toPath(0f, Path())
        }
        List(14) { i ->
            val angleDeg = (i * (360f / 14f)) - 90f + (if (i % 2 == 0) 8f else -8f)
            val speed = 0.72f + ((i * 37) % 10) * 0.045f
            val sizeDp = 12f + ((i * 5) % 11)
            val spinDir = if (i % 2 == 0) 1f else -1f
            ConfettiParticle(
                angleRad = (angleDeg * PI / 180.0).toFloat(),
                speedFactor = speed,
                sizeDp = sizeDp,
                spinDir = spinDir,
                basePath = unitPaths[i % unitPaths.size],
                colorIndex = i % 4
            )
        }
    }

    val palette = listOf(
        MaterialTheme.colorScheme.primary,
        MaterialTheme.colorScheme.secondary,
        MaterialTheme.colorScheme.primaryContainer,
        MaterialTheme.colorScheme.secondaryContainer
    )

    val workPath = remember { Path() }
    val scaleMatrix = remember { Matrix() }

    Canvas(modifier = modifier.fillMaxSize()) {
        if (burstKey == 0 || progress.value >= 0.995f) return@Canvas

        val t = progress.value
        val inv = 1f - t
        val radialProgress = 1f - inv * inv
        val alpha = (1f - t * t).coerceIn(0f, 1f)
        val partScale = (1f - t * 0.65f).coerceAtLeast(0.15f)
        val minDim = size.minDimension
        val cx = size.width / 2f
        val cy = size.height / 2f
        val gravityY = 0.14f * minDim * t * t

        particles.forEach { p ->
            val r = (0.18f + 0.36f * radialProgress) * minDim * p.speedFactor
            val px = cx + cos(p.angleRad) * r
            val py = cy + sin(p.angleRad) * r + gravityY
            val sizePx = p.sizeDp.dp.toPx() * partScale

            workPath.rewind()
            workPath.addPath(p.basePath)
            scaleMatrix.reset()
            scaleMatrix.scale(x = sizePx, y = sizePx)
            workPath.transform(scaleMatrix)
            val boundsCenter = workPath.getBounds().center
            workPath.translate(Offset(px - boundsCenter.x, py - boundsCenter.y))

            val color = palette[p.colorIndex].copy(alpha = alpha)
            rotate(degrees = t * 260f * p.spinDir, pivot = Offset(px, py)) {
                drawPath(path = workPath, color = color)
            }
        }
    }
}
