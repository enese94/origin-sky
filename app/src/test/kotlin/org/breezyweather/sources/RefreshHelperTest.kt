/*
 * This file is part of Breezy Weather.
 *
 * Breezy Weather is free software: you can redistribute it and/or modify it
 * under the terms of the GNU Lesser General Public License as published by the
 * Free Software Foundation, version 3 of the License.
 *
 * Breezy Weather is distributed in the hope that it will be useful, but
 * WITHOUT ANY WARRANTY; without even the implied warranty of MERCHANTABILITY
 * or FITNESS FOR A PARTICULAR PURPOSE. See the GNU Lesser General Public License
 * for more details.
 *
 * You should have received a copy of the GNU Lesser General Public License
 * along with Breezy Weather. If not, see <https://www.gnu.org/licenses/>.
 */

package org.breezyweather.sources

import android.content.Context
import breezyweather.data.location.LocationRepository
import breezyweather.data.weather.WeatherRepository
import breezyweather.domain.location.model.Location
import breezyweather.domain.source.SourceContinent
import breezyweather.domain.source.SourceFeature
import breezyweather.domain.weather.model.Base
import breezyweather.domain.weather.model.Daily
import breezyweather.domain.weather.model.Hourly
import breezyweather.domain.weather.model.Weather
import breezyweather.domain.weather.wrappers.DailyWrapper
import breezyweather.domain.weather.wrappers.HourlyWrapper
import breezyweather.domain.weather.wrappers.TemperatureWrapper
import breezyweather.domain.weather.wrappers.WeatherWrapper
import io.kotest.matchers.collections.shouldBeEmpty
import io.kotest.matchers.collections.shouldHaveSize
import io.kotest.matchers.shouldBe
import io.kotest.matchers.shouldNotBe
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import io.mockk.mockkObject
import io.mockk.mockkStatic
import io.mockk.unmockkAll
import io.reactivex.rxjava3.core.Observable
import kotlinx.coroutines.test.runTest
import org.breezyweather.BreezyWeather
import org.breezyweather.common.extensions.isOnline
import org.breezyweather.common.source.HttpSource
import org.breezyweather.common.source.WeatherSource
import org.breezyweather.domain.settings.CurrentLocationStore
import org.breezyweather.domain.settings.SettingsManager
import org.breezyweather.ui.main.utils.RefreshErrorType
import org.breezyweather.unit.temperature.Temperature.Companion.celsius
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import java.util.Date
import java.util.TimeZone

class RefreshHelperTest {

    private lateinit var context: Context
    private lateinit var sourceManager: SourceManager
    private lateinit var locationRepository: LocationRepository
    private lateinit var weatherRepository: WeatherRepository
    private lateinit var currentLocationStore: CurrentLocationStore
    private lateinit var refreshHelper: RefreshHelper

    private class FakeHttpWeatherSource(
        override val id: String = "fakeweather",
        private val responseProvider: () -> WeatherWrapper = {
            val now = Date()
            WeatherWrapper(
                dailyForecast = listOf(DailyWrapper(date = now)),
                hourlyForecast = listOf(
                    HourlyWrapper(
                        date = now,
                        temperature = TemperatureWrapper(temperature = 20.0.celsius)
                    )
                )
            )
        },
    ) : HttpSource(), WeatherSource {
        var requestCount = 0

        override val name = "Fake Weather"
        override val continent = SourceContinent.WORLDWIDE
        override val privacyPolicyUrl = "https://example.com/privacy"
        override val supportedFeatures = mapOf(SourceFeature.FORECAST to name)

        override fun requestWeather(
            context: Context,
            location: Location,
            requestedFeatures: List<SourceFeature>,
        ): Observable<WeatherWrapper> {
            requestCount++
            return Observable.just(responseProvider())
        }
    }

    @BeforeEach
    fun setUp() {
        context = mockk(relaxed = true)
        sourceManager = mockk(relaxed = true)
        locationRepository = mockk(relaxed = true)
        weatherRepository = mockk(relaxed = true)
        currentLocationStore = mockk(relaxed = true)

        mockkStatic("org.breezyweather.common.extensions.NetworkExtensionsKt")
        every { context.isOnline() } returns true

        mockkObject(SettingsManager.Companion)
        every { SettingsManager.getInstance(any()) } returns mockk(relaxed = true) {
            every { languageUpdateLastTimestamp } returns 0L
        }

        mockkObject(BreezyWeather.Companion)
        every { BreezyWeather.instance } returns mockk(relaxed = true) {
            every { debugMode } returns false
            every { resources } returns mockk(relaxed = true) {
                every { getStringArray(any()) } returns Array(16) { "Clear" }
            }
        }

        coEvery { locationRepository.update(any(), any()) } returns true
        coEvery { locationRepository.insertParameters(any(), any()) } returns Unit
        coEvery { weatherRepository.insert(any(), any()) } returns Unit

        refreshHelper = RefreshHelper(
            sourceManager = sourceManager,
            locationRepository = locationRepository,
            weatherRepository = weatherRepository,
            currentLocationStore = currentLocationStore
        )
    }

    @AfterEach
    fun tearDown() {
        unmockkAll()
    }

    private fun sampleLocation(
        forecastUpdateTime: Date,
        refreshTime: Date = forecastUpdateTime,
        alertSource: String? = null,
    ): Location {
        val now = Date()
        return Location(
            latitude = 38.7223,
            longitude = -9.1393,
            timeZone = TimeZone.getTimeZone("Europe/Lisbon"),
            city = "Lisbon",
            country = "Portugal",
            countryCode = "PT",
            forecastSource = "fakeweather",
            alertSource = alertSource,
            weather = Weather(
                base = Base(
                    refreshTime = refreshTime,
                    forecastUpdateTime = forecastUpdateTime
                ),
                dailyForecast = listOf(Daily(date = now)),
                hourlyForecast = listOf(Hourly(date = now))
            )
        )
    }

    @Test
    fun `cache hit fast-path skips source calls, conversion, and DB rewrites`() = runTest {
        val source = FakeHttpWeatherSource()
        every { sourceManager.getWeatherSource("fakeweather") } returns source

        val oldTime = Date(System.currentTimeMillis() - 60_000L) // 1 min ago (< 5 min WAIT_MAIN)
        val location = sampleLocation(forecastUpdateTime = oldTime, refreshTime = oldTime)

        val result = refreshHelper.getWeather(
            context = context,
            location = location,
            coordinatesChanged = false,
            ignoreCaching = false,
            persist = true
        )

        result.errors.shouldBeEmpty()
        result.weather shouldNotBe null
        result.weather!!.dailyForecast shouldHaveSize 1
        result.weather.base.forecastUpdateTime shouldBe oldTime
        (result.weather.base.refreshTime!!.time >= oldTime.time) shouldBe true

        source.requestCount shouldBe 0
        coVerify(exactly = 0) { locationRepository.insertParameters(any(), any()) }
        coVerify(exactly = 0) { weatherRepository.insert(any(), any()) }
    }

    @Test
    fun `stale cache fetches from source and persists to DB`() = runTest {
        val source = FakeHttpWeatherSource()
        every { sourceManager.getWeatherSource("fakeweather") } returns source

        val staleTime = Date(System.currentTimeMillis() - 2 * 3_600_000L) // 2 hours ago
        val location = sampleLocation(forecastUpdateTime = staleTime)

        val result = refreshHelper.getWeather(
            context = context,
            location = location,
            coordinatesChanged = false,
            ignoreCaching = false,
            persist = true
        )

        result.errors.shouldBeEmpty()
        source.requestCount shouldBe 1
        coVerify(exactly = 1) { locationRepository.insertParameters(any(), any()) }
        coVerify(exactly = 1) { weatherRepository.insert(any(), any()) }
    }

    @Test
    fun `ignoreCaching bypasses fast-path even when cache is fresh`() = runTest {
        val source = FakeHttpWeatherSource()
        every { sourceManager.getWeatherSource("fakeweather") } returns source

        val freshTime = Date(System.currentTimeMillis() - 30_000L)
        val location = sampleLocation(forecastUpdateTime = freshTime)

        val result = refreshHelper.getWeather(
            context = context,
            location = location,
            coordinatesChanged = false,
            ignoreCaching = true,
            persist = true
        )

        result.errors.shouldBeEmpty()
        source.requestCount shouldBe 1
        coVerify(exactly = 1) { weatherRepository.insert(any(), any()) }
    }

    @Test
    fun `coordinatesChanged bypasses fast-path even when cache is fresh`() = runTest {
        val source = FakeHttpWeatherSource()
        every { sourceManager.getWeatherSource("fakeweather") } returns source

        val freshTime = Date(System.currentTimeMillis() - 30_000L)
        val location = sampleLocation(forecastUpdateTime = freshTime)

        val result = refreshHelper.getWeather(
            context = context,
            location = location,
            coordinatesChanged = true,
            ignoreCaching = false,
            persist = true
        )

        result.errors.shouldBeEmpty()
        source.requestCount shouldBe 0
        coVerify(exactly = 1) { locationRepository.insertParameters(any(), any()) }
        coVerify(exactly = 1) { weatherRepository.insert(any(), any()) }
    }

    @Test
    fun `source error bypasses fast-path and surfaces error`() = runTest {
        val source = FakeHttpWeatherSource()
        every { sourceManager.getWeatherSource("fakeweather") } returns source
        every { sourceManager.getWeatherSource("missing_alerts") } returns null

        val freshTime = Date(System.currentTimeMillis() - 30_000L)
        val location = sampleLocation(
            forecastUpdateTime = freshTime,
            alertSource = "missing_alerts"
        )

        val result = refreshHelper.getWeather(
            context = context,
            location = location,
            coordinatesChanged = false,
            ignoreCaching = false,
            persist = true
        )

        result.errors shouldHaveSize 1
        result.errors.first().error shouldBe RefreshErrorType.SOURCE_NOT_INSTALLED
        coVerify(exactly = 1) { weatherRepository.insert(any(), any()) }
    }
}
