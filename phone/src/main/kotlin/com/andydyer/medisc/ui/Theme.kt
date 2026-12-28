package com.andydyer.medisc.ui

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Typography
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

/**
 * The player reads the screen in the sun. Thus the app has one light theme with a high contrast,
 * and it does not use the colors of the wallpaper.
 */
private val colors = lightColorScheme(
    primary = Color(0xFF1F6B2E),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFCFE6CC),
    onPrimaryContainer = Color(0xFF07250E),
    inversePrimary = Color(0xFF9FD5A0),
    // The usual buttons.
    secondary = Color(0xFF4F5B49),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFDDE5D6),
    onSecondaryContainer = Color(0xFF171B15),
    // The selected choice.
    tertiary = Color(0xFF1D4F86),
    onTertiary = Color.White,
    tertiaryContainer = Color(0xFFD5E3F7),
    onTertiaryContainer = Color(0xFF07294D),
    // Penalties, and taps that delete data.
    error = Color(0xFFA62A1D),
    onError = Color.White,
    errorContainer = Color(0xFFF3D3CF),
    onErrorContainer = Color(0xFF6D1A12),
    background = Color(0xFFF7F8F4),
    onBackground = Color(0xFF171B15),
    surface = Color(0xFFF7F8F4),
    onSurface = Color(0xFF171B15),
    surfaceVariant = Color(0xFFE1E6DC),
    onSurfaceVariant = Color(0xFF4C5547),
    surfaceTint = Color(0xFF1F6B2E),
    surfaceBright = Color(0xFFF7F8F4),
    surfaceDim = Color(0xFFD8DBD3),
    surfaceContainerLowest = Color.White,
    surfaceContainerLow = Color(0xFFFCFDFA),
    surfaceContainer = Color(0xFFEFF2EA),
    surfaceContainerHigh = Color(0xFFE9EDE4),
    surfaceContainerHighest = Color(0xFFE1E6DC),
    inverseSurface = Color(0xFF22271F),
    inverseOnSurface = Color(0xFFF0F3EA),
    outline = Color(0xFF6C7566),
    outlineVariant = Color(0xFFC1C9BA),
)

/** The standard text styles, with bold titles and larger words on the buttons. */
private val typography = Typography().run {
    copy(
        displaySmall = displaySmall.copy(fontWeight = FontWeight.Bold),
        headlineMedium = headlineMedium.copy(fontWeight = FontWeight.Bold),
        headlineSmall = headlineSmall.copy(fontWeight = FontWeight.Bold),
        titleLarge = titleLarge.copy(fontWeight = FontWeight.Bold),
        titleMedium = titleMedium.copy(fontWeight = FontWeight.Bold),
        labelLarge = labelLarge.copy(fontSize = 16.sp, lineHeight = 20.sp),
    )
}

/** The colors that have a meaning in disc golf. Material 3 has no name for them. */
object GolfColors {
    val basket = Color(0xFFFFC94A)
    val onBasket = Color(0xFF2F2300)
    val sign = Color(0xFFFFE2AD)
    val onSign = Color(0xFF5A3600)
    val approximate = Color(0xFF9A4B00)
    val belowPar = Color(0xFFCFE6CC)
    val abovePar = Color(0xFFF8E3DF)
    val farAbovePar = Color(0xFFF0C4BD)

    // The picture of the hole, on the plain drawing and on the map.
    val paper = Color(0xFFF0F3EA)
    val pictureInk = Color(0xFF26301F)
    val pictureNote = Color(0xFF4C5547)
    val throwLine = Color(0xFF24508A)
    val penaltyLine = Color(0xFFA62A1D)
    val penaltyLineOnMap = Color(0xFFFF9C8F)
    val me = Color(0xFF2A6FDB)
}

@Composable
fun MeDiscTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = colors, typography = typography) {
        Surface(Modifier.fillMaxSize(), content = content)
    }
}
