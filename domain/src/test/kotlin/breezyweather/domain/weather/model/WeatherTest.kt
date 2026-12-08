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

package breezyweather.domain.weather.model

import breezyweather.domain.weather.reference.AlertSeverity
import org.breezyweather.unit.precipitation.Precipitation.Companion.micrometers
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNotNull
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Test
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.ObjectInputStream
import java.io.ObjectOutputStream
import java.util.Date
import kotlin.time.Duration.Companion.days
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.minutes

class WeatherTest {

    @Test
    fun `lazy forecast filters preserve exact time-window semantics and equality`() {
        val now = System.currentTimeMillis()
        val pastHour = Hourly(date = Date(now - 2.hours.inWholeMilliseconds))
        val currentHour = Hourly(date = Date(now - 20.minutes.inWholeMilliseconds))
        val futureHour12 = Hourly(date = Date(now + 12.hours.inWholeMilliseconds))
        val futureHour30 = Hourly(date = Date(now + 30.hours.inWholeMilliseconds))

        val twoDaysAgo = Daily(date = Date(now - 2.days.inWholeMilliseconds))
        val todayDaily = Daily(date = Date(now - 2.hours.inWholeMilliseconds))
        val tomorrowDaily = Daily(date = Date(now + 1.days.inWholeMilliseconds))

        val expiredAlert = Alert(
            alertId = "expired",
            startDate = Date(now - 3.hours.inWholeMilliseconds),
            endDate = Date(now - 1.hours.inWholeMilliseconds),
            severity = AlertSeverity.MINOR,
            color = Alert.colorFromSeverity(AlertSeverity.MINOR)
        )
        val activeAlert = Alert(
            alertId = "active",
            startDate = Date(now - 1.hours.inWholeMilliseconds),
            endDate = Date(now + 2.hours.inWholeMilliseconds),
            severity = AlertSeverity.SEVERE,
            color = Alert.colorFromSeverity(AlertSeverity.SEVERE)
        )
        val openEndedAlert = Alert(
            alertId = "open",
            startDate = null,
            endDate = null,
            severity = AlertSeverity.MODERATE,
            color = Alert.colorFromSeverity(AlertSeverity.MODERATE)
        )

        val weather = Weather(
            dailyForecast = listOf(twoDaysAgo, todayDaily, tomorrowDaily),
            hourlyForecast = listOf(pastHour, currentHour, futureHour12, futureHour30),
            alertList = listOf(expiredAlert, activeAlert, openEndedAlert)
        )

        assertEquals(listOf(currentHour, futureHour12), weather.nextHourlyForecast)
        assertEquals(listOf(currentHour, futureHour12, futureHour30), weather.fullNextHourlyForecast)
        assertEquals(1, weather.todayIndex)
        assertEquals(todayDaily, weather.today)
        assertEquals(tomorrowDaily, weather.tomorrow)
        assertEquals(listOf(todayDaily, tomorrowDaily), weather.dailyForecastStartingToday)
        assertEquals(listOf(activeAlert, openEndedAlert), weather.currentAlertList)

        val copy = weather.copy()
        assertEquals(weather, copy)
        assertEquals(weather.hashCode(), copy.hashCode())
    }

    @Test
    fun `empty weather returns empty lazy lists and null todayIndex`() {
        val weather = Weather()
        assertEquals(emptyList<Hourly>(), weather.nextHourlyForecast)
        assertEquals(emptyList<Hourly>(), weather.fullNextHourlyForecast)
        assertNull(weather.todayIndex)
        assertNull(weather.today)
        assertNull(weather.tomorrow)
        assertEquals(emptyList<Daily>(), weather.dailyForecastStartingToday)
        assertEquals(emptyList<Alert>(), weather.currentAlertList)
    }

    @Test
    fun `minutelyForecastBy5Minutes averages 1-minute intervals cleanly`() {
        val baseTime = System.currentTimeMillis()
        val oneMinEntries = (0 until 5).map { idx ->
            Minutely(
                date = Date(baseTime + idx.minutes.inWholeMilliseconds),
                minuteInterval = 1,
                precipitationIntensity = ((idx + 1) * 100.0).micrometers
            )
        }
        val weather = Weather(minutelyForecast = oneMinEntries)
        val aggregated = weather.minutelyForecastBy5Minutes
        assertEquals(1, aggregated.size)
        assertEquals(5, aggregated[0].minuteInterval)
        assertEquals(300.0, aggregated[0].precipitationIntensity?.inMicrometers)
    }

    @Test
    fun `weather with lazy delegates survives Java serialization round-trip`() {
        val now = System.currentTimeMillis()
        val weather = Weather(
            dailyForecast = listOf(Daily(date = Date(now))),
            hourlyForecast = listOf(Hourly(date = Date(now + 1.hours.inWholeMilliseconds)))
        )

        val baos = ByteArrayOutputStream()
        ObjectOutputStream(baos).use { it.writeObject(weather) }
        val restored = ObjectInputStream(ByteArrayInputStream(baos.toByteArray())).use {
            it.readObject() as Weather
        }

        assertEquals(weather, restored)
        assertNotNull(restored.today)
        assertEquals(1, restored.nextHourlyForecast.size)
    }
}
