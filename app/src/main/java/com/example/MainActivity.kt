package com.example

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Analytics
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.ui.components.EditDayDialog
import com.example.ui.components.SettingsDialog
import com.example.ui.screens.CalendarScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.StatisticsScreen
import com.example.ui.theme.MyApplicationTheme
import com.example.ui.viewmodel.WorkHoursViewModel
import java.time.LocalDate
import java.time.format.DateTimeFormatter

class MainActivity : ComponentActivity() {

    private val viewModel: WorkHoursViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        // Check if launched from reminder notification
        val openEntryDialog = intent.getBooleanExtra("OPEN_ENTRY_DIALOG", false)
        if (openEntryDialog) {
            val todayStr = LocalDate.now().format(DateTimeFormatter.ISO_LOCAL_DATE)
            viewModel.openEditForDate(todayStr)
        }

        setContent {
            MyApplicationTheme {
                MainApp(viewModel = viewModel)
            }
        }
    }
}

@Composable
fun MainApp(viewModel: WorkHoursViewModel) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    var currentTab by remember { mutableIntStateOf(0) }
    val context = LocalContext.current

    // Request notification permission on Android 13+ if reminder enabled
    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { _ ->
        // Permission result handled
    }

    LaunchedEffect(uiState.settings.eveningReminderEnabled) {
        if (uiState.settings.eveningReminderEnabled && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val hasPermission = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!hasPermission) {
                notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }
    }

    Scaffold(
        bottomBar = {
            NavigationBar(
                modifier = Modifier
                    .windowInsetsPadding(WindowInsets.navigationBars)
                    .testTag("main_bottom_nav")
            ) {
                NavigationBarItem(
                    selected = currentTab == 0,
                    onClick = { currentTab = 0 },
                    icon = { Icon(Icons.Default.Schedule, contentDescription = "Главная") },
                    label = { Text("Главная") },
                    modifier = Modifier.testTag("nav_home")
                )
                NavigationBarItem(
                    selected = currentTab == 1,
                    onClick = { currentTab = 1 },
                    icon = { Icon(Icons.Default.CalendarMonth, contentDescription = "Календарь") },
                    label = { Text("Календарь") },
                    modifier = Modifier.testTag("nav_calendar")
                )
                NavigationBarItem(
                    selected = currentTab == 2,
                    onClick = { currentTab = 2 },
                    icon = { Icon(Icons.Default.Analytics, contentDescription = "Статистика") },
                    label = { Text("Статистика") },
                    modifier = Modifier.testTag("nav_statistics")
                )
            }
        },
        modifier = Modifier.fillMaxSize()
    ) { paddingValues ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(bottom = paddingValues.calculateBottomPadding())
        ) {
            when (currentTab) {
                0 -> HomeScreen(
                    uiState = uiState,
                    onOpenEditForDate = { date -> viewModel.openEditForDate(date) },
                    onOpenSettings = { viewModel.openSettings() }
                )
                1 -> CalendarScreen(
                    uiState = uiState,
                    onPreviousMonth = { viewModel.previousMonth() },
                    onNextMonth = { viewModel.nextMonth() },
                    onSelectMonth = { month -> viewModel.setMonth(month) },
                    onOpenEditForDate = { date -> viewModel.openEditForDate(date) }
                )
                2 -> StatisticsScreen(
                    uiState = uiState,
                    onPeriodSelected = { period -> viewModel.setStatsPeriod(period) }
                )
            }

            // Edit Day Dialog
            uiState.editingDate?.let { dateStr ->
                val existingRecord = uiState.allRecords.find { it.date == dateStr }
                EditDayDialog(
                    dateStr = dateStr,
                    existingRecord = existingRecord,
                    settings = uiState.settings,
                    onSave = { date, worked, planned, note ->
                        viewModel.saveRecord(date, worked, planned, note)
                        viewModel.closeEditDialog()
                    },
                    onDelete = { date ->
                        viewModel.deleteRecord(date)
                        viewModel.closeEditDialog()
                    },
                    onDismiss = {
                        viewModel.closeEditDialog()
                    }
                )
            }

            // Settings Dialog
            if (uiState.isSettingsOpen) {
                SettingsDialog(
                    currentSettings = uiState.settings,
                    onSaveSettings = { newSettings ->
                        viewModel.updateSettings(newSettings)
                        viewModel.closeSettings()
                    },
                    onDismiss = {
                        viewModel.closeSettings()
                    }
                )
            }
        }
    }
}
