package com.example.data.repository

import com.example.data.dao.AppSettingsDao
import com.example.data.dao.WorkDayDao
import com.example.data.model.AppSettings
import com.example.data.model.WorkDayRecord
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class WorkHoursRepository(
    private val workDayDao: WorkDayDao,
    private val appSettingsDao: AppSettingsDao
) {
    val allRecords: Flow<List<WorkDayRecord>> = workDayDao.getAllRecords()

    val settings: Flow<AppSettings> = appSettingsDao.getSettings().map {
        it ?: AppSettings()
    }

    fun getRecordByDate(date: String): Flow<WorkDayRecord?> = workDayDao.getRecordByDate(date)

    suspend fun getRecordByDateSync(date: String): WorkDayRecord? = workDayDao.getRecordByDateSync(date)

    fun getRecordsBetween(startDate: String, endDate: String): Flow<List<WorkDayRecord>> =
        workDayDao.getRecordsBetween(startDate, endDate)

    suspend fun saveRecord(record: WorkDayRecord) {
        workDayDao.insertOrUpdate(record)
    }

    suspend fun saveRecords(records: List<WorkDayRecord>) {
        workDayDao.insertAll(records)
    }

    suspend fun deleteRecord(date: String) {
        workDayDao.deleteByDate(date)
    }

    suspend fun getSettingsSync(): AppSettings {
        return appSettingsDao.getSettingsSync() ?: AppSettings()
    }

    suspend fun saveSettings(settings: AppSettings) {
        appSettingsDao.insertOrUpdate(settings)
    }
}
