package com.example.model

import android.graphics.Bitmap
import androidx.annotation.DrawableRes
import com.example.R

enum class MarkStyle {
    CIRCLE,
    CHECKMARK
}

enum class ScanButtonIcon(
    val key: String,
    @DrawableRes val drawableRes: Int
) {
    SPARKLE("sparkle", R.drawable.ic_btn_sparkle),
    SEARCH("search", R.drawable.ic_btn_search),
    PENCIL("pencil", R.drawable.ic_btn_pencil),
    CIRCLE("circle", R.drawable.ic_btn_circle),
    DOT("dot", R.drawable.ic_btn_dot),
    CUSTOM("custom", R.drawable.ic_btn_search);

    companion object {
        fun fromKey(key: String?): ScanButtonIcon =
            entries.firstOrNull { it.key == key } ?: SPARKLE
    }
}

data class ButtonStyleConfig(
    val sizeDp: Float = DEFAULT_BUTTON_SIZE_DP,
    val icon: ScanButtonIcon = ScanButtonIcon.SPARKLE,
    val customBitmap: Bitmap? = null,
    val opacity: Float = DEFAULT_BUTTON_OPACITY
) {
    companion object {
        const val MIN_BUTTON_SIZE_DP = 14f
        const val DEFAULT_BUTTON_SIZE_DP = 64f
        const val MAX_BUTTON_SIZE_DP = 96f
        const val MIN_BUTTON_OPACITY = 0.02f
        const val DEFAULT_BUTTON_OPACITY = 1.0f
        const val MAX_BUTTON_OPACITY = 1.0f
    }
}

data class MarkOpacityConfig(
    val circleOpacity: Float = DEFAULT_CIRCLE_OPACITY,
    val checkOpacity: Float = DEFAULT_CHECK_OPACITY
) {
    companion object {
        const val MIN_OPACITY = 0.02f
        const val MAX_OPACITY = 1.0f
        const val DEFAULT_CIRCLE_OPACITY = 0.58f
        const val DEFAULT_CHECK_OPACITY = 0.90f
    }
}

/**
 * Normalized bounding box in 0..1000 coordinates matching Gemini vision box format [ymin, xmin, ymax, xmax].
 */
data class NormalizedBox(
    val yMin: Float,
    val xMin: Float,
    val yMax: Float,
    val xMax: Float
) {
    fun isValid(): Boolean =
        yMin >= 0f && xMin >= 0f && yMax <= 1000f && xMax <= 1000f &&
            yMax > yMin && xMax > xMin
}

data class SolvedQuestion(
    val numberLabel: String,
    val questionSummary: String,
    val correctLetter: String,
    val correctOptionText: String,
    val explanation: String,
    val letterBox: NormalizedBox?
)

data class QuizScanResult(
    val id: String,
    val bitmap: Bitmap,
    val questions: List<SolvedQuestion>,
    val timestampMs: Long
)

sealed interface ScanUiState {
    data object Ready : ScanUiState
    data class Scanning(val previewBitmap: Bitmap?) : ScanUiState
    data class Result(val scanResult: QuizScanResult) : ScanUiState
    data class Error(val message: String, val lastBitmap: Bitmap?) : ScanUiState
}
