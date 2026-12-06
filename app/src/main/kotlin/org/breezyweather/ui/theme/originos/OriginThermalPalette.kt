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

package org.breezyweather.ui.theme.originos

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.toArgb

/**
 * Fixed year-round meteorological thermal color scale inspired by ECMWF, Met Office, and IPMA.
 *
 * Anchors every temperature consistently in Celsius rather than stretching small daily ranges
 * across full rainbow hues, while separating green and red with a bright yellow luminance bridge
 * for color-vision accessibility.
 */
object OriginThermalPalette {

    const val FIXED_SCALE_MIN_C: Double = -25.0
    const val FIXED_SCALE_MAX_C: Double = 45.0

    private data class ThermalStop(
        val valueC: Double,
        val color: Color,
    )

    private val TEMPERATURE_STOPS = arrayOf(
        // <= -20°C: Frost white -> pale rose -> deep plum
        ThermalStop(-40.0, Color(0xFFF1F5F9)),
        ThermalStop(-30.0, Color(0xFFF4B8D8)),
        ThermalStop(-20.0, Color(0xFF6B21A8)),
        // -20°C..0°C: Arctic plum-blue -> deep cobalt -> royal blue
        ThermalStop(-15.0, Color(0xFF5B3A9E)),
        ThermalStop(-7.0, Color(0xFF1E3A8A)),
        ThermalStop(0.0, Color(0xFF2563EB)),
        // 0°C..10°C: Sky blue -> cyan -> teal
        ThermalStop(2.5, Color(0xFF38BDF8)),
        ThermalStop(6.5, Color(0xFF22D3EE)),
        ThermalStop(10.0, Color(0xFF14B8A6)),
        // 10°C..20°C: Fresh mint-green -> chartreuse-lime
        ThermalStop(14.0, Color(0xFF4ADE80)),
        ThermalStop(18.5, Color(0xFFA3E635)),
        // 20°C..30°C: Warm yellow (luminance bridge) -> light orange
        ThermalStop(22.0, Color(0xFFFACC15)),
        ThermalStop(28.0, Color(0xFFFB923C)),
        // 30°C..40°C: Deep orange -> vivid red
        ThermalStop(32.0, Color(0xFFEA580C)),
        ThermalStop(38.0, Color(0xFFEF4444)),
        // > 40°C: Dark crimson -> burgundy -> deep charcoal-maroon (never #000000)
        ThermalStop(41.0, Color(0xFF991B1B)),
        ThermalStop(45.0, Color(0xFF6B1426)),
        ThermalStop(50.0, Color(0xFF2A1215))
    )

    private val ANOMALY_STOPS = arrayOf(
        ThermalStop(-8.0, Color(0xFF1E40AF)),
        ThermalStop(-3.0, Color(0xFF38BDF8)),
        ThermalStop(-0.5, Color(0xFFE2E8F0)),
        ThermalStop(0.0, Color(0xFFF8FAFC)),
        ThermalStop(2.5, Color(0xFFFACC15)),
        ThermalStop(5.5, Color(0xFFF97316)),
        ThermalStop(9.0, Color(0xFFB91C1C))
    )

    private val ANOMALY_GRADIENT_COLORS = ANOMALY_STOPS.map { it.color }

    fun colorForTemperatureCelsius(tempC: Double): Color =
        interpolateStops(tempC, TEMPERATURE_STOPS, Color(0xFF94A3B8))

    fun temperatureRangeStops(minC: Double, maxC: Double, steps: Int = 8): List<Color> {
        val count = steps.coerceAtLeast(2)
        if (!minC.isFinite() || !maxC.isFinite()) {
            val fallback = Color(0xFF38BDF8)
            return List(count) { fallback }
        }
        val low = minOf(minC, maxC)
        val high = maxOf(minC, maxC)
        val span = high - low
        return List(count) { index ->
            val fraction = index.toDouble() / (count - 1).toDouble()
            colorForTemperatureCelsius(low + span * fraction)
        }
    }

    fun temperatureRangeArgb(minC: Double, maxC: Double, steps: Int = 8): IntArray =
        temperatureRangeStops(minC, maxC, steps).map { it.toArgb() }.toIntArray()

    fun temperatureFractionInFixedScale(tempC: Double): Float {
        if (!tempC.isFinite()) return 0.5f
        return ((tempC - FIXED_SCALE_MIN_C) / (FIXED_SCALE_MAX_C - FIXED_SCALE_MIN_C))
            .toFloat()
            .coerceIn(0f, 1f)
    }

    fun colorForTemperatureAnomaly(deltaC: Double): Color =
        interpolateStops(deltaC, ANOMALY_STOPS, Color(0xFFF8FAFC))

    fun anomalyGradientColors(): List<Color> = ANOMALY_GRADIENT_COLORS

    private fun interpolateStops(
        value: Double,
        stops: Array<ThermalStop>,
        nonFiniteFallback: Color,
    ): Color {
        if (!value.isFinite()) return nonFiniteFallback
        if (value <= stops.first().valueC) return stops.first().color
        if (value >= stops.last().valueC) return stops.last().color

        for (i in 0 until stops.lastIndex) {
            val start = stops[i]
            val end = stops[i + 1]
            if (value <= end.valueC) {
                val span = end.valueC - start.valueC
                val fraction = if (span > 0.0) {
                    ((value - start.valueC) / span).toFloat().coerceIn(0f, 1f)
                } else {
                    0f
                }
                return lerp(start.color, end.color, fraction)
            }
        }
        return stops.last().color
    }
}
