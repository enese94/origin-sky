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

import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.drawable.Drawable
import androidx.annotation.DrawableRes
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AlertDialogDefaults
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemColors
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.dimensionResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import kotlinx.collections.immutable.ImmutableList
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.breezyweather.R
import org.breezyweather.common.extensions.currentLocale
import org.breezyweather.common.extensions.toBitmap
import org.breezyweather.ui.common.composables.AlertDialogNoPadding
import org.breezyweather.ui.common.widgets.Material3ExpressiveCardListItem
import org.breezyweather.ui.common.widgets.defaultCardListItemElevation
import org.breezyweather.ui.theme.compose.themeRipple
import org.breezyweather.ui.theme.originos.LocalIsOriginAtmosphericSurface
import org.breezyweather.ui.theme.originos.OriginGlassSpecs
import org.breezyweather.ui.theme.originos.OriginGlassSurfaceRole
import org.breezyweather.ui.theme.originos.OriginTheme
import org.breezyweather.ui.theme.originos.components.OriginPillSwitch
import org.breezyweather.ui.theme.originos.components.OriginSettingsRow
import java.text.Collator

data class PreferenceItem(
    val name: String,
    val value: String,
    val icon: Drawable? = null,
    val subname: String? = null,
)

@Composable
fun MultiListPreferenceViewWithCard(
    title: String,
    selectedKeys: ImmutableList<String>,
    itemsArray: Array<PreferenceItem>,
    noItemsMessage: String,
    @DrawableRes iconId: Int? = null,
    enabled: Boolean = true,
    isFirst: Boolean = false,
    isLast: Boolean = false,
    colors: ListItemColors = ListItemDefaults.colors(),
    onValueChanged: (List<String>) -> Unit,
) {
    Material3ExpressiveCardListItem(
        elevation = if (enabled) defaultCardListItemElevation else 0.dp,
        isFirst = isFirst,
        isLast = isLast
    ) {
        MultiListPreferenceView(
            title = title,
            selectedKeys = selectedKeys,
            itemsArray = itemsArray,
            noItemsMessage = noItemsMessage,
            iconId = iconId,
            enabled = enabled,
            colors = colors,
            card = true,
            onValueChanged = onValueChanged
        )
    }
}

@Composable
fun MultiListPreferenceView(
    title: String,
    selectedKeys: ImmutableList<String>,
    itemsArray: Array<PreferenceItem>,
    noItemsMessage: String,
    modifier: Modifier = Modifier,
    @DrawableRes iconId: Int? = null,
    enabled: Boolean = true,
    colors: ListItemColors = ListItemDefaults.colors(),
    card: Boolean = false,
    onValueChanged: (List<String>) -> Unit,
) {
    val context = LocalContext.current
    val listSelectedState = remember(selectedKeys) {
        mutableStateListOf<String>().apply {
            addAll(selectedKeys)
        }
    }
    val dialogOpenState = remember { mutableStateOf(false) }
    val openDialog = remember { { dialogOpenState.value = true } }
    val separator = stringResource(org.breezyweather.unit.R.string.locale_separator)
    val disabledLabel = stringResource(R.string.settings_disabled)
    val currentSummary by remember(listSelectedState, itemsArray, context, separator, disabledLabel) {
        derivedStateOf {
            val collator = Collator.getInstance(context.currentLocale)
            listSelectedState.mapNotNull { selectedItem ->
                itemsArray.firstOrNull { it.value == selectedItem }?.name
            }.sortedWith(collator)
                .joinToString(separator)
                .ifEmpty { disabledLabel }
        }
    }

    val isOriginAtmospheric = LocalIsOriginAtmosphericSurface.current

    if (isOriginAtmospheric) {
        OriginSettingsRow(
            title = title,
            modifier = modifier,
            summary = currentSummary,
            iconId = iconId,
            iconTint = OriginTheme.colors.accentPrimary,
            enabled = enabled,
            showChevron = true,
            onClick = openDialog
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
                    androidx.compose.material3.Icon(
                        painter = androidx.compose.ui.res.painterResource(iconId),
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
                    verticalAlignment = androidx.compose.ui.Alignment.CenterVertically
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
            supportingContent = {
                Column {
                    Spacer(modifier = Modifier.height(dimensionResource(R.dimen.small_margin)))
                    Text(
                        text = currentSummary,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }
        )
    }

    if (dialogOpenState.value) {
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
        if (itemsArray.isNotEmpty()) {
            AlertDialogNoPadding(
                onDismissRequest = {
                    listSelectedState.apply {
                        clear()
                        addAll(selectedKeys)
                    }
                    dialogOpenState.value = false
                },
                title = {
                    Text(
                        text = title,
                        color = if (isOriginAtmospheric) OriginTheme.colors.onGlassPrimary else MaterialTheme.colorScheme.onSurface,
                        style = MaterialTheme.typography.headlineSmall
                    )
                },
                text = {
                    LazyColumn(
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        items(
                            items = itemsArray,
                            key = { it.value },
                            contentType = { "multi_list_switch" }
                        ) {
                            Switch(
                                icon = it.icon,
                                selected = listSelectedState.contains(it.value),
                                onClick = {
                                    if (listSelectedState.contains(it.value)) {
                                        listSelectedState.remove(it.value)
                                    } else {
                                        listSelectedState.add(it.value)
                                    }
                                },
                                colors = ListItemDefaults.colors(
                                    containerColor = Color.Transparent
                                ),
                                text = it.name,
                                subtext = it.subname
                            )
                        }
                    }
                },
                confirmButton = {
                    TextButton(
                        onClick = {
                            onValueChanged(listSelectedState)
                            dialogOpenState.value = false
                        }
                    ) {
                        Text(
                            text = stringResource(R.string.action_save),
                            color = actionColor,
                            style = MaterialTheme.typography.labelLarge
                        )
                    }
                },
                dismissButton = {
                    TextButton(
                        onClick = {
                            listSelectedState.apply {
                                clear()
                                addAll(selectedKeys)
                            }
                            dialogOpenState.value = false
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
        } else {
            AlertDialog(
                onDismissRequest = {
                    dialogOpenState.value = false
                },
                containerColor = dialogSpec?.modalContainerColor ?: AlertDialogDefaults.containerColor,
                shape = if (isOriginAtmospheric) RoundedCornerShape(26.dp) else AlertDialogDefaults.shape,
                title = {
                    Text(
                        text = title,
                        color = if (isOriginAtmospheric) OriginTheme.colors.onGlassPrimary else MaterialTheme.colorScheme.onSurface,
                        style = MaterialTheme.typography.headlineSmall
                    )
                },
                text = {
                    Text(
                        text = noItemsMessage,
                        color = if (isOriginAtmospheric) OriginTheme.colors.onGlassSecondary else MaterialTheme.colorScheme.onSurfaceVariant,
                        style = MaterialTheme.typography.bodyMedium
                    )
                },
                confirmButton = {
                    TextButton(
                        onClick = {
                            dialogOpenState.value = false
                        }
                    ) {
                        Text(
                            text = stringResource(R.string.action_close),
                            color = actionColor,
                            style = MaterialTheme.typography.labelLarge
                        )
                    }
                }
            )
        }
    }
}

@Composable
internal fun Switch(
    selected: Boolean,
    onClick: () -> Unit,
    text: String,
    colors: ListItemColors = ListItemDefaults.colors(),
    icon: Drawable? = null,
    subtext: String? = null,
) {
    val isOriginAtmospheric = LocalIsOriginAtmosphericSurface.current
    ListItem(
        colors = colors,
        headlineContent = {
            Text(
                text = text,
                color = if (isOriginAtmospheric) OriginTheme.colors.onGlassPrimary else MaterialTheme.colorScheme.onSurface
            )
        },
        supportingContent = subtext?.let {
            {
                Text(
                    text = it,
                    color = if (isOriginAtmospheric) OriginTheme.colors.onGlassMuted else MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        },
        modifier = Modifier
            .fillMaxWidth()
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = themeRipple(),
                onClick = onClick
            ),
        leadingContent = {
            val bitmap = remember(icon) { icon?.toBitmap()?.asImageBitmap() }
            bitmap?.let {
                Image(
                    it,
                    contentDescription = text,
                    modifier = Modifier
                        .height(42.dp)
                        .width(42.dp)
                )
            }
        },
        trailingContent = {
            OriginPillSwitch(
                checked = selected,
                onCheckedChange = { onClick() }
            )
        }
    )
}

@Composable
fun PackagePreferenceView(
    title: String,
    selectedKeys: ImmutableList<String>,
    intent: String,
    isFirst: Boolean = false,
    isLast: Boolean = false,
    card: Boolean = true,
    onValueChanged: (List<String>) -> Unit,
) {
    val context = LocalContext.current
    var itemsArray by remember(intent) { mutableStateOf(emptyArray<PreferenceItem>()) }
    LaunchedEffect(context, intent) {
        itemsArray = withContext(Dispatchers.IO) {
            val pm = context.packageManager
            val collator = Collator.getInstance(context.currentLocale)
            val packages = pm.queryBroadcastReceivers(Intent(intent), PackageManager.GET_RESOLVED_FILTER)
            packages
                .map { resolveInfo ->
                    val appInfo = resolveInfo.activityInfo.applicationInfo
                    PreferenceItem(
                        name = appInfo.loadLabel(pm).toString(),
                        subname = appInfo.packageName,
                        value = appInfo.packageName,
                        icon = appInfo.loadIcon(pm)
                    )
                }
                .sortedWith { item1, item2 ->
                    collator.compare(item1.name, item2.name)
                }
                .toTypedArray()
        }
    }

    if (card) {
        MultiListPreferenceViewWithCard(
            title = title,
            selectedKeys = selectedKeys,
            itemsArray = itemsArray,
            noItemsMessage = stringResource(R.string.settings_modules_broadcast_send_data_summary_empty),
            isFirst = isFirst,
            isLast = isLast,
            onValueChanged = onValueChanged
        )
    } else {
        MultiListPreferenceView(
            title = title,
            selectedKeys = selectedKeys,
            itemsArray = itemsArray,
            noItemsMessage = stringResource(R.string.settings_modules_broadcast_send_data_summary_empty),
            onValueChanged = onValueChanged
        )
    }
}
