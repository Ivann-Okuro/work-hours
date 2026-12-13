package com.example.data.backup

import android.content.ContentResolver
import android.net.Uri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.io.IOException
import java.nio.ByteBuffer
import java.nio.charset.CodingErrorAction

class BackupFiles(private val resolver: ContentResolver) {
    suspend fun write(uri: Uri, backup: WorkHoursBackup) = withContext(Dispatchers.IO) {
        writeBytes(uri, encode(backup))
    }

    internal fun encode(backup: WorkHoursBackup): ByteArray {
        val bytes = BackupCodec.encode(backup).toByteArray(Charsets.UTF_8)
        if (bytes.size > BackupCodec.MAX_BYTES) throw BackupTooLargeException()
        return bytes
    }

    internal fun writeBytes(uri: Uri, bytes: ByteArray) {
        resolver.openOutputStream(uri, "wt")?.use { it.write(bytes) }
            ?: throw IOException("Cannot open backup for writing")
    }

    suspend fun read(uri: Uri): WorkHoursBackup = withContext(Dispatchers.IO) {
        decode(readBytes(uri))
    }

    internal fun readBytes(uri: Uri): ByteArray =
        resolver.openInputStream(uri)?.use { input ->
            val output = ByteArrayOutputStream()
            val buffer = ByteArray(8192)
            while (true) {
                val count = input.read(buffer)
                if (count < 0) break
                if (output.size() + count > BackupCodec.MAX_BYTES) throw BackupTooLargeException()
                output.write(buffer, 0, count)
            }
            output.toByteArray()
        } ?: throw IOException("Cannot open backup for reading")

    internal fun decode(bytes: ByteArray): WorkHoursBackup {
        val text = try {
            Charsets.UTF_8.newDecoder().onMalformedInput(CodingErrorAction.REPORT)
                .decode(ByteBuffer.wrap(bytes)).toString()
        } catch (e: Exception) {
            throw InvalidBackupException()
        }
        return BackupCodec.decode(text)
    }
}
