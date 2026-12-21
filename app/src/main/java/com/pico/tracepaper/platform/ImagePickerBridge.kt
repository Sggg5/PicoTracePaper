package com.pico.tracepaper.platform

import android.app.Activity
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import java.lang.ref.WeakReference

object ImagePickerBridge {
    const val REQUEST_CODE_PICK_IMAGE = 7301
    const val REQUEST_CODE_SPATIAL_DATA = 7302
    const val PERMISSION_SPATIAL_DATA = "com.picovr.permission.SPATIAL_DATA"

    private var activityRef: WeakReference<Activity>? = null
    private var pendingCallback: ((Uri) -> Unit)? = null
    private var pendingPermissionCallback: ((Boolean) -> Unit)? = null

    fun attach(activity: Activity) {
        activityRef = WeakReference(activity)
    }

    fun detach(activity: Activity) {
        if (activityRef?.get() === activity) {
            activityRef = null
        }
    }

    fun hasSpatialDataPermission(): Boolean {
        val activity = activityRef?.get() ?: return false
        return ContextCompat.checkSelfPermission(activity, PERMISSION_SPATIAL_DATA) ==
            PackageManager.PERMISSION_GRANTED
    }

    fun requestSpatialDataPermission(onResult: (Boolean) -> Unit) {
        val activity = activityRef?.get()
        if (activity == null) {
            onResult(false)
            return
        }
        if (ContextCompat.checkSelfPermission(activity, PERMISSION_SPATIAL_DATA) ==
            PackageManager.PERMISSION_GRANTED
        ) {
            onResult(true)
            return
        }
        pendingPermissionCallback = onResult
        ActivityCompat.requestPermissions(
            activity,
            arrayOf(PERMISSION_SPATIAL_DATA),
            REQUEST_CODE_SPATIAL_DATA,
        )
    }

    fun openPicker(onPicked: (Uri) -> Unit): Boolean {
        val activity = activityRef?.get() ?: return false
        pendingCallback = onPicked
        val intent = Intent(Intent.ACTION_OPEN_DOCUMENT).apply {
            addCategory(Intent.CATEGORY_OPENABLE)
            type = "image/*"
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        return runCatching {
            @Suppress("DEPRECATION")
            activity.startActivityForResult(intent, REQUEST_CODE_PICK_IMAGE)
            true
        }.getOrElse {
            pendingCallback = null
            false
        }
    }

    fun handleResult(requestCode: Int, resultCode: Int, data: Intent?) {
        if (requestCode != REQUEST_CODE_PICK_IMAGE) return
        val cb = pendingCallback
        pendingCallback = null
        if (resultCode == Activity.RESULT_OK) {
            data?.data?.let { uri ->
                cb?.invoke(uri)
            }
        }
    }

    fun handlePermissionResult(requestCode: Int, grantResults: IntArray) {
        if (requestCode != REQUEST_CODE_SPATIAL_DATA) return
        val granted = grantResults.isNotEmpty() && grantResults[0] == PackageManager.PERMISSION_GRANTED
        val cb = pendingPermissionCallback
        pendingPermissionCallback = null
        cb?.invoke(granted)
    }
}
