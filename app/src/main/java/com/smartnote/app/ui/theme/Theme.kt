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
    primary = Color(0xFFA5E5CC), onPrimary = Color(0xFF00382D),
    primaryContainer = Color(0xFF164E41), onPrimaryContainer = Color(0xFFBCF5DA),
    secondary = Color(0xFFB0CFC3), secondaryContainer = Color(0xFF264A40),
    onSecondaryContainer = Color(0xFFD0F2E4),
    background = Color(0xFF101816), onBackground = Color(0xFFEAF1ED),
    surface = Color(0xFF101816), onSurface = Color(0xFFEAF1ED),
    surfaceVariant = Color(0xFF24312D), onSurfaceVariant = Color(0xFFB9C9C2),
    surfaceContainer = Color(0xFF1B2723), surfaceContainerHigh = Color(0xFF24312D),
    surfaceContainerHighest = Color(0xFF303F3A), surfaceContainerLow = Color(0xFF17211E),
    outline = Color(0xFF8DA59B), outlineVariant = Color(0xFF394C44),
    tertiary = Color(0xFFFFC487), tertiaryContainer = Color(0xFF59391F),
    onTertiaryContainer = Color(0xFFFFE3C6)
)

private val LightColorScheme = lightColorScheme(
    primary = Color(0xFF116451), onPrimary = Color.White,
    primaryContainer = Color(0xFFD4F2E4), onPrimaryContainer = Color(0xFF083F31),
    secondary = Color(0xFF395F55), secondaryContainer = Color(0xFFD7EBE2),
    onSecondaryContainer = Color(0xFF113F34),
    background = Color(0xFFF7F9F6), onBackground = Color(0xFF172B25),
    surface = Color(0xFFF7F9F6), onSurface = Color(0xFF172B25),
    surfaceVariant = Color(0xFFE8EFEA), onSurfaceVariant = Color(0xFF4C615A),
    surfaceContainer = Color(0xFFEFF4F0), surfaceContainerHigh = Color(0xFFE8EFEA),
    surfaceContainerHighest = Color(0xFFDFE9E3), surfaceContainerLow = Color(0xFFF2F6F3),
    outline = Color(0xFF72867D), outlineVariant = Color(0xFFD7E2DB),
    tertiary = Color(0xFF8A4919), tertiaryContainer = Color(0xFFFFE2C6),
    onTertiaryContainer = Color(0xFF422007)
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
