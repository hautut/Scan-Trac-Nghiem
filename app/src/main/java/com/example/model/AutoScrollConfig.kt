package com.example.model

/**
 * User-configurable settings for continuous auto-scroll and re-scan after answering.
 */
data class AutoScrollConfig(
    val enabled: Boolean = false,
    val swipeEnabled: Boolean = true,
    val waitSeconds: Float = DEFAULT_WAIT_SECONDS,
    val swipeDistancePercent: Float = DEFAULT_SWIPE_DISTANCE_PERCENT
) {
    companion object {
        const val MIN_WAIT_SECONDS = 1.0f
        const val MAX_WAIT_SECONDS = 10.0f
        const val DEFAULT_WAIT_SECONDS = 2.5f

        const val MIN_SWIPE_DISTANCE_PERCENT = 0.25f
        const val MAX_SWIPE_DISTANCE_PERCENT = 0.85f
        const val DEFAULT_SWIPE_DISTANCE_PERCENT = 0.55f
    }
}
