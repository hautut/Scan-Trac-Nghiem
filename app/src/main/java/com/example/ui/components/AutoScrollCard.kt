package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.SwapVert
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.AutoScrollConfig
import com.example.ui.theme.CobaltPrimary
import java.util.Locale
import kotlin.math.roundToInt

@Composable
fun AutoScrollCard(
    config: AutoScrollConfig,
    isAccessibilityConnected: Boolean,
    onToggleEnabled: () -> Unit,
    onToggleSwipeEnabled: () -> Unit,
    onWaitSecondsChange: (Float) -> Unit,
    onSwipeDistanceChange: (Float) -> Unit,
    tagPrefix: String,
    modifier: Modifier = Modifier
) {
    Surface(
        color = if (config.enabled) {
            CobaltPrimary.copy(alpha = 0.08f)
        } else {
            MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f)
        },
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(
            1.dp,
            if (config.enabled) CobaltPrimary.copy(alpha = 0.5f) else MaterialTheme.colorScheme.outlineVariant
        ),
        modifier = modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .minimumInteractiveComponentSize()
                    .clickable(onClick = onToggleEnabled)
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(36.dp)
                        .clip(CircleShape)
                        .background(
                            if (config.enabled) CobaltPrimary else MaterialTheme.colorScheme.surface
                        )
                ) {
                    Icon(
                        imageVector = Icons.Rounded.SwapVert,
                        contentDescription = null,
                        tint = if (config.enabled) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(20.dp)
                    )
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.auto_scroll_title),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = stringResource(
                            if (isAccessibilityConnected || !config.swipeEnabled) {
                                R.string.auto_scroll_subtitle_ready
                            } else {
                                R.string.auto_scroll_subtitle_needs_permission
                            }
                        ),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Spacer(modifier = Modifier.width(8.dp))
                Switch(
                    checked = config.enabled,
                    onCheckedChange = { onToggleEnabled() },
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = Color.White,
                        checkedTrackColor = CobaltPrimary
                    ),
                    modifier = Modifier.testTag("${tagPrefix}_auto_scroll_switch")
                )
            }

            AnimatedVisibility(visible = config.enabled) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 12.dp)
                ) {
                    HorizontalDivider(
                        color = CobaltPrimary.copy(alpha = 0.22f),
                        modifier = Modifier.padding(horizontal = 12.dp)
                    )

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .minimumInteractiveComponentSize()
                            .clickable(onClick = onToggleSwipeEnabled)
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = stringResource(R.string.auto_scroll_swipe_title),
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = stringResource(R.string.auto_scroll_swipe_subtitle),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Switch(
                            checked = config.swipeEnabled,
                            onCheckedChange = { onToggleSwipeEnabled() },
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = Color.White,
                                checkedTrackColor = CobaltPrimary
                            ),
                            modifier = Modifier.testTag("${tagPrefix}_auto_scroll_swipe_switch")
                        )
                    }

                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = stringResource(R.string.auto_scroll_wait_label),
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "${String.format(Locale.US, "%.1f", config.waitSeconds)}s",
                                style = MaterialTheme.typography.labelLarge,
                                color = CobaltPrimary
                            )
                        }

                        Slider(
                            value = config.waitSeconds,
                            onValueChange = onWaitSecondsChange,
                            valueRange = AutoScrollConfig.MIN_WAIT_SECONDS..AutoScrollConfig.MAX_WAIT_SECONDS,
                            colors = SliderDefaults.colors(
                                thumbColor = CobaltPrimary,
                                activeTrackColor = CobaltPrimary
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("${tagPrefix}_auto_scroll_wait_slider")
                        )

                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            AutoScrollPresetChip(
                                label = "1.5s",
                                selected = config.waitSeconds in 1.0f..2.2f,
                                onClick = { onWaitSecondsChange(1.5f) },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("${tagPrefix}_wait_1_5s")
                            )
                            AutoScrollPresetChip(
                                label = "3.0s",
                                selected = config.waitSeconds in 2.3f..4.0f,
                                onClick = { onWaitSecondsChange(3.0f) },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("${tagPrefix}_wait_3s")
                            )
                            AutoScrollPresetChip(
                                label = "5.0s",
                                selected = config.waitSeconds > 4.0f,
                                onClick = { onWaitSecondsChange(5.0f) },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("${tagPrefix}_wait_5s")
                            )
                        }
                    }

                    AnimatedVisibility(visible = config.swipeEnabled) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp)
                                .padding(top = 10.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = stringResource(R.string.auto_scroll_distance_label),
                                    style = MaterialTheme.typography.bodySmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = "${(config.swipeDistancePercent * 100f).roundToInt()}%",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = CobaltPrimary
                                )
                            }

                            Slider(
                                value = config.swipeDistancePercent,
                                onValueChange = onSwipeDistanceChange,
                                valueRange = AutoScrollConfig.MIN_SWIPE_DISTANCE_PERCENT..AutoScrollConfig.MAX_SWIPE_DISTANCE_PERCENT,
                                colors = SliderDefaults.colors(
                                    thumbColor = CobaltPrimary,
                                    activeTrackColor = CobaltPrimary
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("${tagPrefix}_auto_scroll_distance_slider")
                            )

                            Spacer(modifier = Modifier.height(2.dp))
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                AutoScrollPresetChip(
                                    label = stringResource(R.string.auto_scroll_distance_short),
                                    selected = config.swipeDistancePercent <= 0.42f,
                                    onClick = { onSwipeDistanceChange(0.35f) },
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("${tagPrefix}_distance_short")
                                )
                                AutoScrollPresetChip(
                                    label = stringResource(R.string.auto_scroll_distance_medium),
                                    selected = config.swipeDistancePercent in 0.43f..0.67f,
                                    onClick = { onSwipeDistanceChange(0.55f) },
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("${tagPrefix}_distance_medium")
                                )
                                AutoScrollPresetChip(
                                    label = stringResource(R.string.auto_scroll_distance_long),
                                    selected = config.swipeDistancePercent >= 0.68f,
                                    onClick = { onSwipeDistanceChange(0.75f) },
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("${tagPrefix}_distance_long")
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AutoScrollPresetChip(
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
