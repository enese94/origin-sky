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

import android.app.Activity
import android.app.UiModeManager
import android.content.Context
import android.os.Build
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.res.dimensionResource
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringArrayResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.breezyweather.BreezyWeather
import org.breezyweather.BuildConfig
import org.breezyweather.R
import org.breezyweather.common.extensions.currentLocale
import org.breezyweather.common.extensions.getFormattedTime
import org.breezyweather.common.extensions.is12Hour
import org.breezyweather.common.extensions.plus
import org.breezyweather.common.extensions.toBitmap
import org.breezyweather.common.extensions.uiModeManager
import org.breezyweather.common.options.DarkMode
import org.breezyweather.common.options.DarkModeLocation
import org.breezyweather.common.options.appearance.OriginGlassStyle
import org.breezyweather.common.utils.helpers.IntentHelper
import org.breezyweather.domain.settings.SettingsManager
import org.breezyweather.ui.common.composables.AlertDialogLink
import org.breezyweather.ui.common.composables.AlertDialogNoPadding
import org.breezyweather.ui.common.widgets.Material3Scaffold
import org.breezyweather.ui.common.widgets.generateCollapsedScrollBehavior
import org.breezyweather.ui.common.widgets.insets.FitStatusBarTopAppBar
import org.breezyweather.ui.settings.preference.bottomInsetItem
import org.breezyweather.ui.settings.preference.composables.CalendarPreferenceView
import org.breezyweather.ui.settings.preference.composables.LanguagePreferenceView
import org.breezyweather.ui.settings.preference.composables.ListPreferenceView
import org.breezyweather.ui.settings.preference.composables.PreferenceScreen
import org.breezyweather.ui.settings.preference.composables.PreferenceView
import org.breezyweather.ui.settings.preference.largeSeparatorItem
import org.breezyweather.ui.settings.preference.preferenceGroupItem
import org.breezyweather.ui.settings.preference.sectionFooterItem
import org.breezyweather.ui.settings.preference.sectionHeaderItem
import org.breezyweather.ui.theme.originos.LocalIsOriginAtmosphericSurface
import org.breezyweather.ui.theme.originos.OriginTheme
import org.breezyweather.ui.theme.originos.components.OriginSettingsDivider
import org.breezyweather.ui.theme.resource.ResourcesProviderFactory
import org.breezyweather.ui.theme.resource.providers.ResourceProvider

@Composable
fun AppearanceSettingsScreen(
    context: Context,
    onNavigateTo: (route: String) -> Unit,
    onNavigateBack: () -> Unit,
    darkMode: DarkMode,
    originGlassStyle: OriginGlassStyle,
    updateWidgetIfNecessary: (Context) -> Unit,
    modifier: Modifier = Modifier,
) {
    val scrollBehavior = generateCollapsedScrollBehavior()
    val screenTitle = stringResource(R.string.settings_appearance)
    val settings = remember(context) { SettingsManager.getInstance(context) }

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
            sectionHeaderItem(R.string.settings_appearance_section_regional)
            preferenceGroupItem("group_regional") {
                LanguagePreferenceView(
                    titleId = R.string.settings_appearance_language_title,
                    card = false
                )
                OriginSettingsDivider()
                PreferenceView(
                    titleId = R.string.settings_units,
                    summaryId = R.string.settings_units_summary
                ) {
                    onNavigateTo(SettingsScreenRouter.Unit.route)
                }
                OriginSettingsDivider()
                CalendarPreferenceView(
                    titleId = R.string.settings_appearance_calendar_title,
                    card = false
                )
            }
            sectionFooterItem(R.string.settings_appearance_section_regional)

            largeSeparatorItem("sep_regional")

            sectionHeaderItem(R.string.settings_appearance_section_theme)
            preferenceGroupItem("group_theme") {
                val styleValues = stringArrayResource(R.array.origin_glass_style_values)
                val styleNames = stringArrayResource(R.array.origin_glass_styles)
                ListPreferenceView(
                    title = stringResource(R.string.settings_appearance_glass_style_title),
                    summary = { ctx, value ->
                        val style = OriginGlassStyle.getInstance(value)
                        ctx.getString(style.summaryId)
                    },
                    valueText = { ctx, value ->
                        val style = OriginGlassStyle.getInstance(value)
                        ctx.getString(style.nameId)
                    },
                    selectedKey = originGlassStyle.id,
                    valueArray = styleValues,
                    nameArray = styleNames,
                    card = false,
                    onValueChanged = { newValue ->
                        settings.originGlassStyle = OriginGlassStyle.getInstance(newValue)
                        updateWidgetIfNecessary(context)
                    }
                )
                OriginSettingsDivider()

                val darkModeValues = stringArrayResource(R.array.dark_mode_values)
                val rawDarkModeNames = stringArrayResource(R.array.dark_modes)
                val darkModeNames = remember(context, rawDarkModeNames) {
                    rawDarkModeNames.mapIndexed { index, string ->
                        if (index == 0) {
                            context.getString(
                                R.string.parenthesis,
                                context.getString(R.string.settings_follow_system),
                                when (context.uiModeManager?.nightMode) {
                                    UiModeManager.MODE_NIGHT_NO -> context.getString(R.string.settings_color_light)
                                    UiModeManager.MODE_NIGHT_YES -> context.getString(R.string.settings_color_dark)
                                    UiModeManager.MODE_NIGHT_AUTO -> {
                                        context.getString(R.string.settings_appearance_dark_mode_locations_day_night)
                                    }
                                    UiModeManager.MODE_NIGHT_CUSTOM -> context.getString(
                                        R.string.settings_appearance_dark_mode_custom,
                                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                                            context.uiModeManager!!.customNightModeStart.getFormattedTime(
                                                context.currentLocale,
                                                context.is12Hour
                                            )
                                        } else {
                                            context.getString(R.string.null_data_text)
                                        },
                                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                                            context.uiModeManager!!.customNightModeEnd.getFormattedTime(
                                                context.currentLocale,
                                                context.is12Hour
                                            )
                                        } else {
                                            context.getString(R.string.null_data_text)
                                        }
                                    )
                                    else -> context.getString(R.string.settings_color_light)
                                }
                            )
                        } else {
                            string
                        }
                    }.toTypedArray()
                }
                ListPreferenceView(
                    title = stringResource(R.string.settings_appearance_dark_mode_title),
                    summary = { _, value ->
                        darkModeValues.indexOfFirst { it == value }.let { if (it == -1) darkModeNames[0] else darkModeNames[it] }
                    },
                    selectedKey = darkMode.id,
                    valueArray = darkModeValues,
                    nameArray = darkModeNames,
                    card = false,
                    withState = false,
                    onValueChanged = {
                        val newDarkMode = DarkMode.getInstance(it)
                        settings.darkMode = newDarkMode
                        BreezyWeather.instance.updateDayNightMode(newDarkMode.value)
                    }
                )
                OriginSettingsDivider()

                // Always “Follow day/night” when selected app dark mode is “Always light”:
                ListPreferenceView(
                    titleId = R.string.settings_appearance_dark_mode_locations_title,
                    selectedKey = if (darkMode == DarkMode.LIGHT) {
                        DarkModeLocation.DAY_NIGHT.id
                    } else {
                        DarkModeLocation.getInstance(settings.dayNightModeForLocations).id
                    },
                    valueArrayId = R.array.dark_mode_location_values,
                    nameArrayId = R.array.dark_modes_location,
                    card = false,
                    enabled = darkMode != DarkMode.LIGHT,
                    onValueChanged = {
                        val newDarkModeLocation = DarkModeLocation.getInstance(it)
                        settings.dayNightModeForLocations = newDarkModeLocation.value
                    }
                )
                OriginSettingsDivider()

                val dialogIconPackOpenState = rememberSaveable { mutableStateOf(false) }
                val dialogLinkOpenState = rememberSaveable { mutableStateOf(false) }
                val iconProviderState = rememberSaveable {
                    mutableStateOf(settings.iconProvider)
                }
                val listProviderState = remember {
                    mutableStateOf(listOf<ResourceProvider>())
                }
                val isOriginAtmospheric = LocalIsOriginAtmosphericSurface.current
                var activeProviderName by remember(iconProviderState.value) {
                    mutableStateOf<String?>(null)
                }
                LaunchedEffect(iconProviderState.value) {
                    activeProviderName = withContext(Dispatchers.IO) {
                        ResourcesProviderFactory
                            .getNewInstance(iconProviderState.value)
                            .providerName
                    }
                }

                PreferenceView(
                    title = stringResource(R.string.settings_appearance_icon_pack_title),
                    summary = activeProviderName
                ) {
                    dialogIconPackOpenState.value = true
                }
                LaunchedEffect(dialogIconPackOpenState.value) {
                    if (dialogIconPackOpenState.value) {
                        listProviderState.value = withContext(Dispatchers.IO) {
                            ResourcesProviderFactory.getProviderList(BreezyWeather.instance)
                        }
                    }
                }
                if (dialogIconPackOpenState.value) {
                    val actionColor = if (isOriginAtmospheric) {
                        OriginTheme.colors.accentPrimary
                    } else {
                        MaterialTheme.colorScheme.primary
                    }

                    AlertDialogNoPadding(
                        onDismissRequest = {
                            dialogIconPackOpenState.value = false
                        },
                        dismissButton = if (BuildConfig.ICON_PACKS_LINK.startsWith("https://")) {
                            {
                                TextButton(
                                    onClick = {
                                        dialogLinkOpenState.value = true
                                    }
                                ) {
                                    Text(
                                        text = stringResource(R.string.settings_icon_packs_get_more),
                                        color = actionColor,
                                        style = MaterialTheme.typography.labelLarge
                                    )
                                }
                            }
                        } else {
                            null
                        },
                        confirmButton = {
                            TextButton(
                                onClick = {
                                    dialogIconPackOpenState.value = false
                                }
                            ) {
                                Text(
                                    text = stringResource(R.string.action_close),
                                    color = actionColor,
                                    style = MaterialTheme.typography.labelLarge
                                )
                            }
                        },
                        title = {
                            Text(
                                text = stringResource(R.string.settings_icon_packs_title),
                                color = if (isOriginAtmospheric) OriginTheme.colors.onGlassPrimary else MaterialTheme.colorScheme.onSurface,
                                style = MaterialTheme.typography.headlineSmall
                            )
                        },
                        text = {
                            LazyColumn(
                                modifier = Modifier.fillMaxWidth(),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                items(
                                    items = listProviderState.value,
                                    key = { it.packageName },
                                    contentType = { "icon_pack_item" }
                                ) { iconPack ->
                                    val iconBitmap = remember(iconPack.packageName) {
                                        iconPack.providerIcon?.toBitmap()?.asImageBitmap()
                                    }
                                    ListItem(
                                        colors = ListItemDefaults.colors(
                                            containerColor = androidx.compose.ui.graphics.Color.Transparent
                                        ),
                                        headlineContent = {
                                            Text(
                                                text = iconPack.providerName ?: "",
                                                color = if (isOriginAtmospheric) OriginTheme.colors.onGlassPrimary else MaterialTheme.colorScheme.onSurface
                                            )
                                        },
                                        modifier = Modifier.clickable {
                                            SettingsManager.getInstance(context).iconProvider = iconPack.packageName
                                            iconProviderState.value = iconPack.packageName
                                            dialogIconPackOpenState.value = false
                                        },
                                        leadingContent = {
                                            iconBitmap?.let { bitmap ->
                                                Image(
                                                    bitmap,
                                                    contentDescription = iconPack.providerName,
                                                    modifier = Modifier
                                                        .height(42.dp)
                                                        .width(42.dp)
                                                )
                                            }
                                        },
                                        trailingContent = {
                                            IconButton(
                                                onClick = {
                                                    IntentHelper.startPreviewIconActivity(
                                                        context as Activity,
                                                        iconPack.packageName
                                                    )
                                                },
                                                modifier = Modifier.clip(CircleShape)
                                            ) {
                                                Icon(
                                                    painterResource(R.drawable.ic_search),
                                                    contentDescription = stringResource(
                                                        R.string.settings_icon_packs_check_details
                                                    ),
                                                    tint = if (isOriginAtmospheric) OriginTheme.colors.onGlassSecondary else MaterialTheme.colorScheme.onSurface
                                                )
                                            }
                                        }
                                    )
                                }
                            }
                        }
                    )
                }
                if (dialogLinkOpenState.value) {
                    AlertDialogLink(
                        onClose = { dialogLinkOpenState.value = false },
                        linkToOpen = BuildConfig.ICON_PACKS_LINK
                    )
                }
            }
            sectionFooterItem(R.string.settings_appearance_section_theme)

            bottomInsetItem()
        }
    }
}
