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
import breezyweather.domain.location.model.Location
import org.breezyweather.R
import org.breezyweather.common.extensions.formatMeasure
import org.breezyweather.common.extensions.getFormattedTime
import org.breezyweather.common.extensions.is12Hour
import org.breezyweather.domain.weather.model.getDirection
import org.breezyweather.domain.weather.model.getLevel
import org.breezyweather.domain.weather.model.hasMinutelyPrecipitation
import org.breezyweather.unit.formatting.UnitWidth
import org.breezyweather.unit.temperature.TemperatureUnit
import kotlin.math.abs
import kotlin.math.roundToInt

/**
 * Synthesizes an iOS 27-style Highlights summary line from current, hourly, daily,
 * minutely, and yesterday-comparison data.
 */
object HighlightsGenerator {

    fun generate(
        context: Context,
        location: Location,
        temperatureUnit: TemperatureUnit,
    ): String? {
        val weather = location.weather ?: return null
        val nextHours = weather.nextHourlyForecast.take(8)

        // 1. Imminent precipitation from minutely or next 6 hours
        if (weather.hasMinutelyPrecipitation) {
            val firstWet = weather.minutelyForecast.firstOrNull { (it.dbz ?: 0) > 0 }
            val lastWet = weather.minutelyForecast.lastOrNull { (it.dbz ?: 0) > 0 }
            if (firstWet != null && (weather.minutelyForecast.firstOrNull()?.dbz ?: 0) <= 0) {
                return context.getString(
                    R.string.origin_highlight_rain_starting,
                    firstWet.date.getFormattedTime(location, context, context.is12Hour)
                )
            } else if (lastWet != null) {
                return context.getString(
                    R.string.origin_highlight_rain_continuing,
                    lastWet.endingDate.getFormattedTime(location, context, context.is12Hour)
                )
            }
        }

        val upcomingRainHour = nextHours.firstOrNull {
            (it.precipitationProbability?.total?.inPercent ?: 0.0) >= 50.0 ||
                (it.precipitation?.total?.inMillimeters ?: 0.0) >= 0.4
        }
        if (upcomingRainHour != null) {
            return context.getString(
                R.string.origin_highlight_rain_starting,
                upcomingRainHour.date.getFormattedTime(location, context, context.is12Hour)
            )
        }

        // 2. High UV peak
        val peakUv = weather.today?.uV ?: nextHours.mapNotNull { it.uV }.maxByOrNull { it.index ?: 0.0 }
        if ((peakUv?.index ?: 0.0) >= 6.0) {
            val level = peakUv?.getLevel(context) ?: ""
            return context.getString(
                R.string.origin_highlight_uv_high,
                (peakUv?.index ?: 0.0).roundToInt().toString(),
                level
            )
        }

        // 3. Notable gusts
        val strongWindHour = nextHours.maxByOrNull { it.wind?.gusts?.inMetersPerSecond ?: it.wind?.speed?.inMetersPerSecond ?: 0.0 }
        val gustSpeed = strongWindHour?.wind?.gusts ?: strongWindHour?.wind?.speed
        if ((gustSpeed?.inMetersPerSecond ?: 0.0) >= 10.0) {
            val dir = strongWindHour?.wind?.getDirection(context, short = true) ?: ""
            return context.getString(
                R.string.origin_highlight_windy,
                gustSpeed!!.formatMeasure(context, UnitWidth.NARROW, UnitWidth.NARROW),
                dir
            )
        }

        // 4. Noticeable shift compared to yesterday
        val yesterdayComp = YesterdayComparisonHelper.getYesterdayComparison(context, location, temperatureUnit)
        val todayHigh = weather.today?.day?.temperature?.temperature
        val todayLow = weather.today?.night?.temperature?.temperature
        if (yesterdayComp != null && abs(yesterdayComp.deltaDeciCelsius) >= 30) {
            if (yesterdayComp.deltaDeciCelsius > 0 && todayHigh != null) {
                return context.getString(
                    R.string.origin_highlight_warmer,
                    todayHigh.formatMeasure(context, temperatureUnit, UnitWidth.NARROW, UnitWidth.NARROW)
                )
            } else if (yesterdayComp.deltaDeciCelsius < 0 && todayLow != null) {
                return context.getString(
                    R.string.origin_highlight_colder,
                    todayLow.formatMeasure(context, temperatureUnit, UnitWidth.NARROW, UnitWidth.NARROW)
                )
            }
        }

        // 5. Fallback clean daily synthesis
        val condition = weather.current?.weatherText
            ?: weather.today?.day?.weatherText
            ?: return null
        if (todayHigh != null && todayLow != null) {
            return context.getString(
                R.string.origin_highlight_stable,
                condition,
                todayHigh.formatMeasure(context, temperatureUnit, UnitWidth.NARROW, UnitWidth.NARROW),
                todayLow.formatMeasure(context, temperatureUnit, UnitWidth.NARROW, UnitWidth.NARROW)
            )
        }
        return condition
    }
}
