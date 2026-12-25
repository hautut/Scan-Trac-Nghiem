package com.example.overlay

import android.accessibilityservice.AccessibilityService
import android.accessibilityservice.GestureDescription
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.graphics.Path
import android.os.Build
import android.os.SystemClock
import android.provider.Settings
import android.text.TextUtils
import android.util.Log
import android.view.accessibility.AccessibilityEvent
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlin.coroutines.resume

private const val TAG = "AutoTapA11yService"
private const val TAP_DURATION_MS = 60L

/**
 * AccessibilityService allowing Hậu Tút to dispatch tap gestures directly onto
 * detected correct multiple-choice answers when enabled by the user in Settings.
 */
class AutoTapAccessibilityService : AccessibilityService() {

    companion object {
        @Volatile
        var instance: AutoTapAccessibilityService? = null
            private set

        fun isServiceEnabled(context: Context): Boolean {
            if (instance != null) return true
            return runCatching {
                val expectedComponent = ComponentName(context, AutoTapAccessibilityService::class.java)
                val enabledServices = Settings.Secure.getString(
                    context.contentResolver,
                    Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES
                ) ?: return@runCatching false

                val splitter = TextUtils.SimpleStringSplitter(':')
                splitter.setString(enabledServices)
                while (splitter.hasNext()) {
                    val componentName = ComponentName.unflattenFromString(splitter.next())
                    if (componentName == expectedComponent) {
                        return@runCatching true
                    }
                }
                false
            }.getOrDefault(false)
        }

        fun openAccessibilitySettings(context: Context) {
            val intent = Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            runCatching { context.startActivity(intent) }
                .onFailure { Log.w(TAG, "Unable to open accessibility settings", it) }
        }
    }

    private var lastScrollDismissMs = 0L

    override fun onServiceConnected() {
        super.onServiceConnected()
        instance = this
        ScreenScanStateHolder.setAccessibilityConnected(true)
        Log.d(TAG, "AutoTapAccessibilityService connected")
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        if (event == null || event.eventType != AccessibilityEvent.TYPE_VIEW_SCROLLED) return
        val deltaX = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) event.scrollDeltaX else 0
        val deltaY = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) event.scrollDeltaY else 0
        val now = SystemClock.elapsedRealtime()

        val shouldClear = OverlayScrollDismissPolicy.shouldDismissOnScroll(
            overlayVisible = ScreenScanStateHolder.isAnnotationOverlayVisible.value,
            isScanning = ScreenScanStateHolder.isCurrentlyScanning,
            eventPackage = event.packageName?.toString(),
            ownPackage = packageName,
            scrollDeltaX = deltaX,
            scrollDeltaY = deltaY,
            nowMs = now,
            overlayShownAtMs = ScreenScanStateHolder.overlayShownAtMs,
            lastAutoTapAtMs = ScreenScanStateHolder.lastAutoTapAtMs,
            lastDismissAtMs = lastScrollDismissMs
        )
        if (shouldClear) {
            lastScrollDismissMs = now
            Log.d(TAG, "User scrolled (dx=$deltaX, dy=$deltaY) -> clearing annotation overlay")
            ScreenScanStateHolder.requestClearOverlay()
        }
    }

    override fun onInterrupt() {
        Log.d(TAG, "AutoTapAccessibilityService interrupted")
    }

    override fun onUnbind(intent: Intent?): Boolean {
        instance = null
        ScreenScanStateHolder.setAccessibilityConnected(false)
        return super.onUnbind(intent)
    }

    override fun onDestroy() {
        instance = null
        ScreenScanStateHolder.setAccessibilityConnected(false)
        super.onDestroy()
    }

    suspend fun tapPoint(x: Float, y: Float): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.N) return false
        val path = Path().apply {
            moveTo(x, y)
        }
        val stroke = GestureDescription.StrokeDescription(path, 0L, TAP_DURATION_MS)
        val gesture = GestureDescription.Builder().addStroke(stroke).build()

        return suspendCancellableCoroutine { continuation ->
            val dispatched = dispatchGesture(
                gesture,
                object : GestureResultCallback() {
                    override fun onCompleted(gestureDescription: GestureDescription?) {
                        if (continuation.isActive) {
                            continuation.resume(true)
                        }
                    }

                    override fun onCancelled(gestureDescription: GestureDescription?) {
                        if (continuation.isActive) {
                            continuation.resume(false)
                        }
                    }
                },
                null
            )
            if (!dispatched && continuation.isActive) {
                continuation.resume(false)
            }
        }
    }

    suspend fun swipeVertical(
        startX: Float,
        startY: Float,
        endX: Float,
        endY: Float,
        durationMs: Long = 380L
    ): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.N) return false
        val path = Path().apply {
            moveTo(startX, startY)
            lineTo(endX, endY)
        }
        val stroke = GestureDescription.StrokeDescription(path, 0L, durationMs.coerceAtLeast(120L))
        val gesture = GestureDescription.Builder().addStroke(stroke).build()

        return suspendCancellableCoroutine { continuation ->
            val dispatched = dispatchGesture(
                gesture,
                object : GestureResultCallback() {
                    override fun onCompleted(gestureDescription: GestureDescription?) {
                        if (continuation.isActive) {
                            continuation.resume(true)
                        }
                    }

                    override fun onCancelled(gestureDescription: GestureDescription?) {
                        if (continuation.isActive) {
                            continuation.resume(false)
                        }
                    }
                },
                null
            )
            if (!dispatched && continuation.isActive) {
                continuation.resume(false)
            }
        }
    }
}
