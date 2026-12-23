package com.mangotini.willow.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/** Willow's own palette: plum, sage, amber and a warm porcelain canvas. */
object WillowColors {
    val Plum = Color(0xFF7B2D5E)
    val PlumDark = Color(0xFF3E0F2D)
    val PlumSoft = Color(0xFFF7DCE8)
    val Cream = Color(0xFFFFF9F5)
    val Sand = Color(0xFFF8EDE6)
    val Ink = Color(0xFF2A1B22)
    val Muted = Color(0xFF6F5A63)
    val Line = Color(0xFFEADDD5)
    val Rose = Color(0xFFD94A78)
    val RoseSoft = Color(0xFFFCE1E8)
    val Sage = Color(0xFF2F7D6B)
    val SageSoft = Color(0xFFCDEFE5)
    val Amber = Color(0xFFB97A12)
    val AmberSoft = Color(0xFFFFE9C2)
    /** Darker text colours on white and soft tints. At least 4.5:1 contrast. */
    val RoseText = Color(0xFFA8234F)
    val AmberText = Color(0xFF7A4E00)
    val SageText = Color(0xFF236454)
    /** Light blue band for pregnant dates. Different from period rose, fertile sage and plum. */
    val Pregnancy = Color(0xFF2E5E9E)
    val PregnancySoft = Color(0xFFD6E6FA)
}

private val WillowColorScheme = lightColorScheme(
    primary = WillowColors.Plum,
    onPrimary = Color.White,
    primaryContainer = WillowColors.PlumSoft,
    onPrimaryContainer = WillowColors.PlumDark,
    secondary = WillowColors.Sage,
    onSecondary = Color.White,
    secondaryContainer = WillowColors.SageSoft,
    onSecondaryContainer = Color(0xFF0E3B31),
    tertiary = WillowColors.Amber,
    onTertiary = Color.White,
    tertiaryContainer = WillowColors.AmberSoft,
    onTertiaryContainer = Color(0xFF3E2A00),
    background = WillowColors.Cream,
    onBackground = WillowColors.Ink,
    surface = Color.White,
    onSurface = WillowColors.Ink,
    surfaceVariant = WillowColors.Sand,
    onSurfaceVariant = WillowColors.Muted,
    surfaceContainer = Color(0xFFFFF4EE),
    surfaceContainerHigh = Color(0xFFFBEADF),
    surfaceContainerLow = Color(0xFFFFF9F5),
    outline = WillowColors.Line,
    outlineVariant = Color(0xFFF1E5DE),
    error = Color(0xFFB3261E),
    onError = Color.White
)

private val WillowTypography = Typography(
    displayLarge = TextStyle(
        fontFamily = FontFamily.Serif,
        fontWeight = FontWeight.Bold,
        fontSize = 42.sp,
        lineHeight = 46.sp,
        letterSpacing = (-0.5).sp
    ),
    displayMedium = TextStyle(
        fontFamily = FontFamily.Serif,
        fontWeight = FontWeight.Bold,
        fontSize = 34.sp,
        lineHeight = 40.sp
    ),
    headlineLarge = TextStyle(
        fontFamily = FontFamily.Serif,
        fontWeight = FontWeight.Bold,
        fontSize = 30.sp,
        lineHeight = 36.sp
    ),
    headlineMedium = TextStyle(
        fontFamily = FontFamily.Serif,
        fontWeight = FontWeight.Bold,
        fontSize = 25.sp,
        lineHeight = 31.sp
    ),
    headlineSmall = TextStyle(
        fontFamily = FontFamily.Serif,
        fontWeight = FontWeight.Bold,
        fontSize = 21.sp,
        lineHeight = 27.sp
    ),
    titleLarge = TextStyle(
        fontFamily = FontFamily.Serif,
        fontWeight = FontWeight.Bold,
        fontSize = 21.sp,
        lineHeight = 27.sp
    ),
    titleMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 16.sp,
        lineHeight = 22.sp
    ),
    titleSmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 14.sp,
        lineHeight = 20.sp
    ),
    bodyLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 16.sp,
        lineHeight = 24.sp
    ),
    bodyMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 14.sp,
        lineHeight = 21.sp
    ),
    bodySmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 12.sp,
        lineHeight = 17.sp
    ),
    labelLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 14.sp,
        lineHeight = 20.sp
    ),
    labelMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Medium,
        fontSize = 12.sp,
        lineHeight = 16.sp,
        letterSpacing = 0.3.sp
    ),
    labelSmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 11.sp,
        lineHeight = 15.sp,
        letterSpacing = 0.8.sp
    )
)

/**
 * Returns the typography with every text size and line height multiplied by [factor].
 * Used by simple mode for bigger text. The system font scale still applies on top, so the
 * two combine without clipping.
 */
fun Typography.scaled(factor: Float): Typography {
    if (factor == 1f) return this
    fun TextStyle.s(): TextStyle = copy(fontSize = fontSize * factor, lineHeight = lineHeight * factor)
    return Typography(
        displayLarge = displayLarge.s(),
        displayMedium = displayMedium.s(),
        displaySmall = displaySmall.s(),
        headlineLarge = headlineLarge.s(),
        headlineMedium = headlineMedium.s(),
        headlineSmall = headlineSmall.s(),
        titleLarge = titleLarge.s(),
        titleMedium = titleMedium.s(),
        titleSmall = titleSmall.s(),
        bodyLarge = bodyLarge.s(),
        bodyMedium = bodyMedium.s(),
        bodySmall = bodySmall.s(),
        labelLarge = labelLarge.s(),
        labelMedium = labelMedium.s(),
        labelSmall = labelSmall.s()
    )
}

/** Wraps the content in a MaterialTheme with the text scaled by [factor]. 1f keeps the theme as is. */
@Composable
fun WillowTypeScale(factor: Float, content: @Composable () -> Unit) {
    if (factor == 1f) {
        content()
    } else {
        MaterialTheme(typography = MaterialTheme.typography.scaled(factor), content = content)
    }
}

private val WillowShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(30.dp)
)

@Composable
fun WillowTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = WillowColorScheme,
        typography = WillowTypography,
        shapes = WillowShapes,
        content = content
    )
}
