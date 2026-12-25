package com.vibecomics.app.data

import android.content.Context
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * File-level backup of all user data (library, progress, bookmarks, stats, notes, online
 * favourites, preferences). A backup is a folder under the app's external files directory
 * so the user can copy it off the device. Restoring copies the files back; the app needs a
 * restart to reload them.
 */
object BackupManager {
    private fun root(context: Context): File =
        File(context.getExternalFilesDir(null) ?: context.filesDir, "backup")

    fun backup(context: Context): File? = runCatching {
        val stamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date())
        val dir = File(root(context), "backup_$stamp").apply { mkdirs() }
        context.filesDir.listFiles()
            ?.filter { it.isFile && it.extension == "json" && it.name != "notes_export.json" }
            ?.forEach { file -> runCatching { file.copyTo(File(dir, "files_${file.name}"), overwrite = true) } }
        val prefsDir = File(context.applicationContext.dataDir, "shared_prefs")
        prefsDir.listFiles()
            ?.filter { it.isFile && it.extension == "xml" }
            ?.forEach { file -> runCatching { file.copyTo(File(dir, "prefs_${file.name}"), overwrite = true) } }
        dir
    }.getOrNull()

    fun latest(context: Context): File? = runCatching {
        root(context).listFiles()
            ?.filter { it.isDirectory && it.name.startsWith("backup_") }
            ?.maxByOrNull { it.name }
    }.getOrNull()

    fun restore(context: Context): File? = runCatching {
        val dir = latest(context) ?: return null
        val prefsDir = File(context.applicationContext.dataDir, "shared_prefs").apply { mkdirs() }
        dir.listFiles()?.forEach { file ->
            if (!file.isFile) return@forEach
            when {
                file.name.startsWith("files_") ->
                    file.copyTo(File(context.filesDir, file.name.removePrefix("files_")), overwrite = true)
                file.name.startsWith("prefs_") ->
                    file.copyTo(File(prefsDir, file.name.removePrefix("prefs_")), overwrite = true)
            }
        }
        dir
    }.getOrNull()
}
