package com.example.notification

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.media.AudioAttributes
import android.media.RingtoneManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.R
import com.example.domain.FilterRules
import java.util.Locale

class OrderAlertNotifier(private val context: Context) {

    fun ensureChannelsExist() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

        val soundUri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
        val audioAttributes = AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_NOTIFICATION_EVENT)
            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
            .build()

        val urgentChannel = NotificationChannel(
            CHANNEL_URGENT_MATCH,
            "Matching Delivery Opportunities",
            NotificationManager.IMPORTANCE_HIGH,
        ).apply {
            description = "Immediate push alerts when Shadowfax orders match your payout and distance rules."
            enableLights(true)
            enableVibration(true)
            vibrationPattern = VIBRATION_PATTERN
            setSound(soundUri, audioAttributes)
            lockscreenVisibility = android.app.Notification.VISIBILITY_PUBLIC
        }

        val silentHighChannel = NotificationChannel(
            CHANNEL_SILENT_MATCH,
            "Silent Delivery Opportunities",
            NotificationManager.IMPORTANCE_HIGH,
        ).apply {
            description = "Heads-up alerts without sound when audio alerts are muted in Rules."
            enableLights(true)
            enableVibration(false)
            setSound(null, null)
            lockscreenVisibility = android.app.Notification.VISIBILITY_PUBLIC
        }

        val lowPriorityChannel = NotificationChannel(
            CHANNEL_LOW_PRIORITY_MATCH,
            "Standard Delivery Opportunities",
            NotificationManager.IMPORTANCE_DEFAULT,
        ).apply {
            description = "Notifications when heads-up banners are disabled in Rules."
            enableVibration(true)
            vibrationPattern = VIBRATION_PATTERN
        }

        manager.createNotificationChannels(
            listOf(urgentChannel, silentHighChannel, lowPriorityChannel),
        )
    }

    fun hasPostNotificationPermission(): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS,
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
    }

    fun notifyMatchingOrder(
        orderId: Long,
        payoutInr: Double,
        totalDistanceKm: Double,
        earningsPerKm: Double?,
        sourceTitle: String,
        sourceBody: String,
        rules: FilterRules,
        isTestAlert: Boolean = false,
    ): Boolean {
        ensureChannelsExist()
        if (!hasPostNotificationPermission()) return false

        val channelId = when {
            !rules.headsUpPriorityEnabled -> CHANNEL_LOW_PRIORITY_MATCH
            rules.soundAlertEnabled -> CHANNEL_URGENT_MATCH
            else -> CHANNEL_SILENT_MATCH
        }

        val payoutText = formatCurrency(payoutInr)
        val distanceText = formatDistance(totalDistanceKm)
        val perKmText = earningsPerKm?.let { " • ₹${String.format(Locale.US, "%.1f", it)}/km" } ?: ""
        val prefix = if (isTestAlert) "[Test] " else ""

        val notificationTitle = "${prefix}Order Match: $payoutText • $distanceText km"
        val notificationSummary = "₹${payoutInr.toInt()}+ & ≤${rules.maxTotalDistanceKm.toInt()} km$perKmText"
        val detailBody = buildString {
            append(notificationSummary)
            if (sourceTitle.isNotBlank()) {
                append("\n")
                append(sourceTitle.trim())
            }
            if (sourceBody.isNotBlank()) {
                append("\n")
                append(sourceBody.trim())
            }
        }

        val openAppIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(EXTRA_ORDER_ID, orderId)
        }
        val contentPendingIntent = PendingIntent.getActivity(
            context,
            orderId.toInt().coerceAtLeast(1),
            openAppIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        val builder = NotificationCompat.Builder(context, channelId)
            .setSmallIcon(R.drawable.ic_radar_stat)
            .setContentTitle(notificationTitle)
            .setContentText(notificationSummary)
            .setStyle(NotificationCompat.BigTextStyle().bigText(detailBody))
            .setPriority(
                if (rules.headsUpPriorityEnabled) {
                    NotificationCompat.PRIORITY_HIGH
                } else {
                    NotificationCompat.PRIORITY_DEFAULT
                },
            )
            .setCategory(NotificationCompat.CATEGORY_RECOMMENDATION)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setAutoCancel(true)
            .setContentIntent(contentPendingIntent)

        if (!rules.soundAlertEnabled) {
            builder.setSilent(true)
        }
        if (rules.vibrationEnabled && rules.soundAlertEnabled) {
            builder.setVibrate(VIBRATION_PATTERN)
        }

        findShadowfaxLaunchIntent(rules.monitoredPackages)?.let { shadowfaxIntent ->
            val launchPendingIntent = PendingIntent.getActivity(
                context,
                REQUEST_CODE_OPEN_SHADOWFAX,
                shadowfaxIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            )
            builder.addAction(
                0,
                context.getString(R.string.action_open_shadowfax),
                launchPendingIntent,
            )
        }

        val notificationId = (System.currentTimeMillis() % Int.MAX_VALUE).toInt().coerceAtLeast(1001)
        return try {
            NotificationManagerCompat.from(context).notify(notificationId, builder.build())
            true
        } catch (_: SecurityException) {
            false
        }
    }

    fun findShadowfaxLaunchIntent(packages: List<String>): Intent? {
        val pm = context.packageManager
        for (pkg in packages) {
            val intent = pm.getLaunchIntentForPackage(pkg)
            if (intent != null) {
                intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                return intent
            }
        }
        return null
    }

    private fun formatCurrency(amount: Double): String {
        return if (amount % 1.0 == 0.0) {
            "₹${amount.toInt()}"
        } else {
            "₹${String.format(Locale.US, "%.2f", amount)}"
        }
    }

    private fun formatDistance(km: Double): String {
        return if (km % 1.0 == 0.0) {
            km.toInt().toString()
        } else {
            String.format(Locale.US, "%.1f", km)
        }
    }

    companion object {
        const val CHANNEL_URGENT_MATCH = "order_matches_high_v1"
        const val CHANNEL_SILENT_MATCH = "order_matches_silent_v1"
        const val CHANNEL_LOW_PRIORITY_MATCH = "order_matches_standard_v1"
        const val EXTRA_ORDER_ID = "extra_order_id"
        private const val REQUEST_CODE_OPEN_SHADOWFAX = 9001
        private val VIBRATION_PATTERN = longArrayOf(0L, 260L, 120L, 360L)
    }
}
