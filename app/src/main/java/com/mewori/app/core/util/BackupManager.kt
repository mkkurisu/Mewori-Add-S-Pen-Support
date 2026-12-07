package com.mewori.app.core.util

import android.content.Context
import android.content.Intent
import android.net.Uri
import com.mewori.app.BuildConfig
import com.mewori.app.data.local.db.MeworiDatabase
import com.mewori.app.feature.widget.MeworiWidgetProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.io.BufferedInputStream
import java.io.BufferedOutputStream
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.io.InputStream
import java.io.OutputStream
import java.io.PushbackInputStream
import java.security.MessageDigest
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream

@Serializable
data class MeworiBackupManifest(
    val formatVersion: Int = 1,
    val appVersionName: String = "",
    val appVersionCode: Int = 0,
    val dbSchemaVersion: Int = 14,
    val createdAtMillis: Long = System.currentTimeMillis(),
    val dbSha256: String = "",
    val mediaCount: Int = 0,
)

object BackupManager {

    const val BACKUP_EXTENSION = "mewori"
    const val BACKUP_MIME_TYPE = "application/octet-stream"

    internal val MAGIC_HEADER = byteArrayOf(
        'M'.code.toByte(),
        'E'.code.toByte(),
        'W'.code.toByte(),
        'O'.code.toByte(),
        'R'.code.toByte(),
        'I'.code.toByte(),
        0x00,
        0x01,
    )

    private val SQLITE_MAGIC = "SQLite format 3\u0000".toByteArray(Charsets.US_ASCII)

    internal const val MANIFEST_ENTRY = "manifest.json"
    internal const val DB_ENTRY = "db/mewori.db"
    internal const val PREFS_ENTRY = "datastore/mewori_preferences.preferences_pb"
    internal val MEDIA_FOLDERS = listOf("page_images", "note_media", "voice_notes")

    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
        prettyPrint = true
    }

    suspend fun exportBackup(
        context: Context,
        database: MeworiDatabase,
        destinationUri: Uri,
    ): Boolean = withContext(Dispatchers.IO) {
        runCatching {
            database.openHelper.writableDatabase.query("PRAGMA wal_checkpoint(FULL)").use { cursor ->
                cursor.moveToFirst()
            }

            val outStream = context.contentResolver.openOutputStream(destinationUri)
                ?: return@withContext false

            val dbFile = context.getDatabasePath(MeworiDatabase.DATABASE_NAME)
            val prefsFile = File(context.filesDir, PREFS_ENTRY)
            val mediaFiles = collectMediaFiles(context.filesDir)
            val dbHash = if (dbFile.exists()) sha256Hex(dbFile) else ""

            val manifest = MeworiBackupManifest(
                formatVersion = 1,
                appVersionName = BuildConfig.VERSION_NAME,
                appVersionCode = BuildConfig.VERSION_CODE,
                dbSchemaVersion = 17,
                createdAtMillis = System.currentTimeMillis(),
                dbSha256 = dbHash,
                mediaCount = mediaFiles.size,
            )

            writeMeworiArchive(
                outputStream = outStream,
                manifest = manifest,
                dbFile = dbFile.takeIf { it.exists() },
                prefsFile = prefsFile.takeIf { it.exists() },
                mediaEntries = mediaFiles,
            )
            true
        }.getOrDefault(false)
    }

    suspend fun importBackup(
        context: Context,
        database: MeworiDatabase,
        sourceUri: Uri,
    ): Boolean = withContext(Dispatchers.IO) {
        runCatching {
            val stagingDir = File(context.cacheDir, "mewori_restore_${System.currentTimeMillis()}")
            stagingDir.mkdirs()

            try {
                val inStream = context.contentResolver.openInputStream(sourceUri)
                    ?: return@withContext false

                if (!extractAndVerifyArchive(inStream, stagingDir)) {
                    return@withContext false
                }

                val restoredDb = File(stagingDir, DB_ENTRY)
                database.close()

                val targetDb = context.getDatabasePath(MeworiDatabase.DATABASE_NAME)
                targetDb.parentFile?.mkdirs()
                File("${targetDb.absolutePath}-wal").delete()
                File("${targetDb.absolutePath}-shm").delete()
                restoredDb.copyTo(targetDb, overwrite = true)

                val restoredPrefs = File(stagingDir, PREFS_ENTRY)
                if (restoredPrefs.exists()) {
                    val targetPrefs = File(context.filesDir, PREFS_ENTRY)
                    targetPrefs.parentFile?.mkdirs()
                    restoredPrefs.copyTo(targetPrefs, overwrite = true)
                    ThemePrefsCache.clear(context)
                }

                MEDIA_FOLDERS.forEach { folderName ->
                    val destFolder = File(context.filesDir, folderName)
                    if (destFolder.exists()) {
                        destFolder.deleteRecursively()
                    }
                    val srcFolder = File(stagingDir, "media/$folderName")
                    if (srcFolder.exists() && srcFolder.isDirectory) {
                        destFolder.mkdirs()
                        srcFolder.listFiles()?.forEach { child ->
                            if (child.isFile) {
                                child.copyTo(File(destFolder, child.name), overwrite = true)
                            }
                        }
                    }
                }
                markAlarmsNeedReschedule(context)
                MeworiWidgetProvider.requestUpdate(context)
                true
            } finally {
                stagingDir.deleteRecursively()
            }
        }.getOrDefault(false)
    }

    internal fun writeMeworiArchive(
        outputStream: OutputStream,
        manifest: MeworiBackupManifest,
        dbFile: File?,
        prefsFile: File?,
        mediaEntries: List<Pair<String, File>>,
    ) {
        BufferedOutputStream(outputStream).use { buffered ->
            buffered.write(MAGIC_HEADER)
            ZipOutputStream(buffered).use { zip ->
                val manifestBytes = json.encodeToString(manifest).toByteArray(Charsets.UTF_8)
                zip.putNextEntry(ZipEntry(MANIFEST_ENTRY))
                zip.write(manifestBytes)
                zip.closeEntry()

                if (dbFile != null && dbFile.exists()) {
                    addFileToZip(zip, dbFile, DB_ENTRY)
                }
                if (prefsFile != null && prefsFile.exists()) {
                    addFileToZip(zip, prefsFile, PREFS_ENTRY)
                }
                mediaEntries.forEach { (entryName, file) ->
                    if (file.isFile) {
                        addFileToZip(zip, file, entryName)
                    }
                }
            }
        }
    }

    internal fun extractAndVerifyArchive(
        inputStream: InputStream,
        stagingDir: File,
    ): Boolean {
        val canonicalStaging = stagingDir.canonicalPath
        PushbackInputStream(BufferedInputStream(inputStream), MAGIC_HEADER.size).use { pushback ->
            val header = ByteArray(MAGIC_HEADER.size)
            val readCount = readFully(pushback, header)
            if (readCount < 4) return false

            val isMeworiFormat = readCount == MAGIC_HEADER.size && header.contentEquals(MAGIC_HEADER)
            val isLegacyZip = header[0] == 'P'.code.toByte() && header[1] == 'K'.code.toByte()

            if (!isMeworiFormat) {
                if (!isLegacyZip) return false
                pushback.unread(header, 0, readCount)
            }

            ZipInputStream(pushback).use { zip ->
                var entry = zip.nextEntry
                while (entry != null) {
                    if (!entry.isDirectory) {
                        val outFile = File(stagingDir, entry.name)
                        if (!outFile.canonicalPath.startsWith(canonicalStaging + File.separator)) {
                            throw SecurityException("Invalid archive entry path")
                        }
                        outFile.parentFile?.mkdirs()
                        FileOutputStream(outFile).use { fos ->
                            zip.copyTo(fos)
                        }
                    }
                    zip.closeEntry()
                    entry = zip.nextEntry
                }
            }
        }

        val restoredDb = File(stagingDir, DB_ENTRY)
        if (!restoredDb.exists() || restoredDb.length() < SQLITE_MAGIC.size) {
            return false
        }
        val dbHeader = ByteArray(SQLITE_MAGIC.size)
        FileInputStream(restoredDb).use { fis ->
            if (readFully(fis, dbHeader) < SQLITE_MAGIC.size || !dbHeader.contentEquals(SQLITE_MAGIC)) {
                return false
            }
        }

        val manifestFile = File(stagingDir, MANIFEST_ENTRY)
        if (manifestFile.exists()) {
            val manifest = runCatching {
                json.decodeFromString<MeworiBackupManifest>(manifestFile.readText(Charsets.UTF_8))
            }.getOrNull() ?: return false
            if (manifest.dbSha256.isNotBlank()) {
                val actualHash = sha256Hex(restoredDb)
                if (!actualHash.equals(manifest.dbSha256, ignoreCase = true)) {
                    return false
                }
            }
        }
        return true
    }

    private const val RESTORE_FLAGS_PREFS = "mewori_restore_flags"
    private const val KEY_RESCHEDULE_ALARMS = "reschedule_alarms_on_start"

    fun markAlarmsNeedReschedule(context: Context) {
        context.getSharedPreferences(RESTORE_FLAGS_PREFS, Context.MODE_PRIVATE)
            .edit()
            .putBoolean(KEY_RESCHEDULE_ALARMS, true)
            .commit()
    }

    fun consumeAlarmsNeedReschedule(context: Context): Boolean {
        val prefs = context.getSharedPreferences(RESTORE_FLAGS_PREFS, Context.MODE_PRIVATE)
        if (!prefs.getBoolean(KEY_RESCHEDULE_ALARMS, false)) return false
        prefs.edit().putBoolean(KEY_RESCHEDULE_ALARMS, false).apply()
        return true
    }

    fun restartApp(context: Context) {
        val launchIntent = context.packageManager.getLaunchIntentForPackage(context.packageName)
            ?: return
        val restartIntent = Intent.makeRestartActivityTask(launchIntent.component)
        context.startActivity(restartIntent)
        Runtime.getRuntime().exit(0)
    }

    private fun collectMediaFiles(filesDir: File): List<Pair<String, File>> {
        val result = mutableListOf<Pair<String, File>>()
        MEDIA_FOLDERS.forEach { folderName ->
            val folder = File(filesDir, folderName)
            if (folder.exists() && folder.isDirectory) {
                folder.listFiles()?.forEach { child ->
                    if (child.isFile) {
                        result += "media/$folderName/${child.name}" to child
                    }
                }
            }
        }
        return result
    }

    internal fun sha256Hex(file: File): String {
        val digest = MessageDigest.getInstance("SHA-256")
        FileInputStream(file).use { input ->
            val buffer = ByteArray(8192)
            while (true) {
                val count = input.read(buffer)
                if (count <= 0) break
                digest.update(buffer, 0, count)
            }
        }
        return digest.digest().joinToString("") { "%02x".format(it) }
    }

    private fun readFully(stream: InputStream, target: ByteArray): Int {
        var total = 0
        while (total < target.size) {
            val read = stream.read(target, total, target.size - total)
            if (read == -1) break
            total += read
        }
        return total
    }

    private fun addFileToZip(zip: ZipOutputStream, file: File, entryName: String) {
        zip.putNextEntry(ZipEntry(entryName))
        FileInputStream(file).use { input ->
            input.copyTo(zip)
        }
        zip.closeEntry()
    }
}
