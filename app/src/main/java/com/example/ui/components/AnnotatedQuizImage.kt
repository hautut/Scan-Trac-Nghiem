package com.example.ui.components

import android.graphics.Bitmap
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.MarkOpacityConfig
import com.example.model.MarkStyle
import com.example.model.SolvedQuestion
import com.example.ui.theme.EmeraldCheck
import java.util.Locale
import kotlin.math.max
import kotlin.math.min

@Composable
fun AnnotatedQuizImage(
    bitmap: Bitmap,
    questions: List<SolvedQuestion>,
    selectedQuestionIndex: Int,
    markStyle: MarkStyle,
    markOpacityConfig: MarkOpacityConfig = MarkOpacityConfig(),
    modifier: Modifier = Modifier
) {
    val imageBitmap = remember(bitmap) { bitmap.asImageBitmap() }

    var scale by remember(bitmap) { mutableFloatStateOf(1f) }
    var offset by remember(bitmap) { mutableStateOf(Offset.Zero) }

    val drawProgress = remember(bitmap, markStyle, questions) { Animatable(0f) }
    LaunchedEffect(bitmap, markStyle, questions) {
        drawProgress.snapTo(0f)
        drawProgress.animateTo(
            targetValue = 1f,
            animationSpec = tween(durationMillis = 520, easing = FastOutSlowInEasing)
        )
    }

    val circleAlpha = markOpacityConfig.circleOpacity.coerceIn(
        MarkOpacityConfig.MIN_OPACITY,
        MarkOpacityConfig.MAX_OPACITY
    )
    val checkAlpha = markOpacityConfig.checkOpacity.coerceIn(
        MarkOpacityConfig.MIN_OPACITY,
        MarkOpacityConfig.MAX_OPACITY
    )
    val circleColor = Color(0xFF18181B).copy(alpha = circleAlpha)
    val checkColor = EmeraldCheck.copy(alpha = checkAlpha)

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color(0xFF0A0F1C))
            .pointerInput(bitmap) {
                detectTransformGestures { _, pan, zoom, _ ->
                    val newScale = (scale * zoom).coerceIn(1f, 4f)
                    scale = newScale
                    offset = if (newScale <= 1.02f) {
                        Offset.Zero
                    } else {
                        offset + pan
                    }
                }
            }
            .pointerInput(bitmap) {
                detectTapGestures(
                    onDoubleTap = {
                        if (scale > 1.1f) {
                            scale = 1f
                            offset = Offset.Zero
                        } else {
                            scale = 2.2f
                        }
                    }
                )
            },
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    scaleX = scale
                    scaleY = scale
                    translationX = offset.x
                    translationY = offset.y
                }
        ) {
            Image(
                bitmap = imageBitmap,
                contentDescription = stringResource(R.string.correct_answer_label),
                contentScale = ContentScale.Fit,
                modifier = Modifier.fillMaxSize()
            )

            Canvas(modifier = Modifier.fillMaxSize()) {
                val bmpW = bitmap.width.toFloat().coerceAtLeast(1f)
                val bmpH = bitmap.height.toFloat().coerceAtLeast(1f)
                val fitScale = min(size.width / bmpW, size.height / bmpH)
                val drawnW = bmpW * fitScale
                val drawnH = bmpH * fitScale
                val originX = (size.width - drawnW) / 2f
                val originY = (size.height - drawnH) / 2f

                val progress = drawProgress.value

                questions.forEachIndexed { index, question ->
                    val box = question.letterBox ?: return@forEachIndexed
                    val left = originX + (box.xMin / 1000f) * drawnW
                    val top = originY + (box.yMin / 1000f) * drawnH
                    val right = originX + (box.xMax / 1000f) * drawnW
                    val bottom = originY + (box.yMax / 1000f) * drawnH

                    val boxW = (right - left).coerceAtLeast(24f)
                    val boxH = (bottom - top).coerceAtLeast(24f)
                    val isSelected = index == selectedQuestionIndex

                    if (markStyle == MarkStyle.CIRCLE) {
                        val strokePx = (if (isSelected) 4.2f else 3.2f) + (1.6f * circleAlpha)
                        val padX = max(boxW * 0.34f, 14f)
                        val padY = max(boxH * 0.32f, 12f)
                        val ovalLeft = left - padX
                        val ovalTop = top - padY
                        val ovalW = boxW + padX * 2f
                        val ovalH = boxH + padY * 2f

                        // Subtle dark tint fill scaled by opacity
                        drawOval(
                            color = Color(0xFF18181B).copy(
                                alpha = (if (isSelected) 0.10f else 0.06f) * circleAlpha
                            ),
                            topLeft = Offset(ovalLeft, ovalTop),
                            size = Size(ovalW, ovalH)
                        )

                        // Faint halo for legibility on dark surfaces
                        drawArc(
                            color = Color.White.copy(alpha = 0.34f * circleAlpha * progress),
                            startAngle = -60f,
                            sweepAngle = 360f * progress,
                            useCenter = false,
                            topLeft = Offset(ovalLeft, ovalTop),
                            size = Size(ovalW, ovalH),
                            style = Stroke(width = strokePx + 2.5f, cap = StrokeCap.Round)
                        )

                        // Primary black ink circle
                        drawArc(
                            color = circleColor,
                            startAngle = -60f,
                            sweepAngle = 360f * progress,
                            useCenter = false,
                            topLeft = Offset(ovalLeft, ovalTop),
                            size = Size(ovalW, ovalH),
                            style = Stroke(width = strokePx, cap = StrokeCap.Round)
                        )

                        // Subtle secondary pen over-stroke
                        if (progress > 0.7f) {
                            val extraSweep = ((progress - 0.7f) / 0.3f) * 65f
                            drawArc(
                                color = Color(0xFF18181B).copy(alpha = 0.55f * circleAlpha),
                                startAngle = -68f,
                                sweepAngle = extraSweep,
                                useCenter = false,
                                topLeft = Offset(ovalLeft - 1.5f, ovalTop - 1.5f),
                                size = Size(ovalW + 3f, ovalH + 3f),
                                style = Stroke(width = strokePx * 0.65f, cap = StrokeCap.Round)
                            )
                        }
                    } else {
                        // CHECKMARK + Highlighter pill mode
                        val strokePx = (if (isSelected) 4.4f else 3.5f) + (1.6f * checkAlpha)
                        val padX = max(boxW * 0.25f, 12f)
                        val padY = max(boxH * 0.22f, 10f)
                        val pillLeft = left - padX
                        val pillTop = top - padY
                        val pillW = boxW + padX * 2f
                        val pillH = boxH + padY * 2f

                        drawRoundRect(
                            color = EmeraldCheck.copy(alpha = 0.22f * checkAlpha * progress),
                            topLeft = Offset(pillLeft, pillTop),
                            size = Size(pillW, pillH),
                            cornerRadius = CornerRadius(14f, 14f)
                        )
                        drawRoundRect(
                            color = EmeraldCheck.copy(alpha = 0.85f * checkAlpha * progress),
                            topLeft = Offset(pillLeft, pillTop),
                            size = Size(pillW, pillH),
                            cornerRadius = CornerRadius(14f, 14f),
                            style = Stroke(width = strokePx * 0.65f)
                        )

                        // Checkmark anchored on the right side of the option letter
                        val checkStart = Offset(right + 4f, top + boxH * 0.55f)
                        val checkMid = Offset(right + 14f, bottom - boxH * 0.1f)
                        val checkEnd = Offset(right + 34f, top - boxH * 0.15f)

                        val checkPath = Path().apply {
                            moveTo(checkStart.x, checkStart.y)
                            if (progress <= 0.45f) {
                                val t = (progress / 0.45f).coerceIn(0f, 1f)
                                lineTo(
                                    checkStart.x + (checkMid.x - checkStart.x) * t,
                                    checkStart.y + (checkMid.y - checkStart.y) * t
                                )
                            } else {
                                lineTo(checkMid.x, checkMid.y)
                                val t = ((progress - 0.45f) / 0.55f).coerceIn(0f, 1f)
                                lineTo(
                                    checkMid.x + (checkEnd.x - checkMid.x) * t,
                                    checkMid.y + (checkEnd.y - checkMid.y) * t
                                )
                            }
                        }

                        drawPath(
                            path = checkPath,
                            color = Color.White.copy(alpha = 0.82f * checkAlpha),
                            style = Stroke(
                                width = strokePx + 4f,
                                cap = StrokeCap.Round,
                                join = StrokeJoin.Round
                            )
                        )
                        drawPath(
                            path = checkPath,
                            color = checkColor,
                            style = Stroke(
                                width = strokePx,
                                cap = StrokeCap.Round,
                                join = StrokeJoin.Round
                            )
                        )
                    }
                }
            }
        }

        // Subtle zoom hint chip at bottom-end of image viewport
        Surface(
            color = Color.Black.copy(alpha = 0.55f),
            shape = RoundedCornerShape(20.dp),
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(12.dp)
        ) {
            Text(
                text = if (scale > 1.05f) "${String.format(Locale.US, "%.1f", scale)}x" else stringResource(R.string.zoom_hint),
                style = MaterialTheme.typography.labelMedium,
                color = Color.White,
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
            )
        }
    }
}
