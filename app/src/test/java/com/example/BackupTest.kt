package com.example

import android.content.Context
import android.net.Uri
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.backup.BackupCodec
import com.example.data.backup.BackupFiles
import com.example.data.backup.InvalidBackupException
import com.example.data.backup.UnsupportedBackupException
import com.example.data.backup.WorkHoursBackup
import com.example.data.database.AppDatabase
import com.example.data.model.AppSettings
import com.example.data.model.ThemeMode
import com.example.data.model.WorkDayRecord
import com.example.data.repository.WorkHoursRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withContext
import org.json.JSONObject
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class BackupTest {
    private val context = ApplicationProvider.getApplicationContext<Context>()
    private val fixture = WorkHoursBackup(
        listOf(WorkDayRecord("2026-12-12", 12, 8, "Репетиция ♪\nСнег ❄\tвечером", "концерт", 123456789)),
        AppSettings(initialBalanceHours = -15, eveningReminderEnabled = true, reminderHour = 21, reminderMinute = 35,
            countdownEnabled = true, vacationDate = "2027-02-01", demobilizationDate = "2028-12-12", snowEnabled = true,
            themeMode = ThemeMode.DARK)
    )

    @Test fun roundTripPreservesAllRecordAndSettingsFields() {
        assertEquals(fixture, BackupCodec.decode(BackupCodec.encode(fixture)))
        assertEquals(WorkHoursBackup(emptyList(), AppSettings()), BackupCodec.decode(BackupCodec.encode(WorkHoursBackup(emptyList(), AppSettings()))))
    }

    @Test fun rejectsTruncatedAndUnrelatedFiles() {
        listOf("", "{}", "[]", BackupCodec.encode(fixture).dropLast(5), BackupCodec.encode(fixture) + "broken").forEach {
            assertThrows(InvalidBackupException::class.java) { BackupCodec.decode(it) }
        }
    }

    @Test fun rejectsInvalidDatesHoursTypesAndDuplicateDays() {
        listOf<Pair<String, Any>>("date" to "2026-02-30", "workedHours" to 25, "plannedHours" to -1, "workedHours" to 1.5, "workedHours" to "8").forEach { (key, value) ->
            val json = JSONObject(BackupCodec.encode(fixture))
            json.getJSONArray("records").getJSONObject(0).put(key, value)
            assertThrows(InvalidBackupException::class.java) { BackupCodec.decode(json.toString()) }
        }
        val duplicate = JSONObject(BackupCodec.encode(fixture))
        duplicate.getJSONArray("records").put(duplicate.getJSONArray("records").getJSONObject(0))
        assertThrows(InvalidBackupException::class.java) { BackupCodec.decode(duplicate.toString()) }
    }

    @Test fun rejectsInvalidSettingsAndFutureFormat() {
        val invalid = JSONObject(BackupCodec.encode(fixture))
        invalid.getJSONObject("settings").put("weeklyNormHours", 0)
        assertThrows(InvalidBackupException::class.java) { BackupCodec.decode(invalid.toString()) }
        val future = JSONObject(BackupCodec.encode(fixture)).put("formatVersion", 2)
        assertThrows(UnsupportedBackupException::class.java) { BackupCodec.decode(future.toString()) }
    }

    @Test fun importsVersion12BackupWithoutThemeAndRejectsInvalidTheme() {
        val legacy = JSONObject(BackupCodec.encode(fixture))
        legacy.getJSONObject("settings").remove("themeMode")
        assertEquals(fixture.copy(settings = fixture.settings.copy(themeMode = ThemeMode.SYSTEM)), BackupCodec.decode(legacy.toString()))
        listOf<Any>("UNKNOWN", 1, JSONObject.NULL).forEach { value ->
            legacy.getJSONObject("settings").put("themeMode", value)
            assertThrows(InvalidBackupException::class.java) { BackupCodec.decode(legacy.toString()) }
        }
    }

    @Test fun restoresFromDocumentIntoFreshDatabaseAndSurvivesReopening() = runBlocking {
        val name = "backup-restore-test.db"
        context.deleteDatabase(name)
        val document = File(context.cacheDir, "work-hours-roundtrip.json")
        val files = BackupFiles(context.contentResolver)
        files.write(Uri.fromFile(document), fixture)
        val decoded = files.read(Uri.fromFile(document))
        fun open() = Room.databaseBuilder(context, AppDatabase::class.java, name).build()
        var db = open()
        try {
            WorkHoursRepository(db).importBackup(decoded)
            db.close()
            db = open()
            assertEquals(fixture, WorkHoursRepository(db).createBackup())
        } finally {
            db.close()
            context.deleteDatabase(name)
            document.delete()
        }
    }

    @Test fun importMergesDaysAndRestoresSettings() = runBlocking {
        val db = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java).build()
        try {
            val repo = WorkHoursRepository(db)
            repo.saveRecords(listOf(WorkDayRecord("2026-12-11", 8, 8), WorkDayRecord("2026-12-12", 0, 0)))
            repo.importBackup(fixture)
            val result = repo.createBackup()
            assertEquals(2, result.records.size)
            assertEquals(fixture.records.single(), result.records.single { it.date == "2026-12-12" })
            assertEquals(8, result.records.single { it.date == "2026-12-11" }.workedHours)
            assertEquals(fixture.settings, result.settings)
        } finally { db.close() }
    }

    @Test fun failedImportRollsBackAllWrites() = runBlocking {
        val db = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java).build()
        try {
            val repo = WorkHoursRepository(db)
            repo.saveRecord(WorkDayRecord("2026-12-10", 8, 8))
            repo.saveSettings(AppSettings(initialBalanceHours = 7))
            val before = repo.createBackup()
            withContext(Dispatchers.IO) {
                db.openHelper.writableDatabase.execSQL("""
                    CREATE TRIGGER fail_import BEFORE INSERT ON work_day_records
                    WHEN NEW.date = '2026-12-13' BEGIN SELECT RAISE(ABORT, 'forced failure'); END
                """.trimIndent())
            }
            var failed = false
            try { repo.importBackup(fixture.copy(records = fixture.records + WorkDayRecord("2026-12-13", 10, 0))) }
            catch (e: Exception) { failed = true }
            assertTrue(failed)
            assertEquals(before, repo.createBackup())
        } finally { db.close() }
    }

    @Test fun migrationFromPrototypeKeepsOldRecordsAndSettings() = runBlocking {
        val name = "work-hours-migration-test.db"
        context.deleteDatabase(name)
        withContext(Dispatchers.IO) {
            context.openOrCreateDatabase(name, 0, null).use { old ->
                old.execSQL("CREATE TABLE work_day_records (date TEXT NOT NULL PRIMARY KEY, workedHours INTEGER NOT NULL, plannedHours INTEGER NOT NULL, note TEXT NOT NULL, tag TEXT NOT NULL, updatedAt INTEGER NOT NULL)")
                old.execSQL("CREATE TABLE app_settings (id INTEGER NOT NULL PRIMARY KEY, initialBalanceHours INTEGER NOT NULL, weeklyNormHours INTEGER NOT NULL, defaultWeekdayPlanned INTEGER NOT NULL, defaultWeekendPlanned INTEGER NOT NULL, eveningReminderEnabled INTEGER NOT NULL, reminderHour INTEGER NOT NULL, reminderMinute INTEGER NOT NULL)")
                old.execSQL("INSERT INTO work_day_records VALUES ('2026-12-12', 12, 8, 'Концерт', 'music', 123)")
                old.execSQL("INSERT INTO app_settings VALUES (1, 17, 40, 8, 0, 1, 21, 30)")
                old.version = 2
            }
        }
        val db = Room.databaseBuilder(context, AppDatabase::class.java, name).addMigrations(AppDatabase.MIGRATION_2_3, AppDatabase.MIGRATION_3_4).build()
        try {
            val result = WorkHoursRepository(db).createBackup()
            assertEquals(listOf(WorkDayRecord("2026-12-12", 12, 8, "Концерт", "music", 123)), result.records)
            assertEquals(AppSettings(initialBalanceHours = 17, eveningReminderEnabled = true, reminderHour = 21, reminderMinute = 30), result.settings)
        } finally { db.close(); context.deleteDatabase(name) }
    }

    @Test fun updateFromVersion12KeepsEveryRecordAndSettingAndPersistsTheme() = runBlocking {
        val name = "work-hours-12-theme-migration.db"
        context.deleteDatabase(name)
        withContext(Dispatchers.IO) {
            context.openOrCreateDatabase(name, 0, null).use { old ->
                old.execSQL("CREATE TABLE work_day_records (date TEXT NOT NULL PRIMARY KEY, workedHours INTEGER NOT NULL, plannedHours INTEGER NOT NULL, note TEXT NOT NULL, tag TEXT NOT NULL, updatedAt INTEGER NOT NULL)")
                old.execSQL("CREATE TABLE app_settings (id INTEGER NOT NULL PRIMARY KEY, initialBalanceHours INTEGER NOT NULL, weeklyNormHours INTEGER NOT NULL, defaultWeekdayPlanned INTEGER NOT NULL, defaultWeekendPlanned INTEGER NOT NULL, eveningReminderEnabled INTEGER NOT NULL, reminderHour INTEGER NOT NULL, reminderMinute INTEGER NOT NULL, countdownEnabled INTEGER NOT NULL, vacationDate TEXT, demobilizationDate TEXT, snowEnabled INTEGER NOT NULL)")
                old.execSQL("INSERT INTO work_day_records VALUES ('2026-12-12', 12, 8, ?, 'концерт', 123456789)", arrayOf(fixture.records.single().note))
                old.execSQL("INSERT INTO app_settings VALUES (1, -15, 40, 8, 0, 1, 21, 35, 1, '2027-02-01', '2028-12-12', 1)")
                old.version = 3
            }
        }
        fun open() = Room.databaseBuilder(context, AppDatabase::class.java, name).addMigrations(AppDatabase.MIGRATION_3_4).build()
        var db = open()
        try {
            assertEquals(fixture.copy(settings = fixture.settings.copy(themeMode = ThemeMode.SYSTEM)), WorkHoursRepository(db).createBackup())
            WorkHoursRepository(db).saveSettings(fixture.settings)
            db.close()
            db = open()
            assertEquals(fixture, WorkHoursRepository(db).createBackup())
        } finally { db.close(); context.deleteDatabase(name) }
    }
}
