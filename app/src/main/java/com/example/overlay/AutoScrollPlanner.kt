package com.example.overlay

import com.example.model.AutoScrollConfig
import kotlin.math.roundToLong

data class SwipeGestureSpec(
    val startX: Float,
    val startY: Float,
    val endX: Float,
    val endY: Float,
    val durationMs: Long
)

/**
 * Pure coordinate and timing helpers for continuous auto-scroll & re-scan loops.
 */
object AutoScrollPlanner {

    private const val MAX_SAFE_VERTICAL_FRACTION = 0.68f
    private const val MIN_TOP_FRACTION = 0.12f
    private const val MAX_BOTTOM_FRACTION = 0.84f
    private const val MIN_START_FRACTION = 0.15f
    private const val MIN_SWIPE_DELTA_PX = 40f
    private const val DEFAULT_SWIPE_DURATION_MS = 380L
    const val MAX_CONSECUTIVE_EMPTY_SCANS = 3

    fun computeVerticalSwipe(
        screenWidth: Int,
        screenHeight: Int,
        distancePercent: Float
    ): SwipeGestureSpec? {
        if (screenWidth <= 0 || screenHeight <= 0) return null
        val clamped = distancePercent.coerceIn(
            AutoScrollConfig.MIN_SWIPE_DISTANCE_PERCENT,
            AutoScrollConfig.MAX_SWIPE_DISTANCE_PERCENT
        )
        val travelPx = (screenHeight * clamped).coerceAtMost(screenHeight * MAX_SAFE_VERTICAL_FRACTION)
        val centerX = screenWidth * 0.5f
        val centerY = screenHeight * 0.5f

        val startY = (centerY + travelPx / 2f).coerceIn(
            screenHeight * MIN_START_FRACTION,
            screenHeight * MAX_BOTTOM_FRACTION
        )
        val endY = (centerY - travelPx / 2f).coerceIn(
            screenHeight * MIN_TOP_FRACTION,
            (startY - MIN_SWIPE_DELTA_PX).coerceAtLeast(0f)
        )
        if (startY - endY < MIN_SWIPE_DELTA_PX) return null

        return SwipeGestureSpec(
            startX = centerX,
            startY = startY,
            endX = centerX,
            endY = endY,
            durationMs = DEFAULT_SWIPE_DURATION_MS
        )
    }

    fun computeWaitDelayMs(waitSeconds: Float): Long {
        val clamped = waitSeconds.coerceIn(
            AutoScrollConfig.MIN_WAIT_SECONDS,
            AutoScrollConfig.MAX_WAIT_SECONDS
        )
        return (clamped * 1000f).roundToLong()
    }

    fun shouldContinueLoop(
        autoScrollEnabled: Boolean,
        isScanPaused: Boolean,
        hasActiveProjection: Boolean,
        consecutiveEmptyScans: Int
    ): Boolean {
        return autoScrollEnabled &&
            !isScanPaused &&
            hasActiveProjection &&
            consecutiveEmptyScans < MAX_CONSECUTIVE_EMPTY_SCANS
    }
}
