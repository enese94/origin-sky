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

    @Test
    fun `shouldReschedulePeriodicWork avoids redundant reschedules`() {
        val desired = OriginBackgroundSyncManager.computePeriodicSignature(
            weatherInterval = UpdateInterval.INTERVAL_1_30,
            locationInterval = LocationUpdateInterval.INTERVAL_1_00,
            hasCurrentLocation = true,
            ignoreBatteryLow = true
        )
        desired shouldBe "60:true"

        // Active work with matching signature -> do NOT reschedule
        OriginBackgroundSyncManager.shouldReschedulePeriodicWork(
            desiredSignature = desired,
            lastAppliedSignature = "60:true",
            hasActiveWork = true
        ) shouldBe false

        // Missing active work -> must schedule
        OriginBackgroundSyncManager.shouldReschedulePeriodicWork(
            desiredSignature = desired,
            lastAppliedSignature = "60:true",
            hasActiveWork = false
        ) shouldBe true

        // Signature changed (e.g. hasCurrentLocation flipped false -> interval changed 60 -> 90) -> must reschedule
        val fixedOnlySignature = OriginBackgroundSyncManager.computePeriodicSignature(
            weatherInterval = UpdateInterval.INTERVAL_1_30,
            locationInterval = LocationUpdateInterval.INTERVAL_1_00,
            hasCurrentLocation = false,
            ignoreBatteryLow = true
        )
        fixedOnlySignature shouldBe "90:true"
        OriginBackgroundSyncManager.shouldReschedulePeriodicWork(
            desiredSignature = fixedOnlySignature,
            lastAppliedSignature = "60:true",
            hasActiveWork = true
        ) shouldBe true

        // Both intervals disabled and no active work -> no need to call cancel
        OriginBackgroundSyncManager.shouldReschedulePeriodicWork(
            desiredSignature = null,
            lastAppliedSignature = null,
            hasActiveWork = false
        ) shouldBe false

        // Both intervals disabled while work still active -> needs cancel
        OriginBackgroundSyncManager.shouldReschedulePeriodicWork(
            desiredSignature = null,
            lastAppliedSignature = "60:true",
            hasActiveWork = true
        ) shouldBe true
    }

    @Test
    fun `isSyncDue prevents 5-minute retry storm when location fails or permission missing`() {
        val minuteMs = 60_000L
        val now = 10_000L * minuteMs

        // Location permission missing or disabled -> locationUpdateLastTimestamp == 0L must NOT loop
        OriginBackgroundSyncManager.isSyncDue(
            nowMs = now,
            lastWeatherMs = now - 20 * minuteMs,
            weatherInterval = UpdateInterval.INTERVAL_1_30,
            lastLocationMs = 0L,
            locationInterval = LocationUpdateInterval.INTERVAL_1_00,
            hasCurrentLocation = true,
            canAttemptLocation = false
        ) shouldBe false

        // Location failed 10 min ago while lastLocationMs == 0L -> backed off (>= 60 min / 30 min floor), NOT due after 5 min
        OriginBackgroundSyncManager.isSyncDue(
            nowMs = now,
            lastWeatherMs = now - 20 * minuteMs,
            weatherInterval = UpdateInterval.INTERVAL_1_30,
            lastLocationMs = 0L,
            locationInterval = LocationUpdateInterval.INTERVAL_0_15,
            hasCurrentLocation = true,
            lastLocationAttemptMs = now - 10 * minuteMs,
            locationFailureCount = 1,
            canAttemptLocation = true
        ) shouldBe false

        // 2 consecutive failures -> 60m backoff; 35 min later with 15m interval is still backed off
        OriginBackgroundSyncManager.isSyncDue(
            nowMs = now,
            lastWeatherMs = now - 20 * minuteMs,
            weatherInterval = UpdateInterval.INTERVAL_1_30,
            lastLocationMs = 0L,
            locationInterval = LocationUpdateInterval.INTERVAL_0_15,
            hasCurrentLocation = true,
            lastLocationAttemptMs = now - 35 * minuteMs,
            locationFailureCount = 2,
            canAttemptLocation = true
        ) shouldBe false

        // After 65 min (>= 60m backoff for 2 failures) -> due again
        OriginBackgroundSyncManager.isSyncDue(
            nowMs = now,
            lastWeatherMs = now - 20 * minuteMs,
            weatherInterval = UpdateInterval.INTERVAL_1_30,
            lastLocationMs = 0L,
            locationInterval = LocationUpdateInterval.INTERVAL_0_15,
            hasCurrentLocation = true,
            lastLocationAttemptMs = now - 65 * minuteMs,
            locationFailureCount = 2,
            canAttemptLocation = true
        ) shouldBe true

        // Unusable location in auto check respects failure backoff too
        OriginBackgroundSyncManager.shouldAttemptLocationCheck(
            nowMs = now,
            lastLocationMs = 0L,
            locationInterval = LocationUpdateInterval.INTERVAL_1_00,
            hasCurrentLocation = true,
            lastLocationAttemptMs = now - 10 * minuteMs,
            locationFailureCount = 1,
            hasUnusableCurrentLocation = true,
            canAttemptLocation = true
        ) shouldBe false
    }

    @Test
    fun `isSyncDue debounces opportunistic triggers and initial weather attempt failures`() {
        val minuteMs = 60_000L
        val now = 10_000L * minuteMs

        // Recent opportunistic trigger blocks rapid follow-up within 5 minutes
        OriginBackgroundSyncManager.isSyncDue(
            nowMs = now,
            lastWeatherMs = now - 120 * minuteMs,
            weatherInterval = UpdateInterval.INTERVAL_1_30,
            lastLocationMs = now - 120 * minuteMs,
            locationInterval = LocationUpdateInterval.INTERVAL_1_00,
            hasCurrentLocation = true,
            lastOpportunisticTriggerMs = now - 2 * minuteMs
        ) shouldBe false

        // Initial weather failure (lastWeatherMs == 0L, lastWeatherAttemptMs == 10m ago) respects interval
        OriginBackgroundSyncManager.isSyncDue(
            nowMs = now,
            lastWeatherMs = 0L,
            weatherInterval = UpdateInterval.INTERVAL_1_30,
            lastLocationMs = now - 10 * minuteMs,
            locationInterval = LocationUpdateInterval.INTERVAL_1_00,
            hasCurrentLocation = true,
            lastWeatherAttemptMs = now - 10 * minuteMs
        ) shouldBe false
    }
}
