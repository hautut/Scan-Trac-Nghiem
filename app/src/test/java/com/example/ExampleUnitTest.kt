package com.example

import com.example.model.AutoScrollConfig
import com.example.model.ButtonStyleConfig
import com.example.model.MarkOpacityConfig
import com.example.model.NormalizedBox
import com.example.model.ScanButtonIcon
import com.example.model.SolvedQuestion
import com.example.overlay.AutoScrollPlanner
import com.example.overlay.AutoTapPlanner
import com.example.overlay.BackgroundStealthState
import com.example.overlay.OverlayScrollDismissPolicy
import com.example.voice.VoiceCommand
import com.example.voice.VoiceCommandMatcher
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ExampleUnitTest {

    @Test
    fun normalizedBox_validCoordinates_returnsTrue() {
        assertTrue(NormalizedBox(100f, 50f, 140f, 90f).isValid())
        assertTrue(NormalizedBox(0f, 0f, 1000f, 1000f).isValid())
    }

    @Test
    fun normalizedBox_invalidCoordinates_returnsFalse() {
        assertFalse(NormalizedBox(500f, 300f, 400f, 350f).isValid())
        assertFalse(NormalizedBox(-1f, 0f, 100f, 100f).isValid())
        assertFalse(NormalizedBox(0f, 0f, 1001f, 100f).isValid())
        assertFalse(NormalizedBox(100f, 100f, 100f, 200f).isValid())
    }

    @Test
    fun scanButtonIcon_fromKey_resolvesKnownAndFallsBackToSparkle() {
        assertEquals(ScanButtonIcon.SPARKLE, ScanButtonIcon.fromKey("sparkle"))
        assertEquals(ScanButtonIcon.SEARCH, ScanButtonIcon.fromKey("search"))
        assertEquals(ScanButtonIcon.PENCIL, ScanButtonIcon.fromKey("pencil"))
        assertEquals(ScanButtonIcon.CIRCLE, ScanButtonIcon.fromKey("circle"))
        assertEquals(ScanButtonIcon.DOT, ScanButtonIcon.fromKey("dot"))
        assertEquals(ScanButtonIcon.CUSTOM, ScanButtonIcon.fromKey("custom"))
        assertEquals(ScanButtonIcon.SPARKLE, ScanButtonIcon.fromKey("unknown"))
        assertEquals(ScanButtonIcon.SPARKLE, ScanButtonIcon.fromKey(null))
    }

    @Test
    fun buttonStyleConfig_defaultsWithinBounds() {
        val defaults = ButtonStyleConfig()
        assertEquals(14f, ButtonStyleConfig.MIN_BUTTON_SIZE_DP)
        assertEquals(0.02f, ButtonStyleConfig.MIN_BUTTON_OPACITY)
        assertEquals(ButtonStyleConfig.DEFAULT_BUTTON_SIZE_DP, defaults.sizeDp)
        assertEquals(ButtonStyleConfig.DEFAULT_BUTTON_OPACITY, defaults.opacity)
        assertEquals(ScanButtonIcon.SPARKLE, defaults.icon)
        assertNull(defaults.customBitmap)
        assertTrue(defaults.sizeDp >= ButtonStyleConfig.MIN_BUTTON_SIZE_DP)
        assertTrue(defaults.sizeDp <= ButtonStyleConfig.MAX_BUTTON_SIZE_DP)
        assertTrue(defaults.opacity in ButtonStyleConfig.MIN_BUTTON_OPACITY..ButtonStyleConfig.MAX_BUTTON_OPACITY)
    }

    @Test
    fun markOpacityConfig_defaultsWithinBounds() {
        val defaults = MarkOpacityConfig()
        assertEquals(0.02f, MarkOpacityConfig.MIN_OPACITY)
        assertEquals(MarkOpacityConfig.DEFAULT_CIRCLE_OPACITY, defaults.circleOpacity)
        assertEquals(MarkOpacityConfig.DEFAULT_CHECK_OPACITY, defaults.checkOpacity)
        assertTrue(defaults.circleOpacity in MarkOpacityConfig.MIN_OPACITY..MarkOpacityConfig.MAX_OPACITY)
        assertTrue(defaults.checkOpacity in MarkOpacityConfig.MIN_OPACITY..MarkOpacityConfig.MAX_OPACITY)
    }

    @Test
    fun voiceCommandMatcher_detectsDapAnVariations() {
        assertTrue(VoiceCommandMatcher.containsTriggerCommand(listOf("Đáp án")))
        assertTrue(VoiceCommandMatcher.containsTriggerCommand(listOf("Đáp An")))
        assertTrue(VoiceCommandMatcher.containsTriggerCommand(listOf("đáp an")))
        assertTrue(VoiceCommandMatcher.containsTriggerCommand(listOf("dap an")))
        assertTrue(VoiceCommandMatcher.containsTriggerCommand(listOf("tìm đáp án!")))
        assertTrue(VoiceCommandMatcher.containsTriggerCommand(listOf("câu khác", "cho đáp án đi")))
    }

    @Test
    fun voiceCommandMatcher_ignoresUnrelatedPhrases() {
        assertFalse(VoiceCommandMatcher.containsTriggerCommand(emptyList()))
        assertFalse(VoiceCommandMatcher.containsTriggerCommand(listOf("câu hỏi tiếp theo")))
        assertFalse(VoiceCommandMatcher.containsTriggerCommand(listOf("đạp anh")))
        assertFalse(VoiceCommandMatcher.containsTriggerCommand(listOf("đáp")))
    }

    @Test
    fun autoTapPlanner_computesCenteredScreenCoordinatesFromValidLetterBoxes() {
        val questions = listOf(
            SolvedQuestion(
                numberLabel = "Câu 1",
                questionSummary = "Test 1",
                correctLetter = "B",
                correctOptionText = "Hà Nội",
                explanation = "Đúng",
                letterBox = NormalizedBox(yMin = 200f, xMin = 100f, yMax = 260f, xMax = 140f)
            ),
            SolvedQuestion(
                numberLabel = "Câu 2",
                questionSummary = "Test 2",
                correctLetter = "D",
                correctOptionText = "42",
                explanation = "Đúng",
                letterBox = NormalizedBox(yMin = 500f, xMin = 300f, yMax = 550f, xMax = 350f)
            )
        )

        val points = AutoTapPlanner.computeTapPoints(questions, screenWidth = 1000, screenHeight = 2000)
        assertEquals(2, points.size)
        assertEquals(120f, points[0].x, 0.01f)
        assertEquals(460f, points[0].y, 0.01f)
        assertEquals("B", points[0].correctLetter)
        assertEquals(325f, points[1].x, 0.01f)
        assertEquals(1050f, points[1].y, 0.01f)
        assertEquals("D", points[1].correctLetter)
    }

    @Test
    fun autoTapPlanner_skipsInvalidBoxesAndZeroScreenDimensions() {
        val questions = listOf(
            SolvedQuestion("1", "Q1", "A", "Opt", "Exp", letterBox = null),
            SolvedQuestion("2", "Q2", "C", "Opt", "Exp", letterBox = NormalizedBox(500f, 300f, 400f, 350f))
        )

        assertTrue(AutoTapPlanner.computeTapPoints(questions, 1080, 1920).isEmpty())
        assertTrue(
            AutoTapPlanner.computeTapPoints(
                listOf(SolvedQuestion("1", "Q1", "A", "Opt", "Exp", NormalizedBox(100f, 100f, 150f, 150f))),
                screenWidth = 0,
                screenHeight = 1920
            ).isEmpty()
        )
    }

    @Test
    fun autoTapPlanner_detectsBubbleOverlapWithMargin() {
        assertTrue(
            AutoTapPlanner.overlapsRect(
                x = 100f,
                y = 200f,
                rectLeft = 105f,
                rectTop = 190f,
                rectRight = 165f,
                rectBottom = 250f,
                marginPx = 10f
            )
        )
        assertFalse(
            AutoTapPlanner.overlapsRect(
                x = 50f,
                y = 200f,
                rectLeft = 105f,
                rectTop = 190f,
                rectRight = 165f,
                rectBottom = 250f,
                marginPx = 10f
            )
        )
    }

    @Test
    fun backgroundStealthState_derivesRecentsNotificationAndBubblePolicies() {
        val defaultState = BackgroundStealthState()
        assertFalse(defaultState.shouldExcludeFromRecents)
        assertFalse(defaultState.shouldUseMinimalNotification)
        assertTrue(defaultState.shouldShowFloatingBubble)

        val stealthWithBubble = BackgroundStealthState(stealthEnabled = true, hideFloatingButton = false)
        assertTrue(stealthWithBubble.shouldExcludeFromRecents)
        assertTrue(stealthWithBubble.shouldUseMinimalNotification)
        assertTrue(stealthWithBubble.shouldShowFloatingBubble)

        val fullStealth = BackgroundStealthState(stealthEnabled = true, hideFloatingButton = true)
        assertTrue(fullStealth.shouldExcludeFromRecents)
        assertTrue(fullStealth.shouldUseMinimalNotification)
        assertFalse(fullStealth.shouldShowFloatingBubble)
    }

    @Test
    fun voiceCommandMatcher_detectsNgungAsStopScan() {
        assertEquals(VoiceCommand.STOP_SCAN, VoiceCommandMatcher.matchCommand(listOf("Ngừng")))
        assertEquals(VoiceCommand.STOP_SCAN, VoiceCommandMatcher.matchCommand(listOf("ngừng quét")))
        assertEquals(VoiceCommand.STOP_SCAN, VoiceCommandMatcher.matchCommand(listOf("ngưng lại")))
        assertEquals(VoiceCommand.STOP_SCAN, VoiceCommandMatcher.matchCommand(listOf("ngung")))
    }

    @Test
    fun voiceCommandMatcher_detectsDongAsCloseAppWithoutFalsePositives() {
        assertEquals(VoiceCommand.CLOSE_APP, VoiceCommandMatcher.matchCommand(listOf("Đóng")))
        assertEquals(VoiceCommand.CLOSE_APP, VoiceCommandMatcher.matchCommand(listOf("đóng ứng dụng")))
        assertEquals(VoiceCommand.CLOSE_APP, VoiceCommandMatcher.matchCommand(listOf("đóng app")))
        assertEquals(VoiceCommand.CLOSE_APP, VoiceCommandMatcher.matchCommand(listOf("dong")))
        assertEquals(VoiceCommand.CLOSE_APP, VoiceCommandMatcher.matchCommand(listOf("dong ung dung")))

        // Words like "tự động" or "đồng ý" must NOT trigger CLOSE_APP
        assertNull(VoiceCommandMatcher.matchCommand(listOf("tự động")))
        assertNull(VoiceCommandMatcher.matchCommand(listOf("đồng ý")))
        assertNull(VoiceCommandMatcher.matchCommand(listOf("mùa đông")))
    }

    @Test
    fun autoScrollPlanner_computesSafeVerticalSwipeWithinSystemBarBounds() {
        val defaultSwipe = AutoScrollPlanner.computeVerticalSwipe(
            screenWidth = 1080,
            screenHeight = 2000,
            distancePercent = AutoScrollConfig.DEFAULT_SWIPE_DISTANCE_PERCENT
        )
        requireNotNull(defaultSwipe)
        assertEquals(540f, defaultSwipe.startX, 0.01f)
        assertEquals(540f, defaultSwipe.endX, 0.01f)
        assertTrue(defaultSwipe.startY > defaultSwipe.endY)
        assertTrue(defaultSwipe.startY <= 2000f * 0.84f)
        assertTrue(defaultSwipe.endY >= 2000f * 0.12f)

        val clampedLongSwipe = AutoScrollPlanner.computeVerticalSwipe(
            screenWidth = 1080,
            screenHeight = 2000,
            distancePercent = 0.99f
        )
        requireNotNull(clampedLongSwipe)
        assertTrue(clampedLongSwipe.startY <= 2000f * 0.84f)
        assertTrue(clampedLongSwipe.endY >= 2000f * 0.12f)

        assertNull(AutoScrollPlanner.computeVerticalSwipe(0, 2000, 0.55f))
        assertNull(AutoScrollPlanner.computeVerticalSwipe(1080, 0, 0.55f))
    }

    @Test
    fun autoScrollPlanner_clampsWaitDelayAndStopsAfterConsecutiveEmptyScans() {
        assertEquals(1000L, AutoScrollPlanner.computeWaitDelayMs(0.2f))
        assertEquals(2500L, AutoScrollPlanner.computeWaitDelayMs(2.5f))
        assertEquals(10000L, AutoScrollPlanner.computeWaitDelayMs(20f))

        assertTrue(
            AutoScrollPlanner.shouldContinueLoop(
                autoScrollEnabled = true,
                isScanPaused = false,
                hasActiveProjection = true,
                consecutiveEmptyScans = 2
            )
        )
        assertFalse(
            AutoScrollPlanner.shouldContinueLoop(
                autoScrollEnabled = true,
                isScanPaused = false,
                hasActiveProjection = true,
                consecutiveEmptyScans = AutoScrollPlanner.MAX_CONSECUTIVE_EMPTY_SCANS
            )
        )
        assertFalse(
            AutoScrollPlanner.shouldContinueLoop(
                autoScrollEnabled = true,
                isScanPaused = true,
                hasActiveProjection = true,
                consecutiveEmptyScans = 0
            )
        )
        assertFalse(
            AutoScrollPlanner.shouldContinueLoop(
                autoScrollEnabled = false,
                isScanPaused = false,
                hasActiveProjection = true,
                consecutiveEmptyScans = 0
            )
        )
    }

    @Test
    fun overlayScrollDismissPolicy_clearsOnVerticalScrollOutsideGraceWindow() {
        val shownAt = 1000L
        val afterGrace = shownAt + OverlayScrollDismissPolicy.POST_SHOW_GRACE_MS + 50L

        assertTrue(
            OverlayScrollDismissPolicy.shouldDismissOnScroll(
                overlayVisible = true,
                isScanning = false,
                eventPackage = "com.android.chrome",
                ownPackage = "com.aistudio.quizscanner.vmrtxq",
                scrollDeltaX = 0,
                scrollDeltaY = 120,
                nowMs = afterGrace,
                overlayShownAtMs = shownAt,
                lastAutoTapAtMs = 0L,
                lastDismissAtMs = 0L
            )
        )
        assertTrue(
            OverlayScrollDismissPolicy.shouldDismissOnScroll(
                overlayVisible = true,
                isScanning = false,
                eventPackage = "com.android.chrome",
                ownPackage = "com.aistudio.quizscanner.vmrtxq",
                scrollDeltaX = 0,
                scrollDeltaY = -80,
                nowMs = afterGrace,
                overlayShownAtMs = shownAt,
                lastAutoTapAtMs = 0L,
                lastDismissAtMs = 0L
            )
        )
        // Legacy views that report zero deltas still clear when overlay is settled
        assertTrue(
            OverlayScrollDismissPolicy.shouldDismissOnScroll(
                overlayVisible = true,
                isScanning = false,
                eventPackage = "com.android.chrome",
                ownPackage = "com.aistudio.quizscanner.vmrtxq",
                scrollDeltaX = 0,
                scrollDeltaY = 0,
                nowMs = afterGrace,
                overlayShownAtMs = shownAt,
                lastAutoTapAtMs = 0L,
                lastDismissAtMs = 0L
            )
        )
    }

    @Test
    fun overlayScrollDismissPolicy_ignoresHorizontalOwnPackageAndGracePeriods() {
        val shownAt = 1000L
        val afterGrace = shownAt + OverlayScrollDismissPolicy.POST_SHOW_GRACE_MS + 50L

        // Purely horizontal scroll ignored
        assertFalse(
            OverlayScrollDismissPolicy.shouldDismissOnScroll(
                overlayVisible = true,
                isScanning = false,
                eventPackage = "com.android.chrome",
                ownPackage = "com.aistudio.quizscanner.vmrtxq",
                scrollDeltaX = 140,
                scrollDeltaY = 0,
                nowMs = afterGrace,
                overlayShownAtMs = shownAt,
                lastAutoTapAtMs = 0L,
                lastDismissAtMs = 0L
            )
        )
        // Own app scroll ignored
        assertFalse(
            OverlayScrollDismissPolicy.shouldDismissOnScroll(
                overlayVisible = true,
                isScanning = false,
                eventPackage = "com.aistudio.quizscanner.vmrtxq",
                ownPackage = "com.aistudio.quizscanner.vmrtxq",
                scrollDeltaX = 0,
                scrollDeltaY = 100,
                nowMs = afterGrace,
                overlayShownAtMs = shownAt,
                lastAutoTapAtMs = 0L,
                lastDismissAtMs = 0L
            )
        )
        // Within post-show grace window ignored
        assertFalse(
            OverlayScrollDismissPolicy.shouldDismissOnScroll(
                overlayVisible = true,
                isScanning = false,
                eventPackage = "com.android.chrome",
                ownPackage = "com.aistudio.quizscanner.vmrtxq",
                scrollDeltaX = 0,
                scrollDeltaY = 100,
                nowMs = shownAt + 100L,
                overlayShownAtMs = shownAt,
                lastAutoTapAtMs = 0L,
                lastDismissAtMs = 0L
            )
        )
        // Within post-auto-tap grace window ignored
        assertFalse(
            OverlayScrollDismissPolicy.shouldDismissOnScroll(
                overlayVisible = true,
                isScanning = false,
                eventPackage = "com.android.chrome",
                ownPackage = "com.aistudio.quizscanner.vmrtxq",
                scrollDeltaX = 0,
                scrollDeltaY = 100,
                nowMs = afterGrace,
                overlayShownAtMs = shownAt,
                lastAutoTapAtMs = afterGrace - 100L,
                lastDismissAtMs = 0L
            )
        )
        // Overlay hidden ignored
        assertFalse(
            OverlayScrollDismissPolicy.shouldDismissOnScroll(
                overlayVisible = false,
                isScanning = false,
                eventPackage = "com.android.chrome",
                ownPackage = "com.aistudio.quizscanner.vmrtxq",
                scrollDeltaX = 0,
                scrollDeltaY = 100,
                nowMs = afterGrace,
                overlayShownAtMs = shownAt,
                lastAutoTapAtMs = 0L,
                lastDismissAtMs = 0L
            )
        )
    }
}
