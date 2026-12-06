package com.mewori.app.core.util

import android.content.Context
import android.content.Intent
import android.net.Uri
import com.mewori.app.data.local.db.MeworiDatabase
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.BufferedInputStream
import java.io.BufferedOutputStream
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream

object BackupManager {

    private const val DB_ENTRY = "db/mewori.db"
    private const val PREFS_ENTRY = "datastore/mewori_preferences.preferences_pb"
    private val MEDIA_FOLDERS = listOf("page_images", "note_media", "voice_notes")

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

            ZipOutputStream(BufferedOutputStream(outStream)).use { zip ->
                val dbFile = context.getDatabasePath(MeworiDatabase.DATABASE_NAME)
                if (dbFile.exists()) {
                    addFileToZip(zip, dbFile, DB_ENTRY)
                }

                val prefsFile = File(context.filesDir, "datastore/mewori_preferences.preferences_pb")
                if (prefsFile.exists()) {
                    addFileToZip(zip, prefsFile, PREFS_ENTRY)
                }

                MEDIA_FOLDERS.forEach { folderName ->
                    val folder = File(context.filesDir, folderName)
                    if (folder.exists() && folder.isDirectory) {
                        folder.listFiles()?.forEach { child ->
                            if (child.isFile) {
                                addFileToZip(zip, child, "media/$folderName/${child.name}")
                            }
                        }
                    }
                }
            }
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
                val canonicalStaging = stagingDir.canonicalPath

                ZipInputStream(BufferedInputStream(inStream)).use { zip ->
                    var entry = zip.nextEntry
                    while (entry != null) {
                        if (!entry.isDirectory) {
                            val outFile = File(stagingDir, entry.name)
                            if (!outFile.canonicalPath.startsWith(canonicalStaging + File.separator)) {
                                throw SecurityException("Invalid zip entry path")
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

                val restoredDb = File(stagingDir, DB_ENTRY)
                if (!restoredDb.exists() || restoredDb.length() == 0L) {
                    return@withContext false
                }

                database.close()

                val targetDb = context.getDatabasePath(MeworiDatabase.DATABASE_NAME)
                targetDb.parentFile?.mkdirs()
                File("${targetDb.absolutePath}-wal").delete()
                File("${targetDb.absolutePath}-shm").delete()
                restoredDb.copyTo(targetDb, overwrite = true)

                val restoredPrefs = File(stagingDir, PREFS_ENTRY)
                if (restoredPrefs.exists()) {
                    val targetPrefs = File(context.filesDir, "datastore/mewori_preferences.preferences_pb")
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
                true
            } finally {
                stagingDir.deleteRecursively()
            }
        }.getOrDefault(false)
    }

    fun restartApp(context: Context) {
        val launchIntent = context.packageManager.getLaunchIntentForPackage(context.packageName)
            ?: return
        val restartIntent = Intent.makeRestartActivityTask(launchIntent.component)
        context.startActivity(restartIntent)
        Runtime.getRuntime().exit(0)
    }

    private fun addFileToZip(zip: ZipOutputStream, file: File, entryName: String) {
        zip.putNextEntry(ZipEntry(entryName))
        FileInputStream(file).use { input ->
            input.copyTo(zip)
        }
        zip.closeEntry()
    }
}
