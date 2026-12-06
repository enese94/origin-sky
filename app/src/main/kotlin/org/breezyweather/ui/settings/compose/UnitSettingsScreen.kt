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
    val useMeasureFormat = SettingsManager.getInstance(context).useMeasureFormat
    val screenTitle = stringResource(R.string.settings_units)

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
                val allowedTemperatureUnits = TemperatureUnit.entries.filter { it != TemperatureUnit.DECI_CELSIUS }
                val tempValues = arrayOf("auto") + allowedTemperatureUnits.map { it.id }
                val tempNames = arrayOf(
                    stringResource(
                        R.string.parenthesis,
                        stringResource(R.string.settings_regional_preference),
                        TemperatureUnit.getDefaultUnit(context.currentLocale)
                            .getDisplayName(context, context.currentLocale, UnitWidth.LONG, useMeasureFormat)
                    )
                ) + allowedTemperatureUnits.map {
                    it.getDisplayName(context, context.currentLocale, UnitWidth.LONG, useMeasureFormat)
                }
                ListPreferenceView(
                    title = stringResource(R.string.settings_units_temperature),
                    summary = { _, value ->
                        tempValues.indexOfFirst { it == value }.let { if (it == -1) tempNames[0] else tempNames[it] }
                    },
                    selectedKey = SettingsManager.getInstance(context).temperatureUnit?.id ?: "auto",
                    valueArray = tempValues,
                    nameArray = tempNames,
                    onValueChanged = { temperatureUnitId ->
                        SettingsManager.getInstance(context).temperatureUnit = if (temperatureUnitId != "auto") {
                            TemperatureUnit.getUnit(temperatureUnitId)
                        } else {
                            null
                        }
                        updateWidgetIfNecessary(context)
                        updateNotificationIfNecessary(context)
                    }
                )

                OriginSettingsDivider()

                val allowedPrecipitationUnits = PrecipitationUnit.entries.filter { it != PrecipitationUnit.MICROMETER }
                val precipValues = arrayOf("auto") + allowedPrecipitationUnits.map { it.id }
                val defaultUnit = PrecipitationUnit.getDefaultUnit(context.currentLocale)
                val snowfallUnit = PrecipitationUnit.getDefaultSnowfallUnit(context.currentLocale)
                val precipNames = arrayOf(
                    stringResource(
                        R.string.parenthesis,
                        stringResource(R.string.settings_regional_preference),
                        if (defaultUnit != snowfallUnit) {
                            defaultUnit.getDisplayName(
                                context,
                                context.currentLocale,
                                UnitWidth.LONG,
                                useMeasureFormat
                            ) +
                                "/" +
                                snowfallUnit.getDisplayName(
                                    context,
                                    context.currentLocale,
                                    UnitWidth.LONG,
                                    useMeasureFormat
                                )
                        } else {
                            defaultUnit.getDisplayName(context, context.currentLocale, UnitWidth.LONG, useMeasureFormat)
                        }
                    )
                ) + allowedPrecipitationUnits.map {
                    it.getDisplayName(context, context.currentLocale, UnitWidth.LONG, useMeasureFormat)
                }
                ListPreferenceView(
                    title = stringResource(R.string.settings_units_precipitation),
                    summary = { _, value ->
                        precipValues.indexOfFirst { it == value }.let { if (it == -1) precipNames[0] else precipNames[it] }
                    },
                    selectedKey = SettingsManager.getInstance(context).precipitationUnit?.id ?: "auto",
                    valueArray = precipValues,
                    nameArray = precipNames,
                    onValueChanged = { precipitationUnitId ->
                        SettingsManager.getInstance(context).precipitationUnit = if (precipitationUnitId != "auto") {
                            PrecipitationUnit.getUnit(precipitationUnitId)
                        } else {
                            null
                        }
                        updateWidgetIfNecessary(context)
                        updateNotificationIfNecessary(context)
                    }
                )

                OriginSettingsDivider()

                val allowedSpeedUnits = SpeedUnit.entries.filter { it != SpeedUnit.CENTIMETER_PER_SECOND }
                val speedValues = arrayOf("auto") + allowedSpeedUnits.map { it.id }
                val speedNames = arrayOf(
                    stringResource(
                        R.string.parenthesis,
                        stringResource(R.string.settings_regional_preference),
                        SpeedUnit.getDefaultUnit(context.currentLocale)
                            .getDisplayName(context, context.currentLocale, UnitWidth.LONG, useMeasureFormat)
                    )
                ) + allowedSpeedUnits.map {
                    it.getDisplayName(context, context.currentLocale, UnitWidth.LONG, useMeasureFormat)
                }
                ListPreferenceView(
                    title = stringResource(R.string.settings_units_speed),
                    summary = { _, value ->
                        speedValues.indexOfFirst { it == value }.let { if (it == -1) speedNames[0] else speedNames[it] }
                    },
                    selectedKey = SettingsManager.getInstance(context).speedUnit?.id ?: "auto",
                    valueArray = speedValues,
                    nameArray = speedNames,
                    onValueChanged = { speedUnitId ->
                        SettingsManager.getInstance(context).speedUnit = if (speedUnitId != "auto") {
                            SpeedUnit.getUnit(speedUnitId)
                        } else {
                            null
                        }
                        updateWidgetIfNecessary(context)
                        updateNotificationIfNecessary(context)
                    }
                )

                OriginSettingsDivider()

                val allowedDistanceUnits = DistanceUnit.entries
                val distanceValues = arrayOf("auto") + allowedDistanceUnits.map { it.id }
                val distanceNames = arrayOf(
                    stringResource(
                        R.string.parenthesis,
                        stringResource(R.string.settings_regional_preference),
                        DistanceUnit.getDefaultUnit(context.currentLocale)
                            .getDisplayName(context, context.currentLocale, UnitWidth.LONG, useMeasureFormat)
                    )
                ) + allowedDistanceUnits.map {
                    it.getDisplayName(context, context.currentLocale, UnitWidth.LONG, useMeasureFormat)
                }
                ListPreferenceView(
                    title = stringResource(R.string.settings_units_distance),
                    summary = { _, value ->
                        distanceValues.indexOfFirst { it == value }.let { if (it == -1) distanceNames[0] else distanceNames[it] }
                    },
                    selectedKey = SettingsManager.getInstance(context).distanceUnit?.id ?: "auto",
                    valueArray = distanceValues,
                    nameArray = distanceNames,
                    onValueChanged = { distanceUnitId ->
                        SettingsManager.getInstance(context).distanceUnit = if (distanceUnitId != "auto") {
                            DistanceUnit.getUnit(distanceUnitId)
                        } else {
                            null
                        }
                        updateWidgetIfNecessary(context)
                        updateNotificationIfNecessary(context)
                    }
                )

                OriginSettingsDivider()

                val allowedPressureUnits = PressureUnit.entries.filter { it != PressureUnit.PASCAL }
                val pressureValues = arrayOf("auto") + allowedPressureUnits.map { it.id }
                val pressureNames = arrayOf(
                    stringResource(
                        R.string.parenthesis,
                        stringResource(R.string.settings_regional_preference),
                        PressureUnit.getDefaultUnit(context.currentLocale)
                            .getDisplayName(context, context.currentLocale, UnitWidth.LONG, useMeasureFormat)
                    )
                ) + allowedPressureUnits.map {
                    it.getDisplayName(context, context.currentLocale, UnitWidth.LONG, useMeasureFormat)
                }
                ListPreferenceView(
                    title = stringResource(R.string.settings_units_pressure),
                    summary = { _, value ->
                        pressureValues.indexOfFirst { it == value }.let { if (it == -1) pressureNames[0] else pressureNames[it] }
                    },
                    selectedKey = SettingsManager.getInstance(context).pressureUnit?.id ?: "auto",
                    valueArray = pressureValues,
                    nameArray = pressureNames,
                    onValueChanged = { pressureUnitId ->
                        SettingsManager.getInstance(context).pressureUnit = if (pressureUnitId != "auto") {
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
