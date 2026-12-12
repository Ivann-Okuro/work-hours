package com.example.ui.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.database.AppDatabase
import com.example.data.model.AppSettings
import com.example.data.model.WorkDayRecord
import com.example.data.repository.WorkHoursRepository
import com.example.notification.WorkReminderScheduler
import com.example.widget.WorkHoursWidgetProvider
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter

enum class StatsPeriod(val title: String) {
    WEEK("Неделя"),
    MONTH("Месяц"),
    YEAR("Год")
}

data class DailyStat(
    val date: LocalDate,
    val dayLabel: String,
    val worked: Int,
    val planned: Int,
    val isWeekend: Boolean,
    val isRealDayOff: Boolean,
    val note: String
)

data class StatisticsData(
    val totalWorked: Int = 0,
    val totalPlanned: Int = 0,
    val totalOvertime: Int = 0,
    val realDaysOffCount: Int = 0,
    val totalRecordedDays: Int = 0,
    val calendarDaysOffCount: Int = 0,
    val weekendCallsCount: Int = 0,
    val daysWorkedCount: Int = 0,
    val averageWorkedOnWorkdays: Double = 0.0,
    val dailyList: List<DailyStat> = emptyList()
)

data class MainUiState(
    val allRecords: List<WorkDayRecord> = emptyList(),
    val settings: AppSettings = AppSettings(),
    val cumulativeBalance: Int = 0,
    val todayRecord: WorkDayRecord? = null,
    val thisWeekWorked: Int = 0,
    val thisWeekPlanned: Int = 0,
    val thisWeekOvertime: Int = 0,
    val currentMonth: YearMonth = YearMonth.now(),
    val statsPeriod: StatsPeriod = StatsPeriod.MONTH,
    val statsData: StatisticsData = StatisticsData(),
    val editingDate: String? = null,
    val isSettingsOpen: Boolean = false
)

class WorkHoursViewModel(application: Application) : AndroidViewModel(application) {

    private val repository: WorkHoursRepository

    init {
        val db = AppDatabase.getDatabase(application)
        repository = WorkHoursRepository(db.workDayDao(), db.appSettingsDao())
    }

    private val _currentMonth = MutableStateFlow(YearMonth.now())
    private val _statsPeriod = MutableStateFlow(StatsPeriod.MONTH)
    private val _editingDate = MutableStateFlow<String?>(null)
    private val _isSettingsOpen = MutableStateFlow(false)

    private data class FilterState(
        val currentMonth: YearMonth,
        val statsPeriod: StatsPeriod,
        val editingDate: String?,
        val isSettingsOpen: Boolean
    )

    private val filterState = combine(
        _currentMonth,
        _statsPeriod,
        _editingDate,
        _isSettingsOpen
    ) { currentMonth, statsPeriod, editingDate, isSettingsOpen ->
        FilterState(currentMonth, statsPeriod, editingDate, isSettingsOpen)
    }

    val uiState: StateFlow<MainUiState> = combine(
        repository.allRecords,
        repository.settings,
        filterState
    ) { records, settings, filters ->
        val currentMonth = filters.currentMonth
        val statsPeriod = filters.statsPeriod
        val editingDate = filters.editingDate
        val isSettingsOpen = filters.isSettingsOpen

        val initialBalance = settings.initialBalanceHours
        val cumulativeBalance = initialBalance + records.sumOf { it.delta }

        val today = LocalDate.now()
        val todayStr = today.format(DateTimeFormatter.ISO_LOCAL_DATE)
        val todayRecord = records.find { it.date == todayStr }

        // This week calculation (Monday to Sunday)
        val startOfWeek = today.with(DayOfWeek.MONDAY)
        val endOfWeek = today.with(DayOfWeek.SUNDAY)
        val startOfWeekStr = startOfWeek.format(DateTimeFormatter.ISO_LOCAL_DATE)
        val endOfWeekStr = endOfWeek.format(DateTimeFormatter.ISO_LOCAL_DATE)

        val thisWeekRecords = records.filter { it.date in startOfWeekStr..endOfWeekStr }
        val thisWeekWorked = thisWeekRecords.sumOf { it.workedHours }
        val thisWeekPlanned = thisWeekRecords.sumOf { it.plannedHours }
        val thisWeekOvertime = thisWeekWorked - thisWeekPlanned

        // Statistics calculation for the selected period
        val stats = calculateStats(records, statsPeriod, today)

        MainUiState(
            allRecords = records,
            settings = settings,
            cumulativeBalance = cumulativeBalance,
            todayRecord = todayRecord,
            thisWeekWorked = thisWeekWorked,
            thisWeekPlanned = thisWeekPlanned,
            thisWeekOvertime = thisWeekOvertime,
            currentMonth = currentMonth,
            statsPeriod = statsPeriod,
            statsData = stats,
            editingDate = editingDate,
            isSettingsOpen = isSettingsOpen
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = MainUiState()
    )

    private fun calculateStats(
        records: List<WorkDayRecord>,
        period: StatsPeriod,
        referenceDate: LocalDate
    ): StatisticsData {
        val (startDate, endDate) = when (period) {
            StatsPeriod.WEEK -> {
                val start = referenceDate.with(DayOfWeek.MONDAY)
                val end = referenceDate.with(DayOfWeek.SUNDAY)
                Pair(start, end)
            }
            StatsPeriod.MONTH -> {
                val start = referenceDate.withDayOfMonth(1)
                val end = referenceDate.withDayOfMonth(referenceDate.lengthOfMonth())
                Pair(start, end)
            }
            StatsPeriod.YEAR -> {
                val start = referenceDate.withDayOfYear(1)
                val end = referenceDate.withDayOfYear(referenceDate.lengthOfYear())
                Pair(start, end)
            }
        }

        val startStr = startDate.format(DateTimeFormatter.ISO_LOCAL_DATE)
        val endStr = endDate.format(DateTimeFormatter.ISO_LOCAL_DATE)

        // Only consider records that exist in the period
        val periodRecords = records.filter { it.date in startStr..endStr }.sortedBy { it.date }

        if (periodRecords.isEmpty()) {
            return StatisticsData()
        }

        val dailyList = mutableListOf<DailyStat>()
        var totalWorked = 0
        var totalPlanned = 0
        var realDaysOffCount = 0
        var calendarDaysOffCount = 0
        var weekendCallsCount = 0
        var daysWorkedCount = 0

        for (record in periodRecords) {
            val date = try {
                LocalDate.parse(record.date, DateTimeFormatter.ISO_LOCAL_DATE)
            } catch (e: Exception) {
                continue
            }

            val isWeekend = (date.dayOfWeek == DayOfWeek.SATURDAY || date.dayOfWeek == DayOfWeek.SUNDAY)
            if (isWeekend) calendarDaysOffCount++

            totalWorked += record.workedHours
            totalPlanned += record.plannedHours

            if (record.workedHours == 0) {
                realDaysOffCount++
            } else {
                daysWorkedCount++
                if (isWeekend) {
                    weekendCallsCount++
                }
            }

            val dayLabel = when (period) {
                StatsPeriod.WEEK -> when (date.dayOfWeek) {
                    DayOfWeek.MONDAY -> "Пн"
                    DayOfWeek.TUESDAY -> "Вт"
                    DayOfWeek.WEDNESDAY -> "Ср"
                    DayOfWeek.THURSDAY -> "Чт"
                    DayOfWeek.FRIDAY -> "Пт"
                    DayOfWeek.SATURDAY -> "Сб"
                    DayOfWeek.SUNDAY -> "Вс"
                }
                StatsPeriod.MONTH -> "${date.dayOfMonth}"
                StatsPeriod.YEAR -> "${date.dayOfMonth}.${date.monthValue}"
            }

            dailyList.add(
                DailyStat(
                    date = date,
                    dayLabel = dayLabel,
                    worked = record.workedHours,
                    planned = record.plannedHours,
                    isWeekend = isWeekend,
                    isRealDayOff = record.workedHours == 0,
                    note = record.note
                )
            )
        }

        val totalOvertime = totalWorked - totalPlanned
        val avgWorked = if (daysWorkedCount > 0) totalWorked.toDouble() / daysWorkedCount else 0.0

        return StatisticsData(
            totalWorked = totalWorked,
            totalPlanned = totalPlanned,
            totalOvertime = totalOvertime,
            realDaysOffCount = realDaysOffCount,
            totalRecordedDays = periodRecords.size,
            calendarDaysOffCount = calendarDaysOffCount,
            weekendCallsCount = weekendCallsCount,
            daysWorkedCount = daysWorkedCount,
            averageWorkedOnWorkdays = avgWorked,
            dailyList = dailyList
        )
    }

    fun openEditForDate(date: String) {
        _editingDate.value = date
    }

    fun closeEditDialog() {
        _editingDate.value = null
    }

    fun openSettings() {
        _isSettingsOpen.value = true
    }

    fun closeSettings() {
        _isSettingsOpen.value = false
    }

    fun setMonth(yearMonth: YearMonth) {
        _currentMonth.value = yearMonth
    }

    fun nextMonth() {
        _currentMonth.value = _currentMonth.value.plusMonths(1)
    }

    fun previousMonth() {
        _currentMonth.value = _currentMonth.value.minusMonths(1)
    }

    fun setStatsPeriod(period: StatsPeriod) {
        _statsPeriod.value = period
    }

    fun saveRecord(date: String, workedHours: Int, plannedHours: Int, note: String) {
        viewModelScope.launch {
            val record = WorkDayRecord(
                date = date,
                workedHours = workedHours,
                plannedHours = plannedHours,
                note = note.trim(),
                tag = "",
                updatedAt = System.currentTimeMillis()
            )
            repository.saveRecord(record)
            updateWidget()
        }
    }

    fun deleteRecord(date: String) {
        viewModelScope.launch {
            repository.deleteRecord(date)
            updateWidget()
        }
    }

    fun updateSettings(settings: AppSettings) {
        viewModelScope.launch {
            repository.saveSettings(settings)
            // Reschedule reminder alarm
            val context = getApplication<Application>()
            if (settings.eveningReminderEnabled) {
                WorkReminderScheduler.scheduleDailyReminder(
                    context = context,
                    hour = settings.reminderHour,
                    minute = settings.reminderMinute
                )
            } else {
                WorkReminderScheduler.cancelReminder(context)
            }
            updateWidget()
        }
    }

    private fun updateWidget() {
        val context = getApplication<Application>()
        WorkHoursWidgetProvider.updateAllWidgets(context)
    }
}
