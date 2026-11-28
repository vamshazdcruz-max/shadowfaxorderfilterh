package com.example.domain

import java.util.Locale

object PackageMatcher {

    fun isMonitoredPackage(packageName: String?, rules: FilterRules): Boolean {
        if (packageName.isNullOrBlank()) return false
        val normalized = packageName.trim().lowercase(Locale.ROOT)
        val exactMatch = rules.monitoredPackages.any {
            it.trim().lowercase(Locale.ROOT) == normalized
        }
        if (exactMatch) return true
        return rules.matchShadowfaxKeyword && normalized.contains("shadowfax")
    }
}
