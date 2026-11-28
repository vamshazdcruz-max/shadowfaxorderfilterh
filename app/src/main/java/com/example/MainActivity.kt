package com.example

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.setValue
import com.example.notification.OrderAlertNotifier
import com.example.ui.OrderRadarApp
import com.example.ui.OrderRadarViewModel
import com.example.ui.theme.OrderRadarTheme

class MainActivity : ComponentActivity() {

    private val viewModel: OrderRadarViewModel by viewModels()
    private var initialOrderId by mutableLongStateOf(-1L)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        initialOrderId = intent?.getLongExtra(OrderAlertNotifier.EXTRA_ORDER_ID, -1L) ?: -1L

        setContent {
            OrderRadarTheme {
                OrderRadarApp(
                    viewModel = viewModel,
                    initialOrderId = initialOrderId,
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        val orderId = intent.getLongExtra(OrderAlertNotifier.EXTRA_ORDER_ID, -1L)
        if (orderId > 0L) {
            initialOrderId = orderId
        }
    }
}
