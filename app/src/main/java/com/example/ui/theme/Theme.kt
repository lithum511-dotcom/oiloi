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
data class BlueChatAccents(
    val onlineGreen: Color,
    val onlineContainer: Color,
    val purplePremium: Color,
    val purpleContainer: Color,
    val redAlert: Color,
    val redContainer: Color,
    val cyanGlow: Color,
    val glassSurface: Color,
    val glassBorder: Color,
    val bubbleOutgoingStart: Color,
    val bubbleOutgoingEnd: Color,
    val bubbleIncoming: Color,
    val isDark: Boolean
)

val LocalBlueChatAccents = staticCompositionLocalOf {
    BlueChatAccents(
        onlineGreen = GreenOnline,
        onlineContainer = GreenContainerDark,
        purplePremium = PurplePremium,
        purpleContainer = PurpleContainerDark,
        redAlert = RedAlert,
        redContainer = RedContainerDark,
        cyanGlow = BlueCyanGlow,
        glassSurface = DarkSurfaceElevated.copy(alpha = 0.86f),
        glassBorder = DarkOutlineBright.copy(alpha = 0.45f),
        bubbleOutgoingStart = BlueElectric,
        bubbleOutgoingEnd = PurplePremium,
        bubbleIncoming = DarkSurfaceVariant,
        isDark = true
    )
}

private val DarkColorScheme = darkColorScheme(
    primary = BlueElectric,
    onPrimary = Color.White,
    primaryContainer = BlueContainerDark,
    onPrimaryContainer = BlueBright,
    secondary = PurplePremium,
    onSecondary = Color.White,
    secondaryContainer = PurpleContainerDark,
    onSecondaryContainer = PurpleGlow,
    tertiary = GreenOnline,
    onTertiary = Color.White,
    tertiaryContainer = GreenContainerDark,
    onTertiaryContainer = GreenGlow,
    error = RedAlert,
    onError = Color.White,
    errorContainer = RedContainerDark,
    onErrorContainer = RedGlow,
    background = DarkBg,
    onBackground = DarkTextPrimary,
    surface = DarkSurface,
    onSurface = DarkTextPrimary,
    surfaceVariant = DarkSurfaceVariant,
    onSurfaceVariant = DarkTextSecondary,
    outline = DarkOutline,
    outlineVariant = DarkOutline.copy(alpha = 0.6f)
)

private val LightColorScheme = lightColorScheme(
    primary = BlueElectric,
    onPrimary = Color.White,
    primaryContainer = BlueContainerLight,
    onPrimaryContainer = BlueDeep,
    secondary = PurplePremium,
    onSecondary = Color.White,
    secondaryContainer = PurpleContainerLight,
    onSecondaryContainer = PurplePremium,
    tertiary = GreenOnline,
    onTertiary = Color.White,
    tertiaryContainer = GreenContainerLight,
    onTertiaryContainer = Color(0xFF065F46),
    error = RedAlert,
    onError = Color.White,
    errorContainer = RedContainerLight,
    onErrorContainer = Color(0xFF991B1B),
    background = LightBg,
    onBackground = LightTextPrimary,
    surface = LightSurface,
    onSurface = LightTextPrimary,
    surfaceVariant = LightSurfaceVariant,
    onSurfaceVariant = LightTextSecondary,
    outline = LightOutline,
    outlineVariant = LightOutline.copy(alpha = 0.7f)
)

val BlueChatShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(32.dp)
)

enum class ThemeMode(val label: String) {
    DARK("Dark"),
    LIGHT("Light"),
    SYSTEM("System")
}

@Composable
fun BlueChatTheme(
    themeMode: ThemeMode = ThemeMode.DARK,
    content: @Composable () -> Unit
) {
    val darkTheme = when (themeMode) {
        ThemeMode.DARK -> true
        ThemeMode.LIGHT -> false
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
    }
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme
    val accents = if (darkTheme) {
        BlueChatAccents(
            onlineGreen = GreenGlow,
            onlineContainer = GreenContainerDark,
            purplePremium = PurpleGlow,
            purpleContainer = PurpleContainerDark,
            redAlert = RedGlow,
            redContainer = RedContainerDark,
            cyanGlow = BlueCyanGlow,
            glassSurface = DarkSurfaceElevated.copy(alpha = 0.88f),
            glassBorder = DarkOutlineBright.copy(alpha = 0.45f),
            bubbleOutgoingStart = BlueElectric,
            bubbleOutgoingEnd = Color(0xFF4F46E5),
            bubbleIncoming = DarkSurfaceVariant.copy(alpha = 0.94f),
            isDark = true
        )
    } else {
        BlueChatAccents(
            onlineGreen = GreenOnline,
            onlineContainer = GreenContainerLight,
            purplePremium = PurplePremium,
            purpleContainer = PurpleContainerLight,
            redAlert = RedAlert,
            redContainer = RedContainerLight,
            cyanGlow = BlueBright,
            glassSurface = LightSurface.copy(alpha = 0.94f),
            glassBorder = LightOutlineBright.copy(alpha = 0.55f),
            bubbleOutgoingStart = BlueElectric,
            bubbleOutgoingEnd = Color(0xFF3B5BDB),
            bubbleIncoming = LightSurface.copy(alpha = 0.96f),
            isDark = false
        )
    }

    CompositionLocalProvider(LocalBlueChatAccents provides accents) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = BlueChatTypography,
            shapes = BlueChatShapes,
            content = content
        )
    }
}
