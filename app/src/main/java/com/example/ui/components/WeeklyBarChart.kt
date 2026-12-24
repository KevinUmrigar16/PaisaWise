package com.example.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.viewmodel.DaySpend
import java.util.Locale

@Composable
fun WeeklyBarChart(
    days: List<DaySpend>,
    currencySymbol: String,
    modifier: Modifier = Modifier
) {
    if (days.isEmpty()) return

    val maxSpend = (days.maxOfOrNull { it.amount } ?: 1.0).coerceAtLeast(100.0)
    val animatedProgress = remember { Animatable(0f) }

    LaunchedEffect(days) {
        animatedProgress.animateTo(
            targetValue = 1f,
            animationSpec = tween(durationMillis = 700)
        )
    }

    val primaryColor = MaterialTheme.colorScheme.primary
    val secondaryColor = MaterialTheme.colorScheme.secondary
    val surfaceVariant = MaterialTheme.colorScheme.surfaceVariant

    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(130.dp)
                .padding(horizontal = 4.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Bottom
        ) {
            days.forEach { day ->
                val ratio = ((day.amount / maxSpend).toFloat() * animatedProgress.value).coerceIn(0.06f, 1f)

                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.weight(1f)
                ) {
                    if (day.amount > 0) {
                        Text(
                            text = "$currencySymbol${String.format(Locale.getDefault(), "%.0f", day.amount)}",
                            fontSize = 9.sp,
                            fontWeight = if (day.isToday) FontWeight.Bold else FontWeight.Normal,
                            color = if (day.isToday) primaryColor else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    } else {
                        Text(text = "-", fontSize = 9.sp, color = MaterialTheme.colorScheme.outline)
                    }

                    Spacer(modifier = Modifier.height(4.dp))

                    // Bar
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(0.55f)
                            .height(90.dp),
                        contentAlignment = Alignment.BottomCenter
                    ) {
                        Canvas(modifier = Modifier.fillMaxWidth().fillMaxHeight(ratio)) {
                            val brush = if (day.isToday) {
                                Brush.verticalGradient(
                                    colors = listOf(primaryColor, primaryColor.copy(alpha = 0.7f))
                                )
                            } else {
                                Brush.verticalGradient(
                                    colors = listOf(
                                        secondaryColor.copy(alpha = 0.8f),
                                        secondaryColor.copy(alpha = 0.4f)
                                    )
                                )
                            }
                            drawRoundRect(
                                brush = brush,
                                topLeft = Offset.Zero,
                                size = Size(size.width, size.height),
                                cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx())
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(6.dp))

                    Surface(
                        shape = RoundedCornerShape(4.dp),
                        color = if (day.isToday) primaryColor.copy(alpha = 0.15f) else Color.Transparent
                    ) {
                        Text(
                            text = day.dayLabel,
                            fontSize = 11.sp,
                            fontWeight = if (day.isToday) FontWeight.Bold else FontWeight.Medium,
                            color = if (day.isToday) primaryColor else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp)
                        )
                    }
                }
            }
        }

        val totalWeek = days.sumOf { it.amount }
        if (totalWeek <= 0.0) {
            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = "No spending recorded in the past 7 days",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.align(Alignment.CenterHorizontally)
            )
        }
    }
}
