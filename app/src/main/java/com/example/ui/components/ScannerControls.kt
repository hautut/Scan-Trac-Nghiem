package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.FlashOff
import androidx.compose.material.icons.rounded.FlashOn
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.MicOff
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.SwapVert
import androidx.compose.material.icons.rounded.TouchApp
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.AutoScrollConfig
import com.example.model.ButtonStyleConfig
import com.example.model.MarkStyle
import com.example.model.ScanButtonIcon
import com.example.ui.theme.CobaltPrimary
import com.example.ui.theme.CoralMarker
import com.example.ui.theme.EmeraldCheck
import com.example.viewmodel.ScanMode

@Composable
fun TopScannerBar(
    showFlash: Boolean,
    flashEnabled: Boolean,
    onToggleFlash: () -> Unit,
    backgroundStealthEnabled: Boolean,
    onQuickHideApp: () -> Unit,
    onOpenCustomize: () -> Unit,
    historyCount: Int,
    onOpenHistory: () -> Unit,
    darkOverlay: Boolean,
    modifier: Modifier = Modifier
) {
    val containerColor = if (darkOverlay) {
        Color(0xFF0F172A).copy(alpha = 0.72f)
    } else {
        MaterialTheme.colorScheme.surface.copy(alpha = 0.94f)
    }
    val contentColor = if (darkOverlay) Color.White else MaterialTheme.colorScheme.onSurface

    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Surface(
            color = containerColor,
            shape = RoundedCornerShape(28.dp),
            border = BorderStroke(
                1.dp,
                if (darkOverlay) Color.White.copy(alpha = 0.16f) else MaterialTheme.colorScheme.outline
            )
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(28.dp)
                        .clip(CircleShape)
                        .background(CobaltPrimary),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "A",
                        style = MaterialTheme.typography.labelLarge,
                        color = Color.White,
                        fontWeight = FontWeight.Bold
                    )
                }
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = stringResource(R.string.app_name),
                    style = MaterialTheme.typography.titleMedium,
                    color = contentColor
                )
            }
        }

        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (showFlash) {
                Surface(
                    color = containerColor,
                    shape = CircleShape,
                    border = BorderStroke(
                        1.dp,
                        if (darkOverlay) Color.White.copy(alpha = 0.16f) else MaterialTheme.colorScheme.outline
                    )
                ) {
                    IconButton(
                        onClick = onToggleFlash,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("flash_toggle_button")
                    ) {
                        Icon(
                            imageVector = if (flashEnabled) Icons.Rounded.FlashOn else Icons.Rounded.FlashOff,
                            contentDescription = stringResource(R.string.toggle_flash_desc),
                            tint = if (flashEnabled) Color(0xFFFACC15) else contentColor
                        )
                    }
                }
            }

            Surface(
                color = if (backgroundStealthEnabled) {
                    EmeraldCheck.copy(alpha = if (darkOverlay) 0.25f else 0.14f)
                } else {
                    containerColor
                },
                shape = CircleShape,
                border = BorderStroke(
                    1.dp,
                    when {
                        backgroundStealthEnabled -> EmeraldCheck.copy(alpha = 0.7f)
                        darkOverlay -> Color.White.copy(alpha = 0.16f)
                        else -> MaterialTheme.colorScheme.outline
                    }
                )
            ) {
                IconButton(
                    onClick = onQuickHideApp,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("hide_app_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.VisibilityOff,
                        contentDescription = stringResource(R.string.hide_app_desc),
                        tint = when {
                            backgroundStealthEnabled && darkOverlay -> Color(0xFF6EE7B7)
                            backgroundStealthEnabled -> EmeraldCheck
                            else -> contentColor
                        }
                    )
                }
            }

            Surface(
                color = containerColor,
                shape = CircleShape,
                border = BorderStroke(
                    1.dp,
                    if (darkOverlay) Color.White.copy(alpha = 0.16f) else MaterialTheme.colorScheme.outline
                )
            ) {
                IconButton(
                    onClick = onOpenCustomize,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("customize_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Tune,
                        contentDescription = stringResource(R.string.customize_button_desc),
                        tint = contentColor
                    )
                }
            }

            Surface(
                color = containerColor,
                shape = CircleShape,
                border = BorderStroke(
                    1.dp,
                    if (darkOverlay) Color.White.copy(alpha = 0.16f) else MaterialTheme.colorScheme.outline
                )
            ) {
                Box(contentAlignment = Alignment.TopEnd) {
                    IconButton(
                        onClick = onOpenHistory,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("history_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.History,
                            contentDescription = stringResource(R.string.history_button_desc),
                            tint = contentColor
                        )
                    }
                    if (historyCount > 0) {
                        Box(
                            modifier = Modifier
                                .padding(top = 6.dp, end = 6.dp)
                                .size(16.dp)
                                .clip(CircleShape)
                                .background(CoralMarker),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = historyCount.coerceAtMost(9).toString(),
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun ScanModeSwitcher(
    selectedMode: ScanMode,
    onSelectMode: (ScanMode) -> Unit,
    darkOverlay: Boolean,
    modifier: Modifier = Modifier
) {
    val containerColor = if (darkOverlay) {
        Color(0xFF0F172A).copy(alpha = 0.72f)
    } else {
        MaterialTheme.colorScheme.surfaceVariant
    }

    Surface(
        color = containerColor,
        shape = RoundedCornerShape(24.dp),
        border = BorderStroke(
            1.dp,
            if (darkOverlay) Color.White.copy(alpha = 0.16f) else MaterialTheme.colorScheme.outline
        ),
        modifier = modifier
    ) {
        Row(
            modifier = Modifier.padding(4.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            ModeTabChip(
                label = stringResource(R.string.mode_screen),
                icon = Icons.Rounded.Layers,
                selected = selectedMode == ScanMode.ON_SCREEN,
                darkOverlay = darkOverlay,
                onClick = { onSelectMode(ScanMode.ON_SCREEN) },
                modifier = Modifier.testTag("mode_screen_tab")
            )
            ModeTabChip(
                label = stringResource(R.string.mode_camera),
                icon = Icons.Rounded.CameraAlt,
                selected = selectedMode == ScanMode.CAMERA,
                darkOverlay = darkOverlay,
                onClick = { onSelectMode(ScanMode.CAMERA) },
                modifier = Modifier.testTag("mode_camera_tab")
            )
        }
    }
}

@Composable
private fun ModeTabChip(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    selected: Boolean,
    darkOverlay: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val bgColor = if (selected) CobaltPrimary else Color.Transparent
    val fgColor = when {
        selected -> Color.White
        darkOverlay -> Color.White.copy(alpha = 0.85f)
        else -> MaterialTheme.colorScheme.onSurfaceVariant
    }

    Surface(
        onClick = onClick,
        color = bgColor,
        shape = RoundedCornerShape(20.dp),
        modifier = modifier
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = fgColor,
                modifier = Modifier.size(16.dp)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                color = fgColor
            )
        }
    }
}

@Composable
fun MarkStyleTogglePill(
    markStyle: MarkStyle,
    onClick: () -> Unit,
    darkOverlay: Boolean,
    modifier: Modifier = Modifier
) {
    val isCircle = markStyle == MarkStyle.CIRCLE
    val circleTint = if (darkOverlay) Color(0xFFCBD5E1) else Color(0xFF334155)
    val accentColor by animateColorAsState(
        targetValue = if (isCircle) circleTint else EmeraldCheck,
        label = "markAccent"
    )
    val bgColor = if (darkOverlay) {
        Color(0xFF0F172A).copy(alpha = 0.72f)
    } else {
        MaterialTheme.colorScheme.surface
    }
    val textColor = if (darkOverlay) Color.White else MaterialTheme.colorScheme.onSurface

    Surface(
        onClick = onClick,
        color = bgColor,
        shape = RoundedCornerShape(24.dp),
        border = BorderStroke(1.dp, accentColor.copy(alpha = 0.65f)),
        modifier = modifier
            .minimumInteractiveComponentSize()
            .testTag("mark_style_toggle")
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
        ) {
            Icon(
                imageVector = if (isCircle) Icons.Rounded.RadioButtonUnchecked else Icons.Rounded.Check,
                contentDescription = null,
                tint = accentColor,
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = stringResource(if (isCircle) R.string.mark_mode_circle else R.string.mark_mode_check),
                style = MaterialTheme.typography.labelMedium,
                color = textColor,
                fontWeight = FontWeight.SemiBold
            )
        }
    }
}

@Composable
fun VoiceCommandPill(
    enabled: Boolean,
    darkOverlay: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val bgColor = when {
        enabled && darkOverlay -> EmeraldCheck.copy(alpha = 0.24f)
        enabled -> EmeraldCheck.copy(alpha = 0.14f)
        darkOverlay -> Color(0xFF0F172A).copy(alpha = 0.72f)
        else -> MaterialTheme.colorScheme.surface
    }
    val borderColor = when {
        enabled -> EmeraldCheck.copy(alpha = 0.8f)
        darkOverlay -> Color.White.copy(alpha = 0.2f)
        else -> MaterialTheme.colorScheme.outline
    }
    val contentColor = when {
        enabled && darkOverlay -> Color(0xFF6EE7B7)
        enabled -> EmeraldCheck
        darkOverlay -> Color.White
        else -> MaterialTheme.colorScheme.onSurface
    }

    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(24.dp),
        color = bgColor,
        border = BorderStroke(1.dp, borderColor),
        modifier = modifier
            .minimumInteractiveComponentSize()
            .testTag("voice_command_toggle")
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
        ) {
            Icon(
                imageVector = if (enabled) Icons.Rounded.Mic else Icons.Rounded.MicOff,
                contentDescription = stringResource(R.string.voice_command_desc),
                tint = contentColor,
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(5.dp))
            Text(
                text = stringResource(R.string.voice_command_label),
                style = MaterialTheme.typography.labelLarge,
                color = contentColor,
                fontWeight = if (enabled) FontWeight.Bold else FontWeight.Medium
            )
        }
    }
}

@Composable
fun SingleCircularScanButton(
    isScanning: Boolean,
    isActiveStopMode: Boolean = false,
    enabled: Boolean,
    buttonConfig: ButtonStyleConfig = ButtonStyleConfig(),
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed) 0.92f else 1f,
        animationSpec = spring(dampingRatio = 0.6f, stiffness = 450f),
        label = "scanBtnScale"
    )

    val pulseTransition = rememberInfiniteTransition(label = "scanPulse")
    val pulseScale by pulseTransition.animateFloat(
        initialValue = 1f,
        targetValue = 1.12f,
        animationSpec = infiniteRepeatable(
            animation = tween(900, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulseScale"
    )

    val gradientColors = if (isActiveStopMode) {
        listOf(CoralMarker, Color(0xFFBE123C))
    } else {
        listOf(CobaltPrimary, Color(0xFF2563EB))
    }

    val coreSize = buttonConfig.sizeDp.dp
    val ringPad = (buttonConfig.sizeDp * 0.25f).coerceIn(3f, 16f).dp
    val ringSize = coreSize + ringPad
    val ringStroke = (buttonConfig.sizeDp / 64f * 3f).coerceIn(1f, 3f).dp
    val containerSize = maxOf(ringSize + 4.dp, 48.dp)

    val buttonAlpha = buttonConfig.opacity.coerceIn(
        ButtonStyleConfig.MIN_BUTTON_OPACITY,
        ButtonStyleConfig.MAX_BUTTON_OPACITY
    )

    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .size(containerSize)
            .minimumInteractiveComponentSize()
            .clickable(
                enabled = enabled && !isScanning,
                interactionSource = interactionSource,
                indication = null,
                onClick = onClick
            )
            .testTag("single_scan_button")
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .scale(if (isScanning || isActiveStopMode) pulseScale else scale)
                .alpha(if (isScanning) 1f else buttonAlpha)
        ) {
            Box(
                modifier = Modifier
                    .size(ringSize)
                    .clip(CircleShape)
                    .background(
                        Brush.radialGradient(
                            colors = listOf(
                                Color.White.copy(alpha = 0.34f),
                                Color.White.copy(alpha = 0.12f)
                            )
                        )
                    )
                    .border(
                        ringStroke,
                        if (isActiveStopMode) CoralMarker.copy(alpha = 0.7f) else Color.White.copy(alpha = 0.92f),
                        CircleShape
                    )
            )

            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(coreSize)
                    .clip(CircleShape)
                    .background(brush = Brush.linearGradient(colors = gradientColors))
            ) {
                when {
                    isScanning -> {
                        CircularProgressIndicator(
                            color = Color.White,
                            strokeWidth = (buttonConfig.sizeDp / 64f * 3.5f).coerceIn(1.5f, 3.5f).dp,
                            modifier = Modifier.size(coreSize * 0.52f)
                        )
                    }
                    isActiveStopMode -> {
                        Icon(
                            imageVector = Icons.Rounded.Stop,
                            contentDescription = stringResource(R.string.notification_stop_action),
                            tint = Color.White,
                            modifier = Modifier.size(coreSize * 0.52f)
                        )
                    }
                    buttonConfig.icon == ScanButtonIcon.CUSTOM && buttonConfig.customBitmap != null -> {
                        val bmp = remember(buttonConfig.customBitmap) {
                            buttonConfig.customBitmap.asImageBitmap()
                        }
                        Image(
                            bitmap = bmp,
                            contentDescription = stringResource(R.string.scan_button_desc),
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.size(coreSize)
                        )
                    }
                    else -> {
                        Image(
                            painter = painterResource(id = buttonConfig.icon.drawableRes),
                            contentDescription = stringResource(R.string.scan_button_desc),
                            colorFilter = ColorFilter.tint(Color.White),
                            modifier = Modifier.size(coreSize * 0.50f)
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun OnScreenScanCard(
    isFloatingActive: Boolean,
    voiceCommandEnabled: Boolean,
    autoTapEnabled: Boolean,
    autoScrollConfig: AutoScrollConfig,
    isAccessibilityConnected: Boolean,
    backgroundStealthEnabled: Boolean,
    hideFloatingButton: Boolean,
    onToggleAutoTap: () -> Unit,
    onToggleAutoScroll: () -> Unit,
    onToggleAutoScrollSwipe: () -> Unit,
    onAutoScrollWaitChange: (Float) -> Unit,
    onAutoScrollDistanceChange: (Float) -> Unit,
    onToggleBackgroundStealth: () -> Unit,
    onToggleHideFloatingButton: () -> Unit,
    onMinimizeNow: () -> Unit,
    statusMessage: String?,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .widthIn(max = 460.dp)
            .padding(horizontal = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 2.dp,
            border = BorderStroke(
                1.dp,
                if (isFloatingActive) EmeraldCheck.copy(alpha = 0.55f) else MaterialTheme.colorScheme.outline
            )
        ) {
            Column(
                modifier = Modifier.padding(18.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Image(
                    painter = painterResource(id = R.drawable.quiz_scan_guide_1797318627607),
                    contentDescription = stringResource(R.string.screen_scan_title),
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(140.dp)
                        .clip(RoundedCornerShape(16.dp))
                )
                Spacer(modifier = Modifier.height(14.dp))

                Surface(
                    color = if (isFloatingActive) {
                        EmeraldCheck.copy(alpha = 0.14f)
                    } else {
                        MaterialTheme.colorScheme.primaryContainer
                    },
                    shape = RoundedCornerShape(20.dp)
                ) {
                    Text(
                        text = stringResource(
                            if (isFloatingActive) R.string.screen_scan_stop_hint
                            else R.string.screen_scan_start_hint
                        ),
                        style = MaterialTheme.typography.labelMedium,
                        color = if (isFloatingActive) EmeraldCheck else MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                    )
                }

                if (voiceCommandEnabled || autoTapEnabled || autoScrollConfig.enabled || backgroundStealthEnabled) {
                    Spacer(modifier = Modifier.height(8.dp))
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        if (voiceCommandEnabled) {
                            Surface(
                                color = EmeraldCheck.copy(alpha = 0.12f),
                                shape = RoundedCornerShape(16.dp),
                                border = BorderStroke(1.dp, EmeraldCheck.copy(alpha = 0.4f))
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Mic,
                                        contentDescription = null,
                                        tint = EmeraldCheck,
                                        modifier = Modifier.size(15.dp)
                                    )
                                    Spacer(modifier = Modifier.width(5.dp))
                                    Text(
                                        text = stringResource(R.string.voice_listening_badge),
                                        style = MaterialTheme.typography.labelMedium,
                                        color = EmeraldCheck,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                            }
                        }

                        if (autoTapEnabled) {
                            Surface(
                                color = CobaltPrimary.copy(alpha = 0.12f),
                                shape = RoundedCornerShape(16.dp),
                                border = BorderStroke(1.dp, CobaltPrimary.copy(alpha = 0.4f))
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.TouchApp,
                                        contentDescription = null,
                                        tint = CobaltPrimary,
                                        modifier = Modifier.size(15.dp)
                                    )
                                    Spacer(modifier = Modifier.width(5.dp))
                                    Text(
                                        text = stringResource(R.string.auto_tap_active_badge),
                                        style = MaterialTheme.typography.labelMedium,
                                        color = CobaltPrimary,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                            }
                        }

                        if (autoScrollConfig.enabled) {
                            Surface(
                                color = CobaltPrimary.copy(alpha = 0.12f),
                                shape = RoundedCornerShape(16.dp),
                                border = BorderStroke(1.dp, CobaltPrimary.copy(alpha = 0.4f))
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.SwapVert,
                                        contentDescription = null,
                                        tint = CobaltPrimary,
                                        modifier = Modifier.size(15.dp)
                                    )
                                    Spacer(modifier = Modifier.width(5.dp))
                                    Text(
                                        text = stringResource(R.string.auto_scroll_active_badge),
                                        style = MaterialTheme.typography.labelMedium,
                                        color = CobaltPrimary,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                            }
                        }

                        if (backgroundStealthEnabled) {
                            Surface(
                                color = EmeraldCheck.copy(alpha = 0.12f),
                                shape = RoundedCornerShape(16.dp),
                                border = BorderStroke(1.dp, EmeraldCheck.copy(alpha = 0.4f))
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.VisibilityOff,
                                        contentDescription = null,
                                        tint = EmeraldCheck,
                                        modifier = Modifier.size(15.dp)
                                    )
                                    Spacer(modifier = Modifier.width(5.dp))
                                    Text(
                                        text = stringResource(R.string.stealth_active_badge),
                                        style = MaterialTheme.typography.labelMedium,
                                        color = EmeraldCheck,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = stringResource(
                        if (isFloatingActive) R.string.screen_scan_active_title
                        else R.string.screen_scan_title
                    ),
                    style = MaterialTheme.typography.headlineSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = stringResource(
                        if (isFloatingActive) R.string.screen_scan_active_subtitle
                        else R.string.screen_scan_subtitle
                    ),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )

                Spacer(modifier = Modifier.height(12.dp))
                AutoTapToggleRow(
                    enabled = autoTapEnabled,
                    isAccessibilityConnected = isAccessibilityConnected,
                    onToggle = onToggleAutoTap,
                    switchTestTag = "auto_tap_switch"
                )

                Spacer(modifier = Modifier.height(10.dp))
                AutoScrollCard(
                    config = autoScrollConfig,
                    isAccessibilityConnected = isAccessibilityConnected,
                    onToggleEnabled = onToggleAutoScroll,
                    onToggleSwipeEnabled = onToggleAutoScrollSwipe,
                    onWaitSecondsChange = onAutoScrollWaitChange,
                    onSwipeDistanceChange = onAutoScrollDistanceChange,
                    tagPrefix = "main"
                )

                Spacer(modifier = Modifier.height(10.dp))
                BackgroundStealthCard(
                    stealthEnabled = backgroundStealthEnabled,
                    hideFloatingButton = hideFloatingButton,
                    isFloatingActive = isFloatingActive,
                    onToggleStealth = onToggleBackgroundStealth,
                    onToggleHideFloatingButton = onToggleHideFloatingButton,
                    onMinimizeNow = onMinimizeNow,
                    tagPrefix = "main"
                )

                if (!statusMessage.isNullOrBlank()) {
                    Spacer(modifier = Modifier.height(12.dp))
                    Surface(
                        color = CoralMarker.copy(alpha = 0.12f),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = statusMessage,
                            style = MaterialTheme.typography.bodyMedium,
                            color = CoralMarker,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun BackgroundStealthCard(
    stealthEnabled: Boolean,
    hideFloatingButton: Boolean,
    isFloatingActive: Boolean,
    onToggleStealth: () -> Unit,
    onToggleHideFloatingButton: () -> Unit,
    onMinimizeNow: (() -> Unit)?,
    tagPrefix: String,
    modifier: Modifier = Modifier
) {
    Surface(
        color = if (stealthEnabled) {
            EmeraldCheck.copy(alpha = 0.08f)
        } else {
            MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f)
        },
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(
            1.dp,
            if (stealthEnabled) EmeraldCheck.copy(alpha = 0.5f) else MaterialTheme.colorScheme.outlineVariant
        ),
        modifier = modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .minimumInteractiveComponentSize()
                    .clickable(onClick = onToggleStealth)
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(36.dp)
                        .clip(CircleShape)
                        .background(
                            if (stealthEnabled) EmeraldCheck else MaterialTheme.colorScheme.surface
                        )
                ) {
                    Icon(
                        imageVector = Icons.Rounded.VisibilityOff,
                        contentDescription = null,
                        tint = if (stealthEnabled) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(20.dp)
                    )
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.stealth_mode_title),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = stringResource(R.string.stealth_mode_subtitle),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Spacer(modifier = Modifier.width(8.dp))
                Switch(
                    checked = stealthEnabled,
                    onCheckedChange = { onToggleStealth() },
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = Color.White,
                        checkedTrackColor = EmeraldCheck
                    ),
                    modifier = Modifier.testTag("${tagPrefix}_stealth_switch")
                )
            }

            AnimatedVisibility(visible = stealthEnabled) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    HorizontalDivider(
                        color = EmeraldCheck.copy(alpha = 0.25f),
                        modifier = Modifier.padding(horizontal = 12.dp)
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .minimumInteractiveComponentSize()
                            .clickable(onClick = onToggleHideFloatingButton)
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = stringResource(R.string.hide_floating_btn_title),
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = stringResource(R.string.hide_floating_btn_subtitle),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Switch(
                            checked = hideFloatingButton,
                            onCheckedChange = { onToggleHideFloatingButton() },
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = Color.White,
                                checkedTrackColor = EmeraldCheck
                            ),
                            modifier = Modifier.testTag("${tagPrefix}_hide_bubble_switch")
                        )
                    }

                    if (isFloatingActive && onMinimizeNow != null) {
                        OutlinedButton(
                            onClick = onMinimizeNow,
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, EmeraldCheck.copy(alpha = 0.6f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(start = 12.dp, end = 12.dp, bottom = 12.dp)
                                .height(48.dp)
                                .testTag("${tagPrefix}_minimize_now_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.VisibilityOff,
                                contentDescription = null,
                                tint = EmeraldCheck,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = stringResource(R.string.minimize_now_button),
                                color = EmeraldCheck,
                                style = MaterialTheme.typography.labelLarge
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun AutoTapToggleRow(
    enabled: Boolean,
    isAccessibilityConnected: Boolean,
    onToggle: () -> Unit,
    switchTestTag: String,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onToggle,
        color = if (enabled) {
            CobaltPrimary.copy(alpha = 0.10f)
        } else {
            MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f)
        },
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(
            1.dp,
            if (enabled) CobaltPrimary.copy(alpha = 0.5f) else MaterialTheme.colorScheme.outlineVariant
        ),
        modifier = modifier
            .fillMaxWidth()
            .minimumInteractiveComponentSize()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(36.dp)
                    .clip(CircleShape)
                    .background(
                        if (enabled) CobaltPrimary else MaterialTheme.colorScheme.surface
                    )
            ) {
                Icon(
                    imageVector = Icons.Rounded.TouchApp,
                    contentDescription = null,
                    tint = if (enabled) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(20.dp)
                )
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(R.string.auto_tap_title),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = stringResource(
                        if (isAccessibilityConnected) R.string.auto_tap_subtitle_ready
                        else R.string.auto_tap_subtitle_needs_permission
                    ),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Spacer(modifier = Modifier.width(8.dp))
            Switch(
                checked = enabled,
                onCheckedChange = { onToggle() },
                colors = SwitchDefaults.colors(
                    checkedThumbColor = Color.White,
                    checkedTrackColor = CobaltPrimary
                ),
                modifier = Modifier.testTag(switchTestTag)
            )
        }
    }
}

@Composable
fun CameraPermissionGuide(
    onGrantCamera: () -> Unit,
    onPickImage: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .widthIn(max = 460.dp)
            .padding(horizontal = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 2.dp,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
        ) {
            Column(
                modifier = Modifier.padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Image(
                    painter = painterResource(id = R.drawable.quiz_scan_guide_1797318627607),
                    contentDescription = stringResource(R.string.camera_permission_title),
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(195.dp)
                        .clip(RoundedCornerShape(16.dp))
                )
                Spacer(modifier = Modifier.height(16.dp))
                Text(
                    text = stringResource(R.string.camera_permission_title),
                    style = MaterialTheme.typography.headlineSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = stringResource(R.string.camera_permission_subtitle),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(18.dp))
                Button(
                    onClick = onGrantCamera,
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("grant_camera_button")
                ) {
                    Text(
                        text = stringResource(R.string.grant_camera_button),
                        style = MaterialTheme.typography.labelLarge
                    )
                }
                Spacer(modifier = Modifier.height(10.dp))
                OutlinedButton(
                    onClick = onPickImage,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("pick_image_fallback_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.PhotoLibrary,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = stringResource(R.string.pick_screenshot_button),
                        style = MaterialTheme.typography.labelLarge
                    )
                }
            }
        }
    }
}
