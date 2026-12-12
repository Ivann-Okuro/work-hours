package com.example.data.model

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "work_day_records")
data class WorkDayRecord(
    @PrimaryKey val date: String, // format: "yyyy-MM-dd"
    val workedHours: Int,
    val plannedHours: Int,
    val note: String = "",
    val tag: String = "",
    val updatedAt: Long = System.currentTimeMillis()
) {
    val delta: Int
        get() = workedHours - plannedHours

    val isRealDayOff: Boolean
        get() = workedHours == 0
}
