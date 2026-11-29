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

import io.kotest.matchers.shouldBe
import org.breezyweather.common.options.LocationUpdateInterval
import org.breezyweather.common.options.UpdateInterval
import org.junit.jupiter.api.Test

class OriginBackgroundSyncManagerTest {

    @Test
    fun computeEffectivePeriodicIntervalMinutes() {
        // Takes shorter location interval when current location is active
        OriginBackgroundSyncManager.computeEffectivePeriodicIntervalMinutes(
            weatherInterval = UpdateInterval.INTERVAL_1_30,
            locationInterval = LocationUpdateInterval.INTERVAL_0_30,
            hasCurrentLocation = true
        ) shouldBe 30L

        // Honors 15m WorkManager minimum floor
        OriginBackgroundSyncManager.computeEffectivePeriodicIntervalMinutes(
            weatherInterval = UpdateInterval.INTERVAL_2_00,
            locationInterval = LocationUpdateInterval.INTERVAL_0_15,
            hasCurrentLocation = true
        ) shouldBe 15L

        // Ignores location interval when no current location exists
        OriginBackgroundSyncManager.computeEffectivePeriodicIntervalMinutes(
            weatherInterval = UpdateInterval.INTERVAL_2_00,
            locationInterval = LocationUpdateInterval.INTERVAL_0_15,
            hasCurrentLocation = false
        ) shouldBe 120L

        // Works when weather updates are Never but location updates are enabled
        OriginBackgroundSyncManager.computeEffectivePeriodicIntervalMinutes(
            weatherInterval = UpdateInterval.INTERVAL_NEVER,
            locationInterval = LocationUpdateInterval.INTERVAL_1_00,
            hasCurrentLocation = true
        ) shouldBe 60L

        // Returns null when both are disabled
        OriginBackgroundSyncManager.computeEffectivePeriodicIntervalMinutes(
            weatherInterval = UpdateInterval.INTERVAL_NEVER,
            locationInterval = LocationUpdateInterval.INTERVAL_MANUAL,
            hasCurrentLocation = true
        ) shouldBe null
    }

    @Test
    fun isSyncDue() {
        val minuteMs = 60_000L
        val now = 1_000L * minuteMs

        // Neither overdue -> false
        OriginBackgroundSyncManager.isSyncDue(
            nowMs = now,
            lastWeatherMs = now - 20 * minuteMs,
            weatherInterval = UpdateInterval.INTERVAL_1_30,
            lastLocationMs = now - 10 * minuteMs,
            locationInterval = LocationUpdateInterval.INTERVAL_0_30,
            hasCurrentLocation = true
        ) shouldBe false

        // Location overdue even when weather is recent -> true
        OriginBackgroundSyncManager.isSyncDue(
            nowMs = now,
            lastWeatherMs = now - 20 * minuteMs,
            weatherInterval = UpdateInterval.INTERVAL_1_30,
            lastLocationMs = now - 35 * minuteMs,
            locationInterval = LocationUpdateInterval.INTERVAL_0_30,
            hasCurrentLocation = true
        ) shouldBe true

        // Blocked by 5-min opportunistic debounce right after an attempt
        OriginBackgroundSyncManager.isSyncDue(
            nowMs = now,
            lastWeatherMs = now - 2 * minuteMs,
            weatherInterval = UpdateInterval.INTERVAL_1_30,
            lastLocationMs = now - 40 * minuteMs,
            locationInterval = LocationUpdateInterval.INTERVAL_0_30,
            hasCurrentLocation = true
        ) shouldBe false

        // Weather overdue -> true
        OriginBackgroundSyncManager.isSyncDue(
            nowMs = now,
            lastWeatherMs = now - 100 * minuteMs,
            weatherInterval = UpdateInterval.INTERVAL_1_30,
            lastLocationMs = now - 10 * minuteMs,
            locationInterval = LocationUpdateInterval.INTERVAL_MANUAL,
            hasCurrentLocation = true
        ) shouldBe true
    }

    @Test
    fun shouldSkipNetworkWeatherFetch() {
        val minuteMs = 60_000L
        val now = 1_000L * minuteMs

        // Auto run triggered solely for location check & coordinates did NOT change & weather not due -> skip HTTP call
        OriginBackgroundSyncManager.shouldSkipNetworkWeatherFetch(
            nowMs = now,
            lastWeatherMs = now - 20 * minuteMs,
            weatherInterval = UpdateInterval.INTERVAL_1_30,
            coordinatesChanged = false,
            isAutoWork = true
        ) shouldBe true

        // Coordinates moved -> must fetch weather for new place!
        OriginBackgroundSyncManager.shouldSkipNetworkWeatherFetch(
            nowMs = now,
            lastWeatherMs = now - 20 * minuteMs,
            weatherInterval = UpdateInterval.INTERVAL_1_30,
            coordinatesChanged = true,
            isAutoWork = true
        ) shouldBe false

        // Manual refresh -> never skip!
        OriginBackgroundSyncManager.shouldSkipNetworkWeatherFetch(
            nowMs = now,
            lastWeatherMs = now - 20 * minuteMs,
            weatherInterval = UpdateInterval.INTERVAL_1_30,
            coordinatesChanged = false,
            isAutoWork = false
        ) shouldBe false
    }
}
