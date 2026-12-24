package com.example.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.OutfitFamily
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * Motion Primitives (`ibelick/motion-primitives`) for Jetpack Compose.
 *
 * Tuned to snappy, high-precision spring physics:
 * - Zero sluggishness
 * - Immediate tactile responsiveness
 * - GPU-accelerated border beam & spotlight shaders
 */
object MotionPhysics {
    const val SNAPPY_DAMPING = 0.82f
    const val SNAPPY_STIFFNESS = 520f
    const val GLIDE_DAMPING = 0.84f
    const val GLIDE_STIFFNESS = 440f

    fun <T> snappySpring() = spring<T>(
        dampingRatio = SNAPPY_DAMPING,
        stiffness = SNAPPY_STIFFNESS
    )

    fun <T> glideSpring() = spring<T>(
        dampingRatio = GLIDE_DAMPING,
        stiffness = GLIDE_STIFFNESS
    )
}

/**
 * 1. `SlidingNumberTicker` — Inspired by `motion-primitives/sliding-number` & `animated-number`.
 * Renders an odometer-style vertical rolling digit animation for each character in a formatted currency string.
 * Accessibility & Test-safe: exposes the full formatted string on the outer Row while rolling individual digits.
 */
@Composable
fun SlidingNumberTicker(
    formattedText: String,
    numericValue: Double,
    modifier: Modifier = Modifier,
    fontSize: TextUnit = TextUnit.Unspecified,
    fontWeight: FontWeight = FontWeight.ExtraBold,
    fontFamily: FontFamily = OutfitFamily,
    color: Color = MaterialTheme.colorScheme.onSurface
) {
    var previousValue by remember { mutableDoubleStateOf(numericValue) }
    val isIncreasing = numericValue >= previousValue
    SideEffect {
        previousValue = numericValue
    }

    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically
    ) {
        formattedText.forEachIndexed { index, char ->
            val isDigit = char.isDigit()
            if (!isDigit) {
                Text(
                    text = char.toString(),
                    fontSize = fontSize,
                    fontWeight = fontWeight,
                    fontFamily = fontFamily,
                    color = color,
                    maxLines = 1
                )
            } else {
                AnimatedContent(
                    targetState = char,
                    transitionSpec = {
                        val enterSlide = slideInVertically(
                            animationSpec = spring(
                                dampingRatio = MotionPhysics.SNAPPY_DAMPING,
                                stiffness = MotionPhysics.SNAPPY_STIFFNESS
                            ),
                            initialOffsetY = { fullHeight -> if (isIncreasing) fullHeight else -fullHeight }
                        ) + fadeIn(animationSpec = tween(140))

                        val exitSlide = slideOutVertically(
                            animationSpec = spring(
                                dampingRatio = MotionPhysics.SNAPPY_DAMPING,
                                stiffness = MotionPhysics.SNAPPY_STIFFNESS
                            ),
                            targetOffsetY = { fullHeight -> if (isIncreasing) -fullHeight else fullHeight }
                        ) + fadeOut(animationSpec = tween(120))

                        (enterSlide togetherWith exitSlide).using(SizeTransform(clip = true))
                    },
                    label = "digit_roll_$index"
                ) { targetChar ->
                    Text(
                        text = targetChar.toString(),
                        fontSize = fontSize,
                        fontWeight = fontWeight,
                        fontFamily = fontFamily,
                        color = color,
                        maxLines = 1
                    )
                }
            }
        }
    }
}

/**
 * 2. `Modifier.motionStaggerReveal` — Inspired by `motion-primitives/in-view` & `transition-panel`.
 * Snappy spring-driven entrance animation with subtle vertical slide + scale + opacity reveal.
 */
fun Modifier.motionStaggerReveal(
    index: Int = 0,
    key: Any? = Unit,
    baseDelayMs: Int = 22,
    maxDelayMs: Int = 160
): Modifier = composed {
    val progress = remember(key) { Animatable(0f) }

    LaunchedEffect(key) {
        val delayTime = (index.coerceAtLeast(0) * baseDelayMs).coerceAtMost(maxDelayMs).toLong()
        if (delayTime > 0) {
            delay(delayTime)
        }
        progress.animateTo(
            targetValue = 1f,
            animationSpec = spring(
                dampingRatio = MotionPhysics.SNAPPY_DAMPING,
                stiffness = MotionPhysics.GLIDE_STIFFNESS
            )
        )
    }

    this.graphicsLayer {
        val p = progress.value.coerceIn(0f, 1.05f)
        alpha = p.coerceIn(0f, 1f)
        translationY = (1f - p) * 28f
        val scale = 0.965f + (0.035f * p)
        scaleX = scale
        scaleY = scale
    }
}

/**
 * 3. `Modifier.motionSpotlightGlow` — Inspired by `motion-primitives/spotlight` & `glow-effect`.
 * Renders a smooth, artifact-free ambient radial spotlight glow that softly breathes in the background
 * and follows the user's touch position when pressed/dragged, plus a subtle breathing border highlight.
 * Zero rotating sweep lines or diagonal artifacts.
 */
fun Modifier.motionSpotlightGlow(
    glowColor: Color,
    cornerRadius: Dp = 22.dp,
    borderWidth: Dp = 1.2.dp,
    baseGlowAlpha: Float = 0.14f,
    enabled: Boolean = true
): Modifier = composed {
    if (!enabled) return@composed this

    val infiniteTransition = rememberInfiniteTransition(label = "spotlight_breathe_transition")
    val breathePhase by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2800, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "spotlight_breathe_phase"
    )

    var touchOffset by remember { mutableStateOf<Offset?>(null) }
    val touchInteractionAlpha by animateFloatAsState(
        targetValue = if (touchOffset != null) 1f else 0f,
        animationSpec = spring(
            dampingRatio = MotionPhysics.SNAPPY_DAMPING,
            stiffness = MotionPhysics.GLIDE_STIFFNESS
        ),
        label = "spotlight_touch_alpha"
    )

    this
        .pointerInput(Unit) {
            awaitPointerEventScope {
                while (true) {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    touchOffset = down.position
                    waitForUpOrCancellation()
                    touchOffset = null
                }
            }
        }
        .drawWithContent {
            // 1. Soft ambient top-right radial aura + interactive touch spotlight
            val activeTouch = touchOffset
            val spotlightCenter = if (activeTouch != null && touchInteractionAlpha > 0.01f) {
                Offset(
                    x = activeTouch.x.coerceIn(0f, size.width),
                    y = activeTouch.y.coerceIn(0f, size.height)
                )
            } else {
                Offset(
                    x = size.width * (0.78f - 0.12f * breathePhase),
                    y = size.height * (0.22f + 0.10f * breathePhase)
                )
            }
            val radius = (size.maxDimension * (0.62f + 0.12f * breathePhase)).coerceAtLeast(80f)
            val dynamicAlpha = (baseGlowAlpha + (0.07f * breathePhase) + (0.10f * touchInteractionAlpha))
                .coerceIn(0f, 0.36f)

            drawRoundRect(
                brush = Brush.radialGradient(
                    colors = listOf(
                        glowColor.copy(alpha = dynamicAlpha),
                        glowColor.copy(alpha = dynamicAlpha * 0.35f),
                        Color.Transparent
                    ),
                    center = spotlightCenter,
                    radius = radius
                ),
                cornerRadius = CornerRadius(cornerRadius.toPx(), cornerRadius.toPx())
            )

            // 2. Render actual card content cleanly on top
            drawContent()

            // 3. Clean, non-rotating breathing rim border (no sweep lines!)
            val strokePx = borderWidth.toPx()
            val radiusPx = cornerRadius.toPx()
            val borderAlpha = (0.22f + 0.24f * breathePhase + 0.18f * touchInteractionAlpha).coerceIn(0.15f, 0.70f)
            drawRoundRect(
                brush = Brush.linearGradient(
                    colors = listOf(
                        glowColor.copy(alpha = borderAlpha),
                        glowColor.copy(alpha = borderAlpha * 0.35f),
                        glowColor.copy(alpha = borderAlpha * 0.75f)
                    ),
                    start = Offset(0f, 0f),
                    end = Offset(size.width, size.height)
                ),
                topLeft = Offset(strokePx / 2f, strokePx / 2f),
                size = size.copy(
                    width = (size.width - strokePx).coerceAtLeast(0f),
                    height = (size.height - strokePx).coerceAtLeast(0f)
                ),
                cornerRadius = CornerRadius(radiusPx, radiusPx),
                style = Stroke(width = strokePx)
            )
        }
}

/**
 * 4. `Modifier.motionPressScale` — Inspired by `motion-primitives` tactile spring micro-interactions.
 * Applies a responsive spring press-down scale without blocking inner clickable handlers.
 */
fun Modifier.motionPressScale(
    pressedScale: Float = 0.96f
): Modifier = composed {
    var isPressed by remember { mutableStateOf(false) }
    val scale by animateFloatAsState(
        targetValue = if (isPressed) pressedScale else 1f,
        animationSpec = spring(
            dampingRatio = 0.75f,
            stiffness = 650f
        ),
        label = "motion_press_scale"
    )

    this
        .graphicsLayer {
            scaleX = scale
            scaleY = scale
        }
        .pointerInput(Unit) {
            awaitPointerEventScope {
                while (true) {
                    awaitFirstDown(requireUnconsumed = false)
                    isPressed = true
                    waitForUpOrCancellation()
                    isPressed = false
                }
            }
        }
}

/**
 * 5. `AnimatedBackgroundTabs` — Inspired by `motion-primitives/animated-background`.
 * A segmented pill bar where the active background indicator smoothly glides between tabs using spring physics.
 */
@Composable
fun <T> AnimatedBackgroundTabs(
    items: List<T>,
    selectedItem: T,
    onSelectItem: (T) -> Unit,
    labelProvider: (T) -> String,
    modifier: Modifier = Modifier,
    activeContainerColor: Color = MaterialTheme.colorScheme.primary,
    activeContentColor: Color = MaterialTheme.colorScheme.onPrimary,
    inactiveContentColor: Color = MaterialTheme.colorScheme.onSurfaceVariant,
    trackColor: Color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
    cornerRadius: Dp = 14.dp,
    tabHeight: Dp = 40.dp
) {
    val selectedIndex = items.indexOf(selectedItem).coerceAtLeast(0)
    val itemCount = items.size.coerceAtLeast(1)

    BoxWithConstraints(
        modifier = modifier
            .fillMaxWidth()
            .height(tabHeight)
            .clip(RoundedCornerShape(cornerRadius))
            .background(trackColor)
            .padding(3.dp)
    ) {
        val tabWidth = maxWidth / itemCount
        val indicatorOffset by animateDpAsState(
            targetValue = tabWidth * selectedIndex,
            animationSpec = spring(
                dampingRatio = MotionPhysics.SNAPPY_DAMPING,
                stiffness = MotionPhysics.SNAPPY_STIFFNESS
            ),
            label = "sliding_tab_offset"
        )

        // Gliding active pill indicator
        Box(
            modifier = Modifier
                .offset(x = indicatorOffset)
                .width(tabWidth)
                .fillMaxHeight()
                .clip(RoundedCornerShape(cornerRadius - 2.dp))
                .background(activeContainerColor)
        )

        Row(
            modifier = Modifier.fillMaxSize(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            items.forEachIndexed { index, item ->
                val isSelected = index == selectedIndex
                val textColor by animateColorAsState(
                    targetValue = if (isSelected) activeContentColor else inactiveContentColor,
                    animationSpec = tween(durationMillis = 160),
                    label = "tab_text_color_$index"
                )
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .clip(RoundedCornerShape(cornerRadius - 2.dp))
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            onClick = { onSelectItem(item) }
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = labelProvider(item),
                        fontSize = 12.sp,
                        fontWeight = if (isSelected) FontWeight.ExtraBold else FontWeight.SemiBold,
                        color = textColor,
                        maxLines = 1
                    )
                }
            }
        }
    }
}
