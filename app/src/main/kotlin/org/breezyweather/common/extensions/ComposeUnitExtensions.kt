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

package org.breezyweather.common.extensions

import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import org.breezyweather.R
import org.breezyweather.domain.settings.SettingsManager
import org.breezyweather.unit.distance.Distance
import org.breezyweather.unit.distance.DistanceUnit
import org.breezyweather.unit.duration.format
import org.breezyweather.unit.formatting.UnitWidth
import org.breezyweather.unit.pollen.PollenConcentrationUnit
import org.breezyweather.unit.pollutant.PollutantConcentrationUnit
import org.breezyweather.unit.precipitation.Precipitation
import org.breezyweather.unit.precipitation.PrecipitationUnit
import org.breezyweather.unit.pressure.Pressure
import org.breezyweather.unit.pressure.PressureUnit
import org.breezyweather.unit.ratio.Ratio
import org.breezyweather.unit.ratio.RatioUnit
import breezyweather.domain.weather.model.MoonPhase
import org.breezyweather.domain.weather.model.getDescription
import org.breezyweather.unit.speed.Speed
import org.breezyweather.unit.speed.SpeedUnit
import org.breezyweather.unit.temperature.Temperature
import org.breezyweather.unit.temperature.TemperatureUnit
import java.util.Locale
import kotlin.time.Duration
import kotlin.time.DurationUnit

// Cloud cover constants (imported from UnitExtensions.kt)
import org.breezyweather.common.extensions.CLOUD_COVER_BKN
import org.breezyweather.common.extensions.CLOUD_COVER_FEW
import org.breezyweather.common.extensions.CLOUD_COVER_OVC
import org.breezyweather.common.extensions.CLOUD_COVER_SCT
import org.breezyweather.common.extensions.CLOUD_COVER_SKC

/**
 * Composable helper to get 12-hour format preference without triggering LocalContextGetResourceValueCall lint
 */
@Composable
fun is12Hour(): Boolean {
    val context = LocalContext.current
    return !android.text.format.DateFormat.is24HourFormat(context)
}

/**
 * Composable helper to get current locale without triggering LocalContextGetResourceValueCall lint
 */
@Composable
fun currentLocale(): Locale {
    return LocalConfiguration.current.locales.get(0)
}

/**
 * Composable format function for Temperature with Locale parameter
 */
@Composable
fun Temperature.formatMeasureCompose(
    locale: Locale = currentLocale(),
    unit: TemperatureUnit,
    valueWidth: UnitWidth = UnitWidth.SHORT,
    unitWidth: UnitWidth = UnitWidth.SHORT,
    showSign: Boolean = false,
): String {
    val context = LocalContext.current
    val settings = SettingsManager.getInstance(context)
    return this.format(
        context = context,
        unit = unit,
        valueWidth = valueWidth,
        unitWidth = unitWidth,
        locale = locale,
        showSign = showSign,
        useNumberFormatter = settings.useNumberFormatter,
        useMeasureFormat = settings.useMeasureFormat
    )
}

/**
 * Composable format function for Distance with Locale parameter
 */
@Composable
fun Distance.formatMeasureCompose(
    locale: Locale = currentLocale(),
    unit: DistanceUnit,
    valueWidth: UnitWidth = UnitWidth.SHORT,
    unitWidth: UnitWidth = UnitWidth.SHORT,
): String {
    val context = LocalContext.current
    val settings = SettingsManager.getInstance(context)
    return this.format(
        context = context,
        unit = unit,
        valueWidth = valueWidth,
        unitWidth = unitWidth,
        locale = locale,
        useNumberFormatter = settings.useNumberFormatter,
        useMeasureFormat = settings.useMeasureFormat
    )
}

/**
 * Composable format function for Speed with Locale parameter
 */
@Composable
fun Speed.formatMeasureCompose(
    locale: Locale = currentLocale(),
    unit: SpeedUnit,
    valueWidth: UnitWidth = UnitWidth.SHORT,
    unitWidth: UnitWidth = UnitWidth.SHORT,
): String {
    val context = LocalContext.current
    val settings = SettingsManager.getInstance(context)
    return this.format(
        context = context,
        unit = unit,
        valueWidth = valueWidth,
        unitWidth = unitWidth,
        locale = locale,
        useNumberFormatter = settings.useNumberFormatter,
        useMeasureFormat = settings.useMeasureFormat
    )
}

/**
 * Composable format function for Precipitation with Locale parameter
 */
@Composable
fun Precipitation.formatMeasureCompose(
    locale: Locale = currentLocale(),
    unit: PrecipitationUnit,
    valueWidth: UnitWidth = UnitWidth.SHORT,
    unitWidth: UnitWidth = UnitWidth.SHORT,
): String {
    val context = LocalContext.current
    val settings = SettingsManager.getInstance(context)
    return this.format(
        context = context,
        unit = unit,
        valueWidth = valueWidth,
        unitWidth = unitWidth,
        locale = locale,
        useNumberFormatter = settings.useNumberFormatter,
        useMeasureFormat = settings.useMeasureFormat
    )
}

/**
 * Composable format function for Pressure with Locale parameter
 */
@Composable
fun Pressure.formatMeasureCompose(
    locale: Locale = currentLocale(),
    unit: PressureUnit,
    valueWidth: UnitWidth = UnitWidth.SHORT,
    unitWidth: UnitWidth = UnitWidth.SHORT,
): String {
    val context = LocalContext.current
    val settings = SettingsManager.getInstance(context)
    return this.format(
        context = context,
        unit = unit,
        valueWidth = valueWidth,
        unitWidth = unitWidth,
        locale = locale,
        useNumberFormatter = settings.useNumberFormatter,
        useMeasureFormat = settings.useMeasureFormat
    )
}

/**
 * Composable format function for PollutantConcentrationUnit with Locale parameter
 */
@Composable
fun PollutantConcentrationUnit.formatMeasureCompose(
    locale: Locale = currentLocale(),
    value: Number,
    valueWidth: UnitWidth = UnitWidth.SHORT,
    unitWidth: UnitWidth = UnitWidth.SHORT,
): String {
    val context = LocalContext.current
    val settings = SettingsManager.getInstance(context)
    return this.format(
        context = context,
        value = value,
        valueWidth = valueWidth,
        unitWidth = unitWidth,
        locale = locale,
        useNumberFormatter = settings.useNumberFormatter,
        useMeasureFormat = settings.useMeasureFormat
    )
}

/**
 * Composable format function for PollenConcentrationUnit with Locale parameter
 */
@Composable
fun PollenConcentrationUnit.formatMeasureCompose(
    locale: Locale = currentLocale(),
    value: Number,
    valueWidth: UnitWidth = UnitWidth.SHORT,
    unitWidth: UnitWidth = UnitWidth.SHORT,
): String {
    val context = LocalContext.current
    val settings = SettingsManager.getInstance(context)
    return this.format(
        context = context,
        value = value,
        valueWidth = valueWidth,
        unitWidth = unitWidth,
        locale = locale,
        useNumberFormatter = settings.useNumberFormatter,
        useMeasureFormat = settings.useMeasureFormat
    )
}

/**
 * Composable format function for Duration with Locale parameter
 */
@Composable
fun kotlin.time.Duration.formatTimeCompose(
    locale: Locale = currentLocale(),
    smallestUnit: DurationUnit = DurationUnit.HOURS,
    valueWidth: UnitWidth = UnitWidth.SHORT,
    unitWidth: UnitWidth = UnitWidth.SHORT,
): String {
    val context = LocalContext.current
    val settings = SettingsManager.getInstance(context)
    return this.format(
        context = context,
        unit = DurationUnit.HOURS,
        smallestUnit = smallestUnit,
        valueWidth = valueWidth,
        unitWidth = unitWidth,
        locale = locale,
        useNumberFormatter = settings.useNumberFormatter,
        useMeasureFormat = settings.useMeasureFormat
    )
}

/**
 * Composable format function for Ratio (percent) with Locale parameter
 */
@Composable
fun Ratio.formatPercentCompose(
    locale: Locale = currentLocale(),
    valueWidth: UnitWidth = UnitWidth.SHORT,
): String {
    val context = LocalContext.current
    val settings = SettingsManager.getInstance(context)
    return this.format(
        context = context,
        unit = RatioUnit.PERCENT,
        valueWidth = valueWidth,
        locale = locale,
        useNumberFormatter = settings.useNumberFormatter,
        useMeasureFormat = settings.useMeasureFormat
    )
}

/**
 * Composable format function for Ratio with Locale parameter
 */
@Composable
fun Ratio.formatValueCompose(
    locale: Locale = currentLocale(),
    width: UnitWidth = UnitWidth.SHORT,
): String {
    return formatValue(
        unit = RatioUnit.PERCENT,
        width = width,
        locale = locale,
        useNumberFormatter = SettingsManager.getInstance(LocalContext.current).useNumberFormatter,
        useMeasureFormat = SettingsManager.getInstance(LocalContext.current).useMeasureFormat
    )
}

/**
 * Composable helper for Beaufort scale strength with Locale parameter
 */
@Composable
fun Speed.getBeaufortScaleStrengthCompose(locale: Locale = currentLocale()): String? {
    return LocalContext.current.resources.getStringArray(R.array.wind_strength_descriptions).getOrElse(inBeaufort) { null }
}

/**
 * Composable helper for Beaufort scale color with Locale parameter
 */
@Composable
fun Speed.getBeaufortScaleColorCompose(locale: Locale = currentLocale()): Int {
    return LocalContext.current.resources.getIntArray(R.array.wind_strength_colors).getOrNull(inBeaufort) ?: 0
}

/**
 * Composable helper for cloud cover description with Locale parameter
 */
@Composable
fun Ratio.getCloudCoverDescriptionCompose(locale: Locale = currentLocale()): String? {
    val context = LocalContext.current
    return when (inPercent) {
        in 0.0..<CLOUD_COVER_SKC -> context.getString(R.string.common_weather_text_clear_sky)
        in CLOUD_COVER_SKC..<CLOUD_COVER_FEW -> context.getString(R.string.common_weather_text_mostly_clear)
        in CLOUD_COVER_FEW..<CLOUD_COVER_SCT -> context.getString(R.string.common_weather_text_partly_cloudy)
        in CLOUD_COVER_SCT..<CLOUD_COVER_BKN -> context.getString(R.string.common_weather_text_mostly_cloudy)
        in CLOUD_COVER_BKN..CLOUD_COVER_OVC -> context.getString(R.string.common_weather_text_cloudy)
        else -> null
    }
}

/**
 * Composable helper for MoonPhase description
 */
@Composable
fun MoonPhase.getDescriptionCompose(): String? {
    val context = LocalContext.current
    return getDescription(context)
}

