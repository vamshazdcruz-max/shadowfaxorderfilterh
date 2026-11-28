package com.example.service

import android.app.Notification
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import com.example.OrderRadarApplication
import com.example.data.db.OrderEventEntity
import com.example.domain.OrderFilterEvaluator
import com.example.domain.OrderNotificationParser
import com.example.domain.PackageMatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch

class ShadowfaxNotificationListenerService : NotificationListenerService() {

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onListenerConnected() {
        super.onListenerConnected()
        ServiceConnectionMonitor.setConnected(true)
    }

    override fun onListenerDisconnected() {
        ServiceConnectionMonitor.setConnected(false)
        super.onListenerDisconnected()
    }

    override fun onDestroy() {
        ServiceConnectionMonitor.setConnected(false)
        serviceScope.cancel()
        super.onDestroy()
    }

    override fun onNotificationPosted(sbn: StatusBarNotification?) {
        val notification = sbn ?: return
        if (notification.packageName == packageName) return

        val app = applicationContext as? OrderRadarApplication ?: return
        val androidNotification = notification.notification ?: return
        val extras = androidNotification.extras

        val title = extras?.getCharSequence(Notification.EXTRA_TITLE)?.toString().orEmpty()
        val text = extras?.getCharSequence(Notification.EXTRA_TEXT)?.toString().orEmpty()
        val bigText = extras?.getCharSequence(Notification.EXTRA_BIG_TEXT)?.toString().orEmpty()
        val subText = extras?.getCharSequence(Notification.EXTRA_SUB_TEXT)?.toString().orEmpty()
        val infoText = extras?.getCharSequence(Notification.EXTRA_INFO_TEXT)?.toString().orEmpty()
        val textLines = extras?.getCharSequenceArray(Notification.EXTRA_TEXT_LINES)
            ?.mapNotNull { it?.toString()?.takeIf(String::isNotBlank) }
            .orEmpty()

        val bodyParts = listOf(bigText.ifBlank { text }, subText, infoText)
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .distinct()
        val body = bodyParts.joinToString("\n")

        if (title.isBlank() && body.isBlank() && textLines.isEmpty()) return

        val isOngoing = (androidNotification.flags and Notification.FLAG_ONGOING_EVENT) != 0
        val notifKey = notification.key ?: "${notification.packageName}:${notification.id}"
        val postedTime = notification.postTime.takeIf { it > 0L } ?: System.currentTimeMillis()

        serviceScope.launch {
            val rules = app.filterPreferencesRepository.getCurrentRules()
            if (!PackageMatcher.isMonitoredPackage(notification.packageName, rules)) {
                return@launch
            }

            val parsed = OrderNotificationParser.parse(
                title = title,
                body = body,
                lines = textLines,
            )

            // Ignore persistent "Searching for orders / You are online" status notifications
            // that contain neither payout nor distance data.
            if (isOngoing && parsed.payoutInr == null && parsed.totalDistanceKm == null) {
                return@launch
            }

            if (app.orderRepository.isRecentDuplicate(
                    notificationKey = notifKey,
                    title = title,
                    body = body,
                )
            ) {
                return@launch
            }

            val evaluation = OrderFilterEvaluator.evaluate(parsed, rules)
            val entity = OrderEventEntity(
                packageName = notification.packageName,
                title = title.ifBlank { "Shadowfax Notification" },
                body = body.ifBlank { textLines.joinToString("\n") },
                payoutInr = parsed.payoutInr,
                totalDistanceKm = parsed.totalDistanceKm,
                pickupDistanceKm = parsed.pickupDistanceKm,
                dropDistanceKm = parsed.dropDistanceKm,
                earningsPerKm = evaluation.earningsPerKm,
                isMatch = evaluation.isMatch,
                filterReason = evaluation.reason.name,
                isSimulatedTest = false,
                receivedAtMillis = postedTime,
                notificationKey = notifKey,
            )

            val insertedId = app.orderRepository.recordOrder(entity)

            if (evaluation.isMatch && parsed.payoutInr != null && parsed.totalDistanceKm != null) {
                app.orderAlertNotifier.notifyMatchingOrder(
                    orderId = insertedId,
                    payoutInr = parsed.payoutInr,
                    totalDistanceKm = parsed.totalDistanceKm,
                    earningsPerKm = evaluation.earningsPerKm,
                    sourceTitle = entity.title,
                    sourceBody = entity.body,
                    rules = rules,
                    isTestAlert = false,
                )
            }
        }
    }
}
