package com.example.ui.viewmodel

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.viewModelScope
import com.example.R
import com.example.data.backup.BackupFiles
import com.example.data.backup.BackupTooLargeException
import com.example.data.backup.InvalidBackupException
import com.example.data.backup.UnsupportedBackupException
import com.example.data.backup.WorkHoursBackup
import com.example.data.database.AppDatabase
import com.example.data.model.AppSettings
import com.example.data.model.WorkDayRecord
import com.example.data.repository.WorkHoursRepository
import com.example.data.storage.FolderConflict
import com.example.data.storage.FolderIssue
import com.example.data.storage.FolderStatus
import com.example.data.storage.FolderUnavailable
import com.example.data.storage.InvalidJournal
import com.example.data.storage.JournalStorage
import com.example.notification.WorkReminderScheduler
import com.example.widget.WorkHoursWidgetProvider
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.LocalDate
import java.time.YearMonth

data class TransferState(
    val busy: Boolean = false,
    val pendingImport: WorkHoursBackup? = null,
    val folder: FolderStatus = FolderStatus(),
    val conflict: FolderConflict? = null,
    val message: String? = null
)

val FolderIssue.messageId: Int get() = when (this) {
    FolderIssue.UNAVAILABLE -> R.string.storage_unavailable
    FolderIssue.CHANGED -> R.string.storage_changed
    FolderIssue.INVALID -> R.string.storage_invalid
}

data class MainUiState(
    val allRecords: List<WorkDayRecord> = emptyList(),
    val settings: AppSettings = AppSettings(),
    val cumulativeBalance: Int = 0,
    val today: LocalDate = LocalDate.now(),
    val todayRecord: WorkDayRecord? = null,
    val thisWeekWorked: Int = 0,
    val thisWeekPlanned: Int = 0,
    val thisWeekOvertime: Int = 0,
    val currentMonth: YearMonth = YearMonth.now(),
    val statsPeriod: StatsPeriod = StatsPeriod.MONTH,
    val statsReferenceDate: LocalDate = LocalDate.now(),
    val statsData: StatisticsData = StatisticsData(),
    val editingDate: String? = null,
    val isSettingsOpen: Boolean = false,
    val transfer: TransferState = TransferState(),
    val isLoaded: Boolean = false
)

class WorkHoursViewModel(application: Application, private val savedState: SavedStateHandle) : AndroidViewModel(application) {
    private val repository = WorkHoursRepository(AppDatabase.getDatabase(application))
    private val backupFiles = BackupFiles(application.contentResolver)
    private val storage = JournalStorage(application, repository)
    private data class Filters(
        val month: YearMonth,
        val period: StatsPeriod,
        val referenceDate: LocalDate,
        val editingDate: String?,
        val settingsOpen: Boolean
    )
    private val filters = MutableStateFlow(Filters(
        month = savedState.get<String>("month")?.let(YearMonth::parse) ?: YearMonth.now(),
        period = savedState.get<String>("period")?.let(StatsPeriod::valueOf) ?: StatsPeriod.MONTH,
        referenceDate = savedState.get<String>("referenceDate")?.let(LocalDate::parse) ?: LocalDate.now(),
        editingDate = savedState["editingDate"],
        settingsOpen = savedState["settingsOpen"] ?: false
    ))
    private val transfer = MutableStateFlow(TransferState())
    init {
        runOperation { syncFolder() }
    }

    private val today = flow {
        while (true) {
            emit(LocalDate.now())
            delay(60_000)
        }
    }

    val uiState: StateFlow<MainUiState> = combine(
        repository.allRecords, repository.settings, filters, transfer, today
    ) { records, settings, f, transferState, date ->
        val week = calculateStats(records, StatsPeriod.WEEK, date)
        MainUiState(
            allRecords = records,
            settings = settings,
            cumulativeBalance = settings.initialBalanceHours + records.sumOf { it.delta },
            today = date,
            todayRecord = records.find { it.date == date.toString() },
            thisWeekWorked = week.totalWorked,
            thisWeekPlanned = week.totalPlanned,
            thisWeekOvertime = week.totalOvertime,
            currentMonth = f.month,
            statsPeriod = f.period,
            statsReferenceDate = f.referenceDate,
            statsData = calculateStats(records, f.period, f.referenceDate),
            editingDate = f.editingDate,
            isSettingsOpen = f.settingsOpen,
            transfer = transferState,
            isLoaded = true
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), MainUiState())

    private fun changeFilters(value: Filters) {
        filters.value = value
        savedState["month"] = value.month.toString()
        savedState["period"] = value.period.name
        savedState["referenceDate"] = value.referenceDate.toString()
        savedState["editingDate"] = value.editingDate
        savedState["settingsOpen"] = value.settingsOpen
    }

    fun openEditForDate(date: String) = changeFilters(filters.value.copy(editingDate = date))
    fun closeEditDialog() = changeFilters(filters.value.copy(editingDate = null))
    fun openSettings() = changeFilters(filters.value.copy(settingsOpen = true))
    fun closeSettings() = changeFilters(filters.value.copy(settingsOpen = false))
    fun setMonth(month: YearMonth) = changeFilters(filters.value.copy(month = month))
    fun previousMonth() = setMonth(filters.value.month.minusMonths(1))
    fun nextMonth() = setMonth(filters.value.month.plusMonths(1))
    fun setStatsPeriod(period: StatsPeriod) = changeFilters(filters.value.copy(period = period))
    fun setStatsDate(date: LocalDate) = changeFilters(filters.value.copy(referenceDate = date))

    fun shiftStatsPeriod(amount: Long) {
        val f = filters.value
        val start = periodBounds(f.period, f.referenceDate).first
        val date = when (f.period) {
            StatsPeriod.WEEK -> start.plusWeeks(amount)
            StatsPeriod.MONTH -> start.plusMonths(amount)
            StatsPeriod.YEAR -> start.plusYears(amount)
        }
        if (date.year in 1900..2199) setStatsDate(date)
    }

    fun saveRecord(date: String, workedHours: Int, plannedHours: Int, note: String) = saveLocally {
        require(workedHours in 0..24 && plannedHours in 0..24 && note.length <= 100_000)
        val old = repository.getRecordByDateSync(date)
        repository.saveRecord(WorkDayRecord(
            date, workedHours, plannedHours, note.trim(), old?.tag ?: "", System.currentTimeMillis()
        ))
        closeEditDialog()
        updateWidget()
    }

    fun deleteRecord(date: String) = saveLocally {
        repository.deleteRecord(date)
        closeEditDialog()
        updateWidget()
    }

    fun setSnow(enabled: Boolean) = saveLocally {
        repository.saveSettings(repository.getSettingsSync().copy(snowEnabled = enabled))
    }

    fun updateSettings(settings: AppSettings, tree: Uri?) = configureFolder(settings, tree)

    fun resolveConflict(merge: Boolean) {
        val conflict = transfer.value.conflict ?: return
        configureFolder(conflict.settings, conflict.tree, conflict.revision, merge)
    }

    fun cancelConflict() {
        if (!transfer.value.busy) transfer.value = transfer.value.copy(conflict = null)
    }

    private fun configureFolder(settings: AppSettings, tree: Uri?, revision: String? = null, merge: Boolean = false) = runOperation {
        transfer.value = transfer.value.copy(conflict = null)
        val saved = storage.configure(tree, settings, revision, merge)
        transfer.value = transfer.value.copy(folder = FolderStatus(tree))
        applySettings(saved)
        closeSettings()
    }

    private fun saveLocally(change: suspend () -> Unit) = runOperation {
        change()
        syncFolder()
    }

    private suspend fun syncFolder() {
        val status = storage.sync()
        transfer.value = transfer.value.copy(folder = status)
        status.issue?.let { showMessage(it.messageId) }
    }

    fun exportBackup(uri: Uri) = runOperation {
        backupFiles.write(uri, repository.createBackup())
        showMessage(R.string.export_success)
    }

    fun readBackup(uri: Uri) = runOperation {
        val backup = backupFiles.read(uri)
        transfer.value = transfer.value.copy(pendingImport = backup)
    }

    fun cancelImport() {
        if (!transfer.value.busy) transfer.value = transfer.value.copy(pendingImport = null)
    }

    fun confirmImport() {
        val backup = transfer.value.pendingImport ?: return
        saveLocally {
            withContext(Dispatchers.IO) { repository.importBackup(backup) }
            applySettings(backup.settings)
            transfer.value = transfer.value.copy(pendingImport = null)
            closeSettings()
            showMessage(R.string.import_success, backup.records.size)
        }
    }

    fun clearMessage() { transfer.value = transfer.value.copy(message = null) }
    fun filePickerUnavailable() = showMessage(R.string.file_picker_unavailable)

    private fun showMessage(id: Int, vararg arguments: Any) {
        transfer.value = transfer.value.copy(message = getApplication<Application>().getString(id, *arguments))
    }

    private fun runOperation(action: suspend () -> Unit) {
        if (transfer.value.busy) return
        transfer.value = transfer.value.copy(busy = true, message = null)
        viewModelScope.launch {
            try {
                action()
            } catch (e: CancellationException) {
                throw e
            } catch (e: FolderConflict) {
                transfer.value = transfer.value.copy(conflict = e)
            } catch (e: Exception) {
                showMessage(when (e) {
                    is InvalidJournal -> R.string.storage_invalid
                    is FolderUnavailable -> R.string.storage_failed
                    is UnsupportedBackupException -> R.string.backup_unsupported
                    is InvalidBackupException -> R.string.backup_invalid
                    is BackupTooLargeException -> R.string.backup_too_large
                    else -> R.string.operation_failed
                })
            } finally {
                transfer.value = transfer.value.copy(busy = false)
            }
        }
    }

    private fun applySettings(settings: AppSettings) {
        val context = getApplication<Application>()
        if (settings.eveningReminderEnabled) {
            WorkReminderScheduler.scheduleDailyReminder(context, settings.reminderHour, settings.reminderMinute)
        } else {
            WorkReminderScheduler.cancelReminder(context)
        }
        updateWidget()
    }

    private fun updateWidget() = WorkHoursWidgetProvider.updateAllWidgets(getApplication())
}
