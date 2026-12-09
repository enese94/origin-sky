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

package org.breezyweather.ui.settings.compose

import android.content.Context
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.res.dimensionResource
import androidx.compose.ui.res.stringResource
import org.breezyweather.R
import org.breezyweather.common.extensions.currentLocale
import org.breezyweather.common.extensions.plus
import org.breezyweather.domain.settings.SettingsManager
import org.breezyweather.ui.common.widgets.Material3Scaffold
import org.breezyweather.ui.common.widgets.generateCollapsedScrollBehavior
import org.breezyweather.ui.common.widgets.insets.FitStatusBarTopAppBar
import org.breezyweather.ui.settings.preference.bottomInsetItem
import org.breezyweather.ui.settings.preference.composables.ListPreferenceView
import org.breezyweather.ui.settings.preference.composables.PreferenceScreen
import org.breezyweather.ui.settings.preference.preferenceGroupItem
import org.breezyweather.ui.theme.originos.components.OriginSettingsDivider
import org.breezyweather.unit.distance.DistanceUnit
import org.breezyweather.unit.formatting.UnitWidth
import org.breezyweather.unit.precipitation.PrecipitationUnit
import org.breezyweather.unit.pressure.PressureUnit
import org.breezyweather.unit.speed.SpeedUnit
import org.breezyweather.unit.temperature.TemperatureUnit

@Composable
fun UnitSettingsScreen(
    context: Context,
    onNavigateBack: () -> Unit,
    updateWidgetIfNecessary: (Context) -> Unit,
    updateNotificationIfNecessary: (Context) -> Unit,
    modifier: Modifier = Modifier,
) {
    val scrollBehavior = generateCollapsedScrollBehavior()
    val settings = remember(context) { SettingsManager.getInstance(context) }
    val useMeasureFormat = settings.useMeasureFormat
    val locale = context.currentLocale
    val screenTitle = stringResource(R.string.settings_units)
    val regionalPrefLabel = stringResource(R.string.settings_regional_preference)

    val (tempValues, tempNames) = remember(context, locale, useMeasureFormat, regionalPrefLabel) {
        val allowed = TemperatureUnit.entries.filter { it != TemperatureUnit.DECI_CELSIUS }
        val values = arrayOf("auto") + allowed.map { it.id }
        val names = arrayOf(
            context.getString(
                R.string.parenthesis,
                regionalPrefLabel,
                TemperatureUnit.getDefaultUnit(locale)
                    .getDisplayName(context, locale, UnitWidth.LONG, useMeasureFormat)
            )
        ) + allowed.map {
            it.getDisplayName(context, locale, UnitWidth.LONG, useMeasureFormat)
        }
        values to names
    }
    val (precipValues, precipNames) = remember(context, locale, useMeasureFormat, regionalPrefLabel) {
        val allowed = PrecipitationUnit.entries.filter { it != PrecipitationUnit.MICROMETER }
        val values = arrayOf("auto") + allowed.map { it.id }
        val defaultUnit = PrecipitationUnit.getDefaultUnit(locale)
        val snowfallUnit = PrecipitationUnit.getDefaultSnowfallUnit(locale)
        val names = arrayOf(
            context.getString(
                R.string.parenthesis,
                regionalPrefLabel,
                if (defaultUnit != snowfallUnit) {
                    defaultUnit.getDisplayName(context, locale, UnitWidth.LONG, useMeasureFormat) +
                        "/" +
                        snowfallUnit.getDisplayName(context, locale, UnitWidth.LONG, useMeasureFormat)
                } else {
                    defaultUnit.getDisplayName(context, locale, UnitWidth.LONG, useMeasureFormat)
                }
            )
        ) + allowed.map {
            it.getDisplayName(context, locale, UnitWidth.LONG, useMeasureFormat)
        }
        values to names
    }
    val (speedValues, speedNames) = remember(context, locale, useMeasureFormat, regionalPrefLabel) {
        val allowed = SpeedUnit.entries.filter { it != SpeedUnit.CENTIMETER_PER_SECOND }
        val values = arrayOf("auto") + allowed.map { it.id }
        val names = arrayOf(
            context.getString(
                R.string.parenthesis,
                regionalPrefLabel,
                SpeedUnit.getDefaultUnit(locale)
                    .getDisplayName(context, locale, UnitWidth.LONG, useMeasureFormat)
            )
        ) + allowed.map {
            it.getDisplayName(context, locale, UnitWidth.LONG, useMeasureFormat)
        }
        values to names
    }
    val (distanceValues, distanceNames) = remember(context, locale, useMeasureFormat, regionalPrefLabel) {
        val allowed = DistanceUnit.entries
        val values = arrayOf("auto") + allowed.map { it.id }
        val names = arrayOf(
            context.getString(
                R.string.parenthesis,
                regionalPrefLabel,
                DistanceUnit.getDefaultUnit(locale)
                    .getDisplayName(context, locale, UnitWidth.LONG, useMeasureFormat)
            )
        ) + allowed.map {
            it.getDisplayName(context, locale, UnitWidth.LONG, useMeasureFormat)
        }
        values to names
    }
    val (pressureValues, pressureNames) = remember(context, locale, useMeasureFormat, regionalPrefLabel) {
        val allowed = PressureUnit.entries.filter { it != PressureUnit.PASCAL }
        val values = arrayOf("auto") + allowed.map { it.id }
        val names = arrayOf(
            context.getString(
                R.string.parenthesis,
                regionalPrefLabel,
                PressureUnit.getDefaultUnit(locale)
                    .getDisplayName(context, locale, UnitWidth.LONG, useMeasureFormat)
            )
        ) + allowed.map {
            it.getDisplayName(context, locale, UnitWidth.LONG, useMeasureFormat)
        }
        values to names
    }

    Material3Scaffold(
        modifier = modifier.nestedScroll(scrollBehavior.nestedScrollConnection),
        topBar = {
            FitStatusBarTopAppBar(
                title = screenTitle,
                onBackPressed = onNavigateBack,
                actions = { AboutActivityIconButton(context) },
                scrollBehavior = scrollBehavior
            )
        }
    ) { paddings ->
        PreferenceScreen(
            paddingValues = paddings.plus(PaddingValues(horizontal = dimensionResource(R.dimen.normal_margin))),
            editorialTitle = screenTitle
        ) {
            preferenceGroupItem("group_units") {
                ListPreferenceView(
                    title = stringResource(R.string.settings_units_temperature),
                    summary = { _, value ->
                        tempValues.indexOfFirst { it == value }.let { if (it == -1) tempNames[0] else tempNames[it] }
                    },
                    selectedKey = settings.temperatureUnit?.id ?: "auto",
                    valueArray = tempValues,
                    nameArray = tempNames,
                    onValueChanged = { temperatureUnitId ->
                        settings.temperatureUnit = if (temperatureUnitId != "auto") {
                            TemperatureUnit.getUnit(temperatureUnitId)
                        } else {
                            null
                        }
                        updateWidgetIfNecessary(context)
                        updateNotificationIfNecessary(context)
                    }
                )

                OriginSettingsDivider()

                ListPreferenceView(
                    title = stringResource(R.string.settings_units_precipitation),
                    summary = { _, value ->
                        precipValues.indexOfFirst { it == value }.let { if (it == -1) precipNames[0] else precipNames[it] }
                    },
                    selectedKey = settings.precipitationUnit?.id ?: "auto",
                    valueArray = precipValues,
                    nameArray = precipNames,
                    onValueChanged = { precipitationUnitId ->
                        settings.precipitationUnit = if (precipitationUnitId != "auto") {
                            PrecipitationUnit.getUnit(precipitationUnitId)
                        } else {
                            null
                        }
                        updateWidgetIfNecessary(context)
                        updateNotificationIfNecessary(context)
                    }
                )

                OriginSettingsDivider()

                ListPreferenceView(
                    title = stringResource(R.string.settings_units_speed),
                    summary = { _, value ->
                        speedValues.indexOfFirst { it == value }.let { if (it == -1) speedNames[0] else speedNames[it] }
                    },
                    selectedKey = settings.speedUnit?.id ?: "auto",
                    valueArray = speedValues,
                    nameArray = speedNames,
                    onValueChanged = { speedUnitId ->
                        settings.speedUnit = if (speedUnitId != "auto") {
                            SpeedUnit.getUnit(speedUnitId)
                        } else {
                            null
                        }
                        updateWidgetIfNecessary(context)
                        updateNotificationIfNecessary(context)
                    }
                )

                OriginSettingsDivider()

                ListPreferenceView(
                    title = stringResource(R.string.settings_units_distance),
                    summary = { _, value ->
                        distanceValues.indexOfFirst { it == value }.let { if (it == -1) distanceNames[0] else distanceNames[it] }
                    },
                    selectedKey = settings.distanceUnit?.id ?: "auto",
                    valueArray = distanceValues,
                    nameArray = distanceNames,
                    onValueChanged = { distanceUnitId ->
                        settings.distanceUnit = if (distanceUnitId != "auto") {
                            DistanceUnit.getUnit(distanceUnitId)
                        } else {
                            null
                        }
                        updateWidgetIfNecessary(context)
                        updateNotificationIfNecessary(context)
                    }
                )

                OriginSettingsDivider()

                ListPreferenceView(
                    title = stringResource(R.string.settings_units_pressure),
                    summary = { _, value ->
                        pressureValues.indexOfFirst { it == value }.let { if (it == -1) pressureNames[0] else pressureNames[it] }
                    },
                    selectedKey = settings.pressureUnit?.id ?: "auto",
                    valueArray = pressureValues,
                    nameArray = pressureNames,
                    onValueChanged = { pressureUnitId ->
                        settings.pressureUnit = if (pressureUnitId != "auto") {
                            PressureUnit.getUnit(pressureUnitId)
                        } else {
                            null
                        }
                        updateWidgetIfNecessary(context)
                        updateNotificationIfNecessary(context)
                    }
                )
            }

            bottomInsetItem()
        }
    }
}
