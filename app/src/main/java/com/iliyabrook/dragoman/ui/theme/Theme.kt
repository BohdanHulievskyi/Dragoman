@file:OptIn(androidx.compose.ui.text.ExperimentalTextApi::class)

package com.iliyabrook.dragoman.ui.theme

import android.app.Activity
import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat
import com.iliyabrook.dragoman.R

// Dragoman's palette: ink and paper, with a warm coral voice and a mint
// listening signal. Deliberately not the blue of every other translator.
val Ink = Color(0xFF18222E)
val InkDeep = Color(0xFF0E1620)
val Paper = Color(0xFFF8F2E8)
val PaperBright = Color(0xFFFFFBF3)
val Coral = Color(0xFFE4572E)
val CoralSoft = Color(0xFFFFD9CC)
val Mint = Color(0xFF0F766E)
val MintSoft = Color(0xFFB8F2E6)
val Gold = Color(0xFFB7791F)
val MutedInk = Color(0xFF6E6259)
val Line = Color(0xFFDDD1C1)

private val LightColors = lightColorScheme(
    primary = Coral,
    onPrimary = Color(0xFFFFF8F0),
    primaryContainer = CoralSoft,
    onPrimaryContainer = Color(0xFF3B0A00),
    secondary = Mint,
    onSecondary = Color(0xFFF0FFFB),
    secondaryContainer = MintSoft,
    onSecondaryContainer = Color(0xFF00201C),
    tertiary = Gold,
    onTertiary = Color(0xFFFFF8F0),
    tertiaryContainer = Color(0xFFF8E3B8),
    onTertiaryContainer = Color(0xFF2B1A00),
    error = Color(0xFFB3261E),
    onError = Color(0xFFFFFFFF),
    errorContainer = Color(0xFFF9DEDC),
    onErrorContainer = Color(0xFF410E0B),
    background = Paper,
    onBackground = Ink,
    surface = PaperBright,
    onSurface = Ink,
    surfaceVariant = Color(0xFFEDE3D5),
    onSurfaceVariant = MutedInk,
    surfaceTint = Coral,
    outline = Color(0xFF8C7F70),
    outlineVariant = Line,
    inverseSurface = Ink,
    inverseOnSurface = Paper,
    inversePrimary = Color(0xFFFF8A65),
    scrim = Color(0xFF000000),
)

private val DarkColors = darkColorScheme(
    primary = Color(0xFFFF8A65),
    onPrimary = Color(0xFF3B0A00),
    primaryContainer = Color(0xFF6B2A16),
    onPrimaryContainer = CoralSoft,
    secondary = Color(0xFF7DDCCB),
    onSecondary = Color(0xFF00201C),
    secondaryContainer = Color(0xFF0B4F47),
    onSecondaryContainer = MintSoft,
    tertiary = Color(0xFFE9B44C),
    onTertiary = Color(0xFF2B1A00),
    tertiaryContainer = Color(0xFF5C4100),
    onTertiaryContainer = Color(0xFFFFE7B0),
    error = Color(0xFFFFB4AB),
    onError = Color(0xFF690005),
    errorContainer = Color(0xFF93000A),
    onErrorContainer = Color(0xFFFFDAD6),
    background = InkDeep,
    onBackground = Color(0xFFF4EADF),
    surface = Color(0xFF131E2A),
    onSurface = Color(0xFFF4EADF),
    surfaceVariant = Color(0xFF2A3643),
    onSurfaceVariant = Color(0xFFC9BCAE),
    surfaceTint = Color(0xFFFF8A65),
    outline = Color(0xFF92857A),
    outlineVariant = Color(0xFF3D4854),
    inverseSurface = Paper,
    inverseOnSurface = Ink,
    inversePrimary = Coral,
    scrim = Color(0xFF000000),
)

private val Fraunces = FontFamily(
    Font(
        R.font.fraunces,
        FontWeight.Normal,
        variationSettings = FontVariation.Settings(FontVariation.weight(420))
    ),
    Font(
        R.font.fraunces,
        FontWeight.Medium,
        variationSettings = FontVariation.Settings(FontVariation.weight(520))
    ),
    Font(
        R.font.fraunces,
        FontWeight.SemiBold,
        variationSettings = FontVariation.Settings(FontVariation.weight(620))
    ),
    Font(
        R.font.fraunces_italic,
        FontWeight.Normal,
        FontStyle.Italic,
        variationSettings = FontVariation.Settings(FontVariation.weight(420))
    ),
)

private val Manrope = FontFamily(
    Font(
        R.font.manrope,
        FontWeight.Normal,
        variationSettings = FontVariation.Settings(FontVariation.weight(400))
    ),
    Font(
        R.font.manrope,
        FontWeight.Medium,
        variationSettings = FontVariation.Settings(FontVariation.weight(500))
    ),
    Font(
        R.font.manrope,
        FontWeight.SemiBold,
        variationSettings = FontVariation.Settings(FontVariation.weight(600))
    ),
    Font(
        R.font.manrope,
        FontWeight.Bold,
        variationSettings = FontVariation.Settings(FontVariation.weight(700))
    ),
)

val DragomanTypography = Typography(
    displayLarge = TextStyle(
        fontFamily = Fraunces,
        fontWeight = FontWeight.Medium,
        fontSize = 58.sp,
        lineHeight = 60.sp,
        letterSpacing = (-1.4).sp,
    ),
    displayMedium = TextStyle(
        fontFamily = Fraunces,
        fontWeight = FontWeight.Medium,
        fontSize = 44.sp,
        lineHeight = 47.sp,
        letterSpacing = (-0.8).sp,
    ),
    displaySmall = TextStyle(
        fontFamily = Fraunces,
        fontWeight = FontWeight.Medium,
        fontSize = 36.sp,
        lineHeight = 40.sp,
        letterSpacing = (-0.4).sp,
    ),
    headlineLarge = TextStyle(
        fontFamily = Fraunces,
        fontWeight = FontWeight.Medium,
        fontSize = 34.sp,
        lineHeight = 38.sp,
        letterSpacing = (-0.4).sp,
    ),
    headlineMedium = TextStyle(
        fontFamily = Fraunces,
        fontWeight = FontWeight.Medium,
        fontSize = 28.sp,
        lineHeight = 33.sp,
        letterSpacing = (-0.2).sp,
    ),
    headlineSmall = TextStyle(
        fontFamily = Fraunces,
        fontWeight = FontWeight.Medium,
        fontSize = 24.sp,
        lineHeight = 30.sp,
    ),
    titleLarge = TextStyle(
        fontFamily = Manrope,
        fontWeight = FontWeight.SemiBold,
        fontSize = 20.sp,
        lineHeight = 26.sp,
        letterSpacing = (-0.1).sp,
    ),
    titleMedium = TextStyle(
        fontFamily = Manrope,
        fontWeight = FontWeight.SemiBold,
        fontSize = 16.sp,
        lineHeight = 22.sp,
    ),
    titleSmall = TextStyle(
        fontFamily = Manrope,
        fontWeight = FontWeight.SemiBold,
        fontSize = 13.sp,
        lineHeight = 18.sp,
    ),
    bodyLarge = TextStyle(
        fontFamily = Manrope,
        fontWeight = FontWeight.Normal,
        fontSize = 16.sp,
        lineHeight = 24.sp,
    ),
    bodyMedium = TextStyle(
        fontFamily = Manrope,
        fontWeight = FontWeight.Normal,
        fontSize = 14.sp,
        lineHeight = 21.sp,
    ),
    bodySmall = TextStyle(
        fontFamily = Manrope,
        fontWeight = FontWeight.Normal,
        fontSize = 12.sp,
        lineHeight = 18.sp,
    ),
    labelLarge = TextStyle(
        fontFamily = Manrope,
        fontWeight = FontWeight.SemiBold,
        fontSize = 13.sp,
        lineHeight = 18.sp,
        letterSpacing = 0.1.sp,
    ),
    labelMedium = TextStyle(
        fontFamily = Manrope,
        fontWeight = FontWeight.SemiBold,
        fontSize = 11.sp,
        lineHeight = 15.sp,
        letterSpacing = 0.7.sp,
    ),
    labelSmall = TextStyle(
        fontFamily = Manrope,
        fontWeight = FontWeight.Bold,
        fontSize = 9.sp,
        lineHeight = 13.sp,
        letterSpacing = 1.4.sp,
    ),
)

val DragomanShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(20.dp),
    large = RoundedCornerShape(28.dp),
    extraLarge = RoundedCornerShape(36.dp),
)

enum class ThemeMode { SYSTEM, LIGHT, DARK }

@Composable
fun DragomanTheme(
    themeMode: ThemeMode = ThemeMode.SYSTEM,
    content: @Composable () -> Unit,
) {
    val darkTheme = when (themeMode) {
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
    }
    val colorScheme = if (darkTheme) DarkColors else LightColors
    val view = LocalView.current

    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window ?: return@SideEffect
            WindowCompat.getInsetsController(window, view).apply {
                isAppearanceLightStatusBars = !darkTheme
                isAppearanceLightNavigationBars = !darkTheme
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                window.isNavigationBarContrastEnforced = false
            }
        }
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = DragomanTypography,
        shapes = DragomanShapes,
        content = content,
    )
}
