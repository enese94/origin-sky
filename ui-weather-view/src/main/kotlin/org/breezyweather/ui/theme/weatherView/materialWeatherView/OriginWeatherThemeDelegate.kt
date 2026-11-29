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

package org.breezyweather.ui.theme.weatherView.materialWeatherView

import android.content.Context
import androidx.core.graphics.ColorUtils
import org.breezyweather.ui.theme.weatherView.WeatherThemeDelegate
import org.breezyweather.ui.theme.weatherView.WeatherView

/**
 * OriginOS 7 Space System theme delegate providing volumetric sky views and
 * calibrated high-contrast foreground colors for atmospheric surfaces.
 */
class OriginWeatherThemeDelegate : WeatherThemeDelegate {

    override fun getWeatherView(context: Context): WeatherView =
        MaterialWeatherView(context, initialOriginStyle = true)

    override fun getThemeColors(
        context: Context,
        weatherKind: Int,
        daylight: Boolean,
    ): IntArray {
        val spec = OriginAtmosphericPalette.getSpec(weatherKind, daylight)
        return intArrayOf(
            spec.themeColor,
            spec.skyBottom,
            ColorUtils.setAlphaComponent(spec.skyBottom, (0.55 * 255).toInt())
        )
    }

    override fun isLightBackground(
        context: Context,
        weatherKind: Int,
        daylight: Boolean,
    ): Boolean = false

    override fun getBackgroundColor(
        context: Context,
        weatherKind: Int,
        daylight: Boolean,
    ): Int = OriginAtmosphericPalette.getSpec(weatherKind, daylight).skyMid

    override fun getOnBackgroundColor(
        context: Context,
        weatherKind: Int,
        daylight: Boolean,
    ): Int = 0xFFF8FAFC.toInt()
}
