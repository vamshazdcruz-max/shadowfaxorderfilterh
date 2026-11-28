package com.example.data.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface OrderEventDao {

    @Query("SELECT * FROM order_events ORDER BY receivedAtMillis DESC, id DESC")
    fun observeAllOrders(): Flow<List<OrderEventEntity>>

    @Query("SELECT * FROM order_events WHERE isMatch = 1 ORDER BY receivedAtMillis DESC, id DESC")
    fun observeMatchedOrders(): Flow<List<OrderEventEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertOrder(event: OrderEventEntity): Long

    @Query("DELETE FROM order_events WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM order_events")
    suspend fun clearAll()

    @Query(
        """
        SELECT * FROM order_events
        WHERE notificationKey = :notificationKey
          AND title = :title
          AND body = :body
          AND receivedAtMillis >= :sinceMillis
        ORDER BY receivedAtMillis DESC
        LIMIT 1
        """
    )
    suspend fun findRecentDuplicate(
        notificationKey: String,
        title: String,
        body: String,
        sinceMillis: Long,
    ): OrderEventEntity?
}
