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

package org.breezyweather.remoteviews.originos

import android.content.Context
import android.graphics.Bitmap
import android.widget.RemoteViews
import breezyweather.domain.location.model.Location
import breezyweather.domain.weather.model.Hourly
import breezyweather.domain.weather.model.Temperature
import breezyweather.domain.weather.model.Weather
import breezyweather.domain.weather.reference.WeatherCode
import io.kotest.matchers.types.shouldBeSameInstanceAs
import io.mockk.every
import io.mockk.mockk
import io.mockk.mockkStatic
import io.mockk.slot
import io.mockk.unmockkStatic
import io.mockk.verify
import org.breezyweather.R
import org.breezyweather.common.extensions.getHour
import org.breezyweather.ui.theme.resource.providers.ResourceProvider
import org.breezyweather.unit.temperature.Temperature.Companion.celsius
import org.breezyweather.unit.temperature.TemperatureUnit
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Test
import java.util.Date
import java.util.TimeZone

class OriginWidgetCanvasRendererTest {

    @AfterEach
    fun tearDown() {
        unmockkStatic("org.breezyweather.common.extensions.DateExtensionsKt")
    }

    @Test
    fun `bindHourlySlots reuses preRenderedIcons by exact Bitmap reference across widget sizes`() {
        mockkStatic("org.breezyweather.common.extensions.DateExtensionsKt")
        every { any<Date>().getHour(any(), any()) } returns "13:00"

        val context = mockk<Context>(relaxed = true) {
            every { getString(R.string.null_data_text) } returns "--"
            every { getString(R.string.origin_hourly_now) } returns "Now"
        }
        val provider = mockk<ResourceProvider>(relaxed = true)
        val nowMs = System.currentTimeMillis()
        val location = Location(
            latitude = 38.72,
            longitude = -9.14,
            timeZone = TimeZone.getTimeZone("Europe/Lisbon"),
            weather = Weather(
                hourlyForecast = listOf(
                    Hourly(
                        date = Date(nowMs + 10 * 60_000L),
                        weatherCode = WeatherCode.CLEAR,
                        temperature = Temperature(temperature = 21.0.celsius)
                    ),
                    Hourly(
                        date = Date(nowMs + 70 * 60_000L),
                        weatherCode = WeatherCode.CLOUDY,
                        temperature = Temperature(temperature = 19.0.celsius)
                    )
                )
            )
        )

        val sharedBitmap0 = mockk<Bitmap>()
        val sharedBitmap1 = mockk<Bitmap>()
        val preRenderedIcons = listOf<Bitmap?>(sharedBitmap0, sharedBitmap1)

        val viewsSizeA = mockk<RemoteViews>(relaxed = true)
        val viewsSizeB = mockk<RemoteViews>(relaxed = true)

        val timeIds = intArrayOf(101, 102)
        val iconIds = intArrayOf(201, 202)
        val tempIds = intArrayOf(301, 302)

        OriginWidgetCanvasRenderer.bindHourlySlots(
            views = viewsSizeA,
            context = context,
            provider = provider,
            location = location,
            unit = TemperatureUnit.CELSIUS,
            timeIds = timeIds,
            iconIds = iconIds,
            tempIds = tempIds,
            firstSlotNow = true,
            preRenderedIcons = preRenderedIcons
        )
        OriginWidgetCanvasRenderer.bindHourlySlots(
            views = viewsSizeB,
            context = context,
            provider = provider,
            location = location,
            unit = TemperatureUnit.CELSIUS,
            timeIds = timeIds,
            iconIds = iconIds,
            tempIds = tempIds,
            firstSlotNow = true,
            preRenderedIcons = preRenderedIcons
        )

        val boundA0 = slot<Bitmap>()
        val boundB0 = slot<Bitmap>()
        verify(exactly = 1) { viewsSizeA.setImageViewBitmap(201, capture(boundA0)) }
        verify(exactly = 1) { viewsSizeB.setImageViewBitmap(201, capture(boundB0)) }
        boundA0.captured shouldBeSameInstanceAs sharedBitmap0
        boundB0.captured shouldBeSameInstanceAs sharedBitmap0

        val boundA1 = slot<Bitmap>()
        val boundB1 = slot<Bitmap>()
        verify(exactly = 1) { viewsSizeA.setImageViewBitmap(202, capture(boundA1)) }
        verify(exactly = 1) { viewsSizeB.setImageViewBitmap(202, capture(boundB1)) }
        boundA1.captured shouldBeSameInstanceAs sharedBitmap1
        boundB1.captured shouldBeSameInstanceAs sharedBitmap1
    }
}
