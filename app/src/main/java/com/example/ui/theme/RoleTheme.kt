package com.example.ui.theme

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import com.example.model.AppRole

/**
 * Role-specific visual palette pairing Material 3 color tokens with extended
 * fintech gradients and glassmorphism tints. Semantic income/expense colors
 * stay fixed (emerald green / rose red) across every role for instant clarity.
 */
@Immutable
data class RoleColorPalette(
    val role: AppRole,
    val isDark: Boolean,
    val colorScheme: ColorScheme,
    val accent: Color,
    val accentLight: Color,
    val accentDeep: Color,
    val secondaryPop: Color,
    val heroGradient: List<Color>,
    val glassMeshGlow: List<Color>,
    val cardBaseTint: Color,
    val cardBorderTint: Color,
    val incomeGreen: Color = Emerald500,
    val expenseRed: Color = RoseExpense
)

fun resolveRoleColorPalette(role: AppRole, isDark: Boolean): RoleColorPalette {
    return when (role) {
        AppRole.STUDENT -> if (isDark) StudentDarkPalette else StudentLightPalette
        AppRole.EMPLOYEE -> if (isDark) EmployeeDarkPalette else EmployeeLightPalette
        AppRole.BUSINESS_OWNER -> if (isDark) BusinessDarkPalette else BusinessLightPalette
    }
}

private val StudentDarkPalette = RoleColorPalette(
    role = AppRole.STUDENT,
    isDark = true,
    colorScheme = darkColorScheme(
        primary = Emerald500,
        onPrimary = Color(0xFF003822),
        primaryContainer = Emerald900,
        onPrimaryContainer = Emerald100,
        secondary = AmberCash,
        onSecondary = Color(0xFF452B00),
        secondaryContainer = Color(0xFF5D3D00),
        onSecondaryContainer = Color(0xFFFFDDB3),
        tertiary = CyanAccent,
        onTertiary = Color(0xFF00363D),
        error = RoseExpense,
        onError = Color.White,
        background = ObsidianDark,
        onBackground = TextPrimaryDark,
        surface = SurfaceDark,
        onSurface = TextPrimaryDark,
        surfaceVariant = CardDark,
        onSurfaceVariant = TextSecondaryDark,
        outline = CardDarkBorder,
        outlineVariant = Color(0xFF263345)
    ),
    accent = Emerald500,
    accentLight = Emerald400,
    accentDeep = Emerald700,
    secondaryPop = TealAccent,
    heroGradient = listOf(
        Color(0xFF042F24),
        Color(0xFF0D3D32),
        Color(0xFF08261F),
        Color(0xFF091F18)
    ),
    glassMeshGlow = listOf(
        Color(0xFF1E1B4B).copy(alpha = 0.35f),
        Color(0xFF064E3B).copy(alpha = 0.24f),
        Color(0xFF0F172A).copy(alpha = 0.62f)
    ),
    cardBaseTint = SurfaceDark,
    cardBorderTint = CardDarkBorder
)

private val StudentLightPalette = RoleColorPalette(
    role = AppRole.STUDENT,
    isDark = false,
    colorScheme = lightColorScheme(
        primary = Emerald600,
        onPrimary = Color.White,
        primaryContainer = Emerald100,
        onPrimaryContainer = Emerald900,
        secondary = AmberCash,
        onSecondary = Color.White,
        secondaryContainer = Color(0xFFFEF3C7),
        onSecondaryContainer = Color(0xFF78350F),
        tertiary = CyanAccent,
        onTertiary = Color.White,
        error = RoseExpense,
        onError = Color.White,
        background = BackgroundLight,
        onBackground = TextPrimaryLight,
        surface = SurfaceLight,
        onSurface = TextPrimaryLight,
        surfaceVariant = Color(0xFFF1F5F9),
        onSurfaceVariant = TextSecondaryLight,
        outline = CardLightBorder,
        outlineVariant = Color(0xFFE2E8F0)
    ),
    accent = Emerald600,
    accentLight = Emerald400,
    accentDeep = Emerald700,
    secondaryPop = TealAccent,
    heroGradient = listOf(
        Color(0xFF065F46),
        Color(0xFF047857),
        Color(0xFF059669),
        Color(0xFF064E3B)
    ),
    glassMeshGlow = listOf(
        Color(0xFFF1F5F9).copy(alpha = 0.60f),
        Color(0xFFD1FAE5).copy(alpha = 0.38f),
        Color(0xFFFFFFFF).copy(alpha = 0.92f)
    ),
    cardBaseTint = SurfaceLight,
    cardBorderTint = CardLightBorder
)

private val EmployeeDarkPalette = RoleColorPalette(
    role = AppRole.EMPLOYEE,
    isDark = true,
    colorScheme = darkColorScheme(
        primary = CyanAccent,
        onPrimary = Color(0xFF002B33),
        primaryContainer = EmployeeContainerDark,
        onPrimaryContainer = EmployeeContainerLight,
        secondary = Emerald500,
        onSecondary = Color(0xFF003822),
        secondaryContainer = Emerald900,
        onSecondaryContainer = Emerald100,
        tertiary = EmployeeSkyLight,
        onTertiary = Color(0xFF002C47),
        error = RoseExpense,
        onError = Color.White,
        background = EmployeeBgDark,
        onBackground = TextPrimaryDark,
        surface = EmployeeSurfaceDark,
        onSurface = TextPrimaryDark,
        surfaceVariant = EmployeeCardDark,
        onSurfaceVariant = Color(0xFF9EB5C9),
        outline = EmployeeBorderDark,
        outlineVariant = Color(0xFF1A2D40)
    ),
    accent = CyanAccent,
    accentLight = EmployeeSkyLight,
    accentDeep = EmployeePrimaryLight,
    secondaryPop = Emerald500,
    heroGradient = listOf(
        Color(0xFF042230),
        Color(0xFF073245),
        Color(0xFF062536),
        Color(0xFF071520)
    ),
    glassMeshGlow = listOf(
        Color(0xFF083344).copy(alpha = 0.42f),
        Color(0xFF064E3B).copy(alpha = 0.16f),
        Color(0xFF071520).copy(alpha = 0.68f)
    ),
    cardBaseTint = EmployeeSurfaceDark,
    cardBorderTint = EmployeeBorderDark
)

private val EmployeeLightPalette = RoleColorPalette(
    role = AppRole.EMPLOYEE,
    isDark = false,
    colorScheme = lightColorScheme(
        primary = EmployeePrimaryLight,
        onPrimary = Color.White,
        primaryContainer = EmployeeContainerLight,
        onPrimaryContainer = EmployeeContainerDark,
        secondary = Emerald600,
        onSecondary = Color.White,
        secondaryContainer = Emerald100,
        onSecondaryContainer = Emerald900,
        tertiary = Color(0xFF0EA5E9),
        onTertiary = Color.White,
        error = RoseExpense,
        onError = Color.White,
        background = EmployeeBgLight,
        onBackground = TextPrimaryLight,
        surface = SurfaceLight,
        onSurface = TextPrimaryLight,
        surfaceVariant = EmployeeSurfaceVariantLight,
        onSurfaceVariant = TextSecondaryLight,
        outline = EmployeeBorderLight,
        outlineVariant = Color(0xFFD9EAF3)
    ),
    accent = EmployeePrimaryLight,
    accentLight = CyanAccent,
    accentDeep = Color(0xFF0369A1),
    secondaryPop = Emerald600,
    heroGradient = listOf(
        Color(0xFF0E7490),
        Color(0xFF0284C7),
        Color(0xFF0369A1),
        Color(0xFF075985)
    ),
    glassMeshGlow = listOf(
        Color(0xFFE6F4F9).copy(alpha = 0.72f),
        Color(0xFFCFFAFE).copy(alpha = 0.42f),
        Color(0xFFFFFFFF).copy(alpha = 0.94f)
    ),
    cardBaseTint = SurfaceLight,
    cardBorderTint = EmployeeBorderLight
)

private val BusinessDarkPalette = RoleColorPalette(
    role = AppRole.BUSINESS_OWNER,
    isDark = true,
    colorScheme = darkColorScheme(
        primary = AmberCash,
        onPrimary = Color(0xFF2B1400),
        primaryContainer = BusinessContainerDark,
        onPrimaryContainer = BusinessContainerLight,
        secondary = Emerald500,
        onSecondary = Color(0xFF003822),
        secondaryContainer = Emerald900,
        onSecondaryContainer = Emerald100,
        tertiary = BusinessOrangePop,
        onTertiary = Color(0xFF2C0E00),
        error = RoseExpense,
        onError = Color.White,
        background = BusinessBgDark,
        onBackground = Color(0xFFFAF6F0),
        surface = BusinessSurfaceDark,
        onSurface = Color(0xFFFAF6F0),
        surfaceVariant = BusinessCardDark,
        onSurfaceVariant = Color(0xFFC4B5A0),
        outline = BusinessBorderDark,
        outlineVariant = Color(0xFF2E2316)
    ),
    accent = AmberCash,
    accentLight = Color(0xFFFBBF24),
    accentDeep = BusinessPrimaryLight,
    secondaryPop = Emerald500,
    heroGradient = listOf(
        Color(0xFF2E1904),
        Color(0xFF402307),
        Color(0xFF291605),
        Color(0xFF160F08)
    ),
    glassMeshGlow = listOf(
        Color(0xFF451A03).copy(alpha = 0.40f),
        Color(0xFF064E3B).copy(alpha = 0.14f),
        Color(0xFF160F08).copy(alpha = 0.70f)
    ),
    cardBaseTint = BusinessSurfaceDark,
    cardBorderTint = BusinessBorderDark
)

private val BusinessLightPalette = RoleColorPalette(
    role = AppRole.BUSINESS_OWNER,
    isDark = false,
    colorScheme = lightColorScheme(
        primary = BusinessPrimaryLight,
        onPrimary = Color.White,
        primaryContainer = BusinessContainerLight,
        onPrimaryContainer = Color(0xFF78350F),
        secondary = Emerald600,
        onSecondary = Color.White,
        secondaryContainer = Emerald100,
        onSecondaryContainer = Emerald900,
        tertiary = Color(0xFFEA580C),
        onTertiary = Color.White,
        error = RoseExpense,
        onError = Color.White,
        background = BusinessBgLight,
        onBackground = Color(0xFF1C1917),
        surface = SurfaceLight,
        onSurface = Color(0xFF1C1917),
        surfaceVariant = BusinessSurfaceVariantLight,
        onSurfaceVariant = Color(0xFF57534E),
        outline = BusinessBorderLight,
        outlineVariant = Color(0xFFF0E4D2)
    ),
    accent = BusinessPrimaryLight,
    accentLight = AmberCash,
    accentDeep = Color(0xFF92400E),
    secondaryPop = Emerald600,
    heroGradient = listOf(
        Color(0xFFB45309),
        Color(0xFFC2410C),
        Color(0xFFD97706),
        Color(0xFF92400E)
    ),
    glassMeshGlow = listOf(
        Color(0xFFFDF3E3).copy(alpha = 0.72f),
        Color(0xFFFEF3C7).copy(alpha = 0.44f),
        Color(0xFFFFFFFF).copy(alpha = 0.94f)
    ),
    cardBaseTint = SurfaceLight,
    cardBorderTint = BusinessBorderLight
)

val LocalRolePalette = staticCompositionLocalOf { StudentDarkPalette }

@Composable
fun currentRolePalette(): RoleColorPalette = LocalRolePalette.current

@Composable
fun animateRoleColorPalette(target: RoleColorPalette): RoleColorPalette {
    val spec = tween<Color>(durationMillis = 350)
    val c = target.colorScheme

    val primary by animateColorAsState(c.primary, spec, label = "role_primary")
    val onPrimary by animateColorAsState(c.onPrimary, spec, label = "role_onPrimary")
    val primaryContainer by animateColorAsState(c.primaryContainer, spec, label = "role_primaryContainer")
    val onPrimaryContainer by animateColorAsState(c.onPrimaryContainer, spec, label = "role_onPrimaryContainer")
    val secondary by animateColorAsState(c.secondary, spec, label = "role_secondary")
    val onSecondary by animateColorAsState(c.onSecondary, spec, label = "role_onSecondary")
    val secondaryContainer by animateColorAsState(c.secondaryContainer, spec, label = "role_secondaryContainer")
    val onSecondaryContainer by animateColorAsState(c.onSecondaryContainer, spec, label = "role_onSecondaryContainer")
    val tertiary by animateColorAsState(c.tertiary, spec, label = "role_tertiary")
    val onTertiary by animateColorAsState(c.onTertiary, spec, label = "role_onTertiary")
    val background by animateColorAsState(c.background, spec, label = "role_background")
    val onBackground by animateColorAsState(c.onBackground, spec, label = "role_onBackground")
    val surface by animateColorAsState(c.surface, spec, label = "role_surface")
    val onSurface by animateColorAsState(c.onSurface, spec, label = "role_onSurface")
    val surfaceVariant by animateColorAsState(c.surfaceVariant, spec, label = "role_surfaceVariant")
    val onSurfaceVariant by animateColorAsState(c.onSurfaceVariant, spec, label = "role_onSurfaceVariant")
    val outline by animateColorAsState(c.outline, spec, label = "role_outline")
    val outlineVariant by animateColorAsState(c.outlineVariant, spec, label = "role_outlineVariant")

    val accent by animateColorAsState(target.accent, spec, label = "role_accent")
    val accentLight by animateColorAsState(target.accentLight, spec, label = "role_accentLight")
    val accentDeep by animateColorAsState(target.accentDeep, spec, label = "role_accentDeep")
    val secondaryPop by animateColorAsState(target.secondaryPop, spec, label = "role_secondaryPop")
    val cardBaseTint by animateColorAsState(target.cardBaseTint, spec, label = "role_cardBaseTint")
    val cardBorderTint by animateColorAsState(target.cardBorderTint, spec, label = "role_cardBorderTint")

    val hero0 by animateColorAsState(target.heroGradient[0], spec, label = "hero0")
    val hero1 by animateColorAsState(target.heroGradient[1], spec, label = "hero1")
    val hero2 by animateColorAsState(target.heroGradient[2], spec, label = "hero2")
    val hero3 by animateColorAsState(target.heroGradient[3], spec, label = "hero3")

    val mesh0 by animateColorAsState(target.glassMeshGlow[0], spec, label = "mesh0")
    val mesh1 by animateColorAsState(target.glassMeshGlow[1], spec, label = "mesh1")
    val mesh2 by animateColorAsState(target.glassMeshGlow[2], spec, label = "mesh2")

    return RoleColorPalette(
        role = target.role,
        isDark = target.isDark,
        colorScheme = c.copy(
            primary = primary,
            onPrimary = onPrimary,
            primaryContainer = primaryContainer,
            onPrimaryContainer = onPrimaryContainer,
            secondary = secondary,
            onSecondary = onSecondary,
            secondaryContainer = secondaryContainer,
            onSecondaryContainer = onSecondaryContainer,
            tertiary = tertiary,
            onTertiary = onTertiary,
            background = background,
            onBackground = onBackground,
            surface = surface,
            onSurface = onSurface,
            surfaceVariant = surfaceVariant,
            onSurfaceVariant = onSurfaceVariant,
            outline = outline,
            outlineVariant = outlineVariant
        ),
        accent = accent,
        accentLight = accentLight,
        accentDeep = accentDeep,
        secondaryPop = secondaryPop,
        heroGradient = listOf(hero0, hero1, hero2, hero3),
        glassMeshGlow = listOf(mesh0, mesh1, mesh2),
        cardBaseTint = cardBaseTint,
        cardBorderTint = cardBorderTint,
        incomeGreen = target.incomeGreen,
        expenseRed = target.expenseRed
    )
}
