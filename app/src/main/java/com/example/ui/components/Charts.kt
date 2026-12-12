package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.ColorOvertime
import com.example.ui.theme.ColorRestDay
import com.example.ui.theme.ColorStandard
import com.example.ui.theme.ColorUndertime
import com.example.ui.viewmodel.DailyStat

@Composable
fun WorkHoursBarChart(
    dailyStats: List<DailyStat>,
    modifier: Modifier = Modifier
) {
    if (dailyStats.isEmpty()) {
        Card(
            modifier = modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f)
                .compositeOver(MaterialTheme.colorScheme.background))
        ) {
            Box(modifier = Modifier.padding(32.dp).fillMaxWidth(), contentAlignment = Alignment.Center) {
                Text(
                    text = "Нет отметок за выбранный период",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        return
    }

    val maxHours = (dailyStats.maxOfOrNull { maxOf(it.worked, it.planned) } ?: 8).coerceAtLeast(10).toDouble()
    val baselineHours = 8.0

    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f)
                .compositeOver(MaterialTheme.colorScheme.background)
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
        ) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = "График отработанных часов",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )

                // Legend
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    LegendItem(color = ColorOvertime, label = "Переработка")
                    LegendItem(color = ColorStandard, label = "Норма")
                    LegendItem(color = ColorRestDay, label = "Выходной")
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Scrollable chart if many bars
            val scrollState = rememberScrollState()
            val barWidth = (if (dailyStats.size <= 7) 36.dp else 32.dp) * LocalDensity.current.fontScale.coerceAtLeast(1f)
            val barSpacing = if (dailyStats.size <= 7) 16.dp else 8.dp
            val totalContentWidth = (barWidth + barSpacing) * dailyStats.size + 32.dp

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(160.dp + 32.dp * LocalDensity.current.fontScale.coerceAtLeast(1f))
                    .horizontalScroll(scrollState)
            ) {
                Column(modifier = Modifier.width(totalContentWidth)) {
                    val baselineColor = MaterialTheme.colorScheme.secondary.copy(alpha = 0.7f)

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(150.dp)
                    ) {
                        val overtimeColor = ColorOvertime
                        val undertimeColor = ColorUndertime
                        val standardColor = ColorStandard
                        val restDayColor = ColorRestDay
                        Canvas(modifier = Modifier.matchParentSize()) {
                            val canvasHeight = size.height
                            val canvasWidth = size.width

                            // Draw 8h baseline
                            val baselineY = canvasHeight - ((baselineHours / maxHours) * canvasHeight).toFloat()
                            drawLine(
                                color = baselineColor,
                                start = Offset(0f, baselineY),
                                end = Offset(canvasWidth, baselineY),
                                strokeWidth = 2f,
                                pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 10f), 0f)
                            )

                            // Draw bars
                            val itemStep = (canvasWidth - 32.dp.toPx()) / dailyStats.size
                            val barPx = barWidth.toPx()

                            dailyStats.forEachIndexed { index, stat ->
                                val x = 16.dp.toPx() + index * itemStep + (itemStep - barPx) / 2f
                                val barH = ((stat.worked.toDouble() / maxHours) * canvasHeight).toFloat()
                                val y = canvasHeight - barH

                                val barColor = when {
                                    stat.isRealDayOff -> Color.Transparent
                                    stat.worked > stat.planned -> overtimeColor
                                    stat.worked < stat.planned -> undertimeColor
                                    else -> standardColor
                                }

                                if (stat.isRealDayOff) {
                                    // Draw a small subtle base indicator for real day off
                                    drawRoundRect(
                                        color = restDayColor.copy(alpha = 0.5f),
                                        topLeft = Offset(x, canvasHeight - 6.dp.toPx()),
                                        size = Size(barPx, 6.dp.toPx()),
                                        cornerRadius = CornerRadius(3.dp.toPx(), 3.dp.toPx())
                                    )
                                } else {
                                    drawRoundRect(
                                        color = barColor,
                                        topLeft = Offset(x, y),
                                        size = Size(barPx, barH),
                                        cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx())
                                    )
                                }
                            }
                        }
                    }

                    // Labels below
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        dailyStats.forEach { stat ->
                            Text(
                                text = stat.dayLabel,
                                fontSize = 11.sp,
                                color = if (stat.isWeekend) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.onSurfaceVariant,
                                fontWeight = if (stat.isWeekend) FontWeight.Bold else FontWeight.Normal,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.width(barWidth)
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End
            ) {
                Text(
                    text = "— — Пунктир: стандартная смена 8 ч",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun LegendItem(color: Color, label: String) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Box(
            modifier = Modifier
                .size(8.dp)
                .background(color, CircleShape)
        )
        Text(
            text = label,
            fontSize = 11.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
fun DayDistributionCard(
    realDaysOff: Int,
    standardDays: Int,
    overtimeDays: Int,
    undertimeDays: Int,
    totalDays: Int,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f)
                .compositeOver(MaterialTheme.colorScheme.background)
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = "Распределение отмеченных смен",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold
            )

            // Segmented Bar
            if (totalDays > 0) {
                val offWeight = realDaysOff.toFloat() / totalDays
                val overWeight = overtimeDays.toFloat() / totalDays
                val normWeight = standardDays.toFloat() / totalDays
                val underWeight = undertimeDays.toFloat() / totalDays

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(14.dp)
                        .background(MaterialTheme.colorScheme.outline.copy(alpha = 0.2f), RoundedCornerShape(7.dp))
                ) {
                    if (offWeight > 0) {
                        Box(
                            modifier = Modifier
                                .fillMaxHeight()
                                .weight(offWeight)
                                .background(ColorRestDay, RoundedCornerShape(topStart = 7.dp, bottomStart = 7.dp))
                        )
                    }
                    if (overWeight > 0) {
                        Box(
                            modifier = Modifier
                                .fillMaxHeight()
                                .weight(overWeight)
                                .background(ColorOvertime)
                        )
                    }
                    if (normWeight > 0) {
                        Box(
                            modifier = Modifier
                                .fillMaxHeight()
                                .weight(normWeight)
                                .background(ColorStandard)
                        )
                    }
                    if (underWeight > 0) {
                        Box(
                            modifier = Modifier
                                .fillMaxHeight()
                                .weight(underWeight)
                                .background(ColorUndertime, RoundedCornerShape(topEnd = 7.dp, bottomEnd = 7.dp))
                        )
                    }
                }
            }

            // Stats breakdown rows
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                StatPill(
                    color = ColorRestDay,
                    title = "Полный отдых",
                    count = "$realDaysOff дн."
                )
                StatPill(
                    color = ColorOvertime,
                    title = "Переработки",
                    count = "$overtimeDays дн."
                )
                StatPill(
                    color = ColorStandard,
                    title = "По плану",
                    count = "$standardDays дн."
                )
                StatPill(
                    color = ColorUndertime,
                    title = "Отгулы/Недораб.",
                    count = "$undertimeDays дн."
                )
            }
        }
    }
}

@Composable
private fun StatPill(
    color: Color,
    title: String,
    count: String
) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(8.dp)
                    .background(color, CircleShape)
            )
            Text(
                text = count,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Bold
            )
        }
        Text(
            text = title,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            fontSize = 10.sp
        )
    }
}
