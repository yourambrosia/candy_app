/**
 * OnboardingScreen.kt
 *
 * First-launch setup wizard matching the Google Pixel Android 16 Setup Wizard choreography:
 * full-bleed morphing shapes welcome with waving hand & cycling multilingual greetings,
 * interactive explanation pages, full customization, and morphing celebration finish screen.
 */
package com.hello.candy.ui

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.DirectionsWalk
import androidx.compose.material.icons.filled.AccessibilityNew
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DonutLarge
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.PauseCircle
import androidx.compose.material.icons.filled.Sensors
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.SwipeLeft
import androidx.compose.material.icons.filled.WavingHand
import androidx.compose.material.icons.filled.Widgets
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.graphics.shapes.RoundedPolygon
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.hello.candy.R
import com.hello.candy.data.AppLanguage
import com.hello.candy.data.AppTheme
import com.hello.candy.data.StepMetrics
import com.hello.candy.ui.components.ExpressiveCircularProgress
import com.hello.candy.ui.components.NumberStepper
import com.hello.candy.ui.components.PixelMorphBackdrop
import com.hello.candy.ui.components.ShapeIconBadge
import com.hello.candy.ui.utils.HapticHelper
import java.util.Locale

private enum class SetupStep {
    WELCOME,
    HOW_IT_WORKS,
    FEATURES,
    THEME,
    RING_STYLE,
    BODY,
    GOAL,
    PERMISSIONS,
    DONE
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun OnboardingScreen(viewModel: MainViewModel) {
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current

    val steps = SetupStep.entries
    var stepIndex by rememberSaveable { mutableIntStateOf(0) }
    val currentStep = steps[stepIndex.coerceIn(0, steps.lastIndex)]

    // Live-applied appearance, language, and ring design states
    val currentTheme by viewModel.theme.collectAsState()
    val currentLanguage by viewModel.language.collectAsState()
    val waveFreq by viewModel.waveFrequency.collectAsState()
    val waveAmp by viewModel.waveAmplitude.collectAsState()
    val waveRes by viewModel.waveResolution.collectAsState()
    val ringStrokeWidth by viewModel.ringStrokeWidth.collectAsState()
    val indicatorStyle by viewModel.indicatorStyle.collectAsState()

    // Wizard-local choices applied together on completion
    val initialHeight by viewModel.userHeightCm.collectAsState()
    val initialWeight by viewModel.userWeightKg.collectAsState()
    val initialToday by viewModel.todayEntry.collectAsState()
    val initialGoalNotif by viewModel.goalNotificationEnabled.collectAsState()
    val initialVibBottom by viewModel.vibrationBottomBar.collectAsState()
    val initialVibTop by viewModel.vibrationTopBar.collectAsState()
    val initialVibButtons by viewModel.vibrationButtons.collectAsState()

    var heightCm by rememberSaveable { mutableIntStateOf(initialHeight) }
    var weightKg by rememberSaveable { mutableIntStateOf(initialWeight) }
    var dailyGoal by rememberSaveable { mutableIntStateOf(initialToday?.goal ?: 6000) }
    var goalNotification by rememberSaveable { mutableStateOf(initialGoalNotif) }

    var showLanguageDialog by remember { mutableStateOf(false) }

    BackHandler(enabled = stepIndex > 0) {
        stepIndex--
    }

    val screenMode = when (currentStep) {
        SetupStep.WELCOME -> 0
        SetupStep.DONE -> 2
        else -> 1
    }

    Surface(
        color = MaterialTheme.colorScheme.background,
        modifier = Modifier.fillMaxSize()
    ) {
        AnimatedContent(
            targetState = screenMode,
            transitionSpec = {
                val dir = if (targetState > initialState) 1 else -1
                (slideInHorizontally(tween(380)) { it * dir / 5 } + fadeIn(tween(380)))
                    .togetherWith(
                        slideOutHorizontally(tween(260)) { -it * dir / 5 } + fadeOut(tween(200))
                    )
            },
            label = "wizard_screen_mode",
            modifier = Modifier.fillMaxSize()
        ) { mode ->
            when (mode) {
                0 -> WelcomeStep(
                    currentLanguage = currentLanguage,
                    onOpenLanguagePicker = { showLanguageDialog = true },
                    onStart = { stepIndex = 1 }
                )

                2 -> DoneStep(
                    onBack = { stepIndex = steps.lastIndex - 1 },
                    onFinish = {
                        viewModel.completeOnboarding(
                            heightCm = heightCm,
                            weightKg = weightKg,
                            goal = dailyGoal,
                            goalNotification = goalNotification,
                            floatingBar = true,
                            vibrationBottomBar = initialVibBottom,
                            vibrationTopBar = initialVibTop,
                            vibrationButtons = initialVibButtons
                        )
                    }
                )

                else -> Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .systemBarsPadding()
                ) {
                    AnimatedContent(
                        targetState = stepIndex,
                        transitionSpec = {
                            val dir = if (targetState > initialState) 1 else -1
                            (slideInHorizontally(tween(350)) { it * dir / 4 } + fadeIn(tween(350)))
                                .togetherWith(
                                    slideOutHorizontally(tween(250)) { -it * dir / 4 } + fadeOut(tween(200))
                                )
                        },
                        label = "setup_wizard_step",
                        modifier = Modifier.weight(1f)
                    ) { targetIdx ->
                        when (steps[targetIdx.coerceIn(1, steps.lastIndex - 1)]) {
                            SetupStep.HOW_IT_WORKS -> PixelSetupPage(
                                icon = Icons.AutoMirrored.Filled.DirectionsWalk,
                                polygon = MaterialShapes.Cookie4Sided,
                                title = stringResource(R.string.onboarding_how_title),
                                subtitle = stringResource(R.string.onboarding_how_subtitle)
                            ) {
                                Column(verticalArrangement = Arrangement.spacedBy(20.dp)) {
                                    FeatureRow(
                                        icon = Icons.Filled.Sensors,
                                        title = stringResource(R.string.onboarding_how_sensor_title),
                                        text = stringResource(R.string.onboarding_how_sensor_text)
                                    )
                                    FeatureRow(
                                        icon = Icons.Filled.DonutLarge,
                                        title = stringResource(R.string.onboarding_how_ring_title),
                                        text = stringResource(R.string.onboarding_how_ring_text)
                                    )
                                    FeatureRow(
                                        icon = Icons.Filled.PauseCircle,
                                        title = stringResource(R.string.onboarding_how_pause_title),
                                        text = stringResource(R.string.onboarding_how_pause_text)
                                    )
                                }
                            }

                            SetupStep.FEATURES -> PixelSetupPage(
                                icon = Icons.Filled.AutoAwesome,
                                polygon = MaterialShapes.Clover4Leaf,
                                title = stringResource(R.string.onboarding_features_title),
                                subtitle = stringResource(R.string.onboarding_features_subtitle)
                            ) {
                                Column(verticalArrangement = Arrangement.spacedBy(20.dp)) {
                                    FeatureRow(
                                        icon = Icons.Filled.SwipeLeft,
                                        title = stringResource(R.string.onboarding_feat_stats_title),
                                        text = stringResource(R.string.onboarding_feat_stats_text)
                                    )
                                    FeatureRow(
                                        icon = Icons.Filled.EmojiEvents,
                                        title = stringResource(R.string.onboarding_feat_trophies_title),
                                        text = stringResource(R.string.onboarding_feat_trophies_text)
                                    )
                                    FeatureRow(
                                        icon = Icons.Filled.Widgets,
                                        title = stringResource(R.string.onboarding_feat_widgets_title),
                                        text = stringResource(R.string.onboarding_feat_widgets_text)
                                    )
                                    FeatureRow(
                                        icon = Icons.Filled.Lock,
                                        title = stringResource(R.string.onboarding_feat_privacy_title),
                                        text = stringResource(R.string.onboarding_feat_privacy_text)
                                    )
                                }
                            }

                            SetupStep.THEME -> PixelSetupPage(
                                icon = Icons.Filled.Palette,
                                polygon = MaterialShapes.Sunny,
                                title = stringResource(R.string.onboarding_theme_title),
                                subtitle = stringResource(R.string.onboarding_theme_subtitle)
                            ) {
                                val themeOptions = listOf(
                                    AppTheme.SYSTEM to stringResource(R.string.theme_system),
                                    AppTheme.LIGHT to stringResource(R.string.theme_light),
                                    AppTheme.DARK to stringResource(R.string.theme_dark)
                                )
                                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    themeOptions.forEach { (themeOption, label) ->
                                        OptionRadioSurface(
                                            label = label,
                                            selected = currentTheme == themeOption,
                                            onClick = { viewModel.setTheme(themeOption) }
                                        )
                                    }
                                }
                            }

                            SetupStep.RING_STYLE -> PixelSetupPage(
                                icon = Icons.Filled.DonutLarge,
                                polygon = MaterialShapes.Cookie6Sided,
                                title = stringResource(R.string.onboarding_ring_title),
                                subtitle = stringResource(R.string.onboarding_ring_subtitle)
                            ) {
                                Box(
                                    modifier = Modifier.fillMaxWidth(),
                                    contentAlignment = Alignment.Center
                                ) {
                                    ExpressiveCircularProgress(
                                        progress = { 0.68f },
                                        isWalking = true,
                                        modifier = Modifier.size(200.dp),
                                        color = MaterialTheme.colorScheme.primary,
                                        trackColor = MaterialTheme.colorScheme.surfaceVariant,
                                        strokeWidth = ringStrokeWidth.dp,
                                        amplitude = waveAmp.dp,
                                        frequency = waveFreq,
                                        resolution = waveRes,
                                        indicatorStyle = IndicatorStyle.WAVY_THUMB
                                    )
                                }

                                Spacer(modifier = Modifier.height(24.dp))

                                val presets = listOf(
                                    Triple(4f, 10f, 7f) to stringResource(R.string.preset_first),
                                    Triple(5f, 17f, 7f) to stringResource(R.string.preset_second),
                                    Triple(7f, 21f, 7f) to stringResource(R.string.preset_third),
                                    Triple(6f, 16f, 9f) to stringResource(R.string.preset_fourth)
                                )
                                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    presets.forEach { (params, label) ->
                                        val (pAmp, pFreq, pStroke) = params
                                        val isSelected = kotlin.math.abs(waveAmp - pAmp) < 0.5f &&
                                            kotlin.math.abs(waveFreq - pFreq) < 0.5f &&
                                            kotlin.math.abs(ringStrokeWidth - pStroke) < 0.5f
                                        OptionRadioSurface(
                                            label = label,
                                            selected = isSelected,
                                            onClick = {
                                                viewModel.applyRingPreset(pAmp, pFreq, pStroke, IndicatorStyle.WAVY_THUMB)
                                            }
                                        )
                                    }
                                }
                            }

                            SetupStep.BODY -> PixelSetupPage(
                                icon = Icons.Filled.AccessibilityNew,
                                polygon = MaterialShapes.Pentagon,
                                title = stringResource(R.string.onboarding_body_title),
                                subtitle = stringResource(R.string.onboarding_body_subtitle)
                            ) {
                                Text(
                                    text = stringResource(R.string.height_setting_title),
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Spacer(modifier = Modifier.height(8.dp))
                                NumberStepper(
                                    value = heightCm,
                                    onValueChange = { heightCm = it },
                                    min = 100,
                                    max = 250,
                                    step = 1,
                                    unit = stringResource(R.string.unit_cm)
                                )
                                val strideCm = (StepMetrics.strideLengthMeters(heightCm) * 100).toInt()
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    text = stringResource(R.string.height_setting_value, heightCm, strideCm),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.fillMaxWidth(),
                                    textAlign = TextAlign.Center
                                )

                                Spacer(modifier = Modifier.height(28.dp))

                                Text(
                                    text = stringResource(R.string.weight_setting_title),
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Spacer(modifier = Modifier.height(8.dp))
                                NumberStepper(
                                    value = weightKg,
                                    onValueChange = { weightKg = it },
                                    min = 25,
                                    max = 300,
                                    step = 1,
                                    unit = stringResource(R.string.unit_kg)
                                )
                            }

                            SetupStep.GOAL -> PixelSetupPage(
                                icon = Icons.Filled.Flag,
                                polygon = MaterialShapes.Gem,
                                title = stringResource(R.string.onboarding_goal_title),
                                subtitle = stringResource(R.string.onboarding_goal_subtitle)
                            ) {
                                Spacer(modifier = Modifier.height(12.dp))
                                NumberStepper(
                                    value = dailyGoal,
                                    onValueChange = { dailyGoal = it },
                                    min = 500,
                                    max = 99999,
                                    step = 500,
                                    unit = stringResource(R.string.onboarding_steps_unit)
                                )

                                Spacer(modifier = Modifier.height(24.dp))

                                val presets = listOf(5000, 8000, 10000)
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterHorizontally)
                                ) {
                                    presets.forEach { preset ->
                                        FilterChip(
                                            selected = dailyGoal == preset,
                                            onClick = {
                                                HapticHelper.performButtonHaptic(context, haptic)
                                                dailyGoal = preset
                                            },
                                            label = {
                                                Text(
                                                    text = "%,d".format(preset).replace(',', ' '),
                                                    style = MaterialTheme.typography.labelLarge
                                                )
                                            }
                                        )
                                    }
                                }
                            }

                            SetupStep.PERMISSIONS -> PermissionsStep(
                                goalNotification = goalNotification,
                                onGoalNotificationChange = { goalNotification = it }
                            )

                            else -> Unit
                        }
                    }

                    // Progress dots indicator for middle setup steps
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 8.dp),
                        horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        for (idx in 1 until steps.lastIndex) {
                            val width by animateDpAsState(
                                targetValue = if (idx == stepIndex) 18.dp else 6.dp,
                                animationSpec = tween(250),
                                label = "step_dot_$idx"
                            )
                            Box(
                                modifier = Modifier
                                    .height(6.dp)
                                    .width(width)
                                    .clip(CircleShape)
                                    .background(
                                        if (idx == stepIndex) {
                                            MaterialTheme.colorScheme.primary
                                        } else {
                                            MaterialTheme.colorScheme.outlineVariant
                                        }
                                    )
                            )
                        }
                    }

                    // Static bottom bar styled after Pixel Setup Wizard
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 24.dp, vertical = 16.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        TextButton(
                            onClick = {
                                HapticHelper.performButtonHaptic(context, haptic)
                                if (stepIndex > 0) stepIndex--
                            }
                        ) {
                            Text(stringResource(R.string.onboarding_back))
                        }

                        Button(
                            onClick = {
                                HapticHelper.performButtonHaptic(context, haptic)
                                if (stepIndex < steps.lastIndex) {
                                    stepIndex++
                                }
                            },
                            shape = RoundedCornerShape(50),
                            contentPadding = PaddingValues(horizontal = 28.dp, vertical = 0.dp),
                            modifier = Modifier.height(48.dp)
                        ) {
                            Text(stringResource(R.string.onboarding_next))
                        }
                    }
                }
            }
        }
    }

    if (showLanguageDialog) {
        LanguageSelectionDialog(
            currentLanguage = currentLanguage,
            onLanguageSelected = {
                viewModel.setLanguage(it)
                showLanguageDialog = false
            },
            onDismiss = { showLanguageDialog = false }
        )
    }
}

@Composable
private fun PixelSetupPage(
    icon: ImageVector,
    polygon: RoundedPolygon,
    title: String,
    subtitle: String,
    content: @Composable () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 24.dp)
    ) {
        Spacer(modifier = Modifier.height(32.dp))
        ShapeIconBadge(icon = icon, polygon = polygon)
        Spacer(modifier = Modifier.height(20.dp))
        Text(
            text = title,
            style = MaterialTheme.typography.headlineLarge.copy(
                fontSize = 34.sp,
                lineHeight = 40.sp
            ),
            fontWeight = FontWeight.Normal,
            color = MaterialTheme.colorScheme.onSurface
        )
        Spacer(modifier = Modifier.height(12.dp))
        Text(
            text = subtitle,
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(modifier = Modifier.height(28.dp))
        content()
        Spacer(modifier = Modifier.height(24.dp))
    }
}

@Composable
private fun FeatureRow(
    icon: ImageVector,
    title: String,
    text: String
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.Top
    ) {
        Box(
            modifier = Modifier
                .size(44.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.surfaceContainerHigh),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(22.dp)
            )
        }
        Spacer(modifier = Modifier.width(16.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = text,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun OptionRadioSurface(
    label: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current

    Surface(
        shape = RoundedCornerShape(20.dp),
        color = if (selected) {
            MaterialTheme.colorScheme.primaryContainer
        } else {
            MaterialTheme.colorScheme.surfaceContainerHigh
        },
        modifier = Modifier
            .fillMaxWidth()
            .clickable {
                HapticHelper.performButtonHaptic(context, haptic)
                onClick()
            }
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            RadioButton(
                selected = selected,
                onClick = {
                    HapticHelper.performButtonHaptic(context, haptic)
                    onClick()
                }
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.bodyLarge,
                color = if (selected) {
                    MaterialTheme.colorScheme.onPrimaryContainer
                } else {
                    MaterialTheme.colorScheme.onSurface
                }
            )
        }
    }
}

@Composable
private fun WavingHandIcon() {
    val infiniteTransition = rememberInfiniteTransition(label = "waving_hand")
    val waveAngle by infiniteTransition.animateFloat(
        initialValue = -16f,
        targetValue = 18f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 380, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "wave_angle"
    )
    Icon(
        imageVector = Icons.Filled.WavingHand,
        contentDescription = null,
        tint = MaterialTheme.colorScheme.onSecondaryContainer,
        modifier = Modifier
            .size(42.dp)
            .graphicsLayer {
                rotationZ = waveAngle
                transformOrigin = TransformOrigin(0.72f, 0.78f)
            }
    )
}

@Composable
private fun WelcomeStep(
    currentLanguage: AppLanguage,
    onOpenLanguagePicker: () -> Unit,
    onStart: () -> Unit
) {
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current

    var controlsVisible by remember { mutableStateOf(false) }
    var beatIndex by remember { mutableIntStateOf(0) }
    var bounceTrigger by remember { mutableIntStateOf(0) }
    var previousLanguage by remember { mutableStateOf(currentLanguage) }

    LaunchedEffect(currentLanguage) {
        if (currentLanguage != previousLanguage) {
            previousLanguage = currentLanguage
            if (controlsVisible) {
                bounceTrigger++
            }
        }
    }

    val isRu = remember(currentLanguage) {
        when (currentLanguage) {
            AppLanguage.RUSSIAN -> true
            AppLanguage.ENGLISH -> false
            AppLanguage.SYSTEM -> Locale.getDefault().language.startsWith("ru")
        }
    }
    val greetings = remember(isRu) {
        if (isRu) {
            listOf("Привет", "Hi there", "こんにちは", "Hola", "Bonjour", "안녕", "Ciao")
        } else {
            listOf("Hi there", "Привет", "こんにちは", "Hola", "Bonjour", "안녕", "Ciao")
        }
    }

    val greetingAlpha by animateFloatAsState(
        targetValue = if (controlsVisible) 1f else 0f,
        animationSpec = tween(350),
        label = "greeting_alpha"
    )
    val leftScale by animateFloatAsState(
        targetValue = if (controlsVisible) 1f else 0f,
        animationSpec = spring(dampingRatio = 0.65f, stiffness = Spring.StiffnessLow),
        label = "left_btn_scale"
    )
    val pillExpand by animateFloatAsState(
        targetValue = if (controlsVisible) 1f else 0f,
        animationSpec = spring(dampingRatio = 0.74f, stiffness = Spring.StiffnessLow),
        label = "pill_expand"
    )
    val pillAlpha by animateFloatAsState(
        targetValue = if (controlsVisible) 1f else 0f,
        animationSpec = tween(200),
        label = "pill_alpha"
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        PixelMorphBackdrop(
            skipIntro = false,
            triggerBounceKey = bounceTrigger,
            onIntroExpanded = { controlsVisible = true },
            onBeat = { beatIndex = it },
            modifier = Modifier.fillMaxSize()
        )

        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 24.dp, vertical = 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier
                    .height(56.dp)
                    .graphicsLayer { alpha = greetingAlpha },
                contentAlignment = Alignment.Center
            ) {
                AnimatedContent(
                    targetState = beatIndex,
                    transitionSpec = {
                        (fadeIn(tween(360)) + slideInVertically(tween(360)) { it / 3 })
                            .togetherWith(
                                fadeOut(tween(200)) + slideOutVertically(tween(200)) { -it / 3 }
                            )
                    },
                    label = "welcome_greeting_cycle"
                ) { beat ->
                    if (beat == 0) {
                        WavingHandIcon()
                    } else {
                        Text(
                            text = greetings[(beat - 1) % greetings.size],
                            style = MaterialTheme.typography.headlineLarge.copy(
                                fontSize = 32.sp,
                                fontWeight = FontWeight.Medium
                            ),
                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(24.dp))

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(64.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    onClick = {
                        HapticHelper.performButtonHaptic(context, haptic)
                        onOpenLanguagePicker()
                    },
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.background,
                    modifier = Modifier
                        .size(56.dp)
                        .graphicsLayer {
                            scaleX = leftScale
                            scaleY = leftScale
                        }
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Filled.Language,
                            contentDescription = stringResource(R.string.language_setting),
                            tint = MaterialTheme.colorScheme.onBackground,
                            modifier = Modifier.size(24.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.width(18.dp))

                BoxWithConstraints(
                    modifier = Modifier
                        .weight(1f)
                        .height(64.dp),
                    contentAlignment = Alignment.CenterEnd
                ) {
                    val currentPillWidth = 64.dp + (maxWidth - 64.dp) * pillExpand.coerceIn(0f, 1f)
                    Surface(
                        onClick = {
                            HapticHelper.performButtonHaptic(context, haptic)
                            onStart()
                        },
                        shape = RoundedCornerShape(50),
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier
                            .width(currentPillWidth)
                            .height(64.dp)
                            .graphicsLayer { alpha = pillAlpha }
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                                contentDescription = stringResource(R.string.onboarding_start),
                                tint = MaterialTheme.colorScheme.onPrimary,
                                modifier = Modifier.size(26.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun PermissionsStep(
    goalNotification: Boolean,
    onGoalNotificationChange: (Boolean) -> Unit
) {
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val lifecycleOwner = LocalLifecycleOwner.current

    val needed = remember {
        buildList {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                add(Manifest.permission.ACTIVITY_RECOGNITION)
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                add(Manifest.permission.POST_NOTIFICATIONS)
            }
        }
    }

    fun readGrantedMap(): Map<String, Boolean> = needed.associateWith { perm ->
        ContextCompat.checkSelfPermission(context, perm) == PackageManager.PERMISSION_GRANTED
    }

    var grantedState by remember { mutableStateOf(readGrantedMap()) }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                grantedState = readGrantedMap()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val launcher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) {
        grantedState = readGrantedMap()
    }

    val missing = needed.filter { grantedState[it] != true }

    PixelSetupPage(
        icon = Icons.Filled.Shield,
        polygon = MaterialShapes.Puffy,
        title = stringResource(R.string.onboarding_permissions_title),
        subtitle = stringResource(R.string.onboarding_permissions_subtitle)
    ) {
        if (needed.isEmpty()) {
            Text(
                text = stringResource(R.string.onboarding_permissions_none),
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                needed.forEach { perm ->
                    val isGranted = grantedState[perm] == true
                    val isActivity = perm == Manifest.permission.ACTIVITY_RECOGNITION
                    val permIcon = if (isActivity) {
                        Icons.AutoMirrored.Filled.DirectionsWalk
                    } else {
                        Icons.Filled.Notifications
                    }
                    val permTitle = if (isActivity) {
                        stringResource(R.string.onboarding_perm_activity_title)
                    } else {
                        stringResource(R.string.onboarding_perm_notifications_title)
                    }
                    val permSubtitle = if (isActivity) {
                        stringResource(R.string.onboarding_perm_activity_subtitle)
                    } else {
                        stringResource(R.string.onboarding_perm_notifications_subtitle)
                    }

                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 18.dp, vertical = 14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = permIcon,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary
                            )
                            Spacer(modifier = Modifier.width(16.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = permTitle,
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = permSubtitle,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            if (isGranted) {
                                Spacer(modifier = Modifier.width(12.dp))
                                Icon(
                                    imageVector = Icons.Filled.CheckCircle,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                    }
                }
            }

            if (missing.isNotEmpty()) {
                Spacer(modifier = Modifier.height(16.dp))
                Button(
                    onClick = {
                        HapticHelper.performButtonHaptic(context, haptic)
                        launcher.launch(missing.toTypedArray())
                    },
                    shape = RoundedCornerShape(50),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(stringResource(R.string.onboarding_grant))
                }
            }
        }

        Spacer(modifier = Modifier.height(20.dp))

        Surface(
            shape = RoundedCornerShape(20.dp),
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
            modifier = Modifier.fillMaxWidth()
        ) {
            SettingsSwitchItem(
                title = stringResource(R.string.goal_notification_setting_title),
                subtitle = stringResource(R.string.goal_notification_setting_subtitle),
                checked = goalNotification,
                onCheckedChange = onGoalNotificationChange
            )
        }
    }
}

@Composable
private fun DoneStep(
    onBack: () -> Unit,
    onFinish: () -> Unit
) {
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        PixelMorphBackdrop(
            skipIntro = true,
            modifier = Modifier.fillMaxSize()
        )

        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 24.dp, vertical = 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = stringResource(R.string.onboarding_done_title),
                style = MaterialTheme.typography.headlineLarge.copy(
                    fontSize = 34.sp,
                    lineHeight = 40.sp
                ),
                fontWeight = FontWeight.Normal,
                textAlign = TextAlign.Center,
                color = MaterialTheme.colorScheme.onSecondaryContainer
            )
            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = stringResource(R.string.onboarding_done_subtitle),
                style = MaterialTheme.typography.bodyLarge,
                textAlign = TextAlign.Center,
                color = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.85f)
            )
            Spacer(modifier = Modifier.height(28.dp))

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(64.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    onClick = {
                        HapticHelper.performButtonHaptic(context, haptic)
                        onBack()
                    },
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.background,
                    modifier = Modifier.size(56.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = stringResource(R.string.onboarding_back),
                            tint = MaterialTheme.colorScheme.onBackground,
                            modifier = Modifier.size(24.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.width(18.dp))

                Surface(
                    onClick = {
                        HapticHelper.performButtonHaptic(context, haptic)
                        onFinish()
                    },
                    shape = RoundedCornerShape(50),
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier
                        .weight(1f)
                        .height(64.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxSize(),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = stringResource(R.string.onboarding_finish),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onPrimary
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onPrimary,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }
            }
        }
    }
}
