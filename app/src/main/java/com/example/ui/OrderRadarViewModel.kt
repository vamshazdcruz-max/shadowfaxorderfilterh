package com.example.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.OrderRadarApplication
import com.example.data.db.OrderEventEntity
import com.example.domain.FilterRules
import com.example.domain.OrderFilterEvaluator
import com.example.domain.OrderNotificationParser
import com.example.service.ServiceConnectionMonitor
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

enum class ActivityFilter {
    ALL,
    MATCHED,
    FILTERED_OUT,
}

enum class AppTab {
    RADAR,
    ACTIVITY,
    RULES,
}

data class OrderStats(
    val totalScanned: Int = 0,
    val totalMatched: Int = 0,
    val totalFilteredOut: Int = 0,
    val avgMatchedPayout: Double? = null,
) {
    val matchRatePercent: Int
        get() = if (totalScanned == 0) 0 else ((totalMatched * 100.0) / totalScanned).toInt()
}

data class OrderRadarUiState(
    val rules: FilterRules = FilterRules(),
    val matchedOrders: List<OrderEventEntity> = emptyList(),
    val allOrders: List<OrderEventEntity> = emptyList(),
    val stats: OrderStats = OrderStats(),
    val activityFilter: ActivityFilter = ActivityFilter.ALL,
    val isNotificationAccessGranted: Boolean = false,
    val isListenerBound: Boolean = false,
    val isPostNotificationsGranted: Boolean = false,
    val isShadowfaxInstalled: Boolean = false,
    val selectedOrder: OrderEventEntity? = null,
    val statusBannerMessage: String? = null,
) {
    val isFullyArmed: Boolean
        get() = rules.isMonitoringEnabled && isNotificationAccessGranted && isPostNotificationsGranted

    val filteredActivityOrders: List<OrderEventEntity>
        get() = when (activityFilter) {
            ActivityFilter.ALL -> allOrders
            ActivityFilter.MATCHED -> allOrders.filter { it.isMatch }
            ActivityFilter.FILTERED_OUT -> allOrders.filter { !it.isMatch }
        }
}

class OrderRadarViewModel(application: Application) : AndroidViewModel(application) {

    private val app = application as OrderRadarApplication
    private val orderRepository = app.orderRepository
    private val prefsRepository = app.filterPreferencesRepository
    private val alertNotifier = app.orderAlertNotifier

    private val activityFilterFlow = MutableStateFlow(ActivityFilter.ALL)
    private val selectedOrderFlow = MutableStateFlow<OrderEventEntity?>(null)
    private val statusMessageFlow = MutableStateFlow<String?>(null)
    private val permissionsStateFlow = MutableStateFlow(readPermissionsSnapshot())

    val uiState: StateFlow<OrderRadarUiState> = combine(
        prefsRepository.filterRules,
        orderRepository.allOrders,
        ServiceConnectionMonitor.isListenerConnected,
        permissionsStateFlow,
        combine(activityFilterFlow, selectedOrderFlow, statusMessageFlow) { f, sel, msg ->
            Triple(f, sel, msg)
        },
    ) { rules, allOrders, isBound, permissions, uiMisc ->
        val (activityFilter, selectedOrder, bannerMessage) = uiMisc
        val matched = allOrders.filter { it.isMatch }
        val avgPayout = matched.mapNotNull { it.payoutInr }.takeIf { it.isNotEmpty() }?.average()
        val stats = OrderStats(
            totalScanned = allOrders.size,
            totalMatched = matched.size,
            totalFilteredOut = allOrders.size - matched.size,
            avgMatchedPayout = avgPayout,
        )

        OrderRadarUiState(
            rules = rules,
            matchedOrders = matched,
            allOrders = allOrders,
            stats = stats,
            activityFilter = activityFilter,
            isNotificationAccessGranted = permissions.notificationAccessGranted,
            isListenerBound = isBound,
            isPostNotificationsGranted = permissions.postNotificationsGranted,
            isShadowfaxInstalled = permissions.shadowfaxInstalled,
            selectedOrder = selectedOrder,
            statusBannerMessage = bannerMessage,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = OrderRadarUiState(),
    )

    private data class PermissionsSnapshot(
        val notificationAccessGranted: Boolean,
        val postNotificationsGranted: Boolean,
        val shadowfaxInstalled: Boolean,
    )

    private fun readPermissionsSnapshot(): PermissionsSnapshot {
        val accessGranted = ServiceConnectionMonitor.isNotificationAccessGranted(app)
        val postGranted = alertNotifier.hasPostNotificationPermission()
        val shadowfaxInstalled = alertNotifier.findShadowfaxLaunchIntent(
            FilterRules.DEFAULT_SHADOWFAX_PACKAGES,
        ) != null
        return PermissionsSnapshot(
            notificationAccessGranted = accessGranted,
            postNotificationsGranted = postGranted,
            shadowfaxInstalled = shadowfaxInstalled,
        )
    }

    fun refreshPermissions() {
        permissionsStateFlow.value = readPermissionsSnapshot()
    }

    fun setMonitoringEnabled(enabled: Boolean) {
        viewModelScope.launch {
            prefsRepository.setMonitoringEnabled(enabled)
        }
    }

    fun setMinPayoutInr(value: Double) {
        viewModelScope.launch {
            prefsRepository.setMinPayoutInr(value)
        }
    }

    fun setMaxTotalDistanceKm(value: Double) {
        viewModelScope.launch {
            prefsRepository.setMaxTotalDistanceKm(value)
        }
    }

    fun setSoundAlertEnabled(enabled: Boolean) {
        viewModelScope.launch {
            prefsRepository.setSoundAlertEnabled(enabled)
        }
    }

    fun setVibrationEnabled(enabled: Boolean) {
        viewModelScope.launch {
            prefsRepository.setVibrationEnabled(enabled)
        }
    }

    fun setHeadsUpPriorityEnabled(enabled: Boolean) {
        viewModelScope.launch {
            prefsRepository.setHeadsUpPriorityEnabled(enabled)
        }
    }

    fun setMatchShadowfaxKeyword(enabled: Boolean) {
        viewModelScope.launch {
            prefsRepository.setMatchShadowfaxKeyword(enabled)
        }
    }

    fun addMonitoredPackage(pkg: String) {
        viewModelScope.launch {
            prefsRepository.addMonitoredPackage(pkg)
        }
    }

    fun removeMonitoredPackage(pkg: String) {
        viewModelScope.launch {
            prefsRepository.removeMonitoredPackage(pkg)
        }
    }

    fun resetRulesToDefaults() {
        viewModelScope.launch {
            prefsRepository.resetToDefaults()
            statusMessageFlow.value = "Filter reset to ₹100+ and ≤12 km"
        }
    }

    fun setActivityFilter(filter: ActivityFilter) {
        activityFilterFlow.value = filter
    }

    fun selectOrder(order: OrderEventEntity?) {
        selectedOrderFlow.value = order
    }

    fun selectOrderById(orderId: Long) {
        if (orderId <= 0L) return
        val match = uiState.value.allOrders.firstOrNull { it.id == orderId }
        if (match != null) {
            selectedOrderFlow.value = match
        }
    }

    fun deleteOrder(id: Long) {
        viewModelScope.launch {
            orderRepository.deleteOrder(id)
            if (selectedOrderFlow.value?.id == id) {
                selectedOrderFlow.value = null
            }
        }
    }

    fun clearAllHistory() {
        viewModelScope.launch {
            orderRepository.clearAll()
            selectedOrderFlow.value = null
            statusMessageFlow.value = "Intercepted order log cleared"
        }
    }

    fun clearStatusBanner() {
        statusMessageFlow.value = null
    }

    fun simulateIncomingNotification(title: String, body: String) {
        viewModelScope.launch {
            val rules = prefsRepository.getCurrentRules()
            val parsed = OrderNotificationParser.parse(title = title, body = body)
            val evaluation = OrderFilterEvaluator.evaluate(parsed, rules)
            val now = System.currentTimeMillis()
            val entity = OrderEventEntity(
                packageName = "in.shadowfax.gandalf",
                title = title.ifBlank { "Shadowfax Test Order" },
                body = body,
                payoutInr = parsed.payoutInr,
                totalDistanceKm = parsed.totalDistanceKm,
                pickupDistanceKm = parsed.pickupDistanceKm,
                dropDistanceKm = parsed.dropDistanceKm,
                earningsPerKm = evaluation.earningsPerKm,
                isMatch = evaluation.isMatch,
                filterReason = evaluation.reason.name,
                isSimulatedTest = true,
                receivedAtMillis = now,
                notificationKey = "test:$now",
            )
            val insertedId = orderRepository.recordOrder(entity)
            if (evaluation.isMatch && parsed.payoutInr != null && parsed.totalDistanceKm != null) {
                val posted = alertNotifier.notifyMatchingOrder(
                    orderId = insertedId,
                    payoutInr = parsed.payoutInr,
                    totalDistanceKm = parsed.totalDistanceKm,
                    earningsPerKm = evaluation.earningsPerKm,
                    sourceTitle = entity.title,
                    sourceBody = entity.body,
                    rules = rules,
                    isTestAlert = true,
                )
                statusMessageFlow.value = if (posted) {
                    "Match! Push notification sent for ₹${parsed.payoutInr.toInt()} • ${parsed.totalDistanceKm} km"
                } else {
                    "Matched ₹${parsed.payoutInr.toInt()} • ${parsed.totalDistanceKm} km, but Push Alerts permission is off"
                }
            } else {
                statusMessageFlow.value = "Filtered out (${evaluation.reason.label})"
            }
        }
    }
}
