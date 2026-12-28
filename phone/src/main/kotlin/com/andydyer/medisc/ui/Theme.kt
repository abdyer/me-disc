package com.andydyer.medisc.ui

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

/**
 * The player reads the screen in the sun. Thus the two themes have a high contrast,
 * and they do not use the colors of the wallpaper. The system setting selects the light or the dark theme.
 */
private val lightColors = lightColorScheme(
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

private val darkColors = darkColorScheme(
    primary = Color(0xFF9FD5A0),
    onPrimary = Color(0xFF07250E),
    primaryContainer = Color(0xFF1F5A2B),
    onPrimaryContainer = Color(0xFFCFE6CC),
    inversePrimary = Color(0xFF1F6B2E),
    // The usual buttons.
    secondary = Color(0xFFBBC7B2),
    onSecondary = Color(0xFF263022),
    secondaryContainer = Color(0xFF3B4636),
    onSecondaryContainer = Color(0xFFE3EADC),
    // The selected choice.
    tertiary = Color(0xFFA6C8F5),
    onTertiary = Color(0xFF07294D),
    tertiaryContainer = Color(0xFF1D4F86),
    onTertiaryContainer = Color(0xFFD5E3F7),
    // Penalties, and taps that delete data.
    error = Color(0xFFFFB4A9),
    onError = Color(0xFF5F120B),
    errorContainer = Color(0xFF7A2A20),
    onErrorContainer = Color(0xFFFFDAD4),
    background = Color(0xFF11140F),
    onBackground = Color(0xFFE6EAE0),
    surface = Color(0xFF11140F),
    onSurface = Color(0xFFE6EAE0),
    surfaceVariant = Color(0xFF42493D),
    onSurfaceVariant = Color(0xFFC1C9BA),
    surfaceTint = Color(0xFF9FD5A0),
    surfaceBright = Color(0xFF373B33),
    surfaceDim = Color(0xFF11140F),
    surfaceContainerLowest = Color(0xFF0B0E0A),
    surfaceContainerLow = Color(0xFF1C201A),
    surfaceContainer = Color(0xFF20241D),
    surfaceContainerHigh = Color(0xFF2A2F27),
    surfaceContainerHighest = Color(0xFF353A31),
    inverseSurface = Color(0xFFE6EAE0),
    inverseOnSurface = Color(0xFF22271F),
    outline = Color(0xFF8C9585),
    outlineVariant = Color(0xFF42493D),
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
class GolfColors(
    val sign: Color,
    val onSign: Color,
    val approximate: Color,
    val belowPar: Color,
    val abovePar: Color,
    val farAbovePar: Color,
    // The plain drawing of the hole.
    val paper: Color,
    val circle: Color,
    val pictureInk: Color,
    val pictureNote: Color,
    val throwLine: Color,
    val penaltyLine: Color,
) {
    /** These colors are the same in the two themes. The satellite map uses only these colors. */
    companion object {
        val basket = Color(0xFFFFC94A)
        val onBasket = Color(0xFF2F2300)
        val teeMark = Color(0xFF26301F)
        val throwMark = Color(0xFF24508A)
        val penaltyMark = Color(0xFFA62A1D)
        val penaltyLineOnMap = Color(0xFFFF9C8F)
        val me = Color(0xFF2A6FDB)
    }
}

private val lightGolfColors = GolfColors(
    sign = Color(0xFFFFE2AD),
    onSign = Color(0xFF5A3600),
    approximate = Color(0xFF9A4B00),
    belowPar = Color(0xFFCFE6CC),
    abovePar = Color(0xFFF8E3DF),
    farAbovePar = Color(0xFFF0C4BD),
    paper = Color(0xFFF0F3EA),
    circle = Color.White,
    pictureInk = Color(0xFF26301F),
    pictureNote = Color(0xFF4C5547),
    throwLine = Color(0xFF24508A),
    penaltyLine = Color(0xFFA62A1D),
)

private val darkGolfColors = GolfColors(
    sign = Color(0xFF5A3F10),
    onSign = Color(0xFFFFE2AD),
    approximate = Color(0xFFFFB77A),
    belowPar = Color(0xFF1F5A2B),
    abovePar = Color(0xFF55302B),
    farAbovePar = Color(0xFF7A2A20),
    paper = Color(0xFF181C16),
    circle = Color(0xFF282E24),
    pictureInk = Color(0xFFDDE5D6),
    pictureNote = Color(0xFFC1C9BA),
    throwLine = Color(0xFFA6C8F5),
    penaltyLine = Color(0xFFFF9C8F),
)

private val LocalGolfColors = staticCompositionLocalOf { lightGolfColors }

/** The golf colors of the present theme. */
val golfColors: GolfColors @Composable get() = LocalGolfColors.current

@Composable
fun MeDiscTheme(dark: Boolean = isSystemInDarkTheme(), content: @Composable () -> Unit) {
    CompositionLocalProvider(LocalGolfColors provides if (dark) darkGolfColors else lightGolfColors) {
        MaterialTheme(colorScheme = if (dark) darkColors else lightColors, typography = typography) {
            Surface(Modifier.fillMaxSize(), content = content)
        }
    }
}
