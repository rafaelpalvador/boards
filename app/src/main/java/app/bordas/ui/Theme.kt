package app.bordas.ui

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

private val BordasLightColors = lightColorScheme(
    primary = Color(0xFF1E5FB4),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFD9E6FF),
    onPrimaryContainer = Color(0xFF001C42),
    secondary = Color(0xFF4F5F7A),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFD6E2F7),
    onSecondaryContainer = Color(0xFF0E1D33),
    tertiary = Color(0xFF8C5A00),
    onTertiary = Color(0xFFFFFFFF),
    tertiaryContainer = Color(0xFFFFE09C),
    onTertiaryContainer = Color(0xFF2D1900),
    error = Color(0xFFBA1A1A),
    onError = Color(0xFFFFFFFF),
    errorContainer = Color(0xFFFFDAD6),
    onErrorContainer = Color(0xFF410002),
    background = Color(0xFFF5F7FC),
    onBackground = Color(0xFF161B26),
    surface = Color(0xFFF5F7FC),
    onSurface = Color(0xFF161B26),
    surfaceVariant = Color(0xFFE1E6F2),
    onSurfaceVariant = Color(0xFF444C5E),
    outline = Color(0xFF747D91),
    outlineVariant = Color(0xFFC6CEDE),
    surfaceContainerLowest = Color(0xFFFFFFFF),
    surfaceContainerLow = Color(0xFFEDF1FA),
    surfaceContainer = Color(0xFFE7ECF6),
    surfaceContainerHigh = Color(0xFFDFE6F2),
    surfaceContainerHighest = Color(0xFFD7DFEE)
)

private val BordasDarkColors = darkColorScheme(
    primary = Color(0xFF9AC2FF),
    onPrimary = Color(0xFF002F6B),
    primaryContainer = Color(0xFF0D4692),
    onPrimaryContainer = Color(0xFFD9E6FF),
    secondary = Color(0xFFB7C7E3),
    onSecondary = Color(0xFF21314A),
    secondaryContainer = Color(0xFF374762),
    onSecondaryContainer = Color(0xFFD6E2F7),
    tertiary = Color(0xFFFFD54F),
    onTertiary = Color(0xFF472B00),
    tertiaryContainer = Color(0xFF664000),
    onTertiaryContainer = Color(0xFFFFE09C),
    error = Color(0xFFFFB4AB),
    onError = Color(0xFF690005),
    errorContainer = Color(0xFF93000A),
    onErrorContainer = Color(0xFFFFDAD6),
    background = Color(0xFF0F131C),
    onBackground = Color(0xFFE3E7F2),
    surface = Color(0xFF0F131C),
    onSurface = Color(0xFFE3E7F2),
    surfaceVariant = Color(0xFF283040),
    onSurfaceVariant = Color(0xFFAFB8CB),
    outline = Color(0xFF7B859A),
    outlineVariant = Color(0xFF333C4F),
    surfaceContainerLowest = Color(0xFF0B0E15),
    surfaceContainerLow = Color(0xFF151B27),
    surfaceContainer = Color(0xFF1B2231),
    surfaceContainerHigh = Color(0xFF232B3D),
    surfaceContainerHighest = Color(0xFF2C364B)
)

private val BordasTypography = Typography(
    headlineSmall = TextStyle(
        fontSize = 22.sp,
        lineHeight = 28.sp,
        fontWeight = FontWeight.SemiBold,
        letterSpacing = (-0.2).sp
    ),
    titleLarge = TextStyle(
        fontSize = 20.sp,
        lineHeight = 26.sp,
        fontWeight = FontWeight.SemiBold,
        letterSpacing = (-0.15).sp
    ),
    titleMedium = TextStyle(
        fontSize = 16.sp,
        lineHeight = 22.sp,
        fontWeight = FontWeight.SemiBold,
        letterSpacing = 0.sp
    ),
    titleSmall = TextStyle(
        fontSize = 14.sp,
        lineHeight = 20.sp,
        fontWeight = FontWeight.SemiBold,
        letterSpacing = 0.1.sp
    ),
    bodyLarge = TextStyle(
        fontSize = 15.sp,
        lineHeight = 22.sp,
        fontWeight = FontWeight.Normal
    ),
    bodyMedium = TextStyle(
        fontSize = 14.sp,
        lineHeight = 20.sp,
        fontWeight = FontWeight.Normal
    ),
    bodySmall = TextStyle(
        fontSize = 12.5.sp,
        lineHeight = 18.sp,
        fontWeight = FontWeight.Normal
    ),
    labelLarge = TextStyle(
        fontSize = 14.sp,
        lineHeight = 20.sp,
        fontWeight = FontWeight.Medium
    ),
    labelMedium = TextStyle(
        fontSize = 12.sp,
        lineHeight = 16.sp,
        fontWeight = FontWeight.Medium,
        letterSpacing = 0.2.sp
    ),
    labelSmall = TextStyle(
        fontSize = 11.sp,
        lineHeight = 14.sp,
        fontWeight = FontWeight.Medium,
        letterSpacing = 0.3.sp
    )
)

@Composable
fun BordasTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = if (darkTheme) BordasDarkColors else BordasLightColors,
        typography = BordasTypography,
        content = content
    )
}
