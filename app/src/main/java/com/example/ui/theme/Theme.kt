package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val DarkColorScheme =
  darkColorScheme(
    primary = EmeraldPrimaryDark,
    onPrimary = Color(0xFF00382B),
    primaryContainer = EmeraldPrimaryContainerDark,
    onPrimaryContainer = Color(0xFFB5F7E3),
    secondary = TealSecondaryDark,
    onSecondary = Color(0xFF06362C),
    secondaryContainer = Color(0xFF1A473D),
    onSecondaryContainer = Color(0xFFCDEEE5),
    tertiary = AmberTertiaryDark,
    onTertiary = Color(0xFF442300),
    tertiaryContainer = Color(0xFF5D3400),
    onTertiaryContainer = Color(0xFFFFE5B8),
    background = DarkBackground,
    onBackground = Color(0xFFE4ECE9),
    surface = DarkSurface,
    onSurface = Color(0xFFE4ECE9),
    surfaceVariant = DarkSurfaceVariant,
    onSurfaceVariant = Color(0xFFB5C4BE),
    outline = DarkOutline,
    error = Color(0xFFF87171),
  )

private val LightColorScheme =
  lightColorScheme(
    primary = EmeraldPrimary,
    onPrimary = Color.White,
    primaryContainer = EmeraldPrimaryContainer,
    onPrimaryContainer = EmeraldOnPrimaryContainer,
    secondary = TealSecondary,
    onSecondary = Color.White,
    secondaryContainer = TealSecondaryContainer,
    onSecondaryContainer = TealOnSecondaryContainer,
    tertiary = AmberTertiary,
    onTertiary = Color.White,
    tertiaryContainer = AmberTertiaryContainer,
    onTertiaryContainer = AmberOnTertiaryContainer,
    background = LightBackground,
    onBackground = InkDark,
    surface = LightSurface,
    onSurface = InkDark,
    surfaceVariant = Color(0xFFE8F0ED),
    onSurfaceVariant = InkMuted,
    outline = LightOutline,
    error = StatusError,
  )

val JsPrintShapes =
  Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
  )

@Composable
fun JsPrintTheme(
  darkTheme: Boolean = isSystemInDarkTheme(),
  content: @Composable () -> Unit,
) {
  val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme

  MaterialTheme(
    colorScheme = colorScheme,
    typography = Typography,
    shapes = JsPrintShapes,
    content = content,
  )
}
