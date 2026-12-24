package dev.midnit.centa.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

data class CentaPalette(
    val background: Color,
    val card: Color,
    val cardBorder: Color,
    val surfaceSubtle: Color,
    val primaryInk: Color,
    val inverseInk: Color,
    val mutedText: Color,
    val ringTrack: Color
)

val LightCentaPalette = CentaPalette(
    background = Color(0xFFF2F2F4),
    card = Color(0xFFFFFFFF),
    cardBorder = Color(0xFFE6E6EA),
    surfaceSubtle = Color(0xFFF6F6F8),
    primaryInk = Color(0xFF111113),
    inverseInk = Color(0xFFFFFFFF),
    mutedText = Color(0xFF8A8A90),
    ringTrack = Color(0xFFE8E8EC)
)

val DarkCentaPalette = CentaPalette(
    background = Color(0xFF0D0D0F),
    card = Color(0xFF1A1A1D),
    cardBorder = Color(0xFF27272B),
    surfaceSubtle = Color(0xFF141417),
    primaryInk = Color(0xFFFFFFFF),
    inverseInk = Color(0xFF111113),
    mutedText = Color(0xFF7D7D84),
    ringTrack = Color(0xFF2B2B30)
)

val LocalCentaPalette = staticCompositionLocalOf { DarkCentaPalette }

@Composable
fun CentaTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val palette = if (darkTheme) DarkCentaPalette else LightCentaPalette
    val colorScheme = if (darkTheme) {
        darkColorScheme(
            background = palette.background,
            surface = palette.card,
            primary = palette.primaryInk,
            onPrimary = palette.inverseInk,
            onBackground = palette.primaryInk,
            onSurface = palette.primaryInk
        )
    } else {
        lightColorScheme(
            background = palette.background,
            surface = palette.card,
            primary = palette.primaryInk,
            onPrimary = palette.inverseInk,
            onBackground = palette.primaryInk,
            onSurface = palette.primaryInk
        )
    }

    CompositionLocalProvider(LocalCentaPalette provides palette) {
        MaterialTheme(colorScheme = colorScheme, content = content)
    }
}