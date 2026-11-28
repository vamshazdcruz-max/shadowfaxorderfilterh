package com.example.data.preferences

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.doublePreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.domain.FilterRules
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.filterDataStore: DataStore<Preferences> by preferencesDataStore(name = "order_radar_prefs")

class FilterPreferencesRepository(private val context: Context) {

    private object Keys {
        val MIN_PAYOUT_INR = doublePreferencesKey("min_payout_inr")
        val MAX_TOTAL_DISTANCE_KM = doublePreferencesKey("max_total_distance_km")
        val IS_MONITORING_ENABLED = booleanPreferencesKey("is_monitoring_enabled")
        val MONITORED_PACKAGES_CSV = stringPreferencesKey("monitored_packages_csv")
        val MATCH_SHADOWFAX_KEYWORD = booleanPreferencesKey("match_shadowfax_keyword")
        val SOUND_ALERT_ENABLED = booleanPreferencesKey("sound_alert_enabled")
        val VIBRATION_ENABLED = booleanPreferencesKey("vibration_enabled")
        val HEADS_UP_ENABLED = booleanPreferencesKey("heads_up_enabled")
    }

    val filterRules: Flow<FilterRules> = context.filterDataStore.data.map { prefs ->
        val packagesRaw = prefs[Keys.MONITORED_PACKAGES_CSV]
        val packages = if (packagesRaw.isNullOrBlank()) {
            FilterRules.DEFAULT_SHADOWFAX_PACKAGES
        } else {
            packagesRaw.split(",").map { it.trim() }.filter { it.isNotEmpty() }
        }

        FilterRules(
            minPayoutInr = prefs[Keys.MIN_PAYOUT_INR] ?: FilterRules.DEFAULT_MIN_PAYOUT_INR,
            maxTotalDistanceKm = prefs[Keys.MAX_TOTAL_DISTANCE_KM] ?: FilterRules.DEFAULT_MAX_DISTANCE_KM,
            isMonitoringEnabled = prefs[Keys.IS_MONITORING_ENABLED] ?: true,
            monitoredPackages = packages,
            matchShadowfaxKeyword = prefs[Keys.MATCH_SHADOWFAX_KEYWORD] ?: true,
            soundAlertEnabled = prefs[Keys.SOUND_ALERT_ENABLED] ?: true,
            vibrationEnabled = prefs[Keys.VIBRATION_ENABLED] ?: true,
            headsUpPriorityEnabled = prefs[Keys.HEADS_UP_ENABLED] ?: true,
        )
    }

    suspend fun getCurrentRules(): FilterRules = filterRules.first()

    suspend fun setMinPayoutInr(value: Double) {
        context.filterDataStore.edit { it[Keys.MIN_PAYOUT_INR] = value.coerceIn(10.0, 2000.0) }
    }

    suspend fun setMaxTotalDistanceKm(value: Double) {
        context.filterDataStore.edit { it[Keys.MAX_TOTAL_DISTANCE_KM] = value.coerceIn(1.0, 50.0) }
    }

    suspend fun setMonitoringEnabled(enabled: Boolean) {
        context.filterDataStore.edit { it[Keys.IS_MONITORING_ENABLED] = enabled }
    }

    suspend fun setSoundAlertEnabled(enabled: Boolean) {
        context.filterDataStore.edit { it[Keys.SOUND_ALERT_ENABLED] = enabled }
    }

    suspend fun setVibrationEnabled(enabled: Boolean) {
        context.filterDataStore.edit { it[Keys.VIBRATION_ENABLED] = enabled }
    }

    suspend fun setHeadsUpPriorityEnabled(enabled: Boolean) {
        context.filterDataStore.edit { it[Keys.HEADS_UP_ENABLED] = enabled }
    }

    suspend fun setMatchShadowfaxKeyword(enabled: Boolean) {
        context.filterDataStore.edit { it[Keys.MATCH_SHADOWFAX_KEYWORD] = enabled }
    }

    suspend fun addMonitoredPackage(packageName: String) {
        val cleaned = packageName.trim()
        if (cleaned.isEmpty()) return
        context.filterDataStore.edit { prefs ->
            val current = (prefs[Keys.MONITORED_PACKAGES_CSV]
                ?: FilterRules.DEFAULT_SHADOWFAX_PACKAGES.joinToString(","))
                .split(",")
                .map { it.trim() }
                .filter { it.isNotEmpty() }
                .toMutableList()
            if (current.none { it.equals(cleaned, ignoreCase = true) }) {
                current.add(cleaned)
                prefs[Keys.MONITORED_PACKAGES_CSV] = current.joinToString(",")
            }
        }
    }

    suspend fun removeMonitoredPackage(packageName: String) {
        context.filterDataStore.edit { prefs ->
            val current = (prefs[Keys.MONITORED_PACKAGES_CSV]
                ?: FilterRules.DEFAULT_SHADOWFAX_PACKAGES.joinToString(","))
                .split(",")
                .map { it.trim() }
                .filter { it.isNotEmpty() && !it.equals(packageName, ignoreCase = true) }
            prefs[Keys.MONITORED_PACKAGES_CSV] = current.joinToString(",")
        }
    }

    suspend fun resetToDefaults() {
        context.filterDataStore.edit { prefs ->
            prefs[Keys.MIN_PAYOUT_INR] = FilterRules.DEFAULT_MIN_PAYOUT_INR
            prefs[Keys.MAX_TOTAL_DISTANCE_KM] = FilterRules.DEFAULT_MAX_DISTANCE_KM
            prefs[Keys.MATCH_SHADOWFAX_KEYWORD] = true
            prefs[Keys.MONITORED_PACKAGES_CSV] = FilterRules.DEFAULT_SHADOWFAX_PACKAGES.joinToString(",")
        }
    }
}
