package com.coctimers.app.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

val ClashGold = Color(0xFFF5A623)
val ClashGoldDim = Color(0xFFB37817)
val DarkBackground = Color(0xFF0F1115)
val DarkSurface = Color(0xFF1A1E26)
val DarkSurfaceVariant = Color(0xFF232834)
val TextPrimary = Color(0xFFF2F4F8)
val TextSecondary = Color(0xFF9AA3B2)

val ColorBuilder = Color(0xFFF5A623)
val ColorLab = Color(0xFF4DA6FF)
val ColorHero = Color(0xFFBB86FC)
val ColorPet = Color(0xFF4CAF50)
val ColorBuilderBase = Color(0xFF26C6DA)

private val CocDarkColorScheme = darkColorScheme(
    primary = ClashGold,
    onPrimary = Color(0xFF1A1300),
    primaryContainer = Color(0xFF3D2C00),
    onPrimaryContainer = ClashGold,
    secondary = ColorLab,
    onSecondary = Color(0xFF001D36),
    background = DarkBackground,
    onBackground = TextPrimary,
    surface = DarkSurface,
    onSurface = TextPrimary,
    surfaceVariant = DarkSurfaceVariant,
    onSurfaceVariant = TextSecondary,
    outline = Color(0xFF313846),
    error = Color(0xFFFF6B6B)
)

@Composable
fun CocTimersTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = CocDarkColorScheme,
        content = content
    )
}
