package com.example.domain

enum class FilterReason(val label: String) {
    MATCHED("Matched"),
    PAYOUT_TOO_LOW("Below Min Payout"),
    DISTANCE_TOO_HIGH("Exceeds Max Distance"),
    MISSING_PAYOUT("No Payout Found"),
    MISSING_DISTANCE("No Distance Found"),
    MONITORING_PAUSED("Monitoring Paused"),
}

data class FilterRules(
    val minPayoutInr: Double = DEFAULT_MIN_PAYOUT_INR,
    val maxTotalDistanceKm: Double = DEFAULT_MAX_DISTANCE_KM,
    val isMonitoringEnabled: Boolean = true,
    val monitoredPackages: List<String> = DEFAULT_SHADOWFAX_PACKAGES,
    val matchShadowfaxKeyword: Boolean = true,
    val soundAlertEnabled: Boolean = true,
    val vibrationEnabled: Boolean = true,
    val headsUpPriorityEnabled: Boolean = true,
) {
    companion object {
        const val DEFAULT_MIN_PAYOUT_INR = 100.0
        const val DEFAULT_MAX_DISTANCE_KM = 12.0
        val DEFAULT_SHADOWFAX_PACKAGES = listOf(
            "in.shadowfax.gandalf",
            "in.shadowfax.rider",
            "com.shadowfax.gandalf",
            "com.shadowfax.rider",
            "com.shadowfax.partner",
        )
    }
}

data class ParsedOrder(
    val payoutInr: Double?,
    val totalDistanceKm: Double?,
    val pickupDistanceKm: Double? = null,
    val dropDistanceKm: Double? = null,
)

data class FilterEvaluationResult(
    val isMatch: Boolean,
    val reason: FilterReason,
    val earningsPerKm: Double?,
)
