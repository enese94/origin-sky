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

package org.breezyweather

import breezyweather.domain.location.model.Location
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import java.util.TimeZone

class LocationTest {

    @Test
    fun `formattedId returns CURRENT_POSITION_ID for current position and coordinates with source otherwise`() {
        val current = Location(
            latitude = 38.7223,
            longitude = -9.1393,
            forecastSource = "openmeteo",
            isCurrentPosition = true
        )
        assertEquals(Location.CURRENT_POSITION_ID, current.formattedId)

        val fixed = Location(
            latitude = 38.7223,
            longitude = -9.1393,
            forecastSource = "openmeteo",
            isCurrentPosition = false
        )
        assertEquals("38.722300&-9.139300&openmeteo", fixed.formattedId)
    }

    @Test
    fun `isUsable and isTimeZoneInvalid reflect coordinates and timezone state`() {
        val zeroCoords = Location()
        assertFalse(zeroCoords.isUsable)
        assertTrue(zeroCoords.isTimeZoneInvalid)

        val lisbon = Location(
            latitude = 38.7223,
            longitude = -9.1393,
            timeZone = TimeZone.getTimeZone("Europe/Lisbon")
        )
        assertTrue(lisbon.isUsable)
        assertFalse(lisbon.isTimeZoneInvalid)
    }

    @Test
    fun `hasValidCountryCode validates two-letter ISO codes`() {
        assertTrue(Location(countryCode = "PT").hasValidCountryCode)
        assertTrue(Location(countryCode = "us").hasValidCountryCode)
        assertFalse(Location(countryCode = null).hasValidCountryCode)
        assertFalse(Location(countryCode = "").hasValidCountryCode)
        assertFalse(Location(countryCode = "PRT").hasValidCountryCode)
        assertFalse(Location(countryCode = "12").hasValidCountryCode)
    }
}
