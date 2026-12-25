package com.vibecomics.app.data

import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import androidx.core.content.FileProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream

/** Zero-permission panel export helper: saves via MediaStore on API 29+ and shares via FileProvider. */
object PanelExport {

    private fun safeFileName(raw: String): String {
        val cleaned = raw.replace(Regex("[^A-Za-z0-9._-]"), "_").trim('_').take(48)
        return cleaned.ifBlank { "panel" } + "_${System.currentTimeMillis()}.jpg"
    }

    suspend fun saveToGallery(context: Context, bitmap: Bitmap, title: String): Boolean =
        withContext(Dispatchers.IO) {
            if (bitmap.isRecycled) return@withContext false
            val fileName = safeFileName(title)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                runCatching {
                    val values = ContentValues().apply {
                        put(MediaStore.Images.Media.DISPLAY_NAME, fileName)
                        put(MediaStore.Images.Media.MIME_TYPE, "image/jpeg")
                        put(MediaStore.Images.Media.RELATIVE_PATH, "${Environment.DIRECTORY_PICTURES}/VibeComics")
                        put(MediaStore.Images.Media.IS_PENDING, 1)
                    }
                    val resolver = context.contentResolver
                    val uri = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values)
                        ?: return@runCatching false
                    val ok = resolver.openOutputStream(uri)?.use { out ->
                        bitmap.compress(Bitmap.CompressFormat.JPEG, 94, out)
                    } == true
                    if (ok) {
                        values.clear()
                        values.put(MediaStore.Images.Media.IS_PENDING, 0)
                        resolver.update(uri, values, null, null)
                        true
                    } else {
                        resolver.delete(uri, null, null)
                        false
                    }
                }.getOrDefault(false)
            } else {
                // On older Android without broad storage permission, fall back to sharing via FileProvider.
                sharePanel(context, bitmap, title)
            }
        }

    suspend fun sharePanel(context: Context, bitmap: Bitmap, title: String): Boolean =
        withContext(Dispatchers.IO) {
            if (bitmap.isRecycled) return@withContext false
            runCatching {
                val dir = File(context.cacheDir, "shared_panels").apply { mkdirs() }
                // Clean old temp files so cache never bloats.
                dir.listFiles()?.forEach { f ->
                    if (System.currentTimeMillis() - f.lastModified() > 3_600_000L) f.delete()
                }
                val file = File(dir, safeFileName(title))
                FileOutputStream(file).use { out ->
                    bitmap.compress(Bitmap.CompressFormat.JPEG, 93, out)
                }
                val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
                val send = Intent(Intent.ACTION_SEND).apply {
                    type = "image/jpeg"
                    putExtra(Intent.EXTRA_STREAM, uri)
                    putExtra(Intent.EXTRA_TEXT, title)
                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                }
                val chooser = Intent.createChooser(send, title).apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                withContext(Dispatchers.Main) {
                    context.startActivity(chooser)
                }
                true
            }.getOrDefault(false)
        }
}
