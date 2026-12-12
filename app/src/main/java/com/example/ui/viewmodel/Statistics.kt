package com.example.ui.viewmodel

import com.example.data.model.WorkDayRecord
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.temporal.ChronoUnit

enum class StatsPeriod { WEEK, MONTH, YEAR }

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

fun periodBounds(period: StatsPeriod, date: LocalDate): Pair<LocalDate, LocalDate> = when (period) {
    StatsPeriod.WEEK -> date.with(DayOfWeek.MONDAY).let { it to it.plusDays(6) }
    StatsPeriod.MONTH -> date.withDayOfMonth(1) to date.withDayOfMonth(date.lengthOfMonth())
    StatsPeriod.YEAR -> date.withDayOfYear(1) to date.withDayOfYear(date.lengthOfYear())
}

fun calculateStats(records: List<WorkDayRecord>, period: StatsPeriod, date: LocalDate): StatisticsData {
    val (start, end) = periodBounds(period, date)
    val daily = records.filter { it.date in start.toString()..end.toString() }.sortedBy { it.date }.map {
        val day = LocalDate.parse(it.date)
        DailyStat(
            date = day,
            dayLabel = when (period) {
                StatsPeriod.WEEK -> listOf("Пн", "Вт", "Ср", "Чт", "Пт", "Сб", "Вс")[day.dayOfWeek.value - 1]
                StatsPeriod.MONTH -> day.dayOfMonth.toString()
                StatsPeriod.YEAR -> "${day.dayOfMonth}.${day.monthValue}"
            },
            worked = it.workedHours,
            planned = it.plannedHours,
            isWeekend = day.dayOfWeek.value >= 6,
            isRealDayOff = it.workedHours == 0,
            note = it.note
        )
    }
    val worked = daily.sumOf { it.worked }
    val planned = daily.sumOf { it.planned }
    val daysWorked = daily.count { it.worked > 0 }
    return StatisticsData(
        totalWorked = worked,
        totalPlanned = planned,
        totalOvertime = worked - planned,
        realDaysOffCount = daily.count { it.isRealDayOff },
        totalRecordedDays = daily.size,
        calendarDaysOffCount = daily.count { it.isWeekend },
        weekendCallsCount = daily.count { it.isWeekend && it.worked > 0 },
        daysWorkedCount = daysWorked,
        averageWorkedOnWorkdays = if (daysWorked == 0) 0.0 else worked.toDouble() / daysWorked,
        dailyList = daily
    )
}

fun remainingDays(today: LocalDate, target: LocalDate): Int =
    ChronoUnit.DAYS.between(today, target).coerceAtLeast(0).toInt()

// Round a partial month upwards, so the counter reaches zero on the target date.
fun remainingMonths(today: LocalDate, target: LocalDate): Int {
    if (!target.isAfter(today)) return 0
    val full = ChronoUnit.MONTHS.between(today, target)
    return (full + if (today.plusMonths(full).isBefore(target)) 1 else 0).toInt()
}
