package com.dinnersorted.app.ui

import android.app.Activity
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import com.dinnersorted.app.R

/** An accent colour. The neutrals (near-black / white) are shared by every palette. */
class Palette(
    val name: String,
    val light: ColorScheme,
    val dark: ColorScheme,
    val swatch: Color,
)

private fun pal(name: String, lightAccent: Long, darkAccent: Long): Palette {
    val la = Color(lightAccent)
    val da = Color(darkAccent)
    val light = lightColorScheme(
        primary = la, onPrimary = Color.White,
        primaryContainer = la.copy(alpha = 0.14f).compositeOver(Color.White), onPrimaryContainer = Color(0xFF121212),
        secondary = la, onSecondary = Color.White,
        background = Color.White, onBackground = Color(0xFF121212),
        surface = Color.White, onSurface = Color(0xFF121212),
        surfaceContainer = Color(0xFFF2F3F5),
        surfaceVariant = Color(0xFFE6E8EC), onSurfaceVariant = Color(0xFF5F6368),
        outline = Color(0xFF8A8F98), outlineVariant = Color(0xFFD5D8DD),
    )
    val ink = Color(0xFF121212)
    val dark = darkColorScheme(
        primary = da, onPrimary = Color.Black,
        primaryContainer = da.copy(alpha = 0.22f).compositeOver(ink), onPrimaryContainer = Color.White,
        secondary = da, onSecondary = Color.Black,
        background = ink, onBackground = Color.White,
        surface = ink, onSurface = Color.White,
        surfaceContainer = Color(0xFF1C1C1C),
        surfaceVariant = Color(0xFF2A2A2A), onSurfaceVariant = Color(0xFFB3B3B3),
        outline = Color(0xFF7A7A7A), outlineVariant = Color(0xFF333333),
    )
    return Palette(name, light, dark, da)
}

private fun Color.compositeOver(bg: Color) = Color(
    red * alpha + bg.red * (1 - alpha),
    green * alpha + bg.green * (1 - alpha),
    blue * alpha + bg.blue * (1 - alpha),
)

val PALETTES = listOf(
    pal("Blue", 0xFF1A5FE0, 0xFF4C8DFF),
    pal("Violet", 0xFF6D28D9, 0xFFA78BFA),
    pal("Coral", 0xFFD9480F, 0xFFFF7A59),
    pal("Lime", 0xFF4D7C0F, 0xFFB8F04A),
    pal("Amber", 0xFFB45309, 0xFFFFC233),
)

val MODES = listOf("Dark", "Light", "System")

/** Poppins, bundled in res/font (SIL Open Font License, copy in assets/licences). */
val Poppins = FontFamily(
    Font(R.font.poppins_regular, FontWeight.Normal),
    Font(R.font.poppins_medium, FontWeight.Medium),
    Font(R.font.poppins_semibold, FontWeight.SemiBold),
    Font(R.font.poppins_bold, FontWeight.Bold),
    Font(R.font.poppins_black, FontWeight.Black),
)

/** Material's default type scale with every style switched to Poppins. */
private val AppTypography = Typography().run {
    fun TextStyle.p() = copy(fontFamily = Poppins)
    copy(
        displayLarge = displayLarge.p(), displayMedium = displayMedium.p(), displaySmall = displaySmall.p(),
        headlineLarge = headlineLarge.p(), headlineMedium = headlineMedium.p(), headlineSmall = headlineSmall.p(),
        titleLarge = titleLarge.p(), titleMedium = titleMedium.p(), titleSmall = titleSmall.p(),
        bodyLarge = bodyLarge.p(), bodyMedium = bodyMedium.p(), bodySmall = bodySmall.p(),
        labelLarge = labelLarge.p(), labelMedium = labelMedium.p(), labelSmall = labelSmall.p(),
    )
}

@Composable
fun DinnerTheme(theme: String, mode: String, content: @Composable () -> Unit) {
    val p = PALETTES.firstOrNull { it.name == theme } ?: PALETTES.first()
    val dark = when (mode) {
        "Light" -> false
        "Dark" -> true
        else -> isSystemInDarkTheme()
    }
    val scheme = if (dark) p.dark else p.light

    // Keep the status and navigation bar icons readable when the app's mode differs from the phone's.
    val view = LocalView.current
    if (!view.isInEditMode) SideEffect {
        val window = (view.context as Activity).window
        window.decorView.setBackgroundColor(scheme.background.toArgb())
        WindowCompat.getInsetsController(window, view).apply {
            isAppearanceLightStatusBars = !dark
            isAppearanceLightNavigationBars = !dark
        }
    }

    MaterialTheme(
        colorScheme = scheme,
        typography = AppTypography,
        shapes = Shapes(
            small = RoundedCornerShape(8.dp),
            medium = RoundedCornerShape(12.dp),
            large = RoundedCornerShape(16.dp),
        ),
        content = content,
    )
}
