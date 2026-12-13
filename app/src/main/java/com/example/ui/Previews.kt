package com.example.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.core.net.toUri
import com.example.data.model.AppSettings
import com.example.data.model.WorkDayRecord
import com.example.data.storage.FolderStatus
import com.example.ui.components.EditDayDialog
import com.example.ui.components.SettingsDialog
import com.example.ui.components.SnowBackground
import com.example.ui.components.StorageOptions
import com.example.ui.screens.CalendarScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.StatisticsScreen
import com.example.ui.theme.MyApplicationTheme
import com.example.ui.viewmodel.MainUiState
import com.example.ui.viewmodel.StatsPeriod
import com.example.ui.viewmodel.calculateStats
import java.time.LocalDate
import java.time.YearMonth

private fun previewState(): MainUiState {
    val records = listOf(
        WorkDayRecord("2026-12-10", 12, 8, "Концерт и вечерняя репетиция"),
        WorkDayRecord("2026-12-11", 8, 8),
        WorkDayRecord("2026-12-12", 0, 0),
        WorkDayRecord("2026-12-13", 24, 0, "Длинная заметка о рабочем дне и предстоящем отдыхе")
    )
    val date = LocalDate.of(2026, 12, 12)
    return MainUiState(
        allRecords = records, today = date, currentMonth = YearMonth.of(2026, 12),
        settings = AppSettings(countdownEnabled = true, vacationDate = "2027-01-10", demobilizationDate = "2027-11-12"),
        statsReferenceDate = date, statsData = calculateStats(records, StatsPeriod.MONTH, date),
        cumulativeBalance = 28, thisWeekWorked = 44, todayRecord = records[2]
    )
}

@Preview(name = "Calendar", widthDp = 390, heightDp = 844, locale = "ru")
@Preview(name = "Calendar narrow large font", widthDp = 320, heightDp = 900, fontScale = 1.5f, locale = "ru")
@Preview(name = "Calendar landscape", widthDp = 800, heightDp = 400, locale = "ru")
@Preview(name = "Calendar dark", widthDp = 390, heightDp = 844, uiMode = 0x20, locale = "ru")
@Composable
fun CalendarPreviews() {
    MyApplicationTheme(dynamicColor = false) {
        Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
            CalendarScreen(previewState(), {}, {}, {}, {})
        }
    }
}

@Preview(name = "Home with timers", widthDp = 390, heightDp = 1000, locale = "ru")
@Preview(name = "Home dark with timers", widthDp = 390, heightDp = 1000, uiMode = 0x20, locale = "ru")
@Composable
fun HomePreview() {
    MyApplicationTheme(dynamicColor = false) {
        Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
            SnowBackground(Modifier.fillMaxSize())
            HomeScreen(previewState(), {}, {})
        }
    }
}

@Preview(name = "Empty home", widthDp = 360, heightDp = 800, locale = "ru")
@Preview(name = "Empty home dark", widthDp = 360, heightDp = 800, uiMode = 0x20, locale = "ru")
@Composable
fun EmptyHomePreview() {
    MyApplicationTheme(dynamicColor = false) { HomeScreen(MainUiState(), {}, {}) }
}

@Preview(name = "Statistics", widthDp = 360, heightDp = 1000, locale = "ru")
@Preview(name = "Statistics dark", widthDp = 360, heightDp = 1000, uiMode = 0x20, locale = "ru")
@Preview(name = "Statistics large font", widthDp = 320, heightDp = 900, fontScale = 1.5f, locale = "ru")
@Composable
fun StatisticsPreview() {
    MyApplicationTheme(dynamicColor = false) { StatisticsScreen(previewState(), {}) }
}

@Preview(name = "Settings", widthDp = 390, heightDp = 900, locale = "ru")
@Preview(name = "Settings dark", widthDp = 390, heightDp = 900, uiMode = 0x20, locale = "ru")
@Preview(name = "Settings narrow large font", widthDp = 320, heightDp = 900, fontScale = 1.5f, locale = "ru")
@Composable
fun SettingsPreview() {
    MyApplicationTheme(dynamicColor = false) { SettingsDialog(previewState().settings, {}, {}) }
}

@Preview(name = "Folder", widthDp = 320, heightDp = 420, locale = "ru")
@Preview(name = "Folder large font", widthDp = 300, heightDp = 630, fontScale = 1.5f, uiMode = 0x20, locale = "ru")
@Composable
fun FolderPreview() {
    MyApplicationTheme {
        Box(Modifier.fillMaxSize().padding(16.dp)) {
            val folder = "content://com.android.externalstorage.documents/tree/primary%3ADocuments%2FWorkHours".toUri()
            StorageOptions(FolderStatus(), folder, {}, {}, true)
        }
    }
}

@Preview(name = "Edit narrow", widthDp = 320, heightDp = 800, fontScale = 1.5f, locale = "ru")
@Preview(name = "Edit dark", widthDp = 390, heightDp = 900, uiMode = 0x20, locale = "ru")
@Composable
fun EditPreview() {
    MyApplicationTheme(dynamicColor = false) {
        EditDayDialog("2026-12-13", previewState().allRecords.last(), AppSettings(), { _, _, _, _ -> }, {}, {})
    }
}
