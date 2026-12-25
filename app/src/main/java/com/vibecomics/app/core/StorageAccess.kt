package com.vibecomics.app.core

import android.Manifest
import android.app.Activity
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.Settings
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import java.io.File

data class StorageRoot(val label: L, val path: String)

object StorageAccess {
    private const val REQ = 4101

    fun hasAccess(context: Context): Boolean =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            Environment.isExternalStorageManager()
        } else {
            ContextCompat.checkSelfPermission(context, Manifest.permission.READ_EXTERNAL_STORAGE) ==
                PackageManager.PERMISSION_GRANTED
        }

    fun request(activity: Activity) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            try {
                activity.startActivity(
                    Intent(
                        Settings.ACTION_MANAGE_APP_ALL_FILES_ACCESS_PERMISSION,
                        Uri.parse("package:${activity.packageName}")
                    )
                )
            } catch (e: Exception) {
                runCatching { activity.startActivity(Intent(Settings.ACTION_MANAGE_ALL_FILES_ACCESS_PERMISSION)) }
            }
        } else {
            ActivityCompat.requestPermissions(
                activity,
                arrayOf(
                    Manifest.permission.READ_EXTERNAL_STORAGE,
                    Manifest.permission.WRITE_EXTERNAL_STORAGE
                ),
                REQ
            )
        }
    }

    /** Internal storage plus any mounted SD card. */
    fun roots(context: Context): List<StorageRoot> {
        val result = ArrayList<StorageRoot>()
        val primary = runCatching { Environment.getExternalStorageDirectory().absolutePath }.getOrNull()
        if (!primary.isNullOrEmpty()) result.add(StorageRoot(Str.internalStorage, primary))
        val dirs = runCatching { context.getExternalFilesDirs(null) }.getOrNull() ?: emptyArray()
        for (dir in dirs) {
            if (dir == null) continue
            val path = dir.absolutePath.substringBefore("/Android/data")
            if (path.isEmpty() || path == primary) continue
            if (result.none { it.path == path } && File(path).exists()) {
                result.add(StorageRoot(Str.sdCard, path))
            }
        }
        return result
    }
}
