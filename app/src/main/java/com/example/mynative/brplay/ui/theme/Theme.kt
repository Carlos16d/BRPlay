package com.example.mynative.brplay.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

val RedNetflix = Color(0xFFE50914)
val BlueAccent = Color(0xFF7AB8FF)
val BgBlack = Color(0xFF000000)
val SurfaceDark = Color(0xFF121218)
val TextHigh = Color(0xFFF5F5F7)
val TextMid = Color(0xFFB8B8BF)
val TextLow = Color(0xFF7A7A82)

private val DarkColors = darkColorScheme(
    primary = BlueAccent,
    onPrimary = Color.Black,
    background = BgBlack,
    onBackground = TextHigh,
    surface = SurfaceDark,
    onSurface = TextHigh,
    secondary = Color(0xFF2C2C34),
)

@Composable
fun BRPlayTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = DarkColors,
        typography = MaterialTheme.typography.copy(
            headlineLarge = TextStyle(fontWeight = FontWeight.ExtraBold, fontSize = 30.sp),
            titleLarge = TextStyle(fontWeight = FontWeight.ExtraBold, fontSize = 24.sp),
            titleMedium = TextStyle(fontWeight = FontWeight.Bold, fontSize = 17.sp),
            bodyLarge = TextStyle(fontWeight = FontWeight.Medium, fontSize = 15.sp),
            bodyMedium = TextStyle(fontWeight = FontWeight.Medium, fontSize = 13.sp, color = TextMid),
            labelLarge = TextStyle(fontWeight = FontWeight.Bold, fontSize = 14.sp),
            labelSmall = TextStyle(fontWeight = FontWeight.SemiBold, fontSize = 11.sp),
        ),
        content = content,
    )
}
