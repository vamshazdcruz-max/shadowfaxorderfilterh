package com.example.data.repository

import com.example.data.db.OrderEventDao
import com.example.data.db.OrderEventEntity
import kotlinx.coroutines.flow.Flow

class OrderRepository(private val dao: OrderEventDao) {

    val allOrders: Flow<List<OrderEventEntity>> = dao.observeAllOrders()
    val matchedOrders: Flow<List<OrderEventEntity>> = dao.observeMatchedOrders()

    suspend fun recordOrder(event: OrderEventEntity): Long {
        return dao.insertOrder(event)
    }

    suspend fun isRecentDuplicate(
        notificationKey: String,
        title: String,
        body: String,
        windowMillis: Long = 15_000L,
        nowMillis: Long = System.currentTimeMillis(),
    ): Boolean {
        return dao.findRecentDuplicate(
            notificationKey = notificationKey,
            title = title,
            body = body,
            sinceMillis = nowMillis - windowMillis,
        ) != null
    }

    suspend fun deleteOrder(id: Long) {
        dao.deleteById(id)
    }

    suspend fun clearAll() {
        dao.clearAll()
    }
}
