package com.example.data

import android.graphics.Bitmap
import android.util.Log
import com.example.model.NormalizedBox
import com.example.model.SolvedQuestion
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withTimeout
import org.json.JSONObject

private const val TAG = "GeminiQuizSolver"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L

private val TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:429|503|504)\\b")
private val NON_TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:400|401|403)\\b")
private val TRANSIENT_SERVER_ERROR_PHRASES = listOf(
    "unavailable",
    "overloaded",
    "high demand",
    "resource exhausted",
    "resource_exhausted",
    "quota",
    "rate limit",
    "too many requests",
    "deadline exceeded",
)

data class ParsedQuizResponse(
    val hasQuestions: Boolean,
    val questions: List<SolvedQuestion>
)

class GeminiQuizSolver {

    private val questionSchema = Schema.obj(
        properties = mapOf(
            "numberLabel" to Schema.string(
                description = "Question number label shown in the image (e.g. 'Câu 1', '1', 'Q2'), or 'Câu hỏi' if unnumbered."
            ),
            "questionSummary" to Schema.string(
                description = "Short, clean transcription or summary of the question text."
            ),
            "correctLetter" to Schema.string(
                description = "The single uppercase option letter of the correct answer, e.g. 'A', 'B', 'C', 'D', or 'E'."
            ),
            "correctOptionText" to Schema.string(
                description = "The text of the correct option."
            ),
            "explanation" to Schema.string(
                description = "Concise, student-friendly explanation in Vietnamese (1-3 sentences) why this answer is correct."
            ),
            "letterBox" to Schema.array(
                items = Schema.integer(),
                description = "Tight bounding box [ymin, xmin, ymax, xmax] normalized 0..1000 enclosing ONLY the leading option letter (e.g. 'A', 'B.', '(C)', 'D)') of the correct answer in the image."
            )
        ),
        optionalProperties = listOf("letterBox")
    )

    private val quizResponseSchema = Schema.obj(
        properties = mapOf(
            "hasQuestions" to Schema.boolean(
                description = "True if at least one multiple-choice question is readable in the image, false otherwise."
            ),
            "questions" to Schema.array(
                items = questionSchema,
                description = "List of all readable multiple-choice questions found in the image, ordered top-to-bottom."
            )
        )
    )

    private val systemInstructionContent = content {
        text(
            "You are an expert tutor and visual quiz solver for Vietnamese and international students. " +
                "When given an image of a worksheet, textbook, or screen containing multiple-choice questions, " +
                "read every visible question carefully, solve each one accurately, and return the result in the JSON schema. " +
                "For each question, critically locate the exact leading option letter (such as A, B, C, or D) or clickable radio/option marker of the CORRECT option " +
                "and return its tight normalized bounding box [ymin, xmin, ymax, xmax] in 0..1000 coordinates so the app can mark and tap directly on that option. " +
                "Always write explanations in clear, encouraging Vietnamese."
        )
    }

    private fun buildConfig(level: ThinkingLevel) = generationConfig {
        responseMimeType = "application/json"
        responseSchema = quizResponseSchema
        maxOutputTokens = 4096
        thinkingConfig = thinkingConfig {
            thinkingLevel = level
        }
    }

    private val primaryModel: GenerativeModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-4-hydrogen",
            generationConfig = buildConfig(ThinkingLevel.LOW),
            systemInstruction = systemInstructionContent
        )
    }

    private val fallbackModel: GenerativeModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-3.5-flash-lite",
            generationConfig = buildConfig(ThinkingLevel.MINIMAL),
            systemInstruction = systemInstructionContent
        )
    }

    suspend fun solveFromBitmap(bitmap: Bitmap): ParsedQuizResponse {
        val prompt = content {
            image(bitmap)
            text(
                "Hãy đọc các câu hỏi trắc nghiệm trong ảnh này, tìm đáp án đúng nhất cho từng câu, " +
                    "giải thích ngắn gọn bằng tiếng Việt và xác định chính xác tọa độ letterBox [ymin, xmin, ymax, xmax] (0..1000) " +
                    "bao quanh chữ cái đầu (A, B, C, D...) của đáp án đúng để ứng dụng tự động khoanh tròn."
            )
        }

        val jsonText = runWithFallback { model ->
            val buffer = StringBuilder()
            model.generateContentStream(prompt).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) {
                    buffer.append(delta)
                }
            }
            buffer.toString()
        }

        if (jsonText.isBlank()) {
            throw IllegalStateException("Gemini không trả về dữ liệu. Vui lòng thử lại.")
        }

        return parseQuizJson(jsonText)
    }

    private fun isTransientAiFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) {
            return true
        }
        if (e is ServerException) {
            val message = e.message.orEmpty().lowercase()
            if ("app check" in message || NON_TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message)) {
                return false
            }
            return TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message) ||
                TRANSIENT_SERVER_ERROR_PHRASES.any { phrase -> phrase in message }
        }
        return false
    }

    private suspend fun <T> runWithFallback(
        block: suspend (GenerativeModel) -> T
    ): T {
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { block(primaryModel) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary model timed out after ${PRIMARY_TIMEOUT_MS}ms; falling back", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) {
                throw e
            }
            Log.w(TAG, "Primary model hit transient error; falling back", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallbackModel) }
    }

    companion object {
        fun parseQuizJson(jsonString: String): ParsedQuizResponse {
            val root = JSONObject(jsonString)
            val hasQuestions = root.optBoolean("hasQuestions", false)
            val questionsArray = root.optJSONArray("questions")
            if (!hasQuestions || questionsArray == null || questionsArray.length() == 0) {
                return ParsedQuizResponse(hasQuestions = false, questions = emptyList())
            }

            val parsedQuestions = buildList {
                for (i in 0 until questionsArray.length()) {
                    val item = questionsArray.optJSONObject(i) ?: continue
                    val numberLabel = item.optString("numberLabel", "Câu ${i + 1}").ifBlank { "Câu ${i + 1}" }
                    val questionSummary = item.optString("questionSummary", "").trim()
                    val rawLetter = item.optString("correctLetter", "").trim().uppercase()
                    val correctLetter = rawLetter.firstOrNull { it.isLetterOrDigit() }?.toString()
                        ?: rawLetter.take(2)
                    val correctOptionText = item.optString("correctOptionText", "").trim()
                    val explanation = item.optString("explanation", "").trim()

                    val boxArray = item.optJSONArray("letterBox")
                    val letterBox = if (boxArray != null && boxArray.length() == 4) {
                        val candidate = NormalizedBox(
                            yMin = boxArray.optDouble(0, -1.0).toFloat(),
                            xMin = boxArray.optDouble(1, -1.0).toFloat(),
                            yMax = boxArray.optDouble(2, -1.0).toFloat(),
                            xMax = boxArray.optDouble(3, -1.0).toFloat()
                        )
                        if (candidate.isValid()) candidate else null
                    } else {
                        null
                    }

                    if (correctLetter.isNotBlank()) {
                        add(
                            SolvedQuestion(
                                numberLabel = numberLabel,
                                questionSummary = questionSummary,
                                correctLetter = correctLetter,
                                correctOptionText = correctOptionText,
                                explanation = explanation,
                                letterBox = letterBox
                            )
                        )
                    }
                }
            }

            return ParsedQuizResponse(
                hasQuestions = parsedQuestions.isNotEmpty(),
                questions = parsedQuestions
            )
        }
    }
}
