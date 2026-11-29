package com.onev.translator.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

val Azure500 = Color(0xFF2563EB)
val Azure700 = Color(0xFF1D4ED8)
val Sky400 = Color(0xFF38BDF8)
val Slate50 = Color(0xFFF5F8FC)
val Slate900 = Color(0xFF0B1F3A)

private val LightColors = lightColorScheme(
    primary = Azure700,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFDCEBFF),
    onPrimaryContainer = Color(0xFF062A66),
    secondary = Color(0xFF0891B2),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFD5F4FA),
    onSecondaryContainer = Color(0xFF063B45),
    tertiary = Color(0xFF0EA5E9),
    onTertiary = Color.White,
    background = Slate50,
    surface = Color.White,
    surfaceVariant = Color(0xFFE8F1FF),
    onBackground = Slate900,
    onSurface = Slate900,
    onSurfaceVariant = Color(0xFF52627A),
    outline = Color(0xFFCBD5E1),
)

private val DarkColors = darkColorScheme(
    primary = Color(0xFF60A5FA),
    onPrimary = Color(0xFF061733),
    primaryContainer = Color(0xFF123A73),
    onPrimaryContainer = Color(0xFFDCEBFF),
    secondary = Sky400,
    onSecondary = Color(0xFF06232E),
    secondaryContainer = Color(0xFF0E3A4A),
    onSecondaryContainer = Color(0xFFD5F4FA),
    tertiary = Color(0xFF22D3EE),
    onTertiary = Color(0xFF06232E),
    background = Color(0xFF081426),
    surface = Color(0xFF0E2038),
    surfaceVariant = Color(0xFF152B47),
    onBackground = Color(0xFFE6F1FF),
    onSurface = Color(0xFFE6F1FF),
    onSurfaceVariant = Color(0xFFA9BCD4),
    outline = Color(0xFF33455F),
)

private val BlackColors = darkColorScheme(
    primary = Color(0xFF60A5FA),
    onPrimary = Color.Black,
    primaryContainer = Color(0xFF0D2440),
    onPrimaryContainer = Color(0xFFDCEBFF),
    secondary = Sky400,
    onSecondary = Color.Black,
    secondaryContainer = Color(0xFF0A2E3A),
    onSecondaryContainer = Color(0xFFD5F4FA),
    tertiary = Color(0xFF22D3EE),
    onTertiary = Color.Black,
    background = Color.Black,
    surface = Color(0xFF070B12),
    surfaceVariant = Color(0xFF101826),
    onBackground = Color(0xFFE5E7EB),
    onSurface = Color(0xFFE5E7EB),
    onSurfaceVariant = Color(0xFF9CA3AF),
    outline = Color(0xFF1F2937),
)

private val BlueColors = darkColorScheme(
    primary = Sky400,
    onPrimary = Color(0xFF04182F),
    primaryContainer = Color(0xFF0C3A6B),
    onPrimaryContainer = Color(0xFFE0F2FE),
    secondary = Color(0xFF818CF8),
    onSecondary = Color(0xFF0B1120),
    secondaryContainer = Color(0xFF1E3A8A),
    onSecondaryContainer = Color(0xFFE0E7FF),
    tertiary = Color(0xFF22D3EE),
    onTertiary = Color(0xFF04182F),
    background = Color(0xFF041229),
    surface = Color(0xFF0A2240),
    surfaceVariant = Color(0xFF12335F),
    onBackground = Color(0xFFE0F2FE),
    onSurface = Color(0xFFE0F2FE),
    onSurfaceVariant = Color(0xFFA5C9E8),
    outline = Color(0xFF2A4C75),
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
