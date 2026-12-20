package com.dinnersorted.app.ui

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

class Palette(
    val name: String,
    val light: ColorScheme,
    val dark: ColorScheme,
    val swatch: Color,
)

private fun pal(
    name: String, primary: Long, onPrimary: Long, container: Long, bg: Long,
    dPrimary: Long, dOnPrimary: Long, dContainer: Long, dBg: Long,
): Palette {
    val ink = Color(0xFF1D1A16)
    val light = lightColorScheme(
        primary = Color(primary), onPrimary = Color(onPrimary),
        primaryContainer = Color(container), onPrimaryContainer = ink,
        secondary = Color(primary), onSecondary = Color(onPrimary),
        secondaryContainer = Color(container), onSecondaryContainer = ink,
        background = Color(bg), onBackground = ink,
        surface = Color(bg), onSurface = ink,
        surfaceVariant = Color(container), onSurfaceVariant = Color(0xFF4B4333),
        outline = Color(0xFF8A8272),
    )
    val paper = Color(0xFFF3EEE4)
    val dark = darkColorScheme(
        primary = Color(dPrimary), onPrimary = Color(dOnPrimary),
        primaryContainer = Color(dContainer), onPrimaryContainer = paper,
        secondary = Color(dPrimary), onSecondary = Color(dOnPrimary),
        secondaryContainer = Color(dContainer), onSecondaryContainer = paper,
        background = Color(dBg), onBackground = paper,
        surface = Color(dBg), onSurface = paper,
        surfaceVariant = Color(dContainer), onSurfaceVariant = Color(0xFFD0C8B8),
        outline = Color(0xFF8A8272),
    )
    return Palette(name, light, dark, Color(primary))
}

val PALETTES = listOf(
    pal("Fresh", 0xFF58CC02, 0xFFFFFFFF, 0xFFD7FFB8, 0xFFFFFFFF, 0xFF58CC02, 0xFF0A2A00, 0xFF1F3A12, 0xFF131F24),
    pal("Sunshine", 0xFFFFC93C, 0xFF1D1A16, 0xFFFFF0C2, 0xFFFFFAEE, 0xFFFFC93C, 0xFF1D1A16, 0xFF3A3118, 0xFF14120E),
    pal("Ocean", 0xFF1F6FD1, 0xFFFFFFFF, 0xFFDCE9FB, 0xFFF5F9FF, 0xFF6AA8F5, 0xFF0B1F38, 0xFF1A2F4D, 0xFF0E1218),
    pal("Forest", 0xFF2E7D32, 0xFFFFFFFF, 0xFFDDF0DD, 0xFFF6FAF4, 0xFF7FD083, 0xFF0B2A0D, 0xFF1D3A1F, 0xFF0F140F),
    pal("Berry", 0xFFA3124F, 0xFFFFFFFF, 0xFFFFE0EC, 0xFFFFF7FA, 0xFFFF8FBC, 0xFF3A0A1E, 0xFF4A1530, 0xFF140E11),
)

val MODES = listOf("System", "Light", "Dark")

@Composable
fun DinnerTheme(theme: String, mode: String, content: @Composable () -> Unit) {
    val p = PALETTES.firstOrNull { it.name == theme } ?: PALETTES.first()
    val dark = when (mode) {
        "Light" -> false
        "Dark" -> true
        else -> isSystemInDarkTheme()
    }
    MaterialTheme(
        colorScheme = if (dark) p.dark else p.light,
        shapes = androidx.compose.material3.Shapes(
            small = androidx.compose.foundation.shape.RoundedCornerShape(12.dp),
            medium = androidx.compose.foundation.shape.RoundedCornerShape(16.dp),
            large = androidx.compose.foundation.shape.RoundedCornerShape(24.dp),
        ),
        content = content,
    )
}
