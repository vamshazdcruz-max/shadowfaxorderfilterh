package com.example.domain

object OrderFilterEvaluator {

    fun evaluate(parsed: ParsedOrder, rules: FilterRules): FilterEvaluationResult {
        val payout = parsed.payoutInr
        val distance = parsed.totalDistanceKm
        val perKm = if (payout != null && distance != null && distance > 0.0) {
            kotlin.math.round((payout / distance) * 10.0) / 10.0
        } else {
            null
        }

        if (!rules.isMonitoringEnabled) {
            return FilterEvaluationResult(
                isMatch = false,
                reason = FilterReason.MONITORING_PAUSED,
                earningsPerKm = perKm,
            )
        }

        if (payout == null) {
            return FilterEvaluationResult(
                isMatch = false,
                reason = FilterReason.MISSING_PAYOUT,
                earningsPerKm = null,
            )
        }

        if (distance == null) {
            return FilterEvaluationResult(
                isMatch = false,
                reason = FilterReason.MISSING_DISTANCE,
                earningsPerKm = null,
            )
        }

        if (payout < rules.minPayoutInr) {
            return FilterEvaluationResult(
                isMatch = false,
                reason = FilterReason.PAYOUT_TOO_LOW,
                earningsPerKm = perKm,
            )
        }

        if (distance > rules.maxTotalDistanceKm) {
            return FilterEvaluationResult(
                isMatch = false,
                reason = FilterReason.DISTANCE_TOO_HIGH,
                earningsPerKm = perKm,
            )
        }

        return FilterEvaluationResult(
            isMatch = true,
            reason = FilterReason.MATCHED,
            earningsPerKm = perKm,
        )
    }
}
