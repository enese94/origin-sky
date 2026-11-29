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

import androidx.annotation.ColorInt
import org.breezyweather.ui.theme.weatherView.WeatherView
import org.breezyweather.ui.theme.weatherView.WeatherView.WeatherKindRule

/**
 * OriginOS 7 atmospheric sky palette specifications used by the canvas sky renderer
 * and [OriginWeatherThemeDelegate].
 */
object OriginAtmosphericPalette {

    data class SkySpec(
        @param:ColorInt val skyTop: Int,
        @param:ColorInt val skyMid: Int,
        @param:ColorInt val skyBottom: Int,
        @param:ColorInt val horizonGlow: Int,
        @param:ColorInt val themeColor: Int,
    )

    private val CLEAR_DAY = SkySpec(
        skyTop = 0xFF1263D4.toInt(),
        skyMid = 0xFF3895F2.toInt(),
        skyBottom = 0xFF84C8FF.toInt(),
        horizonGlow = 0x59FFF4CC,
        themeColor = 0xFF2E86DE.toInt()
    )

    private val CLEAR_NIGHT = SkySpec(
        skyTop = 0xFF060B1D.toInt(),
        skyMid = 0xFF0F1C3D.toInt(),
        skyBottom = 0xFF1E3361.toInt(),
        horizonGlow = 0x3660A5FA,
        themeColor = 0xFF0F1C3D.toInt()
    )

    private val PARTLY_CLOUDY_DAY = SkySpec(
        skyTop = 0xFF1F6BC2.toInt(),
        skyMid = 0xFF4D96DE.toInt(),
        skyBottom = 0xFF96C8F2.toInt(),
        horizonGlow = 0x52F8FAFC,
        themeColor = 0xFF4D96DE.toInt()
    )

    private val PARTLY_CLOUDY_NIGHT = SkySpec(
        skyTop = 0xFF091124.toInt(),
        skyMid = 0xFF152342.toInt(),
        skyBottom = 0xFF263B63.toInt(),
        horizonGlow = 0x3093C5FD,
        themeColor = 0xFF152342.toInt()
    )

    private val OVERCAST_DAY = SkySpec(
        skyTop = 0xFF4C6B8A.toInt(),
        skyMid = 0xFF6D8CA9.toInt(),
        skyBottom = 0xFF9CB5CE.toInt(),
        horizonGlow = 0x4AE2E8F0,
        themeColor = 0xFF6D8CA9.toInt()
    )

    private val OVERCAST_NIGHT = SkySpec(
        skyTop = 0xFF0B1220.toInt(),
        skyMid = 0xFF162236.toInt(),
        skyBottom = 0xFF273852.toInt(),
        horizonGlow = 0x2964748B,
        themeColor = 0xFF162236.toInt()
    )

    private val RAIN_DAY = SkySpec(
        skyTop = 0xFF325273.toInt(),
        skyMid = 0xFF4E7194.toInt(),
        skyBottom = 0xFF789AB8.toInt(),
        horizonGlow = 0x42BAE6FD,
        themeColor = 0xFF4E7194.toInt()
    )

    private val RAIN_NIGHT = SkySpec(
        skyTop = 0xFF080F1D.toInt(),
        skyMid = 0xFF111E33.toInt(),
        skyBottom = 0xFF1F334F.toInt(),
        horizonGlow = 0x3338BDF8,
        themeColor = 0xFF111E33.toInt()
    )

    private val THUNDERSTORM_DAY = SkySpec(
        skyTop = 0xFF243B55.toInt(),
        skyMid = 0xFF3D5775.toInt(),
        skyBottom = 0xFF627D9C.toInt(),
        horizonGlow = 0x3D38BDF8,
        themeColor = 0xFF3D5775.toInt()
    )

    private val THUNDERSTORM_NIGHT = SkySpec(
        skyTop = 0xFF070D1C.toInt(),
        skyMid = 0xFF111D36.toInt(),
        skyBottom = 0xFF203252.toInt(),
        horizonGlow = 0x3838BDF8,
        themeColor = 0xFF111D36.toInt()
    )

    private val SNOW_DAY = SkySpec(
        skyTop = 0xFF4B75A1.toInt(),
        skyMid = 0xFF739BC4.toInt(),
        skyBottom = 0xFFAAC8E4.toInt(),
        horizonGlow = 0x5CE0F2FE,
        themeColor = 0xFF739BC4.toInt()
    )

    private val SNOW_NIGHT = SkySpec(
        skyTop = 0xFF0B1528.toInt(),
        skyMid = 0xFF172847.toInt(),
        skyBottom = 0xFF2A4269.toInt(),
        horizonGlow = 0x3693C5FD,
        themeColor = 0xFF172847.toInt()
    )

    private val FOG_DAY = SkySpec(
        skyTop = 0xFF5A7085.toInt(),
        skyMid = 0xFF7C93A8.toInt(),
        skyBottom = 0xFFACC0CF.toInt(),
        horizonGlow = 0x52F1F5F9,
        themeColor = 0xFF7C93A8.toInt()
    )

    private val FOG_NIGHT = SkySpec(
        skyTop = 0xFF0D1522.toInt(),
        skyMid = 0xFF1A2536.toInt(),
        skyBottom = 0xFF2B3B50.toInt(),
        horizonGlow = 0x2E64748B,
        themeColor = 0xFF1A2536.toInt()
    )

    fun getSpec(
        @WeatherKindRule weatherKind: Int,
        daytime: Boolean,
    ): SkySpec = when (weatherKind) {
        WeatherView.WEATHER_KIND_CLEAR -> if (daytime) CLEAR_DAY else CLEAR_NIGHT
        WeatherView.WEATHER_KIND_CLOUD -> if (daytime) PARTLY_CLOUDY_DAY else PARTLY_CLOUDY_NIGHT
        WeatherView.WEATHER_KIND_CLOUDY,
        WeatherView.WEATHER_KIND_WIND,
        -> if (daytime) OVERCAST_DAY else OVERCAST_NIGHT
        WeatherView.WEATHER_KIND_RAINY,
        WeatherView.WEATHER_KIND_SLEET,
        WeatherView.WEATHER_KIND_HAIL,
        -> if (daytime) RAIN_DAY else RAIN_NIGHT
        WeatherView.WEATHER_KIND_THUNDER,
        WeatherView.WEATHER_KIND_THUNDERSTORM,
        -> if (daytime) THUNDERSTORM_DAY else THUNDERSTORM_NIGHT
        WeatherView.WEATHER_KIND_SNOW -> if (daytime) SNOW_DAY else SNOW_NIGHT
        WeatherView.WEATHER_KIND_FOG,
        WeatherView.WEATHER_KIND_HAZE,
        -> if (daytime) FOG_DAY else FOG_NIGHT
        else -> if (daytime) CLEAR_DAY else CLEAR_NIGHT
    }
}
