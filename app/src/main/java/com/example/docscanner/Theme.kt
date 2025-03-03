package com.example.docscanner.ui.theme

import android.app.Activity
import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat

// Основные цвета светлой темы
private val LightColorScheme = lightColorScheme(
    primary = Purple80,
    onPrimary = Color.White,
    primaryContainer = PurpleLight,
    onPrimaryContainer = Color.Black,
    secondary = DeepPurpleLight,
    onSecondary = Color.White,
    secondaryContainer = DeepPurpleVeryLight,
    onSecondaryContainer = DeepPurpleDark,
    tertiary = TealLight,
    onTertiary = Color.White,
    tertiaryContainer = TealVeryLight,
    onTertiaryContainer = TealDark,
    background = Color.White,
    onBackground = Color.Black,
    surface = Color.White,
    onSurface = Color.Black,
    error = RedLight,
    onError = Color.White
)

// Основные цвета темной темы
private val DarkColorScheme = darkColorScheme(
    primary = Purple40,
    onPrimary = Color.Black,
    primaryContainer = PurpleDark,
    onPrimaryContainer = Color.White,
    secondary = DeepPurple,
    onSecondary = Color.Black,
    secondaryContainer = DeepPurpleDark,
    onSecondaryContainer = Color.White,
    tertiary = Teal,
    onTertiary = Color.Black,
    tertiaryContainer = TealDark,
    onTertiaryContainer = Color.White,
    background = BackgroundDark,
    onBackground = Color.White,
    surface = SurfaceDark,
    onSurface = Color.White,
    error = RedDark,
    onError = Color.Black
)

@Composable
fun DocScannerTheme(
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

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as Activity).window
            window.statusBarColor = colorScheme.primary.toArgb()
            WindowCompat.getInsetsController(window, view).isAppearanceLightStatusBars = !darkTheme
        }
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        content = content
    )
}