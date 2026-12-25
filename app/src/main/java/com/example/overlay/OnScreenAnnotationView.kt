package com.example.overlay

import android.animation.ValueAnimator
import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.view.View
import android.view.animation.DecelerateInterpolator
import com.example.model.MarkOpacityConfig
import com.example.model.MarkStyle
import com.example.model.SolvedQuestion
import kotlin.math.max
import kotlin.math.roundToInt

/**
 * Transparent full-screen overlay View that draws animated circles or checkmarks
 * directly over the correct option letters on the device screen.
 */
class OnScreenAnnotationView(context: Context) : View(context) {

    private var questions: List<SolvedQuestion> = emptyList()
    private var markStyle: MarkStyle = MarkStyle.CIRCLE
    private var opacityConfig: MarkOpacityConfig = MarkOpacityConfig()
    private var captureWidth: Int = 1080
    private var captureHeight: Int = 1920
    private var progress: Float = 1f
    private var animator: ValueAnimator? = null
    private val locationOnScreen = IntArray(2)

    private val circleHaloPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.argb(55, 255, 255, 255)
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
        strokeWidth = 7f
    }

    private val circlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.argb(145, 20, 20, 24)
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
        strokeWidth = 5f
    }

    private val circleFillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.argb(14, 0, 0, 0)
        style = Paint.Style.FILL
    }

    private val checkFillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.argb(50, 5, 150, 105)
        style = Paint.Style.FILL
    }

    private val checkBorderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#059669")
        style = Paint.Style.STROKE
        strokeWidth = 5.5f
    }

    private val checkHaloPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.argb(210, 255, 255, 255)
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
        strokeJoin = Paint.Join.ROUND
        strokeWidth = 12f
    }

    private val checkPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#059669")
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
        strokeJoin = Paint.Join.ROUND
        strokeWidth = 8f
    }

    private val ovalRect = RectF()
    private val checkPath = Path()

    fun setAnnotations(
        questions: List<SolvedQuestion>,
        markStyle: MarkStyle,
        opacityConfig: MarkOpacityConfig,
        captureWidth: Int,
        captureHeight: Int,
        animate: Boolean = true
    ) {
        this.questions = questions
        this.markStyle = markStyle
        this.opacityConfig = opacityConfig
        this.captureWidth = captureWidth.coerceAtLeast(1)
        this.captureHeight = captureHeight.coerceAtLeast(1)

        animator?.cancel()
        if (animate) {
            progress = 0f
            animator = ValueAnimator.ofFloat(0f, 1f).apply {
                duration = 480L
                interpolator = DecelerateInterpolator()
                addUpdateListener { anim ->
                    progress = anim.animatedValue as Float
                    invalidate()
                }
                start()
            }
        } else {
            progress = 1f
            invalidate()
        }
    }

    fun updateStyle(markStyle: MarkStyle, opacityConfig: MarkOpacityConfig) {
        if (this.markStyle != markStyle) {
            setAnnotations(questions, markStyle, opacityConfig, captureWidth, captureHeight, animate = true)
        } else if (this.opacityConfig != opacityConfig) {
            this.opacityConfig = opacityConfig
            invalidate()
        }
    }

    override fun onDetachedFromWindow() {
        animator?.cancel()
        super.onDetachedFromWindow()
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        if (questions.isEmpty()) return

        getLocationOnScreen(locationOnScreen)
        val offsetX = locationOnScreen[0].toFloat()
        val offsetY = locationOnScreen[1].toFloat()
        val density = resources.displayMetrics.density

        val circleAlpha = opacityConfig.circleOpacity.coerceIn(
            MarkOpacityConfig.MIN_OPACITY,
            MarkOpacityConfig.MAX_OPACITY
        )
        val checkAlpha = opacityConfig.checkOpacity.coerceIn(
            MarkOpacityConfig.MIN_OPACITY,
            MarkOpacityConfig.MAX_OPACITY
        )

        circleHaloPaint.color = Color.argb((85f * circleAlpha).roundToInt(), 255, 255, 255)
        circleHaloPaint.strokeWidth = (2.3f + 0.9f * circleAlpha) * density
        circlePaint.color = Color.argb((255f * circleAlpha).roundToInt(), 20, 20, 24)
        circlePaint.strokeWidth = (1.7f + 0.8f * circleAlpha) * density
        circleFillPaint.color = Color.argb((24f * circleAlpha).roundToInt(), 0, 0, 0)

        checkFillPaint.color = Color.argb((56f * checkAlpha).roundToInt(), 5, 150, 105)
        checkBorderPaint.color = Color.argb((235f * checkAlpha).roundToInt(), 5, 150, 105)
        checkBorderPaint.strokeWidth = (1.8f + 0.7f * checkAlpha) * density
        checkHaloPaint.color = Color.argb((215f * checkAlpha).roundToInt(), 255, 255, 255)
        checkHaloPaint.strokeWidth = (3.8f + 1.1f * checkAlpha) * density
        checkPaint.color = Color.argb((255f * checkAlpha).roundToInt(), 5, 150, 105)
        checkPaint.strokeWidth = (2.5f + 0.9f * checkAlpha) * density

        questions.forEach { q ->
            val box = q.letterBox ?: return@forEach
            val left = (box.xMin / 1000f) * captureWidth - offsetX
            val top = (box.yMin / 1000f) * captureHeight - offsetY
            val right = (box.xMax / 1000f) * captureWidth - offsetX
            val bottom = (box.yMax / 1000f) * captureHeight - offsetY

            val boxW = (right - left).coerceAtLeast(14f * density)
            val boxH = (bottom - top).coerceAtLeast(14f * density)

            if (markStyle == MarkStyle.CIRCLE) {
                val padX = max(boxW * 0.36f, 9f * density)
                val padY = max(boxH * 0.32f, 8f * density)
                ovalRect.set(left - padX, top - padY, right + padX, bottom + padY)

                canvas.drawOval(ovalRect, circleFillPaint)
                canvas.drawArc(ovalRect, -60f, 360f * progress, false, circleHaloPaint)
                canvas.drawArc(ovalRect, -60f, 360f * progress, false, circlePaint)
            } else {
                val padX = max(boxW * 0.25f, 7f * density)
                val padY = max(boxH * 0.22f, 6f * density)
                ovalRect.set(left - padX, top - padY, right + padX, bottom + padY)
                val corner = 8f * density
                canvas.drawRoundRect(ovalRect, corner, corner, checkFillPaint)
                canvas.drawRoundRect(ovalRect, corner, corner, checkBorderPaint)

                val startX = right + 3f * density
                val startY = top + boxH * 0.55f
                val midX = right + 10f * density
                val midY = bottom - boxH * 0.08f
                val endX = right + 24f * density
                val endY = top - boxH * 0.15f

                checkPath.reset()
                checkPath.moveTo(startX, startY)
                if (progress <= 0.45f) {
                    val t = (progress / 0.45f).coerceIn(0f, 1f)
                    checkPath.lineTo(startX + (midX - startX) * t, startY + (midY - startY) * t)
                } else {
                    checkPath.lineTo(midX, midY)
                    val t = ((progress - 0.45f) / 0.55f).coerceIn(0f, 1f)
                    checkPath.lineTo(midX + (endX - midX) * t, midY + (endY - midY) * t)
                }
                canvas.drawPath(checkPath, checkHaloPaint)
                canvas.drawPath(checkPath, checkPaint)
            }
        }
    }
}
