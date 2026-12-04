package com.example.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext

private val DarkColorScheme = darkColorScheme(
    primary = InkDarkPrimary,
    onPrimary = Color.White,
    primaryContainer = Color(0xFF1E3A8A),
    onPrimaryContainer = Color(0xFFDCE6FF),
    secondary = InkDarkSecondary,
    onSecondary = Color.Black,
    secondaryContainer = Color(0xFF422006),
    onSecondaryContainer = Color(0xFFFEF3C7),
    tertiary = InkDarkTertiary,
    background = InkDarkBg,
    onBackground = Color(0xFFF1F5F9),
    surface = InkDarkSurface,
    onSurface = Color(0xFFF1F5F9),
    surfaceVariant = InkDarkSurfaceHigh,
    onSurfaceVariant = Color(0xFF94A3B8),
    surfaceContainerHigh = InkDarkSurfaceHigh
)

private val LightColorScheme = lightColorScheme(
    primary = InkLightPrimary,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFDBEAFE),
    onPrimaryContainer = Color(0xFF1E3A8A),
    secondary = InkLightSecondary,
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFFEF3C7),
    onSecondaryContainer = Color(0xFF78350F),
    tertiary = InkLightTertiary,
    background = InkLightBg,
    onBackground = Color(0xFF0F172A),
    surface = InkLightSurface,
    onSurface = Color(0xFF0F172A),
    surfaceVariant = InkLightSurfaceHigh,
    onSurfaceVariant = Color(0xFF64748B),
    surfaceContainerHigh = InkLightSurfaceHigh
)

@Composable
fun InkBookTheme(
    themeSetting: String = "SYSTEM",
    content: @Composable () -> Unit
) {
    val isSystemDark = isSystemInDarkTheme()
    val isDark = when (themeSetting) {
        "DARK" -> true
        "LIGHT" -> false
        else -> isSystemDark
    }

    val colorScheme = if (isDark) DarkColorScheme else LightColorScheme

    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        content = content
    )
}
