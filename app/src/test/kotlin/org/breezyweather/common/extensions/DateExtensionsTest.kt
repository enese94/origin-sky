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

package org.breezyweather.common.extensions

import breezyweather.domain.location.model.Location
import breezyweather.domain.weather.reference.Month
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import java.util.Date
import java.util.TimeZone
import java.util.concurrent.Callable
import java.util.concurrent.Executors

class DateExtensionsTest {

    @Test
    fun `getIsoFormattedDate and getCalendarMonth respect location timezone accurately`() {
        // 2026-01-01T01:30:00Z -> still 2025-12-31 in America/New_York, already 2026-01-01 in Asia/Tokyo
        val instant = Date(1767231000000L)
        val newYork = Location(timeZone = TimeZone.getTimeZone("America/New_York"))
        val tokyo = Location(timeZone = TimeZone.getTimeZone("Asia/Tokyo"))

        assertEquals("2025-12-31", instant.getIsoFormattedDate(newYork))
        assertEquals(Month.DECEMBER, instant.getCalendarMonth(newYork))

        assertEquals("2026-01-01", instant.getIsoFormattedDate(tokyo))
        assertEquals(Month.JANUARY, instant.getCalendarMonth(tokyo))
    }

    @Test
    fun `threadLocal calendar helpers are thread-safe across concurrent timezones`() {
        val instant = Date(1767231000000L)
        val newYork = Location(timeZone = TimeZone.getTimeZone("America/New_York"))
        val tokyo = Location(timeZone = TimeZone.getTimeZone("Asia/Tokyo"))
        val pool = Executors.newFixedThreadPool(4)
        try {
            val tasks = (0 until 40).map { idx ->
                Callable {
                    val useNy = idx % 2 == 0
                    val loc = if (useNy) newYork else tokyo
                    val expectedIso = if (useNy) "2025-12-31" else "2026-01-01"
                    val expectedMonth = if (useNy) Month.DECEMBER else Month.JANUARY
                    repeat(50) {
                        assertEquals(expectedIso, instant.getIsoFormattedDate(loc))
                        assertEquals(expectedMonth, instant.getCalendarMonth(loc))
                    }
                }
            }
            pool.invokeAll(tasks).forEach { it.get() }
        } finally {
            pool.shutdownNow()
        }
    }
}
