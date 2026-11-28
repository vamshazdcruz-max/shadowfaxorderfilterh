package com.example.ui

import android.Manifest
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Radar
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Radar
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.OrderRadarApplication
import com.example.R
import com.example.service.ServiceConnectionMonitor
import com.example.ui.components.OrderDetailBottomSheet
import com.example.ui.screens.ActivityScreen
import com.example.ui.screens.RadarScreen
import com.example.ui.screens.RulesScreen

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun OrderRadarApp(
    viewModel: OrderRadarViewModel,
    initialOrderId: Long = -1L,
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    var currentTab by rememberSaveable { mutableStateOf(AppTab.RADAR) }
    val snackbarHostState = remember { SnackbarHostState() }

    val postPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { _ ->
        viewModel.refreshPermissions()
    }

    // Refresh NotificationListener & POST_NOTIFICATIONS states whenever user returns from Settings
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                viewModel.refreshPermissions()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    LaunchedEffect(initialOrderId, uiState.allOrders) {
        if (initialOrderId > 0L) {
            viewModel.selectOrderById(initialOrderId)
        }
    }

    LaunchedEffect(uiState.statusBannerMessage) {
        val msg = uiState.statusBannerMessage ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(msg)
        viewModel.clearStatusBanner()
    }

    // BackHandler for non-home tabs so system Back returns to Radar tab before exiting
    BackHandler(enabled = currentTab != AppTab.RADAR) {
        currentTab = AppTab.RADAR
    }

    val openShadowfax: () -> Unit = {
        val app = context.applicationContext as OrderRadarApplication
        val launchIntent = app.orderAlertNotifier.findShadowfaxLaunchIntent(uiState.rules.monitoredPackages)
        if (launchIntent != null) {
            context.startActivity(launchIntent)
        }
    }

    val requestPostNotifications: () -> Unit = {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            postPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        } else {
            viewModel.refreshPermissions()
        }
    }

    val openNotificationAccessSettings: () -> Unit = {
        context.startActivity(ServiceConnectionMonitor.buildNotificationAccessSettingsIntent())
    }

    uiState.selectedOrder?.let { selected ->
        OrderDetailBottomSheet(
            order = selected,
            isShadowfaxInstalled = uiState.isShadowfaxInstalled,
            onOpenShadowfax = openShadowfax,
            onDelete = { viewModel.deleteOrder(selected.id) },
            onDismiss = { viewModel.selectOrder(null) },
        )
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useNavRail = maxWidth >= 600.dp

        Scaffold(
            modifier = Modifier.fillMaxSize(),
            contentWindowInsets = WindowInsets.safeDrawing,
            snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
            topBar = {
                CenterAlignedTopAppBar(
                    title = {
                        Column(horizontalAlignment = androidx.compose.ui.Alignment.CenterHorizontally) {
                            Text(
                                text = stringResource(R.string.app_name),
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold,
                            )
                            Text(
                                text = "Shadowfax Order Filter",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    },
                    colors = TopAppBarDefaults.centerAlignedTopAppBarColors(
                        containerColor = MaterialTheme.colorScheme.background,
                    ),
                )
            },
            bottomBar = {
                if (!useNavRail) {
                    NavigationBar(
                        windowInsets = WindowInsets.navigationBars,
                        containerColor = MaterialTheme.colorScheme.surface,
                    ) {
                        AppTab.entries.forEach { tab ->
                            val selected = currentTab == tab
                            NavigationBarItem(
                                selected = selected,
                                onClick = { currentTab = tab },
                                icon = { TabIcon(tab = tab, selected = selected) },
                                label = { Text(tabLabel(tab)) },
                                modifier = Modifier.testTag("nav_${tab.name.lowercase()}"),
                            )
                        }
                    }
                }
            },
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
            ) {
                if (useNavRail) {
                    NavigationRail(
                        modifier = Modifier.fillMaxHeight(),
                        containerColor = MaterialTheme.colorScheme.surface,
                    ) {
                        AppTab.entries.forEach { tab ->
                            val selected = currentTab == tab
                            NavigationRailItem(
                                selected = selected,
                                onClick = { currentTab = tab },
                                icon = { TabIcon(tab = tab, selected = selected) },
                                label = { Text(tabLabel(tab)) },
                                modifier = Modifier.testTag("rail_${tab.name.lowercase()}"),
                            )
                        }
                    }
                }

                when (currentTab) {
                    AppTab.RADAR -> RadarScreen(
                        uiState = uiState,
                        onToggleMonitoring = viewModel::setMonitoringEnabled,
                        onGrantNotificationAccess = openNotificationAccessSettings,
                        onRequestPostNotifications = requestPostNotifications,
                        onOpenRules = { currentTab = AppTab.RULES },
                        onOpenShadowfax = openShadowfax,
                        onQuickTestAlert = {
                            viewModel.simulateIncomingNotification(
                                title = "Shadowfax Delivery Alert",
                                body = "Earn ₹135 • Total distance 8.2 km (Pickup 2.0 km + Drop 6.2 km)",
                            )
                        },
                        onSelectOrder = viewModel::selectOrder,
                        modifier = Modifier.weight(1f),
                    )

                    AppTab.ACTIVITY -> ActivityScreen(
                        uiState = uiState,
                        onSelectFilter = viewModel::setActivityFilter,
                        onSelectOrder = viewModel::selectOrder,
                        onClearHistory = viewModel::clearAllHistory,
                        modifier = Modifier.weight(1f),
                    )

                    AppTab.RULES -> RulesScreen(
                        uiState = uiState,
                        onMinPayoutChange = viewModel::setMinPayoutInr,
                        onMaxDistanceChange = viewModel::setMaxTotalDistanceKm,
                        onResetDefaults = viewModel::resetRulesToDefaults,
                        onSoundToggle = viewModel::setSoundAlertEnabled,
                        onVibrationToggle = viewModel::setVibrationEnabled,
                        onHeadsUpToggle = viewModel::setHeadsUpPriorityEnabled,
                        onKeywordToggle = viewModel::setMatchShadowfaxKeyword,
                        onAddPackage = viewModel::addMonitoredPackage,
                        onRemovePackage = viewModel::removeMonitoredPackage,
                        onSimulateNotification = viewModel::simulateIncomingNotification,
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }
    }
}

@Composable
private fun TabIcon(tab: AppTab, selected: Boolean) {
    val icon = when (tab) {
        AppTab.RADAR -> if (selected) Icons.Rounded.Radar else Icons.Outlined.Radar
        AppTab.ACTIVITY -> if (selected) Icons.Rounded.History else Icons.Outlined.History
        AppTab.RULES -> if (selected) Icons.Rounded.Tune else Icons.Outlined.Tune
    }
    Icon(
        imageVector = icon,
        contentDescription = tabLabel(tab),
    )
}

@Composable
private fun tabLabel(tab: AppTab): String {
    return when (tab) {
        AppTab.RADAR -> stringResource(R.string.nav_radar)
        AppTab.ACTIVITY -> stringResource(R.string.nav_activity)
        AppTab.RULES -> stringResource(R.string.nav_rules)
    }
}
