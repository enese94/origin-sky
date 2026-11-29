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

package org.breezyweather.domain.weather.originos

import android.content.Context
import androidx.annotation.StringRes
import breezyweather.domain.location.model.Location
import breezyweather.domain.weather.model.Weather
import org.breezyweather.R
import org.breezyweather.common.extensions.getCalendarMonth
import org.breezyweather.common.extensions.toCalendarWithTimeZone
import org.breezyweather.unit.temperature.Temperature
import org.breezyweather.unit.temperature.Temperature.Companion.deciCelsius
import org.breezyweather.unit.temperature.TemperatureUnit
import java.util.Calendar
import java.util.Date
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlin.time.Duration.Companion.hours

enum class PressureTrend(@param:StringRes val labelRes: Int) {
    RISING(R.string.origin_pressure_rising),
    FALLING(R.string.origin_pressure_falling),
    STEADY(R.string.origin_pressure_steady),
}

data class ThermalComparison(
    val deltaDeciCelsius: Long,
    val label: String,
    val yesterdayHigh: Temperature?,
    val todayHigh: Temperature?,
    val normalHigh: Temperature?,
    val normalLow: Temperature?,
)

object YesterdayComparisonHelper {

    fun getYesterdayComparison(
        context: Context,
        location: Location,
        unit: TemperatureUnit,
    ): ThermalComparison? {
        val weather = location.weather ?: return null
        val today = weather.today
        val todayIndex = weather.todayIndex
        val yesterday = todayIndex?.let { weather.dailyForecast.getOrNull(it - 1) }

        val currentTemp = weather.current?.temperature?.temperature
        val nowMillis = System.currentTimeMillis()
        val targetYesterdayMillis = nowMillis - 24.hours.inWholeMilliseconds

        // Prefer matching hour 24h ago (Open-Meteo pastDays = 1 provides hourly past 24h)
        val yesterdaySameHourTemp = weather.hourlyForecast
            .minByOrNull { abs(it.date.time - targetYesterdayMillis) }
            ?.takeIf { abs(it.date.time - targetYesterdayMillis) <= 90 * 60 * 1000L }
            ?.temperature
            ?.temperature

        val todayHigh = today?.day?.temperature?.temperature
        val yesterdayHigh = yesterday?.day?.temperature?.temperature

        val deltaDeciC: Long? = when {
            currentTemp != null && yesterdaySameHourTemp != null -> {
                currentTemp.value - yesterdaySameHourTemp.value
            }
            todayHigh != null && yesterdayHigh != null -> {
                todayHigh.value - yesterdayHigh.value
            }
            else -> null
        }

        val currentMonth = (today?.date ?: Date()).getCalendarMonth(location)
        val normals = weather.normals[currentMonth]

        if (deltaDeciC == null && normals == null) return null

        val deltaValue = deltaDeciC ?: 0L
        val convertedDelta = deltaValue.deciCelsius.toDoubleDeviation(unit).roundToInt()
        val label = when {
            deltaDeciC == null -> ""
            convertedDelta >= 1 -> context.getString(
                R.string.origin_warmer_than_yesterday,
                "${convertedDelta}°"
            )
            convertedDelta <= -1 -> context.getString(
                R.string.origin_colder_than_yesterday,
                "${abs(convertedDelta)}°"
            )
            else -> context.getString(R.string.origin_similar_to_yesterday)
        }

        return ThermalComparison(
            deltaDeciCelsius = deltaValue,
            label = label,
            yesterdayHigh = yesterdayHigh,
            todayHigh = todayHigh,
            normalHigh = normals?.daytimeTemperature,
            normalLow = normals?.nighttimeTemperature
        )
    }

    fun getNormalsDeltaLabel(
        context: Context,
        location: Location,
        unit: TemperatureUnit,
    ): String? {
        val weather = location.weather ?: return null
        val today = weather.today ?: return null
        val month = today.date.getCalendarMonth(location)
        val normals = weather.normals[month] ?: return null
        val todayHigh = today.day?.temperature?.temperature ?: return null
        val normalHigh = normals.daytimeTemperature ?: return null
        val diff = (todayHigh.value - normalHigh.value).deciCelsius.toDoubleDeviation(unit).roundToInt()
        return when {
            diff >= 1 -> context.getString(R.string.origin_averages_above, "${diff}°")
            diff <= -1 -> context.getString(R.string.origin_averages_below, "${abs(diff)}°")
            else -> context.getString(R.string.origin_averages_normal)
        }
    }

    fun getPressureTrend(weather: Weather): PressureTrend {
        val now = System.currentTimeMillis()
        val recent = weather.hourlyForecast
            .filter { it.pressure != null && it.date.time in (now - 4.hours.inWholeMilliseconds)..(now + 2.hours.inWholeMilliseconds) }
            .sortedBy { it.date.time }
        if (recent.size >= 2) {
            val diffHpa = recent.last().pressure!!.inHectopascals - recent.first().pressure!!.inHectopascals
            return when {
                diffHpa >= 1.0 -> PressureTrend.RISING
                diffHpa <= -1.0 -> PressureTrend.FALLING
                else -> PressureTrend.STEADY
            }
        }
        return PressureTrend.STEADY
    }

    fun getPressureTrendLabel(context: Context, weather: Weather): String {
        return context.getString(getPressureTrend(weather).labelRes)
    }
}
