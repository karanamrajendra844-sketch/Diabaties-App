package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

enum class ThemePreference {
    SYSTEM,
    LIGHT,
    DARK
}

@Immutable
data class SemanticRiskColors(
    val lowForeground: Color,
    val lowBackground: Color,
    val elevatedForeground: Color,
    val elevatedBackground: Color,
    val highForeground: Color,
    val highBackground: Color
)

val LocalRiskColors = staticCompositionLocalOf {
    SemanticRiskColors(
        lowForeground = RiskLowLight,
        lowBackground = RiskLowBgLight,
        elevatedForeground = RiskElevatedLight,
        elevatedBackground = RiskElevatedBgLight,
        highForeground = RiskHighLight,
        highBackground = RiskHighBgLight
    )
}

private val LightColorScheme = lightColorScheme(
    primary = MedicalBluePrimary,
    onPrimary = MedicalBlueOnPrimary,
    primaryContainer = MedicalBlueContainer,
    onPrimaryContainer = MedicalBlueOnContainer,
    secondary = ClinicalCyanSecondary,
    onSecondary = ClinicalCyanOnSecondary,
    secondaryContainer = ClinicalCyanContainer,
    onSecondaryContainer = ClinicalCyanOnContainer,
    tertiary = HealingTealTertiary,
    onTertiary = HealingTealOnTertiary,
    tertiaryContainer = HealingTealContainer,
    onTertiaryContainer = HealingTealOnTertiaryContainer,
    background = LightBackground,
    onBackground = LightOnBackground,
    surface = LightSurface,
    onSurface = LightOnSurface,
    surfaceVariant = LightSurfaceVariant,
    onSurfaceVariant = LightOnSurfaceVariant,
    outline = LightOutline,
    error = MedicalErrorLight,
    onError = Color.White,
    errorContainer = MedicalErrorContainerLight,
    onErrorContainer = MedicalErrorLight
)

private val DarkColorScheme = darkColorScheme(
    primary = DarkMedicalBluePrimary,
    onPrimary = DarkMedicalBlueOnPrimary,
    primaryContainer = DarkMedicalBlueContainer,
    onPrimaryContainer = DarkMedicalBlueOnContainer,
    secondary = DarkClinicalCyanSecondary,
    onSecondary = DarkClinicalCyanOnSecondary,
    secondaryContainer = DarkClinicalCyanContainer,
    onSecondaryContainer = DarkClinicalCyanOnContainer,
    tertiary = DarkHealingTealTertiary,
    onTertiary = DarkHealingTealOnTertiary,
    tertiaryContainer = DarkHealingTealContainer,
    onTertiaryContainer = DarkHealingTealOnContainer,
    background = DarkBackground,
    onBackground = DarkOnBackground,
    surface = DarkSurface,
    onSurface = DarkOnSurface,
    surfaceVariant = DarkSurfaceVariant,
    onSurfaceVariant = DarkOnSurfaceVariant,
    outline = DarkOutline,
    error = MedicalErrorDark,
    onError = Color(0xFF450A0A),
    errorContainer = MedicalErrorContainerDark,
    onErrorContainer = MedicalErrorDark
)

val AppShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun DiabetesScreenTheme(
    themePreference: ThemePreference = ThemePreference.SYSTEM,
    content: @Composable () -> Unit
) {
    val isDark = when (themePreference) {
        ThemePreference.SYSTEM -> isSystemInDarkTheme()
        ThemePreference.LIGHT -> false
        ThemePreference.DARK -> true
    }

    val colorScheme = if (isDark) DarkColorScheme else LightColorScheme
    val riskColors = if (isDark) {
        SemanticRiskColors(
            lowForeground = RiskLowDark,
            lowBackground = RiskLowBgDark,
            elevatedForeground = RiskElevatedDark,
            elevatedBackground = RiskElevatedBgDark,
            highForeground = RiskHighDark,
            highBackground = RiskHighBgDark
        )
    } else {
        SemanticRiskColors(
            lowForeground = RiskLowLight,
            lowBackground = RiskLowBgLight,
            elevatedForeground = RiskElevatedLight,
            elevatedBackground = RiskElevatedBgLight,
            highForeground = RiskHighLight,
            highBackground = RiskHighBgLight
        )
    }

    CompositionLocalProvider(LocalRiskColors provides riskColors) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = AppTypography,
            shapes = AppShapes,
            content = content
        )
    }
}
