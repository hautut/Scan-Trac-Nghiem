package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.data.GeminiQuizSolver
import com.example.model.NormalizedBox
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

    @Test
    fun `read string from context`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val appName = context.getString(R.string.app_name)
        assertEquals("Hậu Tút", appName)
    }

    @Test
    fun `parseQuizJson parses valid multi-question response with bounding boxes`() {
        val json = """
            {
              "hasQuestions": true,
              "questions": [
                {
                  "numberLabel": "Câu 1",
                  "questionSummary": "Thủ đô của Việt Nam là gì?",
                  "correctLetter": "b",
                  "correctOptionText": "Hà Nội",
                  "explanation": "Hà Nội là thủ đô của nước Cộng hòa Xã hội Chủ nghĩa Việt Nam.",
                  "letterBox": [210, 120, 245, 152]
                },
                {
                  "numberLabel": "Câu 2",
                  "questionSummary": "2 + 3 = ?",
                  "correctLetter": "C.",
                  "correctOptionText": "5",
                  "explanation": "Tổng của 2 và 3 bằng 5."
                }
              ]
            }
        """.trimIndent()

        val parsed = GeminiQuizSolver.parseQuizJson(json)
        assertTrue(parsed.hasQuestions)
        assertEquals(2, parsed.questions.size)

        val q1 = parsed.questions[0]
        assertEquals("Câu 1", q1.numberLabel)
        assertEquals("B", q1.correctLetter)
        assertNotNull(q1.letterBox)
        assertEquals(210f, q1.letterBox?.yMin)
        assertEquals(120f, q1.letterBox?.xMin)

        val q2 = parsed.questions[1]
        assertEquals("C", q2.correctLetter)
        assertNull(q2.letterBox)
    }

    @Test
    fun `parseQuizJson handles empty or invalid bounding boxes gracefully`() {
        val json = """
            {
              "hasQuestions": true,
              "questions": [
                {
                  "numberLabel": "1",
                  "questionSummary": "Test",
                  "correctLetter": "A",
                  "correctOptionText": "Option A",
                  "explanation": "Vì A đúng.",
                  "letterBox": [500, 300, 400, 350]
                }
              ]
            }
        """.trimIndent()

        val parsed = GeminiQuizSolver.parseQuizJson(json)
        assertTrue(parsed.hasQuestions)
        assertNull(parsed.questions.first().letterBox)
        assertFalse(NormalizedBox(500f, 300f, 400f, 350f).isValid())
        assertTrue(NormalizedBox(100f, 50f, 140f, 90f).isValid())
    }
}
