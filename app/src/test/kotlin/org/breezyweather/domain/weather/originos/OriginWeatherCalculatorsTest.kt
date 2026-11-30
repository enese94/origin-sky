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

package org.breezyweather.domain.weather.originos

import android.content.Context
import android.text.format.DateFormat
import breezyweather.domain.location.model.Location
import breezyweather.domain.weather.model.Current
import breezyweather.domain.weather.model.Daily
import breezyweather.domain.weather.model.HalfDay
import breezyweather.domain.weather.model.Hourly
import breezyweather.domain.weather.model.Normals
import breezyweather.domain.weather.model.PrecipitationProbability
import breezyweather.domain.weather.model.Temperature
import breezyweather.domain.weather.model.UV
import breezyweather.domain.weather.model.Weather
import breezyweather.domain.weather.model.Wind
import breezyweather.domain.weather.reference.WeatherCode
import io.mockk.every
import io.mockk.mockk
import io.mockk.mockkObject
import io.mockk.mockkStatic
import io.mockk.unmockkAll
import org.breezyweather.R
import org.breezyweather.common.extensions.currentLocale
import org.breezyweather.common.extensions.getCalendarMonth
import org.breezyweather.common.extensions.getFormattedTime
import org.breezyweather.domain.settings.SettingsManager
import org.breezyweather.unit.pressure.Pressure.Companion.hectopascals
import org.breezyweather.unit.ratio.Ratio.Companion.percent
import org.breezyweather.unit.speed.Speed.Companion.metersPerSecond
import org.breezyweather.unit.temperature.Temperature.Companion.celsius
import org.breezyweather.unit.temperature.TemperatureUnit
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNotNull
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import kotlin.time.Duration.Companion.days
import kotlin.time.Duration.Companion.hours

class OriginWeatherCalculatorsTest {

    private lateinit var context: Context

    @BeforeEach
    fun setUp() {
        context = mockk(relaxed = true)
        every { context.getString(any()) } answers {
            "res:${firstArg<Int>()}"
        }
        every { context.getString(any(), *anyVararg()) } answers {
            val id = firstArg<Int>()
            val args = secondArg<Array<out Any?>>()
            "res:$id:${args.joinToString("|")}"
        }

        mockkStatic("org.breezyweather.common.extensions.LanguageExtensionsKt")
        every { context.currentLocale } returns Locale.US

        mockkStatic("org.breezyweather.common.extensions.DateExtensionsKt")
        every { any<Date>().getFormattedTime(any<Location>(), any<Context>(), any()) } returns "14:00"

        mockkStatic(DateFormat::class)
        every { DateFormat.is24HourFormat(any()) } returns true

        val settings = mockk<SettingsManager>(relaxed = true)
        every { settings.useNumberFormatter } returns false
        every { settings.useMeasureFormat } returns false
        mockkObject(SettingsManager.Companion)
        every { SettingsManager.getInstance(any()) } returns settings
    }

    @AfterEach
    fun tearDown() {
        unmockkAll()
    }

    @Test
    fun `YesterdayComparisonHelper getPressureTrend detects rising falling and steady`() {
        val now = System.currentTimeMillis()
        val rising = Weather(
            hourlyForecast = listOf(
                Hourly(date = Date(now - 3.hours.inWholeMilliseconds), pressure = 1009.0.hectopascals),
                Hourly(date = Date(now - 1.hours.inWholeMilliseconds), pressure = 1011.0.hectopascals)
            )
        )
        val falling = Weather(
            hourlyForecast = listOf(
                Hourly(date = Date(now - 3.hours.inWholeMilliseconds), pressure = 1015.0.hectopascals),
                Hourly(date = Date(now - 1.hours.inWholeMilliseconds), pressure = 1013.2.hectopascals)
            )
        )
        val steady = Weather(
            hourlyForecast = listOf(
                Hourly(date = Date(now - 3.hours.inWholeMilliseconds), pressure = 1012.0.hectopascals),
                Hourly(date = Date(now - 1.hours.inWholeMilliseconds), pressure = 1012.4.hectopascals)
            )
        )

        assertEquals(PressureTrend.RISING, YesterdayComparisonHelper.getPressureTrend(rising))
        assertEquals(PressureTrend.FALLING, YesterdayComparisonHelper.getPressureTrend(falling))
        assertEquals(PressureTrend.STEADY, YesterdayComparisonHelper.getPressureTrend(steady))
        assertEquals(PressureTrend.STEADY, YesterdayComparisonHelper.getPressureTrend(Weather()))
    }

    @Test
    fun `YesterdayComparisonHelper compares current hour against 24h ago and monthly normals`() {
        val now = System.currentTimeMillis()
        val todayDate = Date(now)
        val yesterdayDate = Date(now - 1.days.inWholeMilliseconds)
        val baseLocation = Location(
            latitude = 38.72,
            longitude = -9.14,
            timeZone = TimeZone.getTimeZone("Europe/Lisbon")
        )
        val month = todayDate.getCalendarMonth(baseLocation)
        val location = baseLocation.copy(
            weather = Weather(
                current = Current(
                    temperature = Temperature(temperature = 24.celsius)
                ),
                dailyForecast = listOf(
                    Daily(
                        date = yesterdayDate,
                        day = HalfDay(temperature = Temperature(temperature = 19.celsius))
                    ),
                    Daily(
                        date = todayDate,
                        day = HalfDay(temperature = Temperature(temperature = 26.celsius))
                    )
                ),
                hourlyForecast = listOf(
                    Hourly(
                        date = Date(now - 24.hours.inWholeMilliseconds),
                        temperature = Temperature(temperature = 20.celsius)
                    )
                ),
                normals = mapOf(
                    month to Normals(
                        daytimeTemperature = 22.celsius,
                        nighttimeTemperature = 14.celsius
                    )
                )
            )
        )

        val comparison = YesterdayComparisonHelper.getYesterdayComparison(
            context = context,
            location = location,
            unit = TemperatureUnit.CELSIUS
        )
        assertNotNull(comparison)
        assertEquals(40L, comparison!!.deltaDeciCelsius)
        assertTrue(comparison.label.startsWith("res:${R.string.origin_warmer_than_yesterday}:4°"))
        assertEquals(22.celsius, comparison.normalHigh)
        assertEquals(14.celsius, comparison.normalLow)

        val normalsLabel = YesterdayComparisonHelper.getNormalsDeltaLabel(
            context = context,
            location = location,
            unit = TemperatureUnit.CELSIUS
        )
        assertEquals("res:${R.string.origin_averages_above}:4°", normalsLabel)
    }

    @Test
    fun `LifestyleIndexCalculator produces all 8 indices and flags severe conditions`() {
        val emptyLocation = Location(latitude = 38.72, longitude = -9.14)
        assertTrue(LifestyleIndexCalculator.calculate(context, emptyLocation).isEmpty())

        val now = System.currentTimeMillis()
        val stormyLocation = emptyLocation.copy(
            weather = Weather(
                current = Current(
                    weatherCode = WeatherCode.THUNDERSTORM,
                    temperature = Temperature(temperature = 9.celsius),
                    wind = Wind(speed = 11.metersPerSecond, gusts = 16.metersPerSecond),
                    uV = UV(index = 9.0)
                ),
                dailyForecast = listOf(
                    Daily(
                        date = Date(now),
                        day = HalfDay(
                            temperature = Temperature(temperature = 16.celsius),
                            precipitationProbability = PrecipitationProbability(total = 80.percent)
                        ),
                        night = HalfDay(temperature = Temperature(temperature = 4.celsius)),
                        uV = UV(index = 9.0)
                    )
                )
            )
        )

        val indices = LifestyleIndexCalculator.calculate(context, stormyLocation)
        assertEquals(LifestyleIndexType.entries.size, indices.size)
        val sport = indices.first { it.type == LifestyleIndexType.SPORT }
        assertEquals("res:${R.string.origin_lifestyle_level_avoid}", sport.level)
        val sunscreen = indices.first { it.type == LifestyleIndexType.SUNSCREEN }
        assertEquals("res:${R.string.origin_lifestyle_level_caution}", sunscreen.level)
        val carWash = indices.first { it.type == LifestyleIndexType.CAR_WASH }
        assertEquals("res:${R.string.origin_lifestyle_level_avoid}", carWash.level)
    }

    @Test
    fun `HighlightsGenerator prioritizes rain and UV before stable summary fallback`() {
        val baseLocation = Location(
            latitude = 38.72,
            longitude = -9.14,
            timeZone = TimeZone.getTimeZone("Europe/Lisbon")
        )
        assertNull(HighlightsGenerator.generate(context, baseLocation, TemperatureUnit.CELSIUS))

        val now = System.currentTimeMillis()
        val rainyLocation = baseLocation.copy(
            weather = Weather(
                hourlyForecast = listOf(
                    Hourly(
                        date = Date(now + 1.hours.inWholeMilliseconds),
                        precipitationProbability = PrecipitationProbability(total = 70.percent)
                    )
                )
            )
        )
        val rainHighlight = HighlightsGenerator.generate(context, rainyLocation, TemperatureUnit.CELSIUS)
        assertNotNull(rainHighlight)
        assertTrue(rainHighlight!!.startsWith("res:${R.string.origin_highlight_rain_starting}:"))

        val uvLocation = baseLocation.copy(
            weather = Weather(
                dailyForecast = listOf(
                    Daily(
                        date = Date(now),
                        uV = UV(index = 7.2)
                    )
                )
            )
        )
        val uvHighlight = HighlightsGenerator.generate(context, uvLocation, TemperatureUnit.CELSIUS)
        assertNotNull(uvHighlight)
        assertTrue(uvHighlight!!.startsWith("res:${R.string.origin_highlight_uv_high}:7|"))

        val calmLocation = baseLocation.copy(
            weather = Weather(
                current = Current(weatherText = "Céu limpo"),
                dailyForecast = listOf(
                    Daily(
                        date = Date(now),
                        day = HalfDay(temperature = Temperature(temperature = 23.celsius)),
                        night = HalfDay(temperature = Temperature(temperature = 14.celsius))
                    )
                )
            )
        )
        val calmHighlight = HighlightsGenerator.generate(context, calmLocation, TemperatureUnit.CELSIUS)
        assertNotNull(calmHighlight)
        assertTrue(calmHighlight!!.startsWith("res:${R.string.origin_highlight_stable}:Céu limpo|"))
    }
}
