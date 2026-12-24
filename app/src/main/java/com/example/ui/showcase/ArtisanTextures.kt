package com.example.ui.showcase

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlin.math.cos
import kotlin.math.sin

// =========================================================================
// HARDWARE / SYNTH SHADER BRUSHES
// =========================================================================

val AcidLimeGlowBrush = Brush.linearGradient(
    colors = listOf(HardwareAcidLimeGlow, HardwareAcidLime, HardwareAcidLimeDark)
)

val SafetyOrangeBrush = Brush.linearGradient(
    colors = listOf(HardwareOrangeGlow, HardwareSafetyOrange, Color(0xFFC43300))
)

val MachinedGunmetalBrush = Brush.linearGradient(
    colors = listOf(Color(0xFF2C3545), Color(0xFF181D26), Color(0xFF0F1218))
)

val RawAluminumBrush = Brush.linearGradient(
    colors = listOf(Color(0xFFF7F5EE), Color(0xFFE4DFD2), Color(0xFFD6CFC0))
)

/**
 * Draws a machined industrial Torx / cross screw fastener onto canvas.
 */
fun DrawScope.drawTorxScrew(
    center: Offset,
    radius: Float,
    isDark: Boolean = true
) {
    val rimColor = if (isDark) Color(0xFF333D4F) else Color(0xFFB5AD9A)
    val headColor = if (isDark) Color(0xFF1E2430) else Color(0xFFDFDACB)
    val slotColor = if (isDark) Color(0xFF0C0E13) else Color(0xFF7A7263)

    // Outer machined rim
    drawCircle(color = rimColor, radius = radius, center = center)
    drawCircle(color = headColor, radius = radius * 0.8f, center = center)

    // Inner screw slot cross
    val slotLen = radius * 0.5f
    val sw = 1.25f

    drawLine(slotColor, Offset(center.x - slotLen, center.y), Offset(center.x + slotLen, center.y), sw)
    drawLine(slotColor, Offset(center.x, center.y - slotLen), Offset(center.x, center.y + slotLen), sw)
}

/**
 * Draws a physical serrated receipt paper tear-off edge.
 */
fun DrawScope.drawSerratedReceiptEdge(
    y: Float,
    toothWidth: Float = 14f,
    toothHeight: Float = 6f,
    color: Color
) {
    val path = Path()
    var x = 0f
    path.moveTo(0f, y)

    var goingDown = true
    while (x < size.width) {
        val nextX = (x + toothWidth / 2f).coerceAtMost(size.width)
        val nextY = if (goingDown) y + toothHeight else y
        path.lineTo(nextX, nextY)
        x = nextX
        goingDown = !goingDown
    }
    path.lineTo(size.width, y)
    path.close()

    drawPath(path, color)
}

/**
 * Draws an authentic retail/terminal barcode graphic onto canvas.
 */
fun DrawScope.drawBarcode(
    topLeft: Offset,
    width: Float,
    height: Float,
    color: Color
) {
    val barPattern = listOf(2f, 1f, 3f, 1f, 1f, 2f, 4f, 1f, 2f, 1f, 3f, 2f, 1f, 4f, 1f, 2f, 1f, 3f)
    var currentX = topLeft.x
    val scale = width / 45f

    barPattern.forEach { barWidthFactor ->
        val bw = barWidthFactor * scale
        drawRect(
            color = color,
            topLeft = Offset(currentX, topLeft.y),
            size = Size(bw, height)
        )
        currentX += (bw + (1.5f * scale))
    }
}

/**
 * Architectural micro-perforated chassis grille.
 */
@Composable
fun Modifier.hardwareChassisGrid(
    spacing: Dp = 16.dp,
    dotRadius: Dp = 1.dp
): Modifier {
    val isDark = isSystemInDarkTheme()
    val dotColor = if (isDark) Color(0xFF283142).copy(alpha = 0.55f) else Color(0xFFB8B09F).copy(alpha = 0.45f)

    return this.drawBehind {
        val spacingPx = spacing.toPx()
        val radiusPx = dotRadius.toPx()

        var x = spacingPx / 2
        while (x < size.width) {
            var y = spacingPx / 2
            while (y < size.height) {
                drawCircle(color = dotColor, radius = radiusPx, center = Offset(x, y))
                y += spacingPx
            }
            x += spacingPx
        }
    }
}

/**
 * Micro-grain polycarbonate / brushed metal texture.
 */
@Composable
fun Modifier.polycarbonateGrain(
    opacity: Float = 0.04f
): Modifier {
    val isDark = isSystemInDarkTheme()
    val grainColor = if (isDark) Color.White.copy(alpha = opacity) else Color(0xFF1A1F2B).copy(alpha = opacity * 0.75f)

    return this.drawBehind {
        val step = 4.dp.toPx()
        var offset = -size.height
        while (offset < size.width) {
            drawLine(
                color = grainColor,
                start = Offset(offset, 0f),
                end = Offset(offset + size.height, size.height),
                strokeWidth = 0.75f
            )
            offset += step
        }
    }
}
