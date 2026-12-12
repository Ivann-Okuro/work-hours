package com.example.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.AppSettings
import com.example.ui.viewmodel.remainingDays
import com.example.ui.viewmodel.remainingMonths
import java.time.LocalDate

@Composable
fun CountdownCard(settings: AppSettings, today: LocalDate) {
    Card(Modifier.fillMaxWidth().testTag("countdown_card")) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(stringResource(R.string.countdown_title), style = MaterialTheme.typography.titleMedium)
            CountdownValue(R.string.vacation_label, settings.vacationDate?.let { remainingDays(today, LocalDate.parse(it)) }, R.plurals.days_remaining)
            CountdownValue(R.string.demobilization_label, settings.demobilizationDate?.let { remainingMonths(today, LocalDate.parse(it)) }, R.plurals.months_remaining)
        }
    }
}

@Composable
private fun CountdownValue(label: Int, count: Int?, plural: Int) {
    Column {
        Text(stringResource(label), style = MaterialTheme.typography.bodyMedium)
        Text(
            if (count == null) stringResource(R.string.countdown_setup) else russianPlural(plural, count),
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.primary
        )
    }
}
