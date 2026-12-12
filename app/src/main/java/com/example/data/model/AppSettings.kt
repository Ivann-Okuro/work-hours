package com.example.data.model

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "app_settings")
data class AppSettings(
    @PrimaryKey val id: Int = 1,
    val initialBalanceHours: Int = 0,
    val weeklyNormHours: Int = 40,
    val defaultWeekdayPlanned: Int = 8,
    val defaultWeekendPlanned: Int = 0,
    val eveningReminderEnabled: Boolean = false,
    val reminderHour: Int = 20,
    val reminderMinute: Int = 0,
    val countdownEnabled: Boolean = false,
    val vacationDate: String? = null,
    val demobilizationDate: String? = null,
    val snowEnabled: Boolean = false,
    @ColumnInfo(defaultValue = "'SYSTEM'") val themeMode: ThemeMode = ThemeMode.SYSTEM
)
