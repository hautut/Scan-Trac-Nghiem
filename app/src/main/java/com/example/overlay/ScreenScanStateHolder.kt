package com.example.overlay

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.os.SystemClock
import com.example.model.AutoScrollConfig
import com.example.model.ButtonStyleConfig
import com.example.model.MarkOpacityConfig
import com.example.model.MarkStyle
import com.example.model.QuizScanResult
import com.example.model.ScanButtonIcon
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import java.io.File
import java.io.FileOutputStream
import kotlin.math.min

private const val MAX_SHARED_HISTORY = 20
private const val PREFS_NAME = "khoanh_dung_prefs"
private const val KEY_BUTTON_SIZE_DP = "button_size_dp"
private const val KEY_BUTTON_ICON = "button_icon"
private const val KEY_BUTTON_OPACITY = "button_opacity"
private const val KEY_CIRCLE_OPACITY = "circle_opacity"
private const val KEY_CHECK_OPACITY = "check_opacity"
private const val KEY_VOICE_COMMAND_ENABLED = "voice_command_enabled"
private const val KEY_AUTO_TAP_ENABLED = "auto_tap_enabled"
private const val KEY_AUTO_SCROLL_ENABLED = "auto_scroll_enabled"
private const val KEY_AUTO_SCROLL_SWIPE_ENABLED = "auto_scroll_swipe_enabled"
private const val KEY_AUTO_SCROLL_WAIT_SECONDS = "auto_scroll_wait_seconds"
private const val KEY_AUTO_SCROLL_DISTANCE_PERCENT = "auto_scroll_distance_percent"
private const val KEY_BACKGROUND_STEALTH_ENABLED = "background_stealth_enabled"
private const val KEY_HIDE_FLOATING_BUTTON = "hide_floating_button"
private const val CUSTOM_ICON_FILENAME = "custom_scan_button.png"

/**
 * Shared in-process state linking the foreground ScreenScanService and the Compose UI,
 * including persisted scan button customization, answer mark opacity, and voice trigger settings.
 */
object ScreenScanStateHolder {

    private var initialized = false

    private val _isFloatingActive = MutableStateFlow(false)
    val isFloatingActive: StateFlow<Boolean> = _isFloatingActive.asStateFlow()

    private val _isScanPaused = MutableStateFlow(false)
    val isScanPaused: StateFlow<Boolean> = _isScanPaused.asStateFlow()

    private val _markStyle = MutableStateFlow(MarkStyle.CIRCLE)
    val markStyle: StateFlow<MarkStyle> = _markStyle.asStateFlow()

    private val _history = MutableStateFlow<List<QuizScanResult>>(emptyList())
    val history: StateFlow<List<QuizScanResult>> = _history.asStateFlow()

    private val _buttonConfig = MutableStateFlow(ButtonStyleConfig())
    val buttonConfig: StateFlow<ButtonStyleConfig> = _buttonConfig.asStateFlow()

    private val _markOpacityConfig = MutableStateFlow(MarkOpacityConfig())
    val markOpacityConfig: StateFlow<MarkOpacityConfig> = _markOpacityConfig.asStateFlow()

    private val _voiceCommandEnabled = MutableStateFlow(false)
    val voiceCommandEnabled: StateFlow<Boolean> = _voiceCommandEnabled.asStateFlow()

    private val _autoTapEnabled = MutableStateFlow(false)
    val autoTapEnabled: StateFlow<Boolean> = _autoTapEnabled.asStateFlow()

    private val _autoScrollConfig = MutableStateFlow(AutoScrollConfig())
    val autoScrollConfig: StateFlow<AutoScrollConfig> = _autoScrollConfig.asStateFlow()

    private val _isAccessibilityConnected = MutableStateFlow(false)
    val isAccessibilityConnected: StateFlow<Boolean> = _isAccessibilityConnected.asStateFlow()

    private val _backgroundStealthEnabled = MutableStateFlow(false)
    val backgroundStealthEnabled: StateFlow<Boolean> = _backgroundStealthEnabled.asStateFlow()

    private val _hideFloatingButton = MutableStateFlow(false)
    val hideFloatingButton: StateFlow<Boolean> = _hideFloatingButton.asStateFlow()

    private val _closeAppEvents = MutableSharedFlow<Unit>(extraBufferCapacity = 1)
    val closeAppEvents: SharedFlow<Unit> = _closeAppEvents.asSharedFlow()

    private val _clearOverlayEvents = MutableSharedFlow<Unit>(extraBufferCapacity = 1)
    val clearOverlayEvents: SharedFlow<Unit> = _clearOverlayEvents.asSharedFlow()

    private val _isAnnotationOverlayVisible = MutableStateFlow(false)
    val isAnnotationOverlayVisible: StateFlow<Boolean> = _isAnnotationOverlayVisible.asStateFlow()

    @Volatile
    var overlayShownAtMs: Long = 0L
        private set

    @Volatile
    var lastAutoTapAtMs: Long = 0L
        private set

    @Volatile
    var isCurrentlyScanning: Boolean = false
        private set

    fun requestCloseApp() {
        _closeAppEvents.tryEmit(Unit)
    }

    fun requestClearOverlay() {
        if (!_isAnnotationOverlayVisible.value) return
        _isAnnotationOverlayVisible.value = false
        _clearOverlayEvents.tryEmit(Unit)
    }

    fun setAnnotationOverlayVisible(visible: Boolean) {
        _isAnnotationOverlayVisible.value = visible
        overlayShownAtMs = if (visible) SystemClock.elapsedRealtime() else 0L
    }

    fun markAutoTapPerformed() {
        lastAutoTapAtMs = SystemClock.elapsedRealtime()
    }

    fun setCurrentlyScanning(scanning: Boolean) {
        isCurrentlyScanning = scanning
    }

    fun ensureLoaded(context: Context) {
        if (initialized) return
        synchronized(this) {
            if (initialized) return
            val appCtx = context.applicationContext
            val prefs = appCtx.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            val savedSize = prefs.getFloat(
                KEY_BUTTON_SIZE_DP,
                ButtonStyleConfig.DEFAULT_BUTTON_SIZE_DP
            ).coerceIn(ButtonStyleConfig.MIN_BUTTON_SIZE_DP, ButtonStyleConfig.MAX_BUTTON_SIZE_DP)
            val savedIcon = ScanButtonIcon.fromKey(prefs.getString(KEY_BUTTON_ICON, null))
            val customFile = File(appCtx.filesDir, CUSTOM_ICON_FILENAME)
            val customBitmap = if (customFile.exists()) {
                BitmapFactory.decodeFile(customFile.absolutePath)
            } else {
                null
            }
            val resolvedIcon = if (savedIcon == ScanButtonIcon.CUSTOM && customBitmap == null) {
                ScanButtonIcon.SPARKLE
            } else {
                savedIcon
            }
            val savedCircleOpacity = prefs.getFloat(
                KEY_CIRCLE_OPACITY,
                MarkOpacityConfig.DEFAULT_CIRCLE_OPACITY
            ).coerceIn(MarkOpacityConfig.MIN_OPACITY, MarkOpacityConfig.MAX_OPACITY)
            val savedCheckOpacity = prefs.getFloat(
                KEY_CHECK_OPACITY,
                MarkOpacityConfig.DEFAULT_CHECK_OPACITY
            ).coerceIn(MarkOpacityConfig.MIN_OPACITY, MarkOpacityConfig.MAX_OPACITY)
            val savedVoiceEnabled = prefs.getBoolean(KEY_VOICE_COMMAND_ENABLED, false)
            val savedAutoTapEnabled = prefs.getBoolean(KEY_AUTO_TAP_ENABLED, false)
            val savedAutoScrollEnabled = prefs.getBoolean(KEY_AUTO_SCROLL_ENABLED, false)
            val savedAutoScrollSwipe = prefs.getBoolean(KEY_AUTO_SCROLL_SWIPE_ENABLED, true)
            val savedAutoScrollWait = prefs.getFloat(
                KEY_AUTO_SCROLL_WAIT_SECONDS,
                AutoScrollConfig.DEFAULT_WAIT_SECONDS
            ).coerceIn(AutoScrollConfig.MIN_WAIT_SECONDS, AutoScrollConfig.MAX_WAIT_SECONDS)
            val savedAutoScrollDistance = prefs.getFloat(
                KEY_AUTO_SCROLL_DISTANCE_PERCENT,
                AutoScrollConfig.DEFAULT_SWIPE_DISTANCE_PERCENT
            ).coerceIn(
                AutoScrollConfig.MIN_SWIPE_DISTANCE_PERCENT,
                AutoScrollConfig.MAX_SWIPE_DISTANCE_PERCENT
            )
            val savedStealthEnabled = prefs.getBoolean(KEY_BACKGROUND_STEALTH_ENABLED, false)
            val savedHideFloating = prefs.getBoolean(KEY_HIDE_FLOATING_BUTTON, false)
            val a11yConnected = AutoTapAccessibilityService.isServiceEnabled(appCtx)
            val savedButtonOpacity = prefs.getFloat(
                KEY_BUTTON_OPACITY,
                ButtonStyleConfig.DEFAULT_BUTTON_OPACITY
            ).coerceIn(ButtonStyleConfig.MIN_BUTTON_OPACITY, ButtonStyleConfig.MAX_BUTTON_OPACITY)

            _buttonConfig.value = ButtonStyleConfig(
                sizeDp = savedSize,
                icon = resolvedIcon,
                customBitmap = customBitmap,
                opacity = savedButtonOpacity
            )
            _markOpacityConfig.value = MarkOpacityConfig(
                circleOpacity = savedCircleOpacity,
                checkOpacity = savedCheckOpacity
            )
            _voiceCommandEnabled.value = savedVoiceEnabled
            _isAccessibilityConnected.value = a11yConnected
            _autoTapEnabled.value = savedAutoTapEnabled && a11yConnected
            _autoScrollConfig.value = AutoScrollConfig(
                enabled = savedAutoScrollEnabled && (!savedAutoScrollSwipe || a11yConnected),
                swipeEnabled = savedAutoScrollSwipe,
                waitSeconds = savedAutoScrollWait,
                swipeDistancePercent = savedAutoScrollDistance
            )
            _backgroundStealthEnabled.value = savedStealthEnabled
            _hideFloatingButton.value = savedHideFloating
            initialized = true
        }
    }

    fun setFloatingActive(active: Boolean) {
        _isFloatingActive.value = active
        if (!active) {
            _isScanPaused.value = false
        }
    }

    fun setScanPaused(paused: Boolean) {
        _isScanPaused.value = paused
    }

    fun setVoiceCommandEnabled(context: Context, enabled: Boolean) {
        ensureLoaded(context)
        _voiceCommandEnabled.value = enabled
        context.applicationContext
            .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putBoolean(KEY_VOICE_COMMAND_ENABLED, enabled)
            .apply()
    }

    fun setAccessibilityConnected(connected: Boolean) {
        _isAccessibilityConnected.value = connected
        if (!connected && _autoTapEnabled.value) {
            _autoTapEnabled.value = false
        }
        if (!connected && _autoScrollConfig.value.enabled && _autoScrollConfig.value.swipeEnabled) {
            _autoScrollConfig.value = _autoScrollConfig.value.copy(enabled = false)
        }
    }

    fun refreshAccessibilityStatus(context: Context): Boolean {
        ensureLoaded(context)
        val appCtx = context.applicationContext
        val connected = AutoTapAccessibilityService.isServiceEnabled(appCtx)
        _isAccessibilityConnected.value = connected
        val editor = appCtx.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).edit()
        var dirty = false
        if (!connected && _autoTapEnabled.value) {
            _autoTapEnabled.value = false
            editor.putBoolean(KEY_AUTO_TAP_ENABLED, false)
            dirty = true
        }
        if (!connected && _autoScrollConfig.value.enabled && _autoScrollConfig.value.swipeEnabled) {
            _autoScrollConfig.value = _autoScrollConfig.value.copy(enabled = false)
            editor.putBoolean(KEY_AUTO_SCROLL_ENABLED, false)
            dirty = true
        }
        if (dirty) editor.apply()
        return connected
    }

    fun setAutoTapEnabled(context: Context, enabled: Boolean) {
        ensureLoaded(context)
        val appCtx = context.applicationContext
        val connected = AutoTapAccessibilityService.isServiceEnabled(appCtx)
        _isAccessibilityConnected.value = connected
        val effective = enabled && connected
        _autoTapEnabled.value = effective
        appCtx.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putBoolean(KEY_AUTO_TAP_ENABLED, effective)
            .apply()
    }

    fun setAutoScrollEnabled(context: Context, enabled: Boolean) {
        ensureLoaded(context)
        val appCtx = context.applicationContext
        val current = _autoScrollConfig.value
        val connected = AutoTapAccessibilityService.isServiceEnabled(appCtx)
        _isAccessibilityConnected.value = connected
        val effective = enabled && (!current.swipeEnabled || connected)
        _autoScrollConfig.value = current.copy(enabled = effective)
        appCtx.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putBoolean(KEY_AUTO_SCROLL_ENABLED, effective)
            .apply()
    }

    fun setAutoScrollSwipeEnabled(context: Context, swipeEnabled: Boolean) {
        ensureLoaded(context)
        val appCtx = context.applicationContext
        val current = _autoScrollConfig.value
        val connected = AutoTapAccessibilityService.isServiceEnabled(appCtx)
        _isAccessibilityConnected.value = connected
        val nextEnabled = if (swipeEnabled && !connected) false else current.enabled
        _autoScrollConfig.value = current.copy(
            swipeEnabled = swipeEnabled,
            enabled = nextEnabled
        )
        appCtx.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putBoolean(KEY_AUTO_SCROLL_SWIPE_ENABLED, swipeEnabled)
            .putBoolean(KEY_AUTO_SCROLL_ENABLED, nextEnabled)
            .apply()
    }

    fun updateAutoScrollWaitSeconds(context: Context, waitSeconds: Float) {
        ensureLoaded(context)
        val clamped = waitSeconds.coerceIn(
            AutoScrollConfig.MIN_WAIT_SECONDS,
            AutoScrollConfig.MAX_WAIT_SECONDS
        )
        _autoScrollConfig.value = _autoScrollConfig.value.copy(waitSeconds = clamped)
        context.applicationContext
            .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putFloat(KEY_AUTO_SCROLL_WAIT_SECONDS, clamped)
            .apply()
    }

    fun updateAutoScrollDistancePercent(context: Context, distancePercent: Float) {
        ensureLoaded(context)
        val clamped = distancePercent.coerceIn(
            AutoScrollConfig.MIN_SWIPE_DISTANCE_PERCENT,
            AutoScrollConfig.MAX_SWIPE_DISTANCE_PERCENT
        )
        _autoScrollConfig.value = _autoScrollConfig.value.copy(swipeDistancePercent = clamped)
        context.applicationContext
            .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putFloat(KEY_AUTO_SCROLL_DISTANCE_PERCENT, clamped)
            .apply()
    }

    fun setBackgroundStealthEnabled(context: Context, enabled: Boolean) {
        ensureLoaded(context)
        _backgroundStealthEnabled.value = enabled
        context.applicationContext
            .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putBoolean(KEY_BACKGROUND_STEALTH_ENABLED, enabled)
            .apply()
    }

    fun setHideFloatingButton(context: Context, hidden: Boolean) {
        ensureLoaded(context)
        _hideFloatingButton.value = hidden
        context.applicationContext
            .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putBoolean(KEY_HIDE_FLOATING_BUTTON, hidden)
            .apply()
    }

    fun setMarkStyle(style: MarkStyle) {
        _markStyle.value = style
    }

    fun toggleMarkStyle() {
        _markStyle.value = if (_markStyle.value == MarkStyle.CIRCLE) {
            MarkStyle.CHECKMARK
        } else {
            MarkStyle.CIRCLE
        }
    }

    fun addScanResult(result: QuizScanResult) {
        _history.value = (listOf(result) + _history.value).take(MAX_SHARED_HISTORY)
    }

    fun updateButtonSize(context: Context, sizeDp: Float) {
        ensureLoaded(context)
        val clamped = sizeDp.coerceIn(
            ButtonStyleConfig.MIN_BUTTON_SIZE_DP,
            ButtonStyleConfig.MAX_BUTTON_SIZE_DP
        )
        _buttonConfig.value = _buttonConfig.value.copy(sizeDp = clamped)
        context.applicationContext
            .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putFloat(KEY_BUTTON_SIZE_DP, clamped)
            .apply()
    }

    fun updateButtonOpacity(context: Context, opacity: Float) {
        ensureLoaded(context)
        val clamped = opacity.coerceIn(
            ButtonStyleConfig.MIN_BUTTON_OPACITY,
            ButtonStyleConfig.MAX_BUTTON_OPACITY
        )
        _buttonConfig.value = _buttonConfig.value.copy(opacity = clamped)
        context.applicationContext
            .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putFloat(KEY_BUTTON_OPACITY, clamped)
            .apply()
    }

    fun selectButtonIcon(context: Context, icon: ScanButtonIcon) {
        ensureLoaded(context)
        val current = _buttonConfig.value
        val resolvedIcon = if (icon == ScanButtonIcon.CUSTOM && current.customBitmap == null) {
            ScanButtonIcon.SPARKLE
        } else {
            icon
        }
        _buttonConfig.value = current.copy(icon = resolvedIcon)
        context.applicationContext
            .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_BUTTON_ICON, resolvedIcon.key)
            .apply()
    }

    fun setCustomButtonImage(context: Context, sourceBitmap: Bitmap) {
        ensureLoaded(context)
        val appCtx = context.applicationContext
        val square = cropAndScaleSquare(sourceBitmap, 256)
        val customFile = File(appCtx.filesDir, CUSTOM_ICON_FILENAME)
        runCatching {
            FileOutputStream(customFile).use { out ->
                square.compress(Bitmap.CompressFormat.PNG, 100, out)
            }
        }
        _buttonConfig.value = _buttonConfig.value.copy(
            icon = ScanButtonIcon.CUSTOM,
            customBitmap = square
        )
        appCtx.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_BUTTON_ICON, ScanButtonIcon.CUSTOM.key)
            .apply()
    }

    fun updateCircleOpacity(context: Context, opacity: Float) {
        ensureLoaded(context)
        val clamped = opacity.coerceIn(MarkOpacityConfig.MIN_OPACITY, MarkOpacityConfig.MAX_OPACITY)
        _markOpacityConfig.value = _markOpacityConfig.value.copy(circleOpacity = clamped)
        context.applicationContext
            .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putFloat(KEY_CIRCLE_OPACITY, clamped)
            .apply()
    }

    fun updateCheckOpacity(context: Context, opacity: Float) {
        ensureLoaded(context)
        val clamped = opacity.coerceIn(MarkOpacityConfig.MIN_OPACITY, MarkOpacityConfig.MAX_OPACITY)
        _markOpacityConfig.value = _markOpacityConfig.value.copy(checkOpacity = clamped)
        context.applicationContext
            .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putFloat(KEY_CHECK_OPACITY, clamped)
            .apply()
    }

    fun resetButtonStyle(context: Context) {
        ensureLoaded(context)
        val appCtx = context.applicationContext
        File(appCtx.filesDir, CUSTOM_ICON_FILENAME).delete()
        _buttonConfig.value = ButtonStyleConfig()
        _markOpacityConfig.value = MarkOpacityConfig()
        appCtx.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putFloat(KEY_BUTTON_SIZE_DP, ButtonStyleConfig.DEFAULT_BUTTON_SIZE_DP)
            .putString(KEY_BUTTON_ICON, ScanButtonIcon.SPARKLE.key)
            .putFloat(KEY_BUTTON_OPACITY, ButtonStyleConfig.DEFAULT_BUTTON_OPACITY)
            .putFloat(KEY_CIRCLE_OPACITY, MarkOpacityConfig.DEFAULT_CIRCLE_OPACITY)
            .putFloat(KEY_CHECK_OPACITY, MarkOpacityConfig.DEFAULT_CHECK_OPACITY)
            .apply()
    }

    private fun cropAndScaleSquare(source: Bitmap, targetSize: Int): Bitmap {
        val side = min(source.width, source.height).coerceAtLeast(1)
        val x = (source.width - side) / 2
        val y = (source.height - side) / 2
        val cropped = Bitmap.createBitmap(source, x, y, side, side)
        val scaled = Bitmap.createScaledBitmap(cropped, targetSize, targetSize, true)
        if (cropped !== source && cropped !== scaled) {
            cropped.recycle()
        }
        return scaled
    }
}
