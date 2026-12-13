package com.example.ui.components

import android.net.Uri
import android.provider.DocumentsContract
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.AppSettings
import com.example.data.model.ThemeMode
import com.example.data.storage.FolderStatus
import com.example.ui.viewmodel.messageId
import java.time.LocalDate
import java.time.format.DateTimeFormatter

@Composable
fun SettingsDialog(
    currentSettings: AppSettings,
    onSaveSettings: (AppSettings) -> Unit,
    onDismiss: () -> Unit,
    onExport: () -> Unit = {},
    onImport: () -> Unit = {},
    busy: Boolean = false,
    folder: FolderStatus = FolderStatus(),
    selectedTree: Uri? = folder.tree,
    onUseInternal: () -> Unit = {},
    onChooseFolder: () -> Unit = {}
) {
    var themeMode by rememberSaveable { mutableStateOf(currentSettings.themeMode.name) }
    var balance by rememberSaveable { mutableStateOf(currentSettings.initialBalanceHours.toString()) }
    var weeklyNorm by rememberSaveable { mutableStateOf(currentSettings.weeklyNormHours.toString()) }
    var weekdayNorm by rememberSaveable { mutableStateOf(currentSettings.defaultWeekdayPlanned.toString()) }
    var reminderEnabled by rememberSaveable { mutableStateOf(currentSettings.eveningReminderEnabled) }
    var hour by rememberSaveable { mutableIntStateOf(currentSettings.reminderHour) }
    var minute by rememberSaveable { mutableIntStateOf(currentSettings.reminderMinute) }
    var countdownEnabled by rememberSaveable { mutableStateOf(currentSettings.countdownEnabled) }
    var vacationDate by rememberSaveable { mutableStateOf(currentSettings.vacationDate) }
    var demobilizationDate by rememberSaveable { mutableStateOf(currentSettings.demobilizationDate) }
    var datePicker by rememberSaveable { mutableStateOf<String?>(null) }
    var showTimePicker by rememberSaveable { mutableStateOf(false) }
    val validBalance = balance.toIntOrNull()?.takeIf { it in -10_000_000..10_000_000 }
    val validWeek = weeklyNorm.toIntOrNull()?.takeIf { it in 1..168 }
    val validDay = weekdayNorm.toIntOrNull()?.takeIf { it in 0..24 }

    AlertDialog(
        onDismissRequest = { if (!busy) onDismiss() },
        modifier = Modifier.testTag("settings_dialog"),
        title = { Text(stringResource(R.string.settings_title)) },
        text = {
            Column(
                Modifier.fillMaxWidth().imePadding().verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Text(stringResource(R.string.theme_title), style = MaterialTheme.typography.titleSmall)
                Column(Modifier.fillMaxWidth().selectableGroup()) {
                    listOf(ThemeMode.DARK to R.string.theme_dark, ThemeMode.LIGHT to R.string.theme_light, ThemeMode.SYSTEM to R.string.theme_system).forEach { (mode, label) ->
                        Row(
                            Modifier.fillMaxWidth()
                                .selectable(selected = themeMode == mode.name, enabled = !busy, role = Role.RadioButton, onClick = { themeMode = mode.name })
                                .testTag("theme_${mode.name}")
                                .padding(vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            RadioButton(selected = themeMode == mode.name, onClick = null, enabled = !busy)
                            Text(stringResource(label), Modifier.padding(vertical = 8.dp))
                        }
                    }
                }
                HorizontalDivider()
                Text(stringResource(R.string.initial_balance_hint), style = MaterialTheme.typography.bodySmall)
                NumberField(balance, { balance = it }, R.string.initial_balance, validBalance != null, R.string.invalid_balance, "initial_balance_input", busy)
                NumberField(weekdayNorm, { weekdayNorm = it }, R.string.weekday_norm, validDay != null, R.string.invalid_day_norm, "weekday_norm_input", busy)
                NumberField(weeklyNorm, { weeklyNorm = it }, R.string.weekly_norm, validWeek != null, R.string.invalid_week_norm, "weekly_norm_input", busy)
                HorizontalDivider()
                SettingSwitch(stringResource(R.string.reminder_enabled), reminderEnabled, { reminderEnabled = it }, !busy, "reminder_switch")
                if (reminderEnabled) {
                    Text(stringResource(R.string.reminder_time, hour, minute))
                    OutlinedButton(onClick = { showTimePicker = true }, enabled = !busy) { Text(stringResource(R.string.change_time)) }
                }
                HorizontalDivider()
                SettingSwitch(stringResource(R.string.countdown_enabled), countdownEnabled, { countdownEnabled = it }, !busy, "countdown_switch")
                if (countdownEnabled) {
                    DateSetting(R.string.vacation_date, vacationDate, { datePicker = "vacation" }, { vacationDate = null }, !busy)
                    DateSetting(R.string.demobilization_date, demobilizationDate, { datePicker = "demobilization" }, { demobilizationDate = null }, !busy)
                    Text(stringResource(R.string.countdown_hint), style = MaterialTheme.typography.bodySmall)
                }
                HorizontalDivider()
                StorageOptions(folder, selectedTree, onUseInternal, onChooseFolder, !busy)
                HorizontalDivider()
                Text(stringResource(R.string.backup_title), style = MaterialTheme.typography.titleSmall)
                Text(stringResource(R.string.backup_hint), style = MaterialTheme.typography.bodySmall)
                OutlinedButton(onClick = onExport, enabled = !busy, modifier = Modifier.fillMaxWidth().testTag("export_button")) {
                    Text(stringResource(R.string.export_data))
                }
                OutlinedButton(onClick = onImport, enabled = !busy, modifier = Modifier.fillMaxWidth().testTag("import_button")) {
                    Text(stringResource(R.string.import_data))
                }
                if (busy) Text(stringResource(R.string.working))
            }
        },
        confirmButton = {
            Button(
                enabled = !busy && validBalance != null && validWeek != null && validDay != null,
                onClick = {
                    onSaveSettings(currentSettings.copy(
                        initialBalanceHours = validBalance!!,
                        weeklyNormHours = validWeek!!,
                        defaultWeekdayPlanned = validDay!!,
                        eveningReminderEnabled = reminderEnabled,
                        reminderHour = hour,
                        reminderMinute = minute,
                        countdownEnabled = countdownEnabled,
                        vacationDate = vacationDate,
                        demobilizationDate = demobilizationDate,
                        themeMode = ThemeMode.valueOf(themeMode)
                    ))
                },
                modifier = Modifier.testTag("save_settings_button")
            ) { Text(stringResource(R.string.apply)) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, enabled = !busy, modifier = Modifier.testTag("cancel_settings_button")) { Text(stringResource(R.string.cancel)) }
        }
    )
    datePicker?.let { key ->
        TargetDatePicker(
            date = (if (key == "vacation") vacationDate else demobilizationDate)?.let(LocalDate::parse) ?: LocalDate.now(),
            onSelect = {
                if (key == "vacation") vacationDate = it.toString() else demobilizationDate = it.toString()
                datePicker = null
            },
            onDismiss = { datePicker = null }
        )
    }
    if (showTimePicker) {
        ReminderTimePicker(hour, minute, { h, m -> hour = h; minute = m; showTimePicker = false }, { showTimePicker = false })
    }
}

@Composable
internal fun StorageOptions(folder: FolderStatus, selectedTree: Uri?, onUseInternal: () -> Unit, onChooseFolder: () -> Unit, enabled: Boolean) {
    Column(Modifier.fillMaxWidth().selectableGroup(), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(stringResource(R.string.storage_title), style = MaterialTheme.typography.titleSmall)
        Text(stringResource(R.string.storage_hint), style = MaterialTheme.typography.bodySmall)
        StorageChoice(R.string.storage_internal, selectedTree == null, enabled, "storage_internal", onUseInternal)
        StorageChoice(R.string.storage_custom, selectedTree != null, enabled, "storage_custom", onChooseFolder)
        if (selectedTree != null) {
            val folderName = DocumentsContract.getTreeDocumentId(selectedTree).removePrefix("primary:")
            Text(stringResource(R.string.storage_selected, folderName), style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.primary)
            Text(stringResource(R.string.storage_custom_hint), style = MaterialTheme.typography.bodySmall)
            if (folder.tree == selectedTree) folder.issue?.let {
                Text(stringResource(it.messageId), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
            }
            OutlinedButton(onClick = onChooseFolder, enabled = enabled, modifier = Modifier.fillMaxWidth()) {
                Text(stringResource(R.string.storage_change))
            }
        } else if (folder.tree != null) {
            Text(stringResource(R.string.storage_disconnect_hint), style = MaterialTheme.typography.bodySmall)
        }
    }
}

@Composable
private fun StorageChoice(label: Int, selected: Boolean, enabled: Boolean, tag: String, onClick: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag(tag)
            .selectable(selected = selected, enabled = enabled, role = Role.RadioButton, onClick = onClick),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        RadioButton(selected = selected, onClick = null, enabled = enabled)
        Text(stringResource(label))
    }
}

@Composable
private fun NumberField(value: String, onChange: (String) -> Unit, label: Int, valid: Boolean, error: Int, tag: String, busy: Boolean) {
    OutlinedTextField(
        value = value,
        onValueChange = onChange,
        label = { Text(stringResource(label)) },
        isError = !valid,
        supportingText = if (!valid) ({ Text(stringResource(error)) }) else null,
        singleLine = true,
        enabled = !busy,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
        modifier = Modifier.fillMaxWidth().testTag(tag)
    )
}

@Composable
fun SettingSwitch(label: String, checked: Boolean, onChange: (Boolean) -> Unit, enabled: Boolean = true, tag: String) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(label, modifier = Modifier.weight(1f))
        Switch(checked, onChange, enabled = enabled, modifier = Modifier.testTag(tag).semantics { contentDescription = label })
    }
}

@Composable
private fun DateSetting(label: Int, date: String?, onChoose: () -> Unit, onClear: () -> Unit, enabled: Boolean) {
    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(stringResource(label), style = MaterialTheme.typography.titleSmall)
            Text(date?.let { LocalDate.parse(it).format(DateTimeFormatter.ofPattern("dd.MM.yyyy")) } ?: stringResource(R.string.date_not_set))
            TextButton(onClick = onChoose, enabled = enabled) { Text(stringResource(R.string.choose)) }
            if (date != null) TextButton(onClick = onClear, enabled = enabled) { Text(stringResource(R.string.clear_date)) }
        }
    }
}

@OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
@Composable
private fun ReminderTimePicker(hour: Int, minute: Int, onSelect: (Int, Int) -> Unit, onDismiss: () -> Unit) {
    val state = androidx.compose.material3.rememberTimePickerState(hour, minute, is24Hour = true)
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.change_time)) },
        text = { androidx.compose.material3.TimeInput(state) },
        confirmButton = { TextButton(onClick = { onSelect(state.hour, state.minute) }) { Text(stringResource(R.string.choose)) } },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) } }
    )
}
