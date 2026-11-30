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

import android.graphics.Color
import androidx.annotation.ColorInt
import org.breezyweather.ui.theme.weatherView.WeatherView
import org.breezyweather.ui.theme.weatherView.WeatherView.WeatherKindRule

/**
 * Unified color mapper for classic Material weather theme colors and ephemeris charts.
 */
object WeatherThemeColors {

    @ColorInt
    val SUN_THEME_COLOR: Int = Color.rgb(253, 188, 76)

    @ColorInt
    val MOON_THEME_COLOR: Int = Color.rgb(20, 28, 44)

    @ColorInt
    fun getBrighterColor(@ColorInt color: Int): Int {
        val hsv = FloatArray(3)
        Color.colorToHSV(color, hsv)
        hsv[1] = hsv[1] - 0.25f
        hsv[2] = hsv[2] + 0.25f
        return Color.HSVToColor(hsv)
    }

    @ColorInt
    fun getThemeColor(
        @WeatherKindRule weatherKind: Int,
        daytime: Boolean,
    ): Int = when (weatherKind) {
        WeatherView.WEATHER_KIND_CLEAR -> if (daytime) SUN_THEME_COLOR else MOON_THEME_COLOR
        WeatherView.WEATHER_KIND_CLOUD -> if (daytime) -0xff5a27 else -0xddd2bd
        WeatherView.WEATHER_KIND_CLOUDY -> if (daytime) -0x62503f else -0xd9cdc8
        WeatherView.WEATHER_KIND_FOG -> if (daytime) -0x5c513e else -0xb0a298
        WeatherView.WEATHER_KIND_HAIL -> if (daytime) -0x974501 else -0xe5a46e
        WeatherView.WEATHER_KIND_HAZE -> if (daytime) -0x1e3767 else -0x93a3b7
        WeatherView.WEATHER_KIND_RAINY -> if (daytime) -0xbd6819 else -0xd9b171
        WeatherView.WEATHER_KIND_SLEET -> if (daytime) -0x974501 else -0xe5a46e
        WeatherView.WEATHER_KIND_SNOW -> if (daytime) -0x974501 else -0xe5a46e
        WeatherView.WEATHER_KIND_THUNDERSTORM -> if (daytime) -0x4d6943 else -0xdce8c7
        WeatherView.WEATHER_KIND_THUNDER -> if (daytime) -0x4d6943 else -0xdce8c7
        WeatherView.WEATHER_KIND_WIND -> if (daytime) -0x15325d else -0x6a798b
        else -> Color.TRANSPARENT
    }
}
