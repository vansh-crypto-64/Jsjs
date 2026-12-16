package com.example.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val Nova3DDarkColorScheme =
  darkColorScheme(
    primary = NovaBlue,
    onPrimary = Color.White,
    primaryContainer = NovaBlue.copy(alpha = 0.22f),
    onPrimaryContainer = TextPrimary,
    secondary = NovaCyan,
    onSecondary = Color.Black,
    background = StudioBgDeep,
    onBackground = TextPrimary,
    surface = StudioPanelDark,
    onSurface = TextPrimary,
    surfaceVariant = StudioPanelMid,
    onSurfaceVariant = TextSecondary,
    outline = StudioBorder,
    outlineVariant = StudioBorderSubtle,
    error = AxisRed,
    onError = Color.White,
  )

@Composable
fun Nova3DTheme(content: @Composable () -> Unit) {
  MaterialTheme(
    colorScheme = Nova3DDarkColorScheme,
    typography = StudioTypography,
    content = content,
  )
}
