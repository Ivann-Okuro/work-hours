package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ChevronLeft
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringArrayResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.components.DayDistributionCard
import com.example.ui.components.MonthYearPicker
import com.example.ui.components.TargetDatePicker
import com.example.ui.components.WorkHoursBarChart
import com.example.ui.components.periodTitle
import com.example.ui.components.russianPlural
import com.example.ui.theme.ColorOvertime
import com.example.ui.theme.ColorRestDay
import com.example.ui.theme.ColorUndertime
import com.example.ui.viewmodel.MainUiState
import com.example.ui.viewmodel.StatisticsData
import com.example.ui.viewmodel.StatsPeriod
import com.example.ui.viewmodel.periodBounds
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StatisticsScreen(
    uiState: MainUiState,
    onPeriodSelected: (StatsPeriod) -> Unit,
    onDateSelected: (LocalDate) -> Unit = {},
    onShiftPeriod: (Long) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val stats = uiState.statsData
    val period = uiState.statsPeriod
    var pickerOpen by rememberSaveable { mutableStateOf(false) }
    val reference = uiState.statsReferenceDate
    val bounds = periodBounds(period, reference)
    val rangeLabel = when (period) {
        StatsPeriod.WEEK -> "${bounds.first.format(DateTimeFormatter.ofPattern("dd.MM.yyyy"))} — ${bounds.second.format(DateTimeFormatter.ofPattern("dd.MM.yyyy"))}"
        StatsPeriod.MONTH -> "${stringArrayResource(R.array.month_names)[reference.monthValue - 1]} ${reference.year}"
        StatsPeriod.YEAR -> reference.year.toString()
    }
    Scaffold(
        containerColor = Color.Transparent,
        contentColor = MaterialTheme.colorScheme.onBackground,
        modifier = modifier,
        topBar = { TopAppBar(
            title = { Text(stringResource(R.string.statistics_title), fontWeight = FontWeight.Bold) },
            colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background)
        ) }
    ) { insets ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().consumeWindowInsets(insets),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = insets.calculateTopPadding() + 8.dp, bottom = insets.calculateBottomPadding() + 24.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            item {
                FlowRow(Modifier.widthIn(max = 600.dp).fillMaxWidth().background(MaterialTheme.colorScheme.background).testTag("stats_period_selector"), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    StatsPeriod.entries.forEach { p ->
                        FilterChip(selected = period == p, onClick = { onPeriodSelected(p) }, label = { Text(periodTitle(p)) }, modifier = Modifier.testTag("stats_${p.name}"))
                    }
                }
            }
            item {
                Card(Modifier.widthIn(max = 600.dp).fillMaxWidth()) {
                    Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                            IconButton(onClick = { onShiftPeriod(-1) }, enabled = bounds.first > LocalDate.of(1900, 1, 7), modifier = Modifier.testTag("stats_previous")) {
                                Icon(Icons.Default.ChevronLeft, stringResource(R.string.previous_period))
                            }
                            TextButton(onClick = { pickerOpen = true }, modifier = Modifier.weight(1f).testTag("stats_pick_period")) {
                                Text(rangeLabel, textAlign = TextAlign.Center, fontWeight = FontWeight.Bold)
                            }
                            IconButton(onClick = { onShiftPeriod(1) }, enabled = bounds.second < LocalDate.of(2199, 12, 25), modifier = Modifier.testTag("stats_next")) {
                                Icon(Icons.Default.ChevronRight, stringResource(R.string.next_period))
                            }
                        }
                        OutlinedButton(onClick = { pickerOpen = true }, modifier = Modifier.fillMaxWidth()) { Text(stringResource(R.string.pick_period)) }
                        TextButton(onClick = { onDateSelected(uiState.today) }, modifier = Modifier.fillMaxWidth()) { Text(stringResource(R.string.current_period)) }
                    }
                }
            }
            item { RealDaysOffCard(stats) }
            item { PeriodHoursSummaryCard(stats) }
            item { WorkHoursBarChart(stats.dailyList, Modifier.widthIn(max = 600.dp).testTag("stats_bar_chart")) }
            item { DayDistributionCard(
                realDaysOff = stats.realDaysOffCount,
                standardDays = stats.dailyList.count { it.worked == it.planned && it.worked > 0 },
                overtimeDays = stats.dailyList.count { it.worked > it.planned },
                undertimeDays = stats.dailyList.count { it.worked < it.planned && it.worked > 0 },
                totalDays = stats.totalRecordedDays,
                modifier = Modifier.widthIn(max = 600.dp).testTag("stats_distribution_card")
            ) }
        }
    }
    if (pickerOpen) {
        if (period == StatsPeriod.WEEK) TargetDatePicker(reference, { onDateSelected(it); pickerOpen = false }, { pickerOpen = false })
        else MonthYearPicker(reference, yearOnly = period == StatsPeriod.YEAR, onSelect = { onDateSelected(it); pickerOpen = false }, onDismiss = { pickerOpen = false })
    }
}

@Composable
private fun RealDaysOffCard(stats: StatisticsData) {
    Card(Modifier.widthIn(max = 600.dp).fillMaxWidth().testTag("real_days_off_card"), colors = CardDefaults.cardColors(containerColor = ColorRestDay.copy(alpha = 0.15f)
        .compositeOver(MaterialTheme.colorScheme.background))) {
        Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(stringResource(R.string.real_days_off_title), style = MaterialTheme.typography.titleSmall)
            Text(russianPlural(R.plurals.days_without_work, stats.realDaysOffCount), style = MaterialTheme.typography.headlineMedium, color = ColorRestDay, fontWeight = FontWeight.Bold)
            Text(stringResource(if (stats.totalRecordedDays == 0) R.string.period_empty else R.string.days_off_hint), style = MaterialTheme.typography.bodyMedium)
            Text(stringResource(R.string.recorded_days, stats.totalRecordedDays))
            Text(stringResource(R.string.weekend_calls, stats.weekendCallsCount))
        }
    }
}

@Composable
private fun PeriodHoursSummaryCard(stats: StatisticsData) {
    Card(Modifier.widthIn(max = 600.dp).fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(stringResource(R.string.period_summary), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            SummaryMetric(stringResource(R.string.worked), stringResource(R.string.hours_value, stats.totalWorked), MaterialTheme.colorScheme.primary, "stats_worked_value")
            SummaryMetric(stringResource(R.string.planned_title), stringResource(R.string.hours_value, stats.totalPlanned), MaterialTheme.colorScheme.secondary)
            val overtime = stats.totalOvertime.let { if (it > 0) "+$it" else "$it" }
            SummaryMetric(stringResource(R.string.overtime), stringResource(R.string.signed_hours, overtime), if (stats.totalOvertime >= 0) ColorOvertime else ColorUndertime)
            val average = String.format(Locale.forLanguageTag("ru"), "%.1f", stats.averageWorkedOnWorkdays)
            SummaryMetric(stringResource(R.string.average_shift), stringResource(R.string.signed_hours, average), MaterialTheme.colorScheme.primary)
            Text(stringResource(R.string.worked_days, stats.daysWorkedCount), style = MaterialTheme.typography.bodySmall)
        }
    }
}

@Composable
private fun SummaryMetric(title: String, value: String, color: Color, tag: String = "") {
    Column {
        Text(title, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(value, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = color, modifier = Modifier.testTag(tag))
    }
}
