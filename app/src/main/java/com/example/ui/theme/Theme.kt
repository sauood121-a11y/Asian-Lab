package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val MedicalLightColorScheme = lightColorScheme(
    primary = MedicalPrimary,
    onPrimary = Color.White,
    primaryContainer = MedicalPrimaryContainer,
    onPrimaryContainer = MedicalPrimary,
    secondary = MedicalSecondary,
    onSecondary = Color.White,
    tertiary = MedicalTertiary,
    onTertiary = Color.White,
    background = MedicalBackground,
    onBackground = Color(0xFF1A1C1E),
    surface = MedicalSurface,
    onSurface = Color(0xFF1A1C1E),
    error = AlertRed,
    onError = Color.White
)

private val MedicalDarkColorScheme = darkColorScheme(
    primary = MedicalSecondary,
    onPrimary = Color(0xFF003350),
    primaryContainer = Color(0xFF004B73),
    onPrimaryContainer = Color(0xFFD1E4FF),
    secondary = MedicalTertiary,
    onSecondary = Color(0xFF003550),
    background = Color(0xFF111416),
    onBackground = Color(0xFFE2E2E6),
    surface = Color(0xFF1B1F22),
    onSurface = Color(0xFFE2E2E6),
    error = AlertRed,
    onError = Color.White
)

@Composable
fun MyApplicationTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) {
        MedicalDarkColorScheme
    } else {
        MedicalLightColorScheme
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        content = content
    )
}
