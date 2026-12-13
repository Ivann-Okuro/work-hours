package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ChevronLeft
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Today
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringArrayResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.model.WorkDayRecord
import com.example.ui.components.MonthYearPicker
import com.example.ui.theme.ColorOvertime
import com.example.ui.theme.ColorRestDay
import com.example.ui.theme.ColorStandard
import com.example.ui.theme.ColorUndertime
import com.example.ui.viewmodel.MainUiState
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.util.Locale

private val russianLocale = Locale.forLanguageTag("ru")
private val fullDateFormat = DateTimeFormatter.ofPattern("EEEE, d MMMM yyyy", russianLocale)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CalendarScreen(
    uiState: MainUiState,
    onPreviousMonth: () -> Unit,
    onNextMonth: () -> Unit,
    onSelectMonth: (YearMonth) -> Unit,
    onOpenEditForDate: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val month = uiState.currentMonth
    val today = uiState.today
    var selectedDate by rememberSaveable(month.toString()) {
        mutableStateOf(if (YearMonth.from(today) == month) today.toString() else month.atDay(1).toString())
    }
    var monthPickerOpen by rememberSaveable { mutableStateOf(false) }
    val records = uiState.allRecords.associateBy { it.date }
    val monthRecords = uiState.allRecords.filter { it.date.startsWith(month.toString()) }
    val worked = monthRecords.sumOf { it.workedHours }
    val overtime = monthRecords.sumOf { it.delta }
    val daysOff = monthRecords.count { it.isRealDayOff }
    val monthLabel = "${stringArrayResource(R.array.month_names)[month.monthValue - 1]} ${month.year}"

    Scaffold(
        containerColor = Color.Transparent,
        contentColor = MaterialTheme.colorScheme.onBackground,
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.calendar_title), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold) },
                actions = {
                    IconButton(
                        onClick = { onSelectMonth(YearMonth.from(today)); selectedDate = today.toString() },
                        modifier = Modifier.testTag("today_calendar_button")
                    ) { Icon(Icons.Default.Today, stringResource(R.string.today)) }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background)
            )
        },
        modifier = modifier
    ) { insets ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().consumeWindowInsets(insets).testTag("calendar_list"),
            contentPadding = PaddingValues(start = 12.dp, end = 12.dp, top = insets.calculateTopPadding() + 8.dp, bottom = insets.calculateBottomPadding() + 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item {
                Card(Modifier.widthIn(max = 600.dp).fillMaxWidth(), shape = RoundedCornerShape(20.dp)) {
                    Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                            IconButton(onClick = onPreviousMonth, enabled = month > YearMonth.of(1900, 1), modifier = Modifier.testTag("prev_month_button")) {
                                Icon(Icons.Default.ChevronLeft, stringResource(R.string.previous_month))
                            }
                            TextButton(onClick = { monthPickerOpen = true }, modifier = Modifier.weight(1f).testTag("calendar_month_picker")) {
                                Text(monthLabel, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
                            }
                            IconButton(onClick = onNextMonth, enabled = month < YearMonth.of(2199, 12), modifier = Modifier.testTag("next_month_button")) {
                                Icon(Icons.Default.ChevronRight, stringResource(R.string.next_month))
                            }
                        }
                        BoxWithConstraints {
                            val compact = maxWidth < 340.dp || LocalDensity.current.fontScale > 1.2f
                            val summaries: @Composable () -> Unit = {
                                MonthStatItem(stringResource(R.string.worked), stringResource(R.string.hours_value, worked))
                                MonthStatItem(stringResource(R.string.overtime), signedHours(overtime), deltaColor(overtime))
                                MonthStatItem(stringResource(R.string.days_off), stringResource(R.string.days_value, daysOff), ColorRestDay)
                            }
                            if (compact) Column(verticalArrangement = Arrangement.spacedBy(8.dp)) { summaries() }
                            else Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) { summaries() }
                        }
                    }
                }
            }
            item {
                Card(
                    Modifier.widthIn(max = 600.dp).fillMaxWidth().testTag("calendar_grid_card"),
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Column(Modifier.padding(horizontal = 6.dp, vertical = 12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(Modifier.fillMaxWidth()) {
                            listOf("Пн", "Вт", "Ср", "Чт", "Пт", "Сб", "Вс").forEach { day ->
                                Text(day, Modifier.weight(1f), fontSize = 12.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
                            }
                        }
                        val offset = month.atDay(1).dayOfWeek.value - 1
                        val weeks = (offset + month.lengthOfMonth() + 6) / 7
                        for (week in 0 until weeks) {
                            Row(Modifier.fillMaxWidth()) {
                                for (weekday in 0..6) {
                                    val day = week * 7 + weekday - offset + 1
                                    if (day in 1..month.lengthOfMonth()) {
                                        val date = month.atDay(day)
                                        DayCell(
                                            date, records[date.toString()], selectedDate == date.toString(), date == today,
                                            { selectedDate = date.toString() }, Modifier.weight(1f)
                                        )
                                    } else Box(Modifier.weight(1f))
                                }
                            }
                        }
                        Text(stringResource(R.string.calendar_legend), Modifier.padding(8.dp), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
            item { SelectedDayDetailCard(selectedDate, records[selectedDate], { onOpenEditForDate(selectedDate) }) }
        }
    }
    if (monthPickerOpen) MonthYearPicker(month.atDay(1), onSelect = {
        onSelectMonth(YearMonth.from(it)); monthPickerOpen = false
    }, onDismiss = { monthPickerOpen = false })
}

@Composable
private fun DayCell(date: LocalDate, record: WorkDayRecord?, isSelected: Boolean, isToday: Boolean, onClick: () -> Unit, modifier: Modifier) {
    val description = if (record == null) stringResource(R.string.calendar_day_empty, date.format(fullDateFormat))
        else stringResource(R.string.calendar_day_record, date.format(fullDateFormat), record.workedHours, record.plannedHours)
    val color = when {
        record == null -> MaterialTheme.colorScheme.onSurfaceVariant
        record.isRealDayOff -> ColorRestDay
        else -> deltaColor(record.delta)
    }
    Column(
        modifier.padding(1.dp)
            .heightIn(min = 64.dp * LocalDensity.current.fontScale.coerceAtLeast(1f))
            .clip(RoundedCornerShape(8.dp))
            .background(if (isSelected) MaterialTheme.colorScheme.primaryContainer else Color.Transparent)
            .border(if (isToday) 1.5.dp else 0.dp, if (isToday) MaterialTheme.colorScheme.primary else Color.Transparent, RoundedCornerShape(8.dp))
            .clickable(onClick = onClick)
            .semantics(mergeDescendants = true) { contentDescription = description; selected = isSelected }
            .testTag("calendar_day_$date")
            .padding(horizontal = 1.dp, vertical = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Text(date.dayOfMonth.toString(), fontSize = 14.sp, fontWeight = if (isToday || isSelected) FontWeight.Bold else FontWeight.Normal,
            color = MaterialTheme.colorScheme.onSurface)
        if (record != null) {
            Text(
                stringResource(R.string.calendar_hours, record.workedHours),
                autoSize = TextAutoSize.StepBased(minFontSize = 8.sp, maxFontSize = 11.sp),
                maxLines = 1,
                fontWeight = FontWeight.Bold,
                color = color,
                modifier = Modifier.background(color.copy(alpha = 0.12f), RoundedCornerShape(4.dp))
                    .padding(horizontal = 2.dp, vertical = 2.dp)
            )
        }
    }
}

@Composable
private fun SelectedDayDetailCard(dateStr: String, record: WorkDayRecord?, onEditClick: () -> Unit) {
    Card(Modifier.widthIn(max = 600.dp).fillMaxWidth().testTag("selected_day_detail_card"), shape = RoundedCornerShape(16.dp)) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Column(Modifier.weight(1f)) {
                    Text(stringResource(R.string.selected_day), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                    Text(LocalDate.parse(dateStr).format(fullDateFormat), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                }
                FilledTonalIconButton(onClick = onEditClick, modifier = Modifier.testTag("edit_selected_day_btn")) {
                    Icon(Icons.Default.Edit, stringResource(R.string.edit_day))
                }
            }
            if (record == null) Text(stringResource(R.string.no_record_for_day), style = MaterialTheme.typography.bodyMedium)
            else {
                Text(stringResource(R.string.worked_value, record.workedHours), fontWeight = FontWeight.SemiBold)
                Text(stringResource(R.string.planned_value, record.plannedHours), style = MaterialTheme.typography.bodyMedium)
                Text(stringResource(R.string.overtime_value, signedNumber(record.delta)), color = deltaColor(record.delta), fontWeight = FontWeight.Bold)
                if (record.note.isNotEmpty()) Text(stringResource(R.string.note_value, record.note), style = MaterialTheme.typography.bodyMedium)
            }
        }
    }
}

@Composable
private fun MonthStatItem(label: String, value: String, color: Color = MaterialTheme.colorScheme.onSurface) {
    Column {
        Text(label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(value, style = MaterialTheme.typography.titleMedium, color = color, fontWeight = FontWeight.Bold)
    }
}

private fun signedNumber(value: Int): String = if (value > 0) "+$value" else "$value"
private fun signedHours(value: Int): String = "${signedNumber(value)} ч"
@Composable
private fun deltaColor(value: Int): Color = when {
    value > 0 -> ColorOvertime
    value < 0 -> ColorUndertime
    else -> ColorStandard
}
