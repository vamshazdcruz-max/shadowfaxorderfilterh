package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CurrencyRupee
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.Route
import androidx.compose.material.icons.rounded.Science
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.InputChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.OrderRadarUiState
import com.example.ui.theme.EmeraldSignal
import java.util.Locale
import kotlin.math.roundToInt

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun RulesScreen(
    uiState: OrderRadarUiState,
    onMinPayoutChange: (Double) -> Unit,
    onMaxDistanceChange: (Double) -> Unit,
    onResetDefaults: () -> Unit,
    onSoundToggle: (Boolean) -> Unit,
    onVibrationToggle: (Boolean) -> Unit,
    onHeadsUpToggle: (Boolean) -> Unit,
    onKeywordToggle: (Boolean) -> Unit,
    onAddPackage: (String) -> Unit,
    onRemovePackage: (String) -> Unit,
    onSimulateNotification: (String, String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val rules = uiState.rules
    var newPackageInput by remember { mutableStateOf("") }
    var testTitleInput by remember { mutableStateOf("Shadowfax Order Alert") }
    var testBodyInput by remember { mutableStateOf("Earn ₹135 • Total distance 8.4 km (Pickup 2.1 km + Drop 6.3 km)") }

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
                // Payout & Distance Thresholds Card
                SectionCard(
                    title = "Order Filter Criteria",
                    subtitle = "Orders must satisfy BOTH thresholds to trigger a push alert.",
                ) {
                    // Minimum Payout
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.CurrencyRupee,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(18.dp),
                            )
                            Text(
                                text = stringResource(R.string.label_min_payout),
                                style = MaterialTheme.typography.titleSmall,
                            )
                        }
                        Text(
                            text = "₹${rules.minPayoutInr.toInt()}+",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary,
                        )
                    }

                    Slider(
                        value = rules.minPayoutInr.toFloat().coerceIn(50f, 300f),
                        onValueChange = { raw ->
                            val snapped = ((raw / 5f).roundToInt() * 5).toDouble()
                            onMinPayoutChange(snapped)
                        },
                        valueRange = 50f..300f,
                        modifier = Modifier.testTag("slider_min_payout"),
                    )

                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        listOf(80.0, 100.0, 120.0, 150.0, 200.0).forEach { preset ->
                            FilterChip(
                                selected = rules.minPayoutInr.toInt() == preset.toInt(),
                                onClick = { onMinPayoutChange(preset) },
                                label = { Text("₹${preset.toInt()}") },
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    // Max Distance
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Route,
                                contentDescription = null,
                                tint = EmeraldSignal,
                                modifier = Modifier.size(18.dp),
                            )
                            Text(
                                text = stringResource(R.string.label_max_distance),
                                style = MaterialTheme.typography.titleSmall,
                            )
                        }
                        Text(
                            text = "≤ ${String.format(Locale.US, "%.1f", rules.maxTotalDistanceKm)} km",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = EmeraldSignal,
                        )
                    }

                    Slider(
                        value = rules.maxTotalDistanceKm.toFloat().coerceIn(2f, 25f),
                        onValueChange = { raw ->
                            val snapped = ((raw * 2f).roundToInt() / 2.0)
                            onMaxDistanceChange(snapped)
                        },
                        valueRange = 2f..25f,
                        colors = SliderDefaults.colors(
                            thumbColor = EmeraldSignal,
                            activeTrackColor = EmeraldSignal,
                        ),
                        modifier = Modifier.testTag("slider_max_distance"),
                    )

                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        listOf(6.0, 8.0, 10.0, 12.0, 15.0).forEach { preset ->
                            FilterChip(
                                selected = rules.maxTotalDistanceKm == preset,
                                onClick = { onMaxDistanceChange(preset) },
                                label = { Text("${preset.toInt()} km") },
                            )
                        }
                    }

                    OutlinedButton(
                        onClick = onResetDefaults,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("reset_defaults_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.RestartAlt,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(stringResource(R.string.action_reset_defaults))
                    }
                }

                // Push Alert Preferences Card
                SectionCard(
                    title = stringResource(R.string.label_alert_preferences),
                    subtitle = "Configure how OrderRadar alerts you on matching orders.",
                ) {
                    RuleToggleRow(
                        title = "Heads-Up Priority Banner",
                        subtitle = "Pop matching orders on top of the screen immediately",
                        checked = rules.headsUpPriorityEnabled,
                        onCheckedChange = onHeadsUpToggle,
                        testTag = "toggle_heads_up",
                    )
                    RuleToggleRow(
                        title = "Alert Sound",
                        subtitle = "Play notification tone for matching orders",
                        checked = rules.soundAlertEnabled,
                        onCheckedChange = onSoundToggle,
                        testTag = "toggle_sound",
                    )
                    RuleToggleRow(
                        title = "Strong Vibration",
                        subtitle = "Double-pulse vibration while riding",
                        checked = rules.vibrationEnabled,
                        onCheckedChange = onVibrationToggle,
                        testTag = "toggle_vibration",
                    )
                }

                // Monitored Packages Card
                SectionCard(
                    title = stringResource(R.string.label_monitored_packages),
                    subtitle = "NotificationListener listens only to these delivery partner apps.",
                ) {
                    RuleToggleRow(
                        title = "Auto-Match '*shadowfax*' Packages",
                        subtitle = "Matches any app package containing 'shadowfax'",
                        checked = rules.matchShadowfaxKeyword,
                        onCheckedChange = onKeywordToggle,
                        testTag = "toggle_shadowfax_keyword",
                    )

                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        rules.monitoredPackages.forEach { pkg ->
                            InputChip(
                                selected = true,
                                onClick = {},
                                label = {
                                    Text(
                                        text = pkg,
                                        style = MaterialTheme.typography.labelSmall,
                                    )
                                },
                                trailingIcon = {
                                    IconButton(
                                        onClick = { onRemovePackage(pkg) },
                                        modifier = Modifier.size(20.dp),
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Close,
                                            contentDescription = "Remove $pkg",
                                            modifier = Modifier.size(14.dp),
                                        )
                                    }
                                },
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        OutlinedTextField(
                            value = newPackageInput,
                            onValueChange = { newPackageInput = it },
                            label = { Text("Add package ID") },
                            placeholder = { Text("in.shadowfax.gandalf") },
                            singleLine = true,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("input_add_package"),
                        )
                        IconButton(
                            onClick = {
                                if (newPackageInput.isNotBlank()) {
                                    onAddPackage(newPackageInput)
                                    newPackageInput = ""
                                }
                            },
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("button_add_package"),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Add,
                                contentDescription = "Add package",
                            )
                        }
                    }
                }

                // Parser & Notification Diagnostics Card
                SectionCard(
                    title = stringResource(R.string.label_parser_tester),
                    subtitle = "Test the live regex parser, filter rule, and push notification sound without waiting for a shift.",
                ) {
                    OutlinedTextField(
                        value = testTitleInput,
                        onValueChange = { testTitleInput = it },
                        label = { Text("Notification Title") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("input_test_title"),
                    )
                    OutlinedTextField(
                        value = testBodyInput,
                        onValueChange = { testBodyInput = it },
                        label = { Text("Notification Body") },
                        minLines = 2,
                        maxLines = 3,
                        modifier = Modifier.fillMaxWidth().testTag("input_test_body"),
                    )

                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        FilterChip(
                            selected = false,
                            onClick = {
                                testTitleInput = "New Shadowfax Order"
                                testBodyInput = "Earn ₹145 • Total 9.2 km (Pickup 2.2 km, Drop 7.0 km)"
                            },
                            label = { Text("Match (₹145 / 9.2km)") },
                        )
                        FilterChip(
                            selected = false,
                            onClick = {
                                testTitleInput = "Shadowfax Delivery"
                                testBodyInput = "Payout ₹85 • 5.4 km"
                            },
                            label = { Text("Low Pay (₹85)") },
                        )
                        FilterChip(
                            selected = false,
                            onClick = {
                                testTitleInput = "Shadowfax Long Trip"
                                testBodyInput = "Payout ₹180 • Total 14.6 km"
                            },
                            label = { Text("Too Far (14.6km)") },
                        )
                    }

                    Button(
                        onClick = { onSimulateNotification(testTitleInput, testBodyInput) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("button_simulate_order"),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.NotificationsActive,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(stringResource(R.string.action_simulate_order))
                    }
                }
            }
        }

        item { Spacer(modifier = Modifier.height(12.dp)) }
    }
}

@Composable
private fun SectionCard(
    title: String,
    subtitle: String,
    content: @Composable () -> Unit,
) {
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            content()
        }
    }
}

@Composable
private fun RuleToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    testTag: String,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Column(
            modifier = Modifier.weight(1f).padding(end = 12.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            modifier = Modifier
                .testTag(testTag)
                .minimumInteractiveComponentSize(),
        )
    }
}
