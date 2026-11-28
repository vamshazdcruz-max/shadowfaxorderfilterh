package com.example.domain

import java.util.Locale

object OrderNotificationParser {

    private val CURRENCY_PREFIX_REGEX = Regex(
        pattern = """(?i)(?:₹|rs\.?|inr)\s*[:\-]?\s*(\d[\d,]*(?:\.\d{1,2})?)""",
    )

    private val CURRENCY_SUFFIX_REGEX = Regex(
        pattern = """(?i)(\d[\d,]*(?:\.\d{1,2})?)\s*(?:rs\.?|inr|rupees?)""",
    )

    private val PAYOUT_KEYWORDS = listOf(
        "payout", "earning", "earn", "pay", "fare", "commission",
        "fee", "reward", "guaranteed", "incentive", "get", "you get",
    )

    private val NON_PAYOUT_KEYWORDS = listOf(
        "cod", "cash to collect", "collect cash", "order value",
        "bill", "item value", "cart", "wallet",
    )

    private val EXPLICIT_TOTAL_DISTANCE_REGEX = Regex(
        pattern = """(?i)(?:total\s*(?:dist(?:ance)?|trip|km)?|trip\s*dist(?:ance)?)\s*[:\-]?\s*(\d+(?:\.\d+)?)\s*(?:km|kms|kilometres?|kilometers?)""",
    )

    private val PICKUP_DISTANCE_REGEX = Regex(
        pattern = """(?i)(?:pickup|first\s*mile|fm|to\s*pickup)\s*(?:dist(?:ance)?)?\s*[:\-]?\s*(\d+(?:\.\d+)?)\s*(?:km|kms|kilometres?|kilometers?)""",
    )

    private val DROP_DISTANCE_REGEX = Regex(
        pattern = """(?i)(?:drop|delivery|last\s*mile|lm|to\s*drop)\s*(?:dist(?:ance)?)?\s*[:\-]?\s*(\d+(?:\.\d+)?)\s*(?:km|kms|kilometres?|kilometers?)""",
    )

    private val ANY_KM_REGEX = Regex(
        pattern = """(?i)(\d+(?:\.\d+)?)\s*(?:km|kms|kilometres?|kilometers?)\b""",
    )

    private val METERS_REGEX = Regex(
        pattern = """(?i)\b(\d{2,5})\s*(?:meters?|metres?|mtrs?|m)\b""",
    )

    fun parse(title: String, body: String, lines: List<String> = emptyList()): ParsedOrder {
        val combined = buildString {
            if (title.isNotBlank()) append(title.trim())
            if (body.isNotBlank()) {
                if (isNotEmpty()) append('\n')
                append(body.trim())
            }
            lines.forEach { line ->
                val trimmed = line.trim()
                if (trimmed.isNotEmpty() && !contains(trimmed)) {
                    if (isNotEmpty()) append('\n')
                    append(trimmed)
                }
            }
        }

        if (combined.isBlank()) {
            return ParsedOrder(payoutInr = null, totalDistanceKm = null)
        }

        val payout = extractPayout(combined)
        val (totalKm, pickupKm, dropKm) = extractDistances(combined)

        return ParsedOrder(
            payoutInr = payout,
            totalDistanceKm = totalKm,
            pickupDistanceKm = pickupKm,
            dropDistanceKm = dropKm,
        )
    }

    private fun extractPayout(text: String): Double? {
        data class Candidate(val amount: Double, val score: Int, val index: Int)

        val candidates = mutableListOf<Candidate>()

        fun clauseAround(index: Int): String {
            val delimiters = charArrayOf('\n', '•', '|', ',', ';')
            var start = index
            while (start > 0 && text[start - 1] !in delimiters) {
                start--
            }
            var end = index
            while (end < text.length && text[end] !in delimiters) {
                end++
            }
            return text.substring(start, end).lowercase(Locale.ROOT)
        }

        fun collectMatches(regex: Regex) {
            regex.findAll(text).forEach { match ->
                val rawNum = match.groupValues[1].replace(",", "")
                val amount = rawNum.toDoubleOrNull() ?: return@forEach
                if (amount <= 0.0 || amount > 50_000.0) return@forEach

                val clause = clauseAround(match.range.first)

                var score = 0
                if (PAYOUT_KEYWORDS.any { clause.contains(it) }) score += 15
                if (NON_PAYOUT_KEYWORDS.any { clause.contains(it) }) score -= 20

                candidates.add(Candidate(amount = amount, score = score, index = match.range.first))
            }
        }

        collectMatches(CURRENCY_PREFIX_REGEX)
        collectMatches(CURRENCY_SUFFIX_REGEX)

        if (candidates.isEmpty()) return null

        return candidates
            .sortedWith(compareByDescending<Candidate> { it.score }.thenBy { it.index })
            .first()
            .amount
    }

    private fun extractDistances(text: String): Triple<Double?, Double?, Double?> {
        val pickupKm = PICKUP_DISTANCE_REGEX.find(text)?.groupValues?.get(1)?.toDoubleOrNull()
        val dropKm = DROP_DISTANCE_REGEX.find(text)?.groupValues?.get(1)?.toDoubleOrNull()
        val explicitTotalKm = EXPLICIT_TOTAL_DISTANCE_REGEX.find(text)?.groupValues?.get(1)?.toDoubleOrNull()

        if (explicitTotalKm != null) {
            return Triple(roundTwoDecimals(explicitTotalKm), pickupKm, dropKm)
        }

        if (pickupKm != null && dropKm != null) {
            return Triple(roundTwoDecimals(pickupKm + dropKm), pickupKm, dropKm)
        }

        val allKmMatches = ANY_KM_REGEX.findAll(text)
            .mapNotNull { it.groupValues[1].toDoubleOrNull() }
            .filter { it >= 0.0 && it <= 500.0 }
            .toList()

        if (allKmMatches.isNotEmpty()) {
            val total = if (allKmMatches.size == 1) {
                allKmMatches.first()
            } else {
                // If multiple leg distances appear (e.g. "2.4 km + 6.1 km") without an explicit total label, sum them.
                allKmMatches.sum()
            }
            return Triple(roundTwoDecimals(total), pickupKm, dropKm)
        }

        val meterMatch = METERS_REGEX.find(text)?.groupValues?.get(1)?.toDoubleOrNull()
        if (meterMatch != null && meterMatch > 0.0) {
            return Triple(roundTwoDecimals(meterMatch / 1000.0), pickupKm, dropKm)
        }

        return Triple(null, pickupKm, dropKm)
    }

    private fun roundTwoDecimals(value: Double): Double =
        kotlin.math.round(value * 100.0) / 100.0
}
