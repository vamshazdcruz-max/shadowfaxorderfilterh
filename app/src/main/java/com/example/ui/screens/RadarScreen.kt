package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.NotificationsNone
import androidx.compose.material.icons.rounded.Radar
import androidx.compose.material.icons.rounded.Science
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.db.OrderEventEntity
import com.example.ui.OrderRadarUiState
import com.example.ui.components.OrderOpportunityCard
import com.example.ui.components.RadarTelemetryHeroCard
import com.example.ui.theme.AmberVolt
import com.example.ui.theme.EmeraldSignal

@Composable
fun RadarScreen(
    uiState: OrderRadarUiState,
    onToggleMonitoring: (Boolean) -> Unit,
    onGrantNotificationAccess: () -> Unit,
    onRequestPostNotifications: () -> Unit,
    onOpenRules: () -> Unit,
    onOpenShadowfax: () -> Unit,
    onQuickTestAlert: () -> Unit,
    onSelectOrder: (OrderEventEntity) -> Unit,
    modifier: Modifier = Modifier,
) {
    val needsPermissions = !uiState.isNotificationAccessGranted || !uiState.isPostNotificationsGranted

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        item {
            Column(
                modifier = Modifier.widthIn(max = 680.dp).fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                RadarTelemetryHeroCard(
                    uiState = uiState,
                    onToggleMonitoring = onToggleMonitoring,
                    onRuleChipClick = onOpenRules,
                )

                AnimatedVisibility(visible = needsPermissions) {
                    PermissionOnboardingCard(
                        isNotificationAccessGranted = uiState.isNotificationAccessGranted,
                        isPostNotificationsGranted = uiState.isPostNotificationsGranted,
                        onGrantNotificationAccess = onGrantNotificationAccess,
                        onRequestPostNotifications = onRequestPostNotifications,
                    )
                }

                // Quick shift actions
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    FilledTonalButton(
                        onClick = onQuickTestAlert,
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("quick_test_alert_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Science,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(stringResource(R.string.action_test_alert))
                    }

                    if (uiState.isShadowfaxInstalled) {
                        OutlinedButton(
                            onClick = onOpenShadowfax,
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("quick_open_shadowfax_button"),
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.OpenInNew,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(stringResource(R.string.action_open_shadowfax))
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = stringResource(R.string.matched_opportunities_title),
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onBackground,
                    )
                    Text(
                        text = "${uiState.matchedOrders.size} found",
                        style = MaterialTheme.typography.labelMedium,
                        color = if (uiState.matchedOrders.isNotEmpty()) {
                            EmeraldSignal
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                    )
                }
            }
        }

        if (uiState.matchedOrders.isEmpty()) {
            item {
                EmptyRadarCard(
                    minPayout = uiState.rules.minPayoutInr,
                    maxDistance = uiState.rules.maxTotalDistanceKm,
                    modifier = Modifier.widthIn(max = 680.dp).fillMaxWidth(),
                )
            }
        } else {
            items(
                items = uiState.matchedOrders,
                key = { it.id },
            ) { order ->
                OrderOpportunityCard(
                    order = order,
                    onClick = { onSelectOrder(order) },
                    modifier = Modifier.widthIn(max = 680.dp),
                )
            }
        }

        item { Spacer(modifier = Modifier.height(12.dp)) }
    }
}

@Composable
private fun PermissionOnboardingCard(
    isNotificationAccessGranted: Boolean,
    isPostNotificationsGranted: Boolean,
    onGrantNotificationAccess: () -> Unit,
    onRequestPostNotifications: () -> Unit,
) {
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, AmberVolt.copy(alpha = 0.4f)),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Icon(
                    imageVector = Icons.Rounded.Security,
                    contentDescription = null,
                    tint = AmberVolt,
                    modifier = Modifier.size(20.dp),
                )
                Text(
                    text = stringResource(R.string.permission_card_title),
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                )
            }

            PermissionRowItem(
                icon = Icons.Rounded.NotificationsNone,
                title = stringResource(R.string.permission_listener_title),
                description = stringResource(R.string.permission_listener_desc),
                isGranted = isNotificationAccessGranted,
                actionLabel = stringResource(R.string.permission_listener_action),
                grantedLabel = stringResource(R.string.permission_listener_granted),
                onActionClick = onGrantNotificationAccess,
                testTag = "grant_notification_access_button",
            )

            PermissionRowItem(
                icon = Icons.Rounded.NotificationsActive,
                title = stringResource(R.string.permission_post_title),
                description = stringResource(R.string.permission_post_desc),
                isGranted = isPostNotificationsGranted,
                actionLabel = stringResource(R.string.permission_post_action),
                grantedLabel = stringResource(R.string.permission_post_granted),
                onActionClick = onRequestPostNotifications,
                testTag = "grant_post_notifications_button",
            )
        }
    }
}

@Composable
private fun PermissionRowItem(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    description: String,
    isGranted: Boolean,
    actionLabel: String,
    grantedLabel: String,
    onActionClick: () -> Unit,
    testTag: String,
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Icon(
                imageVector = if (isGranted) Icons.Rounded.CheckCircle else icon,
                contentDescription = null,
                tint = if (isGranted) EmeraldSignal else AmberVolt,
                modifier = Modifier.size(24.dp),
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                    text = description,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            if (isGranted) {
                Text(
                    text = grantedLabel,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = EmeraldSignal,
                )
            } else {
                Button(
                    onClick = onActionClick,
                    modifier = Modifier
                        .height(48.dp)
                        .testTag(testTag),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = AmberVolt,
                        contentColor = MaterialTheme.colorScheme.onPrimary,
                    ),
                    contentPadding = PaddingValues(horizontal = 14.dp),
                ) {
                    Text(actionLabel)
                }
            }
        }
    }
}

@Composable
private fun EmptyRadarCard(
    minPayout: Double,
    maxDistance: Double,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(22.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp, vertical = 36.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Icon(
                imageVector = Icons.Rounded.Radar,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(48.dp),
            )
            Text(
                text = "Scanning for ₹${minPayout.toInt()}+ Orders ≤ ${maxDistance.toInt()} km",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center,
            )
            Text(
                text = stringResource(R.string.empty_radar_subtitle),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
        }
    }
}
