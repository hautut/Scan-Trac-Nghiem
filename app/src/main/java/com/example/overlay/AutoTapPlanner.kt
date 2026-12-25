package com.example.overlay

import com.example.model.SolvedQuestion

data class AutoTapPoint(
    val questionLabel: String,
    val correctLetter: String,
    val x: Float,
    val y: Float
)

/**
 * Converts normalized quiz option bounding boxes (0..1000) into screen coordinates
 * for gesture-based auto-tapping, and detects overlap with the floating scan bubble.
 */
object AutoTapPlanner {

    fun computeTapPoints(
        questions: List<SolvedQuestion>,
        screenWidth: Int,
        screenHeight: Int
    ): List<AutoTapPoint> {
        if (screenWidth <= 0 || screenHeight <= 0) return emptyList()
        val maxX = (screenWidth - 1).coerceAtLeast(0).toFloat()
        val maxY = (screenHeight - 1).coerceAtLeast(0).toFloat()

        return questions.mapNotNull { question ->
            val box = question.letterBox ?: return@mapNotNull null
            if (!box.isValid()) return@mapNotNull null

            val centerNormX = (box.xMin + box.xMax) / 2f
            val centerNormY = (box.yMin + box.yMax) / 2f
            val x = ((centerNormX / 1000f) * screenWidth).coerceIn(0f, maxX)
            val y = ((centerNormY / 1000f) * screenHeight).coerceIn(0f, maxY)

            AutoTapPoint(
                questionLabel = question.numberLabel,
                correctLetter = question.correctLetter,
                x = x,
                y = y
            )
        }
    }

    fun overlapsRect(
        x: Float,
        y: Float,
        rectLeft: Float,
        rectTop: Float,
        rectRight: Float,
        rectBottom: Float,
        marginPx: Float = 10f
    ): Boolean {
        return x >= (rectLeft - marginPx) &&
            x <= (rectRight + marginPx) &&
            y >= (rectTop - marginPx) &&
            y <= (rectBottom + marginPx)
    }
}
