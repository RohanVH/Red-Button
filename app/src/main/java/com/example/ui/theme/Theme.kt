package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val DarkColorScheme = darkColorScheme(
  primary = RedPrimary,
  onPrimary = OnRedPrimary,
  primaryContainer = RedPrimaryContainer,
  onPrimaryContainer = RedOnPrimaryContainer,
  surface = Color(0xFF101111),
  background = Color(0xFF1B1C1C),
  onSurface = Color(0xFFFCF9F8),
  onBackground = Color(0xFFFCF9F8),
  secondary = Secondary,
  onSecondary = OnSecondary,
  secondaryContainer = Color(0xFF3A3A3A),
  onSecondaryContainer = Color(0xFFE2E2E2),
  outline = OutlineColors,
  outlineVariant = OutlineVariantColors
)

private val LightColorScheme = lightColorScheme(
  primary = RedPrimary,
  onPrimary = OnRedPrimary,
  primaryContainer = RedPrimaryContainer,
  onPrimaryContainer = RedOnPrimaryContainer,
  surface = Surface,
  background = Surface,
  onSurface = OnSurface,
  onBackground = OnSurface,
  secondary = Secondary,
  onSecondary = OnSecondary,
  secondaryContainer = SecondaryContainer,
  onSecondaryContainer = OnSecondaryContainer,
  outline = OutlineColors,
  outlineVariant = OutlineVariantColors
)

@Composable
fun MyApplicationTheme(
  darkTheme: Boolean = isSystemInDarkTheme(),
  dynamicColor: Boolean = false, // Set to false to preserve brand-specific red identity
  content: @Composable () -> Unit,
) {
  val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme

  MaterialTheme(
    colorScheme = colorScheme,
    typography = Typography,
    content = content
  )
}
