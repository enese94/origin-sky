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

import android.annotation.SuppressLint
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.provider.Settings
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AlertDialogDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.dimensionResource
import androidx.compose.ui.res.stringArrayResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.core.net.toUri
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import kotlinx.coroutines.delay
import org.breezyweather.R
import org.breezyweather.background.weather.OriginBackgroundSyncManager
import org.breezyweather.background.weather.WeatherUpdateJob
import org.breezyweather.common.extensions.currentLocale
import org.breezyweather.common.extensions.formatTime
import org.breezyweather.common.extensions.getFormattedDate
import org.breezyweather.common.extensions.plus
import org.breezyweather.common.extensions.powerManager
import org.breezyweather.common.options.LocationUpdateInterval
import org.breezyweather.common.options.UpdateInterval
import org.breezyweather.common.utils.helpers.SnackbarHelper
import org.breezyweather.domain.settings.SettingsManager
import org.breezyweather.ui.common.widgets.Material3Scaffold
import org.breezyweather.ui.common.widgets.generateCollapsedScrollBehavior
import org.breezyweather.ui.common.widgets.insets.FitStatusBarTopAppBar
import org.breezyweather.ui.settings.activities.WorkerInfoActivity
import org.breezyweather.ui.settings.preference.bottomInsetItem
import org.breezyweather.ui.settings.preference.composables.ListPreferenceView
import org.breezyweather.ui.settings.preference.composables.PreferenceScreen
import org.breezyweather.ui.settings.preference.composables.PreferenceView
import org.breezyweather.ui.settings.preference.composables.SwitchPreferenceView
import org.breezyweather.ui.settings.preference.largeSeparatorItem
import org.breezyweather.ui.settings.preference.preferenceGroupItem
import org.breezyweather.ui.settings.preference.sectionFooterItem
import org.breezyweather.ui.settings.preference.sectionHeaderItem
import org.breezyweather.ui.theme.originos.LocalIsOriginAtmosphericSurface
import org.breezyweather.ui.theme.originos.OriginGlassSpecs
import org.breezyweather.ui.theme.originos.OriginGlassSurfaceRole
import org.breezyweather.ui.theme.originos.OriginTheme
import org.breezyweather.ui.theme.originos.components.OriginSettingsDivider
import org.breezyweather.unit.formatting.UnitWidth
import org.breezyweather.unit.formatting.format
import java.util.Date
import kotlin.time.DurationUnit

@Composable
fun BackgroundSettingsScreen(
    context: Context,
    updateInterval: UpdateInterval,
    onNavigateBack: () -> Unit,
    modifier: Modifier = Modifier,
    locationUpdateInterval: LocationUpdateInterval = SettingsManager.getInstance(context).locationUpdateInterval,
) {
    val uriHandler = LocalUriHandler.current
    val scrollBehavior = generateCollapsedScrollBehavior()
    val screenTitle = stringResource(R.string.settings_background_updates)
    val settings = remember(context) { SettingsManager.getInstance(context) }
    val lifecycleOwner = LocalLifecycleOwner.current
    var isUnrestricted by remember(context) {
        mutableStateOf(context.powerManager.isIgnoringBatteryOptimizations(context.packageName))
    }
    DisposableEffect(context, lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                isUnrestricted = context.powerManager.isIgnoringBatteryOptimizations(context.packageName)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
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
            sectionHeaderItem(R.string.settings_background_updates_section_general)
            preferenceGroupItem("group_general") {
                val valueArray = stringArrayResource(R.array.automatic_refresh_rate_values)
                val rawNameArray = stringArrayResource(R.array.automatic_refresh_rates)
                val nameArray = remember(context, valueArray, rawNameArray) {
                    rawNameArray.mapIndexed { index, value ->
                        UpdateInterval.entries.firstOrNull { it.id == valueArray[index] }?.let { interval ->
                            interval.interval?.formatTime(
                                context = context,
                                smallestUnit = DurationUnit.MINUTES,
                                unitWidth = UnitWidth.LONG
                            )
                        } ?: value
                    }.toTypedArray()
                }
                val dialogNeverRefreshOpenState = remember { mutableStateOf(false) }
                val isOriginAtmospheric = LocalIsOriginAtmosphericSurface.current
                ListPreferenceView(
                    title = stringResource(R.string.settings_background_updates_refresh_title),
                    summary = { _, value ->
                        if (isOriginAtmospheric) null else valueArray.indexOfFirst { it == value }.let { if (it == -1) nameArray[0] else nameArray[it] }
                    },
                    valueText = { _, value ->
                        valueArray.indexOfFirst { it == value }.let { if (it == -1) nameArray[0] else nameArray[it] }
                    },
                    selectedKey = updateInterval.id,
                    valueArray = valueArray,
                    nameArray = nameArray,
                    card = false,
                    withState = false,
                    onValueChanged = {
                        val newValue = UpdateInterval.getInstance(it)
                        if (newValue == UpdateInterval.INTERVAL_NEVER) {
                            dialogNeverRefreshOpenState.value = true
                        } else {
                            SettingsManager
                                .getInstance(context)
                                .updateInterval = UpdateInterval.getInstance(it)
                            WeatherUpdateJob.setupTask(context)
                        }
                    }
                )
                if (dialogNeverRefreshOpenState.value) {
                    var timeLeft by remember { mutableIntStateOf(10) }
                    LaunchedEffect(key1 = timeLeft) {
                        while (timeLeft > 0) {
                            delay(1000L)
                            --timeLeft
                        }
                    }
                    val dialogSpec = if (isOriginAtmospheric) {
                        OriginGlassSpecs.resolve(
                            style = OriginTheme.glassStyle,
                            colors = OriginTheme.colors,
                            role = OriginGlassSurfaceRole.DIALOG
                        )
                    } else {
                        null
                    }
                    val actionColor = if (isOriginAtmospheric) OriginTheme.colors.accentPrimary else MaterialTheme.colorScheme.primary
                    AlertDialog(
                        onDismissRequest = { dialogNeverRefreshOpenState.value = false },
                        containerColor = dialogSpec?.modalContainerColor ?: AlertDialogDefaults.containerColor,
                        shape = RoundedCornerShape(26.dp),
                        text = {
                            Column(
                                modifier = Modifier.verticalScroll(rememberScrollState())
                            ) {
                                Text(
                                    text = stringResource(R.string.settings_background_updates_refresh_never_warning1),
                                    color = if (isOriginAtmospheric) OriginTheme.colors.onGlassSecondary else MaterialTheme.colorScheme.onSurfaceVariant,
                                    style = MaterialTheme.typography.bodyMedium
                                )
                                Spacer(modifier = Modifier.height(dimensionResource(R.dimen.normal_margin)))
                                Text(
                                    text = stringResource(
                                        R.string.settings_background_updates_refresh_never_warning2,
                                        5
                                    ),
                                    color = if (isOriginAtmospheric) OriginTheme.colors.onGlassSecondary else MaterialTheme.colorScheme.onSurfaceVariant,
                                    style = MaterialTheme.typography.bodyMedium
                                )
                                Spacer(modifier = Modifier.height(dimensionResource(R.dimen.normal_margin)))
                                Text(
                                    text = stringResource(R.string.settings_background_updates_refresh_never_warning3),
                                    color = if (isOriginAtmospheric) OriginTheme.colors.onGlassSecondary else MaterialTheme.colorScheme.onSurfaceVariant,
                                    style = MaterialTheme.typography.bodyMedium
                                )
                            }
                        },
                        confirmButton = {
                            TextButton(
                                onClick = {
                                    dialogNeverRefreshOpenState.value = false
                                    SettingsManager
                                        .getInstance(context)
                                        .updateInterval = UpdateInterval.INTERVAL_NEVER
                                    WeatherUpdateJob.setupTask(context)
                                },
                                enabled = timeLeft == 0
                            ) {
                                Text(
                                    text = if (timeLeft > 0) {
                                        stringResource(
                                            R.string.parenthesis,
                                            stringResource(R.string.action_continue),
                                            timeLeft.format(decimals = 0, locale = context.currentLocale)
                                        )
                                    } else {
                                        stringResource(R.string.action_continue)
                                    },
                                    color = actionColor.copy(alpha = if (timeLeft == 0) 1f else 0.45f),
                                    style = MaterialTheme.typography.labelLarge
                                )
                            }
                        },
                        dismissButton = {
                            TextButton(
                                onClick = {
                                    dialogNeverRefreshOpenState.value = false
                                }
                            ) {
                                Text(
                                    text = stringResource(android.R.string.cancel),
                                    color = actionColor,
                                    style = MaterialTheme.typography.labelLarge
                                )
                            }
                        }
                    )
                }

                OriginSettingsDivider()

                LocationUpdateIntervalPreferenceCard(
                    context = context,
                    locationUpdateInterval = locationUpdateInterval,
                    isFirst = false,
                    isLast = false,
                    card = false
                )

                OriginSettingsDivider()

                SwitchPreferenceView(
                    titleId = R.string.settings_background_updates_refresh_skip_when_battery_low,
                    summaryOnId = R.string.settings_enabled,
                    summaryOffId = R.string.settings_disabled,
                    checked = settings.ignoreUpdatesWhenBatteryLow,
                    enabled = updateInterval != UpdateInterval.INTERVAL_NEVER,
                    card = false,
                    onValueChanged = {
                        settings.ignoreUpdatesWhenBatteryLow = it
                        WeatherUpdateJob.setupTask(context)
                    }
                )
            }
            sectionFooterItem(R.string.settings_background_updates_section_general)

            largeSeparatorItem("sep_general")

            sectionHeaderItem(R.string.origin_power_section_title)
            preferenceGroupItem("group_power") {
                SwitchPreferenceView(
                    titleId = R.string.origin_power_resilient_sync_title,
                    summaryOnId = R.string.origin_power_resilient_sync_summary,
                    summaryOffId = R.string.origin_power_resilient_sync_summary,
                    checked = settings.isOriginPowerResilientSyncEnabled,
                    card = false,
                    onValueChanged = {
                        settings.isOriginPowerResilientSyncEnabled = it
                    }
                )
                OriginSettingsDivider()
                PreferenceView(
                    title = stringResource(R.string.origin_power_vivo_settings_title),
                    summary = stringResource(
                        if (isUnrestricted) {
                            R.string.origin_power_status_unrestricted
                        } else {
                            R.string.origin_power_status_restricted
                        }
                    )
                ) {
                    OriginBackgroundSyncManager.openOriginBatterySettings(context)
                }
            }
            sectionFooterItem(R.string.origin_power_section_title)

            largeSeparatorItem("sep_power")

            sectionHeaderItem(R.string.settings_background_updates_section_troubleshoot)
            preferenceGroupItem("group_troubleshoot") {
                PreferenceView(
                    titleId = R.string.settings_background_updates_battery_optimization,
                    summaryId = R.string.settings_background_updates_battery_optimization_summary
                ) {
                    val packageName: String = context.packageName
                    if (!context.powerManager.isIgnoringBatteryOptimizations(packageName)) {
                        try {
                            @SuppressLint("BatteryLife")
                            val intent = Intent().apply {
                                action = Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS
                                data = "package:$packageName".toUri()
                                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                            }
                            context.startActivity(intent)
                        } catch (e: ActivityNotFoundException) {
                            SnackbarHelper.showSnackbar(
                                context.getString(
                                    R.string.settings_background_updates_battery_optimization_activity_not_found
                                )
                            )
                        }
                    } else {
                        SnackbarHelper.showSnackbar(
                            context.getString(R.string.settings_background_updates_battery_optimization_disabled)
                        )
                    }
                }
                OriginSettingsDivider()
                PreferenceView(
                    titleId = R.string.settings_background_updates_dont_kill_my_app_title,
                    summaryId = R.string.settings_background_updates_dont_kill_my_app_summary
                ) {
                    uriHandler.openUri("https://dontkillmyapp.com/")
                }
                OriginSettingsDivider()
                val lastUpdateTimestamp = settings.weatherUpdateLastTimestamp
                val lastUpdateSummary = remember(context, lastUpdateTimestamp) {
                    if (lastUpdateTimestamp > 0) {
                        context.getString(
                            R.string.settings_background_updates_worker_info_summary,
                            Date(lastUpdateTimestamp).getFormattedDate("yyyy-MM-dd HH:mm")
                        )
                    } else {
                        null
                    }
                }
                PreferenceView(
                    title = stringResource(R.string.settings_background_updates_worker_info_title),
                    summary = lastUpdateSummary
                ) {
                    context.startActivity(Intent(context, WorkerInfoActivity::class.java))
                }
            }
            sectionFooterItem(R.string.settings_background_updates_section_troubleshoot)

            bottomInsetItem()
        }
    }
}
