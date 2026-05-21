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

private val DarkColorScheme =
  darkColorScheme(
    primary = NeonPurple,
    secondary = NeonCyan,
    tertiary = NeonPink,
    background = DeepObsidian,
    surface = SlateSurface,
    onPrimary = Color.White,
    onSecondary = DeepObsidian,
    onTertiary = Color.White,
    onBackground = WarmSilver,
    onSurface = WarmSilver,
    surfaceVariant = SlateCard,
    onSurfaceVariant = SoftSilver
  )

private val LightColorScheme =
  darkColorScheme( // We want to enforce dark theme look as it fits a high end audio player!
    primary = NeonPurple,
    secondary = NeonCyan,
    tertiary = NeonPink,
    background = DeepObsidian,
    surface = SlateSurface,
    onPrimary = Color.White,
    onSecondary = DeepObsidian,
    onTertiary = Color.White,
    onBackground = WarmSilver,
    onSurface = WarmSilver,
    surfaceVariant = SlateCard,
    onSurfaceVariant = SoftSilver
  )

@Composable
fun MyApplicationTheme(
  darkTheme: Boolean = true, // Force dark theme by default
  dynamicColor: Boolean = false, // Disable dynamic colors to present your handcraft neon aesthetic
  content: @Composable () -> Unit,
) {
  val colorScheme =
    when {
      dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
        val context = LocalContext.current
        if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
      }

      darkTheme -> DarkColorScheme
      else -> LightColorScheme
    }

  MaterialTheme(colorScheme = colorScheme, typography = Typography, content = content)
}
