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
import androidx.annotation.DrawableRes
import androidx.annotation.Size
import org.breezyweather.ui.theme.weatherView.R
import org.breezyweather.ui.theme.weatherView.WeatherView
import org.breezyweather.ui.theme.weatherView.WeatherView.WeatherKindRule
import org.breezyweather.ui.theme.weatherView.materialWeatherView.MaterialWeatherView.WeatherAnimationImplementor
import org.breezyweather.ui.theme.weatherView.materialWeatherView.implementor.OriginWeatherImplementor

object WeatherImplementorFactory {

    @Suppress("UNUSED_PARAMETER")
    fun getWeatherImplementor(
        context: Context,
        @WeatherKindRule weatherKind: Int,
        daytime: Boolean,
        @Size(2) sizes: IntArray,
        animate: Boolean,
    ): WeatherAnimationImplementor? = if (weatherKind == WeatherView.WEATHER_KIND_NULL) {
        null
    } else {
        OriginWeatherImplementor(
            canvasSizes = sizes,
            weatherKind = weatherKind,
            daylight = daytime,
            animate = animate
        )
    }

    @DrawableRes
    fun getBackgroundId(
        @WeatherKindRule weatherKind: Int,
        daylight: Boolean,
    ): Int = when (weatherKind) {
        WeatherView.WEATHER_KIND_CLEAR -> if (daylight) {
            R.drawable.weather_background_clear_day
        } else {
            R.drawable.weather_background_clear_night
        }
        WeatherView.WEATHER_KIND_CLOUD -> R.drawable.weather_background_partly_cloudy
        WeatherView.WEATHER_KIND_CLOUDY -> R.drawable.weather_background_cloudy
        WeatherView.WEATHER_KIND_FOG -> R.drawable.weather_background_fog
        WeatherView.WEATHER_KIND_HAIL -> R.drawable.weather_background_hail
        WeatherView.WEATHER_KIND_HAZE -> R.drawable.weather_background_haze
        WeatherView.WEATHER_KIND_RAINY -> R.drawable.weather_background_rain
        WeatherView.WEATHER_KIND_SLEET -> R.drawable.weather_background_sleet
        WeatherView.WEATHER_KIND_SNOW -> R.drawable.weather_background_snow
        WeatherView.WEATHER_KIND_THUNDER, WeatherView.WEATHER_KIND_THUNDERSTORM -> R.drawable.weather_background_thunder
        WeatherView.WEATHER_KIND_WIND -> R.drawable.weather_background_wind
        else -> R.drawable.weather_background_default
    }
}
