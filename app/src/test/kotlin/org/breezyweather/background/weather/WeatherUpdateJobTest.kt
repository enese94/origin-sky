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

import android.app.Notification
import android.appwidget.AppWidgetManager
import android.content.Context
import android.content.SharedPreferences
import androidx.core.app.NotificationCompat
import androidx.work.CoroutineWorker
import androidx.work.Data
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.ListenableWorker
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequest
import androidx.work.PeriodicWorkRequest
import androidx.work.WorkInfo
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import breezyweather.data.location.LocationRepository
import breezyweather.data.weather.WeatherRepository
import breezyweather.domain.location.model.Location
import breezyweather.domain.weather.model.Base
import breezyweather.domain.weather.model.Weather
import com.google.common.util.concurrent.ListenableFuture
import io.kotest.matchers.shouldBe
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import io.mockk.mockkObject
import io.mockk.mockkStatic
import io.mockk.slot
import io.mockk.unmockkAll
import io.mockk.verify
import kotlinx.coroutines.runBlocking
import org.breezyweather.BreezyWeather
import org.breezyweather.background.updater.AppUpdateChecker
import org.breezyweather.common.extensions.cancelNotification
import org.breezyweather.common.extensions.isOnline
import org.breezyweather.common.extensions.isRunning
import org.breezyweather.common.extensions.notificationBuilder
import org.breezyweather.common.extensions.notify
import org.breezyweather.common.extensions.setForegroundSafely
import org.breezyweather.common.extensions.workManager
import org.breezyweather.common.options.LocationUpdateInterval
import org.breezyweather.common.options.UpdateInterval
import org.breezyweather.common.source.LocationResult
import org.breezyweather.domain.settings.SettingsManager
import org.breezyweather.sources.RefreshHelper
import org.breezyweather.sources.SourceManager
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Test
import java.util.TimeZone

class WeatherUpdateJobTest {

    @AfterEach
    fun tearDown() {
        unmockkAll()
    }

    private fun mockPrefs(initialStrings: MutableMap<String, String?> = mutableMapOf()): SharedPreferences {
        val longs = mutableMapOf<String, Long>()
        val ints = mutableMapOf<String, Int>()
        val editor = mockk<SharedPreferences.Editor>(relaxed = true)
        every { editor.putString(any(), any()) } answers {
            initialStrings[firstArg()] = secondArg()
            editor
        }
        every { editor.remove(any()) } answers {
            initialStrings.remove(firstArg())
            editor
        }
        every { editor.putLong(any(), any()) } answers {
            longs[firstArg()] = secondArg()
            editor
        }
        every { editor.putInt(any(), any()) } answers {
            ints[firstArg()] = secondArg()
            editor
        }
        return mockk(relaxed = true) {
            every { getString(any(), any()) } answers { initialStrings[firstArg()] ?: secondArg() }
            every { getLong(any(), any()) } answers { longs[firstArg()] ?: secondArg() }
            every { getInt(any(), any()) } answers { ints[firstArg()] ?: secondArg() }
            every { edit() } returns editor
        }
    }

    @Test
    fun `hasLocationMetadataChanged ignores weather and detects coordinate or address changes`() {
        val base = Location(
            latitude = 38.7223,
            longitude = -9.1393,
            timeZone = TimeZone.getTimeZone("Europe/Lisbon"),
            city = "Lisbon",
            isCurrentPosition = true,
            weather = Weather(base = Base())
        )
        WeatherUpdateJob.hasLocationMetadataChanged(
            before = base,
            after = base.copy(weather = null)
        ) shouldBe false

        WeatherUpdateJob.hasLocationMetadataChanged(
            before = base,
            after = base.copy(latitude = 38.73, weather = null)
        ) shouldBe true

        WeatherUpdateJob.hasLocationMetadataChanged(
            before = base,
            after = base.copy(city = "Porto", weather = null)
        ) shouldBe true
    }

    @Test
    fun `startNow sets NetworkType CONNECTED constraint`(): Unit = runBlocking {
        mockkStatic("org.breezyweather.common.extensions.WorkManagerExtensionsKt")
        val wm = mockk<WorkManager>(relaxed = true)
        coEvery { wm.isRunning("WeatherUpdate") } returns false
        val context = mockk<Context>(relaxed = true) {
            every { workManager } returns wm
        }
        val requestSlot = slot<OneTimeWorkRequest>()
        every {
            wm.enqueueUniqueWork(
                "WeatherUpdate-manual",
                ExistingWorkPolicy.KEEP,
                capture(requestSlot)
            )
        } returns mockk(relaxed = true)

        val started = WeatherUpdateJob.startNow(context)

        started shouldBe true
        requestSlot.captured.workSpec.constraints.requiredNetworkType shouldBe NetworkType.CONNECTED
    }

    @Test
    fun `ensureTaskScheduled skips enqueueUniquePeriodicWork when active work and signature match`(): Unit = runBlocking {
        mockkStatic("org.breezyweather.common.extensions.WorkManagerExtensionsKt")
        mockkObject(SettingsManager.Companion)

        val settings = mockk<SettingsManager>(relaxed = true) {
            every { updateInterval } returns UpdateInterval.INTERVAL_1_30
            every { locationUpdateInterval } returns LocationUpdateInterval.INTERVAL_1_00
            every { ignoreUpdatesWhenBatteryLow } returns true
        }
        val prefs = mockPrefs(mutableMapOf("periodic_signature" to "60:true"))
        val wm = mockk<WorkManager>(relaxed = true)
        val enqueuedInfo = mockk<WorkInfo> {
            every { state } returns WorkInfo.State.ENQUEUED
        }
        val future = mockk<ListenableFuture<List<WorkInfo>>> {
            every { get() } returns listOf(enqueuedInfo)
        }
        every { wm.getWorkInfosForUniqueWork("WeatherUpdate-auto") } returns future

        val context = mockk<Context>(relaxed = true) {
            every { workManager } returns wm
            every { getSharedPreferences("origin_background_sync_state", Context.MODE_PRIVATE) } returns prefs
        }
        every { SettingsManager.getInstance(context) } returns settings

        WeatherUpdateJob.ensureTaskScheduled(context, hasCurrentLocation = true)

        verify(exactly = 0) {
            wm.enqueueUniquePeriodicWork(any(), any(), any<PeriodicWorkRequest>())
        }
    }

    @Test
    fun `ensureTaskScheduled enqueues work when signature changes`(): Unit = runBlocking {
        mockkStatic("org.breezyweather.common.extensions.WorkManagerExtensionsKt")
        mockkObject(SettingsManager.Companion)

        val settings = mockk<SettingsManager>(relaxed = true) {
            every { updateInterval } returns UpdateInterval.INTERVAL_1_30
            every { locationUpdateInterval } returns LocationUpdateInterval.INTERVAL_1_00
            every { ignoreUpdatesWhenBatteryLow } returns true
        }
        val prefs = mockPrefs(mutableMapOf("periodic_signature" to "60:true"))
        val wm = mockk<WorkManager>(relaxed = true)
        val enqueuedInfo = mockk<WorkInfo> {
            every { state } returns WorkInfo.State.ENQUEUED
        }
        val future = mockk<ListenableFuture<List<WorkInfo>>> {
            every { get() } returns listOf(enqueuedInfo)
        }
        every { wm.getWorkInfosForUniqueWork("WeatherUpdate-auto") } returns future

        val context = mockk<Context>(relaxed = true) {
            every { workManager } returns wm
            every { getSharedPreferences("origin_background_sync_state", Context.MODE_PRIVATE) } returns prefs
        }
        every { SettingsManager.getInstance(context) } returns settings

        // hasCurrentLocation is now false -> effective interval becomes 90:true != 60:true
        WeatherUpdateJob.ensureTaskScheduled(context, hasCurrentLocation = false)

        verify(exactly = 1) {
            wm.enqueueUniquePeriodicWork(
                "WeatherUpdate-auto",
                ExistingPeriodicWorkPolicy.UPDATE,
                any<PeriodicWorkRequest>()
            )
        }
        prefs.getString("periodic_signature", null) shouldBe "90:true"
    }

    @Test
    fun `auto worker returns success instead of retry when manual worker is already running`(): Unit = runBlocking {
        mockkStatic("org.breezyweather.common.extensions.WorkManagerExtensionsKt")
        val wm = mockk<WorkManager>(relaxed = true)
        coEvery { wm.isRunning("WeatherUpdate-manual") } returns true
        val context = mockk<Context>(relaxed = true) {
            every { applicationContext } returns this
            every { workManager } returns wm
        }
        val workerParams = mockk<WorkerParameters>(relaxed = true) {
            every { tags } returns setOf("WeatherUpdate", "WeatherUpdate-auto")
            every { inputData } returns Data.EMPTY
        }
        val job = WeatherUpdateJob(
            context = context,
            workerParams = workerParams,
            refreshHelper = mockk(relaxed = true),
            sourceManager = mockk(relaxed = true),
            locationRepository = mockk(relaxed = true),
            weatherRepository = mockk(relaxed = true),
            updateChecker = mockk(relaxed = true)
        )

        val result = job.doWork()

        result shouldBe ListenableWorker.Result.success()
    }

    @Test
    fun `auto worker skips widget and notification rebuilds when weather fetch is skipped and metadata unchanged`(): Unit = runBlocking {
        mockkStatic("org.breezyweather.common.extensions.WorkManagerExtensionsKt")
        mockkStatic("org.breezyweather.common.extensions.NetworkExtensionsKt")
        mockkStatic("org.breezyweather.common.extensions.NotificationExtensionsKt")
        mockkStatic(AppWidgetManager::class)
        mockkObject(SettingsManager.Companion)
        mockkObject(BreezyWeather.Companion)

        every { AppWidgetManager.getInstance(any()) } returns mockk(relaxed = true) {
            every { getAppWidgetIds(any()) } returns intArrayOf()
        }

        val breezyApp = mockk<BreezyWeather>(relaxed = true) {
            every { isGitHubUpdateCheckerEnabled } returns false
        }
        every { BreezyWeather.instance } returns breezyApp

        val nowMs = System.currentTimeMillis()
        val settings = mockk<SettingsManager>(relaxed = true) {
            every { weatherUpdateLastTimestamp } returns nowMs - 10 * 60_000L
            every { locationUpdateLastTimestamp } returns nowMs - 60 * 60_000L
            every { updateInterval } returns UpdateInterval.INTERVAL_1_30
            every { locationUpdateInterval } returns LocationUpdateInterval.INTERVAL_MANUAL
            every { isAppUpdateCheckEnabled } returns false
            every { isWidgetNotificationEnabled } returns false
        }
        val prefs = mockPrefs()
        val wm = mockk<WorkManager>(relaxed = true)
        coEvery { wm.isRunning("WeatherUpdate-manual") } returns false

        val context = mockk<Context>(relaxed = true) {
            every { applicationContext } returns this
            every { workManager } returns wm
            every { isOnline() } returns true
            every { getSharedPreferences("origin_background_sync_state", Context.MODE_PRIVATE) } returns prefs
        }
        every { context.notificationBuilder(any(), any<NotificationCompat.Builder.() -> Unit>()) } returns mockk(relaxed = true)
        every { context.notify(any(), any<Notification>()) } returns Unit
        every { context.cancelNotification(any()) } returns Unit
        every { SettingsManager.getInstance(context) } returns settings
        coEvery { any<CoroutineWorker>().setForegroundSafely() } returns Unit

        val location = Location(
            latitude = 38.7223,
            longitude = -9.1393,
            timeZone = TimeZone.getTimeZone("Europe/Lisbon"),
            city = "Lisbon",
            isCurrentPosition = true
        )
        val cachedWeather = Weather(base = Base())
        val locationRepo = mockk<LocationRepository>(relaxed = true) {
            coEvery { getXLocations(any()) } returns listOf(location)
        }
        val weatherRepo = mockk<WeatherRepository>(relaxed = true) {
            coEvery { getWeatherByLocationId(location.formattedId) } returns cachedWeather
        }
        val refreshHelper = mockk<RefreshHelper>(relaxed = true) {
            every { isBroadcastSourcesEnabled(context) } returns false
            coEvery { getLocation(context, any()) } answers {
                LocationResult(secondArg())
            }
        }
        val workerParams = mockk<WorkerParameters>(relaxed = true) {
            every { tags } returns setOf("WeatherUpdate", "WeatherUpdate-auto")
            every { inputData } returns Data.EMPTY
        }

        val job = WeatherUpdateJob(
            context = context,
            workerParams = workerParams,
            refreshHelper = refreshHelper,
            sourceManager = mockk(relaxed = true),
            locationRepository = locationRepo,
            weatherRepository = weatherRepo,
            updateChecker = mockk(relaxed = true)
        )

        val result = job.doWork()

        result shouldBe ListenableWorker.Result.success()
        coVerify(exactly = 0) { refreshHelper.getWeather(any(), any(), any(), any(), any()) }
        verify(exactly = 0) { refreshHelper.updateWidgetIfNecessary(any(), any()) }
        verify(exactly = 0) { refreshHelper.updateNotificationIfNecessary(any(), any()) }
        verify(exactly = 0) { refreshHelper.updateWallpaperIfNecessary(any()) }
    }
}
