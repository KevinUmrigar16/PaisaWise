package com.example.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.PieChart
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Fill
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.DefaultCategories
import com.example.viewmodel.CategorySpend
import java.util.Locale
import kotlin.math.atan2

/**
 * Recharts & D3-inspired Interactive Pie and Donut Chart.
 * Features:
 * - Switch between Donut (with central metrics) and solid Pie view
 * - Interactive slice selection (expanded active shape radius like Recharts)
 * - Dynamic central tooltip detailing category, amount, count, and percentage
 * - Interactive legend chips that link to chart slices
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DonutChart(
    categorySpends: List<CategorySpend>,
    totalAmount: Double,
    currencySymbol: String,
    modifier: Modifier = Modifier,
    isPieMode: Boolean = false,
    onSliceSelected: ((CategorySpend?) -> Unit)? = null
) {
    if (categorySpends.isEmpty() || totalAmount <= 0.0) {
        Box(
            modifier = modifier
                .fillMaxWidth()
                .height(180.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = "No category expense records found",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        return
    }

    var selectedSpend by remember { mutableStateOf<CategorySpend?>(null) }
    val animatedProgress = remember { Animatable(0f) }

    LaunchedEffect(categorySpends) {
        animatedProgress.snapTo(0f)
        animatedProgress.animateTo(
            targetValue = 1f,
            animationSpec = tween(durationMillis = 800, easing = FastOutSlowInEasing)
        )
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .testTag("donut_pie_chart"),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.size(220.dp)
        ) {
            Canvas(
                modifier = Modifier
                    .size(200.dp)
                    .pointerInput(categorySpends, totalAmount) {
                        detectTapGestures { tapOffset ->
                            val center = Offset(size.width / 2f, size.height / 2f)
                            val dx = tapOffset.x - center.x
                            val dy = tapOffset.y - center.y
                            val distance = Math.hypot(dx.toDouble(), dy.toDouble()).toFloat()

                            val minDim = minOf(size.width, size.height).toFloat()
                            val outerRadius = minDim / 2f
                            val innerRadius = if (isPieMode) 0f else outerRadius * 0.55f

                            if (distance in innerRadius..outerRadius) {
                                // Calculate angle in degrees from top (-90 deg)
                                var angle = Math.toDegrees(atan2(dy.toDouble(), dx.toDouble())).toFloat()
                                if (angle < 0) angle += 360f
                                // Align with -90 (top start)
                                val chartAngle = (angle + 90f) % 360f

                                var accumulatedAngle = 0f
                                var tappedItem: CategorySpend? = null

                                for (item in categorySpends) {
                                    val sweep = item.percentage * 360f
                                    if (chartAngle >= accumulatedAngle && chartAngle < accumulatedAngle + sweep) {
                                        tappedItem = item
                                        break
                                    }
                                    accumulatedAngle += sweep
                                }

                                selectedSpend = if (selectedSpend?.categoryName == tappedItem?.categoryName) {
                                    null
                                } else {
                                    tappedItem
                                }
                                onSliceSelected?.invoke(selectedSpend)
                            } else if (distance < innerRadius) {
                                // Tapped center: clear selection
                                selectedSpend = null
                                onSliceSelected?.invoke(null)
                            }
                        }
                    }
            ) {
                val baseStrokeWidth = 26.dp.toPx()
                val centerOffset = Offset(size.width / 2, size.height / 2)
                var currentStartAngle = -90f

                if (!isPieMode) {
                    // Donut Background track
                    val baseRadius = (size.minDimension - baseStrokeWidth) / 2
                    drawArc(
                        color = Color.Gray.copy(alpha = 0.12f),
                        startAngle = 0f,
                        sweepAngle = 360f,
                        useCenter = false,
                        topLeft = Offset(centerOffset.x - baseRadius, centerOffset.y - baseRadius),
                        size = Size(baseRadius * 2, baseRadius * 2),
                        style = Stroke(width = baseStrokeWidth)
                    )
                }

                categorySpends.forEach { spend ->
                    val sweep = spend.percentage * 360f * animatedProgress.value
                    val catObj = DefaultCategories.findByName(spend.categoryName)
                    val isSelected = selectedSpend?.categoryName == spend.categoryName

                    if (sweep > 0.5f) {
                        if (isPieMode) {
                            // Full Pie Chart
                            val pieRadius = if (isSelected) (size.minDimension / 2f) else (size.minDimension / 2f - 6.dp.toPx())
                            val pieArcSize = Size(pieRadius * 2, pieRadius * 2)
                            val pieTopLeft = Offset(centerOffset.x - pieRadius, centerOffset.y - pieRadius)

                            drawArc(
                                color = if (isSelected) catObj.color else catObj.color.copy(alpha = 0.9f),
                                startAngle = currentStartAngle,
                                sweepAngle = sweep - (if (categorySpends.size > 1) 1.5f else 0f),
                                useCenter = true,
                                topLeft = pieTopLeft,
                                size = pieArcSize,
                                style = Fill
                            )
                        } else {
                            // Donut Chart with Active Shape
                            val currentStroke = if (isSelected) baseStrokeWidth + 6.dp.toPx() else baseStrokeWidth
                            val radius = (size.minDimension - currentStroke) / 2
                            val arcSize = Size(radius * 2, radius * 2)
                            val topLeft = Offset(centerOffset.x - radius, centerOffset.y - radius)

                            drawArc(
                                color = catObj.color,
                                startAngle = currentStartAngle,
                                sweepAngle = sweep - (if (categorySpends.size > 1) 2.5f else 0f),
                                useCenter = false,
                                topLeft = topLeft,
                                size = arcSize,
                                style = Stroke(width = currentStroke, cap = StrokeCap.Round)
                            )
                        }
                    }
                    currentStartAngle += sweep
                }
            }

            // Center Dynamic Content (Recharts Active Tooltip)
            if (!isPieMode) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.padding(horizontal = 24.dp)
                ) {
                    val sel = selectedSpend
                    if (sel != null) {
                        val cat = DefaultCategories.findByName(sel.categoryName)
                        Box(
                            modifier = Modifier
                                .size(24.dp)
                                .clip(CircleShape)
                                .background(cat.color.copy(alpha = 0.2f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = cat.icon,
                                contentDescription = null,
                                tint = cat.color,
                                modifier = Modifier.size(14.dp)
                            )
                        }
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = sel.categoryName,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = cat.color,
                            maxLines = 1
                        )
                        Text(
                            text = "$currencySymbol${String.format(Locale.getDefault(), "%,.0f", sel.amount)}",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.ExtraBold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "${String.format(Locale.getDefault(), "%.1f", sel.percentage * 100)}%",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    } else {
                        Text(
                            text = "Total Spend",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = "$currencySymbol${String.format(Locale.getDefault(), "%,.0f", totalAmount)}",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.ExtraBold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "Tap slice to focus",
                            fontSize = 10.sp,
                            color = MaterialTheme.colorScheme.outline
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        // Recharts-style Interactive Legend
        FlowRow(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            categorySpends.forEach { spend ->
                val catObj = DefaultCategories.findByName(spend.categoryName)
                val isSelected = selectedSpend?.categoryName == spend.categoryName

                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = if (isSelected) catObj.color.copy(alpha = 0.2f) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                    border = if (isSelected) androidx.compose.foundation.BorderStroke(1.dp, catObj.color) else null,
                    modifier = Modifier.clickable {
                        selectedSpend = if (isSelected) null else spend
                        onSliceSelected?.invoke(selectedSpend)
                    }
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(8.dp)
                                .background(catObj.color, CircleShape)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = spend.categoryName,
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = "${(spend.percentage * 100).toInt()}%",
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (isSelected) catObj.color else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}
