package com.hackathon.parentalcontrols.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

// Deep teal and navy on a soft, cool background. Cards are white (filled cards use surfaceContainerHighest),
// so content reads as clean tiles instead of a form on a grey page.
private val Light = lightColorScheme(
    primary = Color(0xFF0F766E), onPrimary = Color.White,
    primaryContainer = Color(0xFFD5F3EE), onPrimaryContainer = Color(0xFF053B36),
    secondary = Color(0xFF1E3A5F), onSecondary = Color.White,
    secondaryContainer = Color(0xFFDCE7F5), onSecondaryContainer = Color(0xFF0E233F),
    tertiary = Color(0xFFB45309), onTertiary = Color.White,
    tertiaryContainer = Color(0xFFFDEBD0), onTertiaryContainer = Color(0xFF4A2300),
    background = Color(0xFFF3F6F8), onBackground = Color(0xFF14212B),
    surface = Color(0xFFF3F6F8), onSurface = Color(0xFF14212B),
    surfaceVariant = Color(0xFFE3EAEF), onSurfaceVariant = Color(0xFF4B5B66),
    surfaceContainerLowest = Color.White, surfaceContainerLow = Color.White,
    surfaceContainer = Color(0xFFEAF0F3), surfaceContainerHigh = Color(0xFFE3EAEF),
    surfaceContainerHighest = Color.White,
    outline = Color(0xFF8A99A4), outlineVariant = Color(0xFFD3DCE2),
    error = Color(0xFFB3261E), onError = Color.White,
)

private val Dark = darkColorScheme(
    primary = Color(0xFF5EDCCB), onPrimary = Color(0xFF00332E),
    primaryContainer = Color(0xFF0F4F49), onPrimaryContainer = Color(0xFFD5F3EE),
    secondary = Color(0xFFA9C4EA), onSecondary = Color(0xFF0E233F),
    secondaryContainer = Color(0xFF2A4670), onSecondaryContainer = Color(0xFFDCE7F5),
    tertiary = Color(0xFFF5B56B), onTertiary = Color(0xFF4A2300),
    tertiaryContainer = Color(0xFF6B3A06), onTertiaryContainer = Color(0xFFFDEBD0),
    background = Color(0xFF0E161B), onBackground = Color(0xFFE3EAEF),
    surface = Color(0xFF0E161B), onSurface = Color(0xFFE3EAEF),
    surfaceVariant = Color(0xFF26343C), onSurfaceVariant = Color(0xFFB4C2CC),
    surfaceContainerLowest = Color(0xFF0A1115), surfaceContainerLow = Color(0xFF141F26),
    surfaceContainer = Color(0xFF18242C), surfaceContainerHigh = Color(0xFF1E2C35),
    surfaceContainerHighest = Color(0xFF1B2830),
    outline = Color(0xFF7B8A95), outlineVariant = Color(0xFF33434D),
    error = Color(0xFFF2B8B5), onError = Color(0xFF601410),
)

private val AppShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp), small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp), large = RoundedCornerShape(24.dp), extraLarge = RoundedCornerShape(32.dp),
)

private val Base = Typography()
private val AppTypography = Typography(
    headlineMedium = Base.headlineMedium.copy(fontWeight = FontWeight.Bold),
    headlineSmall = Base.headlineSmall.copy(fontWeight = FontWeight.Bold, letterSpacing = (-0.2).sp),
    titleLarge = Base.titleLarge.copy(fontWeight = FontWeight.SemiBold),
    titleMedium = Base.titleMedium.copy(fontWeight = FontWeight.SemiBold),
    titleSmall = Base.titleSmall.copy(fontWeight = FontWeight.SemiBold),
    bodyLarge = Base.bodyLarge.copy(lineHeight = 24.sp),
    bodyMedium = Base.bodyMedium.copy(lineHeight = 21.sp),
    bodySmall = Base.bodySmall.copy(lineHeight = 17.sp),
    labelLarge = TextStyle(fontWeight = FontWeight.SemiBold, fontSize = 14.sp, lineHeight = 20.sp),
)

@Composable
fun FamilyTheme(dark: Boolean = isSystemInDarkTheme(), content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = if (dark) Dark else Light, typography = AppTypography, shapes = AppShapes, content = content)
}
