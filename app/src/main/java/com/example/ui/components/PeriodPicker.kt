package com.example.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ChevronLeft
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.DisplayMode
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringArrayResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.viewmodel.StatsPeriod
import java.time.LocalDate

@Composable
fun periodTitle(period: StatsPeriod): String = stringResource(when (period) {
    StatsPeriod.WEEK -> R.string.stats_week
    StatsPeriod.MONTH -> R.string.stats_month
    StatsPeriod.YEAR -> R.string.stats_year
})

@Composable
fun MonthYearPicker(
    date: LocalDate,
    yearOnly: Boolean = false,
    onSelect: (LocalDate) -> Unit,
    onDismiss: () -> Unit
) {
    var yearText by rememberSaveable { mutableStateOf(date.year.toString()) }
    var month by rememberSaveable { mutableIntStateOf(date.monthValue) }
    val year = yearText.toIntOrNull()?.takeIf { it in 1900..2199 }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(if (yearOnly) R.string.pick_year else R.string.pick_month)) },
        text = {
            Column(
                Modifier.imePadding().verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = { yearText = "${(year ?: date.year) - 1}" }, enabled = year != null && year > 1900) {
                        Icon(Icons.Default.ChevronLeft, stringResource(R.string.previous_year))
                    }
                    OutlinedTextField(
                        value = yearText,
                        onValueChange = { if (it.length <= 4 && it.all(Char::isDigit)) yearText = it },
                        label = { Text(stringResource(R.string.year_label)) },
                        supportingText = { Text(stringResource(R.string.year_range)) },
                        isError = year == null,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    IconButton(onClick = { yearText = "${(year ?: date.year) + 1}" }, enabled = year != null && year < 2199) {
                        Icon(Icons.Default.ChevronRight, stringResource(R.string.next_year))
                    }
                }
                if (!yearOnly) {
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        stringArrayResource(R.array.month_names).forEachIndexed { index, name ->
                            FilterChip(selected = month == index + 1, onClick = { month = index + 1 }, label = { Text(name) })
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = { year?.let { onSelect(LocalDate.of(it, if (yearOnly) 1 else month, 1)) } }, enabled = year != null) {
                Text(stringResource(R.string.choose))
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) } }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TargetDatePicker(date: LocalDate, onSelect: (LocalDate) -> Unit, onDismiss: () -> Unit) {
    val state = rememberDatePickerState(
        initialSelectedDateMillis = date.toEpochDay() * 86_400_000,
        yearRange = 1900..2199,
        initialDisplayMode = DisplayMode.Input
    )
    DatePickerDialog(
        onDismissRequest = onDismiss,
        confirmButton = {
            TextButton(
                enabled = state.selectedDateMillis != null,
                onClick = { state.selectedDateMillis?.let { onSelect(LocalDate.ofEpochDay(it / 86_400_000)) } }
            ) { Text(stringResource(R.string.choose)) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) } }
    ) {
        DatePicker(state, modifier = Modifier.imePadding().verticalScroll(rememberScrollState()))
    }
}
