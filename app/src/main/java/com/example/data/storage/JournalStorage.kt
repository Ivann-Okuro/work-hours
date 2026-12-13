package com.example.data.storage

import android.content.Context
import android.net.Uri
import androidx.core.net.toUri
import com.example.data.backup.BackupFiles
import com.example.data.backup.WorkHoursBackup
import com.example.data.model.AppSettings
import com.example.data.repository.WorkHoursRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.io.IOException
import java.security.MessageDigest

/** The folder grant belongs to this installation and never travels with an exported backup. */
enum class FolderIssue { UNAVAILABLE, CHANGED, INVALID }
data class FolderStatus(val tree: Uri? = null, val issue: FolderIssue? = null)
class FolderConflict(
    val tree: Uri,
    val settings: AppSettings,
    val revision: String,
    val count: Int,
    val matches: Int
) : Exception()
class InvalidJournal : Exception()
class FolderUnavailable(cause: Exception) : Exception(cause)

internal class JournalStorage(
    context: Context,
    private val repository: WorkHoursRepository,
    private val documents: JournalDocuments = TreeDocuments(context.contentResolver)
) {
    private val files = BackupFiles(context.contentResolver)
    private val location by lazy { context.getSharedPreferences("journal_location", Context.MODE_PRIVATE) }

    private data class Target(val tree: Uri, val revision: String)
    private data class Journal(val file: Uri, val bytes: ByteArray, val revision: String, val data: WorkHoursBackup)

    private fun target(): Target? {
        val tree = location.getString("tree", null) ?: return null
        return Target(tree.toUri(), location.getString("revision", null).orEmpty())
    }

    private fun remember(target: Target?) {
        // Finish persisting the new destination before relinquishing the old grant.
        val saved = location.edit()
            .putString("tree", target?.tree?.toString())
            .putString("revision", target?.revision)
            .commit()
        if (!saved) throw IOException("Cannot save journal location")
    }

    /** Run after a Room commit and on launch, including after an interrupted or offline save. */
    suspend fun sync(): FolderStatus = withContext(Dispatchers.IO) {
        lock.withLock {
            val active = target() ?: return@withLock FolderStatus()
            try {
                val local = repository.createBackup()
                val disk = readJournal(active.tree)
                when {
                    disk?.data == local -> {
                        if (disk.revision != active.revision) remember(Target(active.tree, disk.revision))
                    }
                    disk != null && disk.revision != active.revision ->
                        return@withLock FolderStatus(active.tree, FolderIssue.CHANGED)
                    else -> save(active.tree, disk, local) { revision -> remember(Target(active.tree, revision)) }
                }
                FolderStatus(active.tree)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                FolderStatus(active.tree, if (e is InvalidJournal) FolderIssue.INVALID else FolderIssue.UNAVAILABLE)
            }
        }
    }

    /** A different existing journal must be explicitly accepted, even if the picker was reopened. */
    suspend fun configure(
        tree: Uri?,
        settings: AppSettings,
        confirmedRevision: String? = null,
        merge: Boolean = false
    ): AppSettings = withContext(Dispatchers.IO) {
        lock.withLock {
            val active = target()
            if (tree == null) {
                repository.saveSettings(settings)
                if (active != null) {
                    remember(null)
                    release(active.tree)
                }
                return@withLock settings
            }
            var connected = false
            try {
                val disk = readJournal(tree)
                val current = repository.createBackup()
                val proposed = current.copy(settings = settings)
                val known = active?.tree == tree && active.revision == disk?.revision
                if (disk != null && !known && disk.data != current && disk.data != proposed && disk.revision != confirmedRevision) {
                    val dates = current.records.mapTo(mutableSetOf()) { it.date }
                    throw FolderConflict(tree, settings, disk.revision, disk.data.records.size, disk.data.records.count { it.date in dates })
                }
                val incoming = disk?.takeIf { merge && it.revision == confirmedRevision }?.data
                val next = if (incoming == null) proposed else {
                    val records = (current.records + incoming.records).associateBy { it.date }.toSortedMap()
                    WorkHoursBackup(records.values.toList(), incoming.settings)
                }
                documents.connect(tree)
                connected = true
                save(tree, disk, next) { revision ->
                    if (incoming == null) repository.saveSettings(settings) else repository.importBackup(incoming)
                    remember(Target(tree, revision))
                }
                if (active != null && active.tree != tree) release(active.tree)
                next.settings
            } catch (e: Exception) {
                if (connected && active?.tree != tree) release(tree)
                when (e) {
                    is CancellationException, is FolderConflict, is InvalidJournal -> throw e
                    else -> throw FolderUnavailable(e)
                }
            }
        }
    }

    private fun readJournal(tree: Uri): Journal? {
        val file = documents.find(tree) ?: return null
        val bytes = documents.read(file)
        val data = try { files.decode(bytes) } catch (e: Exception) { throw InvalidJournal() }
        return Journal(file, bytes, revision(bytes), data)
    }

    private suspend fun save(tree: Uri, old: Journal?, data: WorkHoursBackup, commit: suspend (String) -> Unit) {
        if (old?.data == data) return commit(old.revision)
        val bytes = files.encode(data)
        val file = old?.file ?: documents.create(tree)
        try {
            documents.write(file, bytes)
            if (!documents.read(file).contentEquals(bytes)) throw IOException("Incomplete journal write")
            commit(revision(bytes))
        } catch (e: Exception) {
            // SAF has no universal atomic replace. Keep Room available even if the provider goes away.
            runCatching { if (old == null) documents.delete(file) else documents.write(file, old.bytes) }
            throw e
        }
    }

    private fun release(tree: Uri) {
        runCatching { documents.release(tree) } // The grant may already have been revoked.
    }

    private fun revision(bytes: ByteArray): String = MessageDigest.getInstance("SHA-256").digest(bytes).toHexString()

    private companion object {
        val lock = Mutex()
    }
}
