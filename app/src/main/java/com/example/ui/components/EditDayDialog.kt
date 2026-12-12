package com.example.ui.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.DialogProperties
import com.example.data.model.AppSettings
import com.example.R
import com.example.data.model.WorkDayRecord
import com.example.ui.theme.ColorOvertime
import com.example.ui.theme.ColorRestDay
import com.example.ui.theme.ColorStandard
import com.example.ui.theme.ColorUndertime
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.format.DateTimeFormatter

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun EditDayDialog(
    dateStr: String,
    existingRecord: WorkDayRecord?,
    settings: AppSettings,
    onSave: (date: String, worked: Int, planned: Int, note: String) -> Unit,
    onDelete: (date: String) -> Unit,
    onDismiss: () -> Unit,
    busy: Boolean = false
) {
    val date = remember(dateStr) {
        try {
            LocalDate.parse(dateStr, DateTimeFormatter.ISO_LOCAL_DATE)
        } catch (e: Exception) {
            LocalDate.now()
        }
    }

    val isWeekend = date.dayOfWeek == DayOfWeek.SATURDAY || date.dayOfWeek == DayOfWeek.SUNDAY
    val defaultPlanned = if (isWeekend) settings.defaultWeekendPlanned else settings.defaultWeekdayPlanned
    val standardHours = settings.defaultWeekdayPlanned

    var workedHours by rememberSaveable(dateStr) {
        mutableIntStateOf(existingRecord?.workedHours ?: defaultPlanned)
    }
    var plannedHours by rememberSaveable(dateStr) {
        mutableIntStateOf(existingRecord?.plannedHours ?: defaultPlanned)
    }
    var note by rememberSaveable(dateStr) {
        mutableStateOf(existingRecord?.note ?: "")
    }

    val delta = workedHours - plannedHours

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

    AlertDialog(
        onDismissRequest = { if (!busy) onDismiss() },
        properties = DialogProperties(usePlatformDefaultWidth = false),
        modifier = Modifier
            .padding(16.dp)
            .fillMaxWidth()
            .testTag("edit_day_dialog"),
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.CalendarToday,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary
                )
                Column {
                    Text(
                        text = "Отметка времени",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = formattedDateRussian,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .imePadding()
                    .verticalScroll(rememberScrollState())
                    .fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // Quick Presets: only "Норма (8 ч)", "Выходной (0 ч)", "Отгул (0 ч из 8)"
                Text(
                    text = "Быстрые шаблоны:",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    PresetChip(
                        label = stringResource(R.string.preset_norm, standardHours),
                        isSelected = workedHours == standardHours && plannedHours == standardHours,
                        onClick = {
                            workedHours = standardHours
                            plannedHours = standardHours
                        }
                    )
                    PresetChip(
                        label = "Выходной (0 ч)",
                        isSelected = workedHours == 0 && plannedHours == 0,
                        onClick = {
                            workedHours = 0
                            plannedHours = 0
                        }
                    )
                    PresetChip(
                        label = stringResource(R.string.preset_time_off, standardHours),
                        isSelected = workedHours == 0 && plannedHours == standardHours,
                        onClick = {
                            workedHours = 0
                            plannedHours = standardHours
                        }
                    )
                }

                // Hours Stepper Controls
                Card(
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                    ),
                    shape = RoundedCornerShape(16.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        // Worked Hours
                        HourCounterRow(
                            label = "Отработано фактически",
                            value = workedHours,
                            onValueChange = { workedHours = it.coerceIn(0, 24) },
                            accentColor = MaterialTheme.colorScheme.primary,
                            testTag = "worked_hours_counter"
                        )

                        // Planned Hours
                        HourCounterRow(
                            label = "Должен был отработать (план)",
                            value = plannedHours,
                            onValueChange = { plannedHours = it.coerceIn(0, 24) },
                            accentColor = MaterialTheme.colorScheme.secondary,
                            testTag = "planned_hours_counter"
                        )
                    }
                }

                // Balance / Overtime Delta Card
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = when {
                        delta > 0 -> ColorOvertime.copy(alpha = 0.12f)
                        delta < 0 -> ColorUndertime.copy(alpha = 0.12f)
                        workedHours == 0 && plannedHours == 0 -> ColorRestDay.copy(alpha = 0.12f)
                        else -> ColorStandard.copy(alpha = 0.12f)
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(Modifier.weight(1f)) {
                            Text(
                                text = "Влияние на счётчик:",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = when {
                                    delta > 0 -> "Переработка (идёт в плюс)"
                                    delta < 0 -> "Недоработка / отгул (вычитается)"
                                    workedHours == 0 -> "Настоящий выходной"
                                    else -> "Точно по норме (баланс не меняется)"
                                },
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.Medium
                            )
                        }

                        Text(
                            text = if (delta > 0) {
                                "+$delta ч"
                            } else if (delta < 0) {
                                "$delta ч"
                            } else {
                                "0 ч"
                            },
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = when {
                                delta > 0 -> ColorOvertime
                                delta < 0 -> ColorUndertime
                                else -> MaterialTheme.colorScheme.onSurface
                            }
                        )
                    }
                }

                // Note / Details with updated prompt placeholder
                OutlinedTextField(
                    value = note,
                    onValueChange = { if (it.length <= 100_000) note = it },
                    label = { Text("Заметка (жмур, концерт, информирование…)") },
                    placeholder = { Text("(жмур, концерт, информирование…)") },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("note_input"),
                    shape = RoundedCornerShape(12.dp),
                    singleLine = false,
                    maxLines = 3
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onSave(dateStr, workedHours, plannedHours, note)
                },
                enabled = !busy,
                modifier = Modifier.testTag("save_day_button")
            ) {
                Text("Сохранить")
            }
        },
        dismissButton = {
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                if (existingRecord != null) {
                    TextButton(
                        onClick = { onDelete(dateStr) },
                        enabled = !busy,
                        colors = ButtonDefaults.textButtonColors(
                            contentColor = MaterialTheme.colorScheme.error
                        ),
                        modifier = Modifier.testTag("delete_day_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Delete,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Удалить", maxLines = 1, softWrap = false)
                    }
                }
                TextButton(
                    onClick = onDismiss,
                    enabled = !busy,
                    modifier = Modifier.testTag("cancel_day_button")
                ) {
                    Text("Отмена", maxLines = 1, softWrap = false)
                }
            }
        }
    )
}

@Composable
private fun PresetChip(
    label: String,
    isSelected: Boolean,
    onClick: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(8.dp),
        color = if (isSelected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant,
        contentColor = if (isSelected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier
            .clickable(onClick = onClick)
            .clip(RoundedCornerShape(8.dp))
    ) {
        Text(
            text = label,
            fontSize = 12.sp,
            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
        )
    }
}

@Composable
private fun HourCounterRow(
    label: String,
    value: Int,
    onValueChange: (Int) -> Unit,
    accentColor: Color,
    testTag: String
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .testTag(testTag)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(modifier = Modifier.height(6.dp))
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier.fillMaxWidth()
        ) {
            OutlinedButton(
                onClick = { onValueChange((value - 1).coerceAtLeast(0)) },
                shape = RoundedCornerShape(8.dp),
                contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 16.dp, vertical = 4.dp)
            ) {
                Text("-1 ч", fontSize = 13.sp, fontWeight = FontWeight.Bold)
            }

            Text(
                text = "$value ч",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = accentColor,
                modifier = Modifier.padding(horizontal = 8.dp)
            )

            OutlinedButton(
                onClick = { onValueChange((value + 1).coerceAtMost(24)) },
                shape = RoundedCornerShape(8.dp),
                contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 16.dp, vertical = 4.dp)
            ) {
                Text("+1 ч", fontSize = 13.sp, fontWeight = FontWeight.Bold)
            }
        }
    }
}
