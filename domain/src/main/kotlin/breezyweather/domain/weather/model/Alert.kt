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

import androidx.annotation.ColorInt
import breezyweather.domain.weather.reference.AlertSeverity
import java.io.Serializable
import java.util.Date

/**
 * Alert.
 *
 * All properties are [androidx.annotation.NonNull].
 */
data class Alert(
    /**
     * If not provided by the source, can be created from Objects.hash().toString()
     * Usually, you will use three parameters: alert type or title, alert level, alert start time
     */
    val alertId: String,
    val startDate: Date? = null,
    val endDate: Date? = null,
    val headline: String? = null,
    /**
     * HTML accepted. For compatibility with non-HTML fields, line breaks (\n) will be replaced with <br />.
     */
    val description: String? = null,
    val instruction: String? = null,
    val source: String? = null,
    val severity: AlertSeverity = AlertSeverity.UNKNOWN,
    @ColorInt val color: Int,
) : Serializable {

    companion object {
        @ColorInt
        fun colorFromSeverity(severity: AlertSeverity): Int {
            return when (severity) {
                AlertSeverity.EXTREME -> 0xFFD42D41.toInt()
                AlertSeverity.SEVERE -> 0xFFF08C11.toInt()
                AlertSeverity.MODERATE -> 0xFFF4CF00.toInt()
                AlertSeverity.MINOR -> 0xFF399CC7.toInt()
                else -> 0xFF82A8DF.toInt()
            }
        }
    }
}
