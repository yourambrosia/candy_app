/**
 * Theme.kt
 * 
 * Defines the overall Material Design theme for the Candy step tracking app,
 * including a complete Pixel-inspired fallback palette and OEM Monet harmonizer
 * so devices with skewed dynamic color schemes still look balanced.
 */
package com.hello.candy.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MotionScheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.core.graphics.ColorUtils
import com.hello.candy.data.AppTheme
import kotlin.math.abs

private val DarkColorScheme = darkColorScheme(
    primary = MdDarkPrimary,
    onPrimary = MdDarkOnPrimary,
    primaryContainer = MdDarkPrimaryContainer,
    onPrimaryContainer = MdDarkOnPrimaryContainer,
    secondary = MdDarkSecondary,
    onSecondary = MdDarkOnSecondary,
    secondaryContainer = MdDarkSecondaryContainer,
    onSecondaryContainer = MdDarkOnSecondaryContainer,
    tertiary = MdDarkPrimary,
    onTertiary = MdDarkOnPrimary,
    tertiaryContainer = MdDarkPrimaryContainer,
    onTertiaryContainer = MdDarkOnPrimaryContainer,
    background = MdDarkBackground,
    onBackground = MdDarkOnBackground,
    surface = MdDarkSurface,
    onSurface = MdDarkOnSurface,
    surfaceVariant = MdDarkSurfaceVariant,
    onSurfaceVariant = MdDarkOnSurfaceVariant,
    surfaceContainerLowest = MdDarkSurfaceContainerLowest,
    surfaceContainerLow = MdDarkSurfaceContainerLow,
    surfaceContainer = MdDarkSurfaceContainer,
    surfaceContainerHigh = MdDarkSurfaceContainerHigh,
    surfaceContainerHighest = MdDarkSurfaceContainerHighest,
    outline = MdDarkOutline,
    outlineVariant = MdDarkOutlineVariant,
    inverseSurface = MdDarkInverseSurface,
    inverseOnSurface = MdDarkInverseOnSurface,
    inversePrimary = MdDarkInversePrimary
)

private val LightColorScheme = lightColorScheme(
    primary = MdLightPrimary,
    onPrimary = MdLightOnPrimary,
    primaryContainer = MdLightPrimaryContainer,
    onPrimaryContainer = MdLightOnPrimaryContainer,
    secondary = MdLightSecondary,
    onSecondary = MdLightOnSecondary,
    secondaryContainer = MdLightSecondaryContainer,
    onSecondaryContainer = MdLightOnSecondaryContainer,
    tertiary = MdLightPrimary,
    onTertiary = MdLightOnPrimary,
    tertiaryContainer = MdLightPrimaryContainer,
    onTertiaryContainer = MdLightOnPrimaryContainer,
    background = MdLightBackground,
    onBackground = MdLightOnBackground,
    surface = MdLightSurface,
    onSurface = MdLightOnSurface,
    surfaceVariant = MdLightSurfaceVariant,
    onSurfaceVariant = MdLightOnSurfaceVariant,
    surfaceContainerLowest = MdLightSurfaceContainerLowest,
    surfaceContainerLow = MdLightSurfaceContainerLow,
    surfaceContainer = MdLightSurfaceContainer,
    surfaceContainerHigh = MdLightSurfaceContainerHigh,
    surfaceContainerHighest = MdLightSurfaceContainerHighest,
    outline = MdLightOutline,
    outlineVariant = MdLightOutlineVariant,
    inverseSurface = MdLightInverseSurface,
    inverseOnSurface = MdLightInverseOnSurface,
    inversePrimary = MdLightInversePrimary
)

private fun hueDistance(h1: Float, h2: Float): Float {
    val d = abs(h1 - h2) % 360f
    return if (d > 180f) 360f - d else d
}

private fun hslColor(h: Float, s: Float, l: Float): Color {
    val normalizedHue = ((h % 360f) + 360f) % 360f
    return Color(ColorUtils.HSLToColor(floatArrayOf(normalizedHue, s.coerceIn(0f, 1f), l.coerceIn(0f, 1f))))
}

private fun harmonizeDynamicColorScheme(raw: ColorScheme, darkTheme: Boolean): ColorScheme {
    val primaryHsl = FloatArray(3)
    val surfHsl = FloatArray(3)
    ColorUtils.colorToHSL(raw.primary.toArgb(), primaryHsl)
    ColorUtils.colorToHSL(raw.surfaceContainerHigh.toArgb(), surfHsl)

    val hPrim = primaryHsl[0]
    val sPrim = primaryHsl[1]
    val lPrim = primaryHsl[2]
    val hSurf = surfHsl[0]
    val sSurf = surfHsl[1]

    val neutralClashes = sSurf > 0.035f && sPrim > 0.08f && hueDistance(hPrim, hSurf) > 42f
    val badDarkPrimary = darkTheme && lPrim < 0.64f
    val badLightPrimary = !darkTheme && lPrim > 0.56f

    if (!neutralClashes && !badDarkPrimary && !badLightPrimary) {
        return raw.copy(
            tertiary = raw.primary,
            onTertiary = raw.onPrimary,
            tertiaryContainer = raw.primaryContainer,
            onTertiaryContainer = raw.onPrimaryContainer
        )
    }

    if (sPrim < 0.06f) {
        return if (darkTheme) DarkColorScheme else LightColorScheme
    }

    return if (darkTheme) {
        val primary = hslColor(hPrim, 0.78f, 0.82f)
        val onPrimary = hslColor(hPrim, 0.65f, 0.17f)
        val primaryContainer = hslColor(hPrim, 0.48f, 0.28f)
        val onPrimaryContainer = hslColor(hPrim, 0.85f, 0.91f)
        raw.copy(
            primary = primary,
            onPrimary = onPrimary,
            primaryContainer = primaryContainer,
            onPrimaryContainer = onPrimaryContainer,
            secondary = hslColor(hPrim, 0.24f, 0.80f),
            onSecondary = hslColor(hPrim, 0.22f, 0.20f),
            secondaryContainer = hslColor(hPrim, 0.22f, 0.28f),
            onSecondaryContainer = hslColor(hPrim, 0.40f, 0.90f),
            tertiary = primary,
            onTertiary = onPrimary,
            tertiaryContainer = primaryContainer,
            onTertiaryContainer = onPrimaryContainer,
            background = hslColor(hPrim, 0.14f, 0.08f),
            onBackground = hslColor(hPrim, 0.16f, 0.90f),
            surface = hslColor(hPrim, 0.14f, 0.08f),
            onSurface = hslColor(hPrim, 0.16f, 0.90f),
            surfaceVariant = hslColor(hPrim, 0.12f, 0.28f),
            onSurfaceVariant = hslColor(hPrim, 0.12f, 0.78f),
            surfaceContainerLowest = hslColor(hPrim, 0.16f, 0.06f),
            surfaceContainerLow = hslColor(hPrim, 0.12f, 0.11f),
            surfaceContainer = hslColor(hPrim, 0.12f, 0.13f),
            surfaceContainerHigh = hslColor(hPrim, 0.11f, 0.17f),
            surfaceContainerHighest = hslColor(hPrim, 0.10f, 0.21f),
            outline = hslColor(hPrim, 0.09f, 0.57f),
            outlineVariant = hslColor(hPrim, 0.11f, 0.28f),
            inverseSurface = hslColor(hPrim, 0.16f, 0.90f),
            inverseOnSurface = hslColor(hPrim, 0.12f, 0.20f),
            inversePrimary = hslColor(hPrim, 0.46f, 0.40f)
        )
    } else {
        val primary = hslColor(hPrim, 0.46f, 0.40f)
        val onPrimary = Color.White
        val primaryContainer = hslColor(hPrim, 0.78f, 0.90f)
        val onPrimaryContainer = hslColor(hPrim, 0.70f, 0.13f)
        raw.copy(
            primary = primary,
            onPrimary = onPrimary,
            primaryContainer = primaryContainer,
            onPrimaryContainer = onPrimaryContainer,
            secondary = hslColor(hPrim, 0.18f, 0.39f),
            onSecondary = Color.White,
            secondaryContainer = hslColor(hPrim, 0.38f, 0.90f),
            onSecondaryContainer = hslColor(hPrim, 0.28f, 0.13f),
            tertiary = primary,
            onTertiary = onPrimary,
            tertiaryContainer = primaryContainer,
            onTertiaryContainer = onPrimaryContainer,
            background = hslColor(hPrim, 0.30f, 0.98f),
            onBackground = hslColor(hPrim, 0.16f, 0.11f),
            surface = hslColor(hPrim, 0.30f, 0.98f),
            onSurface = hslColor(hPrim, 0.16f, 0.11f),
            surfaceVariant = hslColor(hPrim, 0.20f, 0.89f),
            onSurfaceVariant = hslColor(hPrim, 0.12f, 0.29f),
            surfaceContainerLowest = Color.White,
            surfaceContainerLow = hslColor(hPrim, 0.24f, 0.96f),
            surfaceContainer = hslColor(hPrim, 0.20f, 0.94f),
            surfaceContainerHigh = hslColor(hPrim, 0.18f, 0.91f),
            surfaceContainerHighest = hslColor(hPrim, 0.16f, 0.89f),
            outline = hslColor(hPrim, 0.09f, 0.47f),
            outlineVariant = hslColor(hPrim, 0.14f, 0.79f),
            inverseSurface = hslColor(hPrim, 0.12f, 0.20f),
            inverseOnSurface = hslColor(hPrim, 0.24f, 0.95f),
            inversePrimary = hslColor(hPrim, 0.78f, 0.82f)
        )
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun MyApplicationTheme(
    appTheme: AppTheme = AppTheme.SYSTEM,
    dynamicColor: Boolean = true,
    content: @Composable () -> Unit
) {
    val darkTheme = when (appTheme) {
        AppTheme.LIGHT -> false
        AppTheme.DARK -> true
        AppTheme.SYSTEM -> isSystemInDarkTheme()
    }

    val colorScheme = when {
        dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            val context = LocalContext.current
            val raw = if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
            harmonizeDynamicColorScheme(raw, darkTheme)
        }
        darkTheme -> DarkColorScheme
        else -> LightColorScheme
    }

    MaterialTheme(
        colorScheme = colorScheme,
        motionScheme = MotionScheme.expressive(),
        typography = Typography,
        content = content
    )
}
