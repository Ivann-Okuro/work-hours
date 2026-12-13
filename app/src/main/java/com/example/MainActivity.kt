package com.example

import android.Manifest
import android.content.ActivityNotFoundException
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Analytics
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.ui.components.AboutDialog
import com.example.ui.components.EditDayDialog
import com.example.ui.components.SettingsDialog
import com.example.ui.components.SnowBackground
import com.example.ui.screens.CalendarScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.StatisticsScreen
import com.example.ui.theme.MyApplicationTheme
import com.example.ui.viewmodel.WorkHoursViewModel
import com.example.ui.viewmodel.MainUiState
import java.time.LocalDate

class MainActivity : ComponentActivity() {
    private val viewModel: WorkHoursViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        if (Build.VERSION.SDK_INT >= 29) window.isNavigationBarContrastEnforced = false
        if (savedInstanceState == null && intent.getBooleanExtra("OPEN_ENTRY_DIALOG", false)) {
            viewModel.openEditForDate(LocalDate.now().toString())
        }
        setContent {
            val state by viewModel.uiState.collectAsStateWithLifecycle()
            val darkTheme = state.settings.themeMode.isDark(isSystemInDarkTheme())
            LaunchedEffect(darkTheme) {
                val bars = SystemBarStyle.auto(android.graphics.Color.TRANSPARENT, android.graphics.Color.TRANSPARENT) { darkTheme }
                enableEdgeToEdge(statusBarStyle = bars, navigationBarStyle = bars)
                if (Build.VERSION.SDK_INT >= 29) window.isNavigationBarContrastEnforced = false
            }
            MyApplicationTheme(darkTheme = darkTheme) { MainApp(viewModel, state) }
        }
    }
}

@Composable
fun MainApp(viewModel: WorkHoursViewModel, state: MainUiState) {
    var tab by rememberSaveable { mutableIntStateOf(0) }
    var aboutOpen by rememberSaveable { mutableStateOf(false) }
    val context = LocalContext.current
    val snackbar = remember { SnackbarHostState() }
    val permissionLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { }
    val exportLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
        uri?.let(viewModel::exportBackup)
    }
    val importLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        uri?.let(viewModel::readBackup)
    }
    LaunchedEffect(state.settings.eveningReminderEnabled) {
        if (state.settings.eveningReminderEnabled && Build.VERSION.SDK_INT >= 33 &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
            permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }
    LaunchedEffect(state.transfer.message, state.isSettingsOpen, state.editingDate) {
        if (!state.isSettingsOpen && state.editingDate == null) state.transfer.message?.let {
            snackbar.showSnackbar(it)
            viewModel.clearMessage()
        }
    }

    Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        // Foreground cards and text blocks use opaque backgrounds so flakes only show between them.
        if (state.settings.snowEnabled) SnowBackground(Modifier.fillMaxSize())
        Scaffold(
            containerColor = Color.Transparent,
            contentColor = MaterialTheme.colorScheme.onBackground,
            contentWindowInsets = WindowInsets(0, 0, 0, 0),
            snackbarHost = { SnackbarHost(snackbar) },
            bottomBar = {
                NavigationBar(modifier = Modifier.testTag("main_bottom_nav")) {
                    val labels = listOf("Главная", "Календарь", "Статистика")
                    val icons = listOf(Icons.Default.Schedule, Icons.Default.CalendarMonth, Icons.Default.Analytics)
                    val tags = listOf("nav_home", "nav_calendar", "nav_statistics")
                    labels.forEachIndexed { index, label ->
                        NavigationBarItem(
                            selected = tab == index,
                            onClick = { tab = index },
                            icon = { Icon(icons[index], null) },
                            label = { Text(label) },
                            modifier = Modifier.testTag(tags[index])
                        )
                    }
                }
            }
        ) { padding ->
            Box(Modifier.fillMaxSize().padding(padding).consumeWindowInsets(padding)) {
                if (!state.isLoaded) {
                    CircularProgressIndicator(Modifier.align(Alignment.Center))
                } else when (tab) {
                    0 -> HomeScreen(state, viewModel::openEditForDate, viewModel::openSettings, { aboutOpen = true })
                    1 -> CalendarScreen(state, viewModel::previousMonth, viewModel::nextMonth, viewModel::setMonth, viewModel::openEditForDate)
                    2 -> StatisticsScreen(state, viewModel::setStatsPeriod, viewModel::setStatsDate, viewModel::shiftStatsPeriod)
                }
            }
        }
    }

    if (state.isLoaded) state.editingDate?.let { date ->
        EditDayDialog(date, state.allRecords.find { it.date == date }, state.settings,
            viewModel::saveRecord, viewModel::deleteRecord, viewModel::closeEditDialog,
            busy = state.transfer.busy)
    }
    if (state.isLoaded && state.isSettingsOpen && state.transfer.pendingImport == null) {
        val folder = state.transfer.folder
        var selectedTree by rememberSaveable(folder.tree) { mutableStateOf(folder.tree) }
        val treeLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocumentTree()) { uri ->
            if (uri != null) selectedTree = uri
        }
        SettingsDialog(
            currentSettings = state.settings,
            onSaveSettings = { viewModel.updateSettings(it, selectedTree) },
            onDismiss = viewModel::closeSettings,
            busy = state.transfer.busy,
            folder = folder,
            selectedTree = selectedTree,
            onUseInternal = { selectedTree = null },
            onChooseFolder = {
                try { treeLauncher.launch(selectedTree ?: folder.tree) }
                catch (e: ActivityNotFoundException) { viewModel.filePickerUnavailable() }
            },
            onExport = {
                try { exportLauncher.launch("work-hours-${LocalDate.now()}.json") }
                catch (e: ActivityNotFoundException) { viewModel.filePickerUnavailable() }
            },
            onImport = {
                try { importLauncher.launch(arrayOf("application/json", "text/*", "application/octet-stream")) }
                catch (e: ActivityNotFoundException) { viewModel.filePickerUnavailable() }
            }
        )
    }
    state.transfer.conflict?.let { conflict ->
        AlertDialog(
            onDismissRequest = viewModel::cancelConflict,
            title = { Text(stringResource(R.string.storage_conflict_title)) },
            text = {
                Text(stringResource(R.string.storage_conflict_body, conflict.count, conflict.matches),
                    Modifier.verticalScroll(rememberScrollState()))
            },
            confirmButton = {
                Column(Modifier.fillMaxWidth()) {
                    Button(onClick = { viewModel.resolveConflict(merge = true) }, modifier = Modifier.fillMaxWidth()) {
                        Text(stringResource(R.string.storage_merge))
                    }
                    OutlinedButton(onClick = { viewModel.resolveConflict(merge = false) }, modifier = Modifier.fillMaxWidth()) {
                        Text(stringResource(R.string.storage_replace))
                    }
                    TextButton(onClick = viewModel::cancelConflict, modifier = Modifier.fillMaxWidth()) {
                        Text(stringResource(R.string.cancel))
                    }
                }
            }
        )
    }
    state.transfer.pendingImport?.let { backup ->
        val dates = state.allRecords.map { it.date }.toSet()
        AlertDialog(
            onDismissRequest = viewModel::cancelImport,
            title = { Text(stringResource(R.string.import_confirm_title)) },
            text = { Text(stringResource(R.string.import_confirm_body, backup.records.size, backup.records.count { it.date in dates })) },
            confirmButton = { TextButton(onClick = viewModel::confirmImport, enabled = !state.transfer.busy) { Text(stringResource(R.string.import_confirm)) } },
            dismissButton = { TextButton(onClick = viewModel::cancelImport, enabled = !state.transfer.busy) { Text(stringResource(R.string.cancel)) } }
        )
    }
    if (aboutOpen) AboutDialog(state.settings.snowEnabled, viewModel::setSnow,
        { aboutOpen = false }, state.transfer.busy)

    // Errors stay readable above settings or edit dialogs as well as on the main screen.
    state.transfer.message?.takeIf { state.isSettingsOpen || state.editingDate != null }?.let { message ->
        AlertDialog(onDismissRequest = viewModel::clearMessage, text = { Text(message) },
            confirmButton = { TextButton(onClick = viewModel::clearMessage) { Text(stringResource(R.string.close)) } })
    }
}
