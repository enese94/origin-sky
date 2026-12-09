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

package org.breezyweather.ui.settings.preference.composables

import android.app.LocaleManager
import android.content.Context
import android.os.Build
import android.os.LocaleList
import androidx.annotation.ArrayRes
import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.appcompat.app.AppCompatDelegate
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemColors
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.dimensionResource
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringArrayResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.core.os.LocaleListCompat
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.ImmutableMap
import kotlinx.collections.immutable.persistentListOf
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.breezyweather.R
import org.breezyweather.common.options.appearance.CalendarHelper
import org.breezyweather.common.options.appearance.LocaleHelper
import org.breezyweather.domain.settings.SettingsManager
import org.breezyweather.domain.source.SelectableSource
import org.breezyweather.ui.common.composables.AlertDialogNoPadding
import org.breezyweather.ui.common.widgets.Material3ExpressiveCardListItem
import org.breezyweather.ui.common.widgets.defaultCardListItemElevation
import org.breezyweather.ui.theme.compose.themeRipple
import org.breezyweather.ui.theme.originos.LocalIsOriginAtmosphericSurface
import org.breezyweather.ui.theme.originos.OriginTheme
import org.breezyweather.ui.theme.originos.components.OriginSettingsRow
import java.util.Date

@Composable
fun ListPreferenceView(
    @StringRes titleId: Int,
    @ArrayRes valueArrayId: Int,
    @ArrayRes nameArrayId: Int,
    selectedKey: String,
    @ArrayRes summaryArrayId: Int? = null,
    @DrawableRes iconId: Int? = null,
    enabled: Boolean = true,
    card: Boolean = false,
    isFirst: Boolean = false,
    isLast: Boolean = false,
    colors: ListItemColors = ListItemDefaults.colors(),
    withState: Boolean = true,
    valueText: ((Context, String) -> String?)? = null,
    onValueChanged: (String) -> Unit,
) {
    val values = stringArrayResource(valueArrayId)
    val names = stringArrayResource(nameArrayId)
    val summaries = if (summaryArrayId == null) names else stringArrayResource(summaryArrayId)
    if (card) {
        ListPreferenceViewWithCard(
            title = stringResource(titleId),
            iconId = iconId,
            summary = { _, value ->
                if (valueText != null) null else summaries.getOrNull(values.indexOfFirst { it == value })
            },
            selectedKey = selectedKey,
            valueArray = values,
            nameArray = names,
            enabled = enabled,
            isFirst = isFirst,
            isLast = isLast,
            colors = colors,
            withState = withState,
            valueText = valueText,
            onValueChanged = onValueChanged
        )
    } else {
        ListPreferenceView(
            title = stringResource(titleId),
            iconId = iconId,
            summary = { _, value ->
                if (valueText != null) null else summaries.getOrNull(values.indexOfFirst { it == value })
            },
            selectedKey = selectedKey,
            valueArray = values,
            nameArray = names,
            enabled = enabled,
            colors = colors,
            withState = withState,
            valueText = valueText,
            onValueChanged = onValueChanged
        )
    }
}

@Composable
fun ListPreferenceViewWithCard(
    title: String,
    summary: (Context, String) -> String?, // value -> summary.
    selectedKey: String,
    valueArray: Array<String>,
    nameArray: Array<String>,
    @DrawableRes iconId: Int? = null,
    enableArray: Array<Boolean>? = null,
    enabled: Boolean = true,
    isFirst: Boolean = false,
    isLast: Boolean = false,
    colors: ListItemColors = ListItemDefaults.colors(),
    withState: Boolean = true,
    dismissButton: @Composable (() -> Unit)? = null,
    valueText: ((Context, String) -> String?)? = null,
    onValueChanged: (String) -> Unit,
) {
    Material3ExpressiveCardListItem(
        elevation = if (enabled) defaultCardListItemElevation else 0.dp,
        isFirst = isFirst,
        isLast = isLast
    ) {
        ListPreferenceView(
            title = title,
            summary = summary,
            selectedKey = selectedKey,
            valueArray = valueArray,
            nameArray = nameArray,
            iconId = iconId,
            enableArray = enableArray,
            enabled = enabled,
            card = true,
            colors = colors,
            withState = withState,
            dismissButton = dismissButton,
            valueText = valueText,
            onValueChanged = onValueChanged
        )
    }
}

@Composable
fun ListPreferenceView(
    title: String,
    summary: (Context, String) -> String?, // value -> summary.
    selectedKey: String,
    valueArray: Array<String>,
    nameArray: Array<String>,
    modifier: Modifier = Modifier,
    @DrawableRes iconId: Int? = null,
    enableArray: Array<Boolean>? = null,
    enabled: Boolean = true,
    card: Boolean = false,
    colors: ListItemColors = ListItemDefaults.colors(),
    withState: Boolean = true,
    dismissButton: @Composable (() -> Unit)? = null,
    trailingContent: @Composable ((String) -> Unit)? = null, // value -> trailing content
    valueText: ((Context, String) -> String?)? = null,
    onValueChanged: (String) -> Unit,
) {
    val listSelectedState = remember(selectedKey) { mutableStateOf(selectedKey) }
    val dialogOpenState = remember { mutableStateOf(false) }
    val context = LocalContext.current
    val isOriginAtmospheric = LocalIsOriginAtmosphericSurface.current
    val activeKey = if (withState) listSelectedState.value else selectedKey
    val currentSummary = remember(context, activeKey, summary) { summary(context, activeKey) }
    val currentValueText = remember(context, activeKey, valueText) { valueText?.invoke(context, activeKey) }
    val openDialog = remember { { dialogOpenState.value = true } }

    if (isOriginAtmospheric) {
        OriginSettingsRow(
            title = title,
            modifier = modifier,
            summary = currentSummary,
            iconId = iconId,
            iconTint = OriginTheme.colors.accentPrimary,
            enabled = enabled,
            trailingValue = currentValueText,
            showChevron = trailingContent == null,
            onClick = openDialog,
            trailingContent = trailingContent?.let { tc ->
                { tc(activeKey) }
            }
        )
    } else {
        ListItem(
            colors = if (card) ListItemDefaults.colors(containerColor = Color.Transparent) else colors,
            tonalElevation = 0.dp,
            modifier = modifier
                .fillMaxWidth()
                .alpha(if (enabled) 1f else 0.5f)
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = themeRipple(),
                    onClick = openDialog,
                    enabled = enabled
                )
                .padding(PaddingValues(vertical = 8.dp)),
            leadingContent = if (iconId != null) {
                {
                    Icon(
                        painter = painterResource(iconId),
                        tint = MaterialTheme.colorScheme.onSurface,
                        contentDescription = null,
                        modifier = Modifier.size(24.dp)
                    )
                }
            } else {
                null
            },
            headlineContent = {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(
                            text = title,
                            color = MaterialTheme.colorScheme.onSurface,
                            style = MaterialTheme.typography.titleMedium
                        )
                    }
                }
            },
            supportingContent = if (currentSummary?.isNotEmpty() == true) {
                {
                    Column {
                        Spacer(modifier = Modifier.height(dimensionResource(R.dimen.small_margin)))
                        Text(
                            text = currentSummary,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            style = MaterialTheme.typography.bodyMedium
                        )
                    }
                }
            } else {
                null
            },
            trailingContent = if (trailingContent != null) {
                {
                    trailingContent(activeKey)
                }
            } else {
                null
            }
        )
    }

    if (dialogOpenState.value) {
        AlertDialogNoPadding(
            onDismissRequest = { dialogOpenState.value = false },
            title = {
                Text(
                    text = title,
                    color = if (isOriginAtmospheric) OriginTheme.colors.onGlassPrimary else MaterialTheme.colorScheme.onSurface,
                    style = MaterialTheme.typography.headlineSmall
                )
            },
            text = {
                val entries = remember(valueArray, nameArray) { valueArray.zip(nameArray) }
                LazyColumn(
                    modifier = Modifier.fillMaxWidth()
                ) {
                    itemsIndexed(
                        items = entries,
                        key = { i, it -> "${i}_${it.first}" },
                        contentType = { _, it -> if (it.second.isEmpty()) "group_header" else "radio_option" }
                    ) { i, it ->
                        // Special case with groups
                        if (it.second.isEmpty()) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(
                                        horizontal = dimensionResource(R.dimen.small_margin)
                                    )
                            ) {
                                if (i != 0) {
                                    Spacer(modifier = Modifier.height(dimensionResource(R.dimen.large_margin)))
                                } else {
                                    Spacer(modifier = Modifier.height(dimensionResource(R.dimen.small_margin)))
                                }
                                Text(
                                    modifier = Modifier.fillMaxWidth(),
                                    text = it.first,
                                    color = if (isOriginAtmospheric) OriginTheme.colors.accentPrimary else MaterialTheme.colorScheme.onSurface,
                                    style = MaterialTheme.typography.titleSmall,
                                    textAlign = TextAlign.Center
                                )
                            }
                        } else {
                            RadioButton(
                                enabled = enableArray?.getOrNull(i) ?: true,
                                selected = activeKey == it.first,
                                onClick = {
                                    if (enableArray?.getOrNull(i) != false) {
                                        if (withState) {
                                            listSelectedState.value = it.first
                                        }
                                        dialogOpenState.value = false
                                        onValueChanged(it.first)
                                    }
                                },
                                text = it.second
                            )
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(
                    onClick = { dialogOpenState.value = false }
                ) {
                    Text(
                        text = stringResource(android.R.string.cancel),
                        color = if (isOriginAtmospheric) OriginTheme.colors.accentPrimary else MaterialTheme.colorScheme.primary,
                        style = MaterialTheme.typography.labelLarge
                    )
                }
            },
            dismissButton = dismissButton
        )
    }
}

@Composable
fun ListPreferenceWithGroupsView(
    title: String,
    summary: (Context, String) -> String?, // value -> summary.
    selectedKey: String,
    values: ImmutableMap<String?, ImmutableList<SelectableSource>>,
    modifier: Modifier = Modifier,
    @DrawableRes iconId: Int? = null,
    enabled: Boolean = true,
    colors: ListItemColors = ListItemDefaults.colors(),
    withState: Boolean = true,
    dismissButton: @Composable (() -> Unit)? = null,
    trailingContent: @Composable ((String) -> Unit)? = null, // value -> trailing content
    onValueChanged: (String) -> Unit,
) {
    val (valueArray, nameArray, enableArray) = remember(values) {
        val keyList = mutableListOf<String>()
        val nameList = mutableListOf<String>()
        val enableList = mutableListOf<Boolean>()
        for ((k1, v1) in values) {
            if (k1 != null) {
                // Typed array, so no null; we use an empty value
                // Since it's possible to have empty keys, we must do it the other way around for the
                // ListPreferenceView to recognize our group
                keyList.add(k1)
                nameList.add("")
                enableList.add(false)
            }
            for (selectableSource in v1) {
                keyList.add(selectableSource.id)
                nameList.add(selectableSource.displayName)
                enableList.add(selectableSource.enabled)
            }
        }
        Triple(keyList.toTypedArray(), nameList.toTypedArray(), enableList.toTypedArray())
    }

    return ListPreferenceView(
        modifier = modifier,
        title = title,
        iconId = iconId,
        summary = summary,
        selectedKey = selectedKey,
        valueArray = valueArray,
        nameArray = nameArray,
        enableArray = enableArray,
        enabled = enabled,
        colors = colors,
        withState = withState,
        dismissButton = dismissButton,
        trailingContent = trailingContent,
        onValueChanged = onValueChanged
    )
}

@Composable
internal fun RadioButton(
    selected: Boolean,
    onClick: () -> Unit,
    text: String,
    enabled: Boolean = true,
) {
    val isOriginAtmospheric = LocalIsOriginAtmosphericSurface.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = themeRipple(),
                enabled = enabled,
                onClick = onClick
            )
            .padding(
                horizontal = dimensionResource(R.dimen.small_margin)
            ),
        verticalAlignment = Alignment.CenterVertically
    ) {
        androidx.compose.material3.RadioButton(
            enabled = enabled,
            selected = selected,
            onClick = onClick,
            colors = if (isOriginAtmospheric) {
                RadioButtonDefaults.colors(
                    selectedColor = OriginTheme.colors.accentPrimary,
                    unselectedColor = OriginTheme.colors.onGlassMuted,
                    disabledSelectedColor = OriginTheme.colors.accentPrimary.copy(alpha = 0.4f),
                    disabledUnselectedColor = OriginTheme.colors.onGlassMuted.copy(alpha = 0.4f)
                )
            } else {
                RadioButtonDefaults.colors()
            }
        )
        Spacer(modifier = Modifier.width(dimensionResource(R.dimen.small_margin)))
        Text(
            text = text,
            color = if (isOriginAtmospheric) {
                if (enabled) OriginTheme.colors.onGlassPrimary else OriginTheme.colors.onGlassMuted.copy(alpha = 0.5f)
            } else if (enabled) {
                MaterialTheme.colorScheme.onSurface
            } else {
                MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f)
            },
            style = MaterialTheme.typography.titleMedium
        )
    }
}

@Composable
fun LanguagePreferenceView(
    @StringRes titleId: Int,
    isFirst: Boolean = false,
    isLast: Boolean = false,
    card: Boolean = true,
) {
    val context = LocalContext.current
    val isOriginAtmospheric = LocalIsOriginAtmosphericSurface.current

    val currentLanguage = remember {
        AppCompatDelegate.getApplicationLocales().get(0)?.toLanguageTag() ?: ""
    }
    val initialDisplayName = remember(context, currentLanguage) {
        if (currentLanguage.isEmpty()) {
            context.getString(R.string.settings_follow_system)
        } else {
            LocaleHelper.getLocalizedDisplayName(currentLanguage).ifEmpty {
                context.getString(R.string.settings_follow_system)
            }
        }
    }
    var langs by remember(context) {
        mutableStateOf<ImmutableList<LocaleHelper.Language>>(persistentListOf())
    }
    LaunchedEffect(context) {
        langs = withContext(Dispatchers.IO) {
            LocaleHelper.getLangs(context)
        }
    }
    val selectedLang = remember(langs, currentLanguage) {
        if (langs.isEmpty()) {
            currentLanguage
        } else {
            langs.firstOrNull { currentLanguage == it.langTag }?.langTag ?: ""
        }
    }
    val (valueArray, nameArray) = remember(langs, selectedLang, initialDisplayName) {
        if (langs.isEmpty()) {
            arrayOf(selectedLang) to arrayOf(initialDisplayName)
        } else {
            langs.map { it.langTag }.toTypedArray() to langs.map { it.displayName }.toTypedArray()
        }
    }
    val resolveDisplayName: (Context, String) -> String = remember(langs, initialDisplayName) {
        { _, value ->
            langs.firstOrNull { value == it.langTag }?.displayName ?: initialDisplayName
        }
    }
    val applyLocale: (String) -> Unit = remember(context) {
        { it ->
            val locale = if (it.isEmpty()) {
                LocaleListCompat.getEmptyLocaleList()
            } else {
                LocaleListCompat.forLanguageTags(it)
            }
            // Since Android 13, if a night mode is persisted for the app, a new app-specific language is
            // only persisted if it was previously reset to "follow system". See BreezyWeather.updateDayNightMode()
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !locale.isEmpty) {
                context.getSystemService(LocaleManager::class.java)?.applicationLocales = LocaleList.getEmptyLocaleList()
            }
            AppCompatDelegate.setApplicationLocales(locale)
            SettingsManager.getInstance(context).languageUpdateLastTimestamp = Date().time
        }
    }
    val summaryProvider: (Context, String) -> String? = remember(isOriginAtmospheric, resolveDisplayName) {
        if (isOriginAtmospheric) {
            { _, _ -> null }
        } else {
            resolveDisplayName
        }
    }
    val valueTextProvider: ((Context, String) -> String?)? = if (isOriginAtmospheric) resolveDisplayName else null

    if (card) {
        ListPreferenceViewWithCard(
            title = stringResource(titleId),
            summary = summaryProvider,
            selectedKey = selectedLang,
            valueArray = valueArray,
            nameArray = nameArray,
            isFirst = isFirst,
            isLast = isLast,
            valueText = valueTextProvider,
            onValueChanged = applyLocale
        )
    } else {
        ListPreferenceView(
            title = stringResource(titleId),
            summary = summaryProvider,
            selectedKey = selectedLang,
            valueArray = valueArray,
            nameArray = nameArray,
            valueText = valueTextProvider,
            onValueChanged = applyLocale
        )
    }
}

@Composable
fun CalendarPreferenceView(
    @StringRes titleId: Int,
    isFirst: Boolean = false,
    isLast: Boolean = false,
    card: Boolean = true,
) {
    val context = LocalContext.current
    val isOriginAtmospheric = LocalIsOriginAtmosphericSurface.current

    val currentCalendar = remember(context) {
        SettingsManager.getInstance(context).alternateCalendar
    }
    val noneLabel = stringResource(R.string.settings_none)
    var calendars by remember(context) {
        mutableStateOf<ImmutableList<CalendarHelper.AlternateCalendar>>(persistentListOf())
    }
    LaunchedEffect(context) {
        calendars = withContext(Dispatchers.IO) {
            CalendarHelper.getCalendars(context)
        }
    }
    val selectedCal = remember(calendars, currentCalendar) {
        if (calendars.isEmpty()) {
            currentCalendar
        } else {
            calendars.firstOrNull { currentCalendar == it.id }?.id ?: ""
        }
    }
    val (valueArray, nameArray) = remember(calendars, selectedCal, noneLabel) {
        if (calendars.isEmpty()) {
            arrayOf(selectedCal) to arrayOf(if (selectedCal.isEmpty() || selectedCal == "none") noneLabel else "")
        } else {
            calendars.map { it.id }.toTypedArray() to calendars.map { it.displayName }.toTypedArray()
        }
    }
    val resolveDisplayName: (Context, String) -> String = remember(calendars, noneLabel) {
        { _, value ->
            calendars.firstOrNull { value == it.id }?.displayName
                ?: if (value.isEmpty() || value == "none") noneLabel else ""
        }
    }
    val applyCalendar: (String) -> Unit = remember(context) {
        {
            SettingsManager.getInstance(context).alternateCalendar = it
        }
    }
    val summaryProvider: (Context, String) -> String? = remember(isOriginAtmospheric, resolveDisplayName) {
        if (isOriginAtmospheric) {
            { _, _ -> null }
        } else {
            resolveDisplayName
        }
    }
    val valueTextProvider: ((Context, String) -> String?)? = if (isOriginAtmospheric) resolveDisplayName else null

    if (card) {
        ListPreferenceViewWithCard(
            title = stringResource(titleId),
            summary = summaryProvider,
            selectedKey = selectedCal,
            valueArray = valueArray,
            nameArray = nameArray,
            isFirst = isFirst,
            isLast = isLast,
            valueText = valueTextProvider,
            onValueChanged = applyCalendar
        )
    } else {
        ListPreferenceView(
            title = stringResource(titleId),
            summary = summaryProvider,
            selectedKey = selectedCal,
            valueArray = valueArray,
            nameArray = nameArray,
            valueText = valueTextProvider,
            onValueChanged = applyCalendar
        )
    }
}
