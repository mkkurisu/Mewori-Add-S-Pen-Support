package com.mewori.app.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import android.os.Build
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.platform.LocalContext
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Immutable
data class MeworiExtendedColors(
    val paperCream: Color,
    val paperSurface: Color,
    val paperElevated: Color,
    val paperLine: Color,
    val paperMarginPink: Color,
    val sakuraPink: Color,
    val sakuraSoft: Color,
    val sakuraDeep: Color,
    val highlighterPink: Color,
    val inkPrimary: Color,
    val inkSecondary: Color,
    val inkMuted: Color,
    val catBlack: Color,
    val sparkleGold: Color,
    val softMint: Color,
    val softLavender: Color,
    val alarmCoral: Color,
    val templateSakuraPaper: Color,
    val templateLavenderPaper: Color,
    val templateLavenderMargin: Color,
)

val MeworiPalette = MeworiExtendedColors(
    paperCream = Color(0xFFFFF3E3),
    paperSurface = Color(0xFFFFF8EE),
    paperElevated = Color(0xFFFFFBF5),
    paperLine = Color(0xFFE7D6C4),
    paperMarginPink = Color(0xFFF0B4C2),
    sakuraPink = Color(0xFFF4A8BC),
    sakuraSoft = Color(0xFFFDE2EA),
    sakuraDeep = Color(0xFFD67A95),
    highlighterPink = Color(0x88F9B8C9),
    inkPrimary = Color(0xFF3A2D2C),
    inkSecondary = Color(0xFF6E5855),
    inkMuted = Color(0xFFA28C88),
    catBlack = Color(0xFF1E1A1A),
    sparkleGold = Color(0xFFF4CE74),
    softMint = Color(0xFFCDE8DA),
    softLavender = Color(0xFFE4D9F2),
    alarmCoral = Color(0xFFE87E84),
    templateSakuraPaper = Color(0xFFFFF1F4),
    templateLavenderPaper = Color(0xFFF6F1FC),
    templateLavenderMargin = Color(0xFFCBB8EA),
)

val MeworiDarkPalette = MeworiExtendedColors(
    paperCream = Color(0xFF1B1718),
    paperSurface = Color(0xFF251F21),
    paperElevated = Color(0xFF2F282A),
    paperLine = Color(0xFF3A3134),
    paperMarginPink = Color(0xFF7D4B5A),
    sakuraPink = Color(0xFFE99CB2),
    sakuraSoft = Color(0xFF422A33),
    sakuraDeep = Color(0xFFF2A4BA),
    highlighterPink = Color(0x66E99CB2),
    inkPrimary = Color(0xFFF7ECE6),
    inkSecondary = Color(0xFFCBB7B0),
    inkMuted = Color(0xFF94807A),
    catBlack = Color(0xFF120F10),
    sparkleGold = Color(0xFFF2CC6F),
    softMint = Color(0xFF2B463C),
    softLavender = Color(0xFF382F47),
    alarmCoral = Color(0xFFF08A90),
    templateSakuraPaper = Color(0xFF22191C),
    templateLavenderPaper = Color(0xFF1D1A24),
    templateLavenderMargin = Color(0xFF5D4D78),
)

private val MeworiLightColorScheme = lightColorScheme(
    primary = MeworiPalette.sakuraDeep,
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = MeworiPalette.sakuraSoft,
    onPrimaryContainer = MeworiPalette.inkPrimary,
    secondary = MeworiPalette.sakuraPink,
    onSecondary = MeworiPalette.inkPrimary,
    secondaryContainer = Color(0xFFF9E9DF),
    onSecondaryContainer = MeworiPalette.inkPrimary,
    tertiary = MeworiPalette.softLavender,
    onTertiary = MeworiPalette.inkPrimary,
    background = MeworiPalette.paperCream,
    onBackground = MeworiPalette.inkPrimary,
    surface = MeworiPalette.paperSurface,
    onSurface = MeworiPalette.inkPrimary,
    surfaceVariant = Color(0xFFF6E8D8),
    onSurfaceVariant = MeworiPalette.inkSecondary,
    outline = MeworiPalette.paperLine,
    outlineVariant = Color(0xFFEEE1D3),
    error = MeworiPalette.alarmCoral,
    onError = Color(0xFFFFFFFF),
)

private val MeworiDarkColorScheme = darkColorScheme(
    primary = MeworiDarkPalette.sakuraDeep,
    onPrimary = Color(0xFF26181C),
    primaryContainer = MeworiDarkPalette.sakuraSoft,
    onPrimaryContainer = MeworiDarkPalette.inkPrimary,
    secondary = MeworiDarkPalette.sakuraPink,
    onSecondary = Color(0xFF26181C),
    secondaryContainer = Color(0xFF33282B),
    onSecondaryContainer = MeworiDarkPalette.inkPrimary,
    tertiary = MeworiDarkPalette.softLavender,
    onTertiary = MeworiDarkPalette.inkPrimary,
    background = MeworiDarkPalette.paperCream,
    onBackground = MeworiDarkPalette.inkPrimary,
    surface = MeworiDarkPalette.paperSurface,
    onSurface = MeworiDarkPalette.inkPrimary,
    surfaceVariant = Color(0xFF2C2527),
    onSurfaceVariant = MeworiDarkPalette.inkSecondary,
    outline = MeworiDarkPalette.paperLine,
    outlineVariant = Color(0xFF332B2E),
    error = MeworiDarkPalette.alarmCoral,
    onError = Color(0xFF26181C),
)

val MeworiTypography = Typography(
    displaySmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 30.sp,
        lineHeight = 36.sp,
        letterSpacing = (-0.2).sp,
    ),
    headlineMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 24.sp,
        lineHeight = 30.sp,
    ),
    headlineSmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Medium,
        fontSize = 20.sp,
        lineHeight = 26.sp,
    ),
    titleLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 18.sp,
        lineHeight = 24.sp,
    ),
    titleMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Medium,
        fontSize = 16.sp,
        lineHeight = 22.sp,
        letterSpacing = 0.1.sp,
    ),
    titleSmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Medium,
        fontSize = 14.sp,
        lineHeight = 20.sp,
    ),
    bodyLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 16.sp,
        lineHeight = 24.sp,
    ),
    bodyMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 14.sp,
        lineHeight = 20.sp,
    ),
    bodySmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 12.sp,
        lineHeight = 16.sp,
    ),
    labelLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Medium,
        fontSize = 14.sp,
        lineHeight = 20.sp,
    ),
    labelMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Medium,
        fontSize = 12.sp,
        lineHeight = 16.sp,
    ),
    labelSmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Medium,
        fontSize = 11.sp,
        lineHeight = 14.sp,
    ),
)

val MeworiShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp),
)

val LocalMeworiColors = staticCompositionLocalOf { MeworiPalette }
val LocalMeworiIsDarkTheme = staticCompositionLocalOf { false }

object MeworiThemeTokens {
    val colors: MeworiExtendedColors
        @Composable
        get() = LocalMeworiColors.current

    val isDarkTheme: Boolean
        @Composable
        get() = LocalMeworiIsDarkTheme.current
}

private fun ColorScheme.toMeworiExtendedColors(darkTheme: Boolean): MeworiExtendedColors {
    val base = if (darkTheme) MeworiDarkPalette else MeworiPalette
    val bg = background
    val surf = surface
    val elevated = if (darkTheme) lerp(surf, onSurface, 0.06f) else lerp(surf, Color.White, 0.45f)
    val line = outlineVariant
    return base.copy(
        paperCream = bg,
        paperSurface = surf,
        paperElevated = elevated,
        paperLine = line,
        paperMarginPink = lerp(primary, bg, 0.42f),
        sakuraPink = secondary,
        sakuraSoft = primaryContainer,
        sakuraDeep = primary,
        highlighterPink = primary.copy(alpha = if (darkTheme) 0.36f else 0.44f),
        inkPrimary = onSurface,
        inkSecondary = onSurfaceVariant,
        inkMuted = onSurfaceVariant.copy(alpha = 0.72f),
        softLavender = tertiaryContainer,
        softMint = secondaryContainer,
        templateSakuraPaper = lerp(bg, primaryContainer, if (darkTheme) 0.14f else 0.25f),
        templateLavenderPaper = lerp(bg, tertiaryContainer, if (darkTheme) 0.14f else 0.25f),
        templateLavenderMargin = lerp(tertiary, bg, 0.35f),
    )
}

@Composable
fun MeworiTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    dynamicColor: Boolean = false,
    content: @Composable () -> Unit,
) {
    val context = LocalContext.current
    val useDynamic = dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
    val colorScheme = when {
        useDynamic && darkTheme -> dynamicDarkColorScheme(context)
        useDynamic && !darkTheme -> dynamicLightColorScheme(context)
        darkTheme -> MeworiDarkColorScheme
        else -> MeworiLightColorScheme
    }
    val extendedColors = when {
        useDynamic -> colorScheme.toMeworiExtendedColors(darkTheme)
        darkTheme -> MeworiDarkPalette
        else -> MeworiPalette
    }

    CompositionLocalProvider(
        LocalMeworiColors provides extendedColors,
        LocalMeworiIsDarkTheme provides darkTheme,
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = MeworiTypography,
            shapes = MeworiShapes,
            content = content,
        )
    }
}
