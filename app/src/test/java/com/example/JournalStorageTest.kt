package com.example

import android.content.Context
import android.net.Uri
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.backup.BackupCodec
import com.example.data.backup.WorkHoursBackup
import com.example.data.database.AppDatabase
import com.example.data.model.AppSettings
import com.example.data.model.WorkDayRecord
import com.example.data.repository.WorkHoursRepository
import com.example.data.storage.FolderConflict
import com.example.data.storage.FolderIssue
import com.example.data.storage.FolderStatus
import com.example.data.storage.FolderUnavailable
import com.example.data.storage.InvalidJournal
import com.example.data.storage.JournalDocuments
import com.example.data.storage.JournalStorage
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class JournalStorageTest {
    private val context = ApplicationProvider.getApplicationContext<Context>()
    private val db = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java).build()
    private val repo = WorkHoursRepository(db)
    private val provider = TestDocuments()
    private val storage = JournalStorage(context, repo, provider)
    private val folder = Uri.parse("content://documents/tree/first")
    private val second = Uri.parse("content://documents/tree/second")
    private val shift = WorkDayRecord("2026-12-01", 6, 8, "Первая смена")
    private val settings = AppSettings(initialBalanceHours = 5, vacationDate = "2027-03-05")

    @After fun close() = db.close()

    @Test fun switchingFoldersCarriesAllDataAndDisconnectLeavesOldFileIntact() = runBlocking {
        repo.saveRecord(shift)
        assertEquals(FolderStatus(), storage.sync())
        assertTrue(provider.files.isEmpty())
        storage.configure(folder, settings)
        assertEquals(WorkHoursBackup(listOf(shift), settings), provider.backup(folder))
        val reopened = JournalStorage(context, repo, provider)
        repo.saveRecord(shift.copy(workedHours = 8))
        assertEquals(FolderStatus(folder), reopened.sync())
        assertEquals(repo.createBackup(), provider.backup(folder))
        val old = provider.files.getValue(folder)
        reopened.configure(second, settings)
        assertEquals(setOf(second), provider.grants)
        repo.deleteRecord(shift.date)
        assertEquals(FolderStatus(second), reopened.sync())
        assertEquals(WorkHoursBackup(emptyList(), settings), provider.backup(second))
        assertArrayEquals(old, provider.files[folder])
        reopened.configure(null, settings)
        assertTrue(provider.grants.isEmpty())
        repo.saveRecord(shift)
        assertEquals(FolderStatus(), storage.sync())
        assertTrue(provider.backup(second).records.isEmpty())
        assertEquals(shift, repo.createBackup().records.single())
    }

    @Test fun lostAccessKeepsLocalChangesAndNextLaunchCatchesUp() = runBlocking {
        storage.configure(folder, settings)
        provider.offline = true
        repo.importBackup(WorkHoursBackup(listOf(shift), settings.copy(snowEnabled = true)))
        assertEquals(FolderIssue.UNAVAILABLE, storage.sync().issue)
        assertEquals(shift, repo.createBackup().records.single())
        provider.offline = false
        assertEquals(FolderStatus(folder), JournalStorage(context, repo, provider).sync())
        assertEquals(repo.createBackup(), provider.backup(folder))
    }

    @Test fun invalidFileAndPartialWritesDoNotSwitchFoldersOrLoseTheLastGoodJournal() = runBlocking {
        storage.configure(folder, settings)
        val old = provider.files.getValue(folder)
        repo.saveRecord(shift)
        provider.truncateNextWrite = true
        assertEquals(FolderIssue.UNAVAILABLE, storage.sync().issue)
        assertArrayEquals(old, provider.files[folder])
        provider.truncateNextWrite = true
        assertTrue(runCatching { storage.configure(second, AppSettings()) }.exceptionOrNull() is FolderUnavailable)
        assertFalse(provider.files.containsKey(second))
        provider.files[second] = "another file".toByteArray()
        assertTrue(runCatching { storage.configure(second, AppSettings()) }.exceptionOrNull() is InvalidJournal)
        assertEquals("another file", provider.read(second).decodeToString())
        assertEquals(setOf(folder), provider.grants)
        assertEquals(FolderStatus(folder), storage.sync())
        assertEquals(WorkHoursBackup(listOf(shift), settings), provider.backup(folder))
    }

    @Test fun changedFileNeedsFreshConfirmationAndMergeKeepsDaysFromBothSources() = runBlocking {
        val local = shift.copy(date = "2026-12-02")
        repo.saveRecords(listOf(shift, local))
        storage.configure(folder, settings)
        val incoming = WorkHoursBackup(listOf(shift.copy(workedHours = 12)), AppSettings())
        provider.files[folder] = BackupCodec.encode(incoming).toByteArray()
        assertEquals(FolderIssue.CHANGED, storage.sync().issue)
        val conflict = runCatching { storage.configure(folder, settings) }.exceptionOrNull() as FolderConflict
        assertEquals(1, conflict.matches)
        assertEquals(incoming, provider.backup(folder))
        assertEquals(shift, repo.getRecordByDateSync(shift.date))
        val newest = incoming.copy(records = incoming.records + shift.copy(date = "2026-12-03"))
        provider.files[folder] = BackupCodec.encode(newest).toByteArray()
        val retry = runCatching { storage.configure(folder, settings, conflict.revision) }.exceptionOrNull() as FolderConflict
        assertEquals(2, retry.count)
        storage.configure(folder, settings, retry.revision, merge = true)
        val result = repo.createBackup()
        assertEquals(provider.backup(folder), result)
        assertEquals(listOf(12, 6, 6), result.records.map { it.workedHours })
        assertEquals(newest.settings, result.settings)
    }

    @Test fun replacingExistingJournalRequiresConsentAndPreservesAppliedSettings() = runBlocking {
        val other = WorkHoursBackup(listOf(shift), AppSettings())
        provider.files[folder] = BackupCodec.encode(other).toByteArray()
        val conflict = runCatching { storage.configure(folder, settings) }.exceptionOrNull() as FolderConflict
        assertTrue(provider.grants.isEmpty())
        assertEquals(other, provider.backup(folder))
        storage.configure(folder, settings, conflict.revision)
        assertEquals(WorkHoursBackup(emptyList(), settings), provider.backup(folder))
        assertEquals(repo.createBackup(), provider.backup(folder))
    }

    private class TestDocuments : JournalDocuments {
        val files = mutableMapOf<Uri, ByteArray>()
        val grants = mutableSetOf<Uri>()
        var offline = false
        var truncateNextWrite = false
        fun backup(tree: Uri) = BackupCodec.decode(files.getValue(tree).decodeToString())
        override fun connect(tree: Uri) { grants.add(tree) }
        override fun release(tree: Uri) { grants.remove(tree) }
        override fun find(tree: Uri): Uri? {
            if (offline) throw SecurityException()
            return tree.takeIf { it in files }
        }
        override fun create(tree: Uri) = tree.also { files[it] = byteArrayOf() }
        override fun read(file: Uri) = files.getValue(file)
        override fun write(file: Uri, bytes: ByteArray) {
            files[file] = if (truncateNextWrite) bytes.copyOf(5) else bytes
            truncateNextWrite = false
        }
        override fun delete(file: Uri) { files.remove(file) }
    }
}
