package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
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
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.WorkDayRecord
import com.example.ui.theme.ColorOvertime
import com.example.ui.theme.ColorRestDay
import com.example.ui.theme.ColorStandard
import com.example.ui.theme.ColorUndertime
import com.example.ui.viewmodel.MainUiState
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.util.Locale

private val WEEK_DAYS = listOf("Пн", "Вт", "Ср", "Чт", "Пт", "Сб", "Вс")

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
    val currentMonth = uiState.currentMonth
    val today = remember { LocalDate.now() }
    val todayStr = remember { today.format(DateTimeFormatter.ISO_LOCAL_DATE) }

    var selectedDateStr by remember(currentMonth) {
        val dateInMonth = if (today.year == currentMonth.year && today.monthValue == currentMonth.monthValue) {
            todayStr
        } else {
            currentMonth.atDay(1).format(DateTimeFormatter.ISO_LOCAL_DATE)
        }
        mutableStateOf(dateInMonth)
    }

    val selectedRecord = remember(selectedDateStr, uiState.allRecords) {
        uiState.allRecords.find { it.date == selectedDateStr }
    }

    val monthNameRussian = remember(currentMonth) {
        val name = when (currentMonth.monthValue) {
            1 -> "Январь"
            2 -> "Февраль"
            3 -> "Март"
            4 -> "Апрель"
            5 -> "Май"
            6 -> "Июнь"
            7 -> "Июль"
            8 -> "Август"
            9 -> "Сентябрь"
            10 -> "Октябрь"
            11 -> "Ноябрь"
            else -> "Декабрь"
        }
        "$name ${currentMonth.year}"
    }

    // Month stats calculation
    val monthRecords = remember(currentMonth, uiState.allRecords) {
        val prefix = String.format(Locale.getDefault(), "%04d-%02d", currentMonth.year, currentMonth.monthValue)
        uiState.allRecords.filter { it.date.startsWith(prefix) }
    }

    val monthWorked = remember(monthRecords) { monthRecords.sumOf { it.workedHours } }
    val monthPlanned = remember(monthRecords) { monthRecords.sumOf { it.plannedHours } }
    val monthOvertime = monthWorked - monthPlanned
    val monthRealDaysOff = remember(monthRecords) { monthRecords.count { it.isRealDayOff } }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = "Календарь смен",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                },
                actions = {
                    TextButton(
                        onClick = {
                            val now = YearMonth.now()
                            onSelectMonth(now)
                            selectedDateStr = todayStr
                        },
                        modifier = Modifier.testTag("today_calendar_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Today,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Сегодня")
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
            // Month navigation card
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                    )
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        // Header with navigation arrows
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            IconButton(
                                onClick = onPreviousMonth,
                                modifier = Modifier.testTag("prev_month_button")
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                    contentDescription = "Предыдущий месяц"
                                )
                            }

                            Text(
                                text = monthNameRussian,
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold
                            )

                            IconButton(
                                onClick = onNextMonth,
                                modifier = Modifier.testTag("next_month_button")
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                                    contentDescription = "Следующий месяц"
                                )
                            }
                        }

                        // Summary badges row - replaced "Сальдо" with "Переработка"
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            MonthStatItem(
                                label = "Отработано",
                                value = "$monthWorked ч"
                            )
                            MonthStatItem(
                                label = "Переработка",
                                value = if (monthOvertime > 0) "+$monthOvertime ч"
                                else if (monthOvertime < 0) "$monthOvertime ч"
                                else "0 ч",
                                color = when {
                                    monthOvertime > 0 -> ColorOvertime
                                    monthOvertime < 0 -> ColorUndertime
                                    else -> MaterialTheme.colorScheme.onSurface
                                }
                            )
                            MonthStatItem(
                                label = "Без работы",
                                value = "$monthRealDaysOff дн.",
                                color = ColorRestDay
                            )
                        }
                    }
                }
            }

            // Calendar Grid Card
            item {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("calendar_grid_card"),
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        // Day of week labels
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            WEEK_DAYS.forEachIndexed { index, day ->
                                val isWeekend = index >= 5
                                Text(
                                    text = day,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = if (isWeekend) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.onSurfaceVariant,
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }

                        // Days Grid
                        val firstDayOfMonth = currentMonth.atDay(1)
                        val daysInMonth = currentMonth.lengthOfMonth()
                        val startOffset = firstDayOfMonth.dayOfWeek.value - 1 // Monday = 0

                        val totalCells = ((startOffset + daysInMonth + 6) / 7) * 7

                        for (weekIndex in 0 until totalCells / 7) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                for (dayIndex in 0..6) {
                                    val cellIndex = weekIndex * 7 + dayIndex
                                    val dayNumber = cellIndex - startOffset + 1

                                    if (dayNumber in 1..daysInMonth) {
                                        val dayDate = currentMonth.atDay(dayNumber)
                                        val dayDateStr = dayDate.format(DateTimeFormatter.ISO_LOCAL_DATE)
                                        val record = uiState.allRecords.find { it.date == dayDateStr }
                                        val isSelected = selectedDateStr == dayDateStr
                                        val isToday = dayDateStr == todayStr
                                        val isWeekend = dayIndex >= 5

                                        DayCell(
                                            dayNumber = dayNumber,
                                            record = record,
                                            isSelected = isSelected,
                                            isToday = isToday,
                                            isWeekend = isWeekend,
                                            onClick = {
                                                selectedDateStr = dayDateStr
                                            },
                                            modifier = Modifier.weight(1f)
                                        )
                                    } else {
                                        // Empty cell
                                        Box(
                                            modifier = Modifier
                                                .weight(1f)
                                                .aspectRatio(0.85f)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Selected Day Detail Card
            item {
                SelectedDayDetailCard(
                    dateStr = selectedDateStr,
                    record = selectedRecord,
                    onEditClick = { onOpenEditForDate(selectedDateStr) }
                )
            }
        }
    }
}

@Composable
private fun DayCell(
    dayNumber: Int,
    record: WorkDayRecord?,
    isSelected: Boolean,
    isToday: Boolean,
    isWeekend: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val delta = record?.delta ?: 0

    val badgeColor = when {
        record == null -> Color.Transparent
        record.workedHours == 0 -> ColorRestDay
        delta > 0 -> ColorOvertime
        delta < 0 -> ColorUndertime
        else -> ColorStandard
    }

    Box(
        modifier = modifier
            .aspectRatio(0.85f)
            .padding(2.dp)
            .clip(RoundedCornerShape(8.dp))
            .background(
                when {
                    isSelected -> MaterialTheme.colorScheme.primaryContainer
                    else -> Color.Transparent
                }
            )
            .border(
                width = if (isToday) 1.5.dp else if (isSelected) 1.dp else 0.dp,
                color = if (isToday) MaterialTheme.colorScheme.primary else if (isSelected) MaterialTheme.colorScheme.primary else Color.Transparent,
                shape = RoundedCornerShape(8.dp)
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 2.dp, vertical = 4.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier.fillMaxSize()
        ) {
            // Day number
            Text(
                text = dayNumber.toString(),
                fontSize = 13.sp,
                fontWeight = if (isToday || isSelected) FontWeight.Bold else FontWeight.Normal,
                color = when {
                    isSelected -> MaterialTheme.colorScheme.onPrimaryContainer
                    isToday -> MaterialTheme.colorScheme.primary
                    isWeekend -> MaterialTheme.colorScheme.tertiary
                    else -> MaterialTheme.colorScheme.onSurface
                }
            )

            // Hour Indicator
            if (record != null) {
                Surface(
                    shape = RoundedCornerShape(4.dp),
                    color = badgeColor.copy(alpha = 0.18f)
                ) {
                    Text(
                        text = "${record.workedHours}ч",
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        color = badgeColor,
                        modifier = Modifier.padding(horizontal = 3.dp, vertical = 1.dp)
                    )
                }
            } else {
                Spacer(modifier = Modifier.size(6.dp))
            }
        }
    }
}

@Composable
private fun SelectedDayDetailCard(
    dateStr: String,
    record: WorkDayRecord?,
    onEditClick: () -> Unit
) {
    val date = remember(dateStr) {
        try {
            LocalDate.parse(dateStr, DateTimeFormatter.ISO_LOCAL_DATE)
        } catch (e: Exception) {
            LocalDate.now()
        }
    }

    val formattedDateRussian = remember(date) {
        val dayOfWeekRu = when (date.dayOfWeek) {
            DayOfWeek.MONDAY -> "Понедельник"
            DayOfWeek.TUESDAY -> "Вторник"
            DayOfWeek.WEDNESDAY -> "Среда"
            DayOfWeek.THURSDAY -> "Четверг"
            DayOfWeek.FRIDAY -> "Пятница"
            DayOfWeek.SATURDAY -> "Суббота"
            DayOfWeek.SUNDAY -> "Воскресенье"
        }
        val monthRu = when (date.monthValue) {
            1 -> "января"
            2 -> "февраля"
            3 -> "марта"
            4 -> "апреля"
            5 -> "мая"
            6 -> "июня"
            7 -> "июля"
            8 -> "августа"
            9 -> "сентября"
            10 -> "октября"
            11 -> "ноября"
            else -> "декабря"
        }
        "$dayOfWeekRu, ${date.dayOfMonth} $monthRu ${date.year}"
    }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("selected_day_detail_card"),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
        )
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "ВЫБРАННЫЙ ДЕНЬ",
                        style = MaterialTheme.typography.labelSmall,
                        letterSpacing = 0.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = formattedDateRussian,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                }

                // Pencil icon only button - text removed to avoid line wraps
                FilledTonalIconButton(
                    onClick = onEditClick,
                    modifier = Modifier.testTag("edit_selected_day_btn")
                ) {
                    Icon(
                        imageVector = Icons.Default.Edit,
                        contentDescription = "Редактировать день"
                    )
                }
            }

            if (record != null) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column {
                        Text(
                            text = "Отработано: ${record.workedHours} ч",
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = "План: ${record.plannedHours} ч",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    val delta = record.delta
                    Column(horizontalAlignment = Alignment.End) {
                        Text(
                            text = if (delta > 0) "+$delta ч переработки"
                            else if (delta < 0) "$delta ч переработки"
                            else "В норме (0 ч)",
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Bold,
                            color = when {
                                delta > 0 -> ColorOvertime
                                delta < 0 -> ColorUndertime
                                else -> ColorStandard
                            }
                        )
                    }
                }

                if (record.note.isNotEmpty()) {
                    Text(
                        text = "Заметка: ${record.note}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            } else {
                Text(
                    text = "За этот день отметки нет. Нажмите на иконку карандаша, чтобы внести часы.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun MonthStatItem(
    label: String,
    value: String,
    color: Color = MaterialTheme.colorScheme.onSurface
) {
    Column {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            text = value,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
            color = color
        )
    }
}
