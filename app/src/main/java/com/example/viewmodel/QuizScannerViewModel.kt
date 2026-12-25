package com.example.viewmodel

import android.graphics.Bitmap
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.GeminiQuizSolver
import com.example.model.MarkStyle
import com.example.model.QuizScanResult
import com.example.model.ScanUiState
import com.example.overlay.ScreenScanStateHolder
import com.example.util.BitmapUtils
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.UUID

private const val TAG = "QuizScannerViewModel"

enum class ScanMode {
    ON_SCREEN,
    CAMERA
}

class QuizScannerViewModel : ViewModel() {

    private val solver = GeminiQuizSolver()

    private val _scanMode = MutableStateFlow(ScanMode.ON_SCREEN)
    val scanMode: StateFlow<ScanMode> = _scanMode.asStateFlow()

    private val _uiState = MutableStateFlow<ScanUiState>(ScanUiState.Ready)
    val uiState: StateFlow<ScanUiState> = _uiState.asStateFlow()

    val markStyle: StateFlow<MarkStyle> = ScreenScanStateHolder.markStyle
    val isFloatingActive: StateFlow<Boolean> = ScreenScanStateHolder.isFloatingActive
    val history: StateFlow<List<QuizScanResult>> = ScreenScanStateHolder.history
    val buttonConfig = ScreenScanStateHolder.buttonConfig
    val markOpacityConfig = ScreenScanStateHolder.markOpacityConfig
    val voiceCommandEnabled = ScreenScanStateHolder.voiceCommandEnabled
    val autoTapEnabled = ScreenScanStateHolder.autoTapEnabled
    val autoScrollConfig = ScreenScanStateHolder.autoScrollConfig
    val isAccessibilityConnected = ScreenScanStateHolder.isAccessibilityConnected
    val backgroundStealthEnabled = ScreenScanStateHolder.backgroundStealthEnabled
    val hideFloatingButton = ScreenScanStateHolder.hideFloatingButton

    private val _flashEnabled = MutableStateFlow(false)
    val flashEnabled: StateFlow<Boolean> = _flashEnabled.asStateFlow()

    private val _selectedQuestionIndex = MutableStateFlow(0)
    val selectedQuestionIndex: StateFlow<Int> = _selectedQuestionIndex.asStateFlow()

    private var analyzeJob: Job? = null

    fun ensureButtonPreferencesLoaded(context: android.content.Context) {
        ScreenScanStateHolder.ensureLoaded(context)
    }

    fun refreshAccessibilityStatus(context: android.content.Context): Boolean =
        ScreenScanStateHolder.refreshAccessibilityStatus(context)

    fun setAutoTapEnabled(context: android.content.Context, enabled: Boolean) {
        ScreenScanStateHolder.setAutoTapEnabled(context, enabled)
    }

    fun setAutoScrollEnabled(context: android.content.Context, enabled: Boolean) {
        ScreenScanStateHolder.setAutoScrollEnabled(context, enabled)
    }

    fun setAutoScrollSwipeEnabled(context: android.content.Context, swipeEnabled: Boolean) {
        ScreenScanStateHolder.setAutoScrollSwipeEnabled(context, swipeEnabled)
    }

    fun updateAutoScrollWaitSeconds(context: android.content.Context, waitSeconds: Float) {
        ScreenScanStateHolder.updateAutoScrollWaitSeconds(context, waitSeconds)
    }

    fun updateAutoScrollDistancePercent(context: android.content.Context, distancePercent: Float) {
        ScreenScanStateHolder.updateAutoScrollDistancePercent(context, distancePercent)
    }

    fun setBackgroundStealthEnabled(context: android.content.Context, enabled: Boolean) {
        ScreenScanStateHolder.setBackgroundStealthEnabled(context, enabled)
        if (ScreenScanStateHolder.isFloatingActive.value) {
            com.example.overlay.ScreenScanService.updateBackgroundMode(context)
        }
    }

    fun setHideFloatingButton(context: android.content.Context, hidden: Boolean) {
        ScreenScanStateHolder.setHideFloatingButton(context, hidden)
        if (ScreenScanStateHolder.isFloatingActive.value) {
            com.example.overlay.ScreenScanService.updateBackgroundMode(context)
        }
    }

    fun setVoiceCommandEnabled(context: android.content.Context, enabled: Boolean) {
        ScreenScanStateHolder.setVoiceCommandEnabled(context, enabled)
        if (ScreenScanStateHolder.isFloatingActive.value) {
            com.example.overlay.ScreenScanService.updateVoiceMode(context)
        }
    }

    fun updateButtonSize(context: android.content.Context, sizeDp: Float) {
        ScreenScanStateHolder.updateButtonSize(context, sizeDp)
    }

    fun updateButtonOpacity(context: android.content.Context, opacity: Float) {
        ScreenScanStateHolder.updateButtonOpacity(context, opacity)
    }

    fun selectButtonIcon(context: android.content.Context, icon: com.example.model.ScanButtonIcon) {
        ScreenScanStateHolder.selectButtonIcon(context, icon)
    }

    fun setCustomButtonImage(context: android.content.Context, bitmap: Bitmap) {
        ScreenScanStateHolder.setCustomButtonImage(context, bitmap)
    }

    fun updateCircleOpacity(context: android.content.Context, opacity: Float) {
        ScreenScanStateHolder.updateCircleOpacity(context, opacity)
    }

    fun updateCheckOpacity(context: android.content.Context, opacity: Float) {
        ScreenScanStateHolder.updateCheckOpacity(context, opacity)
    }

    fun resetButtonStyle(context: android.content.Context) {
        ScreenScanStateHolder.resetButtonStyle(context)
    }

    fun setScanMode(mode: ScanMode) {
        _scanMode.value = mode
    }

    fun analyzeBitmap(bitmap: Bitmap) {
        if (_uiState.value is ScanUiState.Scanning) return

        _uiState.value = ScanUiState.Scanning(previewBitmap = bitmap)
        _selectedQuestionIndex.value = 0

        analyzeJob?.cancel()
        analyzeJob = viewModelScope.launch {
            try {
                val preparedBitmap = withContext(Dispatchers.Default) {
                    BitmapUtils.ensureJpegUnderLimit(bitmap)
                }
                val parsed = solver.solveFromBitmap(preparedBitmap)
                if (!parsed.hasQuestions || parsed.questions.isEmpty()) {
                    _uiState.value = ScanUiState.Error(
                        message = "Không nhận diện được câu hỏi trắc nghiệm rõ ràng trong ảnh. Hãy đưa camera gần hơn hoặc chọn ảnh sắc nét hơn.",
                        lastBitmap = bitmap
                    )
                    return@launch
                }

                val scanResult = QuizScanResult(
                    id = UUID.randomUUID().toString(),
                    bitmap = bitmap,
                    questions = parsed.questions,
                    timestampMs = System.currentTimeMillis()
                )
                ScreenScanStateHolder.addScanResult(scanResult)
                _uiState.value = ScanUiState.Result(scanResult)
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Gemini quiz analysis timed out", e)
                _uiState.value = ScanUiState.Error(
                    message = "Kết nối tới Gemini quá thời gian chờ. Vui lòng kiểm tra mạng và thử lại.",
                    lastBitmap = bitmap
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Gemini quiz analysis failed", e)
                _uiState.value = ScanUiState.Error(
                    message = e.localizedMessage ?: "Không thể tra cứu đáp án lúc này. Vui lòng thử lại.",
                    lastBitmap = bitmap
                )
            }
        }
    }

    fun retryLastScan() {
        val current = _uiState.value
        if (current is ScanUiState.Error && current.lastBitmap != null) {
            analyzeBitmap(current.lastBitmap)
        } else {
            resetToScanner()
        }
    }

    fun resetToScanner() {
        analyzeJob?.cancel()
        analyzeJob = null
        _uiState.value = ScanUiState.Ready
        _selectedQuestionIndex.value = 0
    }

    fun toggleMarkStyle() {
        ScreenScanStateHolder.toggleMarkStyle()
    }

    fun toggleFlash() {
        _flashEnabled.value = !_flashEnabled.value
    }

    fun selectQuestion(index: Int) {
        _selectedQuestionIndex.value = index
    }

    fun openHistoryResult(result: QuizScanResult) {
        _selectedQuestionIndex.value = 0
        _uiState.value = ScanUiState.Result(result)
    }
}
