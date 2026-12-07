/*
 * This file is part of Breezy Weather.
 *
 * Breezy Weather is free software: you can redistribute it and/or modify it
 * under the terms of the GNU Lesser General Public License as published by the
 * Free Software Foundation, version 3 of the License.
 *
 * Breezy Weather is distributed in the hope that it will be useful, but
 * WITHOUT ANY WARRANTY; without even the implied warranty of MERCHANTABILITY
 * or FITNESS FOR A PARTICULAR PURPOSE. See the GNU Lesser General Public
 * License for more details.
 *
 * You should have received a copy of the GNU Lesser General Public License
 * along with Breezy Weather. If not, see <https://www.gnu.org/licenses/>.
 */

package org.breezyweather.background.weather

import android.Manifest
import android.annotation.SuppressLint
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.provider.Settings
import androidx.core.location.LocationManagerCompat
import androidx.core.net.toUri
import org.breezyweather.common.extensions.hasPermission
import org.breezyweather.common.extensions.isOnline
import org.breezyweather.common.extensions.locationManager
import org.breezyweather.common.extensions.openApplicationDetailsSettings
import org.breezyweather.common.options.LocationUpdateInterval
import org.breezyweather.common.options.UpdateInterval
import org.breezyweather.domain.settings.ConfigStore
import org.breezyweather.domain.settings.SettingsManager
import kotlin.math.max

/**
 * Coordinates background sync cadence and opportunistic wake-ups so weather and current-location
 * checks continue reliably even under aggressive vivo OriginOS power management.
 */
object OriginBackgroundSyncManager {

    const val MIN_WORK_INTERVAL_MINUTES: Long = 15L
    const val MIN_OPPORTUNISTIC_DEBOUNCE_MS: Long = 5L * 60_000L
    const val MIN_LOCATION_FAILURE_BACKOFF_MS: Long = 30L * 60_000L
    const val MAX_LOCATION_FAILURE_BACKOFF_MS: Long = 6L * 60L * 60_000L
    const val MIN_WEATHER_FAILURE_BACKOFF_MS: Long = 30L * 60_000L

    private const val SYNC_STATE_STORE = "origin_background_sync_state"
    private const val KEY_PERIODIC_SIGNATURE = "periodic_signature"
    private const val KEY_LAST_LOCATION_ATTEMPT_MS = "last_location_attempt_ms"
    private const val KEY_LOCATION_FAILURE_COUNT = "location_failure_count"
    private const val KEY_LAST_WEATHER_ATTEMPT_MS = "last_weather_attempt_ms"
    private const val KEY_LAST_OPPORTUNISTIC_TRIGGER_MS = "last_opportunistic_trigger_ms"
    private const val NATIVE_LOCATION_SOURCE_ID = "native"

    fun computeEffectivePeriodicIntervalMinutes(
        weatherInterval: UpdateInterval,
        locationInterval: LocationUpdateInterval,
        hasCurrentLocation: Boolean,
    ): Long? {
        val candidates = buildList {
            weatherInterval.interval?.inWholeMinutes?.let { add(it) }
            if (hasCurrentLocation) {
                locationInterval.interval?.inWholeMinutes?.let { add(it) }
            }
        }
        return candidates.minOrNull()?.coerceAtLeast(MIN_WORK_INTERVAL_MINUTES)
    }

    fun computePeriodicSignature(
        weatherInterval: UpdateInterval,
        locationInterval: LocationUpdateInterval,
        hasCurrentLocation: Boolean,
        ignoreBatteryLow: Boolean,
    ): String? {
        val intervalMinutes = computeEffectivePeriodicIntervalMinutes(
            weatherInterval = weatherInterval,
            locationInterval = locationInterval,
            hasCurrentLocation = hasCurrentLocation
        ) ?: return null
        return "$intervalMinutes:$ignoreBatteryLow"
    }

    fun shouldReschedulePeriodicWork(
        desiredSignature: String?,
        lastAppliedSignature: String?,
        hasActiveWork: Boolean,
    ): Boolean {
        return if (desiredSignature == null) {
            hasActiveWork
        } else {
            !hasActiveWork || desiredSignature != lastAppliedSignature
        }
    }

    private fun computeLocationBackoffMs(locationFailureCount: Int): Long {
        if (locationFailureCount <= 0) return 0L
        val shift = (locationFailureCount - 1).coerceIn(0, 4)
        return (MIN_LOCATION_FAILURE_BACKOFF_MS shl shift).coerceAtMost(MAX_LOCATION_FAILURE_BACKOFF_MS)
    }

    fun shouldAttemptLocationCheck(
        nowMs: Long,
        lastLocationMs: Long,
        locationInterval: LocationUpdateInterval,
        hasCurrentLocation: Boolean,
        lastLocationAttemptMs: Long = 0L,
        locationFailureCount: Int = 0,
        hasUnusableCurrentLocation: Boolean = false,
        canAttemptLocation: Boolean = true,
    ): Boolean {
        if (!hasCurrentLocation || !canAttemptLocation) {
            return false
        }
        val effectiveLocationMs = max(lastLocationMs, lastLocationAttemptMs)
        val failureActive = locationFailureCount > 0 && lastLocationAttemptMs >= lastLocationMs
        val backoffMs = if (failureActive) computeLocationBackoffMs(locationFailureCount) else 0L

        if (hasUnusableCurrentLocation) {
            return if (effectiveLocationMs <= 0L) {
                true
            } else if (failureActive) {
                nowMs - effectiveLocationMs >= backoffMs
            } else {
                val intervalMs = locationInterval.interval?.inWholeMilliseconds ?: MIN_LOCATION_FAILURE_BACKOFF_MS
                nowMs - effectiveLocationMs >= max(intervalMs, MIN_OPPORTUNISTIC_DEBOUNCE_MS)
            }
        }

        val intervalMs = locationInterval.interval?.inWholeMilliseconds ?: return false
        if (effectiveLocationMs <= 0L) {
            return true
        }
        val requiredDelayMs = if (failureActive) max(intervalMs, backoffMs) else intervalMs
        return nowMs - effectiveLocationMs >= requiredDelayMs
    }

    fun isSyncDue(
        nowMs: Long,
        lastWeatherMs: Long,
        weatherInterval: UpdateInterval,
        lastLocationMs: Long,
        locationInterval: LocationUpdateInterval,
        hasCurrentLocation: Boolean,
        lastLocationAttemptMs: Long = 0L,
        locationFailureCount: Int = 0,
        lastWeatherAttemptMs: Long = 0L,
        lastOpportunisticTriggerMs: Long = 0L,
        canAttemptLocation: Boolean = true,
    ): Boolean {
        val latestAttemptMs = maxOf(
            lastWeatherMs,
            lastLocationMs,
            lastLocationAttemptMs,
            lastWeatherAttemptMs,
            lastOpportunisticTriggerMs
        )
        if (latestAttemptMs > 0L && nowMs - latestAttemptMs < MIN_OPPORTUNISTIC_DEBOUNCE_MS) {
            return false
        }
        val weatherDue = weatherInterval.interval?.let { interval ->
            val intervalMs = interval.inWholeMilliseconds
            if (lastWeatherMs <= 0L) {
                lastWeatherAttemptMs <= 0L ||
                    nowMs - lastWeatherAttemptMs >= max(intervalMs, MIN_WEATHER_FAILURE_BACKOFF_MS)
            } else {
                nowMs - lastWeatherMs >= intervalMs
            }
        } == true
        val locationDue = shouldAttemptLocationCheck(
            nowMs = nowMs,
            lastLocationMs = lastLocationMs,
            locationInterval = locationInterval,
            hasCurrentLocation = hasCurrentLocation,
            lastLocationAttemptMs = lastLocationAttemptMs,
            locationFailureCount = locationFailureCount,
            hasUnusableCurrentLocation = false,
            canAttemptLocation = canAttemptLocation
        )
        return weatherDue || locationDue
    }

    fun shouldSkipNetworkWeatherFetch(
        nowMs: Long,
        lastWeatherMs: Long,
        weatherInterval: UpdateInterval,
        coordinatesChanged: Boolean,
        isAutoWork: Boolean,
    ): Boolean {
        if (!isAutoWork || coordinatesChanged || lastWeatherMs <= 0L) {
            return false
        }
        val intervalMs = weatherInterval.interval?.inWholeMilliseconds ?: return false
        return nowMs - lastWeatherMs < intervalMs
    }

    fun canAttemptBackgroundLocation(
        context: Context,
        locationSourceId: String,
    ): Boolean {
        if (locationSourceId != NATIVE_LOCATION_SOURCE_ID) {
            return true
        }
        val hasLocationPermission = context.hasPermission(Manifest.permission.ACCESS_COARSE_LOCATION) ||
            context.hasPermission(Manifest.permission.ACCESS_FINE_LOCATION)
        if (!hasLocationPermission) {
            return false
        }
        return try {
            LocationManagerCompat.isLocationEnabled(context.locationManager)
        } catch (_: Exception) {
            false
        }
    }

    fun shouldAttemptAutoLocationCheck(
        context: Context,
        nowMs: Long,
        lastLocationMs: Long,
        locationInterval: LocationUpdateInterval,
        hasUnusableCurrentLocation: Boolean,
    ): Boolean {
        val settings = SettingsManager.getInstance(context)
        val state = ConfigStore(context, SYNC_STATE_STORE)
        return shouldAttemptLocationCheck(
            nowMs = nowMs,
            lastLocationMs = lastLocationMs,
            locationInterval = locationInterval,
            hasCurrentLocation = true,
            lastLocationAttemptMs = state.getLong(KEY_LAST_LOCATION_ATTEMPT_MS, 0L),
            locationFailureCount = state.getInt(KEY_LOCATION_FAILURE_COUNT, 0),
            hasUnusableCurrentLocation = hasUnusableCurrentLocation,
            canAttemptLocation = canAttemptBackgroundLocation(context, settings.locationSource)
        )
    }

    fun getAppliedPeriodicSignature(context: Context): String? {
        return ConfigStore(context, SYNC_STATE_STORE).getString(KEY_PERIODIC_SIGNATURE, null)
    }

    fun recordAppliedPeriodicSignature(context: Context, signature: String?) {
        val editor = ConfigStore(context, SYNC_STATE_STORE).edit()
        if (signature == null) {
            editor.remove(KEY_PERIODIC_SIGNATURE)
        } else {
            editor.putString(KEY_PERIODIC_SIGNATURE, signature)
        }
        editor.apply()
    }

    fun recordLocationAttempt(context: Context, nowMs: Long, succeeded: Boolean) {
        val state = ConfigStore(context, SYNC_STATE_STORE)
        val nextFailureCount = if (succeeded) {
            0
        } else {
            state.getInt(KEY_LOCATION_FAILURE_COUNT, 0) + 1
        }
        state.edit()
            .putLong(KEY_LAST_LOCATION_ATTEMPT_MS, nowMs)
            .putInt(KEY_LOCATION_FAILURE_COUNT, nextFailureCount)
            .apply()
    }

    fun recordWeatherAttempt(context: Context, nowMs: Long) {
        ConfigStore(context, SYNC_STATE_STORE)
            .edit()
            .putLong(KEY_LAST_WEATHER_ATTEMPT_MS, nowMs)
            .apply()
    }

    fun recordOpportunisticTrigger(context: Context, nowMs: Long) {
        ConfigStore(context, SYNC_STATE_STORE)
            .edit()
            .putLong(KEY_LAST_OPPORTUNISTIC_TRIGGER_MS, nowMs)
            .apply()
    }

    suspend fun triggerIfStale(
        context: Context,
        hasCurrentLocation: Boolean = true,
    ) {
        val settings = SettingsManager.getInstance(context)
        if (!settings.isOriginPowerResilientSyncEnabled) {
            return
        }
        WeatherUpdateJob.ensureTaskScheduled(context, hasCurrentLocation = hasCurrentLocation)
        if (!context.isOnline()) {
            return
        }
        val state = ConfigStore(context, SYNC_STATE_STORE)
        val nowMs = System.currentTimeMillis()
        if (isSyncDue(
                nowMs = nowMs,
                lastWeatherMs = settings.weatherUpdateLastTimestamp,
                weatherInterval = settings.updateInterval,
                lastLocationMs = settings.locationUpdateLastTimestamp,
                locationInterval = settings.locationUpdateInterval,
                hasCurrentLocation = hasCurrentLocation,
                lastLocationAttemptMs = state.getLong(KEY_LAST_LOCATION_ATTEMPT_MS, 0L),
                locationFailureCount = state.getInt(KEY_LOCATION_FAILURE_COUNT, 0),
                lastWeatherAttemptMs = state.getLong(KEY_LAST_WEATHER_ATTEMPT_MS, 0L),
                lastOpportunisticTriggerMs = state.getLong(KEY_LAST_OPPORTUNISTIC_TRIGGER_MS, 0L),
                canAttemptLocation = canAttemptBackgroundLocation(context, settings.locationSource)
            )
        ) {
            if (WeatherUpdateJob.startOpportunisticAuto(context)) {
                recordOpportunisticTrigger(context, nowMs)
            }
        }
    }

    @SuppressLint("BatteryLife")
    fun openOriginBatterySettings(context: Context) {
        val packageName = context.packageName
        val candidateIntents = listOf(
            Intent().apply {
                component = ComponentName(
                    "com.iqoo.powersaving",
                    "com.iqoo.powersaving.PowerSavingManagerActivity"
                )
            },
            Intent().apply {
                component = ComponentName(
                    "com.vivo.permissionmanager",
                    "com.vivo.permissionmanager.activity.BgStartUpManagerActivity"
                )
            },
            Intent().apply {
                action = Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS
                data = "package:$packageName".toUri()
            }
        )
        for (candidate in candidateIntents) {
            try {
                candidate.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                if (candidate.resolveActivity(context.packageManager) != null) {
                    context.startActivity(candidate)
                    return
                }
            } catch (_: Exception) {
                // Fall through to next vivo / AOSP battery screen
            }
        }
        context.openApplicationDetailsSettings()
    }
}
