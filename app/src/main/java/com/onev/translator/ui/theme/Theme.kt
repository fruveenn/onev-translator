package com.onev.translator.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

val Indigo500 = Color(0xFF6366F1)
val Indigo700 = Color(0xFF4338CA)
val Cyan400 = Color(0xFF22D3EE)
val Slate50 = Color(0xFFF8FAFC)
val Slate900 = Color(0xFF0F172A)

private val LightColors = lightColorScheme(
    primary = Indigo700,
    onPrimary = Color.White,
    secondary = Cyan400,
    onSecondary = Slate900,
    tertiary = Color(0xFF0F766E),
    background = Slate50,
    surface = Color.White,
    surfaceVariant = Color(0xFFEEF2FF),
    onBackground = Slate900,
    onSurface = Slate900,
)

private val DarkColors = darkColorScheme(
    primary = Color(0xFFA5B4FC),
    onPrimary = Color(0xFF1E1B4B),
    secondary = Cyan400,
    onSecondary = Slate900,
    tertiary = Color(0xFF2DD4BF),
    background = Color(0xFF0B1120),
    surface = Color(0xFF111827),
    surfaceVariant = Color(0xFF1E293B),
    onBackground = Color(0xFFE2E8F0),
    onSurface = Color(0xFFE2E8F0),
)

private val BlackColors = darkColorScheme(
    primary = Color(0xFFA5B4FC),
    onPrimary = Color.Black,
    secondary = Cyan400,
    onSecondary = Color.Black,
    background = Color.Black,
    surface = Color(0xFF0A0A0A),
    surfaceVariant = Color(0xFF141414),
    onBackground = Color(0xFFE5E7EB),
    onSurface = Color(0xFFE5E7EB),
)

private val BlueColors = darkColorScheme(
    primary = Color(0xFF38BDF8),
    onPrimary = Color(0xFF082F49),
    secondary = Color(0xFF818CF8),
    onSecondary = Color(0xFF0B1120),
    background = Color(0xFF071633),
    surface = Color(0xFF0C244D),
    surfaceVariant = Color(0xFF12335F),
    onBackground = Color(0xFFE0F2FE),
    onSurface = Color(0xFFE0F2FE),
)

@Composable
fun oneVColorScheme(theme: String): ColorScheme {
    val systemDark = isSystemInDarkTheme()
    return when (theme) {
        "light" -> LightColors
        "dark" -> DarkColors
        "black" -> BlackColors
        "blue" -> BlueColors
        else -> if (systemDark) DarkColors else LightColors
    }
}

@Composable
fun OneVTheme(theme: String = "system", content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = oneVColorScheme(theme),
        content = content,
    )
}
