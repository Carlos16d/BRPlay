package com.example.mynative.brplay.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.example.mynative.brplay.data.ThemeMode

val RedNetflix = Color(0xFFE50914)
val BlueAccent = Color(0xFF0A84FF)
val BgBlack = Color(0xFF000000)
val SurfaceDark = Color(0xFF141418)
val TextHigh = Color(0xFFF5F5F7)
val TextMid = Color(0xFFB8B8BF)
val TextLow = Color(0xFF7A7A82)

@Immutable
data class BrPlayPalette(
    val mode: ThemeMode,
    val isLight: Boolean,
    val bg: Color,
    val surface: Color,
    val card: Color,
    val inputBg: Color,
    val textHigh: Color,
    val textMid: Color,
    val textLow: Color,
    val accent: Color,
    val divider: Color,
    val glassBaseTint: Color,
    val glassRimTop: Color,
    val glassRimBottom: Color,
)

private val BlackPalette = BrPlayPalette(
    mode = ThemeMode.BLACK,
    isLight = false,
    bg = Color(0xFF000000),
    surface = Color(0xFF101014),
    card = Color(0xFF17171C),
    inputBg = Color(0xFF1E1E24),
    textHigh = Color(0xFFF7F7FA),
    textMid = Color(0xFFA6A6B0),
    textLow = Color(0xFF6E6E78),
    accent = Color(0xFF0A84FF),
    divider = Color.White.copy(alpha = 0.09f),
    glassBaseTint = Color(0xFF16161C),
    glassRimTop = Color.White.copy(alpha = 0.62f),
    glassRimBottom = Color.White.copy(alpha = 0.24f),
)

private val LightPalette = BrPlayPalette(
    mode = ThemeMode.LIGHT,
    isLight = true,
    bg = Color(0xFFF4F5F8),
    surface = Color(0xFFFFFFFF),
    card = Color(0xFFFFFFFF),
    inputBg = Color(0xFFECEEF3),
    textHigh = Color(0xFF111216),
    textMid = Color(0xFF5D606B),
    textLow = Color(0xFF8C909C),
    accent = Color(0xFF007AFF),
    divider = Color.Black.copy(alpha = 0.08f),
    glassBaseTint = Color(0xFFFFFFFF),
    glassRimTop = Color.White.copy(alpha = 0.92f),
    glassRimBottom = Color.Black.copy(alpha = 0.14f),
)

private val MidnightPalette = BrPlayPalette(
    mode = ThemeMode.MIDNIGHT,
    isLight = false,
    bg = Color(0xFF040914),
    surface = Color(0xFF0A1324),
    card = Color(0xFF0F1B32),
    inputBg = Color(0xFF142440),
    textHigh = Color(0xFFF2F7FF),
    textMid = Color(0xFF93A8CA),
    textLow = Color(0xFF5C7296),
    accent = Color(0xFF3B82F6),
    divider = Color(0xFF6BA3FF).copy(alpha = 0.14f),
    glassBaseTint = Color(0xFF0A1935),
    glassRimTop = Color(0xFFCDE2FF).copy(alpha = 0.68f),
    glassRimBottom = Color(0xFF5A9BFF).copy(alpha = 0.28f),
)

val LocalBrPlayPalette = compositionLocalOf { BlackPalette }

fun paletteFor(mode: ThemeMode): BrPlayPalette = when (mode) {
    ThemeMode.BLACK -> BlackPalette
    ThemeMode.LIGHT -> LightPalette
    ThemeMode.MIDNIGHT -> MidnightPalette
}

@Composable
fun BRPlayTheme(
    themeMode: ThemeMode = ThemeMode.BLACK,
    content: @Composable () -> Unit,
) {
    val palette = paletteFor(themeMode)
    val colorScheme = if (palette.isLight) {
        lightColorScheme(
            primary = palette.accent,
            onPrimary = Color.White,
            background = palette.bg,
            onBackground = palette.textHigh,
            surface = palette.surface,
            onSurface = palette.textHigh,
            secondary = palette.card,
        )
    } else {
        darkColorScheme(
            primary = palette.accent,
            onPrimary = Color.White,
            background = palette.bg,
            onBackground = palette.textHigh,
            surface = palette.surface,
            onSurface = palette.textHigh,
            secondary = palette.card,
        )
    }

    CompositionLocalProvider(LocalBrPlayPalette provides palette) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = MaterialTheme.typography.copy(
                headlineLarge = TextStyle(fontWeight = FontWeight.ExtraBold, fontSize = 30.sp),
                titleLarge = TextStyle(fontWeight = FontWeight.ExtraBold, fontSize = 24.sp),
                titleMedium = TextStyle(fontWeight = FontWeight.Bold, fontSize = 17.sp),
                bodyLarge = TextStyle(fontWeight = FontWeight.Medium, fontSize = 15.sp),
                bodyMedium = TextStyle(fontWeight = FontWeight.Medium, fontSize = 13.sp, color = palette.textMid),
                labelLarge = TextStyle(fontWeight = FontWeight.Bold, fontSize = 14.sp),
                labelSmall = TextStyle(fontWeight = FontWeight.SemiBold, fontSize = 11.sp),
            ),
            content = content,
        )
    }
}
