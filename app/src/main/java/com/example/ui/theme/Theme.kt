package com.example.ui.theme

import android.app.Activity
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.ripple.RippleAlpha
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.LocalRippleConfiguration
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RippleConfiguration
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat

private val VelaLightColorScheme = lightColorScheme(
    primary = VelaPrimaryLight,
    onPrimary = VelaOnPrimaryLight,
    primaryContainer = VelaPrimaryContainerLight,
    onPrimaryContainer = VelaOnPrimaryContainerLight,
    secondary = VelaSecondaryLight,
    onSecondary = VelaOnSecondaryLight,
    secondaryContainer = VelaSecondaryContainerLight,
    onSecondaryContainer = VelaOnSecondaryContainerLight,
    tertiary = VelaTertiaryLight,
    onTertiary = VelaOnTertiaryLight,
    tertiaryContainer = VelaTertiaryContainerLight,
    onTertiaryContainer = VelaOnTertiaryContainerLight,
    error = VelaErrorLight,
    onError = VelaOnErrorLight,
    errorContainer = VelaErrorContainerLight,
    onErrorContainer = VelaOnErrorContainerLight,
    background = VelaSurfaceLight,
    onBackground = VelaOnSurfaceLight,
    surface = VelaSurfaceLight,
    onSurface = VelaOnSurfaceLight,
    surfaceVariant = VelaSurfaceVariantLight,
    onSurfaceVariant = VelaOnSurfaceVariantLight,
    surfaceContainerLowest = VelaSurfaceContainerLowestLight,
    surfaceContainerLow = VelaSurfaceContainerLowLight,
    surfaceContainer = VelaSurfaceContainerLight,
    surfaceContainerHigh = VelaSurfaceContainerHighLight,
    surfaceContainerHighest = VelaSurfaceContainerHighestLight,
    surfaceDim = VelaSurfaceDimLight,
    surfaceBright = VelaSurfaceBrightLight,
    outline = VelaOutlineLight,
    outlineVariant = VelaOutlineVariantLight,
    inverseSurface = VelaInverseSurfaceLight,
    inverseOnSurface = VelaInverseOnSurfaceLight,
    inversePrimary = VelaInversePrimaryLight
)

private val VelaDarkColorScheme = darkColorScheme(
    primary = VelaPrimaryDark,
    onPrimary = VelaOnPrimaryDark,
    primaryContainer = VelaPrimaryContainerDark,
    onPrimaryContainer = VelaOnPrimaryContainerDark,
    secondary = VelaSecondaryDark,
    onSecondary = VelaOnSecondaryDark,
    secondaryContainer = VelaSecondaryContainerDark,
    onSecondaryContainer = VelaOnSecondaryContainerDark,
    tertiary = VelaTertiaryDark,
    onTertiary = VelaOnTertiaryDark,
    tertiaryContainer = VelaTertiaryContainerDark,
    onTertiaryContainer = VelaOnTertiaryContainerDark,
    error = VelaErrorDark,
    onError = VelaOnErrorDark,
    errorContainer = VelaErrorContainerDark,
    onErrorContainer = VelaOnErrorContainerDark,
    background = VelaSurfaceDark,
    onBackground = VelaOnSurfaceDark,
    surface = VelaSurfaceDark,
    onSurface = VelaOnSurfaceDark,
    surfaceVariant = VelaSurfaceVariantDark,
    onSurfaceVariant = VelaOnSurfaceVariantDark,
    surfaceContainerLowest = VelaSurfaceContainerLowestDark,
    surfaceContainerLow = VelaSurfaceContainerLowDark,
    surfaceContainer = VelaSurfaceContainerDark,
    surfaceContainerHigh = VelaSurfaceContainerHighDark,
    surfaceContainerHighest = VelaSurfaceContainerHighestDark,
    surfaceDim = VelaSurfaceDimDark,
    surfaceBright = VelaSurfaceBrightDark,
    outline = VelaOutlineDark,
    outlineVariant = VelaOutlineVariantDark,
    inverseSurface = VelaInverseSurfaceDark,
    inverseOnSurface = VelaInverseOnSurfaceDark,
    inversePrimary = VelaInversePrimaryDark
)

val VelaShapes = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

enum class ThemeMode { LIGHT, DARK, SYSTEM }

val LocalIsGlassTheme = staticCompositionLocalOf { false }
val LocalIsGraphiteTheme = staticCompositionLocalOf { false }

enum class AccentColorVariant(val displayName: String, val swatchHex: Long) {
    ROSE("Rosa", 0xFFFFD8E4),
    LAVENDER("Lavanda", 0xFFE8E0FF),
    CORAL("Coral", 0xFFFFD9D2),
    SAGE("Sálvia", 0xFFD7ECD9),
    GRAPHITE("Grafite", 0xFF2A2A2A)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun VelaTheme(
    themeMode: ThemeMode = ThemeMode.DARK,
    accentVariant: AccentColorVariant = AccentColorVariant.ROSE,
    forceDarkStatusBarIcons: Boolean? = null,
    content: @Composable () -> Unit
) {
    val isDark = when (themeMode) {
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
    }
    val baseScheme = if (isDark) VelaDarkColorScheme else VelaLightColorScheme
    val colorScheme = when (accentVariant) {
        AccentColorVariant.LAVENDER -> if (isDark) {
            baseScheme.copy(
                primary = LavenderPrimaryDark,
                onPrimary = LavenderOnPrimaryDark,
                primaryContainer = LavenderPrimaryContainerDark,
                onPrimaryContainer = LavenderOnPrimaryContainerDark,
                secondary = LavenderSecondaryDark,
                secondaryContainer = LavenderSecondaryContainerDark,
                onSecondaryContainer = LavenderOnSecondaryContainerDark,
                background = LavenderSurfaceDark,
                surface = LavenderSurfaceDark,
                surfaceVariant = LavenderSurfaceHighDark,
                surfaceContainerLowest = LavenderSurfaceLowestDark,
                surfaceContainerLow = LavenderSurfaceLowDark,
                surfaceContainer = LavenderSurfaceContainerDark,
                surfaceContainerHigh = LavenderSurfaceHighDark,
                surfaceContainerHighest = LavenderSurfaceHighestDark,
                surfaceDim = LavenderSurfaceLowestDark,
                surfaceBright = LavenderSurfaceHighestDark,
                outlineVariant = LavenderOutlineVariantDark
            )
        } else {
            baseScheme.copy(
                primary = LavenderPrimaryLight,
                onPrimary = LavenderOnPrimaryLight,
                primaryContainer = LavenderPrimaryContainerLight,
                onPrimaryContainer = LavenderOnPrimaryContainerLight,
                secondary = LavenderSecondaryLight,
                secondaryContainer = LavenderSecondaryContainerLight,
                onSecondaryContainer = LavenderOnSecondaryContainerLight,
                background = LavenderSurfaceLight,
                surface = LavenderSurfaceLight,
                surfaceContainerLowest = LavenderSurfaceLowLight,
                surfaceContainerLow = LavenderSurfaceLowLight,
                surfaceContainer = LavenderSurfaceContainerLight,
                surfaceContainerHigh = LavenderSurfaceHighLight,
                surfaceDim = LavenderSurfaceContainerLight,
                outlineVariant = LavenderOutlineVariantLight
            )
        }
        AccentColorVariant.ROSE -> if (isDark) {
            baseScheme.copy(
                primary = RosePrimaryDark,
                onPrimary = RoseOnPrimaryDark,
                primaryContainer = RosePrimaryContainerDark,
                onPrimaryContainer = RoseOnPrimaryContainerDark,
                secondary = RoseSecondaryDark,
                secondaryContainer = RoseSecondaryContainerDark,
                onSecondaryContainer = RoseOnSecondaryContainerDark,
                background = RoseSurfaceDark,
                surface = RoseSurfaceDark,
                surfaceVariant = RoseSurfaceHighDark,
                surfaceContainerLowest = RoseSurfaceLowestDark,
                surfaceContainerLow = RoseSurfaceLowDark,
                surfaceContainer = RoseSurfaceContainerDark,
                surfaceContainerHigh = RoseSurfaceHighDark,
                surfaceContainerHighest = RoseSurfaceHighestDark,
                surfaceDim = RoseSurfaceLowestDark,
                surfaceBright = RoseSurfaceHighestDark,
                outlineVariant = RoseOutlineVariantDark
            )
        } else {
            baseScheme.copy(
                primary = RosePrimaryLight,
                onPrimary = RoseOnPrimaryLight,
                primaryContainer = RosePrimaryContainerLight,
                onPrimaryContainer = RoseOnPrimaryContainerLight,
                secondary = RoseSecondaryLight,
                secondaryContainer = RoseSecondaryContainerLight,
                onSecondaryContainer = RoseOnSecondaryContainerLight,
                background = RoseSurfaceLight,
                surface = RoseSurfaceLight,
                surfaceContainerLowest = RoseSurfaceLowLight,
                surfaceContainerLow = RoseSurfaceLowLight,
                surfaceContainer = RoseSurfaceContainerLight,
                surfaceContainerHigh = RoseSurfaceHighLight,
                surfaceDim = RoseSurfaceContainerLight,
                outlineVariant = RoseOutlineVariantLight
            )
        }
        AccentColorVariant.SAGE -> if (isDark) {
            baseScheme.copy(
                primary = SagePrimaryDark,
                onPrimary = SageOnPrimaryDark,
                primaryContainer = SagePrimaryContainerDark,
                onPrimaryContainer = SageOnPrimaryContainerDark,
                secondary = SageSecondaryDark,
                secondaryContainer = SageSecondaryContainerDark,
                onSecondaryContainer = SageOnSecondaryContainerDark,
                background = SageSurfaceDark,
                surface = SageSurfaceDark,
                surfaceVariant = SageSurfaceHighDark,
                surfaceContainerLowest = SageSurfaceLowestDark,
                surfaceContainerLow = SageSurfaceLowDark,
                surfaceContainer = SageSurfaceContainerDark,
                surfaceContainerHigh = SageSurfaceHighDark,
                surfaceContainerHighest = SageSurfaceHighestDark,
                surfaceDim = SageSurfaceLowestDark,
                surfaceBright = SageSurfaceHighestDark,
                outlineVariant = SageOutlineVariantDark
            )
        } else {
            baseScheme.copy(
                primary = SagePrimaryLight,
                onPrimary = SageOnPrimaryLight,
                primaryContainer = SagePrimaryContainerLight,
                onPrimaryContainer = SageOnPrimaryContainerLight,
                secondary = SageSecondaryLight,
                secondaryContainer = SageSecondaryContainerLight,
                onSecondaryContainer = SageOnSecondaryContainerLight,
                background = SageSurfaceLight,
                surface = SageSurfaceLight,
                surfaceContainerLowest = SageSurfaceLowLight,
                surfaceContainerLow = SageSurfaceLowLight,
                surfaceContainer = SageSurfaceContainerLight,
                surfaceContainerHigh = SageSurfaceHighLight,
                surfaceDim = SageSurfaceContainerLight,
                outlineVariant = SageOutlineVariantLight
            )
        }
        AccentColorVariant.CORAL -> if (isDark) {
            baseScheme.copy(
                primary = CoralPrimaryDark,
                onPrimary = CoralOnPrimaryDark,
                primaryContainer = CoralPrimaryContainerDark,
                onPrimaryContainer = CoralOnPrimaryContainerDark,
                secondary = CoralSecondaryDark,
                secondaryContainer = CoralSecondaryContainerDark,
                onSecondaryContainer = CoralOnSecondaryContainerDark,
                background = CoralSurfaceDark,
                surface = CoralSurfaceDark,
                surfaceVariant = CoralSurfaceHighDark,
                surfaceContainerLowest = CoralSurfaceLowestDark,
                surfaceContainerLow = CoralSurfaceLowDark,
                surfaceContainer = CoralSurfaceContainerDark,
                surfaceContainerHigh = CoralSurfaceHighDark,
                surfaceContainerHighest = CoralSurfaceHighestDark,
                surfaceDim = CoralSurfaceLowestDark,
                surfaceBright = CoralSurfaceHighestDark,
                outlineVariant = CoralOutlineVariantDark
            )
        } else {
            baseScheme.copy(
                primary = CoralPrimaryLight,
                onPrimary = CoralOnPrimaryLight,
                primaryContainer = CoralPrimaryContainerLight,
                onPrimaryContainer = CoralOnPrimaryContainerLight,
                secondary = CoralSecondaryLight,
                secondaryContainer = CoralSecondaryContainerLight,
                onSecondaryContainer = CoralOnSecondaryContainerLight,
                background = CoralSurfaceLight,
                surface = CoralSurfaceLight,
                surfaceContainerLowest = CoralSurfaceLowLight,
                surfaceContainerLow = CoralSurfaceLowLight,
                surfaceContainer = CoralSurfaceContainerLight,
                surfaceContainerHigh = CoralSurfaceHighLight,
                surfaceDim = CoralSurfaceContainerLight,
                outlineVariant = CoralOutlineVariantLight
            )
        }
        AccentColorVariant.GRAPHITE -> if (isDark) {
            baseScheme.copy(
                primary = GraphitePrimaryDark,
                onPrimary = GraphiteOnPrimaryDark,
                primaryContainer = GraphitePrimaryContainerDark,
                onPrimaryContainer = GraphiteOnPrimaryContainerDark,
                secondary = GraphiteSecondaryDark,
                onSecondary = GraphiteOnSecondaryDark,
                secondaryContainer = GraphiteSecondaryContainerDark,
                onSecondaryContainer = GraphiteOnSecondaryContainerDark,
                background = GraphiteSurfaceDark,
                onBackground = GraphiteOnSurfaceDark,
                surface = GraphiteSurfaceDark,
                onSurface = GraphiteOnSurfaceDark,
                surfaceVariant = GraphiteSurfaceHighDark,
                onSurfaceVariant = GraphiteOnSurfaceVariantDark,
                surfaceContainerLowest = GraphiteSurfaceLowestDark,
                surfaceContainerLow = GraphiteSurfaceLowDark,
                surfaceContainer = GraphiteSurfaceContainerDark,
                surfaceContainerHigh = GraphiteSurfaceHighDark,
                surfaceContainerHighest = GraphiteSurfaceHighestDark,
                surfaceDim = GraphiteSurfaceLowestDark,
                surfaceBright = GraphiteSurfaceHighestDark,
                outline = GraphiteOutlineDark,
                outlineVariant = GraphiteOutlineVariantDark,
                inverseSurface = GraphiteInverseSurfaceDark,
                inverseOnSurface = GraphiteInverseOnSurfaceDark,
                inversePrimary = GraphiteInversePrimaryDark
            )
        } else {
            baseScheme.copy(
                primary = GraphitePrimaryLight,
                onPrimary = GraphiteOnPrimaryLight,
                primaryContainer = GraphitePrimaryContainerLight,
                onPrimaryContainer = GraphiteOnPrimaryContainerLight,
                secondary = GraphiteSecondaryLight,
                secondaryContainer = GraphiteSecondaryContainerLight,
                onSecondaryContainer = GraphiteOnSecondaryContainerLight,
                background = GraphiteSurfaceLight,
                surface = GraphiteSurfaceLight,
                surfaceContainerLowest = GraphiteSurfaceLowLight,
                surfaceContainerLow = GraphiteSurfaceLowLight,
                surfaceContainer = GraphiteSurfaceContainerLight,
                surfaceContainerHigh = GraphiteSurfaceHighLight,
                surfaceDim = GraphiteSurfaceContainerLight,
                outlineVariant = GraphiteOutlineVariantLight
            )
        }
    }

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window ?: return@SideEffect
            val insetsController = WindowCompat.getInsetsController(window, view)
            val lightIcons = forceDarkStatusBarIcons ?: !isDark
            insetsController.isAppearanceLightStatusBars = lightIcons
            insetsController.isAppearanceLightNavigationBars = lightIcons
        }
    }

    val velaRippleConfig = remember(colorScheme.secondary) {
        RippleConfiguration(
            color = colorScheme.secondary,
            rippleAlpha = RippleAlpha(
                pressedAlpha = 0.18f,
                focusedAlpha = 0.12f,
                draggedAlpha = 0.16f,
                hoveredAlpha = 0.08f
            )
        )
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = VelaTypography,
        shapes = VelaShapes
    ) {
        CompositionLocalProvider(
            LocalRippleConfiguration provides velaRippleConfig,
            LocalIsGlassTheme provides false,
            LocalIsGraphiteTheme provides (accentVariant == AccentColorVariant.GRAPHITE && isDark),
            content = content
        )
    }
}

/**
 * Shared darkened, theme-tinted surface palette used consistently across Home, Settings,
 * Onboarding, Tabs, and Search Suggestions in both light and dark modes.
 */
data class VelaScreenTones(
    val isDark: Boolean,
    val screenBackground: androidx.compose.ui.graphics.Color,
    val cardBackground: androidx.compose.ui.graphics.Color,
    val cardHighlight: androidx.compose.ui.graphics.Color,
    val iconWell: androidx.compose.ui.graphics.Color,
    val innerWell: androidx.compose.ui.graphics.Color
)

@Composable
fun rememberVelaScreenTones(): VelaScreenTones {
    val scheme = MaterialTheme.colorScheme
    val isGlass = LocalIsGlassTheme.current
    val isGraphite = LocalIsGraphiteTheme.current
    val isDark = scheme.surface.luminance() < 0.5f
    return remember(scheme, isDark, isGlass, isGraphite) {
        if (isGlass) {
            VelaScreenTones(
                isDark = true,
                screenBackground = androidx.compose.ui.graphics.Color.Black,
                cardBackground = androidx.compose.ui.graphics.Color(0xFF060608),
                cardHighlight = androidx.compose.ui.graphics.Color(0xFF0E0E12),
                iconWell = androidx.compose.ui.graphics.Color(0xFF0B0B0F),
                innerWell = androidx.compose.ui.graphics.Color.Black
            )
        } else if (isGraphite) {
            VelaScreenTones(
                isDark = true,
                screenBackground = GraphiteSurfaceDark,
                cardBackground = GraphiteSurfaceContainerDark,
                cardHighlight = GraphiteSurfaceHighDark,
                iconWell = GraphiteSurfaceHighDark,
                innerWell = GraphiteSurfaceDark
            )
        } else if (isDark) {
            val bg = androidx.compose.ui.graphics.lerp(scheme.surface, scheme.surfaceContainer, 0.42f)
            val card = androidx.compose.ui.graphics.lerp(scheme.surfaceContainerLow, scheme.surfaceContainer, 0.55f)
            val highlight = scheme.surfaceContainerHigh
            VelaScreenTones(
                isDark = true,
                screenBackground = bg,
                cardBackground = card,
                cardHighlight = highlight,
                iconWell = scheme.surfaceContainer,
                innerWell = bg
            )
        } else {
            val bg = androidx.compose.ui.graphics.lerp(scheme.surfaceContainer, scheme.surfaceContainerHigh, 0.45f)
            val card = scheme.surfaceContainerLowest
            val highlight = androidx.compose.ui.graphics.lerp(scheme.surfaceContainerLowest, scheme.secondaryContainer, 0.42f)
            VelaScreenTones(
                isDark = false,
                screenBackground = bg,
                cardBackground = card,
                cardHighlight = highlight,
                iconWell = scheme.surface,
                innerWell = scheme.surface
            )
        }
    }
}
