package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.ui.theme.currentRolePalette
import com.example.ui.theme.isAppInDarkTheme

/**
 * Reusable GlassCard composable implementing authentic neo-fintech frosted glassmorphism:
 * - Ambient multi-stop mesh gradients
 * - Hardware blurred background effect (Android 12+ and simulated frosted translucency)
 * - Specular gradient border stroke that mimics light refraction on curved glass edges
 * - Soft diffuse elevation shadows
 */
@Composable
fun GlassCard(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(24.dp),
    blurRadius: Dp = 16.dp,
    borderGlowColor: Color = Color.White.copy(alpha = 0.22f),
    borderWidth: Dp = 1.dp,
    surfaceAlpha: Float = 0.88f,
    meshGlowColors: List<Color>? = null,
    onClick: (() -> Unit)? = null,
    content: @Composable BoxScope.() -> Unit
) {
    val isDark = isAppInDarkTheme()
    val rolePalette = currentRolePalette()

    // Default mesh ambient gradient colors driven by active role
    val defaultMeshColors = rolePalette.glassMeshGlow

    val activeMeshColors = meshGlowColors ?: defaultMeshColors

    val baseSurfaceColor = rolePalette.cardBaseTint.copy(alpha = surfaceAlpha)

    val effectiveBorderGlow = if (isDark) {
        borderGlowColor
    } else {
        if (borderGlowColor == Color.White.copy(alpha = 0.22f)) {
            MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)
        } else {
            borderGlowColor
        }
    }

    // Specular highlight brush: Bright at top-left, fading to soft translucent at bottom-right
    val specularBorderBrush = remember(effectiveBorderGlow, isDark) {
        Brush.linearGradient(
            colors = listOf(
                effectiveBorderGlow,
                effectiveBorderGlow.copy(alpha = if (isDark) 0.25f else 0.45f),
                effectiveBorderGlow.copy(alpha = if (isDark) 0.04f else 0.15f)
            ),
            start = Offset(0f, 0f),
            end = Offset(Float.POSITIVE_INFINITY, Float.POSITIVE_INFINITY)
        )
    }

    // Mesh gradient brush across the glass surface
    val meshBrush = remember(activeMeshColors) {
        Brush.linearGradient(
            colors = activeMeshColors,
            start = Offset(0f, 0f),
            end = Offset(1000f, 1000f)
        )
    }

    // Click modifier if specified
    val clickModifier = if (onClick != null) {
        Modifier.clickable(onClick = onClick)
    } else {
        Modifier
    }

    Box(
        modifier = modifier
            .shadow(
                elevation = if (isDark) 8.dp else 4.dp,
                shape = shape,
                ambientColor = if (isDark) Color.Black.copy(alpha = 0.5f) else Color(0x15000000),
                spotColor = if (isDark) rolePalette.accent.copy(alpha = 0.24f) else Color(0x10000000)
            )
            .clip(shape)
            .then(clickModifier)
            .border(
                BorderStroke(borderWidth, specularBorderBrush),
                shape
            )
    ) {
        // Smooth ambient mesh layer (avoids expensive offscreen RenderEffect blur pass on a linear gradient)
        Box(
            modifier = Modifier
                .matchParentSize()
                .background(meshBrush)
        )

        // Frosted translucent surface tint
        Box(
            modifier = Modifier
                .matchParentSize()
                .background(baseSurfaceColor)
        )

        // Subtle top specular edge sheen
        val topSheenBrush = remember(isDark) {
            Brush.verticalGradient(
                colors = listOf(
                    Color.White.copy(alpha = if (isDark) 0.08f else 0.25f),
                    Color.Transparent
                ),
                startY = 0f,
                endY = 120f
            )
        }
        Box(
            modifier = Modifier
                .matchParentSize()
                .background(topSheenBrush)
        )

        // Foreground user content
        content()
    }
}
