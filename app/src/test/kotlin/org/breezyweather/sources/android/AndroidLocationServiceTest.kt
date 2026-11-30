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

package org.breezyweather.sources.android

import android.content.Context
import android.content.pm.PackageManager
import android.location.Location
import android.location.LocationManager
import android.os.Looper
import androidx.core.content.ContextCompat
import androidx.core.location.LocationListenerCompat
import androidx.core.location.LocationManagerCompat
import androidx.core.location.LocationRequestCompat
import io.kotest.matchers.collections.shouldHaveSize
import io.kotest.matchers.shouldBe
import io.kotest.matchers.types.shouldNotBeSameInstanceAs
import io.mockk.every
import io.mockk.mockk
import io.mockk.mockkStatic
import io.mockk.unmockkStatic
import io.mockk.verify
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Test

class AndroidLocationServiceTest {

    @AfterEach
    fun tearDown() {
        unmockkStatic(ContextCompat::class)
        unmockkStatic(LocationManagerCompat::class)
        unmockkStatic(Looper::class)
    }

    @Test
    fun `concurrent location requests use isolated listeners and dispose independently`() {
        mockkStatic(ContextCompat::class)
        mockkStatic(LocationManagerCompat::class)
        mockkStatic(Looper::class)

        val mainLooper = mockk<Looper>(relaxed = true)
        every { Looper.getMainLooper() } returns mainLooper

        val locationManager = mockk<LocationManager>(relaxed = true) {
            every { allProviders } returns listOf(LocationManager.NETWORK_PROVIDER)
            every { getLastKnownLocation(any()) } returns null
        }

        val appContext = mockk<Context>(relaxed = true) {
            every { getSystemService(Context.LOCATION_SERVICE) } returns locationManager
        }
        val context = mockk<Context>(relaxed = true) {
            every { applicationContext } returns appContext
        }
        every { ContextCompat.checkSelfPermission(any(), any()) } returns PackageManager.PERMISSION_GRANTED
        every { LocationManagerCompat.isLocationEnabled(locationManager) } returns true

        val capturedListeners = mutableListOf<LocationListenerCompat>()
        every {
            LocationManagerCompat.requestLocationUpdates(
                locationManager,
                any<String>(),
                any<LocationRequestCompat>(),
                capture(capturedListeners),
                any<Looper>()
            )
        } returns Unit

        val service = AndroidLocationService()

        val obs1 = service.requestLocation(context).test()
        val deadline1 = System.currentTimeMillis() + 2_000L
        while (capturedListeners.size < 1 && System.currentTimeMillis() < deadline1) {
            Thread.sleep(10)
        }
        capturedListeners shouldHaveSize 1

        val obs2 = service.requestLocation(context).test()
        val deadline2 = System.currentTimeMillis() + 2_000L
        while (capturedListeners.size < 2 && System.currentTimeMillis() < deadline2) {
            Thread.sleep(10)
        }

        capturedListeners shouldHaveSize 2
        val listener1 = capturedListeners[0]
        val listener2 = capturedListeners[1]
        listener1 shouldNotBeSameInstanceAs listener2

        // Disposing the first request must remove only listener1, keeping listener2 active
        obs1.dispose()
        val disposeDeadline = System.currentTimeMillis() + 2_000L
        while (System.currentTimeMillis() < disposeDeadline) {
            try {
                verify(atLeast = 1) { locationManager.removeUpdates(listener1) }
                break
            } catch (_: AssertionError) {
                Thread.sleep(10)
            }
        }
        verify(exactly = 0) { locationManager.removeUpdates(listener2) }

        // Second listener still delivers its location cleanly
        val mockLoc = mockk<Location> {
            every { latitude } returns 38.7223
            every { longitude } returns -9.1393
        }
        listener2.onLocationChanged(mockLoc)
        obs2.awaitCount(1)
        obs2.values().single().latitude shouldBe 38.7223
        obs2.values().single().longitude shouldBe -9.1393
        obs2.dispose()
    }
}
