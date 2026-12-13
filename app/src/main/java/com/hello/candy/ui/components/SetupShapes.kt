/**
 * SetupShapes.kt
 *
 * Google Pixel Android 16 Setup Wizard inspired physics animations using Material 3 Expressive
 * shapes and androidx.graphics.shapes.Morph path interpolation:
 * the top shape accelerates down under gravity, compresses the bottom shape like a trampoline
 * with a shared contact glow, morphs on impact, and rebounds back to the top-right apex.
 */
package com.hello.candy.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.toPath
import androidx.compose.material3.toShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Matrix
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.unit.dp
import androidx.graphics.shapes.Morph
import androidx.graphics.shapes.RoundedPolygon
import com.hello.candy.ui.utils.HapticHelper
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.math.PI
import kotlin.math.sin

private fun lerpF(a: Float, b: Float, t: Float): Float = a + (b - a) * t

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
private fun buildMorphPath(
    morph: Morph,
    progress: Float,
    cx: Float,
    cy: Float,
    diameterPx: Float,
    rawPath: Path,
    outPath: Path,
    scaleMatrix: Matrix
) {
    rawPath.rewind()
    morph.toPath(progress = progress.coerceIn(0f, 1f), path = rawPath)
    outPath.rewind()
    outPath.addPath(rawPath)
    scaleMatrix.reset()
    scaleMatrix.scale(x = diameterPx, y = diameterPx)
    outPath.transform(scaleMatrix)
    val c = outPath.getBounds().center
    outPath.translate(Offset(cx - c.x, cy - c.y))
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun PixelMorphBackdrop(
    skipIntro: Boolean = false,
    triggerBounceKey: Int = 0,
    onIntroExpanded: () -> Unit = {},
    onBeat: (Int) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current

    val topPolygons = remember {
        listOf(
            MaterialShapes.Cookie9Sided,
            MaterialShapes.Cookie7Sided,
            MaterialShapes.Clover8Leaf,
            MaterialShapes.Sunny,
            MaterialShapes.Cookie12Sided,
            MaterialShapes.SoftBurst
        )
    }
    val bottomPolygons = remember {
        listOf(
            MaterialShapes.Circle,
            MaterialShapes.Cookie6Sided,
            MaterialShapes.Puffy,
            MaterialShapes.Cookie7Sided,
            MaterialShapes.Clover4Leaf,
            MaterialShapes.Cookie9Sided
        )
    }
    val topMorphs = remember(topPolygons) {
        List(topPolygons.size) { i ->
            Morph(topPolygons[i], topPolygons[(i + 1) % topPolygons.size])
        }
    }
    val bottomMorphs = remember(bottomPolygons) {
        List(bottomPolygons.size) { i ->
            Morph(bottomPolygons[i], bottomPolygons[(i + 1) % bottomPolygons.size])
        }
    }

    val tapChannel = remember { Channel<Unit>(Channel.CONFLATED) }

    LaunchedEffect(triggerBounceKey) {
        if (triggerBounceKey > 0) {
            tapChannel.trySend(Unit)
        }
    }

    var phase by remember { mutableIntStateOf(if (skipIntro) 2 else 0) }
    val seedFall = remember { Animatable(0f) }
    val botIntro = remember { Animatable(if (skipIntro) 1f else 0f) }
    val introClimb = remember { Animatable(if (skipIntro) 1f else 0f) }
    val loopAnim = remember { Animatable(0f) }
    var currentAlt by remember { mutableFloatStateOf(1f) }
    val trampolineDent = remember { Animatable(0f) }
    val topSquash = remember { Animatable(0f) }
    val morphProgress = remember { Animatable(0f) }
    val shimmerAlpha = remember { Animatable(0f) }
    var activePairIndex by remember { mutableIntStateOf(0) }
    var beatCount by remember { mutableIntStateOf(0) }
    var contactXFraction by remember { mutableFloatStateOf(0.64f) }

    LaunchedEffect(skipIntro) {
        if (!skipIntro) {
            phase = 0
            seedFall.snapTo(0f)
            botIntro.snapTo(0f)
            introClimb.snapTo(0f)
            trampolineDent.snapTo(0f)
            topSquash.snapTo(0f)
            beatCount = 0
            activePairIndex = 0
            currentAlt = 1f

            // Phase 0: Seed falls under gravity while bottom hill rises to meet it at t = 800ms
            val seedJob = launch {
                seedFall.animateTo(1f, tween(800, easing = LinearEasing))
            }
            val botJob = launch {
                delay(320L)
                botIntro.animateTo(1f, tween(480, easing = FastOutSlowInEasing))
            }
            seedJob.join()
            botJob.join()

            // Intro Impact #0
            contactXFraction = 0.68f
            onIntroExpanded()
            launch {
                trampolineDent.animateTo(0.65f, tween(110, easing = FastOutSlowInEasing))
                trampolineDent.animateTo(0f, spring(dampingRatio = 0.48f, stiffness = Spring.StiffnessLow))
            }
            launch {
                topSquash.animateTo(0.8f, tween(70))
                topSquash.animateTo(-0.35f, tween(120))
                topSquash.animateTo(0f, spring(dampingRatio = 0.55f, stiffness = Spring.StiffnessMedium))
            }
            launch {
                shimmerAlpha.animateTo(0.50f, tween(130))
                shimmerAlpha.animateTo(0f, tween(520))
            }

            // Phase 1: First rebound climb up to top-right apex while growing to full size
            phase = 1
            introClimb.animateTo(1f, tween(700, easing = LinearEasing))
        } else {
            onIntroExpanded()
        }

        // Phase 2: Continuous Gravity Bounce Loop
        phase = 2
        currentAlt = 1f
        while (true) {
            // 1) Gentle hover at top-right apex (cut short immediately on tap / language change)
            val hangDuration = if (beatCount == 0) 950L else 1100L
            withTimeoutOrNull(hangDuration) {
                val hoverJob = launch {
                    loopAnim.snapTo(0f)
                    loopAnim.animateTo(1f, tween(hangDuration.toInt(), easing = LinearEasing)) {
                        currentAlt = 1f + 0.025f * sin(PI * value).toFloat()
                    }
                }
                tapChannel.receive()
                hoverJob.cancel()
            }
            tapChannel.tryReceive()

            // 2) Gravity fall onto bottom shape (quadratic acceleration: startAlt -> 0f)
            val fallStartAlt = currentAlt
            loopAnim.snapTo(0f)
            var cushionStarted = false
            loopAnim.animateTo(
                targetValue = 1f,
                animationSpec = tween(560, easing = LinearEasing)
            ) {
                val u = value
                currentAlt = fallStartAlt * (1f - u * u)
                if (u >= 0.80f && !cushionStarted) {
                    cushionStarted = true
                    launch {
                        trampolineDent.animateTo(0.42f, tween(110, easing = FastOutSlowInEasing))
                    }
                }
            }
            currentAlt = 0f

            // 3) IMPACT on bottom shape: switch greeting, compress trampoline, squash & morph!
            contactXFraction = 0.64f
            morphProgress.snapTo(0f)
            activePairIndex = beatCount
            beatCount++
            onBeat(beatCount)

            launch {
                morphProgress.animateTo(1f, tween(620, easing = FastOutSlowInEasing))
            }
            launch {
                trampolineDent.animateTo(1f, tween(115, easing = FastOutSlowInEasing))
                trampolineDent.animateTo(0f, spring(dampingRatio = 0.46f, stiffness = Spring.StiffnessLow))
            }
            launch {
                topSquash.animateTo(1f, tween(65))
                topSquash.animateTo(-0.45f, tween(130))
                topSquash.animateTo(0f, spring(dampingRatio = 0.55f, stiffness = Spring.StiffnessMedium))
            }
            launch {
                shimmerAlpha.animateTo(0.54f, tween(110))
                shimmerAlpha.animateTo(0f, tween(520))
            }

            // 4) Gravity rebound climb back up to top-right apex (quadratic deceleration)
            loopAnim.snapTo(0f)
            loopAnim.animateTo(
                targetValue = 1f,
                animationSpec = tween(640, easing = LinearEasing)
            ) {
                val inv = 1f - value
                currentAlt = 1f - inv * inv
            }
            currentAlt = 1f
        }
    }

    val infiniteTransition = rememberInfiniteTransition(label = "pixel_morph_spin")
    val topSpin by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 46000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "top_shape_spin"
    )
    val bottomSpin by infiniteTransition.animateFloat(
        initialValue = 360f,
        targetValue = 0f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 64000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "bottom_shape_spin"
    )

    val shapeColor = MaterialTheme.colorScheme.secondaryContainer
    val shimmerColor = lerp(MaterialTheme.colorScheme.primary, Color.White, 0.45f)

    val rawPath = remember { Path() }
    val drawPath = remember { Path() }
    val scaleMatrix = remember { Matrix() }

    Canvas(
        modifier = modifier
            .fillMaxSize()
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null
            ) {
                HapticHelper.performButtonHaptic(context, haptic)
                tapChannel.trySend(Unit)
            }
    ) {
        val w = size.width
        val h = size.height
        val botIn = botIntro.value
        val dent = trampolineDent.value
        val sq = topSquash.value
        val sAlpha = shimmerAlpha.value

        val p = if (beatCount == 0) 0f else morphProgress.value
        val activeIdxTop = if (beatCount == 0) 0 else activePairIndex % topMorphs.size
        val activeIdxBottom = if (beatCount == 0) 0 else activePairIndex % bottomMorphs.size

        // Shared surface height so collision happens consistently across any screen ratio
        val restSurfaceY = 0.52f * h
        val dentPx = 0.115f * h * dent
        val contactCenter = Offset(contactXFraction * w, restSurfaceY + dentPx * 0.55f)

        // Bottom Trampoline Shape
        if (botIn > 0.005f) {
            val botDiam = 1.76f * w
            val botRestY = restSurfaceY + 0.77f * w
            val botX = 0.34f * w + 0.015f * w * dent
            val botY = lerpF(h + 0.95f * w, botRestY, botIn) + dentPx

            buildMorphPath(
                morph = bottomMorphs[activeIdxBottom],
                progress = p,
                cx = botX,
                cy = botY,
                diameterPx = botDiam,
                rawPath = rawPath,
                outPath = drawPath,
                scaleMatrix = scaleMatrix
            )

            rotate(degrees = bottomSpin, pivot = Offset(botX, botY)) {
                drawPath(path = drawPath, color = shapeColor)
                if (sAlpha > 0.005f) {
                    clipPath(drawPath) {
                        rotate(degrees = -bottomSpin, pivot = Offset(botX, botY)) {
                            drawCircle(
                                brush = Brush.radialGradient(
                                    colors = listOf(shimmerColor.copy(alpha = sAlpha), Color.Transparent),
                                    center = contactCenter,
                                    radius = 0.58f * w
                                ),
                                radius = 0.58f * w,
                                center = contactCenter
                            )
                        }
                    }
                }
            }
        }

        // Top Bouncing Shape
        val fullTopDiam = 0.78f * w
        val fullTopRadius = 0.39f * w
        val apexX = 0.82f * w
        val apexY = 0.13f * h
        val hitX = 0.64f * w
        val hitY = restSurfaceY + 0.045f * h - fullTopRadius - 10.dp.toPx()

        val topX: Float
        val topY: Float
        val topDiam: Float
        when (phase) {
            0 -> {
                val u = seedFall.value
                val quad = u * u
                val seedDiam = lerpF(0.14f * w, 0.21f * w, u)
                val seedHitY = restSurfaceY + 0.03f * h - (0.5f * seedDiam) - 8.dp.toPx()
                topX = lerpF(0.50f * w, 0.68f * w, u)
                topY = lerpF(0.45f * h, seedHitY, quad)
                topDiam = seedDiam
            }
            1 -> {
                val u = introClimb.value
                val decel = 1f - (1f - u) * (1f - u)
                val seedEndDiam = 0.21f * w
                val seedHitY = restSurfaceY + 0.03f * h - (0.5f * seedEndDiam) - 8.dp.toPx()
                topX = lerpF(0.68f * w, apexX, decel)
                topY = lerpF(seedHitY, apexY, decel)
                topDiam = lerpF(seedEndDiam, fullTopDiam, decel)
            }
            else -> {
                val alt = currentAlt
                topX = lerpF(hitX, apexX, alt)
                topY = lerpF(hitY, apexY, alt)
                topDiam = fullTopDiam
            }
        }

        val topRot = topSpin + (if (phase == 0) 60f * seedFall.value else 60f)

        buildMorphPath(
            morph = topMorphs[activeIdxTop],
            progress = p,
            cx = topX,
            cy = topY,
            diameterPx = topDiam,
            rawPath = rawPath,
            outPath = drawPath,
            scaleMatrix = scaleMatrix
        )

        withTransform({
            scale(scaleX = 1f + 0.08f * sq, scaleY = 1f - 0.08f * sq, pivot = Offset(topX, topY))
            rotate(degrees = topRot, pivot = Offset(topX, topY))
        }) {
            drawPath(path = drawPath, color = shapeColor)
            if (sAlpha > 0.005f) {
                clipPath(drawPath) {
                    rotate(degrees = -topRot, pivot = Offset(topX, topY)) {
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(shimmerColor.copy(alpha = sAlpha), Color.Transparent),
                                center = contactCenter,
                                radius = 0.50f * w
                            ),
                            radius = 0.50f * w,
                            center = contactCenter
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun ShapeIconBadge(
    icon: ImageVector,
    polygon: RoundedPolygon,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()
    val shape = polygon.toShape()

    val scale = remember { Animatable(0f) }
    val rotation = remember { Animatable(-40f) }
    val jump = remember { Animatable(0f) }

    LaunchedEffect(polygon) {
        scale.snapTo(0f)
        rotation.snapTo(-40f)
        launch {
            scale.animateTo(1f, spring(dampingRatio = 0.45f, stiffness = Spring.StiffnessLow))
        }
        launch {
            rotation.animateTo(0f, spring(dampingRatio = 0.55f, stiffness = Spring.StiffnessLow))
        }
    }

    Box(
        modifier = modifier
            .size(64.dp)
            .graphicsLayer {
                scaleX = scale.value
                scaleY = scale.value
                rotationZ = rotation.value
                translationY = jump.value
            }
            .clip(shape)
            .background(MaterialTheme.colorScheme.primaryContainer)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null
            ) {
                HapticHelper.performButtonHaptic(context, haptic)
                scope.launch {
                    jump.animateTo(-16f, tween(120, easing = FastOutSlowInEasing))
                    jump.animateTo(0f, spring(dampingRatio = 0.4f, stiffness = Spring.StiffnessMedium))
                }
            },
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onPrimaryContainer,
            modifier = Modifier.size(30.dp)
        )
    }
}
