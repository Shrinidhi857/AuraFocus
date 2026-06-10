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
    primary = EarthyGreenLight,
    onPrimary = DeepMoss,
    primaryContainer = DarkOlive,
    onPrimaryContainer = Bone,
    secondary = MutedForest,
    onSecondary = Bone,
    tertiary = EarthyTan,
    onTertiary = DeepMoss,
    background = DeepMoss,
    onBackground = Bone,
    surface = DeepMoss,
    onSurface = Bone,
    surfaceVariant = DarkOlive,
    onSurfaceVariant = Bone.copy(alpha = 0.7f),
    outline = MutedForest,
    outlineVariant = DarkOlive
)

private val LightColorScheme = lightColorScheme(
    primary = EarthyGreenDark,
    onPrimary = Color.White,
    primaryContainer = EarthyGreenLight.copy(alpha = 0.2f),
    onPrimaryContainer = EarthyGreenDark,
    secondary = EarthyGreenLight,
    onSecondary = Color.Black,
    tertiary = EarthyTan,
    onTertiary = Color.Black,
    background = EarthyCream,
    onBackground = Color.Black,
    surface = Color.White,
    onSurface = Color.Black,
    surfaceVariant = EarthyTan.copy(alpha = 0.3f),
    onSurfaceVariant = Color.Black.copy(alpha = 0.7f),
    outline = EarthyGreenDark.copy(alpha = 0.5f),
    outlineVariant = EarthyTan
)

@Composable
fun AuraFocusTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    dynamicColor: Boolean = false,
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

@Composable
fun MyApplicationTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    dynamicColor: Boolean = false,
    content: @Composable () -> Unit,
) {
    AuraFocusTheme(
        darkTheme = darkTheme,
        dynamicColor = dynamicColor,
        content = content
    )
}
