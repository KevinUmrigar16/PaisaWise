package com.example.ui.theme

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

// Neo-Fintech Gradient Brushes
val GlassMeshGlow1 = Color(0xFF1E1B4B) // Deep Indigo ambient
val GlassMeshGlow2 = Color(0xFF064E3B) // Dark Emerald ambient
val GlassMeshGlow3 = Color(0xFF0F172A) // Slate Base

// Health Score Glow Brushes
val ExcellentHealthBrush = Brush.linearGradient(
    colors = listOf(Color(0xFF10B981), Color(0xFF06B6D4), Color(0xFF34D399))
)

val HealthyHealthBrush = Brush.linearGradient(
    colors = listOf(Color(0xFF34D399), Color(0xFF10B981), Color(0xFF3B82F6))
)

val FairHealthBrush = Brush.linearGradient(
    colors = listOf(Color(0xFFF59E0B), Color(0xFFF97316), Color(0xFFFBBF24))
)

val AttentionHealthBrush = Brush.linearGradient(
    colors = listOf(Color(0xFFF43F5E), Color(0xFFE11D48), Color(0xFFFB7185))
)

/**
 * Ambient mesh background for neo-fintech vibe with layered radial lighting.
 */
@Composable
fun Modifier.neoMeshBackground(): Modifier {
    val isDark = isAppInDarkTheme()
    return if (isDark) {
        this.background(
            Brush.verticalGradient(
                colors = listOf(
                    Color(0xFF0A0D14),
                    Color(0xFF0D121E),
                    Color(0xFF0B101B)
                )
            )
        )
    } else {
        this.background(
            Brush.verticalGradient(
                colors = listOf(
                    Color(0xFFF8FAFC),
                    Color(0xFFF1F5F9),
                    Color(0xFFF8FAFC)
                )
            )
        )
    }
}

/**
 * Reusable Frosted Glass Surface Container with subtle gradient border and translucent surface.
 */
@Composable
fun NeoGlassCard(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(24.dp),
    borderGlowColor: Color = Color.White.copy(alpha = 0.16f),
    content: @Composable BoxScope.() -> Unit
) {
    com.example.ui.components.GlassCard(
        modifier = modifier,
        shape = shape,
        borderGlowColor = borderGlowColor,
        content = content
    )
}
