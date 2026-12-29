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
import com.example.models.AccentColorOption
import com.example.models.FontMode
import com.example.models.ThemeMode

@Immutable
data class SuperWhisperExtras(
    val isDark: Boolean,
    val surfaceElevated: Color,
    val surfaceHigh: Color,
    val tableHeader: Color,
    val outlineSubtle: Color,
    val accentTerracotta: Color,
    val accentTerracottaContainer: Color,
    val textTertiary: Color,
    val statusReady: Color,
    val statusReadyContainer: Color,
    val statusStop: Color,
    val statusStopContainer: Color,
    val statusWarning: Color,
    val statusWarningContainer: Color,
)

private val LightExtras = SuperWhisperExtras(
    isDark = false,
    surfaceElevated = PaperSurfaceSubtle,
    surfaceHigh = PaperTableHeader,
    tableHeader = PaperTableHeader,
    outlineSubtle = PaperOutlineSubtle,
    accentTerracotta = TerracottaLight,
    accentTerracottaContainer = TerracottaContainerLight,
    textTertiary = InkTertiaryLight,
    statusReady = EmeraldReadyLight,
    statusReadyContainer = EmeraldContainerLight,
    statusStop = CrimsonStopLight,
    statusStopContainer = CrimsonContainerLight,
    statusWarning = AmberWarnLight,
    statusWarningContainer = AmberContainerLight,
)

private val DarkExtras = SuperWhisperExtras(
    isDark = true,
    surfaceElevated = WarmDarkSurfaceSubtle,
    surfaceHigh = WarmDarkTableHeader,
    tableHeader = WarmDarkTableHeader,
    outlineSubtle = WarmDarkOutlineSubtle,
    accentTerracotta = TerracottaDark,
    accentTerracottaContainer = TerracottaContainerDark,
    textTertiary = InkTertiaryDark,
    statusReady = EmeraldReadyDark,
    statusReadyContainer = EmeraldContainerDark,
    statusStop = CrimsonStopDark,
    statusStopContainer = CrimsonContainerDark,
    statusWarning = AmberWarnDark,
    statusWarningContainer = AmberContainerDark,
)

val LocalSuperWhisperExtras = staticCompositionLocalOf { LightExtras }

private val LightColorScheme = lightColorScheme(
    primary = TerracottaLight,
    onPrimary = Color.White,
    primaryContainer = TerracottaContainerLight,
    onPrimaryContainer = InkPrimaryLight,
    secondary = InkPrimaryLight,
    onSecondary = PaperBackground,
    secondaryContainer = PaperSurfaceSubtle,
    onSecondaryContainer = InkPrimaryLight,
    tertiary = EmeraldReadyLight,
    onTertiary = Color.White,
    background = PaperBackground,
    onBackground = InkPrimaryLight,
    surface = PaperSurface,
    onSurface = InkPrimaryLight,
    surfaceVariant = PaperSurfaceSubtle,
    onSurfaceVariant = InkSecondaryLight,
    outline = PaperOutline,
    outlineVariant = PaperOutlineSubtle,
    error = CrimsonStopLight,
    onError = Color.White,
    errorContainer = CrimsonContainerLight,
    onErrorContainer = CrimsonStopLight,
)

private val DarkColorScheme = darkColorScheme(
    primary = TerracottaDark,
    onPrimary = WarmDarkBackground,
    primaryContainer = TerracottaContainerDark,
    onPrimaryContainer = InkPrimaryDark,
    secondary = InkPrimaryDark,
    onSecondary = WarmDarkBackground,
    secondaryContainer = WarmDarkSurfaceSubtle,
    onSecondaryContainer = InkPrimaryDark,
    tertiary = EmeraldReadyDark,
    onTertiary = WarmDarkBackground,
    background = WarmDarkBackground,
    onBackground = InkPrimaryDark,
    surface = WarmDarkSurface,
    onSurface = InkPrimaryDark,
    surfaceVariant = WarmDarkSurfaceSubtle,
    onSurfaceVariant = InkSecondaryDark,
    outline = WarmDarkOutline,
    outlineVariant = WarmDarkOutlineSubtle,
    error = CrimsonStopDark,
    onError = WarmDarkBackground,
    errorContainer = CrimsonContainerDark,
    onErrorContainer = CrimsonStopDark,
)

val SuperWhisperShapes = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp),
)

@Composable
fun SuperWhisperTheme(
    themeMode: ThemeMode = ThemeMode.LIGHT,
    fontMode: FontMode = FontMode.EDITORIAL,
    accentColor: AccentColorOption = AccentColorOption.TERRACOTTA,
    content: @Composable () -> Unit,
) {
    val useDark = when (themeMode) {
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
    }
    val accent = Color(if (useDark) accentColor.darkPrimary else accentColor.lightPrimary)
    val accentContainer = Color(if (useDark) accentColor.darkContainer else accentColor.lightContainer)
    val colorScheme = (if (useDark) DarkColorScheme else LightColorScheme).copy(
        primary = accent,
        primaryContainer = accentContainer,
    )
    val extras = (if (useDark) DarkExtras else LightExtras).copy(
        accentTerracotta = accent,
        accentTerracottaContainer = accentContainer,
    )

    CompositionLocalProvider(LocalSuperWhisperExtras provides extras) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = typographyFor(fontMode),
            shapes = SuperWhisperShapes,
            content = content,
        )
    }
}
