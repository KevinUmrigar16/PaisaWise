package com.example.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.TextUnit
import com.example.ui.theme.OutfitFamily
import java.util.Locale

@Composable
fun AnimatedAmountText(
    amount: Double,
    currencySymbol: String,
    modifier: Modifier = Modifier,
    isMasked: Boolean = false,
    fontSize: TextUnit = TextUnit.Unspecified,
    fontWeight: FontWeight = FontWeight.Bold,
    fontFamily: FontFamily = OutfitFamily,
    color: Color = MaterialTheme.colorScheme.onSurface,
    showDecimals: Boolean = true
) {
    if (isMasked) {
        Text(
            text = "$currencySymbol••••••",
            modifier = modifier,
            fontSize = fontSize,
            fontWeight = fontWeight,
            fontFamily = fontFamily,
            color = color
        )
        return
    }

    val animatedAmount by animateFloatAsState(
        targetValue = amount.toFloat(),
        animationSpec = spring(
            dampingRatio = MotionPhysics.SNAPPY_DAMPING,
            stiffness = MotionPhysics.GLIDE_STIFFNESS
        ),
        label = "amount_animation"
    )

    val formatted = if (showDecimals) {
        String.format(Locale.getDefault(), "%,.2f", animatedAmount)
    } else {
        String.format(Locale.getDefault(), "%,.0f", animatedAmount)
    }

    SlidingNumberTicker(
        formattedText = "$currencySymbol$formatted",
        numericValue = amount,
        modifier = modifier,
        fontSize = fontSize,
        fontWeight = fontWeight,
        fontFamily = fontFamily,
        color = color
    )
}
