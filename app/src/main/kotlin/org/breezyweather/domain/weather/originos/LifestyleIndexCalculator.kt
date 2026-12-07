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
import androidx.annotation.DrawableRes
import androidx.compose.ui.graphics.Color
import breezyweather.domain.location.model.Location
import breezyweather.domain.weather.reference.WeatherCode
import org.breezyweather.R
import org.breezyweather.domain.weather.model.getIndex
import org.breezyweather.domain.weather.model.validAirQuality
import kotlin.math.abs

enum class LifestyleIndexType {
    CLOTHING,
    SPORT,
    SUNSCREEN,
    CAR_WASH,
    DRIVING,
    COLD_RISK,
    OUTDOORS,
    ALLERGY,
}

data class LifestyleIndex(
    val type: LifestyleIndexType,
    val title: String,
    val level: String,
    val advice: String,
    val accentColor: Color,
    @param:DrawableRes val iconRes: Int,
)

/**
 * Algorithmic OriginOS "生活指数" (Lifestyle Indices) calculator derived from
 * real meteorological, UV, wind, AQI, and pollen metrics.
 */
object LifestyleIndexCalculator {

    private val LEVEL_IDEAL = Color(0xFF34D399)
    private val LEVEL_GOOD = Color(0xFF38BDF8)
    private val LEVEL_MODERATE = Color(0xFFFBBF24)
    private val LEVEL_CAUTION = Color(0xFFFB923C)
    private val LEVEL_AVOID = Color(0xFFF87171)
    private val STORM_CODES = setOf(
        WeatherCode.RAIN,
        WeatherCode.SLEET,
        WeatherCode.HAIL,
        WeatherCode.SNOW,
        WeatherCode.THUNDER,
        WeatherCode.THUNDERSTORM
    )

    fun calculate(context: Context, location: Location): List<LifestyleIndex> {
        val weather = location.weather ?: return emptyList()
        val current = weather.current
        val today = weather.today
        val next12h = weather.nextHourlyForecast.take(12)

        val tempC = (current?.temperature?.feelsLikeTemperature ?: current?.temperature?.temperature)?.inCelsius ?: 20.0
        val highC = today?.day?.temperature?.temperature?.inCelsius ?: tempC
        val lowC = today?.night?.temperature?.temperature?.inCelsius ?: tempC
        val windMs = current?.wind?.speed?.inMetersPerSecond ?: 2.0
        val gustsMs = current?.wind?.gusts?.inMetersPerSecond ?: windMs
        val uvIndex = maxOf(current?.uV?.index ?: 0.0, today?.uV?.index ?: 0.0)
        val humidity = current?.relativeHumidity?.inPercent ?: 55.0
        val visibilityM = current?.visibility?.inMeters ?: 20000.0
        val aqiScore = weather.validAirQuality?.getIndex() ?: 25
        val pollenScore = today?.pollen?.getIndex() ?: 0
        val weatherCode = current?.weatherCode
        val maxPrecipProb = maxOf(
            today?.day?.precipitationProbability?.total?.inPercent ?: 0.0,
            next12h.maxOfOrNull { it.precipitationProbability?.total?.inPercent ?: 0.0 } ?: 0.0
        )
        val isRainingOrStorm = weatherCode in STORM_CODES

        val indices = mutableListOf<LifestyleIndex>()

        // 1. Clothing
        val (clothingLevel, clothingAdvice, clothingColor) = when {
            tempC >= 26.0 -> Triple(
                context.getString(R.string.origin_lifestyle_level_ideal),
                context.getString(R.string.origin_lifestyle_clothing_light),
                LEVEL_GOOD
            )
            tempC >= 18.0 -> Triple(
                context.getString(R.string.origin_lifestyle_level_good),
                context.getString(R.string.origin_lifestyle_clothing_mild),
                LEVEL_IDEAL
            )
            tempC >= 10.0 -> Triple(
                context.getString(R.string.origin_lifestyle_level_moderate),
                context.getString(R.string.origin_lifestyle_clothing_cool),
                LEVEL_MODERATE
            )
            else -> Triple(
                context.getString(R.string.origin_lifestyle_level_caution),
                context.getString(R.string.origin_lifestyle_clothing_cold),
                LEVEL_CAUTION
            )
        }
        indices.add(
            LifestyleIndex(
                type = LifestyleIndexType.CLOTHING,
                title = context.getString(R.string.origin_lifestyle_clothing),
                level = clothingLevel,
                advice = clothingAdvice,
                accentColor = clothingColor,
                iconRes = R.drawable.ic_device_thermostat
            )
        )

        // 2. Sport
        val (sportLevel, sportAdvice, sportColor) = when {
            isRainingOrStorm || aqiScore >= 100 || gustsMs >= 14.0 -> Triple(
                context.getString(R.string.origin_lifestyle_level_avoid),
                context.getString(R.string.origin_lifestyle_sport_poor),
                LEVEL_AVOID
            )
            maxPrecipProb >= 45.0 || aqiScore >= 60 || windMs >= 8.0 || tempC > 31.0 || tempC < 4.0 -> Triple(
                context.getString(R.string.origin_lifestyle_level_moderate),
                context.getString(R.string.origin_lifestyle_sport_mod),
                LEVEL_MODERATE
            )
            else -> Triple(
                context.getString(R.string.origin_lifestyle_level_ideal),
                context.getString(R.string.origin_lifestyle_sport_good),
                LEVEL_IDEAL
            )
        }
        indices.add(
            LifestyleIndex(
                type = LifestyleIndexType.SPORT,
                title = context.getString(R.string.origin_lifestyle_sport),
                level = sportLevel,
                advice = sportAdvice,
                accentColor = sportColor,
                iconRes = R.drawable.ic_wind
            )
        )

        // 3. Sunscreen / UV Care
        val (uvLevel, uvAdvice, uvColor) = when {
            uvIndex >= 8.0 -> Triple(
                context.getString(R.string.origin_lifestyle_level_caution),
                context.getString(R.string.origin_lifestyle_uv_high),
                LEVEL_AVOID
            )
            uvIndex >= 3.0 -> Triple(
                context.getString(R.string.origin_lifestyle_level_moderate),
                context.getString(R.string.origin_lifestyle_uv_mod),
                LEVEL_MODERATE
            )
            else -> Triple(
                context.getString(R.string.origin_lifestyle_level_good),
                context.getString(R.string.origin_lifestyle_uv_low),
                LEVEL_IDEAL
            )
        }
        indices.add(
            LifestyleIndex(
                type = LifestyleIndexType.SUNSCREEN,
                title = context.getString(R.string.origin_lifestyle_sunscreen),
                level = uvLevel,
                advice = uvAdvice,
                accentColor = uvColor,
                iconRes = R.drawable.ic_uv
            )
        )

        // 4. Car Wash
        val next48hRain = weather.dailyForecastStartingToday.take(2).maxOfOrNull {
            it.day?.precipitationProbability?.total?.inPercent ?: 0.0
        } ?: maxPrecipProb
        val (carLevel, carAdvice, carColor) = if (!isRainingOrStorm && next48hRain < 35.0) {
            Triple(
                context.getString(R.string.origin_lifestyle_level_ideal),
                context.getString(R.string.origin_lifestyle_car_good),
                LEVEL_IDEAL
            )
        } else {
            Triple(
                context.getString(R.string.origin_lifestyle_level_avoid),
                context.getString(R.string.origin_lifestyle_car_poor),
                LEVEL_CAUTION
            )
        }
        indices.add(
            LifestyleIndex(
                type = LifestyleIndexType.CAR_WASH,
                title = context.getString(R.string.origin_lifestyle_car_wash),
                level = carLevel,
                advice = carAdvice,
                accentColor = carColor,
                iconRes = R.drawable.ic_precipitation
            )
        )

        // 5. Driving
        val (driveLevel, driveAdvice, driveColor) = if (
            visibilityM < 4000.0 || isRainingOrStorm || gustsMs >= 14.0 ||
            weatherCode == WeatherCode.FOG
        ) {
            Triple(
                context.getString(R.string.origin_lifestyle_level_caution),
                context.getString(R.string.origin_lifestyle_drive_caution),
                LEVEL_CAUTION
            )
        } else {
            Triple(
                context.getString(R.string.origin_lifestyle_level_ideal),
                context.getString(R.string.origin_lifestyle_drive_good),
                LEVEL_IDEAL
            )
        }
        indices.add(
            LifestyleIndex(
                type = LifestyleIndexType.DRIVING,
                title = context.getString(R.string.origin_lifestyle_driving),
                level = driveLevel,
                advice = driveAdvice,
                accentColor = driveColor,
                iconRes = R.drawable.ic_eye
            )
        )

        // 6. Cold / Health Risk
        val diurnalSwing = abs(highC - lowC)
        val (coldLevel, coldAdvice, coldColor) = if (diurnalSwing >= 11.0 || tempC < 8.0 || (humidity > 85.0 && tempC < 14.0)) {
            Triple(
                context.getString(R.string.origin_lifestyle_level_caution),
                context.getString(R.string.origin_lifestyle_cold_high),
                LEVEL_CAUTION
            )
        } else {
            Triple(
                context.getString(R.string.origin_lifestyle_level_good),
                context.getString(R.string.origin_lifestyle_cold_low),
                LEVEL_GOOD
            )
        }
        indices.add(
            LifestyleIndex(
                type = LifestyleIndexType.COLD_RISK,
                title = context.getString(R.string.origin_lifestyle_cold_risk),
                level = coldLevel,
                advice = coldAdvice,
                accentColor = coldColor,
                iconRes = R.drawable.ic_humidity_percentage
            )
        )

        // 7. Outdoors / Fishing
        val (outLevel, outAdvice, outColor) = if (!isRainingOrStorm && windMs < 7.0 && tempC in 12.0..30.0) {
            Triple(
                context.getString(R.string.origin_lifestyle_level_ideal),
                context.getString(R.string.origin_lifestyle_outdoor_good),
                LEVEL_IDEAL
            )
        } else {
            Triple(
                context.getString(R.string.origin_lifestyle_level_moderate),
                context.getString(R.string.origin_lifestyle_outdoor_mod),
                LEVEL_MODERATE
            )
        }
        indices.add(
            LifestyleIndex(
                type = LifestyleIndexType.OUTDOORS,
                title = context.getString(R.string.origin_lifestyle_fishing),
                level = outLevel,
                advice = outAdvice,
                accentColor = outColor,
                iconRes = R.drawable.ic_gauge
            )
        )

        // 8. Allergy
        val (allergyLevel, allergyAdvice, allergyColor) = if (pollenScore >= 3 || aqiScore >= 75) {
            Triple(
                context.getString(R.string.origin_lifestyle_level_caution),
                context.getString(R.string.origin_lifestyle_allergy_high),
                LEVEL_CAUTION
            )
        } else {
            Triple(
                context.getString(R.string.origin_lifestyle_level_good),
                context.getString(R.string.origin_lifestyle_allergy_low),
                LEVEL_IDEAL
            )
        }
        indices.add(
            LifestyleIndex(
                type = LifestyleIndexType.ALLERGY,
                title = context.getString(R.string.origin_lifestyle_allergy),
                level = allergyLevel,
                advice = allergyAdvice,
                accentColor = allergyColor,
                iconRes = R.drawable.ic_allergy
            )
        )

        return indices
    }
}
