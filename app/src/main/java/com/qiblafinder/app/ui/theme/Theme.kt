package com.qiblafinder.app.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import com.qiblafinder.app.domain.model.ThemeMode

data class QiblaExtendedColors(
    val bgTop: Color,
    val bgBottom: Color,
    val glassSurface: Color,
    val glassBorder: Color,
    val qiblaGreen: Color,
    val northCrimson: Color,
    val kaabaGold: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val isDark: Boolean
)

val LocalQiblaColors = staticCompositionLocalOf {
    QiblaExtendedColors(
        bgTop = DarkBgTop,
        bgBottom = DarkBgBottom,
        glassSurface = DarkGlassSurface,
        glassBorder = DarkGlassBorder,
        qiblaGreen = QiblaGreenDark,
        northCrimson = NorthCrimsonDark,
        kaabaGold = KaabaGoldLight,
        textPrimary = DarkTextPrimary,
        textSecondary = DarkTextSecondary,
        isDark = true
    )
}

private val DarkColorScheme = darkColorScheme(
    primary = QiblaGreenDark,
    secondary = KaabaGoldLight,
    background = DarkBgTop,
    surface = DarkGlassSurface,
    onPrimary = Color.White,
    onBackground = DarkTextPrimary,
    onSurface = DarkTextPrimary,
    error = NorthCrimsonDark
)

private val LightColorScheme = lightColorScheme(
    primary = QiblaGreenLight,
    secondary = KaabaGold,
    background = LightBgTop,
    surface = LightGlassSurface,
    onPrimary = Color.White,
    onBackground = LightTextPrimary,
    onSurface = LightTextPrimary,
    error = NorthCrimsonLight
)

@Composable
fun QiblaFinderTheme(
    themeMode: ThemeMode = ThemeMode.SYSTEM,
    content: @Composable () -> Unit
) {
    val useDark = when (themeMode) {
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
        ThemeMode.DARK -> true
        ThemeMode.LIGHT -> false
    }

    val extendedColors = if (useDark) {
        QiblaExtendedColors(
            bgTop = DarkBgTop,
            bgBottom = DarkBgBottom,
            glassSurface = DarkGlassSurface,
            glassBorder = DarkGlassBorder,
            qiblaGreen = QiblaGreenDark,
            northCrimson = NorthCrimsonDark,
            kaabaGold = KaabaGoldLight,
            textPrimary = DarkTextPrimary,
            textSecondary = DarkTextSecondary,
            isDark = true
        )
    } else {
        QiblaExtendedColors(
            bgTop = LightBgTop,
            bgBottom = LightBgBottom,
            glassSurface = LightGlassSurface,
            glassBorder = LightGlassBorder,
            qiblaGreen = QiblaGreenLight,
            northCrimson = NorthCrimsonLight,
            kaabaGold = KaabaGold,
            textPrimary = LightTextPrimary,
            textSecondary = LightTextSecondary,
            isDark = false
        )
    }

    CompositionLocalProvider(LocalQiblaColors provides extendedColors) {
        MaterialTheme(
            colorScheme = if (useDark) DarkColorScheme else LightColorScheme,
            typography = QiblaTypography,
            content = content
        )
    }
}
