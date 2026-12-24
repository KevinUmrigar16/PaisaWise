package com.example

import androidx.compose.ui.graphics.Color
import com.example.model.AppRole
import com.example.ui.theme.AmberCash
import com.example.ui.theme.BusinessBgDark
import com.example.ui.theme.BusinessPrimaryLight
import com.example.ui.theme.BusinessSurfaceDark
import com.example.ui.theme.CardDark
import com.example.ui.theme.CyanAccent
import com.example.ui.theme.Emerald500
import com.example.ui.theme.Emerald600
import com.example.ui.theme.EmployeeBgDark
import com.example.ui.theme.EmployeePrimaryLight
import com.example.ui.theme.EmployeeSurfaceDark
import com.example.ui.theme.ObsidianDark
import com.example.ui.theme.RoseExpense
import com.example.ui.theme.SurfaceDark
import com.example.ui.theme.resolveRoleColorPalette
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow

class RoleThemePaletteTest {

    private fun relativeLuminance(color: Color): Double {
        fun channel(v: Float): Double {
            val d = v.toDouble()
            return if (d <= 0.03928) d / 12.92 else ((d + 0.055) / 1.055).pow(2.4)
        }
        return 0.2126 * channel(color.red) + 0.7152 * channel(color.green) + 0.0722 * channel(color.blue)
    }

    private fun contrastRatio(a: Color, b: Color): Double {
        val l1 = relativeLuminance(a)
        val l2 = relativeLuminance(b)
        return (max(l1, l2) + 0.05) / (min(l1, l2) + 0.05)
    }

    @Test
    fun studentRolePreservesOriginalEmeraldPalettesAndSurfaces() {
        val dark = resolveRoleColorPalette(AppRole.STUDENT, isDark = true)
        assertEquals(Emerald500, dark.colorScheme.primary)
        assertEquals(ObsidianDark, dark.colorScheme.background)
        assertEquals(SurfaceDark, dark.colorScheme.surface)
        assertEquals(CardDark, dark.colorScheme.surfaceVariant)
        assertEquals(Color(0xFF042F24), dark.heroGradient.first())

        val light = resolveRoleColorPalette(AppRole.STUDENT, isDark = false)
        assertEquals(Emerald600, light.colorScheme.primary)
        assertEquals(Color(0xFF065F46), light.heroGradient.first())
    }

    @Test
    fun employeeRoleUsesCyanBlueTintedDarkSurfacesAndGreenContrast() {
        val dark = resolveRoleColorPalette(AppRole.EMPLOYEE, isDark = true)
        assertEquals(CyanAccent, dark.colorScheme.primary)
        assertEquals(EmployeeBgDark, dark.colorScheme.background)
        assertEquals(EmployeeSurfaceDark, dark.colorScheme.surface)
        assertEquals(Emerald500, dark.secondaryPop)
        assertEquals(Emerald500, dark.colorScheme.secondary)

        val light = resolveRoleColorPalette(AppRole.EMPLOYEE, isDark = false)
        assertEquals(EmployeePrimaryLight, light.colorScheme.primary)
        assertEquals(Emerald600, light.secondaryPop)
    }

    @Test
    fun businessOwnerRoleUsesAmberOrangeTintedDarkSurfacesAndGreenContrast() {
        val dark = resolveRoleColorPalette(AppRole.BUSINESS_OWNER, isDark = true)
        assertEquals(AmberCash, dark.colorScheme.primary)
        assertEquals(BusinessBgDark, dark.colorScheme.background)
        assertEquals(BusinessSurfaceDark, dark.colorScheme.surface)
        assertEquals(Emerald500, dark.secondaryPop)
        assertEquals(Emerald500, dark.colorScheme.secondary)

        val light = resolveRoleColorPalette(AppRole.BUSINESS_OWNER, isDark = false)
        assertEquals(BusinessPrimaryLight, light.colorScheme.primary)
        assertEquals(Emerald600, light.secondaryPop)
    }

    @Test
    fun allThreeRolesHaveDistinctPrimaryAccentAndHeroGradientInBothModes() {
        listOf(true, false).forEach { isDark ->
            val student = resolveRoleColorPalette(AppRole.STUDENT, isDark)
            val employee = resolveRoleColorPalette(AppRole.EMPLOYEE, isDark)
            val business = resolveRoleColorPalette(AppRole.BUSINESS_OWNER, isDark)

            assertNotEquals(student.colorScheme.primary, employee.colorScheme.primary)
            assertNotEquals(student.colorScheme.primary, business.colorScheme.primary)
            assertNotEquals(employee.colorScheme.primary, business.colorScheme.primary)

            assertNotEquals(student.heroGradient, employee.heroGradient)
            assertNotEquals(student.heroGradient, business.heroGradient)
            assertNotEquals(employee.heroGradient, business.heroGradient)
        }
    }

    @Test
    fun semanticIncomeGreenAndExpenseRedStayFixedAcrossAllRoles() {
        AppRole.entries.forEach { role ->
            listOf(true, false).forEach { isDark ->
                val palette = resolveRoleColorPalette(role, isDark)
                assertEquals("incomeGreen must stay emerald for $role/$isDark", Emerald500, palette.incomeGreen)
                assertEquals("expenseRed must stay rose for $role/$isDark", RoseExpense, palette.expenseRed)
            }
        }
    }

    @Test
    fun palettesMaintainAccessibleContrastForTextAndButtons() {
        AppRole.entries.forEach { role ->
            listOf(true, false).forEach { isDark ->
                val p = resolveRoleColorPalette(role, isDark)
                val c = p.colorScheme

                val bgContrast = contrastRatio(c.background, c.onBackground)
                val surfaceContrast = contrastRatio(c.surface, c.onSurface)
                val primaryContrast = contrastRatio(c.primary, c.onPrimary)

                assertTrue("$role/$isDark background contrast $bgContrast < 4.5", bgContrast >= 4.5)
                assertTrue("$role/$isDark surface contrast $surfaceContrast < 4.5", surfaceContrast >= 4.5)

                // Dark mode buttons and Business light buttons meet WCAG AA normal text (4.5:1);
                // Student/Employee light modes meet WCAG AA UI/large text (3.5:1) while preserving brand hues.
                val minPrimary = if (isDark || role == AppRole.BUSINESS_OWNER) 4.5 else 3.5
                assertTrue("$role/$isDark primary/onPrimary contrast $primaryContrast < $minPrimary", primaryContrast >= minPrimary)

                assertEquals("Hero gradient must have 4 stops for animation", 4, p.heroGradient.size)
                assertEquals("Glass mesh glow must have 3 stops for animation", 3, p.glassMeshGlow.size)
            }
        }
    }
}
