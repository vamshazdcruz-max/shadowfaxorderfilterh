package com.example.data.db

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "order_events")
data class OrderEventEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val packageName: String,
    val title: String,
    val body: String,
    val payoutInr: Double?,
    val totalDistanceKm: Double?,
    val pickupDistanceKm: Double?,
    val dropDistanceKm: Double?,
    val earningsPerKm: Double?,
    val isMatch: Boolean,
    val filterReason: String,
    val isSimulatedTest: Boolean = false,
    val receivedAtMillis: Long,
    val notificationKey: String,
)
