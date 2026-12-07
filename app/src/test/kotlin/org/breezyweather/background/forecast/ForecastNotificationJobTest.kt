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

package org.breezyweather.background.forecast

import android.content.Context
import androidx.work.ListenableWorker
import breezyweather.data.location.LocationRepository
import breezyweather.data.weather.WeatherRepository
import breezyweather.domain.location.model.Location
import breezyweather.domain.weather.model.Weather
import io.kotest.matchers.shouldBe
import io.kotest.matchers.shouldNotBe
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import io.mockk.mockkStatic
import io.mockk.unmockkAll
import io.mockk.verify
import kotlinx.coroutines.DelicateCoroutinesApi
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.newSingleThreadContext
import kotlinx.coroutines.runBlocking
import org.breezyweather.common.extensions.cancelNotification
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Test
import java.util.Calendar
import java.util.TimeZone

class ForecastNotificationJobTest {

    @AfterEach
    fun tearDown() {
        unmockkAll()
    }

    private fun calendarInZone(
        zoneId: String,
        year: Int,
        month: Int,
        day: Int,
        hour: Int,
        minute: Int,
        second: Int = 0,
    ): Calendar {
        return Calendar.getInstance(TimeZone.getTimeZone(zoneId)).apply {
            set(Calendar.YEAR, year)
            set(Calendar.MONTH, month)
            set(Calendar.DAY_OF_MONTH, day)
            set(Calendar.HOUR_OF_DAY, hour)
            set(Calendar.MINUTE, minute)
            set(Calendar.SECOND, second)
            set(Calendar.MILLISECOND, 0)
        }
    }

    @Test
    fun `computeForecastAlarmDelayInMinutes returns 1440 on standard 24h day`() {
        val now = calendarInZone("America/New_York", 2026, Calendar.JANUARY, 15, 7, 0, 0)
        computeForecastAlarmDelayInMinutes("07:00", nextDay = true, now = now) shouldBe 1440L
    }

    @Test
    fun `computeForecastAlarmDelayInMinutes accounts for DST spring-forward 23h day`() {
        // US Eastern DST starts Sunday 2026-03-08 at 02:00 (01:59 -> 03:00)
        val now = calendarInZone("America/New_York", 2026, Calendar.MARCH, 7, 7, 0, 0)
        computeForecastAlarmDelayInMinutes("07:00", nextDay = true, now = now) shouldBe 1380L
    }

    @Test
    fun `computeForecastAlarmDelayInMinutes accounts for DST fall-back 25h day`() {
        // US Eastern DST ends Sunday 2026-11-01 at 02:00 (01:59 -> 01:00)
        val now = calendarInZone("America/New_York", 2026, Calendar.OCTOBER, 31, 7, 0, 0)
        computeForecastAlarmDelayInMinutes("07:00", nextDay = true, now = now) shouldBe 1500L
    }

    @Test
    fun `computeForecastAlarmDelayInMinutes schedules same day or next day when nextDay is false`() {
        val beforeTarget = calendarInZone("UTC", 2026, Calendar.MAY, 10, 6, 30, 0)
        computeForecastAlarmDelayInMinutes("07:00", nextDay = false, now = beforeTarget) shouldBe 30L

        val afterTarget = calendarInZone("UTC", 2026, Calendar.MAY, 10, 7, 0, 30)
        computeForecastAlarmDelayInMinutes("07:00", nextDay = false, now = afterTarget) shouldBe 1440L
    }

    @OptIn(DelicateCoroutinesApi::class, ExperimentalCoroutinesApi::class)
    @Test
    fun `executeForecastNotificationWork runs DB and notification work on IO dispatcher`() {
        mockkStatic("org.breezyweather.common.extensions.NotificationExtensionsKt")
        val context = mockk<Context>(relaxed = true)
        every { context.cancelNotification(any()) } returns Unit

        val location = Location(latitude = 38.7223, longitude = -9.1393)
        val weather = Weather()

        var dbReadThread: String? = null
        val locationRepository = mockk<LocationRepository> {
            coEvery { getFirstLocation(withParameters = false) } answers {
                dbReadThread = Thread.currentThread().name
                location
            }
        }
        val weatherRepository = mockk<WeatherRepository> {
            coEvery {
                getWeatherByLocationId(
                    location.formattedId,
                    withDaily = true,
                    withHourly = false,
                    withMinutely = false,
                    withAlerts = false,
                    withNormals = false
                )
            } returns weather
        }
        val notifier = mockk<ForecastNotificationNotifier>(relaxed = true)
        var rescheduled = false

        val fakeMain = newSingleThreadContext("FakeMainThread")
        try {
            val result = runBlocking(fakeMain) {
                executeForecastNotificationWork(
                    context = context,
                    locationRepository = locationRepository,
                    weatherRepository = weatherRepository,
                    notifier = notifier,
                    today = true,
                    isEnabled = true,
                    updatingNotificationId = 999,
                    rescheduleNextDay = { rescheduled = true }
                )
            }

            result shouldBe ListenableWorker.Result.success()
            dbReadThread shouldNotBe null
            dbReadThread!!.startsWith("FakeMainThread") shouldBe false
            rescheduled shouldBe true

            coVerify(exactly = 1) { locationRepository.getFirstLocation(withParameters = false) }
            verify(exactly = 1) { notifier.showComplete(location.copy(weather = weather), today = true) }
            verify(exactly = 1) { context.cancelNotification(999) }
        } finally {
            fakeMain.close()
        }
    }
}
