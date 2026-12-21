package com.example.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable

private val GlassDarkColorScheme = darkColorScheme(
    primary = CyanRefraction,
    onPrimary = ObsidianBlack,
    primaryContainer = SlateSurface,
    onPrimaryContainer = TextPrimaryLight,
    secondary = VioletPrism,
    onSecondary = ObsidianBlack,
    tertiary = MintCharge,
    onTertiary = ObsidianBlack,
    background = ObsidianBlack,
    onBackground = TextPrimaryLight,
    surface = DeepMidnight,
    onSurface = TextPrimaryLight,
    surfaceVariant = SlateSurface,
    onSurfaceVariant = TextSecondaryLight,
    outline = GlassBorderSubtle,
    error = CoralAlert,
    onError = ObsidianBlack
)

@Composable
fun GlassHomeTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = GlassDarkColorScheme,
        typography = GlassTypography,
        content = content
    )
}
