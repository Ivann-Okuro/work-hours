package com.example

import com.example.data.model.WorkDayRecord
import com.example.ui.viewmodel.*
import org.junit.Assert.*
import org.junit.Test
import java.time.LocalDate

class StatisticsTest {
    @Test fun selectedWeekIncludesBothYearsAndEndsOnSunday() {
        val date = LocalDate.of(2027, 1, 1)
        assertEquals(LocalDate.of(2026, 12, 28) to LocalDate.of(2027, 1, 3), periodBounds(StatsPeriod.WEEK, date))
        val stats = calculateStats(listOf(
            WorkDayRecord("2026-12-27", 24, 0), WorkDayRecord("2026-12-28", 10, 8),
            WorkDayRecord("2027-01-03", 0, 0), WorkDayRecord("2027-01-04", 8, 8)
        ), StatsPeriod.WEEK, date)
        assertEquals(10, stats.totalWorked)
        assertEquals(2, stats.totalRecordedDays)
        assertEquals(1, stats.realDaysOffCount)
        assertEquals(2, stats.totalOvertime)
    }

    @Test fun selectedLeapMonthAndYearUseTheirOwnBoundaries() {
        val date = LocalDate.of(2024, 2, 15)
        assertEquals(LocalDate.of(2024, 2, 1) to LocalDate.of(2024, 2, 29), periodBounds(StatsPeriod.MONTH, date))
        val records = listOf(WorkDayRecord("2023-12-31", 24, 0), WorkDayRecord("2024-02-29", 12, 8), WorkDayRecord("2024-03-01", 8, 8))
        assertEquals(12, calculateStats(records, StatsPeriod.MONTH, date).totalWorked)
        assertEquals(20, calculateStats(records, StatsPeriod.YEAR, date).totalWorked)
        assertEquals(24, calculateStats(records, StatsPeriod.YEAR, LocalDate.of(2023, 1, 1)).totalWorked)
    }

    @Test fun noRecordsMeansNoAssumedWorkOrDaysOff() {
        assertEquals(StatisticsData(), calculateStats(emptyList(), StatsPeriod.YEAR, LocalDate.of(2026, 1, 1)))
    }

    @Test fun averagesExcludeDaysWithZeroHoursAndCountWeekendCalls() {
        val stats = calculateStats(listOf(
            WorkDayRecord("2026-12-11", 8, 8), WorkDayRecord("2026-12-12", 12, 0), WorkDayRecord("2026-12-13", 0, 0)
        ), StatsPeriod.MONTH, LocalDate.of(2026, 12, 1))
        assertEquals(10.0, stats.averageWorkedOnWorkdays, 0.001)
        assertEquals(1, stats.weekendCallsCount)
        assertEquals(1, stats.realDaysOffCount)
    }

    @Test fun countdownsClampAtZeroAndRoundPartialMonthsUp() {
        val today = LocalDate.of(2026, 12, 12)
        assertEquals(1, remainingDays(today, today.plusDays(1)))
        assertEquals(0, remainingDays(today, today.minusDays(2)))
        assertEquals(0, remainingMonths(today, today))
        assertEquals(0, remainingMonths(today, today.minusMonths(1)))
        assertEquals(1, remainingMonths(today, today.plusDays(1)))
        assertEquals(2, remainingMonths(today, today.plusMonths(2)))
        assertEquals(3, remainingMonths(today, today.plusMonths(2).plusDays(1)))
        assertEquals(1, remainingMonths(LocalDate.of(2027, 1, 31), LocalDate.of(2027, 2, 28)))
    }
}
