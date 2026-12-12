package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Analytics
import androidx.compose.material.icons.filled.BeachAccess
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.components.DayDistributionCard
import com.example.ui.components.WorkHoursBarChart
import com.example.ui.theme.ColorOvertime
import com.example.ui.theme.ColorRestDay
import com.example.ui.theme.ColorUndertime
import com.example.ui.viewmodel.MainUiState
import com.example.ui.viewmodel.StatsPeriod
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StatisticsScreen(
    uiState: MainUiState,
    onPeriodSelected: (StatsPeriod) -> Unit,
    modifier: Modifier = Modifier
) {
    val stats = uiState.statsData
    val period = uiState.statsPeriod

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Analytics,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = "Статистика",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                )
            )
        },
        modifier = modifier
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
            contentPadding = PaddingValues(top = 8.dp, bottom = 80.dp)
        ) {
            // PERIOD SELECTOR
            item {
                SingleChoiceSegmentedButtonRow(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("stats_period_selector")
                ) {
                    StatsPeriod.values().forEachIndexed { index, p ->
                        SegmentedButton(
                            shape = SegmentedButtonDefaults.itemShape(index = index, count = StatsPeriod.values().size),
                            onClick = { onPeriodSelected(p) },
                            selected = period == p
                        ) {
                            Text(text = p.title, fontWeight = if (period == p) FontWeight.Bold else FontWeight.Normal)
                        }
                    }
                }
            }

            // PRIMARY HIGHLIGHT CARD: "НАСТОЯЩИЕ ВЫХОДНЫЕ"
            item {
                RealDaysOffCard(
                    realDaysOff = stats.realDaysOffCount,
                    totalRecordedDays = stats.totalRecordedDays,
                    calendarDaysOff = stats.calendarDaysOffCount,
                    weekendCalls = stats.weekendCallsCount,
                    period = period
                )
            }

            // TOTAL HOURS SUMMARY CARD
            item {
                PeriodHoursSummaryCard(
                    totalWorked = stats.totalWorked,
                    totalPlanned = stats.totalPlanned,
                    totalOvertime = stats.totalOvertime,
                    averageWorked = stats.averageWorkedOnWorkdays,
                    daysWorked = stats.daysWorkedCount
                )
            }

            // VISUAL BAR CHART
            item {
                WorkHoursBarChart(
                    dailyStats = stats.dailyList,
                    modifier = Modifier.testTag("stats_bar_chart")
                )
            }

            // DISTRIBUTION BREAKDOWN CARD
            item {
                val overtimeDays = remember(stats.dailyList) {
                    stats.dailyList.count { it.worked > it.planned }
                }
                val standardDays = remember(stats.dailyList) {
                    stats.dailyList.count { it.worked == it.planned && it.worked > 0 }
                }
                val undertimeDays = remember(stats.dailyList) {
                    stats.dailyList.count { it.worked < it.planned && it.worked > 0 }
                }

                DayDistributionCard(
                    realDaysOff = stats.realDaysOffCount,
                    standardDays = standardDays,
                    overtimeDays = overtimeDays,
                    undertimeDays = undertimeDays,
                    totalDays = stats.totalRecordedDays,
                    modifier = Modifier.testTag("stats_distribution_card")
                )
            }
        }
    }
}

@Composable
fun RealDaysOffCard(
    realDaysOff: Int,
    totalRecordedDays: Int,
    calendarDaysOff: Int,
    weekendCalls: Int,
    period: StatsPeriod
) {
    val gradient = Brush.verticalGradient(
        colors = listOf(
            ColorRestDay.copy(alpha = 0.22f),
            MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
        )
    )

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("real_days_off_card"),
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Box(
            modifier = Modifier
                .background(gradient)
                .padding(20.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.BeachAccess,
                            contentDescription = null,
                            tint = ColorRestDay,
                            modifier = Modifier.size(24.dp)
                        )
                        Text(
                            text = "НАСТОЯЩИЕ ВЫХОДНЫЕ",
                            style = MaterialTheme.typography.labelMedium,
                            letterSpacing = 1.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = ColorRestDay.copy(alpha = 0.2f)
                    ) {
                        Text(
                            text = period.title.uppercase(Locale.getDefault()),
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = ColorRestDay,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                }

                Row(
                    verticalAlignment = Alignment.Bottom,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "$realDaysOff",
                        style = MaterialTheme.typography.displayMedium,
                        fontWeight = FontWeight.Black,
                        color = ColorRestDay
                    )
                    Text(
                        text = when {
                            realDaysOff % 10 == 1 && realDaysOff % 100 != 11 -> "день без работы"
                            realDaysOff % 10 in 2..4 && realDaysOff % 100 !in 12..14 -> "дня без работы"
                            else -> "дней без работы"
                        },
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Medium,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.padding(bottom = 8.dp)
                    )
                }

                Text(
                    text = if (totalRecordedDays == 0) {
                        "За выбранный период пока нет внесённых отметок."
                    } else {
                        "Дни с отметкой 0 рабочих часов среди $totalRecordedDays внесённых отметок за период."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                // Sub-metrics row
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surface.copy(alpha = 0.7f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        horizontalArrangement = Arrangement.SpaceAround
                    ) {
                        MetricItem(
                            title = "Отмечено дней",
                            value = "$totalRecordedDays дн."
                        )
                        MetricItem(
                            title = "Вызовов в выходные",
                            value = "$weekendCalls дн.",
                            color = if (weekendCalls > 0) ColorOvertime else MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun PeriodHoursSummaryCard(
    totalWorked: Int,
    totalPlanned: Int,
    totalOvertime: Int,
    averageWorked: Double,
    daysWorked: Int
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface
        )
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = "Сводка рабочего времени",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                SummaryBox(
                    title = "Отработано",
                    value = "$totalWorked ч",
                    subtitle = "Факт за период",
                    accentColor = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.weight(1f)
                )
                Spacer(modifier = Modifier.width(8.dp))
                SummaryBox(
                    title = "План / Норма",
                    value = "$totalPlanned ч",
                    subtitle = "План отметок",
                    accentColor = MaterialTheme.colorScheme.secondary,
                    modifier = Modifier.weight(1f)
                )
                Spacer(modifier = Modifier.width(8.dp))
                SummaryBox(
                    title = "Переработка",
                    value = if (totalOvertime > 0) "+$totalOvertime ч"
                    else if (totalOvertime < 0) "$totalOvertime ч"
                    else "0 ч",
                    subtitle = if (totalOvertime >= 0) "В плюс" else "В минус",
                    accentColor = if (totalOvertime >= 0) ColorOvertime else ColorUndertime,
                    modifier = Modifier.weight(1f)
                )
            }

            // Average daily hours
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column {
                        Text(
                            text = "Средняя длительность смены:",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = "По отработанным дням ($daysWorked смен)",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Text(
                        text = if (daysWorked > 0) {
                            if (averageWorked % 1.0 == 0.0) "${averageWorked.toInt()} ч / день"
                            else String.format(Locale.getDefault(), "%.1f ч / день", averageWorked)
                        } else {
                            "0 ч / день"
                        },
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }
        }
    }
}

@Composable
private fun SummaryBox(
    title: String,
    value: String,
    subtitle: String,
    accentColor: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = value,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = accentColor
            )
            Text(
                text = subtitle,
                fontSize = 10.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun MetricItem(
    title: String,
    value: String,
    color: Color = MaterialTheme.colorScheme.onSurface
) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = value,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = color
        )
        Text(
            text = title,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            fontSize = 11.sp
        )
    }
}
