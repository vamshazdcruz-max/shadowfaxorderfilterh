package com.example.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.PauseCircle
import androidx.compose.material.icons.rounded.Radar
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.domain.FilterRules
import com.example.ui.OrderRadarUiState
import com.example.ui.theme.AmberVolt
import com.example.ui.theme.EmeraldSignal
import java.util.Locale

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun RadarTelemetryHeroCard(
    uiState: OrderRadarUiState,
    onToggleMonitoring: (Boolean) -> Unit,
    onRuleChipClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val isArmed = uiState.isFullyArmed
    val isPaused = !uiState.rules.isMonitoringEnabled

    val statusColor = when {
        isArmed -> EmeraldSignal
        isPaused -> MaterialTheme.colorScheme.onSurfaceVariant
        else -> AmberVolt
    }

    val statusLabel = when {
        isArmed -> stringResource(R.string.status_armed)
        isPaused -> stringResource(R.string.status_paused)
        else -> stringResource(R.string.status_needs_setup)
    }

    val statusSubtext = when {
        isArmed && uiState.isListenerBound -> "Live listener active for Shadowfax notifications"
        isArmed -> "Permission granted — waiting for Shadowfax alerts"
        isPaused -> "Order alerts are paused. Flip switch to resume."
        else -> "Grant Notification Access & Push Alerts below to arm."
    }

    val infiniteTransition = rememberInfiniteTransition(label = "radar_pulse")
    val pulseProgress by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "pulse_ring",
    )

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(
            width = 1.dp,
            color = statusColor.copy(alpha = if (isArmed) 0.45f else 0.25f),
        ),
        tonalElevation = 4.dp,
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.linearGradient(
                        colors = listOf(
                            statusColor.copy(alpha = 0.14f),
                            Color.Transparent,
                            MaterialTheme.colorScheme.primary.copy(alpha = 0.08f),
                        ),
                    ),
                )
                .padding(20.dp),
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp),
                        modifier = Modifier.weight(1f),
                    ) {
                        Box(
                            modifier = Modifier.size(54.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Canvas(modifier = Modifier.matchParentSize()) {
                                val center = Offset(size.width / 2f, size.height / 2f)
                                val maxRadius = size.minDimension / 2f
                                if (isArmed) {
                                    val r1 = maxRadius * (0.4f + 0.6f * pulseProgress)
                                    val r2 = maxRadius * (0.4f + 0.6f * ((pulseProgress + 0.5f) % 1f))
                                    drawCircle(
                                        color = statusColor.copy(alpha = (1f - pulseProgress) * 0.55f),
                                        radius = r1,
                                        center = center,
                                        style = Stroke(width = 2.dp.toPx()),
                                    )
                                    drawCircle(
                                        color = statusColor.copy(alpha = (1f - ((pulseProgress + 0.5f) % 1f)) * 0.45f),
                                        radius = r2,
                                        center = center,
                                        style = Stroke(width = 1.5.dp.toPx()),
                                    )
                                }
                                drawCircle(
                                    color = statusColor.copy(alpha = 0.18f),
                                    radius = maxRadius * 0.66f,
                                    center = center,
                                )
                            }
                            Icon(
                                imageVector = when {
                                    isArmed -> Icons.Rounded.Radar
                                    isPaused -> Icons.Rounded.PauseCircle
                                    else -> Icons.Rounded.WarningAmber
                                },
                                contentDescription = statusLabel,
                                tint = statusColor,
                                modifier = Modifier.size(26.dp),
                            )
                        }

                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(8.dp)
                                        .clip(CircleShape)
                                        .background(statusColor),
                                )
                                Text(
                                    text = statusLabel,
                                    style = MaterialTheme.typography.titleLarge,
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                            }
                            Text(
                                text = statusSubtext,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }

                    Switch(
                        checked = uiState.rules.isMonitoringEnabled,
                        onCheckedChange = onToggleMonitoring,
                        modifier = Modifier
                            .testTag("monitoring_master_switch")
                            .minimumInteractiveComponentSize()
                            .semantics {
                                contentDescription = if (uiState.rules.isMonitoringEnabled) {
                                    "Disable Shadowfax order monitoring"
                                } else {
                                    "Enable Shadowfax order monitoring"
                                }
                            },
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = MaterialTheme.colorScheme.onSecondary,
                            checkedTrackColor = EmeraldSignal,
                        ),
                    )
                }

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    TelemetryPill(
                        label = "PAYOUT ≥ ₹${formatCleanNumber(uiState.rules.minPayoutInr)}",
                        accent = MaterialTheme.colorScheme.primary,
                        onClick = onRuleChipClick,
                        testTag = "pill_min_payout",
                    )
                    TelemetryPill(
                        label = "DISTANCE ≤ ${formatCleanNumber(uiState.rules.maxTotalDistanceKm)} KM",
                        accent = EmeraldSignal,
                        onClick = onRuleChipClick,
                        testTag = "pill_max_distance",
                    )
                    TelemetryPill(
                        label = "MATCHED: ${uiState.stats.totalMatched}",
                        accent = MaterialTheme.colorScheme.onSurface,
                        onClick = onRuleChipClick,
                        testTag = "pill_matched_count",
                    )
                }
            }
        }
    }
}

@Composable
private fun TelemetryPill(
    label: String,
    accent: Color,
    onClick: () -> Unit,
    testTag: String,
) {
    Surface(
        modifier = Modifier
            .testTag(testTag)
            .clip(RoundedCornerShape(10.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(10.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        border = BorderStroke(1.dp, accent.copy(alpha = 0.35f)),
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.SemiBold,
            color = accent,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
        )
    }
}

private fun formatCleanNumber(value: Double): String {
    return if (value % 1.0 == 0.0) {
        value.toInt().toString()
    } else {
        String.format(Locale.US, "%.1f", value)
    }
}
