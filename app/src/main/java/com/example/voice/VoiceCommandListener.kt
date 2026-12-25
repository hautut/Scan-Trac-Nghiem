package com.example.voice

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.util.Log
import androidx.core.content.ContextCompat

private const val TAG = "VoiceCommandListener"
private const val SCAN_TRIGGER_COOLDOWN_MS = 2500L
private const val CONTROL_TRIGGER_COOLDOWN_MS = 1200L

/**
 * Continuous hands-free SpeechRecognizer loop listening for Vietnamese voice commands
 * ("Đáp án", "Ngừng", "Đóng").
 * All SpeechRecognizer interactions are strictly marshaled onto the main Looper thread.
 */
class VoiceCommandListener(
    private val context: Context,
    private val onCommandDetected: (VoiceCommand) -> Unit,
    private val onPermissionLost: () -> Unit = {}
) {

    companion object {
        fun isAvailable(context: Context): Boolean =
            SpeechRecognizer.isRecognitionAvailable(context)
    }

    private val appContext = context.applicationContext
    private val mainHandler = Handler(Looper.getMainLooper())

    private var recognizer: SpeechRecognizer? = null
    private var isStarted = false
    private var isPaused = false
    private var isListeningSessionActive = false
    private var lastScanTriggerMs = 0L
    private var lastStopTriggerMs = 0L
    private var lastCloseTriggerMs = 0L

    private val restartRunnable = Runnable {
        startRecognitionSession()
    }

    private val listener = object : RecognitionListener {
        override fun onReadyForSpeech(params: Bundle?) {}
        override fun onBeginningOfSpeech() {}
        override fun onRmsChanged(rmsdB: Float) {}
        override fun onBufferReceived(buffer: ByteArray?) {}

        override fun onEndOfSpeech() {
            isListeningSessionActive = false
        }

        override fun onError(error: Int) {
            isListeningSessionActive = false
            if (!isStarted || isPaused) return

            when (error) {
                SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS -> {
                    Log.w(TAG, "RECORD_AUDIO permission missing for SpeechRecognizer")
                    stop()
                    onPermissionLost()
                }
                SpeechRecognizer.ERROR_NO_MATCH,
                SpeechRecognizer.ERROR_SPEECH_TIMEOUT -> {
                    scheduleRestart(450L)
                }
                SpeechRecognizer.ERROR_RECOGNIZER_BUSY,
                SpeechRecognizer.ERROR_CLIENT -> {
                    recreateAndScheduleRestart(1100L)
                }
                else -> {
                    Log.d(TAG, "SpeechRecognizer error=$error, retrying")
                    recreateAndScheduleRestart(1500L)
                }
            }
        }

        override fun onResults(results: Bundle?) {
            isListeningSessionActive = false
            val matches = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION).orEmpty()
            handleTranscripts(matches)
            if (isStarted && !isPaused) {
                scheduleRestart(350L)
            }
        }

        override fun onPartialResults(partialResults: Bundle?) {
            val matches =
                partialResults?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION).orEmpty()
            handleTranscripts(matches)
        }

        override fun onEvent(eventType: Int, params: Bundle?) {}
    }

    fun start() {
        runOnMain {
            if (!isAvailable(appContext)) {
                Log.w(TAG, "Speech recognition service unavailable on device")
                return@runOnMain
            }
            if (!hasMicPermission()) {
                onPermissionLost()
                return@runOnMain
            }
            if (isStarted) return@runOnMain
            isStarted = true
            isPaused = false
            startRecognitionSession()
        }
    }

    fun setPaused(paused: Boolean) {
        runOnMain {
            if (isPaused == paused) return@runOnMain
            isPaused = paused
            mainHandler.removeCallbacks(restartRunnable)
            if (paused) {
                cancelActiveSession()
            } else if (isStarted) {
                scheduleRestart(350L)
            }
        }
    }

    fun stop() {
        runOnMain {
            isStarted = false
            isPaused = false
            mainHandler.removeCallbacks(restartRunnable)
            destroyRecognizer()
        }
    }

    private fun handleTranscripts(candidates: List<String>) {
        if (!isStarted || isPaused || candidates.isEmpty()) return
        val command = VoiceCommandMatcher.matchCommand(candidates) ?: return

        val now = SystemClock.elapsedRealtime()
        when (command) {
            VoiceCommand.SCAN -> {
                if (now - lastScanTriggerMs < SCAN_TRIGGER_COOLDOWN_MS) return
                lastScanTriggerMs = now
            }
            VoiceCommand.STOP_SCAN -> {
                if (now - lastStopTriggerMs < CONTROL_TRIGGER_COOLDOWN_MS) return
                lastStopTriggerMs = now
            }
            VoiceCommand.CLOSE_APP -> {
                if (now - lastCloseTriggerMs < CONTROL_TRIGGER_COOLDOWN_MS) return
                lastCloseTriggerMs = now
            }
        }

        Log.d(TAG, "Detected voice command=$command from candidates=$candidates")
        onCommandDetected(command)
    }

    private fun startRecognitionSession() {
        if (!isStarted || isPaused || isListeningSessionActive) return
        if (!hasMicPermission()) {
            stop()
            onPermissionLost()
            return
        }

        try {
            val instance = recognizer ?: SpeechRecognizer.createSpeechRecognizer(appContext).apply {
                setRecognitionListener(listener)
                recognizer = this
            }
            val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                putExtra(
                    RecognizerIntent.EXTRA_LANGUAGE_MODEL,
                    RecognizerIntent.LANGUAGE_MODEL_FREE_FORM
                )
                putExtra(RecognizerIntent.EXTRA_LANGUAGE, "vi-VN")
                putExtra(RecognizerIntent.EXTRA_LANGUAGE_PREFERENCE, "vi-VN")
                putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
                putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 5)
                putExtra(RecognizerIntent.EXTRA_CALLING_PACKAGE, appContext.packageName)
            }
            isListeningSessionActive = true
            instance.startListening(intent)
        } catch (e: Exception) {
            Log.e(TAG, "Failed starting SpeechRecognizer session", e)
            isListeningSessionActive = false
            recreateAndScheduleRestart(1500L)
        }
    }

    private fun scheduleRestart(delayMs: Long) {
        if (!isStarted || isPaused) return
        mainHandler.removeCallbacks(restartRunnable)
        mainHandler.postDelayed(restartRunnable, delayMs)
    }

    private fun recreateAndScheduleRestart(delayMs: Long) {
        destroyRecognizer()
        scheduleRestart(delayMs)
    }

    private fun cancelActiveSession() {
        isListeningSessionActive = false
        runCatching { recognizer?.cancel() }
    }

    private fun destroyRecognizer() {
        isListeningSessionActive = false
        runCatching { recognizer?.cancel() }
        runCatching { recognizer?.destroy() }
        recognizer = null
    }

    private fun hasMicPermission(): Boolean =
        ContextCompat.checkSelfPermission(
            appContext,
            Manifest.permission.RECORD_AUDIO
        ) == PackageManager.PERMISSION_GRANTED

    private inline fun runOnMain(crossinline block: () -> Unit) {
        if (Looper.myLooper() == Looper.getMainLooper()) {
            block()
        } else {
            mainHandler.post { block() }
        }
    }
}
