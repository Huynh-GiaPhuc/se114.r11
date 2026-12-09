package com.smartnote.app.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.graphics.Color

private val DarkColorScheme = darkColorScheme(
    primary = Purple80,
    secondary = PurpleGrey80,
    background = Color(0xFF0B0F2B),
    surface = Color(0xFF0B0F2B),
    surfaceVariant = Color(0xFF171C3F),
    onSurface = Color(0xFFF1F5F9),
    onSurfaceVariant = Color(0xFFE1DBEE),
    outline = Color(0xFFBC79FF),
    tertiary = Color(0xFFFF5CA8),
    tertiaryContainer = Color(0xFFFF5CA8),
    onTertiaryContainer = Color(0xFF361023)
)

private val LightColorScheme = lightColorScheme(
    primary = Purple40,
    secondary = PurpleGrey40,
    background = Color.White,
    surface = Color.White,
    surfaceVariant = Color(0xFFF3E8FF),
    outline = Color(0xFF8C38D6),
    tertiary = Color(0xFF785C00),
    tertiaryContainer = Color(0xFFD9B310),
    onTertiaryContainer = Color(0xFF221A00)
)

@Composable
fun SmartNoteTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    dynamicColor: Boolean = true,
    content: @Composable () -> Unit
) {
    val colorScheme = when {
        dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            val context = LocalContext.current
            if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        }
        darkTheme -> DarkColorScheme
        else -> LightColorScheme
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        content = content
    )
}
