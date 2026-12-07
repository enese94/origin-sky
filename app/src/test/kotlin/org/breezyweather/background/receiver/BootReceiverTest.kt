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

package org.breezyweather.background.receiver

import android.content.Context
import breezyweather.data.location.LocationRepository
import breezyweather.domain.location.model.Location
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import io.mockk.mockkObject
import io.mockk.unmockkAll
import io.mockk.verify
import kotlinx.coroutines.runBlocking
import org.breezyweather.background.weather.WeatherUpdateJob
import org.breezyweather.remoteviews.presenters.notification.WidgetNotificationIMP
import org.breezyweather.sources.RefreshHelper
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Test

class BootReceiverTest {

    @AfterEach
    fun tearDown() {
        unmockkAll()
    }

    private fun runBootReceiverTest(locations: List<Location>, expectedHasCurrentLocation: Boolean) = runBlocking {
        mockkObject(WeatherUpdateJob.Companion)
        mockkObject(WidgetNotificationIMP)
        every { WeatherUpdateJob.setupTask(any(), any()) } returns Unit
        every { WidgetNotificationIMP.isEnabled(any()) } returns false

        val locationRepo = mockk<LocationRepository> {
            coEvery { getAllLocations(withParameters = false) } returns locations
        }
        val refreshHelper = mockk<RefreshHelper>(relaxed = true)
        val context = mockk<Context>(relaxed = true)

        val receiver = BootReceiver().apply {
            this.locationRepository = locationRepo
            this.refreshHelper = refreshHelper
        }

        receiver.handleBootOrUpgrade(context)

        verify(exactly = 1) {
            WeatherUpdateJob.setupTask(context, hasCurrentLocation = expectedHasCurrentLocation)
        }
        coVerify(exactly = 1) {
            locationRepo.getAllLocations(withParameters = false)
            refreshHelper.updateWidgetIfNecessary(context)
        }
    }

    @Test
    fun `BootReceiver passes hasCurrentLocation false when only fixed cities exist`() {
        runBootReceiverTest(
            locations = listOf(Location(latitude = 38.7223, longitude = -9.1393, isCurrentPosition = false)),
            expectedHasCurrentLocation = false
        )
    }

    @Test
    fun `BootReceiver passes hasCurrentLocation true when a current position location exists`() {
        runBootReceiverTest(
            locations = listOf(Location(isCurrentPosition = true)),
            expectedHasCurrentLocation = true
        )
    }
}
