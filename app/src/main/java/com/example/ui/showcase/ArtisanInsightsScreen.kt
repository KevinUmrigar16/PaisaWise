package com.example.ui.showcase

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.util.SpendingHealthScore

@Composable
fun ArtisanInsightsScreen(
    healthScore: SpendingHealthScore,
    currencySymbol: String = "₹",
    showGrain: Boolean = true
) {
    val isDark = isSystemInDarkTheme()

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Console Header
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(6.dp)
                                .clip(CircleShape)
                                .background(HardwareBlueprintCyan)
                        )
                        Text(
                            text = "DIAGNOSTICS // OSCILLOSCOPE BUS",
                            fontFamily = SilkscreenFont,
                            fontSize = 10.sp,
                            color = HardwareBlueprintCyan
                        )
                    }
                    Text(
                        text = "Telemetry & Audit",
                        fontFamily = UnboundedFont,
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                }
            }
        }

        // Hero: Hardware Module Stack
        item {
            ArtisanCardStack(
                healthScore = healthScore,
                currencySymbol = currencySymbol,
                showTicks = true,
                showEmvChip = true,
                showGrain = showGrain
            )
        }

        // Section: 7-Day Oscilloscope Trajectory Waveform
        item {
            ArtisanTactileCard(
                modifier = Modifier.fillMaxWidth(),
                showScrews = true,
                showGrain = showGrain,
                accentGlow = HardwareBlueprintCyan,
                elevation = 4.dp
            ) {
                Column(modifier = Modifier.padding(horizontal = 20.dp, vertical = 18.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "OSCILLOSCOPE // 7D WAVEFORM",
                            fontFamily = SilkscreenFont,
                            fontSize = 9.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = "MEAN: $currencySymbol 680/D",
                            fontFamily = SilkscreenFont,
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Bold,
                            color = HardwareBlueprintCyan
                        )
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    // Green phosphor / cyan CRT cathode ray screen
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(120.dp)
                            .clip(RoundedCornerShape(6.dp))
                            .background(if (isDark) Color(0xFF06090D) else Color(0xFF0C131D))
                            .border(1.dp, if (isDark) Color(0xFF1B2433) else Color(0xFF243247), RoundedCornerShape(6.dp))
                            .padding(8.dp)
                    ) {
                        val strokeColor = HardwareBlueprintCyan
                        val gridLineColor = Color(0xFF14243B).copy(alpha = 0.6f)

                        Canvas(modifier = Modifier.fillMaxSize()) {
                            // Coordinate graticule lines
                            for (yStep in 0..4) {
                                val y = (size.height / 4f) * yStep
                                drawLine(color = gridLineColor, start = Offset(0f, y), end = Offset(size.width, y), strokeWidth = 1f)
                            }
                            for (xStep in 0..6) {
                                val x = (size.width / 6f) * xStep
                                drawLine(color = gridLineColor, start = Offset(x, 0f), end = Offset(x, size.height), strokeWidth = 1f)
                            }

                            // 7 Telemetry points
                            val points = listOf(
                                Offset(0f, size.height * 0.72f),
                                Offset(size.width * 0.16f, size.height * 0.45f),
                                Offset(size.width * 0.33f, size.height * 0.82f),
                                Offset(size.width * 0.50f, size.height * 0.22f),
                                Offset(size.width * 0.66f, size.height * 0.58f),
                                Offset(size.width * 0.83f, size.height * 0.35f),
                                Offset(size.width, size.height * 0.42f)
                            )

                            // Waveform gradient glow fill
                            val fillPath = Path().apply {
                                moveTo(0f, size.height)
                                points.forEach { lineTo(it.x, it.y) }
                                lineTo(size.width, size.height)
                                close()
                            }

                            drawPath(
                                path = fillPath,
                                brush = Brush.verticalGradient(
                                    colors = listOf(strokeColor.copy(alpha = 0.35f), Color.Transparent)
                                )
                            )

                            // High-contrast oscilloscope trace line
                            val strokePath = Path().apply {
                                moveTo(points[0].x, points[0].y)
                                for (i in 1 until points.size) {
                                    val prev = points[i - 1]
                                    val curr = points[i]
                                    val cx = (prev.x + curr.x) / 2
                                    cubicTo(cx, prev.y, cx, curr.y, curr.x, curr.y)
                                }
                            }

                            drawPath(
                                path = strokePath,
                                color = strokeColor,
                                style = Stroke(width = 2.5f, cap = StrokeCap.Round)
                            )

                            // Phosphor glowing dot markers
                            points.forEachIndexed { idx, pt ->
                                drawCircle(
                                    color = if (idx == points.size - 1) HardwareAcidLime else strokeColor,
                                    radius = if (idx == points.size - 1) 4.5f else 3f,
                                    center = pt
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        listOf("MON", "TUE", "WED", "THU", "FRI", "SAT", "SUN").forEach { day ->
                            Text(
                                text = day,
                                fontFamily = SilkscreenFont,
                                fontSize = 8.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }

        // Section: Sector Allocation Mixer Bars
        item {
            ArtisanTactileCard(
                modifier = Modifier.fillMaxWidth(),
                showScrews = false,
                showGrain = showGrain,
                elevation = 4.dp
            ) {
                Column(modifier = Modifier.padding(18.dp)) {
                    Text(
                        text = "CAPITAL BUS // SECTOR CHANNELS",
                        fontFamily = SilkscreenFont,
                        fontSize = 9.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    Spacer(modifier = Modifier.height(14.dp))

                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        HardwareSectorChannel("CH 01 // GROCERIES", "$currencySymbol 8,250", 44, HardwareAcidLime)
                        HardwareSectorChannel("CH 02 // UTILITIES", "$currencySymbol 4,100", 22, HardwareBlueprintCyan)
                        HardwareSectorChannel("CH 03 // LEISURE", "$currencySymbol 3,600", 19, HardwareSafetyOrange)
                        HardwareSectorChannel("CH 04 // TRANSIT", "$currencySymbol 2,500", 15, Color(0xFFE2E8F0))
                    }
                }
            }
        }

        item {
            Spacer(modifier = Modifier.height(30.dp))
        }
    }
}

@Composable
private fun HardwareSectorChannel(
    channelTag: String,
    amount: String,
    percentage: Int,
    accent: Color
) {
    val isDark = isSystemInDarkTheme()
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(6.dp))
            .background(if (isDark) ChassisCarbonBlack else Color(0xFFDDD7C8))
            .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.2f), RoundedCornerShape(6.dp))
            .padding(10.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = channelTag,
                fontFamily = SilkscreenFont,
                fontSize = 9.sp,
                color = accent
            )
            Text(
                text = "$amount ($percentage%)",
                fontFamily = SilkscreenFont,
                fontSize = 9.sp,
                fontWeight = FontWeight.Bold,
                color = accent
            )
        }
        Spacer(modifier = Modifier.height(6.dp))
        LinearProgressIndicator(
            progress = { percentage / 100f },
            modifier = Modifier
                .fillMaxWidth()
                .height(4.dp)
                .clip(RoundedCornerShape(2.dp)),
            color = accent,
            trackColor = accent.copy(alpha = 0.2f)
        )
    }
}
