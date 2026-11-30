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

import android.annotation.SuppressLint
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.provider.Settings
import androidx.core.net.toUri
import org.breezyweather.common.extensions.isOnline
import org.breezyweather.common.extensions.openApplicationDetailsSettings
import org.breezyweather.common.options.LocationUpdateInterval
import org.breezyweather.common.options.UpdateInterval
import org.breezyweather.domain.settings.SettingsManager
import kotlin.math.max

/**
 * Coordinates background sync cadence and opportunistic wake-ups so weather and current-location
 * checks continue reliably even under aggressive vivo OriginOS power management.
 */
object OriginBackgroundSyncManager {

    const val MIN_WORK_INTERVAL_MINUTES: Long = 15L
    const val MIN_OPPORTUNISTIC_DEBOUNCE_MS: Long = 5L * 60_000L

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

    fun isSyncDue(
        nowMs: Long,
        lastWeatherMs: Long,
        weatherInterval: UpdateInterval,
        lastLocationMs: Long,
        locationInterval: LocationUpdateInterval,
        hasCurrentLocation: Boolean,
    ): Boolean {
        val latestAttemptMs = max(lastWeatherMs, lastLocationMs)
        if (latestAttemptMs > 0L && nowMs - latestAttemptMs < MIN_OPPORTUNISTIC_DEBOUNCE_MS) {
            return false
        }
        val weatherDue = weatherInterval.interval?.let { interval ->
            lastWeatherMs <= 0L || nowMs - lastWeatherMs >= interval.inWholeMilliseconds
        } == true
        val locationDue = hasCurrentLocation && locationInterval.interval?.let { interval ->
            lastLocationMs <= 0L || nowMs - lastLocationMs >= interval.inWholeMilliseconds
        } == true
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

    suspend fun triggerIfStale(
        context: Context,
        hasCurrentLocation: Boolean = true,
    ) {
        val settings = SettingsManager.getInstance(context)
        WeatherUpdateJob.setupTask(context, hasCurrentLocation = hasCurrentLocation)
        if (!settings.isOriginPowerResilientSyncEnabled || !context.isOnline()) {
            return
        }
        val nowMs = System.currentTimeMillis()
        if (isSyncDue(
                nowMs = nowMs,
                lastWeatherMs = settings.weatherUpdateLastTimestamp,
                weatherInterval = settings.updateInterval,
                lastLocationMs = settings.locationUpdateLastTimestamp,
                locationInterval = settings.locationUpdateInterval,
                hasCurrentLocation = hasCurrentLocation
            )
        ) {
            WeatherUpdateJob.startOpportunisticAuto(context)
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
