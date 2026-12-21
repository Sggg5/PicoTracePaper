package com.pico.tracepaper.platform

import android.app.Activity
import android.content.Intent
import android.net.Uri
import java.lang.ref.WeakReference

object ImagePickerBridge {
    const val REQUEST_CODE_PICK_IMAGE = 7301

    private var activityRef: WeakReference<Activity>? = null
    private var pendingCallback: ((Uri) -> Unit)? = null

    fun attach(activity: Activity) {
        activityRef = WeakReference(activity)
    }

    fun detach(activity: Activity) {
        if (activityRef?.get() === activity) {
            activityRef = null
        }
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
}
