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

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.dimensionResource
import androidx.compose.ui.res.stringResource
import org.breezyweather.R
import org.breezyweather.common.extensions.plus
import org.breezyweather.ui.common.widgets.Material3Scaffold
import org.breezyweather.ui.common.widgets.generateCollapsedScrollBehavior
import org.breezyweather.ui.common.widgets.insets.FitStatusBarTopAppBar
import org.breezyweather.ui.settings.preference.bottomInsetItem
import org.breezyweather.ui.settings.preference.composables.PreferenceScreen
import org.breezyweather.ui.settings.preference.composables.PreferenceView
import org.breezyweather.ui.settings.preference.largeSeparatorItem
import org.breezyweather.ui.settings.preference.preferenceGroupItem
import org.breezyweather.ui.theme.originos.components.OriginSettingsDivider

@Composable
fun RootSettingsView(
    onNavigateTo: (route: String) -> Unit,
    onNavigateBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val scrollBehavior = generateCollapsedScrollBehavior()
    val settingsTitle = stringResource(R.string.action_settings)

    Material3Scaffold(
        modifier = modifier.nestedScroll(scrollBehavior.nestedScrollConnection),
        topBar = {
            FitStatusBarTopAppBar(
                title = settingsTitle,
                onBackPressed = onNavigateBack,
                actions = { AboutActivityIconButton(LocalContext.current) },
                scrollBehavior = scrollBehavior
            )
        }
    ) { paddings ->
        PreferenceScreen(
            paddingValues = paddings.plus(PaddingValues(horizontal = dimensionResource(R.dimen.normal_margin))),
            editorialTitle = settingsTitle
        ) {
            preferenceGroupItem("group_sync") {
                PreferenceView(
                    titleId = R.string.settings_background_updates,
                    iconId = R.drawable.ic_sync,
                    summaryId = R.string.settings_background_updates_summary
                ) {
                    onNavigateTo(SettingsScreenRouter.BackgroundUpdates.route)
                }
            }
            largeSeparatorItem("sep_sync")

            preferenceGroupItem("group_visual") {
                PreferenceView(
                    titleId = R.string.settings_appearance,
                    iconId = R.drawable.ic_palette,
                    summaryId = R.string.settings_appearance_summary
                ) {
                    onNavigateTo(SettingsScreenRouter.Appearance.route)
                }
                OriginSettingsDivider(hasLeadingIcon = true)
                PreferenceView(
                    titleId = R.string.settings_main,
                    iconId = R.drawable.ic_home,
                    summaryId = R.string.settings_main_summary
                ) {
                    onNavigateTo(SettingsScreenRouter.MainScreen.route)
                }
            }
            largeSeparatorItem("sep_visual")

            preferenceGroupItem("group_alerts_widgets") {
                PreferenceView(
                    titleId = R.string.settings_notifications,
                    iconId = R.drawable.ic_notifications,
                    summaryId = R.string.settings_notifications_summary
                ) {
                    onNavigateTo(SettingsScreenRouter.Notifications.route)
                }
                OriginSettingsDivider(hasLeadingIcon = true)
                PreferenceView(
                    titleId = R.string.settings_modules,
                    iconId = R.drawable.ic_widgets,
                    summaryId = R.string.settings_modules_summary
                ) {
                    onNavigateTo(SettingsScreenRouter.Widgets.route)
                }
            }
            largeSeparatorItem("sep_alerts_widgets")

            preferenceGroupItem("group_location_sources") {
                PreferenceView(
                    titleId = R.string.settings_location,
                    iconId = R.drawable.ic_location,
                    summaryId = R.string.settings_location_summary
                ) {
                    onNavigateTo(SettingsScreenRouter.Location.route)
                }
                OriginSettingsDivider(hasLeadingIcon = true)
                PreferenceView(
                    titleId = R.string.settings_weather_sources,
                    iconId = R.drawable.ic_factory,
                    summaryId = R.string.settings_weather_sources_summary
                ) {
                    onNavigateTo(SettingsScreenRouter.WeatherProviders.route)
                }
            }
            largeSeparatorItem("sep_location_sources")

            preferenceGroupItem("group_debug") {
                PreferenceView(
                    titleId = R.string.settings_debug,
                    iconId = R.drawable.ic_bug_report,
                    summaryId = R.string.settings_debug_summary
                ) {
                    onNavigateTo(SettingsScreenRouter.Debug.route)
                }
            }

            bottomInsetItem()
        }
    }
}
