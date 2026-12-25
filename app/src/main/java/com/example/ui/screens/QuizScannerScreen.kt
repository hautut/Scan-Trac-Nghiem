package com.example.ui.screens

import android.Manifest
import android.app.Activity
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.media.projection.MediaProjectionManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import android.util.Log
import android.view.MotionEvent
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.Camera
import androidx.camera.core.CameraSelector
import androidx.camera.core.FocusMeteringAction
import androidx.camera.core.ImageCapture
import androidx.camera.core.ImageCaptureException
import androidx.camera.core.ImageProxy
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.TouchApp
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.R
import com.example.model.MarkOpacityConfig
import com.example.model.MarkStyle
import com.example.model.QuizScanResult
import com.example.model.ScanUiState
import com.example.overlay.AppVisibilityHelper
import com.example.overlay.AutoTapAccessibilityService
import com.example.overlay.ScreenScanService
import com.example.overlay.ScreenScanStateHolder
import com.example.ui.components.AnnotatedQuizImage
import com.example.ui.components.CameraPermissionGuide
import com.example.ui.components.CustomizeButtonSheet
import com.example.ui.components.MarkStyleTogglePill
import com.example.ui.components.OnScreenScanCard
import com.example.ui.components.ScanModeSwitcher
import com.example.ui.components.SingleCircularScanButton
import com.example.ui.components.TopScannerBar
import com.example.ui.components.VoiceCommandPill
import com.example.ui.theme.CobaltPrimary
import com.example.ui.theme.CoralMarker
import com.example.ui.theme.EmeraldCheck
import com.example.util.BitmapUtils
import com.example.viewmodel.QuizScannerViewModel
import com.example.viewmodel.ScanMode
import com.example.voice.VoiceCommand
import com.example.voice.VoiceCommandListener
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private const val TAG = "QuizScannerScreen"

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun QuizScannerScreen(
    viewModel: QuizScannerViewModel = viewModel()
) {
    val context = LocalContext.current
    val activity = context as? Activity
    val scope = rememberCoroutineScope()

    LaunchedEffect(Unit) {
        viewModel.ensureButtonPreferencesLoaded(context)
    }

    val scanMode by viewModel.scanMode.collectAsStateWithLifecycle()
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val markStyle by viewModel.markStyle.collectAsStateWithLifecycle()
    val isFloatingActive by viewModel.isFloatingActive.collectAsStateWithLifecycle()
    val flashEnabled by viewModel.flashEnabled.collectAsStateWithLifecycle()
    val selectedQuestionIndex by viewModel.selectedQuestionIndex.collectAsStateWithLifecycle()
    val history by viewModel.history.collectAsStateWithLifecycle()
    val buttonConfig by viewModel.buttonConfig.collectAsStateWithLifecycle()
    val markOpacityConfig by viewModel.markOpacityConfig.collectAsStateWithLifecycle()
    val voiceCommandEnabled by viewModel.voiceCommandEnabled.collectAsStateWithLifecycle()
    val autoTapEnabled by viewModel.autoTapEnabled.collectAsStateWithLifecycle()
    val autoScrollConfig by viewModel.autoScrollConfig.collectAsStateWithLifecycle()
    val isAccessibilityConnected by viewModel.isAccessibilityConnected.collectAsStateWithLifecycle()
    val backgroundStealthEnabled by viewModel.backgroundStealthEnabled.collectAsStateWithLifecycle()
    val hideFloatingButton by viewModel.hideFloatingButton.collectAsStateWithLifecycle()

    LaunchedEffect(backgroundStealthEnabled) {
        AppVisibilityHelper.applyExcludeFromRecents(activity, backgroundStealthEnabled)
    }

    var isActivityResumed by remember { mutableStateOf(true) }
    var hasCameraPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) ==
                PackageManager.PERMISSION_GRANTED
        )
    }
    var showHistorySheet by remember { mutableStateOf(false) }
    var showCustomizeSheet by remember { mutableStateOf(false) }
    var showAutoTapDialog by remember { mutableStateOf(false) }
    var autoScrollDialogPending by remember { mutableStateOf(false) }
    var onScreenStatusMessage by remember { mutableStateOf<String?>(null) }
    var pendingScreenCaptureAfterOverlay by remember { mutableStateOf(false) }
    var pendingAutoTapAfterSettings by remember { mutableStateOf(false) }
    var pendingAutoScrollAfterSettings by remember { mutableStateOf(false) }

    val mediaProjectionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        val data = result.data
        if (result.resultCode == Activity.RESULT_OK && data != null) {
            onScreenStatusMessage = null
            ScreenScanService.start(context, result.resultCode, data)
            AppVisibilityHelper.moveToBackground(activity, backgroundStealthEnabled)
        } else {
            onScreenStatusMessage = context.getString(R.string.screen_capture_denied)
        }
    }

    val launchMediaProjectionPrompt: () -> Unit = {
        val manager = context.getSystemService(MediaProjectionManager::class.java)
        mediaProjectionLauncher.launch(manager.createScreenCaptureIntent())
    }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { _ ->
        // Proceed with overlay + MediaProjection flow regardless of notification toggle
        if (Settings.canDrawOverlays(context)) {
            launchMediaProjectionPrompt()
        } else {
            pendingScreenCaptureAfterOverlay = true
            onScreenStatusMessage = context.getString(R.string.overlay_permission_needed)
            val intent = Intent(
                Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                Uri.parse("package:${context.packageName}")
            )
            runCatching { context.startActivity(intent) }
                .onFailure {
                    runCatching {
                        context.startActivity(Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION))
                    }.onFailure {
                        Toast.makeText(
                            context,
                            context.getString(R.string.overlay_permission_needed),
                            Toast.LENGTH_SHORT
                        ).show()
                    }
                }
        }
    }

    val startOrStopFloatingScanner: () -> Unit = {
        onScreenStatusMessage = null
        if (isFloatingActive) {
            ScreenScanService.stop(context)
        } else {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) !=
                PackageManager.PERMISSION_GRANTED
            ) {
                notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            } else if (!Settings.canDrawOverlays(context)) {
                pendingScreenCaptureAfterOverlay = true
                onScreenStatusMessage = context.getString(R.string.overlay_permission_needed)
                val intent = Intent(
                    Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                    Uri.parse("package:${context.packageName}")
                )
                runCatching { context.startActivity(intent) }
                    .onFailure {
                        runCatching {
                            context.startActivity(Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION))
                        }.onFailure {
                            Toast.makeText(
                                context,
                                context.getString(R.string.overlay_permission_needed),
                                Toast.LENGTH_SHORT
                            ).show()
                        }
                    }
            } else {
                launchMediaProjectionPrompt()
            }
        }
    }

    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        isActivityResumed = true
        hasCameraPermission = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.CAMERA
        ) == PackageManager.PERMISSION_GRANTED
        AppVisibilityHelper.applyExcludeFromRecents(activity, backgroundStealthEnabled)
        val a11yReady = viewModel.refreshAccessibilityStatus(context)
        if (pendingAutoTapAfterSettings) {
            pendingAutoTapAfterSettings = false
            if (a11yReady) {
                viewModel.setAutoTapEnabled(context, true)
                onScreenStatusMessage = null
            }
        }
        if (pendingAutoScrollAfterSettings) {
            pendingAutoScrollAfterSettings = false
            if (a11yReady) {
                viewModel.setAutoScrollEnabled(context, true)
                onScreenStatusMessage = null
            }
        }
        if (pendingScreenCaptureAfterOverlay) {
            pendingScreenCaptureAfterOverlay = false
            if (Settings.canDrawOverlays(context)) {
                onScreenStatusMessage = null
                launchMediaProjectionPrompt()
            }
        }
    }

    LifecycleEventEffect(Lifecycle.Event.ON_PAUSE) {
        isActivityResumed = false
        AppVisibilityHelper.applyExcludeFromRecents(activity, backgroundStealthEnabled)
    }

    val recordAudioPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            onScreenStatusMessage = null
            viewModel.setVoiceCommandEnabled(context, true)
        } else {
            val msg = context.getString(R.string.voice_permission_denied)
            onScreenStatusMessage = msg
            Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
        }
    }

    val toggleVoiceCommand: () -> Unit = {
        if (voiceCommandEnabled) {
            viewModel.setVoiceCommandEnabled(context, false)
        } else if (!VoiceCommandListener.isAvailable(context)) {
            val msg = context.getString(R.string.voice_unavailable)
            onScreenStatusMessage = msg
            Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
        } else if (
            ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) ==
            PackageManager.PERMISSION_GRANTED
        ) {
            onScreenStatusMessage = null
            viewModel.setVoiceCommandEnabled(context, true)
        } else {
            recordAudioPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
        }
    }

    val toggleAutoTap: () -> Unit = {
        if (autoTapEnabled) {
            viewModel.setAutoTapEnabled(context, false)
        } else if (viewModel.refreshAccessibilityStatus(context)) {
            viewModel.setAutoTapEnabled(context, true)
        } else {
            autoScrollDialogPending = false
            showAutoTapDialog = true
        }
    }

    val toggleAutoScroll: () -> Unit = {
        if (autoScrollConfig.enabled) {
            viewModel.setAutoScrollEnabled(context, false)
        } else if (!autoScrollConfig.swipeEnabled || viewModel.refreshAccessibilityStatus(context)) {
            viewModel.setAutoScrollEnabled(context, true)
        } else {
            autoScrollDialogPending = true
            showAutoTapDialog = true
        }
    }

    val toggleAutoScrollSwipe: () -> Unit = {
        val nextSwipe = !autoScrollConfig.swipeEnabled
        if (nextSwipe && !viewModel.refreshAccessibilityStatus(context) && autoScrollConfig.enabled) {
            viewModel.setAutoScrollSwipeEnabled(context, true)
            autoScrollDialogPending = true
            showAutoTapDialog = true
        } else {
            viewModel.setAutoScrollSwipeEnabled(context, nextSwipe)
        }
    }

    val toggleBackgroundStealth: () -> Unit = {
        val next = !backgroundStealthEnabled
        viewModel.setBackgroundStealthEnabled(context, next)
        AppVisibilityHelper.applyExcludeFromRecents(activity, next)
    }

    val toggleHideFloatingButton: () -> Unit = {
        viewModel.setHideFloatingButton(context, !hideFloatingButton)
    }

    val minimizeToBackgroundNow: () -> Unit = {
        viewModel.setBackgroundStealthEnabled(context, true)
        AppVisibilityHelper.moveToBackground(activity, excludeFromRecents = true)
        Toast.makeText(
            context,
            context.getString(R.string.stealth_minimized_toast),
            Toast.LENGTH_SHORT
        ).show()
    }

    val quickHideApp: () -> Unit = {
        viewModel.setBackgroundStealthEnabled(context, true)
        AppVisibilityHelper.applyExcludeFromRecents(activity, true)
        if (!isFloatingActive && scanMode == ScanMode.ON_SCREEN) {
            startOrStopFloatingScanner()
        } else {
            minimizeToBackgroundNow()
        }
    }

    val cameraPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasCameraPermission = granted
    }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val bitmap = withContext(Dispatchers.IO) {
                    BitmapUtils.decodeUriToBitmap(context, uri)
                }
                if (bitmap != null) {
                    viewModel.analyzeBitmap(bitmap)
                }
            }
        }
    }

    val customButtonImageLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val bitmap = withContext(Dispatchers.IO) {
                    BitmapUtils.decodeUriToBitmap(context, uri)
                }
                if (bitmap != null) {
                    viewModel.setCustomButtonImage(context, bitmap)
                }
            }
        }
    }

    var imageCapture by remember { mutableStateOf<ImageCapture?>(null) }

    val captureCameraAndScan: () -> Unit = {
        val capture = imageCapture
        if (hasCameraPermission && capture != null) {
            capture.takePicture(
                ContextCompat.getMainExecutor(context),
                object : ImageCapture.OnImageCapturedCallback() {
                    override fun onCaptureSuccess(image: ImageProxy) {
                        scope.launch {
                            val bitmap = withContext(Dispatchers.Default) {
                                BitmapUtils.imageProxyToBitmap(image)
                            }
                            image.close()
                            viewModel.analyzeBitmap(bitmap)
                        }
                    }

                    override fun onError(exception: ImageCaptureException) {
                        Log.e(TAG, "Camera capture failed", exception)
                    }
                }
            )
        } else {
            photoPickerLauncher.launch(
                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
            )
        }
    }

    val isCameraDarkOverlay = (scanMode == ScanMode.CAMERA && hasCameraPermission) ||
        uiState is ScanUiState.Scanning

    val shouldRunInAppVoice = voiceCommandEnabled &&
        !isFloatingActive &&
        isActivityResumed &&
        (scanMode == ScanMode.ON_SCREEN || hasCameraPermission)

    DisposableEffect(shouldRunInAppVoice, scanMode, hasCameraPermission) {
        if (!shouldRunInAppVoice) {
            onDispose {}
        } else {
            val voiceListener = VoiceCommandListener(
                context = context,
                onCommandDetected = { command ->
                    when (command) {
                        VoiceCommand.SCAN -> {
                            ScreenScanStateHolder.setScanPaused(false)
                            if (viewModel.uiState.value is ScanUiState.Ready) {
                                if (scanMode == ScanMode.ON_SCREEN) {
                                    startOrStopFloatingScanner()
                                } else if (hasCameraPermission) {
                                    captureCameraAndScan()
                                }
                            }
                        }
                        VoiceCommand.STOP_SCAN -> {
                            val currentState = viewModel.uiState.value
                            if (currentState is ScanUiState.Scanning || currentState is ScanUiState.Result) {
                                viewModel.resetToScanner()
                            }
                            ScreenScanStateHolder.setScanPaused(true)
                            Toast.makeText(
                                context,
                                context.getString(R.string.voice_paused_scan_toast),
                                Toast.LENGTH_SHORT
                            ).show()
                        }
                        VoiceCommand.CLOSE_APP -> {
                            Toast.makeText(
                                context,
                                context.getString(R.string.voice_closing_app_toast),
                                Toast.LENGTH_SHORT
                            ).show()
                            if (isFloatingActive) {
                                ScreenScanService.stop(context)
                            }
                            ScreenScanStateHolder.requestCloseApp()
                        }
                    }
                },
                onPermissionLost = {
                    viewModel.setVoiceCommandEnabled(context, false)
                }
            )
            voiceListener.start()
            onDispose {
                voiceListener.stop()
            }
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                if (isCameraDarkOverlay) Color.Black else MaterialTheme.colorScheme.background
            )
    ) {
        // Layer 1: Primary Mode Content (On-Screen Floating Scanner OR CameraX / Gallery)
        if (scanMode == ScanMode.ON_SCREEN) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
                    .navigationBarsPadding()
                    .padding(top = 112.dp, bottom = 128.dp)
                    .verticalScroll(rememberScrollState()),
                contentAlignment = Alignment.Center
            ) {
                OnScreenScanCard(
                    isFloatingActive = isFloatingActive,
                    voiceCommandEnabled = voiceCommandEnabled,
                    autoTapEnabled = autoTapEnabled,
                    autoScrollConfig = autoScrollConfig,
                    isAccessibilityConnected = isAccessibilityConnected,
                    backgroundStealthEnabled = backgroundStealthEnabled,
                    hideFloatingButton = hideFloatingButton,
                    onToggleAutoTap = toggleAutoTap,
                    onToggleAutoScroll = toggleAutoScroll,
                    onToggleAutoScrollSwipe = toggleAutoScrollSwipe,
                    onAutoScrollWaitChange = { seconds -> viewModel.updateAutoScrollWaitSeconds(context, seconds) },
                    onAutoScrollDistanceChange = { percent -> viewModel.updateAutoScrollDistancePercent(context, percent) },
                    onToggleBackgroundStealth = toggleBackgroundStealth,
                    onToggleHideFloatingButton = toggleHideFloatingButton,
                    onMinimizeNow = minimizeToBackgroundNow,
                    statusMessage = onScreenStatusMessage
                )
            }
        } else {
            if (hasCameraPermission) {
                CameraViewfinder(
                    flashEnabled = flashEnabled,
                    onImageCaptureReady = { imageCapture = it },
                    modifier = Modifier.fillMaxSize()
                )
                ScannerReticleOverlay(
                    isScanning = uiState is ScanUiState.Scanning,
                    modifier = Modifier.fillMaxSize()
                )
            } else {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .statusBarsPadding()
                        .navigationBarsPadding()
                        .padding(top = 112.dp, bottom = 128.dp),
                    contentAlignment = Alignment.Center
                ) {
                    CameraPermissionGuide(
                        onGrantCamera = {
                            cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
                        },
                        onPickImage = {
                            photoPickerLauncher.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        }
                    )
                }
            }
        }

        // Layer 2: Scanning Preview Overlay
        val scanningState = uiState as? ScanUiState.Scanning
        AnimatedVisibility(
            visible = scanningState != null,
            enter = fadeIn(tween(180)),
            exit = fadeOut(tween(180))
        ) {
            scanningState?.let { scanning ->
                ScanningOverlay(previewBitmap = scanning.previewBitmap)
            }
        }

        // Layer 3: Top Bar, Mode Switcher, and THE ONE Circular Scan Button
        if (uiState !is ScanUiState.Result) {
            Column(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .fillMaxWidth()
                    .statusBarsPadding(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                TopScannerBar(
                    showFlash = scanMode == ScanMode.CAMERA && hasCameraPermission,
                    flashEnabled = flashEnabled,
                    onToggleFlash = viewModel::toggleFlash,
                    backgroundStealthEnabled = backgroundStealthEnabled,
                    onQuickHideApp = quickHideApp,
                    onOpenCustomize = { showCustomizeSheet = true },
                    historyCount = history.size,
                    onOpenHistory = { showHistorySheet = true },
                    darkOverlay = isCameraDarkOverlay
                )

                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(top = 2.dp, start = 12.dp, end = 12.dp)
                ) {
                    ScanModeSwitcher(
                        selectedMode = scanMode,
                        onSelectMode = { mode ->
                            onScreenStatusMessage = null
                            viewModel.setScanMode(mode)
                        },
                        darkOverlay = isCameraDarkOverlay
                    )
                    MarkStyleTogglePill(
                        markStyle = markStyle,
                        onClick = viewModel::toggleMarkStyle,
                        darkOverlay = isCameraDarkOverlay
                    )
                }

                if (voiceCommandEnabled && scanMode == ScanMode.CAMERA && hasCameraPermission) {
                    Spacer(modifier = Modifier.height(8.dp))
                    Surface(
                        color = Color(0xFF0F172A).copy(alpha = 0.78f),
                        shape = RoundedCornerShape(18.dp),
                        border = BorderStroke(1.dp, EmeraldCheck.copy(alpha = 0.65f))
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Mic,
                                contentDescription = null,
                                tint = Color(0xFF6EE7B7),
                                modifier = Modifier.size(15.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = stringResource(R.string.voice_listening_badge),
                                style = MaterialTheme.typography.labelMedium,
                                color = Color.White,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }
            }

            // Bottom Control Dock featuring ONE dominant circular scan button
            Box(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = 16.dp, vertical = 22.dp)
            ) {
                // Screenshot / Photo Picker shortcut
                Surface(
                    onClick = {
                        photoPickerLauncher.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                        )
                    },
                    enabled = uiState !is ScanUiState.Scanning,
                    shape = RoundedCornerShape(24.dp),
                    color = if (isCameraDarkOverlay) {
                        Color(0xFF0F172A).copy(alpha = 0.72f)
                    } else {
                        MaterialTheme.colorScheme.surface
                    },
                    border = BorderStroke(
                        1.dp,
                        if (isCameraDarkOverlay) Color.White.copy(alpha = 0.2f) else MaterialTheme.colorScheme.outline
                    ),
                    modifier = Modifier
                        .align(Alignment.CenterStart)
                        .minimumInteractiveComponentSize()
                        .testTag("pick_image_button")
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.PhotoLibrary,
                            contentDescription = stringResource(R.string.pick_image_desc),
                            tint = if (isCameraDarkOverlay) Color.White else MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(5.dp))
                        Text(
                            text = stringResource(R.string.pick_image_label),
                            style = MaterialTheme.typography.labelLarge,
                            color = if (isCameraDarkOverlay) Color.White else MaterialTheme.colorScheme.onSurface
                        )
                    }
                }

                // THE SINGLE CIRCULAR BUTTON
                SingleCircularScanButton(
                    isScanning = uiState is ScanUiState.Scanning,
                    isActiveStopMode = scanMode == ScanMode.ON_SCREEN && isFloatingActive,
                    enabled = uiState !is ScanUiState.Scanning,
                    buttonConfig = buttonConfig,
                    onClick = {
                        if (scanMode == ScanMode.ON_SCREEN) {
                            startOrStopFloatingScanner()
                        } else {
                            captureCameraAndScan()
                        }
                    },
                    modifier = Modifier.align(Alignment.Center)
                )

                // Voice Trigger Toggle ("Đáp án")
                VoiceCommandPill(
                    enabled = voiceCommandEnabled,
                    darkOverlay = isCameraDarkOverlay,
                    onClick = toggleVoiceCommand,
                    modifier = Modifier.align(Alignment.CenterEnd)
                )
            }
        }

        // Layer 4: Result View
        val resultState = uiState as? ScanUiState.Result
        AnimatedVisibility(
            visible = resultState != null,
            enter = fadeIn(tween(220)) + slideInVertically { it / 12 },
            exit = fadeOut(tween(180)) + slideOutVertically { it / 12 }
        ) {
            resultState?.let { state ->
                QuizResultContent(
                    scanResult = state.scanResult,
                    selectedIndex = selectedQuestionIndex,
                    markStyle = markStyle,
                    markOpacityConfig = markOpacityConfig,
                    onToggleMarkStyle = viewModel::toggleMarkStyle,
                    onOpenCustomize = { showCustomizeSheet = true },
                    onBackToScanner = viewModel::resetToScanner
                )
            }
        }

        // Layer 5: Error Card
        val errorState = uiState as? ScanUiState.Error
        AnimatedVisibility(
            visible = errorState != null,
            enter = fadeIn(tween(200)),
            exit = fadeOut(tween(150))
        ) {
            errorState?.let { err ->
                ErrorOverlayCard(
                    message = err.message,
                    canRetry = err.lastBitmap != null,
                    onRetry = viewModel::retryLastScan,
                    onDismiss = viewModel::resetToScanner
                )
            }
        }
    }

    if (showHistorySheet) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { showHistorySheet = false },
            sheetState = sheetState,
            containerColor = MaterialTheme.colorScheme.surface,
            contentWindowInsets = { WindowInsets(0, 0, 0, 0) }
        ) {
            SessionHistorySheet(
                history = history,
                onSelect = { item ->
                    showHistorySheet = false
                    viewModel.openHistoryResult(item)
                },
                onClose = { showHistorySheet = false }
            )
        }
    }

    if (showCustomizeSheet) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { showCustomizeSheet = false },
            sheetState = sheetState,
            containerColor = MaterialTheme.colorScheme.surface,
            contentWindowInsets = { WindowInsets(0, 0, 0, 0) }
        ) {
            CustomizeButtonSheet(
                buttonConfig = buttonConfig,
                markOpacityConfig = markOpacityConfig,
                autoTapEnabled = autoTapEnabled,
                autoScrollConfig = autoScrollConfig,
                isAccessibilityConnected = isAccessibilityConnected,
                backgroundStealthEnabled = backgroundStealthEnabled,
                hideFloatingButton = hideFloatingButton,
                onToggleAutoTap = toggleAutoTap,
                onToggleAutoScroll = toggleAutoScroll,
                onToggleAutoScrollSwipe = toggleAutoScrollSwipe,
                onAutoScrollWaitChange = { seconds -> viewModel.updateAutoScrollWaitSeconds(context, seconds) },
                onAutoScrollDistanceChange = { percent -> viewModel.updateAutoScrollDistancePercent(context, percent) },
                onToggleBackgroundStealth = toggleBackgroundStealth,
                onToggleHideFloatingButton = toggleHideFloatingButton,
                onSizeChange = { size -> viewModel.updateButtonSize(context, size) },
                onButtonOpacityChange = { opacity -> viewModel.updateButtonOpacity(context, opacity) },
                onSelectIcon = { icon -> viewModel.selectButtonIcon(context, icon) },
                onPickCustomImage = {
                    customButtonImageLauncher.launch(
                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                    )
                },
                onCircleOpacityChange = { opacity -> viewModel.updateCircleOpacity(context, opacity) },
                onCheckOpacityChange = { opacity -> viewModel.updateCheckOpacity(context, opacity) },
                onReset = { viewModel.resetButtonStyle(context) },
                onClose = { showCustomizeSheet = false }
            )
        }
    }

    if (showAutoTapDialog) {
        AlertDialog(
            onDismissRequest = { showAutoTapDialog = false },
            icon = {
                Icon(
                    imageVector = Icons.Rounded.TouchApp,
                    contentDescription = null,
                    tint = CobaltPrimary
                )
            },
            title = {
                Text(
                    text = stringResource(
                        if (autoScrollDialogPending) R.string.auto_scroll_dialog_title
                        else R.string.auto_tap_dialog_title
                    )
                )
            },
            text = {
                Text(
                    text = stringResource(
                        if (autoScrollDialogPending) R.string.auto_scroll_dialog_body
                        else R.string.auto_tap_dialog_body
                    )
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showAutoTapDialog = false
                        if (autoScrollDialogPending) {
                            pendingAutoScrollAfterSettings = true
                        } else {
                            pendingAutoTapAfterSettings = true
                        }
                        AutoTapAccessibilityService.openAccessibilitySettings(context)
                    },
                    modifier = Modifier.testTag("auto_tap_open_settings_button")
                ) {
                    Text(text = stringResource(R.string.auto_tap_open_settings))
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { showAutoTapDialog = false },
                    modifier = Modifier.testTag("auto_tap_later_button")
                ) {
                    Text(text = stringResource(R.string.auto_tap_later))
                }
            }
        )
    }
}

@Composable
private fun CameraViewfinder(
    flashEnabled: Boolean,
    onImageCaptureReady: (ImageCapture) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val previewView = remember {
        PreviewView(context).apply {
            scaleType = PreviewView.ScaleType.FILL_CENTER
        }
    }
    var camera by remember { mutableStateOf<Camera?>(null) }

    LaunchedEffect(flashEnabled, camera) {
        camera?.cameraControl?.enableTorch(flashEnabled)
    }

    DisposableEffect(lifecycleOwner) {
        val cameraProviderFuture = ProcessCameraProvider.getInstance(context)
        val executor = ContextCompat.getMainExecutor(context)

        val listener = Runnable {
            try {
                val cameraProvider = cameraProviderFuture.get()
                val preview = Preview.Builder().build().also {
                    it.surfaceProvider = previewView.surfaceProvider
                }
                val capture = ImageCapture.Builder()
                    .setCaptureMode(ImageCapture.CAPTURE_MODE_MINIMIZE_LATENCY)
                    .build()

                cameraProvider.unbindAll()
                val boundCamera = cameraProvider.bindToLifecycle(
                    lifecycleOwner,
                    CameraSelector.DEFAULT_BACK_CAMERA,
                    preview,
                    capture
                )
                camera = boundCamera
                onImageCaptureReady(capture)

                previewView.setOnTouchListener { v, event ->
                    if (event.action == MotionEvent.ACTION_UP) {
                        val factory = previewView.meteringPointFactory
                        val point = factory.createPoint(event.x, event.y)
                        val action = FocusMeteringAction.Builder(point).build()
                        boundCamera.cameraControl.startFocusAndMetering(action)
                        v.performClick()
                    }
                    true
                }
            } catch (e: Exception) {
                Log.e(TAG, "Camera initialization failed", e)
            }
        }
        cameraProviderFuture.addListener(listener, executor)

        onDispose {
            if (cameraProviderFuture.isDone) {
                runCatching {
                    cameraProviderFuture.get().unbindAll()
                }
            }
        }
    }

    AndroidView(
        factory = { previewView },
        modifier = modifier
    )
}

@Composable
private fun ScannerReticleOverlay(
    isScanning: Boolean,
    modifier: Modifier = Modifier
) {
    val infiniteTransition = rememberInfiniteTransition(label = "scanSweep")
    val sweepFraction by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(1400, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "sweepFraction"
    )

    Box(modifier = modifier) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val frameW = size.width * 0.84f
            val frameH = size.height * 0.46f
            val left = (size.width - frameW) / 2f
            val top = (size.height - frameH) / 2f
            val cornerLen = 42f
            val stroke = 5.5f
            val cornerColor = Color.White.copy(alpha = 0.90f)

            drawRect(color = Color.Black.copy(alpha = 0.22f))
            drawRoundRect(
                color = Color.Transparent,
                topLeft = Offset(left, top),
                size = Size(frameW, frameH),
                cornerRadius = CornerRadius(24f, 24f)
            )
            drawRoundRect(
                color = Color.White.copy(alpha = 0.24f),
                topLeft = Offset(left, top),
                size = Size(frameW, frameH),
                cornerRadius = CornerRadius(24f, 24f),
                style = Stroke(width = 2f)
            )

            drawLine(cornerColor, Offset(left, top + cornerLen), Offset(left, top), stroke)
            drawLine(cornerColor, Offset(left, top), Offset(left + cornerLen, top), stroke)
            drawLine(cornerColor, Offset(left + frameW - cornerLen, top), Offset(left + frameW, top), stroke)
            drawLine(cornerColor, Offset(left + frameW, top), Offset(left + frameW, top + cornerLen), stroke)
            drawLine(cornerColor, Offset(left, top + frameH - cornerLen), Offset(left, top + frameH), stroke)
            drawLine(cornerColor, Offset(left, top + frameH), Offset(left + cornerLen, top + frameH), stroke)
            drawLine(cornerColor, Offset(left + frameW - cornerLen, top + frameH), Offset(left + frameW, top + frameH), stroke)
            drawLine(cornerColor, Offset(left + frameW, top + frameH - cornerLen), Offset(left + frameW, top + frameH), stroke)

            if (isScanning) {
                val y = top + 20f + (frameH - 40f) * sweepFraction
                drawLine(
                    brush = Brush.horizontalGradient(
                        colors = listOf(Color.Transparent, Color(0xFF60A5FA), Color.Transparent)
                    ),
                    start = Offset(left + 16f, y),
                    end = Offset(left + frameW - 16f, y),
                    strokeWidth = 6f
                )
            }
        }

        Surface(
            color = Color(0xFF0F172A).copy(alpha = 0.68f),
            shape = RoundedCornerShape(20.dp),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(bottom = 132.dp, start = 24.dp, end = 24.dp)
        ) {
            Text(
                text = stringResource(
                    if (isScanning) R.string.scanning_status else R.string.scan_hint
                ),
                style = MaterialTheme.typography.bodyMedium,
                color = Color.White,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
            )
        }
    }
}

@Composable
private fun ScanningOverlay(previewBitmap: Bitmap?) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF0A0F1C).copy(alpha = 0.92f)),
        contentAlignment = Alignment.Center
    ) {
        if (previewBitmap != null) {
            Image(
                bitmap = remember(previewBitmap) { previewBitmap.asImageBitmap() },
                contentDescription = stringResource(R.string.scanning_status),
                contentScale = ContentScale.Fit,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(bottom = 120.dp)
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.35f))
            )
        }

        Surface(
            color = Color(0xFF0F172A).copy(alpha = 0.88f),
            shape = RoundedCornerShape(24.dp),
            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.18f))
        ) {
            Text(
                text = stringResource(R.string.scanning_status),
                style = MaterialTheme.typography.titleMedium,
                color = Color.White,
                modifier = Modifier.padding(horizontal = 20.dp, vertical = 12.dp)
            )
        }
    }
}

@Composable
private fun QuizResultContent(
    scanResult: QuizScanResult,
    selectedIndex: Int,
    markStyle: MarkStyle,
    markOpacityConfig: MarkOpacityConfig,
    onToggleMarkStyle: () -> Unit,
    onOpenCustomize: () -> Unit,
    onBackToScanner: () -> Unit
) {
    BackHandler(onBack = onBackToScanner)

    val safeIndex = selectedIndex.coerceIn(0, (scanResult.questions.size - 1).coerceAtLeast(0))

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF0A0F1C))
    ) {
        AnnotatedQuizImage(
            bitmap = scanResult.bitmap,
            questions = scanResult.questions,
            selectedQuestionIndex = safeIndex,
            markStyle = markStyle,
            markOpacityConfig = markOpacityConfig,
            modifier = Modifier.fillMaxSize()
        )

        Row(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                onClick = onBackToScanner,
                color = Color(0xFF0F172A).copy(alpha = 0.78f),
                shape = CircleShape,
                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.18f)),
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("result_back_button")
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                    contentDescription = stringResource(R.string.back_to_scanner_desc),
                    tint = Color.White,
                    modifier = Modifier.padding(12.dp)
                )
            }

            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    onClick = onOpenCustomize,
                    color = Color(0xFF0F172A).copy(alpha = 0.78f),
                    shape = CircleShape,
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.18f)),
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("result_customize_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Tune,
                        contentDescription = stringResource(R.string.customize_button_desc),
                        tint = Color.White,
                        modifier = Modifier.padding(12.dp)
                    )
                }

                MarkStyleTogglePill(
                    markStyle = markStyle,
                    onClick = onToggleMarkStyle,
                    darkOverlay = true
                )
            }
        }

        Button(
            onClick = onBackToScanner,
            shape = RoundedCornerShape(28.dp),
            colors = ButtonDefaults.buttonColors(containerColor = CobaltPrimary),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(bottom = 24.dp)
                .height(52.dp)
                .testTag("scan_again_button")
        ) {
            Icon(
                imageVector = Icons.Rounded.CameraAlt,
                contentDescription = null,
                modifier = Modifier.size(20.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = stringResource(R.string.scan_again_button),
                style = MaterialTheme.typography.labelLarge
            )
        }
    }
}

@Composable
private fun ErrorOverlayCard(
    message: String,
    canRetry: Boolean,
    onRetry: () -> Unit,
    onDismiss: () -> Unit
) {
    BackHandler(onBack = onDismiss)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.65f))
            .padding(24.dp),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            color = MaterialTheme.colorScheme.surface,
            shape = RoundedCornerShape(24.dp),
            tonalElevation = 6.dp,
            modifier = Modifier.widthIn(max = 420.dp)
        ) {
            Column(
                modifier = Modifier.padding(22.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Box(
                    modifier = Modifier
                        .size(52.dp)
                        .clip(CircleShape)
                        .background(CoralMarker.copy(alpha = 0.14f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.ErrorOutline,
                        contentDescription = null,
                        tint = CoralMarker,
                        modifier = Modifier.size(28.dp)
                    )
                }
                Spacer(modifier = Modifier.height(14.dp))
                Text(
                    text = stringResource(R.string.error_title),
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = message,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(20.dp))
                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    OutlinedButton(
                        onClick = onDismiss,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("error_dismiss_button")
                    ) {
                        Text(text = stringResource(R.string.close_desc))
                    }
                    if (canRetry) {
                        Button(
                            onClick = onRetry,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("error_retry_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Refresh,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(text = stringResource(R.string.retry_button))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SessionHistorySheet(
    history: List<QuizScanResult>,
    onSelect: (QuizScanResult) -> Unit,
    onClose: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 20.dp)
            .padding(bottom = 24.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = stringResource(R.string.history_title),
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface
            )
            IconButton(
                onClick = onClose,
                modifier = Modifier.minimumInteractiveComponentSize()
            ) {
                Icon(
                    imageVector = Icons.Rounded.Close,
                    contentDescription = stringResource(R.string.close_desc)
                )
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        if (history.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 32.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = stringResource(R.string.history_empty),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        } else {
            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                contentPadding = PaddingValues(bottom = 12.dp),
                modifier = Modifier.heightIn(max = 380.dp)
            ) {
                itemsIndexed(history) { idx, item ->
                    val first = item.questions.firstOrNull()
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onSelect(item) }
                            .testTag("history_item_$idx")
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(12.dp)
                        ) {
                            Image(
                                bitmap = remember(item.bitmap) { item.bitmap.asImageBitmap() },
                                contentDescription = null,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .size(52.dp)
                                    .clip(RoundedCornerShape(10.dp))
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = item.questions.joinToString(" • ") {
                                        "${it.numberLabel}: ${it.correctLetter}"
                                    },
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                if (first?.questionSummary?.isNotBlank() == true) {
                                    Text(
                                        text = first.questionSummary,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                            Icon(
                                imageVector = Icons.Rounded.CheckCircle,
                                contentDescription = null,
                                tint = EmeraldCheck,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}
