package com.localpasswordmanager.app.ui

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
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

// 首页使用纯色表面，内页用微蓝灰底衬托字段组。蓝色只指向可执行的操作与焦点。
private val LightColors = lightColorScheme(
    primary = Color(0xFF2059F0),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFE6EEFF),
    onPrimaryContainer = Color(0xFF143FAD),
    inversePrimary = Color(0xFFAAC5FF),
    secondary = Color(0xFF505F78),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFE8EEFA),
    onSecondaryContainer = Color(0xFF334460),
    tertiary = Color(0xFF626084),
    onTertiary = Color(0xFFFFFFFF),
    tertiaryContainer = Color(0xFFEFEBFF),
    onTertiaryContainer = Color(0xFF443688),
    background = Color(0xFFF5F7FB),
    onBackground = Color(0xFF111724),
    surface = Color(0xFFFFFFFF),
    onSurface = Color(0xFF111724),
    surfaceVariant = Color(0xFFE9EEF7),
    onSurfaceVariant = Color(0xFF59667C),
    surfaceTint = Color(0xFF2059F0),
    surfaceDim = Color(0xFFDAE0EB),
    surfaceBright = Color(0xFFFFFFFF),
    surfaceContainerLowest = Color(0xFFFFFFFF),
    surfaceContainerLow = Color(0xFFF6F8FC),
    surfaceContainer = Color(0xFFF0F3F9),
    surfaceContainerHigh = Color(0xFFEBF0F7),
    surfaceContainerHighest = Color(0xFFE4EAF4),
    outline = Color(0xFF7D8696),
    outlineVariant = Color(0xFFE6EAF1),
    inverseSurface = Color(0xFF212B40),
    inverseOnSurface = Color(0xFFF4F6FC),
    error = Color(0xFFAD3036),
    onError = Color(0xFFFFFFFF),
    errorContainer = Color(0xFFFFE9E9),
    onErrorContainer = Color(0xFF832029),
    scrim = Color(0xFF0E1421),
)

private val DarkColors = darkColorScheme(
    primary = Color(0xFF9DBAFF),
    onPrimary = Color(0xFF002D87),
    primaryContainer = Color(0xFF193875),
    onPrimaryContainer = Color(0xFFD5E2FF),
    inversePrimary = Color(0xFF3466EF),
    secondary = Color(0xFFBBC7DB),
    onSecondary = Color(0xFF293249),
    secondaryContainer = Color(0xFF293855),
    onSecondaryContainer = Color(0xFFDFEBFF),
    tertiary = Color(0xFFC9C0FF),
    onTertiary = Color(0xFF302458),
    tertiaryContainer = Color(0xFF473B6A),
    onTertiaryContainer = Color(0xFFECE6FF),
    background = Color(0xFF0B0F18),
    onBackground = Color(0xFFEEF2FA),
    surface = Color(0xFF141B28),
    onSurface = Color(0xFFEEF2FA),
    surfaceVariant = Color(0xFF273247),
    onSurfaceVariant = Color(0xFFB1BDD2),
    surfaceTint = Color(0xFF9DBAFF),
    surfaceDim = Color(0xFF0A101B),
    surfaceBright = Color(0xFF313D51),
    surfaceContainerLowest = Color(0xFF0D131E),
    surfaceContainerLow = Color(0xFF192230),
    surfaceContainer = Color(0xFF1C2739),
    surfaceContainerHigh = Color(0xFF233044),
    surfaceContainerHighest = Color(0xFF29374B),
    outline = Color(0xFF7B889F),
    outlineVariant = Color(0xFF2B374B),
    inverseSurface = Color(0xFFE5ECFC),
    inverseOnSurface = Color(0xFF1B2534),
    error = Color(0xFFFFB5B2),
    onError = Color(0xFF681118),
    errorContainer = Color(0xFF67202A),
    onErrorContainer = Color(0xFFFFD9D9),
    scrim = Color(0xFF03060C),
)

private fun type(size: Int, lineHeight: Int, weight: FontWeight = FontWeight.Normal) = TextStyle(
    fontFamily = FontFamily.Default,
    fontWeight = weight,
    fontSize = size.sp,
    lineHeight = lineHeight.sp,
    letterSpacing = 0.sp,
)

// 中文沿用系统字体，较宽行高让表单、说明和大字体模式保持可读。
private val VaultTypography = Typography(
    displayLarge = type(48, 58, FontWeight.SemiBold),
    displayMedium = type(40, 50, FontWeight.SemiBold),
    displaySmall = type(34, 44, FontWeight.SemiBold),
    headlineLarge = type(30, 40, FontWeight.SemiBold),
    headlineMedium = type(27, 36, FontWeight.SemiBold),
    headlineSmall = type(26, 36, FontWeight.SemiBold),
    titleLarge = type(22, 31, FontWeight.SemiBold),
    titleMedium = type(18, 26, FontWeight.Medium),
    titleSmall = type(14, 21, FontWeight.Medium),
    bodyLarge = type(16, 25),
    bodyMedium = type(14, 22),
    bodySmall = type(13, 20),
    labelLarge = type(16, 23, FontWeight.SemiBold),
    labelMedium = type(12, 18, FontWeight.Medium),
    labelSmall = type(11, 16, FontWeight.Medium),
)

private val VaultShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(23.dp),
    extraLarge = RoundedCornerShape(28.dp),
)

@Composable
fun VaultTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = if (isSystemInDarkTheme()) DarkColors else LightColors,
        typography = VaultTypography,
        shapes = VaultShapes,
        content = content,
    )
}
