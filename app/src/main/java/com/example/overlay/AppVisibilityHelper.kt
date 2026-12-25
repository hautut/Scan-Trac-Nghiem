package com.example.overlay

import android.app.Activity
import android.app.ActivityManager

data class BackgroundStealthState(
    val stealthEnabled: Boolean = false,
    val hideFloatingButton: Boolean = false
) {
    val shouldExcludeFromRecents: Boolean
        get() = stealthEnabled

    val shouldUseMinimalNotification: Boolean
        get() = stealthEnabled

    val shouldShowFloatingBubble: Boolean
        get() = !hideFloatingButton
}

/**
 * Helpers for hiding the app from Android's Recent Apps (Đa nhiệm) list
 * and smoothly moving it into background execution.
 */
object AppVisibilityHelper {

    fun applyExcludeFromRecents(activity: Activity?, exclude: Boolean) {
        if (activity == null) return
        runCatching {
            val activityManager = activity.getSystemService(ActivityManager::class.java)
            activityManager?.appTasks?.forEach { task ->
                task.setExcludeFromRecents(exclude)
            }
        }
    }

    fun moveToBackground(activity: Activity?, excludeFromRecents: Boolean) {
        applyExcludeFromRecents(activity, excludeFromRecents)
        activity?.moveTaskToBack(true)
    }
}
