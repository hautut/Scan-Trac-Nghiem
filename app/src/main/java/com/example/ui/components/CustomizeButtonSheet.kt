package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.AutoScrollConfig
import com.example.model.ButtonStyleConfig
import com.example.model.MarkOpacityConfig
import com.example.model.ScanButtonIcon
import com.example.ui.theme.CobaltPrimary
import com.example.ui.theme.EmeraldCheck
import kotlin.math.roundToInt

private data class IconOptionItem(
    val icon: ScanButtonIcon,
    val labelRes: Int
)

@Composable
fun CustomizeButtonSheet(
    buttonConfig: ButtonStyleConfig,
    markOpacityConfig: MarkOpacityConfig,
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
    onSizeChange: (Float) -> Unit,
    onButtonOpacityChange: (Float) -> Unit,
    onSelectIcon: (ScanButtonIcon) -> Unit,
    onPickCustomImage: () -> Unit,
    onCircleOpacityChange: (Float) -> Unit,
    onCheckOpacityChange: (Float) -> Unit,
    onReset: () -> Unit,
    onClose: () -> Unit
) {
    val iconOptions = remember(buttonConfig.customBitmap) {
        buildList {
            add(IconOptionItem(ScanButtonIcon.SPARKLE, R.string.icon_sparkle))
            add(IconOptionItem(ScanButtonIcon.SEARCH, R.string.icon_search))
            add(IconOptionItem(ScanButtonIcon.PENCIL, R.string.icon_pencil))
            add(IconOptionItem(ScanButtonIcon.CIRCLE, R.string.icon_circle))
            add(IconOptionItem(ScanButtonIcon.DOT, R.string.icon_dot))
            if (buttonConfig.customBitmap != null) {
                add(IconOptionItem(ScanButtonIcon.CUSTOM, R.string.icon_custom))
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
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
                text = stringResource(R.string.customize_button_title),
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface
            )
            Row(verticalAlignment = Alignment.CenterVertically) {
                TextButton(
                    onClick = onReset,
                    modifier = Modifier.testTag("reset_button_style")
                ) {
                    Text(text = stringResource(R.string.reset_button_style))
                }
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
        }

        Spacer(modifier = Modifier.height(8.dp))

        // Live preview of the circular button at exact chosen size & icon
        Surface(
            color = MaterialTheme.colorScheme.surfaceVariant,
            shape = RoundedCornerShape(20.dp),
            modifier = Modifier
                .fillMaxWidth()
                .height(124.dp)
        ) {
            Box(contentAlignment = Alignment.Center) {
                val previewSize = buttonConfig.sizeDp.dp
                val previewBorder = (buttonConfig.sizeDp / 64f * 2.5f).coerceIn(0.8f, 2.5f).dp
                val previewAlpha = buttonConfig.opacity.coerceIn(
                    ButtonStyleConfig.MIN_BUTTON_OPACITY,
                    ButtonStyleConfig.MAX_BUTTON_OPACITY
                )
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(previewSize)
                        .alpha(previewAlpha)
                        .clip(CircleShape)
                        .background(
                            brush = Brush.linearGradient(
                                colors = listOf(CobaltPrimary, Color(0xFF2563EB))
                            )
                        )
                        .border(previewBorder, Color.White.copy(alpha = 0.92f), CircleShape)
                ) {
                    if (buttonConfig.icon == ScanButtonIcon.CUSTOM && buttonConfig.customBitmap != null) {
                        val bmp = remember(buttonConfig.customBitmap) {
                            buttonConfig.customBitmap.asImageBitmap()
                        }
                        Image(
                            bitmap = bmp,
                            contentDescription = stringResource(R.string.scan_button_desc),
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                    } else {
                        Image(
                            painter = painterResource(id = buttonConfig.icon.drawableRes),
                            contentDescription = stringResource(R.string.scan_button_desc),
                            colorFilter = ColorFilter.tint(Color.White),
                            modifier = Modifier.size(previewSize * 0.46f)
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(18.dp))

        // Size control: Slider + quick presets
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = stringResource(R.string.button_size_label),
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = "${buttonConfig.sizeDp.roundToInt()} dp",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary
            )
        }

        Slider(
            value = buttonConfig.sizeDp,
            onValueChange = onSizeChange,
            valueRange = ButtonStyleConfig.MIN_BUTTON_SIZE_DP..ButtonStyleConfig.MAX_BUTTON_SIZE_DP,
            colors = SliderDefaults.colors(
                thumbColor = CobaltPrimary,
                activeTrackColor = CobaltPrimary
            ),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("button_size_slider")
        )

        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            SizePresetChip(
                label = stringResource(R.string.size_small),
                selected = buttonConfig.sizeDp <= 32f,
                onClick = { onSizeChange(ButtonStyleConfig.MIN_BUTTON_SIZE_DP) },
                modifier = Modifier
                    .weight(1f)
                    .testTag("size_preset_small")
            )
            SizePresetChip(
                label = stringResource(R.string.size_medium),
                selected = buttonConfig.sizeDp in 33f..72f,
                onClick = { onSizeChange(64f) },
                modifier = Modifier
                    .weight(1f)
                    .testTag("size_preset_medium")
            )
            SizePresetChip(
                label = stringResource(R.string.size_large),
                selected = buttonConfig.sizeDp >= 73f,
                onClick = { onSizeChange(84f) },
                modifier = Modifier
                    .weight(1f)
                    .testTag("size_preset_large")
            )
        }

        Spacer(modifier = Modifier.height(16.dp))

        OpacityControlBlock(
            title = stringResource(R.string.button_opacity_label),
            opacity = buttonConfig.opacity,
            activeColor = CobaltPrimary,
            sliderTestTag = "button_opacity_slider",
            presetTagPrefix = "button_opacity",
            boldPreset = ButtonStyleConfig.MAX_BUTTON_OPACITY,
            onOpacityChange = onButtonOpacityChange
        )

        Spacer(modifier = Modifier.height(18.dp))

        Text(
            text = stringResource(R.string.button_icon_label),
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurface
        )

        Spacer(modifier = Modifier.height(10.dp))

        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            contentPadding = PaddingValues(vertical = 2.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            items(iconOptions, key = { it.icon.key }) { option ->
                val isSelected = buttonConfig.icon == option.icon
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier
                        .clip(RoundedCornerShape(16.dp))
                        .clickable { onSelectIcon(option.icon) }
                        .padding(horizontal = 6.dp, vertical = 4.dp)
                        .testTag("icon_option_${option.icon.key}")
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(52.dp)
                            .clip(CircleShape)
                            .background(
                                if (isSelected) CobaltPrimary else MaterialTheme.colorScheme.surfaceVariant
                            )
                            .border(
                                width = if (isSelected) 2.dp else 1.dp,
                                color = if (isSelected) CobaltPrimary else MaterialTheme.colorScheme.outline,
                                shape = CircleShape
                            )
                    ) {
                        if (option.icon == ScanButtonIcon.CUSTOM && buttonConfig.customBitmap != null) {
                            val bmp = remember(buttonConfig.customBitmap) {
                                buttonConfig.customBitmap.asImageBitmap()
                            }
                            Image(
                                bitmap = bmp,
                                contentDescription = stringResource(option.labelRes),
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                        } else {
                            Image(
                                painter = painterResource(id = option.icon.drawableRes),
                                contentDescription = stringResource(option.labelRes),
                                colorFilter = ColorFilter.tint(
                                    if (isSelected) Color.White else MaterialTheme.colorScheme.onSurface
                                ),
                                modifier = Modifier.size(24.dp)
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = stringResource(option.labelRes),
                        style = MaterialTheme.typography.labelMedium,
                        color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        OutlinedButton(
            onClick = onPickCustomImage,
            shape = RoundedCornerShape(16.dp),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.5f)),
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
                .testTag("pick_custom_button_image")
        ) {
            Icon(
                imageVector = Icons.Rounded.PhotoLibrary,
                contentDescription = null,
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = stringResource(R.string.choose_custom_image),
                style = MaterialTheme.typography.labelLarge
            )
        }

        Spacer(modifier = Modifier.height(20.dp))
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
        Spacer(modifier = Modifier.height(18.dp))

        // Section 2: Circle & Checkmark Opacity Controls
        Text(
            text = stringResource(R.string.mark_opacity_section_title),
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurface
        )

        Spacer(modifier = Modifier.height(10.dp))

        MarkOpacityPreviewRow(
            circleOpacity = markOpacityConfig.circleOpacity,
            checkOpacity = markOpacityConfig.checkOpacity
        )

        Spacer(modifier = Modifier.height(14.dp))

        // Circle Opacity Slider + Presets
        OpacityControlBlock(
            title = stringResource(R.string.circle_opacity_label),
            opacity = markOpacityConfig.circleOpacity,
            activeColor = Color(0xFF18181B),
            sliderTestTag = "circle_opacity_slider",
            presetTagPrefix = "circle_opacity",
            onOpacityChange = onCircleOpacityChange
        )

        Spacer(modifier = Modifier.height(14.dp))

        // Checkmark Opacity Slider + Presets
        OpacityControlBlock(
            title = stringResource(R.string.check_opacity_label),
            opacity = markOpacityConfig.checkOpacity,
            activeColor = EmeraldCheck,
            sliderTestTag = "check_opacity_slider",
            presetTagPrefix = "check_opacity",
            onOpacityChange = onCheckOpacityChange
        )

        Spacer(modifier = Modifier.height(18.dp))
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
        Spacer(modifier = Modifier.height(16.dp))

        AutoTapToggleRow(
            enabled = autoTapEnabled,
            isAccessibilityConnected = isAccessibilityConnected,
            onToggle = onToggleAutoTap,
            switchTestTag = "customize_auto_tap_switch"
        )

        Spacer(modifier = Modifier.height(12.dp))

        AutoScrollCard(
            config = autoScrollConfig,
            isAccessibilityConnected = isAccessibilityConnected,
            onToggleEnabled = onToggleAutoScroll,
            onToggleSwipeEnabled = onToggleAutoScrollSwipe,
            onWaitSecondsChange = onAutoScrollWaitChange,
            onSwipeDistanceChange = onAutoScrollDistanceChange,
            tagPrefix = "customize"
        )

        Spacer(modifier = Modifier.height(12.dp))

        BackgroundStealthCard(
            stealthEnabled = backgroundStealthEnabled,
            hideFloatingButton = hideFloatingButton,
            isFloatingActive = false,
            onToggleStealth = onToggleBackgroundStealth,
            onToggleHideFloatingButton = onToggleHideFloatingButton,
            onMinimizeNow = null,
            tagPrefix = "customize"
        )
    }
}

@Composable
private fun MarkOpacityPreviewRow(
    circleOpacity: Float,
    checkOpacity: Float
) {
    val safeCircle = circleOpacity.coerceIn(MarkOpacityConfig.MIN_OPACITY, MarkOpacityConfig.MAX_OPACITY)
    val safeCheck = checkOpacity.coerceIn(MarkOpacityConfig.MIN_OPACITY, MarkOpacityConfig.MAX_OPACITY)

    Surface(
        color = Color(0xFFFAFAFC),
        shape = RoundedCornerShape(18.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Circle preview on sample option A
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier.size(56.dp)
                ) {
                    Text(
                        text = stringResource(R.string.sample_option_a),
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF1E293B)
                    )
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val strokePx = 3.2f + 2.2f * safeCircle
                        drawOval(
                            color = Color(0xFF18181B).copy(alpha = 0.08f * safeCircle),
                            topLeft = Offset(size.width * 0.14f, size.height * 0.14f),
                            size = Size(size.width * 0.72f, size.height * 0.72f)
                        )
                        drawOval(
                            color = Color(0xFF18181B).copy(alpha = safeCircle),
                            topLeft = Offset(size.width * 0.14f, size.height * 0.14f),
                            size = Size(size.width * 0.72f, size.height * 0.72f),
                            style = Stroke(width = strokePx, cap = StrokeCap.Round)
                        )
                    }
                }
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = stringResource(R.string.sample_circle_preview),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            // Checkmark preview on sample option B
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Box(
                    contentAlignment = Alignment.CenterStart,
                    modifier = Modifier
                        .width(74.dp)
                        .height(56.dp)
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(44.dp)
                            .padding(start = 2.dp)
                    ) {
                        Text(
                            text = stringResource(R.string.sample_option_b),
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF1E293B)
                        )
                    }
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val strokePx = 3.5f + 2.0f * safeCheck
                        val pillSize = 40f.coerceAtMost(size.height * 0.72f)
                        val pillLeft = 6f
                        val pillTop = (size.height - pillSize) / 2f
                        drawRoundRect(
                            color = EmeraldCheck.copy(alpha = 0.22f * safeCheck),
                            topLeft = Offset(pillLeft, pillTop),
                            size = Size(pillSize, pillSize),
                            cornerRadius = CornerRadius(12f, 12f)
                        )
                        drawRoundRect(
                            color = EmeraldCheck.copy(alpha = 0.85f * safeCheck),
                            topLeft = Offset(pillLeft, pillTop),
                            size = Size(pillSize, pillSize),
                            cornerRadius = CornerRadius(12f, 12f),
                            style = Stroke(width = strokePx * 0.65f)
                        )
                        val startX = pillLeft + pillSize + 8f
                        val startY = size.height * 0.56f
                        val midX = startX + 12f
                        val midY = size.height * 0.72f
                        val endX = midX + 24f
                        val endY = size.height * 0.30f
                        val path = Path().apply {
                            moveTo(startX, startY)
                            lineTo(midX, midY)
                            lineTo(endX, endY)
                        }
                        drawPath(
                            path = path,
                            color = EmeraldCheck.copy(alpha = safeCheck),
                            style = Stroke(
                                width = strokePx,
                                cap = StrokeCap.Round,
                                join = StrokeJoin.Round
                            )
                        )
                    }
                }
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = stringResource(R.string.sample_check_preview),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun OpacityControlBlock(
    title: String,
    opacity: Float,
    activeColor: Color,
    sliderTestTag: String,
    presetTagPrefix: String,
    boldPreset: Float = 0.95f,
    onOpacityChange: (Float) -> Unit
) {
    val percent = (opacity * 100f).roundToInt()
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = "$percent%",
                style = MaterialTheme.typography.labelLarge,
                color = activeColor
            )
        }

        Slider(
            value = opacity,
            onValueChange = onOpacityChange,
            valueRange = MarkOpacityConfig.MIN_OPACITY..MarkOpacityConfig.MAX_OPACITY,
            colors = SliderDefaults.colors(
                thumbColor = activeColor,
                activeTrackColor = activeColor
            ),
            modifier = Modifier
                .fillMaxWidth()
                .testTag(sliderTestTag)
        )

        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            SizePresetChip(
                label = stringResource(R.string.opacity_faint),
                selected = opacity <= 0.25f,
                onClick = { onOpacityChange(MarkOpacityConfig.MIN_OPACITY) },
                modifier = Modifier
                    .weight(1f)
                    .testTag("${presetTagPrefix}_faint")
            )
            SizePresetChip(
                label = stringResource(R.string.opacity_medium),
                selected = opacity in 0.26f..0.75f,
                onClick = { onOpacityChange(0.58f) },
                modifier = Modifier
                    .weight(1f)
                    .testTag("${presetTagPrefix}_medium")
            )
            SizePresetChip(
                label = stringResource(R.string.opacity_bold),
                selected = opacity >= 0.76f,
                onClick = { onOpacityChange(boldPreset) },
                modifier = Modifier
                    .weight(1f)
                    .testTag("${presetTagPrefix}_bold")
            )
        }
    }
}

@Composable
private fun SizePresetChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    FilterChip(
        selected = selected,
        onClick = onClick,
        label = {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(text = label, fontWeight = FontWeight.SemiBold)
            }
        },
        colors = FilterChipDefaults.filterChipColors(
            selectedContainerColor = CobaltPrimary.copy(alpha = 0.14f),
            selectedLabelColor = CobaltPrimary
        ),
        modifier = modifier
    )
}
