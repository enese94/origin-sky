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

import android.Manifest
import android.app.Activity
import android.os.Build
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.res.dimensionResource
import androidx.compose.ui.res.stringArrayResource
import androidx.compose.ui.res.stringResource
import org.breezyweather.unit.formatting.UnitWidth
import kotlin.time.DurationUnit
import androidx.core.app.ActivityCompat
import com.google.accompanist.permissions.PermissionStatus
import com.google.accompanist.permissions.rememberPermissionState
import kotlinx.collections.immutable.ImmutableList
import org.breezyweather.BreezyWeather
import org.breezyweather.BuildConfig
import org.breezyweather.R
import org.breezyweather.background.weather.WeatherUpdateJob
import org.breezyweather.common.extensions.formatTime
import org.breezyweather.common.extensions.openApplicationDetailsSettings
import org.breezyweather.common.extensions.plus
import org.breezyweather.common.options.LocationUpdateInterval
import org.breezyweather.common.preference.EditTextPreference
import org.breezyweather.common.preference.ListPreference
import org.breezyweather.common.source.ConfigurableSource
import org.breezyweather.common.source.LocationSource
import org.breezyweather.common.source.NonFreeNetSource
import org.breezyweather.common.source.RemovedSource
import org.breezyweather.common.source.getName
import org.breezyweather.common.utils.helpers.SnackbarHelper
import org.breezyweather.domain.settings.SettingsManager
import org.breezyweather.ui.common.composables.AlertDialogLink
import org.breezyweather.ui.common.widgets.Material3ExpressiveCardListItem
import org.breezyweather.ui.common.widgets.Material3Scaffold
import org.breezyweather.ui.common.widgets.generateCollapsedScrollBehavior
import org.breezyweather.ui.common.widgets.insets.FitStatusBarTopAppBar
import org.breezyweather.ui.settings.preference.bottomInsetItem
import org.breezyweather.ui.settings.preference.clickablePreferenceItem
import org.breezyweather.ui.settings.preference.composables.EditTextPreferenceView
import org.breezyweather.ui.settings.preference.composables.ListPreferenceView
import org.breezyweather.ui.settings.preference.composables.ListPreferenceViewWithCard
import org.breezyweather.ui.settings.preference.composables.PreferenceScreen
import org.breezyweather.ui.settings.preference.composables.PreferenceView
import org.breezyweather.ui.settings.preference.composables.SectionFooter
import org.breezyweather.ui.settings.preference.composables.SectionHeader
import org.breezyweather.ui.settings.preference.largeSeparatorItem
import org.breezyweather.ui.settings.preference.preferenceGroupItem
import org.breezyweather.ui.settings.preference.sectionFooterItem
import org.breezyweather.ui.settings.preference.sectionHeaderItem
import org.breezyweather.ui.theme.originos.LocalIsOriginAtmosphericSurface
import org.breezyweather.ui.theme.originos.components.OriginSettingsDivider

@Composable
fun LocationSettingsScreen(
    context: Activity,
    onNavigateBack: () -> Unit,
    locationSources: ImmutableList<LocationSource>,
    locationUpdateInterval: LocationUpdateInterval = SettingsManager.getInstance(context).locationUpdateInterval,
    modifier: Modifier = Modifier,
) {
    val scrollBehavior = generateCollapsedScrollBehavior()
    val screenTitle = stringResource(R.string.settings_location)
    val settings = remember(context) { SettingsManager.getInstance(context) }
    val (locationSourceValues, locationSourceNames, locationSourceEnabled) = remember(context, locationSources) {
        Triple(
            locationSources.map { it.id }.toTypedArray(),
            locationSources.map { it.getName(context) }.toTypedArray(),
            locationSources.map {
                it !is RemovedSource &&
                    (it !is ConfigurableSource || it.isConfigured) &&
                    (BuildConfig.FLAVOR != "freenet" || it !is NonFreeNetSource)
            }.toTypedArray()
        )
    }
    val configurableLocationPrefs = remember(context, locationSources) {
        locationSources.filterIsInstance<ConfigurableSource>().mapNotNull { source ->
            val prefs = source.getPreferences(context)
            if (prefs.isNotEmpty()) source to prefs else null
        }
    }
    val accessCoarseLocationPermissionState =
        rememberPermissionState(permission = Manifest.permission.ACCESS_COARSE_LOCATION)
    val accessFineLocationPermissionState =
        rememberPermissionState(permission = Manifest.permission.ACCESS_FINE_LOCATION)
    val accessBackgroundLocationPermissionState = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
        rememberPermissionState(permission = Manifest.permission.ACCESS_BACKGROUND_LOCATION)
    } else {
        null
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
            if (BuildConfig.FLAVOR == "freenet") {
                clickablePreferenceItem(R.string.settings_weather_source_freenet_disclaimer) { id ->
                    val dialogLinkOpenState = remember { mutableStateOf(false) }

                    Material3ExpressiveCardListItem(
                        surface = MaterialTheme.colorScheme.secondaryContainer,
                        onSurface = MaterialTheme.colorScheme.onSecondaryContainer,
                        isFirst = true,
                        isLast = true,
                        modifier = Modifier.padding(horizontal = dimensionResource(R.dimen.small_margin))
                    ) {
                        Column(
                            modifier = Modifier.padding(
                                top = dimensionResource(R.dimen.normal_margin),
                                start = dimensionResource(R.dimen.normal_margin),
                                end = dimensionResource(R.dimen.normal_margin)
                            )
                        ) {
                            Text(
                                text = stringResource(R.string.settings_weather_source_freenet_disclaimer),
                                color = MaterialTheme.colorScheme.onSecondaryContainer,
                                style = MaterialTheme.typography.bodyMedium
                            )
                            if (BuildConfig.INSTALL_INSTRUCTIONS_LINK.startsWith("https://") &&
                                (
                                    !BuildConfig.INSTALL_INSTRUCTIONS_LINK.contains("breezy", ignoreCase = true) ||
                                        BreezyWeather.instance.isSignedByBreezy ||
                                        BreezyWeather.instance.debugMode
                                    )
                            ) {
                                TextButton(
                                    modifier = Modifier.align(Alignment.CenterHorizontally),
                                    onClick = {
                                        dialogLinkOpenState.value = true
                                    }
                                ) {
                                    Text(
                                        text = stringResource(R.string.action_learn_more)
                                    )
                                }
                            }
                        }
                    }
                    if (dialogLinkOpenState.value) {
                        AlertDialogLink(
                            onClose = { dialogLinkOpenState.value = false },
                            linkToOpen = BuildConfig.INSTALL_INSTRUCTIONS_LINK
                        )
                    }
                }
                largeSeparatorItem("sep_freenet")
            }

            sectionHeaderItem(R.string.settings_location_section_general)
            preferenceGroupItem("group_general") {
                val isOriginAtmospheric = LocalIsOriginAtmosphericSurface.current
                ListPreferenceView(
                    title = stringResource(R.string.settings_location_service),
                    selectedKey = settings.locationSource,
                    valueArray = locationSourceValues,
                    nameArray = locationSourceNames,
                    enableArray = locationSourceEnabled,
                    summary = { _, value ->
                        if (isOriginAtmospheric) null else locationSources.firstOrNull { it.id == value }?.name
                    },
                    valueText = if (isOriginAtmospheric) {
                        { _, value -> locationSources.firstOrNull { it.id == value }?.name }
                    } else null,
                    card = false,
                    onValueChanged = { sourceId ->
                        settings.locationSource = sourceId
                    }
                )
                OriginSettingsDivider()
                LocationUpdateIntervalPreferenceCard(
                    context = context,
                    locationUpdateInterval = locationUpdateInterval,
                    isFirst = false,
                    isLast = true,
                    card = false
                )
            }
            sectionFooterItem(R.string.settings_location_section_general)
            largeSeparatorItem("sep_general")

            sectionHeaderItem(R.string.location_service_native)
            preferenceGroupItem("group_native") {
                PreferenceView(
                    titleId = R.string.settings_location_access_switch_title,
                    summaryId = if (accessCoarseLocationPermissionState.status == PermissionStatus.Granted) {
                        R.string.settings_location_access_switch_summaryOn
                    } else {
                        R.string.settings_location_access_switch_summaryOff
                    },
                    onClick = {
                        if (accessCoarseLocationPermissionState.status != PermissionStatus.Granted) {
                            if (
                                ActivityCompat.shouldShowRequestPermissionRationale(
                                    context,
                                    Manifest.permission.ACCESS_COARSE_LOCATION
                                )
                            ) {
                                accessCoarseLocationPermissionState.launchPermissionRequest()
                            } else {
                                context.openApplicationDetailsSettings()
                            }
                        } else {
                            SnackbarHelper.showSnackbar(
                                context.getString(R.string.settings_location_access_permission_already_granted)
                            )
                        }
                    }
                )
                accessBackgroundLocationPermissionState?.let {
                    OriginSettingsDivider()
                    PreferenceView(
                        titleId = R.string.settings_location_access_background_title,
                        summaryId = if (it.status == PermissionStatus.Granted) {
                            R.string.settings_location_access_background_summaryOn
                        } else {
                            R.string.settings_location_access_background_summaryOff
                        },
                        enabled = accessCoarseLocationPermissionState.status == PermissionStatus.Granted,
                        onClick = {
                            if (it.status != PermissionStatus.Granted) {
                                if (
                                    ActivityCompat.shouldShowRequestPermissionRationale(
                                        context,
                                        Manifest.permission.ACCESS_BACKGROUND_LOCATION
                                    )
                                ) {
                                    it.launchPermissionRequest()
                                } else {
                                    context.openApplicationDetailsSettings()
                                }
                            } else {
                                SnackbarHelper.showSnackbar(
                                    context.getString(R.string.settings_location_access_permission_already_granted)
                                )
                            }
                        }
                    )
                }
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                    OriginSettingsDivider()
                    PreferenceView(
                        titleId = R.string.settings_location_access_precise_title,
                        summaryId = if (accessFineLocationPermissionState.status == PermissionStatus.Granted) {
                            R.string.settings_location_access_precise_summaryOn
                        } else {
                            R.string.settings_location_access_precise_summaryOff
                        },
                        enabled = accessCoarseLocationPermissionState.status == PermissionStatus.Granted,
                        onClick = {
                            if (accessFineLocationPermissionState.status != PermissionStatus.Granted) {
                                if (
                                    ActivityCompat.shouldShowRequestPermissionRationale(
                                        context,
                                        Manifest.permission.ACCESS_FINE_LOCATION
                                    )
                                ) {
                                    accessFineLocationPermissionState.launchPermissionRequest()
                                } else {
                                    context.openApplicationDetailsSettings()
                                }
                            } else {
                                SnackbarHelper.showSnackbar(
                                    context.getString(R.string.settings_location_access_permission_already_granted)
                                )
                            }
                        }
                    )
                }
            }
            sectionFooterItem(R.string.location_service_native)

            configurableLocationPrefs.forEach { (preferenceSource, prefs) ->
                largeSeparatorItem("sep_${preferenceSource.id}")
                item(
                    key = "header_${preferenceSource.id}",
                    contentType = "source_section_header"
                ) {
                    SectionHeader(title = preferenceSource.name)
                }
                preferenceGroupItem("group_${preferenceSource.id}") {
                    prefs.forEachIndexed { index, preference ->
                        if (index > 0) {
                            OriginSettingsDivider()
                        }
                        when (preference) {
                            is ListPreference -> {
                                ListPreferenceView(
                                    titleId = preference.titleId,
                                    selectedKey = preference.selectedKey,
                                    valueArrayId = preference.valueArrayId,
                                    nameArrayId = preference.nameArrayId,
                                    card = false,
                                    onValueChanged = preference.onValueChanged
                                )
                            }

                            is EditTextPreference -> {
                                EditTextPreferenceView(
                                    title = stringResource(preference.titleId),
                                    summary = { ctx, value ->
                                        preference.summary?.invoke(ctx, value)
                                    },
                                    content = preference.content ?: "",
                                    placeholder = preference.placeholder,
                                    regex = preference.regex,
                                    regexError = preference.regexError,
                                    keyboardType = preference.keyboardType,
                                    onValueChanged = preference.onValueChanged
                                )
                            }
                        }
                    }
                }
                item(
                    key = "footer_${preferenceSource.id}",
                    contentType = "source_section_footer"
                ) {
                    SectionFooter()
                }
            }

            bottomInsetItem()
        }
    }
}

@Composable
internal fun LocationUpdateIntervalPreferenceCard(
    context: android.content.Context,
    locationUpdateInterval: LocationUpdateInterval,
    isFirst: Boolean,
    isLast: Boolean,
    card: Boolean = true,
) {
    val isOriginAtmospheric = LocalIsOriginAtmosphericSurface.current
    val valueArray = stringArrayResource(R.array.location_update_rate_values)
    val rawNameArray = stringArrayResource(R.array.location_update_rates)
    val nameArray = remember(context, valueArray, rawNameArray) {
        rawNameArray.mapIndexed { index, value ->
            LocationUpdateInterval.entries.firstOrNull { it.id == valueArray[index] }?.interval?.formatTime(
                context = context,
                smallestUnit = DurationUnit.MINUTES,
                unitWidth = UnitWidth.LONG
            ) ?: value
        }.toTypedArray()
    }
    val applyValue: (String) -> Unit = remember(context) {
        { selected ->
            SettingsManager.getInstance(context).locationUpdateInterval =
                LocationUpdateInterval.getInstance(selected)
            WeatherUpdateJob.setupTask(context)
        }
    }

    if (card) {
        ListPreferenceViewWithCard(
            title = stringResource(R.string.origin_location_update_interval_title),
            summary = { _, value ->
                if (isOriginAtmospheric) null else valueArray.indexOfFirst { it == value }.let { if (it == -1) nameArray[0] else nameArray[it] }
            },
            valueText = if (isOriginAtmospheric) {
                { _, value -> valueArray.indexOfFirst { it == value }.let { if (it == -1) nameArray[0] else nameArray[it] } }
            } else null,
            selectedKey = locationUpdateInterval.id,
            valueArray = valueArray,
            nameArray = nameArray,
            withState = false,
            isFirst = isFirst,
            isLast = isLast,
            onValueChanged = applyValue
        )
    } else {
        ListPreferenceView(
            title = stringResource(R.string.origin_location_update_interval_title),
            summary = { _, value ->
                if (isOriginAtmospheric) null else valueArray.indexOfFirst { it == value }.let { if (it == -1) nameArray[0] else nameArray[it] }
            },
            valueText = if (isOriginAtmospheric) {
                { _, value -> valueArray.indexOfFirst { it == value }.let { if (it == -1) nameArray[0] else nameArray[it] } }
            } else null,
            selectedKey = locationUpdateInterval.id,
            valueArray = valueArray,
            nameArray = nameArray,
            withState = false,
            card = false,
            onValueChanged = applyValue
        )
    }
}
