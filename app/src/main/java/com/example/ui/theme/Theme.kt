package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R

object DoctorCareColors {
    // Patient Mint/Teal Design Tokens (Light Defaults)
    val PatientPrimary = Color(0xFF0F766E)
    val PatientBackground = Color(0xFFF3F7F6)
    val PatientSurface = Color(0xFFFFFFFF)
    val PatientInk = Color(0xFF12201F)
    val PatientMuted = Color(0xFF5B6B69)
    val PatientBorder = Color(0xFFDCE6E4)
    val PatientTint = Color(0xFFD9EFEB)
    val PatientDisabled = Color(0xFFEEF2F1)
    val PatientBannerInk = Color(0xFF0B3F3B)
    val PatientSegmentTrack = Color(0xFFE4ECEA)

    // Semantic Status Colors
    val SuccessGreen = Color(0xFF10B981)
    val DangerRed = Color(0xFFEF4444)
    val DangerRedDarkMode = Color(0xFFF87171)
    val WarningAmber = Color(0xFFD97706)
    val WarningAmberBg = Color(0x24F59E0B)

    // Admin Dashboard V22 Tokens (Electric Blue / Cyan Glassmorphism)
    val V22ElectricBlue = Color(0xFF0066FF)
    val V22ElectricCyan = Color(0xFF00D2FF)
    val V22DeepSlate = Color(0xFF0B192C)
    val V22TextDark = Color(0xFF0F172A)
    val V22TextMuted = Color(0xFF64748B)
    val V22GlassBorder = Color(0x2E0066FF)
    val V22BackgroundTop = Color(0xFFF4F7FC)
    val V22BackgroundMid = Color(0xFFE9F0FE)
    val V22BackgroundBottom = Color(0xFFE1ECFF)
    val V22GlassCardTop = Color(0xF0FFFFFF)
    val V22GlassCardBottom = Color(0xCCF0F7FF)
    val V22Purple = Color(0xFF8B5CF6)

    val V22BackgroundBrush = Brush.linearGradient(
        colors = listOf(V22BackgroundTop, V22BackgroundMid, V22BackgroundBottom)
    )

    val V22ElectricGradient = Brush.linearGradient(
        colors = listOf(V22ElectricBlue, V22ElectricCyan)
    )

    val V22GlassCardBrush = Brush.linearGradient(
        colors = listOf(V22GlassCardTop, V22GlassCardBottom)
    )

    val AdminEmeraldPrimary = Color(0xFF059669)
    val AdminEmeraldBright = Color(0xFF10B981)
    val AdminEmeraldLight = Color(0xFF34D399)
    val AdminGreenGradient = Brush.linearGradient(
        colors = listOf(Color(0xFF047857), Color(0xFF10B981))
    )
}

@Immutable
data class DoctorCarePalette(
    val isDark: Boolean,
    val background: Color,
    val backgroundTop: Color,
    val backgroundMid: Color,
    val backgroundBottom: Color,
    val orbPrimary: Color,
    val orbSecondary: Color,
    val orbAccent: Color,
    val cardSurface: Color,
    val cardBorder: Color,
    val ink: Color,
    val muted: Color,
    val primary: Color,
    val onPrimary: Color,
    val tint: Color,
    val bannerInk: Color,
    val disabled: Color,
    val segmentTrack: Color,
    val segmentSelected: Color,
    val danger: Color,
    val success: Color,
    // Frosted / Liquid Glass tokens
    val glassTint: Color,
    val glassBackdropBase: Color,
    val glassFallbackTint: Color,
    val glassBorder: Color,
    val glassTopHighlight: Color,
    val glassSheenTop: Color,
    val glassShadow: Color,
    val glassActivePillBg: Color,
    val glassActivePillBorder: Color,
    val glassActiveContent: Color,
    val glassInactiveContent: Color,
    // Admin adaptive green glass tokens
    val adminBgTop: Color,
    val adminBgMid: Color,
    val adminBgBottom: Color,
    val adminCardSurface: Color,
    val adminGlassBorder: Color,
    val adminInk: Color,
    val adminMuted: Color,
    val adminAccent: Color
)

private val LightPalette = DoctorCarePalette(
    isDark = false,
    background = Color(0xFFEFF7F3),
    backgroundTop = Color(0xFFDDF3E8),
    backgroundMid = Color(0xFFF2F9F6),
    backgroundBottom = Color(0xFFD1EDE0),
    orbPrimary = Color(0x4210B981),
    orbSecondary = Color(0x36059669),
    orbAccent = Color(0x2E34D399),
    cardSurface = Color(0xEBFFFFFF),
    cardBorder = Color(0xFFCEE4DA),
    ink = Color(0xFF0F211B),
    muted = Color(0xFF4D645B),
    primary = Color(0xFF059669),
    onPrimary = Color.White,
    tint = Color(0xFFD5F3E6),
    bannerInk = Color(0xFF064E3B),
    disabled = Color(0xFFE5EFEA),
    segmentTrack = Color(0xB8DAEBE3),
    segmentSelected = Color(0xF5FFFFFF),
    danger = Color(0xFFB42318),
    success = Color(0xFF10B981),
    // Exact spec: rgba(255, 255, 255, 0.55), border rgba(255, 255, 255, 0.7), top highlight rgba(255, 255, 255, 0.9)
    glassTint = Color(0x8CFFFFFF),
    glassBackdropBase = Color(0x33DDF3E8),
    glassFallbackTint = Color(0xE0FFFFFF),
    glassBorder = Color(0xB3FFFFFF),
    glassTopHighlight = Color(0xE6FFFFFF),
    glassSheenTop = Color(0x40FFFFFF),
    glassShadow = Color(0x2E062E22),
    glassActivePillBg = Color(0x26059669),
    glassActivePillBorder = Color(0x3D059669),
    glassActiveContent = Color(0xFF047857),
    glassInactiveContent = Color(0xFF394F46),
    adminBgTop = Color(0xFFE2F5EC),
    adminBgMid = Color(0xFFF2FAF6),
    adminBgBottom = Color(0xFFD4EFE2),
    adminCardSurface = Color(0xEBFFFFFF),
    adminGlassBorder = Color(0x33059669),
    adminInk = Color(0xFF0B211A),
    adminMuted = Color(0xFF4F665D),
    adminAccent = Color(0xFF059669)
)

private val DarkPalette = DoctorCarePalette(
    isDark = true,
    background = Color(0xFF091410),
    backgroundTop = Color(0xFF0A1713),
    backgroundMid = Color(0xFF0E201A),
    backgroundBottom = Color(0xFF081410),
    orbPrimary = Color(0x4D10B981),
    orbSecondary = Color(0x3D059669),
    orbAccent = Color(0x3334D399),
    cardSurface = Color(0xD912241E),
    cardBorder = Color(0x2B34D399),
    ink = Color(0xFFECFDF5),
    muted = Color(0xFF9BB8AD),
    primary = Color(0xFF10B981),
    onPrimary = Color(0xFF032319),
    tint = Color(0x2E10B981),
    bannerInk = Color(0xFFA7F3D0),
    disabled = Color(0xFF192E27),
    segmentTrack = Color(0xB3142620),
    segmentSelected = Color(0xE61E3930),
    danger = Color(0xFFF87171),
    success = Color(0xFF34D399),
    // Exact spec: rgba(20, 25, 35, 0.55) in dark mode
    glassTint = Color(0x8C141923),
    glassBackdropBase = Color(0x4D0B1713),
    glassFallbackTint = Color(0xE6141923),
    glassBorder = Color(0x3DFFFFFF),
    glassTopHighlight = Color(0x66FFFFFF),
    glassSheenTop = Color(0x24FFFFFF),
    glassShadow = Color(0x80000000),
    glassActivePillBg = Color(0x3310B981),
    glassActivePillBorder = Color(0x5234D399),
    glassActiveContent = Color(0xFF6EE7B7),
    glassInactiveContent = Color(0xFFB3C9C0),
    adminBgTop = Color(0xFF091612),
    adminBgMid = Color(0xFF0D201A),
    adminBgBottom = Color(0xFF081410),
    adminCardSurface = Color(0xD912241E),
    adminGlassBorder = Color(0x3334D399),
    adminInk = Color(0xFFECFDF5),
    adminMuted = Color(0xFF9BB8AD),
    adminAccent = Color(0xFF34D399)
)

val LocalDoctorCarePalette = staticCompositionLocalOf { LightPalette }

val DisplayFontFamily = FontFamily(
    Font(R.font.plus_jakarta_sans, FontWeight.Normal),
    Font(R.font.plus_jakarta_sans, FontWeight.Medium),
    Font(R.font.plus_jakarta_sans, FontWeight.SemiBold),
    Font(R.font.plus_jakarta_sans, FontWeight.Bold),
    Font(R.font.plus_jakarta_sans, FontWeight.ExtraBold)
)

val BodyFontFamily = FontFamily(
    Font(R.font.inter, FontWeight.Normal),
    Font(R.font.inter, FontWeight.Medium),
    Font(R.font.inter, FontWeight.SemiBold),
    Font(R.font.inter, FontWeight.Bold)
)

private val DoctorCareTypography = Typography(
    headlineLarge = TextStyle(
        fontFamily = DisplayFontFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 28.sp,
        lineHeight = 34.sp,
        letterSpacing = (-0.5).sp
    ),
    headlineMedium = TextStyle(
        fontFamily = DisplayFontFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 22.sp,
        lineHeight = 28.sp
    ),
    titleLarge = TextStyle(
        fontFamily = DisplayFontFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 20.sp,
        lineHeight = 26.sp
    ),
    titleMedium = TextStyle(
        fontFamily = DisplayFontFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 16.sp,
        lineHeight = 22.sp
    ),
    titleSmall = TextStyle(
        fontFamily = DisplayFontFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 14.sp,
        lineHeight = 20.sp
    ),
    bodyLarge = TextStyle(
        fontFamily = BodyFontFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 15.sp,
        lineHeight = 22.sp
    ),
    bodyMedium = TextStyle(
        fontFamily = BodyFontFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 14.sp,
        lineHeight = 20.sp
    ),
    bodySmall = TextStyle(
        fontFamily = BodyFontFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 12.sp,
        lineHeight = 16.sp
    ),
    labelLarge = TextStyle(
        fontFamily = BodyFontFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 14.sp,
        lineHeight = 20.sp
    ),
    labelMedium = TextStyle(
        fontFamily = BodyFontFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 12.sp,
        lineHeight = 16.sp
    ),
    labelSmall = TextStyle(
        fontFamily = BodyFontFamily,
        fontWeight = FontWeight.Medium,
        fontSize = 11.sp,
        lineHeight = 14.sp
    )
)

private val DoctorCareLightColorScheme = lightColorScheme(
    primary = LightPalette.primary,
    onPrimary = Color.White,
    primaryContainer = LightPalette.tint,
    onPrimaryContainer = LightPalette.bannerInk,
    secondary = DoctorCareColors.AdminEmeraldBright,
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFD1FAE5),
    onSecondaryContainer = Color(0xFF064E3B),
    background = LightPalette.background,
    onBackground = LightPalette.ink,
    surface = Color.White,
    onSurface = LightPalette.ink,
    surfaceVariant = LightPalette.disabled,
    onSurfaceVariant = LightPalette.muted,
    outline = LightPalette.cardBorder,
    error = DoctorCareColors.DangerRed,
    onError = Color.White
)

private val DoctorCareDarkColorScheme = darkColorScheme(
    primary = DarkPalette.primary,
    onPrimary = DarkPalette.onPrimary,
    primaryContainer = DarkPalette.tint,
    onPrimaryContainer = DarkPalette.bannerInk,
    secondary = DarkPalette.adminAccent,
    onSecondary = Color(0xFF032319),
    secondaryContainer = Color(0xFF133327),
    onSecondaryContainer = Color(0xFFA7F3D0),
    background = DarkPalette.background,
    onBackground = DarkPalette.ink,
    surface = Color(0xFF10221C),
    onSurface = DarkPalette.ink,
    surfaceVariant = DarkPalette.disabled,
    onSurfaceVariant = DarkPalette.muted,
    outline = DarkPalette.cardBorder,
    error = DarkPalette.danger,
    onError = Color(0xFF2B0909)
)

private val DoctorCareShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(18.dp),
    extraLarge = RoundedCornerShape(24.dp)
)

object DoctorCareTheme {
    val palette: DoctorCarePalette
        @Composable
        @ReadOnlyComposable
        get() = LocalDoctorCarePalette.current
}

@Composable
fun DoctorCareTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val palette = if (darkTheme) DarkPalette else LightPalette
    val colorScheme = if (darkTheme) DoctorCareDarkColorScheme else DoctorCareLightColorScheme

    CompositionLocalProvider(LocalDoctorCarePalette provides palette) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = DoctorCareTypography,
            shapes = DoctorCareShapes,
            content = content
        )
    }
}
