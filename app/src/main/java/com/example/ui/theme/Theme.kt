package com.example.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext

private val DarkColorScheme =
  darkColorScheme(
    primary = TikTokPink,
    secondary = TikTokCyan,
    tertiary = TikTokWhite,
    background = TikTokBlack,
    surface = TikTokDarkGray,
    onPrimary = TikTokWhite,
    onSecondary = TikTokBlack,
    onBackground = TikTokWhite,
    onSurface = TikTokWhite,
    surfaceVariant = TikTokGray,
    onSurfaceVariant = TikTokWhite
  )

private val LightColorScheme = DarkColorScheme // Force dark theme for TikTok-inspired UI

@Composable
fun MyApplicationTheme(
  darkTheme: Boolean = true, // Default to dark theme for immersive creator experience
  dynamicColor: Boolean = false, // Disable dynamic colors to maintain brand aesthetic
  content: @Composable () -> Unit,
) {
  val colorScheme = if (darkTheme) DarkColorScheme else DarkColorScheme

  MaterialTheme(colorScheme = colorScheme, typography = Typography, content = content)
}
