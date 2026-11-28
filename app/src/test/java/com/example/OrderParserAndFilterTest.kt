package com.example

import com.example.domain.FilterReason
import com.example.domain.FilterRules
import com.example.domain.OrderFilterEvaluator
import com.example.domain.OrderNotificationParser
import com.example.domain.PackageMatcher
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class OrderParserAndFilterTest {

    private val defaultRules = FilterRules() // >= ₹100, <= 12 km

    @Test
    fun `exact boundary 100 rupees and 12 km matches`() {
        val parsed = OrderNotificationParser.parse(
            title = "Shadowfax Order",
            body = "Payout ₹100 • Total 12.0 km",
        )
        val result = OrderFilterEvaluator.evaluate(parsed, defaultRules)

        assertEquals(100.0, parsed.payoutInr!!, 0.01)
        assertEquals(12.0, parsed.totalDistanceKm!!, 0.01)
        assertTrue(result.isMatch)
        assertEquals(FilterReason.MATCHED, result.reason)
    }

    @Test
    fun `payout below 100 rupees is rejected`() {
        val parsed = OrderNotificationParser.parse(
            title = "New Delivery",
            body = "Earn ₹95 for 4.5 km",
        )
        val result = OrderFilterEvaluator.evaluate(parsed, defaultRules)

        assertFalse(result.isMatch)
        assertEquals(FilterReason.PAYOUT_TOO_LOW, result.reason)
    }

    @Test
    fun `total distance above 12 km is rejected`() {
        val parsed = OrderNotificationParser.parse(
            title = "Shadowfax Long Trip",
            body = "Payout Rs. 150 • Total 12.3 km",
        )
        val result = OrderFilterEvaluator.evaluate(parsed, defaultRules)

        assertFalse(result.isMatch)
        assertEquals(FilterReason.DISTANCE_TOO_HIGH, result.reason)
    }

    @Test
    fun `sums pickup and drop legs and ignores COD order value`() {
        val parsed = OrderNotificationParser.parse(
            title = "Shadowfax Order #SFX204",
            body = "Order Value ₹480 (COD) • Payout ₹115 • Pickup 2.2 km + Drop 7.3 km",
        )
        val result = OrderFilterEvaluator.evaluate(parsed, defaultRules)

        assertEquals(115.0, parsed.payoutInr!!, 0.01)
        assertEquals(9.5, parsed.totalDistanceKm!!, 0.01)
        assertEquals(2.2, parsed.pickupDistanceKm!!, 0.01)
        assertEquals(7.3, parsed.dropDistanceKm!!, 0.01)
        assertTrue(result.isMatch)
    }

    @Test
    fun `rejects when pickup plus drop legs exceed 12 km`() {
        val parsed = OrderNotificationParser.parse(
            title = "Shadowfax Order",
            body = "Payout ₹140 | Pickup 4.5 km, Drop 8.2 km",
        )
        val result = OrderFilterEvaluator.evaluate(parsed, defaultRules)

        assertEquals(12.7, parsed.totalDistanceKm!!, 0.01)
        assertFalse(result.isMatch)
        assertEquals(FilterReason.DISTANCE_TOO_HIGH, result.reason)
    }

    @Test
    fun `parses meters when km absent`() {
        val parsed = OrderNotificationParser.parse(
            title = "Express Order",
            body = "Earn 105 INR • 650 m",
        )
        val result = OrderFilterEvaluator.evaluate(parsed, defaultRules)

        assertEquals(105.0, parsed.payoutInr!!, 0.01)
        assertEquals(0.65, parsed.totalDistanceKm!!, 0.01)
        assertTrue(result.isMatch)
    }

    @Test
    fun `package matcher identifies shadowfax packages and ignores unrelated apps`() {
        assertTrue(PackageMatcher.isMonitoredPackage("in.shadowfax.gandalf", defaultRules))
        assertTrue(PackageMatcher.isMonitoredPackage("com.shadowfax.delivery.test", defaultRules))
        assertFalse(PackageMatcher.isMonitoredPackage("com.whatsapp", defaultRules))
    }
}
