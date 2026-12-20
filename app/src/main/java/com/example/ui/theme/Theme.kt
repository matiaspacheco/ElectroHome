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

@Immutable
data class ElectroHomeExtendedColors(
    val electricalBg: Color,
    val electricalAccent: Color,
    val panelBg: Color,
    val panelAccent: Color,
    val automationBg: Color,
    val automationAccent: Color,
    val docsBg: Color,
    val docsAccent: Color,
    val success: Color,
    val successBg: Color,
    val warning: Color,
    val warningBg: Color,
    val info: Color,
    val infoBg: Color,
    val errorBg: Color,
    val headerStart: Color,
    val headerEnd: Color,
    val subtleBorder: Color,
    val isDark: Boolean
)

val LightExtendedColors = ElectroHomeExtendedColors(
    electricalBg = ModuleElectricalLightBg,
    electricalAccent = ModuleElectricalLightAccent,
    panelBg = ModulePanelLightBg,
    panelAccent = ModulePanelLightAccent,
    automationBg = ModuleAutomationLightBg,
    automationAccent = ModuleAutomationLightAccent,
    docsBg = ModuleDocsLightBg,
    docsAccent = ModuleDocsLightAccent,
    success = StatusSuccess,
    successBg = StatusSuccessBgLight,
    warning = StatusWarning,
    warningBg = StatusWarningBgLight,
    info = StatusInfo,
    infoBg = StatusInfoBgLight,
    errorBg = StatusErrorBgLight,
    headerStart = DeepNavy,
    headerEnd = SteelBlue,
    subtleBorder = LightOutline,
    isDark = false
)

val DarkExtendedColors = ElectroHomeExtendedColors(
    electricalBg = ModuleElectricalDarkBg,
    electricalAccent = ModuleElectricalDarkAccent,
    panelBg = ModulePanelDarkBg,
    panelAccent = ModulePanelDarkAccent,
    automationBg = ModuleAutomationDarkBg,
    automationAccent = ModuleAutomationDarkAccent,
    docsBg = ModuleDocsDarkBg,
    docsAccent = ModuleDocsDarkAccent,
    success = Color(0xFF39E0C5),
    successBg = StatusSuccessBgDark,
    warning = Color(0xFFFFB74D),
    warningBg = StatusWarningBgDark,
    info = Color(0xFF60C8FF),
    infoBg = StatusInfoBgDark,
    errorBg = StatusErrorBgDark,
    headerStart = Color(0xFF0A1B33),
    headerEnd = Color(0xFF12345A),
    subtleBorder = DarkOutline,
    isDark = true
)

val LocalElectroHomeColors = staticCompositionLocalOf { LightExtendedColors }

private val DarkColorScheme = darkColorScheme(
    primary = ElectricCyanBright,
    onPrimary = Color(0xFF061B2E),
    primaryContainer = Color(0xFF10375C),
    onPrimaryContainer = Color(0xFFCDEFF7),
    secondary = Color(0xFF39E0C5),
    onSecondary = Color(0xFF052922),
    secondaryContainer = Color(0xFF0E3833),
    onSecondaryContainer = Color(0xFFBDF5EA),
    tertiary = Color(0xFFFFB74D),
    onTertiary = Color(0xFF2B1900),
    background = DarkBackground,
    onBackground = DarkTextPrimary,
    surface = DarkSurface,
    onSurface = DarkTextPrimary,
    surfaceVariant = DarkSurfaceVariant,
    onSurfaceVariant = DarkTextSecondary,
    surfaceContainerLow = DarkSurface,
    surfaceContainer = DarkSurfaceVariant,
    surfaceContainerHigh = DarkSurfaceHigh,
    outline = DarkOutline,
    outlineVariant = Color(0xFF1D3352),
    error = Color(0xFFF87171),
    onError = Color(0xFF330A0A)
)

private val LightColorScheme = lightColorScheme(
    primary = DeepNavy,
    onPrimary = Color.White,
    primaryContainer = ElectricCyanSoft,
    onPrimaryContainer = DeepNavy,
    secondary = AutomationTurquoiseDark,
    onSecondary = Color.White,
    secondaryContainer = AutomationTurquoiseSoft,
    onSecondaryContainer = Color(0xFF003B32),
    tertiary = StatusWarning,
    onTertiary = Color.White,
    background = LightBackground,
    onBackground = LightTextPrimary,
    surface = LightSurface,
    onSurface = LightTextPrimary,
    surfaceVariant = LightSurfaceVariant,
    onSurfaceVariant = LightTextSecondary,
    surfaceContainerLow = LightSurface,
    surfaceContainer = LightSurfaceVariant,
    surfaceContainerHigh = LightSurfaceHigh,
    outline = LightOutline,
    outlineVariant = Color(0xFFE3EAF4),
    error = StatusError,
    onError = Color.White
)

val ElectroHomeShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

enum class ThemeMode {
    LIGHT, DARK, SYSTEM
}

@Composable
fun ElectroHomeTheme(
    themeMode: ThemeMode = ThemeMode.SYSTEM,
    content: @Composable () -> Unit
) {
    val useDark = when (themeMode) {
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
    }
    val colorScheme = if (useDark) DarkColorScheme else LightColorScheme
    val extendedColors = if (useDark) DarkExtendedColors else LightExtendedColors

    CompositionLocalProvider(LocalElectroHomeColors provides extendedColors) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = AppTypography,
            shapes = ElectroHomeShapes,
            content = content
        )
    }
}

object ElectroHomeThemeExtras {
    val colors: ElectroHomeExtendedColors
        @Composable
        get() = LocalElectroHomeColors.current
}
