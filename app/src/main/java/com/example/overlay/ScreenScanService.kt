package com.example.overlay

import android.Manifest
import android.app.Activity
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.content.pm.ServiceInfo
import android.graphics.Bitmap
import android.graphics.Color
import android.graphics.Outline
import android.graphics.PixelFormat
import android.graphics.drawable.GradientDrawable
import android.hardware.display.DisplayManager
import android.hardware.display.VirtualDisplay
import android.media.ImageReader
import android.media.projection.MediaProjection
import android.media.projection.MediaProjectionManager
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.util.Log
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.ViewOutlineProvider
import android.view.WindowManager
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.ProgressBar
import android.widget.Toast
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.R
import com.example.data.GeminiQuizSolver
import com.example.model.ButtonStyleConfig
import com.example.model.QuizScanResult
import com.example.model.ScanButtonIcon
import com.example.model.SolvedQuestion
import com.example.util.BitmapUtils
import com.example.voice.VoiceCommand
import com.example.voice.VoiceCommandListener
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.UUID
import kotlin.math.abs

private const val TAG = "ScreenScanService"
private const val CHANNEL_ID = "khoanh_dung_screen_scan"
private const val STEALTH_CHANNEL_ID = "hau_tut_background_stealth"
private const val NOTIFICATION_ID = 4091

class ScreenScanService : Service() {

    companion object {
        const val ACTION_START = "com.example.overlay.ACTION_START"
        const val ACTION_STOP = "com.example.overlay.ACTION_STOP"
        const val ACTION_UPDATE_VOICE = "com.example.overlay.ACTION_UPDATE_VOICE"
        const val ACTION_UPDATE_BACKGROUND_MODE = "com.example.overlay.ACTION_UPDATE_BACKGROUND_MODE"
        const val ACTION_TRIGGER_SCAN = "com.example.overlay.ACTION_TRIGGER_SCAN"
        const val ACTION_TOGGLE_BUBBLE = "com.example.overlay.ACTION_TOGGLE_BUBBLE"
        const val EXTRA_RESULT_CODE = "extra_result_code"
        const val EXTRA_RESULT_DATA = "extra_result_data"

        fun start(context: Context, resultCode: Int, data: Intent) {
            val intent = Intent(context, ScreenScanService::class.java).apply {
                action = ACTION_START
                putExtra(EXTRA_RESULT_CODE, resultCode)
                putExtra(EXTRA_RESULT_DATA, data)
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                context.startForegroundService(intent)
            } else {
                context.startService(intent)
            }
        }

        fun updateVoiceMode(context: Context) {
            val intent = Intent(context, ScreenScanService::class.java).apply {
                action = ACTION_UPDATE_VOICE
            }
            runCatching { context.startService(intent) }
                .onFailure { Log.w(TAG, "Unable to dispatch ACTION_UPDATE_VOICE", it) }
        }

        fun updateBackgroundMode(context: Context) {
            val intent = Intent(context, ScreenScanService::class.java).apply {
                action = ACTION_UPDATE_BACKGROUND_MODE
            }
            runCatching { context.startService(intent) }
                .onFailure { Log.w(TAG, "Unable to dispatch ACTION_UPDATE_BACKGROUND_MODE", it) }
        }

        fun stop(context: Context) {
            val intent = Intent(context, ScreenScanService::class.java).apply {
                action = ACTION_STOP
            }
            runCatching { context.startService(intent) }
                .onFailure { Log.w(TAG, "Unable to dispatch ACTION_STOP", it) }
        }
    }

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val solver = GeminiQuizSolver()
    private val mainHandler = Handler(Looper.getMainLooper())

    private lateinit var windowManager: WindowManager
    private var mediaProjection: MediaProjection? = null
    private var virtualDisplay: VirtualDisplay? = null
    private var imageReader: ImageReader? = null

    private var displayWidth = 1080
    private var displayHeight = 1920
    private var densityDpi = 320

    private var bubbleContainer: FrameLayout? = null
    private var bubbleParams: WindowManager.LayoutParams? = null
    private var bubbleIcon: ImageView? = null
    private var bubbleSpinner: ProgressBar? = null
    private var currentBubbleSizePx: Int = 0

    private var annotationOverlayContainer: FrameLayout? = null
    private var annotationView: OnScreenAnnotationView? = null

    private var scanJob: Job? = null
    private var autoLoopJob: Job? = null
    private var consecutiveEmptyScans = 0
    private var isScanning = false
    private var voiceCommandListener: VoiceCommandListener? = null

    private val projectionCallback = object : MediaProjection.Callback() {
        override fun onStop() {
            Log.d(TAG, "MediaProjection stopped by system/user")
            mainHandler.post { stopSelfSafely() }
        }

        override fun onCapturedContentResize(width: Int, height: Int) {
            if (width > 0 && height > 0 && (width != displayWidth || height != displayHeight)) {
                Log.d(TAG, "Captured content resized: ${width}x$height")
                mainHandler.post { resizeCaptureTarget(width, height) }
            }
        }
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        windowManager = getSystemService(WindowManager::class.java)
        ScreenScanStateHolder.ensureLoaded(this)
        updateDisplayMetrics()
        createNotificationChannel()

        voiceCommandListener = VoiceCommandListener(
            context = this,
            onCommandDetected = { command ->
                when (command) {
                    VoiceCommand.SCAN -> {
                        if (!isScanning && mediaProjection != null) {
                            ScreenScanStateHolder.setScanPaused(false)
                            triggerScreenScan()
                        }
                    }
                    VoiceCommand.STOP_SCAN -> {
                        pauseScanning()
                    }
                    VoiceCommand.CLOSE_APP -> {
                        Toast.makeText(
                            this@ScreenScanService,
                            getString(R.string.voice_closing_app_toast),
                            Toast.LENGTH_SHORT
                        ).show()
                        ScreenScanStateHolder.requestCloseApp()
                        stopSelfSafely()
                    }
                }
            },
            onPermissionLost = {
                ScreenScanStateHolder.setVoiceCommandEnabled(this, false)
            }
        )

        serviceScope.launch {
            ScreenScanStateHolder.buttonConfig.collect { config ->
                applyBubbleConfig(config)
            }
        }
        serviceScope.launch {
            ScreenScanStateHolder.markOpacityConfig.collect { opacityConfig ->
                annotationView?.updateStyle(ScreenScanStateHolder.markStyle.value, opacityConfig)
            }
        }
        serviceScope.launch {
            ScreenScanStateHolder.markStyle.collect { style ->
                annotationView?.updateStyle(style, ScreenScanStateHolder.markOpacityConfig.value)
            }
        }
        serviceScope.launch {
            ScreenScanStateHolder.voiceCommandEnabled.collect { enabled ->
                applyBubbleConfig(ScreenScanStateHolder.buttonConfig.value)
                syncVoiceListener(enabled)
                if (mediaProjection != null) {
                    refreshNotification()
                }
            }
        }
        serviceScope.launch {
            ScreenScanStateHolder.backgroundStealthEnabled.collect {
                if (mediaProjection != null) {
                    refreshNotification()
                }
            }
        }
        serviceScope.launch {
            ScreenScanStateHolder.hideFloatingButton.collect {
                syncBubbleVisibility()
                if (mediaProjection != null) {
                    refreshNotification()
                }
            }
        }
        serviceScope.launch {
            ScreenScanStateHolder.isScanPaused.collect { paused ->
                if (paused) {
                    cancelAutoLoop()
                }
                applyBubbleConfig(ScreenScanStateHolder.buttonConfig.value)
                if (mediaProjection != null) {
                    refreshNotification()
                }
            }
        }
        serviceScope.launch {
            ScreenScanStateHolder.autoScrollConfig.collect { config ->
                if (!config.enabled) {
                    cancelAutoLoop()
                }
                if (mediaProjection != null) {
                    refreshNotification()
                }
            }
        }
        serviceScope.launch {
            ScreenScanStateHolder.clearOverlayEvents.collect {
                dismissAnnotationOverlay()
            }
        }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_STOP -> {
                stopSelfSafely()
                return START_NOT_STICKY
            }
            ACTION_UPDATE_VOICE -> {
                if (mediaProjection != null) {
                    startForegroundWithType()
                    syncVoiceListener(ScreenScanStateHolder.voiceCommandEnabled.value)
                }
                return START_NOT_STICKY
            }
            ACTION_UPDATE_BACKGROUND_MODE -> {
                syncBubbleVisibility()
                if (mediaProjection != null) {
                    refreshNotification()
                }
                return START_NOT_STICKY
            }
            ACTION_TOGGLE_BUBBLE -> {
                val nextHidden = !ScreenScanStateHolder.hideFloatingButton.value
                ScreenScanStateHolder.setHideFloatingButton(this, nextHidden)
                syncBubbleVisibility()
                if (mediaProjection != null) {
                    refreshNotification()
                }
                return START_NOT_STICKY
            }
            ACTION_TRIGGER_SCAN -> {
                if (!isScanning && mediaProjection != null) {
                    ScreenScanStateHolder.setScanPaused(false)
                    triggerScreenScan(initialDelayMs = 320L)
                }
                return START_NOT_STICKY
            }
            ACTION_START -> {
                startForegroundWithType()
                val resultCode = intent.getIntExtra(EXTRA_RESULT_CODE, Activity.RESULT_CANCELED)
                val resultData = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    intent.getParcelableExtra(EXTRA_RESULT_DATA, Intent::class.java)
                } else {
                    @Suppress("DEPRECATION")
                    intent.getParcelableExtra(EXTRA_RESULT_DATA)
                }

                if (resultCode != Activity.RESULT_OK || resultData == null) {
                    Log.e(TAG, "Missing MediaProjection permission result")
                    stopSelfSafely()
                    return START_NOT_STICKY
                }

                setupMediaProjection(resultCode, resultData)
                showFloatingScanButton()
                ScreenScanStateHolder.setFloatingActive(true)
                syncVoiceListener(ScreenScanStateHolder.voiceCommandEnabled.value)
            }
        }
        return START_NOT_STICKY
    }

    private fun startForegroundWithType() {
        val notification = buildNotification()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            val hasMicPermission = ContextCompat.checkSelfPermission(
                this,
                Manifest.permission.RECORD_AUDIO
            ) == PackageManager.PERMISSION_GRANTED
            val wantMic = ScreenScanStateHolder.voiceCommandEnabled.value && hasMicPermission
            val fgsType = if (wantMic) {
                ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PROJECTION or
                    ServiceInfo.FOREGROUND_SERVICE_TYPE_MICROPHONE
            } else {
                ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PROJECTION
            }
            try {
                startForeground(NOTIFICATION_ID, notification, fgsType)
            } catch (e: SecurityException) {
                if (wantMic) {
                    Log.w(TAG, "Microphone FGS denied; falling back to mediaProjection only", e)
                    ScreenScanStateHolder.setVoiceCommandEnabled(this, false)
                    startForeground(
                        NOTIFICATION_ID,
                        buildNotification(),
                        ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PROJECTION
                    )
                } else {
                    throw e
                }
            }
        } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            startForeground(
                NOTIFICATION_ID,
                notification,
                ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PROJECTION
            )
        } else {
            startForeground(NOTIFICATION_ID, notification)
        }
    }

    private fun syncVoiceListener(enabled: Boolean) {
        if (enabled && mediaProjection != null) {
            voiceCommandListener?.start()
        } else {
            voiceCommandListener?.stop()
        }
    }

    private fun setupMediaProjection(resultCode: Int, resultData: Intent) {
        teardownProjectionOnly()
        val manager = getSystemService(MediaProjectionManager::class.java)
        val projection = manager.getMediaProjection(resultCode, resultData)
        if (projection == null) {
            stopSelfSafely()
            return
        }
        mediaProjection = projection
        projection.registerCallback(projectionCallback, mainHandler)

        updateDisplayMetrics()
        createImageReaderAndVirtualDisplay(projection)
    }

    private fun createImageReaderAndVirtualDisplay(projection: MediaProjection) {
        imageReader?.close()
        virtualDisplay?.release()

        val reader = ImageReader.newInstance(
            displayWidth,
            displayHeight,
            PixelFormat.RGBA_8888,
            2
        )
        imageReader = reader
        virtualDisplay = projection.createVirtualDisplay(
            "KhoanhDungScreenCapture",
            displayWidth,
            displayHeight,
            densityDpi,
            DisplayManager.VIRTUAL_DISPLAY_FLAG_AUTO_MIRROR,
            reader.surface,
            null,
            mainHandler
        )
    }

    private fun resizeCaptureTarget(width: Int, height: Int) {
        val projection = mediaProjection ?: return
        displayWidth = width
        displayHeight = height
        imageReader?.close()
        val reader = ImageReader.newInstance(width, height, PixelFormat.RGBA_8888, 2)
        imageReader = reader
        virtualDisplay?.resize(width, height, densityDpi)
        virtualDisplay?.surface = reader.surface
    }

    private fun updateDisplayMetrics() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            val bounds = windowManager.maximumWindowMetrics.bounds
            displayWidth = bounds.width().coerceAtLeast(1)
            displayHeight = bounds.height().coerceAtLeast(1)
            densityDpi = resources.displayMetrics.densityDpi
        } else {
            val metrics = resources.displayMetrics
            displayWidth = metrics.widthPixels.coerceAtLeast(1)
            displayHeight = metrics.heightPixels.coerceAtLeast(1)
            densityDpi = metrics.densityDpi
        }
    }

    private fun showFloatingScanButton() {
        if (bubbleContainer != null) return

        val config = ScreenScanStateHolder.buttonConfig.value
        val density = resources.displayMetrics.density
        val sizePx = (config.sizeDp * density).toInt().coerceAtLeast(1)
        currentBubbleSizePx = sizePx

        val container = FrameLayout(this).apply {
            background = GradientDrawable(
                GradientDrawable.Orientation.TL_BR,
                intArrayOf(Color.parseColor("#1D4ED8"), Color.parseColor("#2563EB"))
            ).apply {
                shape = GradientDrawable.OVAL
                setStroke((2.5f * density).toInt(), Color.argb(235, 255, 255, 255))
            }
            outlineProvider = object : ViewOutlineProvider() {
                override fun getOutline(view: View, outline: Outline) {
                    outline.setOval(0, 0, view.width, view.height)
                }
            }
            clipToOutline = true
            elevation = 12 * density
            contentDescription = getString(R.string.scan_button_desc)
        }

        val icon = ImageView(this)
        val spinner = ProgressBar(this).apply {
            isIndeterminate = true
            visibility = View.GONE
            indeterminateTintList = android.content.res.ColorStateList.valueOf(Color.WHITE)
        }

        container.addView(icon)
        container.addView(spinner)

        val layoutType = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
        } else {
            @Suppress("DEPRECATION")
            WindowManager.LayoutParams.TYPE_PHONE
        }

        val params = WindowManager.LayoutParams(
            sizePx,
            sizePx,
            layoutType,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.START
            x = (displayWidth - sizePx - (16 * density).toInt()).coerceAtLeast(0)
            y = (displayHeight * 0.42f).toInt()
        }

        var initialX = 0
        var initialY = 0
        var initialTouchX = 0f
        var initialTouchY = 0f
        var moved = false

        container.setOnTouchListener { view, event ->
            when (event.actionMasked) {
                MotionEvent.ACTION_DOWN -> {
                    initialX = params.x
                    initialY = params.y
                    initialTouchX = event.rawX
                    initialTouchY = event.rawY
                    moved = false
                    true
                }
                MotionEvent.ACTION_MOVE -> {
                    val dx = (event.rawX - initialTouchX).toInt()
                    val dy = (event.rawY - initialTouchY).toInt()
                    if (abs(dx) > 10 || abs(dy) > 10) {
                        moved = true
                    }
                    val currentSize = currentBubbleSizePx.coerceAtLeast(1)
                    params.x = (initialX + dx).coerceIn(0, (displayWidth - currentSize).coerceAtLeast(0))
                    params.y = (initialY + dy).coerceIn(0, (displayHeight - currentSize).coerceAtLeast(0))
                    if (container.isAttachedToWindow) {
                        runCatching { windowManager.updateViewLayout(container, params) }
                    }
                    true
                }
                MotionEvent.ACTION_UP -> {
                    if (!moved && !isScanning) {
                        view.performClick()
                        ScreenScanStateHolder.setScanPaused(false)
                        triggerScreenScan()
                    }
                    true
                }
                else -> false
            }
        }

        windowManager.addView(container, params)
        bubbleContainer = container
        bubbleParams = params
        bubbleIcon = icon
        bubbleSpinner = spinner

        applyBubbleConfig(config)
        syncBubbleVisibility()
    }

    private fun syncBubbleVisibility() {
        val container = bubbleContainer ?: return
        val shouldHide = ScreenScanStateHolder.hideFloatingButton.value
        container.visibility = if (shouldHide) View.GONE else View.VISIBLE
    }

    private fun applyBubbleConfig(config: ButtonStyleConfig) {
        val container = bubbleContainer ?: return
        val params = bubbleParams ?: return
        val iconView = bubbleIcon ?: return
        val spinnerView = bubbleSpinner ?: return

        val density = resources.displayMetrics.density
        val sizePx = (config.sizeDp * density).toInt().coerceAtLeast(1)
        currentBubbleSizePx = sizePx

        params.width = sizePx
        params.height = sizePx
        params.x = params.x.coerceIn(0, (displayWidth - sizePx).coerceAtLeast(0))
        params.y = params.y.coerceIn(0, (displayHeight - sizePx).coerceAtLeast(0))

        if (config.icon == ScanButtonIcon.CUSTOM && config.customBitmap != null) {
            iconView.layoutParams = FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.MATCH_PARENT,
                Gravity.CENTER
            )
            iconView.scaleType = ImageView.ScaleType.CENTER_CROP
            iconView.clearColorFilter()
            iconView.setImageBitmap(config.customBitmap)
        } else {
            val iconPx = (sizePx * 0.50f).toInt().coerceAtLeast(6)
            iconView.layoutParams = FrameLayout.LayoutParams(iconPx, iconPx, Gravity.CENTER)
            iconView.scaleType = ImageView.ScaleType.FIT_CENTER
            iconView.setColorFilter(Color.WHITE)
            iconView.setImageResource(config.icon.drawableRes)
        }

        val spinnerPx = (sizePx * 0.52f).toInt().coerceAtLeast(6)
        spinnerView.layoutParams = FrameLayout.LayoutParams(spinnerPx, spinnerPx, Gravity.CENTER)

        val borderColor = when {
            ScreenScanStateHolder.isScanPaused.value -> Color.rgb(245, 158, 11)
            ScreenScanStateHolder.voiceCommandEnabled.value -> Color.rgb(16, 185, 129)
            else -> Color.argb(235, 255, 255, 255)
        }
        val strokePx = ((config.sizeDp / 64f) * 2.5f * density).toInt().coerceAtLeast(1)
        (container.background as? GradientDrawable)?.setStroke(strokePx, borderColor)
        container.alpha = config.opacity.coerceIn(
            ButtonStyleConfig.MIN_BUTTON_OPACITY,
            ButtonStyleConfig.MAX_BUTTON_OPACITY
        )

        if (container.isAttachedToWindow) {
            runCatching { windowManager.updateViewLayout(container, params) }
        }
    }

    private fun triggerScreenScan(
        initialDelayMs: Long = 140L,
        fromAutoLoop: Boolean = false
    ) {
        if (isScanning) return
        if (!fromAutoLoop) {
            consecutiveEmptyScans = 0
            cancelAutoLoop()
        }
        scanJob?.cancel()
        scanJob = serviceScope.launch {
            isScanning = true
            ScreenScanStateHolder.setCurrentlyScanning(true)
            dismissAnnotationOverlay()
            if (!ScreenScanStateHolder.hideFloatingButton.value) {
                bubbleContainer?.visibility = View.INVISIBLE
            }
            delay(initialDelayMs)

            val captured = withContext(Dispatchers.Default) {
                captureLatestBitmap()
            }

            syncBubbleVisibility()
            setBubbleLoading(true)

            if (captured == null) {
                setBubbleLoading(false)
                isScanning = false
                ScreenScanStateHolder.setCurrentlyScanning(false)
                Toast.makeText(
                    this@ScreenScanService,
                    "Không thể chụp màn hình lúc này. Hãy thử chạm lại nút tròn.",
                    Toast.LENGTH_SHORT
                ).show()
                return@launch
            }

            var shouldScheduleNext = false
            try {
                val parsed = withContext(Dispatchers.IO) {
                    val scaled = BitmapUtils.rotateAndScaleBitmap(captured, 0f)
                    val prepared = BitmapUtils.ensureJpegUnderLimit(scaled)
                    solver.solveFromBitmap(prepared) to prepared
                }
                val (response, bitmap) = parsed
                setBubbleLoading(false)

                if (!response.hasQuestions || response.questions.isEmpty()) {
                    if (fromAutoLoop) {
                        consecutiveEmptyScans += 1
                        if (consecutiveEmptyScans >= AutoScrollPlanner.MAX_CONSECUTIVE_EMPTY_SCANS) {
                            ScreenScanStateHolder.setScanPaused(true)
                            Toast.makeText(
                                this@ScreenScanService,
                                getString(R.string.auto_scroll_stopped_no_questions_toast),
                                Toast.LENGTH_SHORT
                            ).show()
                        } else {
                            shouldScheduleNext = AutoScrollPlanner.shouldContinueLoop(
                                autoScrollEnabled = ScreenScanStateHolder.autoScrollConfig.value.enabled,
                                isScanPaused = ScreenScanStateHolder.isScanPaused.value,
                                hasActiveProjection = mediaProjection != null,
                                consecutiveEmptyScans = consecutiveEmptyScans
                            )
                        }
                    } else {
                        Toast.makeText(
                            this@ScreenScanService,
                            getString(R.string.no_question_found),
                            Toast.LENGTH_SHORT
                        ).show()
                    }
                    return@launch
                }

                consecutiveEmptyScans = 0
                ScreenScanStateHolder.addScanResult(
                    QuizScanResult(
                        id = UUID.randomUUID().toString(),
                        bitmap = bitmap,
                        questions = response.questions,
                        timestampMs = System.currentTimeMillis()
                    )
                )

                showResultOverlay(questions = response.questions)
                performAutoTapIfEnabled(questions = response.questions)

                shouldScheduleNext = AutoScrollPlanner.shouldContinueLoop(
                    autoScrollEnabled = ScreenScanStateHolder.autoScrollConfig.value.enabled,
                    isScanPaused = ScreenScanStateHolder.isScanPaused.value,
                    hasActiveProjection = mediaProjection != null,
                    consecutiveEmptyScans = consecutiveEmptyScans
                )
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "On-screen Gemini scan timed out", e)
                Toast.makeText(
                    this@ScreenScanService,
                    "Kết nối tới Gemini quá thời gian chờ. Vui lòng thử lại.",
                    Toast.LENGTH_SHORT
                ).show()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "On-screen Gemini scan failed", e)
                Toast.makeText(
                    this@ScreenScanService,
                    e.localizedMessage ?: "Không thể tra cứu đáp án lúc này.",
                    Toast.LENGTH_SHORT
                ).show()
            } finally {
                setBubbleLoading(false)
                isScanning = false
                ScreenScanStateHolder.setCurrentlyScanning(false)
                if (shouldScheduleNext) {
                    scheduleNextAutoScrollAndScan()
                }
            }
        }
    }

    private fun scheduleNextAutoScrollAndScan() {
        cancelAutoLoop()
        val config = ScreenScanStateHolder.autoScrollConfig.value
        if (!config.enabled || ScreenScanStateHolder.isScanPaused.value || mediaProjection == null) {
            return
        }
        autoLoopJob = serviceScope.launch {
            delay(AutoScrollPlanner.computeWaitDelayMs(config.waitSeconds))

            val latestConfig = ScreenScanStateHolder.autoScrollConfig.value
            if (!AutoScrollPlanner.shouldContinueLoop(
                    autoScrollEnabled = latestConfig.enabled,
                    isScanPaused = ScreenScanStateHolder.isScanPaused.value,
                    hasActiveProjection = mediaProjection != null,
                    consecutiveEmptyScans = consecutiveEmptyScans
                )
            ) {
                return@launch
            }

            dismissAnnotationOverlay()

            if (latestConfig.swipeEnabled) {
                val a11yService = AutoTapAccessibilityService.instance
                if (a11yService == null) {
                    if (!AutoTapAccessibilityService.isServiceEnabled(this@ScreenScanService)) {
                        ScreenScanStateHolder.refreshAccessibilityStatus(this@ScreenScanService)
                    }
                    ScreenScanStateHolder.setScanPaused(true)
                    Toast.makeText(
                        this@ScreenScanService,
                        getString(R.string.auto_scroll_needs_a11y_toast),
                        Toast.LENGTH_SHORT
                    ).show()
                    return@launch
                }

                val swipe = AutoScrollPlanner.computeVerticalSwipe(
                    screenWidth = displayWidth,
                    screenHeight = displayHeight,
                    distancePercent = latestConfig.swipeDistancePercent
                )
                if (swipe != null) {
                    val bubble = bubbleContainer
                    val bParams = bubbleParams
                    val overlapsBubble = bubble != null &&
                        bParams != null &&
                        bubble.visibility == View.VISIBLE &&
                        swipe.startX >= (bParams.x - 16f) &&
                        swipe.startX <= (bParams.x + currentBubbleSizePx + 16f)
                    if (overlapsBubble) {
                        bubble?.visibility = View.INVISIBLE
                        delay(40L)
                    }
                    val swiped = a11yService.swipeVertical(
                        startX = swipe.startX,
                        startY = swipe.startY,
                        endX = swipe.endX,
                        endY = swipe.endY,
                        durationMs = swipe.durationMs
                    )
                    Log.d(
                        TAG,
                        "Auto-scroll swipe (${swipe.startX},${swipe.startY})->(${swipe.endX},${swipe.endY}) -> $swiped"
                    )
                    if (overlapsBubble) {
                        syncBubbleVisibility()
                    }
                    delay(550L)
                }
            }

            if (AutoScrollPlanner.shouldContinueLoop(
                    autoScrollEnabled = ScreenScanStateHolder.autoScrollConfig.value.enabled,
                    isScanPaused = ScreenScanStateHolder.isScanPaused.value,
                    hasActiveProjection = mediaProjection != null,
                    consecutiveEmptyScans = consecutiveEmptyScans
                )
            ) {
                triggerScreenScan(initialDelayMs = 180L, fromAutoLoop = true)
            }
        }
    }

    private fun cancelAutoLoop() {
        autoLoopJob?.cancel()
        autoLoopJob = null
    }

    private fun pauseScanning() {
        cancelAutoLoop()
        consecutiveEmptyScans = 0
        scanJob?.cancel()
        scanJob = null
        isScanning = false
        ScreenScanStateHolder.setCurrentlyScanning(false)
        setBubbleLoading(false)
        syncBubbleVisibility()
        dismissAnnotationOverlay()
        ScreenScanStateHolder.setScanPaused(true)
        Toast.makeText(
            this,
            getString(R.string.voice_paused_scan_toast),
            Toast.LENGTH_SHORT
        ).show()
    }

    private suspend fun performAutoTapIfEnabled(questions: List<SolvedQuestion>) {
        if (!ScreenScanStateHolder.autoTapEnabled.value) return
        val a11yService = AutoTapAccessibilityService.instance
        if (a11yService == null) {
            if (!AutoTapAccessibilityService.isServiceEnabled(this)) {
                ScreenScanStateHolder.refreshAccessibilityStatus(this)
                Toast.makeText(
                    this,
                    getString(R.string.auto_tap_permission_needed_toast),
                    Toast.LENGTH_SHORT
                ).show()
            }
            return
        }

        val tapPoints = AutoTapPlanner.computeTapPoints(
            questions = questions,
            screenWidth = displayWidth,
            screenHeight = displayHeight
        )
        if (tapPoints.isEmpty()) return

        delay(140L)

        for ((index, point) in tapPoints.withIndex()) {
            val bubble = bubbleContainer
            val bParams = bubbleParams
            val overlapsBubble = bubble != null &&
                bParams != null &&
                bubble.visibility == View.VISIBLE &&
                AutoTapPlanner.overlapsRect(
                    x = point.x,
                    y = point.y,
                    rectLeft = bParams.x.toFloat(),
                    rectTop = bParams.y.toFloat(),
                    rectRight = (bParams.x + currentBubbleSizePx).toFloat(),
                    rectBottom = (bParams.y + currentBubbleSizePx).toFloat()
                )
            if (overlapsBubble) {
                bubble?.visibility = View.INVISIBLE
                delay(40L)
            }

            ScreenScanStateHolder.markAutoTapPerformed()
            val tapped = a11yService.tapPoint(point.x, point.y)
            ScreenScanStateHolder.markAutoTapPerformed()
            Log.d(
                TAG,
                "Auto-tap ${point.questionLabel} (${point.correctLetter}) at (${point.x}, ${point.y}) -> $tapped"
            )

            if (overlapsBubble) {
                syncBubbleVisibility()
            }
            if (index < tapPoints.lastIndex) {
                delay(240L)
            }
        }
    }

    private fun captureLatestBitmap(): Bitmap? {
        val reader = imageReader ?: return null
        var image = reader.acquireLatestImage()
        if (image == null) {
            Thread.sleep(100)
            image = reader.acquireLatestImage()
        }
        val img = image ?: return null
        return try {
            val plane = img.planes[0]
            val buffer = plane.buffer
            val pixelStride = plane.pixelStride
            val rowStride = plane.rowStride
            val rowPadding = rowStride - pixelStride * img.width
            val rawWidth = img.width + rowPadding / pixelStride
            val rawBitmap = Bitmap.createBitmap(rawWidth, img.height, Bitmap.Config.ARGB_8888)
            rawBitmap.copyPixelsFromBuffer(buffer)
            if (rawWidth != img.width) {
                val cropped = Bitmap.createBitmap(rawBitmap, 0, 0, img.width, img.height)
                rawBitmap.recycle()
                cropped
            } else {
                rawBitmap
            }
        } catch (e: Exception) {
            Log.e(TAG, "Failed converting ImageReader frame to Bitmap", e)
            null
        } finally {
            img.close()
        }
    }

    private fun showResultOverlay(questions: List<SolvedQuestion>) {
        dismissAnnotationOverlay()

        val root = FrameLayout(this).apply {
            setBackgroundColor(Color.TRANSPARENT)
        }

        val canvasView = OnScreenAnnotationView(this).apply {
            layoutParams = FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.MATCH_PARENT
            )
            setAnnotations(
                questions = questions,
                markStyle = ScreenScanStateHolder.markStyle.value,
                opacityConfig = ScreenScanStateHolder.markOpacityConfig.value,
                captureWidth = displayWidth,
                captureHeight = displayHeight,
                animate = true
            )
        }
        root.addView(canvasView)

        val layoutType = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
        } else {
            @Suppress("DEPRECATION")
            WindowManager.LayoutParams.TYPE_PHONE
        }

        val params = WindowManager.LayoutParams(
            WindowManager.LayoutParams.MATCH_PARENT,
            WindowManager.LayoutParams.MATCH_PARENT,
            layoutType,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE or
                WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or
                WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS,
            PixelFormat.TRANSLUCENT
        ).apply {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                layoutInDisplayCutoutMode =
                    WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
            }
        }

        windowManager.addView(root, params)
        annotationOverlayContainer = root
        annotationView = canvasView
        ScreenScanStateHolder.setAnnotationOverlayVisible(true)

        // Keep floating scan button on top so user can tap to scan the next question anytime
        bubbleContainer?.let { bubble ->
            bubbleParams?.let { bParams ->
                runCatching {
                    if (bubble.isAttachedToWindow) {
                        windowManager.removeView(bubble)
                    }
                    windowManager.addView(bubble, bParams)
                    syncBubbleVisibility()
                }
            }
        }
    }

    private fun dismissAnnotationOverlay() {
        annotationOverlayContainer?.let { view ->
            runCatching { windowManager.removeView(view) }
        }
        annotationOverlayContainer = null
        annotationView = null
        ScreenScanStateHolder.setAnnotationOverlayVisible(false)
    }

    private fun setBubbleLoading(loading: Boolean) {
        bubbleIcon?.visibility = if (loading) View.GONE else View.VISIBLE
        bubbleSpinner?.visibility = if (loading) View.VISIBLE else View.GONE
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager = getSystemService(NotificationManager::class.java)
            val standardChannel = NotificationChannel(
                CHANNEL_ID,
                getString(R.string.notification_channel_name),
                NotificationManager.IMPORTANCE_LOW
            )
            val stealthChannel = NotificationChannel(
                STEALTH_CHANNEL_ID,
                getString(R.string.notification_stealth_channel_name),
                NotificationManager.IMPORTANCE_MIN
            ).apply {
                setShowBadge(false)
                lockscreenVisibility = Notification.VISIBILITY_SECRET
                enableLights(false)
                enableVibration(false)
            }
            manager.createNotificationChannel(standardChannel)
            manager.createNotificationChannel(stealthChannel)
        }
    }

    private fun refreshNotification() {
        val manager = getSystemService(NotificationManager::class.java)
        manager.notify(NOTIFICATION_ID, buildNotification())
    }

    private fun buildNotification(): Notification {
        val openAppIntent = PendingIntent.getActivity(
            this,
            0,
            Intent(this, MainActivity::class.java),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
        val stopIntent = PendingIntent.getService(
            this,
            1,
            Intent(this, ScreenScanService::class.java).apply { action = ACTION_STOP },
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
        val scanIntent = PendingIntent.getService(
            this,
            2,
            Intent(this, ScreenScanService::class.java).apply { action = ACTION_TRIGGER_SCAN },
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
        val toggleBubbleIntent = PendingIntent.getService(
            this,
            3,
            Intent(this, ScreenScanService::class.java).apply { action = ACTION_TOGGLE_BUBBLE },
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )

        val isStealth = ScreenScanStateHolder.backgroundStealthEnabled.value
        val isHidden = ScreenScanStateHolder.hideFloatingButton.value
        val isPaused = ScreenScanStateHolder.isScanPaused.value
        val channelId = if (isStealth) STEALTH_CHANNEL_ID else CHANNEL_ID

        val titleRes = if (isStealth) R.string.notification_stealth_title else R.string.notification_title
        val bodyRes = when {
            isPaused -> R.string.notification_body_paused
            isStealth -> R.string.notification_stealth_body
            ScreenScanStateHolder.autoScrollConfig.value.enabled -> R.string.notification_body_auto_scroll
            ScreenScanStateHolder.voiceCommandEnabled.value -> R.string.notification_body_voice
            else -> R.string.notification_body
        }
        val toggleBubbleRes = if (isHidden) {
            R.string.notification_show_btn_action
        } else {
            R.string.notification_hide_btn_action
        }

        return NotificationCompat.Builder(this, channelId)
            .setSmallIcon(if (isStealth) R.drawable.ic_btn_dot else R.drawable.ic_btn_sparkle)
            .setContentTitle(getString(titleRes))
            .setContentText(getString(bodyRes))
            .setContentIntent(openAppIntent)
            .setSilent(isStealth)
            .setPriority(if (isStealth) NotificationCompat.PRIORITY_MIN else NotificationCompat.PRIORITY_LOW)
            .setVisibility(
                if (isStealth) NotificationCompat.VISIBILITY_SECRET else NotificationCompat.VISIBILITY_PRIVATE
            )
            .addAction(0, getString(R.string.notification_scan_action), scanIntent)
            .addAction(0, getString(toggleBubbleRes), toggleBubbleIntent)
            .addAction(0, getString(R.string.notification_stop_action), stopIntent)
            .setOngoing(true)
            .build()
    }

    private fun teardownProjectionOnly() {
        virtualDisplay?.release()
        virtualDisplay = null
        imageReader?.close()
        imageReader = null
        mediaProjection?.unregisterCallback(projectionCallback)
        mediaProjection?.stop()
        mediaProjection = null
    }

    private fun stopSelfSafely() {
        cancelAutoLoop()
        scanJob?.cancel()
        voiceCommandListener?.stop()
        dismissAnnotationOverlay()
        bubbleContainer?.let { runCatching { windowManager.removeView(it) } }
        bubbleContainer = null
        teardownProjectionOnly()
        ScreenScanStateHolder.setFloatingActive(false)
        stopForeground(STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    override fun onDestroy() {
        cancelAutoLoop()
        serviceScope.cancel()
        voiceCommandListener?.stop()
        dismissAnnotationOverlay()
        bubbleContainer?.let { runCatching { windowManager.removeView(it) } }
        bubbleContainer = null
        teardownProjectionOnly()
        ScreenScanStateHolder.setFloatingActive(false)
        super.onDestroy()
    }
}
