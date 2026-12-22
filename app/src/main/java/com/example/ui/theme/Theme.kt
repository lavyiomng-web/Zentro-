package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

@Immutable
data class SeeklyColors(
  val isDark: Boolean,
  val linkTitle: Color,
  val mutedText: Color,
  val outlineSubtle: Color,
  val greenStatus: Color,
  val greenBg: Color,
  val blueBg: Color,
  val redStatus: Color,
  val redBg: Color,
  val amberStatus: Color,
  val amberBg: Color,
)

private val LightSeeklyColors =
  SeeklyColors(
    isDark = false,
    linkTitle = LightLinkTitle,
    mutedText = LightMutedText,
    outlineSubtle = LightOutlineSubtle,
    greenStatus = LightGreenStatus,
    greenBg = LightGreenBg,
    blueBg = LightBlueBg,
    redStatus = LightRedStatus,
    redBg = LightRedBg,
    amberStatus = LightAmberStatus,
    amberBg = LightAmberBg,
  )

private val DarkSeeklyColors =
  SeeklyColors(
    isDark = true,
    linkTitle = DarkLinkTitle,
    mutedText = DarkMutedText,
    outlineSubtle = DarkOutlineSubtle,
    greenStatus = DarkGreenStatus,
    greenBg = DarkGreenBg,
    blueBg = DarkBlueBg,
    redStatus = DarkRedStatus,
    redBg = DarkRedBg,
    amberStatus = DarkAmberStatus,
    amberBg = DarkAmberBg,
  )

val LocalSeeklyColors = staticCompositionLocalOf { LightSeeklyColors }

private val DarkColorScheme =
  darkColorScheme(
    primary = DarkPrimary,
    onPrimary = Color(0xFF041E49),
    primaryContainer = DarkBlueBg,
    onPrimaryContainer = DarkPrimary,
    secondary = DarkGreenStatus,
    background = DarkBackground,
    onBackground = DarkOnBackground,
    surface = DarkSurface,
    onSurface = DarkOnSurface,
    surfaceVariant = DarkSurfaceVariant,
    onSurfaceVariant = DarkOnSurfaceVariant,
    surfaceContainerHigh = DarkSurfaceContainer,
    surfaceContainer = DarkSurfaceContainer,
    surfaceContainerLow = DarkSurfaceVariant,
    outline = DarkOutline,
    outlineVariant = DarkOutlineSubtle,
    error = DarkRedStatus,
  )

private val LightColorScheme =
  lightColorScheme(
    primary = LightPrimary,
    onPrimary = Color.White,
    primaryContainer = LightBlueBg,
    onPrimaryContainer = LightPrimary,
    secondary = LightGreenStatus,
    background = LightBackground,
    onBackground = LightOnBackground,
    surface = LightSurface,
    onSurface = LightOnSurface,
    surfaceVariant = LightSurfaceVariant,
    onSurfaceVariant = LightOnSurfaceVariant,
    surfaceContainerHigh = LightSurfaceContainer,
    surfaceContainer = LightSurfaceContainer,
    surfaceContainerLow = LightSurfaceVariant,
    outline = LightOutline,
    outlineVariant = LightOutlineSubtle,
    error = LightRedStatus,
  )

@Composable
fun SeeklyTheme(
  darkTheme: Boolean = isSystemInDarkTheme(),
  content: @Composable () -> Unit,
) {
  val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme
  val extendedColors = if (darkTheme) DarkSeeklyColors else LightSeeklyColors

  CompositionLocalProvider(LocalSeeklyColors provides extendedColors) {
    MaterialTheme(
      colorScheme = colorScheme,
      typography = SeeklyTypography,
      content = content,
    )
  }
}

object SeeklyThemeExtras {
  val colors: SeeklyColors
    @Composable get() = LocalSeeklyColors.current
}
