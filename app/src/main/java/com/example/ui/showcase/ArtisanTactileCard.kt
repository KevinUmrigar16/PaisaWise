package com.example.ui.showcase

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.border
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * ArtisanTactileCard / MachinedHardwareCard:
 * A distinctive hardware chassis enclosure inspired by precision industrial instruments.
 * Features:
 * - 4 machined Torx fastener screws on the corners
 * - Dual-layer chamfered perimeter border
 * - Tactile micro-brushed surface
 * - Mechanical depth that looks like real engineered hardware
 */
@Composable
fun ArtisanTactileCard(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(14.dp),
    backgroundColor: Color? = null,
    borderColor: Color? = null,
    showScrews: Boolean = true,
    showGrain: Boolean = true,
    accentGlow: Color? = null,
    elevation: Dp = 4.dp,
    content: @Composable BoxScope.() -> Unit
) {
    val isDark = isSystemInDarkTheme()

    val surfaceColor = backgroundColor ?: if (isDark) ChassisGunmetalDark else ChassisChalkSurface
    val primaryBorder = borderColor ?: if (isDark) ChassisBorderMachined else ChassisBorderLight

    Surface(
        modifier = modifier
            .shadow(elevation, shape, clip = false)
            .border(BorderStroke(1.25.dp, primaryBorder), shape)
            .clip(shape),
        shape = shape,
        color = surfaceColor
    ) {
        Box(
            modifier = Modifier
                .then(if (showGrain) Modifier.polycarbonateGrain(0.04f) else Modifier)
                .drawBehind {
                    // Optional subtle accent LED edge indicator
                    accentGlow?.let { glow ->
                        drawRect(
                            color = glow.copy(alpha = 0.85f),
                            topLeft = Offset(0f, 0f),
                            size = androidx.compose.ui.geometry.Size(3.5.dp.toPx(), size.height)
                        )
                    }

                    if (showScrews) {
                        val screwR = 3.5.dp.toPx()
                        val pad = 8.dp.toPx()

                        // 4 Machined Torx Screws on card corners
                        drawTorxScrew(Offset(pad, pad), screwR, isDark)
                        drawTorxScrew(Offset(size.width - pad, pad), screwR, isDark)
                        drawTorxScrew(Offset(pad, size.height - pad), screwR, isDark)
                        drawTorxScrew(Offset(size.width - pad, size.height - pad), screwR, isDark)
                    }
                }
        ) {
            content()
        }
    }
}
