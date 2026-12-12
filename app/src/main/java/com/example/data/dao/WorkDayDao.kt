package com.example.data.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.example.data.model.WorkDayRecord
import kotlinx.coroutines.flow.Flow

@Dao
interface WorkDayDao {
    @Query("SELECT * FROM work_day_records ORDER BY date ASC")
    suspend fun getAllRecordsSync(): List<WorkDayRecord>

    @Query("SELECT * FROM work_day_records ORDER BY date DESC")
    fun getAllRecords(): Flow<List<WorkDayRecord>>

    @Query("SELECT * FROM work_day_records WHERE date = :date LIMIT 1")
    fun getRecordByDate(date: String): Flow<WorkDayRecord?>

    @Query("SELECT * FROM work_day_records WHERE date = :date LIMIT 1")
    suspend fun getRecordByDateSync(date: String): WorkDayRecord?

    @Query("SELECT * FROM work_day_records WHERE date >= :startDate AND date <= :endDate ORDER BY date ASC")
    fun getRecordsBetween(startDate: String, endDate: String): Flow<List<WorkDayRecord>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertOrUpdate(record: WorkDayRecord)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(records: List<WorkDayRecord>)

    @Query("DELETE FROM work_day_records WHERE date = :date")
    suspend fun deleteByDate(date: String)

    @Query("DELETE FROM work_day_records")
    suspend fun clearAll()
}
