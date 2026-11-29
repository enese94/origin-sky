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

package org.breezyweather.remoteviews.presenters

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import breezyweather.domain.location.model.Location
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import java.util.TimeZone

/**
 * Instrumented test for HourlyTrendWidgetIMP.
 * Tests widget RemoteViews generation on device/emulator.
 */
@RunWith(AndroidJUnit4::class)
class HourlyTrendWidgetIMPInstrumentedTest {

    private val context: Context = ApplicationProvider.getApplicationContext()

    @Test
    fun hourlyTrendWidget_getRemoteViews_returnsNonNull() = runTest {
        val location = createTestLocation()
        val views = HourlyTrendWidgetIMP.getRemoteViews(
            context = context,
            location = location,
            width = 400,
            cardStyle = "auto",
            cardAlpha = 100
        )
        assertNotNull(views)
        assertTrue(views.layoutId != 0)
    }

    @Test
    fun hourlyTrendWidget_updateWidgetView_doesNotCrash() = runTest {
        val location = createTestLocation()
        // Should not throw exception
        HourlyTrendWidgetIMP.updateWidgetView(context, location)
    }

    private fun createTestLocation(): Location {
        return Location(
            latitude = 0.0,
            longitude = 0.0,
            timeZone = TimeZone.getDefault(),
            city = "Test Location",
            isCurrentPosition = false,
            weather = null
        )
    }
}
