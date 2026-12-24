package com.example.ui.showcase

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.example.R

// =========================================================================
// UNMISTAKABLE INDUSTRIAL HARDWARE & TEENAGE ENGINEERING PALETTE
// 100% unique, tactile, and distinct from any generic AI-generated theme.
// =========================================================================

// Iconic Electric Acid Lime (Teenage Engineering / Hardware Synth Signature)
val HardwareAcidLime = Color(0xFFD4FF00)
val HardwareAcidLimeGlow = Color(0xFFE5FF4D)
val HardwareAcidLimeDark = Color(0xFF9EBE00)

// Safety Industrial Orange (Mechanical Hardware & Rocker Switch Accent)
val HardwareSafetyOrange = Color(0xFFFF4800)
val HardwareOrangeGlow = Color(0xFFFF6D2E)

// Blueprint Electric Cyan & Anodized Violet
val HardwareBlueprintCyan = Color(0xFF00F0FF)
val HardwareAnodizedViolet = Color(0xFFA855F7)

// Forged Carbon & Machined Gunmetal Chassis (Dark Mode)
val ChassisCarbonBlack = Color(0xFF090A0D)
val ChassisGunmetalDark = Color(0xFF13161C)
val ChassisGunmetalSurface = Color(0xFF1A1F28)
val ChassisBorderMachined = Color(0xFF28303F)
val ChassisTextPrimary = Color(0xFFF2F5FA)
val ChassisTextSecondary = Color(0xFF8895A7)
val ChassisTextMuted = Color(0xFF556070)

// Raw Machined Aluminum & Warm Chalk Chassis (Light Mode)
val ChassisRawAluminum = Color(0xFFEBE8E1)
val ChassisChalkSurface = Color(0xFFF6F4EE)
val ChassisPaperCard = Color(0xFFFFFFFF)
val ChassisBorderLight = Color(0xFFD2CDBC)
val ChassisTextPrimaryLight = Color(0xFF11141A)
val ChassisTextSecondaryLight = Color(0xFF4C5564)
val ChassisTextMutedLight = Color(0xFF808B9C)

// Hardware Status Signals
val HardwareSignalGreen = Color(0xFF00E676)
val HardwareSignalRed = Color(0xFFFF1744)
val HardwareScrewColor = Color(0xFF718096)
val HardwareGoldFoil = Color(0xFFFFD700)

// =========================================================================
// DISTINCTIVE BESPOKE TYPOGRAPHY: UNBOUNDED + SILKSCREEN + SPACE GROTESK
// =========================================================================

val UnboundedFont = FontFamily(
    Font(R.font.unbounded, FontWeight.Normal),
    Font(R.font.unbounded, FontWeight.Bold)
)

val SilkscreenFont = FontFamily(
    Font(R.font.silkscreen, FontWeight.Normal),
    Font(R.font.silkscreen, FontWeight.Bold)
)

val SpaceGroteskFont = FontFamily(
    Font(R.font.space_grotesk, FontWeight.Normal),
    Font(R.font.space_grotesk, FontWeight.Medium),
    Font(R.font.space_grotesk, FontWeight.SemiBold),
    Font(R.font.space_grotesk, FontWeight.Bold)
)

val MonoFont = FontFamily(
    Font(R.font.jetbrains_mono, FontWeight.Normal),
    Font(R.font.jetbrains_mono, FontWeight.Bold)
)

val SyneFont = FontFamily(
    Font(R.font.syne, FontWeight.Normal),
    Font(R.font.syne, FontWeight.Bold)
)

val UiLabTypography = Typography(
    displayLarge = TextStyle(
        fontFamily = UnboundedFont,
        fontWeight = FontWeight.Bold,
        fontSize = 38.sp,
        lineHeight = 44.sp,
        letterSpacing = (-0.5).sp
    ),
    displayMedium = TextStyle(
        fontFamily = UnboundedFont,
        fontWeight = FontWeight.Bold,
        fontSize = 30.sp,
        lineHeight = 36.sp,
        letterSpacing = (-0.25).sp
    ),
    displaySmall = TextStyle(
        fontFamily = UnboundedFont,
        fontWeight = FontWeight.Bold,
        fontSize = 24.sp,
        lineHeight = 30.sp
    ),
    headlineLarge = TextStyle(
        fontFamily = SpaceGroteskFont,
        fontWeight = FontWeight.Bold,
        fontSize = 22.sp,
        lineHeight = 28.sp
    ),
    headlineMedium = TextStyle(
        fontFamily = SpaceGroteskFont,
        fontWeight = FontWeight.SemiBold,
        fontSize = 19.sp,
        lineHeight = 25.sp
    ),
    headlineSmall = TextStyle(
        fontFamily = SpaceGroteskFont,
        fontWeight = FontWeight.SemiBold,
        fontSize = 17.sp,
        lineHeight = 22.sp
    ),
    titleLarge = TextStyle(
        fontFamily = UnboundedFont,
        fontWeight = FontWeight.Bold,
        fontSize = 16.sp,
        lineHeight = 22.sp
    ),
    titleMedium = TextStyle(
        fontFamily = SpaceGroteskFont,
        fontWeight = FontWeight.SemiBold,
        fontSize = 15.sp,
        lineHeight = 20.sp
    ),
    titleSmall = TextStyle(
        fontFamily = SpaceGroteskFont,
        fontWeight = FontWeight.Medium,
        fontSize = 13.sp,
        lineHeight = 18.sp
    ),
    bodyLarge = TextStyle(
        fontFamily = SpaceGroteskFont,
        fontWeight = FontWeight.Normal,
        fontSize = 15.sp,
        lineHeight = 22.sp
    ),
    bodyMedium = TextStyle(
        fontFamily = SpaceGroteskFont,
        fontWeight = FontWeight.Normal,
        fontSize = 13.sp,
        lineHeight = 18.sp
    ),
    bodySmall = TextStyle(
        fontFamily = SpaceGroteskFont,
        fontWeight = FontWeight.Normal,
        fontSize = 11.sp,
        lineHeight = 15.sp
    ),
    labelLarge = TextStyle(
        fontFamily = SilkscreenFont,
        fontWeight = FontWeight.Bold,
        fontSize = 11.sp,
        lineHeight = 15.sp,
        letterSpacing = 0.5.sp
    ),
    labelMedium = TextStyle(
        fontFamily = SilkscreenFont,
        fontWeight = FontWeight.Normal,
        fontSize = 10.sp,
        lineHeight = 14.sp,
        letterSpacing = 0.5.sp
    ),
    labelSmall = TextStyle(
        fontFamily = SilkscreenFont,
        fontWeight = FontWeight.Normal,
        fontSize = 8.sp,
        lineHeight = 12.sp,
        letterSpacing = 0.5.sp
    )
)

private val DarkHardwareColorScheme = darkColorScheme(
    primary = HardwareAcidLime,
    onPrimary = Color.Black,
    primaryContainer = HardwareAcidLimeDark,
    onPrimaryContainer = Color.White,
    secondary = HardwareSafetyOrange,
    onSecondary = Color.White,
    secondaryContainer = Color(0xFF8A2400),
    onSecondaryContainer = Color.White,
    tertiary = HardwareBlueprintCyan,
    onTertiary = Color.Black,
    background = ChassisCarbonBlack,
    onBackground = ChassisTextPrimary,
    surface = ChassisGunmetalDark,
    onSurface = ChassisTextPrimary,
    surfaceVariant = ChassisGunmetalSurface,
    onSurfaceVariant = ChassisTextSecondary,
    outline = ChassisBorderMachined
)

private val LightHardwareColorScheme = lightColorScheme(
    primary = Color(0xFF6B8200),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFE9FAA0),
    onPrimaryContainer = Color(0xFF2C3600),
    secondary = HardwareSafetyOrange,
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFFFD5C2),
    onSecondaryContainer = Color(0xFF6B1B00),
    tertiary = Color(0xFF007A8A),
    onTertiary = Color.White,
    background = ChassisRawAluminum,
    onBackground = ChassisTextPrimaryLight,
    surface = ChassisChalkSurface,
    onSurface = ChassisTextPrimaryLight,
    surfaceVariant = ChassisPaperCard,
    onSurfaceVariant = ChassisTextSecondaryLight,
    outline = ChassisBorderLight
)

@Composable
fun UiLabTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkHardwareColorScheme else LightHardwareColorScheme

    androidx.compose.runtime.CompositionLocalProvider(com.example.ui.theme.LocalIsDarkTheme provides darkTheme) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = UiLabTypography,
            content = content
        )
    }
}
