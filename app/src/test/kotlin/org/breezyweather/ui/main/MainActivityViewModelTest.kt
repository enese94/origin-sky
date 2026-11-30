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

package org.breezyweather.ui.main

import android.app.Application
import android.os.Looper
import androidx.lifecycle.SavedStateHandle
import breezyweather.data.location.LocationRepository
import breezyweather.data.weather.WeatherRepository
import breezyweather.domain.location.model.Location
import io.kotest.matchers.shouldBe
import io.mockk.coEvery
import io.mockk.every
import io.mockk.mockk
import io.mockk.mockkObject
import io.mockk.mockkStatic
import io.mockk.unmockkAll
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import kotlinx.coroutines.withTimeout
import org.breezyweather.background.updater.AppUpdateChecker
import org.breezyweather.common.options.UpdateInterval
import org.breezyweather.domain.settings.CurrentLocationStore
import org.breezyweather.domain.settings.SettingsManager
import org.breezyweather.sources.RefreshHelper
import org.breezyweather.sources.SourceManager
import org.breezyweather.ui.main.utils.StatementManager
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import java.util.TimeZone

@OptIn(ExperimentalCoroutinesApi::class)
class MainActivityViewModelTest {

    private lateinit var application: Application
    private lateinit var statementManager: StatementManager
    private lateinit var refreshHelper: RefreshHelper
    private lateinit var sourceManager: SourceManager
    private lateinit var locationRepository: LocationRepository
    private lateinit var weatherRepository: WeatherRepository
    private lateinit var currentLocationStore: CurrentLocationStore
    private lateinit var updateChecker: AppUpdateChecker

    @BeforeEach
    fun setUp() {
        Dispatchers.setMain(UnconfinedTestDispatcher())

        mockkStatic(Looper::class)
        val mainLooper = mockk<Looper>(relaxed = true)
        val fakeMainThread = Thread("fake-main-looper")
        every { Looper.getMainLooper() } returns mainLooper
        every { mainLooper.thread } returns fakeMainThread

        application = mockk(relaxed = true)
        statementManager = mockk(relaxed = true)
        refreshHelper = mockk(relaxed = true)
        sourceManager = mockk(relaxed = true)
        locationRepository = mockk(relaxed = true)
        weatherRepository = mockk(relaxed = true)
        currentLocationStore = mockk(relaxed = true)
        updateChecker = mockk(relaxed = true)

        val settingsManager = mockk<SettingsManager>(relaxed = true)
        every { settingsManager.updateInterval } returns UpdateInterval.INTERVAL_1_30
        mockkObject(SettingsManager)
        every { SettingsManager.getInstance(any()) } returns settingsManager

        coEvery { weatherRepository.getWeatherByLocationId(any()) } returns null
    }

    @AfterEach
    fun tearDown() {
        unmockkAll()
        Dispatchers.resetMain()
    }

    private fun createViewModel(
        savedStateHandle: SavedStateHandle = SavedStateHandle(),
    ): MainActivityViewModel = MainActivityViewModel(
        application = application,
        savedStateHandle = savedStateHandle,
        statementManager = statementManager,
        refreshHelper = refreshHelper,
        sourceManager = sourceManager,
        locationRepository = locationRepository,
        weatherRepository = weatherRepository,
        currentLocationStore = currentLocationStore,
        updateChecker = updateChecker
    )

    private fun location(city: String, lat: Double, lon: Double): Location = Location(
        city = city,
        latitude = lat,
        longitude = lon,
        timeZone = TimeZone.getTimeZone("Europe/Lisbon"),
        forecastSource = "openmeteo"
    )

    private fun awaitInitialLoad(viewModel: MainActivityViewModel) {
        runBlocking {
            withTimeout(5_000L) {
                viewModel.isInitialLocationsLoaded.first { it }
            }
        }
    }

    @Test
    fun `init restores location from SavedStateHandle when formattedId is null`() {
        val lisbon = location("Lisbon", 38.72, -9.14)
        val porto = location("Porto", 41.15, -8.61)
        coEvery { locationRepository.getAllLocations() } returns listOf(lisbon, porto)

        val savedStateHandle = SavedStateHandle(mapOf("formatted_id" to porto.formattedId))
        val viewModel = createViewModel(savedStateHandle)

        viewModel.isInitialLocationsLoaded.value shouldBe false
        viewModel.init(formattedId = null)
        awaitInitialLoad(viewModel)

        viewModel.initCompleted.value shouldBe true
        viewModel.isInitialLocationsLoaded.value shouldBe true
        viewModel.currentLocation.value?.location?.formattedId shouldBe porto.formattedId
        viewModel.indicator.value shouldBe Indicator(total = 2, index = 1)
        savedStateHandle.get<String>("formatted_id") shouldBe porto.formattedId
    }

    @Test
    fun `init prefers explicit formattedId over SavedStateHandle and persists it`() {
        val lisbon = location("Lisbon", 38.72, -9.14)
        val porto = location("Porto", 41.15, -8.61)
        coEvery { locationRepository.getAllLocations() } returns listOf(lisbon, porto)

        val savedStateHandle = SavedStateHandle(mapOf("formatted_id" to porto.formattedId))
        val viewModel = createViewModel(savedStateHandle)

        viewModel.init(formattedId = lisbon.formattedId)
        awaitInitialLoad(viewModel)

        viewModel.currentLocation.value?.location?.formattedId shouldBe lisbon.formattedId
        viewModel.indicator.value shouldBe Indicator(total = 2, index = 0)
        savedStateHandle.get<String>("formatted_id") shouldBe lisbon.formattedId
    }

    @Test
    fun `offsetLocation with empty list returns false without division by zero`() {
        coEvery { locationRepository.getAllLocations() } returns emptyList()

        val viewModel = createViewModel()
        viewModel.init()
        awaitInitialLoad(viewModel)

        viewModel.validLocationList.value shouldBe emptyList()
        viewModel.currentLocation.value shouldBe null
        viewModel.offsetLocation(1) shouldBe false
        viewModel.offsetLocation(-1) shouldBe false
    }

    @Test
    fun `offsetLocation wraps around and updates indicator and SavedStateHandle`() {
        val lisbon = location("Lisbon", 38.72, -9.14)
        val porto = location("Porto", 41.15, -8.61)
        val faro = location("Faro", 37.02, -7.93)
        coEvery { locationRepository.getAllLocations() } returns listOf(lisbon, porto, faro)

        val savedStateHandle = SavedStateHandle()
        val viewModel = createViewModel(savedStateHandle)
        viewModel.init()
        awaitInitialLoad(viewModel)

        viewModel.offsetLocation(-1) shouldBe true
        viewModel.currentLocation.value?.location?.formattedId shouldBe faro.formattedId
        viewModel.indicator.value shouldBe Indicator(total = 3, index = 2)
        savedStateHandle.get<String>("formatted_id") shouldBe faro.formattedId

        viewModel.offsetLocation(1) shouldBe true
        viewModel.currentLocation.value?.location?.formattedId shouldBe lisbon.formattedId
        viewModel.indicator.value shouldBe Indicator(total = 3, index = 0)
        savedStateHandle.get<String>("formatted_id") shouldBe lisbon.formattedId
    }
}
