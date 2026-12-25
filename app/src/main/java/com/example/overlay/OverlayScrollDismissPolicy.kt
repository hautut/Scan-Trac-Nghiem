package com.example.overlay

/**
 * Pure policy determining whether an accessibility scroll event should clear
 * the on-screen circle/checkmark annotation overlay.
 */
object OverlayScrollDismissPolicy {

    const val POST_SHOW_GRACE_MS = 450L
    const val POST_AUTO_TAP_GRACE_MS = 350L
    const val DISMISS_COOLDOWN_MS = 200L

    fun shouldDismissOnScroll(
        overlayVisible: Boolean,
        isScanning: Boolean,
        eventPackage: String?,
        ownPackage: String,
        scrollDeltaX: Int,
        scrollDeltaY: Int,
        nowMs: Long,
        overlayShownAtMs: Long,
        lastAutoTapAtMs: Long,
        lastDismissAtMs: Long
    ): Boolean {
        if (!overlayVisible || isScanning) return false
        if (!eventPackage.isNullOrEmpty() && eventPackage == ownPackage) return false
        // Ignore purely horizontal carousels/swipes; clear on vertical scroll or unspecified delta.
        if (scrollDeltaY == 0 && scrollDeltaX != 0) return false
        if (overlayShownAtMs > 0L && nowMs - overlayShownAtMs < POST_SHOW_GRACE_MS) return false
        if (lastAutoTapAtMs > 0L && nowMs - lastAutoTapAtMs < POST_AUTO_TAP_GRACE_MS) return false
        if (lastDismissAtMs > 0L && nowMs - lastDismissAtMs < DISMISS_COOLDOWN_MS) return false
        return true
    }
}
