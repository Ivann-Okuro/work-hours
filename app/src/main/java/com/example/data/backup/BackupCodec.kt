package com.example.data.backup

import com.example.BuildConfig
import com.example.data.model.AppSettings
import com.example.data.model.ThemeMode
import com.example.data.model.WorkDayRecord
import org.json.JSONArray
import org.json.JSONObject
import org.json.JSONTokener
import java.time.LocalDate

data class WorkHoursBackup(val records: List<WorkDayRecord>, val settings: AppSettings)

class InvalidBackupException : Exception()
class UnsupportedBackupException : Exception()
class BackupTooLargeException : Exception()

object BackupCodec {
    const val MAX_BYTES = 16 * 1024 * 1024
    private const val FORMAT = "work-hours-backup"

    fun encode(backup: WorkHoursBackup): String {
        val settings = backup.settings
        return JSONObject().apply {
            put("format", FORMAT)
            put("formatVersion", 1)
            put("appVersion", BuildConfig.VERSION_NAME)
            put("exportedAt", System.currentTimeMillis())
            put("records", JSONArray().apply {
                backup.records.sortedBy { it.date }.forEach { record ->
                    put(JSONObject().apply {
                        put("date", record.date)
                        put("workedHours", record.workedHours)
                        put("plannedHours", record.plannedHours)
                        put("note", record.note)
                        put("tag", record.tag)
                        put("updatedAt", record.updatedAt)
                    })
                }
            })
            put("settings", JSONObject().apply {
                put("initialBalanceHours", settings.initialBalanceHours)
                put("weeklyNormHours", settings.weeklyNormHours)
                put("defaultWeekdayPlanned", settings.defaultWeekdayPlanned)
                put("defaultWeekendPlanned", settings.defaultWeekendPlanned)
                put("eveningReminderEnabled", settings.eveningReminderEnabled)
                put("reminderHour", settings.reminderHour)
                put("reminderMinute", settings.reminderMinute)
                put("countdownEnabled", settings.countdownEnabled)
                put("vacationDate", settings.vacationDate ?: JSONObject.NULL)
                put("demobilizationDate", settings.demobilizationDate ?: JSONObject.NULL)
                put("snowEnabled", settings.snowEnabled)
                put("themeMode", settings.themeMode.name)
            })
        }.toString(2)
    }

    fun decode(text: String): WorkHoursBackup {
        if (text.toByteArray(Charsets.UTF_8).size > MAX_BYTES) throw BackupTooLargeException()
        try {
            val tokener = JSONTokener(text.removePrefix("\uFEFF"))
            val root = tokener.nextValue() as? JSONObject ?: throw InvalidBackupException()
            require(tokener.nextClean() == '\u0000')
            require(root.getString("format") == FORMAT)
            if (root.intValue("formatVersion", 1..Int.MAX_VALUE) != 1) throw UnsupportedBackupException()
            val items = root.getJSONArray("records")
            require(items.length() <= 100_000)
            val dates = mutableSetOf<String>()
            val records = (0 until items.length()).map { index ->
                val item = items.getJSONObject(index)
                val date = item.dateValue("date")!!
                require(dates.add(date))
                WorkDayRecord(
                    date = date,
                    workedHours = item.intValue("workedHours", 0..24),
                    plannedHours = item.intValue("plannedHours", 0..24),
                    note = item.textValue("note", 100_000),
                    tag = item.textValue("tag", 1_000),
                    updatedAt = item.longValue("updatedAt").also { require(it >= 0) }
                )
            }
            val s = root.getJSONObject("settings")
            val settings = AppSettings(
                initialBalanceHours = s.intValue("initialBalanceHours", -10_000_000..10_000_000),
                weeklyNormHours = s.intValue("weeklyNormHours", 1..168),
                defaultWeekdayPlanned = s.intValue("defaultWeekdayPlanned", 0..24),
                defaultWeekendPlanned = s.intValue("defaultWeekendPlanned", 0..24),
                eveningReminderEnabled = s.booleanValue("eveningReminderEnabled"),
                reminderHour = s.intValue("reminderHour", 0..23),
                reminderMinute = s.intValue("reminderMinute", 0..59),
                countdownEnabled = s.booleanValue("countdownEnabled"),
                vacationDate = s.dateValue("vacationDate", nullable = true),
                demobilizationDate = s.dateValue("demobilizationDate", nullable = true),
                snowEnabled = s.booleanValue("snowEnabled"),
                themeMode = if (s.has("themeMode")) ThemeMode.valueOf(s.textValue("themeMode", 16)) else ThemeMode.SYSTEM
            )
            return WorkHoursBackup(records, settings)
        } catch (e: UnsupportedBackupException) {
            throw e
        } catch (e: Exception) {
            throw InvalidBackupException()
        }
    }

    private fun JSONObject.longValue(key: String): Long {
        val value = get(key)
        require(value is Int || value is Long)
        return (value as Number).toLong()
    }

    private fun JSONObject.intValue(key: String, range: IntRange): Int {
        val value = longValue(key)
        require(value in range.first.toLong()..range.last.toLong())
        return value.toInt()
    }

    private fun JSONObject.textValue(key: String, maxLength: Int): String {
        val value = get(key)
        require(value is String && value.length <= maxLength)
        return value
    }

    private fun JSONObject.booleanValue(key: String): Boolean {
        val value = get(key)
        require(value is Boolean)
        return value
    }

    private fun JSONObject.dateValue(key: String, nullable: Boolean = false): String? {
        if (nullable && has(key) && isNull(key)) return null
        val value = textValue(key, 10)
        val date = LocalDate.parse(value)
        require(date.year in 1..9999 && date.toString() == value)
        return value
    }
}
