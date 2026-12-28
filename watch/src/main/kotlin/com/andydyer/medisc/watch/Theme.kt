package com.andydyer.medisc.watch

import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.sp
import androidx.wear.compose.material3.ColorScheme
import androidx.wear.compose.material3.MaterialTheme
import androidx.wear.compose.material3.Typography

/** The colors have a high contrast on black, because the player reads the watch in the sun. */
private val colors = ColorScheme(
    // Mark, and the first button of each page. The dim color shows that the app ignores the tap.
    primary = Color(0xFFC0F0A0),
    primaryDim = Color(0xFF6E8C5C),
    onPrimary = Color(0xFF10240A),
    primaryContainer = Color(0xFF255C3A),
    onPrimaryContainer = Color.White,
    // The selected choice.
    secondary = Color(0xFFA9CBF2),
    secondaryDim = Color(0xFF86AEDB),
    onSecondary = Color(0xFF08294A),
    secondaryContainer = Color(0xFF1D5C99),
    onSecondaryContainer = Color.White,
    // In the basket.
    tertiary = Color(0xFFFFC94A),
    tertiaryDim = Color(0xFFFFB74D),
    onTertiary = Color(0xFF2F2300),
    tertiaryContainer = Color(0xFF5A4A2A),
    onTertiaryContainer = Color.White,
    // Penalties.
    errorContainer = Color(0xFF7A2A20),
    onErrorContainer = Color.White,
    surfaceContainerLow = Color(0xFF23282C),
    surfaceContainer = Color(0xFF30363B),
    surfaceContainerHigh = Color(0xFF3D444A),
    onSurface = Color.White,
    onSurfaceVariant = Color(0xFFB5BCC2),
    background = Color.Black,
    onBackground = Color.White,
)

private fun TextStyle.of(size: TextUnit, weight: FontWeight = FontWeight.Medium) =
    copy(fontSize = size, lineHeight = size * 1.1f, fontWeight = weight)

/** The sizes fit the places of the hole screen on the 41 mm watch. */
private val typography = Typography().run {
    copy(
        displayMedium = displayMedium.of(34.sp, FontWeight.Bold),
        displaySmall = displaySmall.of(26.sp, FontWeight.Bold),
        titleLarge = titleLarge.of(20.sp, FontWeight.Bold),
        titleMedium = titleMedium.of(17.sp, FontWeight.Bold),
        titleSmall = titleSmall.of(15.sp, FontWeight.Bold),
        labelMedium = labelMedium.of(15.sp, FontWeight.Bold),
        labelSmall = labelSmall.of(13.sp, FontWeight.Bold),
        bodyMedium = bodyMedium.of(14.sp, FontWeight.Normal),
        bodySmall = bodySmall.of(13.sp, FontWeight.Normal),
        bodyExtraSmall = bodyExtraSmall.of(12.sp),
    )
}

/** The small signs and an approximate distance. */
val ColorScheme.sign get() = tertiaryDim

@Composable
fun MeDiscTheme(content: @Composable () -> Unit) =
    MaterialTheme(colorScheme = colors, typography = typography, content = content)
