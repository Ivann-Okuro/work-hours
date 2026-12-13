package com.example.data.storage

import android.content.ContentResolver
import android.content.Intent
import android.net.Uri
import android.provider.DocumentsContract
import android.provider.DocumentsContract.Document
import com.example.data.backup.BackupFiles
import java.io.IOException

/** All URIs used for automatic saves must belong to the selected tree. */
internal interface JournalDocuments {
    fun connect(tree: Uri)
    fun release(tree: Uri)
    fun find(tree: Uri): Uri?
    fun create(tree: Uri): Uri
    fun read(file: Uri): ByteArray
    fun write(file: Uri, bytes: ByteArray)
    fun delete(file: Uri)
}

internal class TreeDocuments(private val resolver: ContentResolver) : JournalDocuments {
    private val files = BackupFiles(resolver)
    private val flags = Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION

    override fun connect(tree: Uri) = resolver.takePersistableUriPermission(tree, flags)
    override fun release(tree: Uri) = resolver.releasePersistableUriPermission(tree, flags)

    override fun find(tree: Uri): Uri? {
        val children = DocumentsContract.buildChildDocumentsUriUsingTree(tree, DocumentsContract.getTreeDocumentId(tree))
        val columns = arrayOf(Document.COLUMN_DOCUMENT_ID, Document.COLUMN_DISPLAY_NAME)
        val cursor = resolver.query(children, columns, null, null, null) ?: throw IOException()
        return cursor.use {
            if (it.extras.getBoolean(DocumentsContract.EXTRA_LOADING)) throw IOException()
            var result: Uri? = null
            while (it.moveToNext()) {
                if (it.getString(1) == FILE_NAME) {
                    if (result != null) throw IOException("Duplicate journal names")
                    result = DocumentsContract.buildDocumentUriUsingTree(tree, it.getString(0))
                }
            }
            result
        }
    }

    override fun create(tree: Uri): Uri {
        val parent = DocumentsContract.buildDocumentUriUsingTree(tree, DocumentsContract.getTreeDocumentId(tree))
        val file = DocumentsContract.createDocument(resolver, parent, "application/json", FILE_NAME) ?: throw IOException()
        try {
            // Providers may choose another name if a file appeared during selection.
            if (find(tree) != file) throw IOException("Unexpected journal name")
            return file
        } catch (e: Exception) {
            runCatching { delete(file) }
            throw e
        }
    }

    override fun read(file: Uri) = files.readBytes(file)
    override fun write(file: Uri, bytes: ByteArray) = files.writeBytes(file, bytes)
    override fun delete(file: Uri) {
        DocumentsContract.deleteDocument(resolver, file)
    }

    private companion object {
        const val FILE_NAME = "work-hours.json"
    }
}
