package com.example

import android.app.Application
import com.example.data.db.OrderRadarDatabase
import com.example.data.preferences.FilterPreferencesRepository
import com.example.data.repository.OrderRepository
import com.example.notification.OrderAlertNotifier

class OrderRadarApplication : Application() {

    val database: OrderRadarDatabase by lazy {
        OrderRadarDatabase.getInstance(this)
    }

    val orderRepository: OrderRepository by lazy {
        OrderRepository(database.orderEventDao())
    }

    val filterPreferencesRepository: FilterPreferencesRepository by lazy {
        FilterPreferencesRepository(this)
    }

    val orderAlertNotifier: OrderAlertNotifier by lazy {
        OrderAlertNotifier(this)
    }

    override fun onCreate() {
        super.onCreate()
        orderAlertNotifier.ensureChannelsExist()
    }
}
