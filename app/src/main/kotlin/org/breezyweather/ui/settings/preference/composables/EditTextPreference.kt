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

import android.content.Context
import androidx.annotation.StringRes
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AlertDialogDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.dimensionResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import org.breezyweather.R
import org.breezyweather.ui.common.widgets.Material3ExpressiveCardListItem
import org.breezyweather.ui.common.widgets.defaultCardListItemElevation
import org.breezyweather.ui.theme.compose.themeRipple
import org.breezyweather.ui.theme.originos.LocalIsOriginAtmosphericSurface
import org.breezyweather.ui.theme.originos.OriginGlassSpecs
import org.breezyweather.ui.theme.originos.OriginGlassSurfaceRole
import org.breezyweather.ui.theme.originos.OriginTheme
import org.breezyweather.ui.theme.originos.components.OriginSettingsRow

@Composable
fun EditTextPreferenceViewWithCard(
    @StringRes titleId: Int,
    content: String?,
    placeholder: String?,
    modifier: Modifier = Modifier,
    summary: ((Context, String) -> String?)? = null,
    enabled: Boolean = true,
    regex: Regex? = null,
    regexError: String? = null,
    keyboardType: KeyboardType? = null,
    isFirst: Boolean = false,
    isLast: Boolean = false,
    onValueChanged: (String) -> Unit,
) {
    Material3ExpressiveCardListItem(
        modifier = modifier,
        elevation = if (enabled) defaultCardListItemElevation else 0.dp,
        isFirst = isFirst,
        isLast = isLast
    ) {
        EditTextPreferenceView(
            title = stringResource(titleId),
            summary = { context, value ->
                summary?.let { it(context, value) }
            },
            content = content ?: "",
            placeholder = placeholder,
            enabled = enabled,
            regex = regex,
            regexError = regexError,
            keyboardType = keyboardType,
            onValueChanged = onValueChanged
        )
    }
}

@Composable
fun EditTextPreferenceView(
    title: String,
    summary: (Context, String) -> String?, // content -> summary.
    content: String,
    modifier: Modifier = Modifier,
    placeholder: String? = null,
    enabled: Boolean = true,
    regex: Regex? = null,
    regexError: String? = null,
    keyboardType: KeyboardType? = null,
    onValueChanged: (String) -> Unit,
) {
    val contentState = remember(content) { mutableStateOf(content) }
    val dialogOpenState = remember { mutableStateOf(false) }
    val context = LocalContext.current
    val isOriginAtmospheric = LocalIsOriginAtmosphericSurface.current
    val currentSummary = remember(context, contentState.value, summary) {
        summary(context, contentState.value)
    }
    val openDialog = remember { { dialogOpenState.value = true } }

    if (isOriginAtmospheric) {
        OriginSettingsRow(
            title = title,
            modifier = modifier,
            summary = currentSummary,
            enabled = enabled,
            showChevron = true,
            onClick = openDialog
        )
    } else {
        Column(
            modifier = modifier
                .fillMaxWidth()
                .alpha(if (enabled) 1f else 0.5f)
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = themeRipple(),
                    onClick = openDialog,
                    enabled = enabled
                )
                .padding(dimensionResource(R.dimen.normal_margin)),
            verticalArrangement = Arrangement.Center
        ) {
            Column {
                Text(
                    text = title,
                    color = MaterialTheme.colorScheme.onSurface,
                    style = MaterialTheme.typography.titleMedium
                )
                if (currentSummary?.isNotEmpty() == true) {
                    Spacer(modifier = Modifier.height(dimensionResource(R.dimen.small_margin)))
                    Text(
                        text = currentSummary,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
            }
        }
    }

    if (dialogOpenState.value) {
        val inputState = remember { mutableStateOf(contentState.value) }
        val glassStyle = if (isOriginAtmospheric) OriginTheme.glassStyle else null
        val originColors = if (isOriginAtmospheric) OriginTheme.colors else null
        val dialogSpec = remember(isOriginAtmospheric, glassStyle, originColors) {
            if (isOriginAtmospheric && glassStyle != null && originColors != null) {
                OriginGlassSpecs.resolve(
                    style = glassStyle,
                    colors = originColors,
                    role = OriginGlassSurfaceRole.DIALOG
                )
            } else {
                null
            }
        }
        val actionColor = if (isOriginAtmospheric) OriginTheme.colors.accentPrimary else MaterialTheme.colorScheme.primary

        AlertDialog(
            onDismissRequest = { dialogOpenState.value = false },
            containerColor = dialogSpec?.modalContainerColor ?: MaterialTheme.colorScheme.surfaceContainerHigh,
            shape = if (isOriginAtmospheric) RoundedCornerShape(26.dp) else AlertDialogDefaults.shape,
            title = {
                Text(
                    text = title,
                    color = if (isOriginAtmospheric) OriginTheme.colors.onGlassPrimary else MaterialTheme.colorScheme.onSurface,
                    style = MaterialTheme.typography.headlineSmall
                )
            },
            text = {
                OutlinedTextField(
                    value = inputState.value,
                    onValueChange = { inputState.value = it },
                    modifier = Modifier.fillMaxWidth(),
                    keyboardOptions = if (keyboardType != null) {
                        KeyboardOptions(keyboardType = keyboardType)
                    } else {
                        KeyboardOptions.Default
                    },
                    readOnly = false,
                    enabled = true,
                    singleLine = true,
                    placeholder = placeholder?.let {
                        {
                            Text(
                                text = placeholder,
                                color = if (isOriginAtmospheric) OriginTheme.colors.onGlassMuted else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    },
                    // If placeholder, empty values allowed
                    isError = regex != null &&
                        !inputState.value.matches(regex) &&
                        (placeholder.isNullOrEmpty() || inputState.value.isNotEmpty()),
                    supportingText = {
                        if (regex != null &&
                            !inputState.value.matches(regex) &&
                            (placeholder.isNullOrEmpty() || inputState.value.isNotEmpty())
                        ) {
                            Text(
                                modifier = Modifier.fillMaxWidth(),
                                text = if (!regexError.isNullOrEmpty()) {
                                    regexError
                                } else {
                                    stringResource(R.string.settings_invalid_syntax)
                                },
                                color = MaterialTheme.colorScheme.error
                            )
                        }
                    },
                    colors = if (isOriginAtmospheric) {
                        OutlinedTextFieldDefaults.colors(
                            focusedTextColor = OriginTheme.colors.onGlassPrimary,
                            unfocusedTextColor = OriginTheme.colors.onGlassPrimary,
                            cursorColor = OriginTheme.colors.accentPrimary,
                            errorCursorColor = MaterialTheme.colorScheme.error,
                            focusedBorderColor = OriginTheme.colors.accentPrimary,
                            unfocusedBorderColor = OriginTheme.colors.glassDivider.copy(alpha = 0.45f),
                            disabledBorderColor = OriginTheme.colors.glassDivider.copy(alpha = 0.25f),
                            errorBorderColor = MaterialTheme.colorScheme.error
                        )
                    } else {
                        OutlinedTextFieldDefaults.colors(
                            focusedTextColor = MaterialTheme.colorScheme.onSurface,
                            cursorColor = MaterialTheme.colorScheme.primary,
                            errorCursorColor = MaterialTheme.colorScheme.error,
                            focusedBorderColor = MaterialTheme.colorScheme.onSurface,
                            unfocusedBorderColor = MaterialTheme.colorScheme.onSurfaceVariant,
                            disabledBorderColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.38f),
                            errorBorderColor = MaterialTheme.colorScheme.error
                        )
                    }
                )
            },
            confirmButton = {
                TextButton(
                    enabled = regex == null || inputState.value.isEmpty() || inputState.value.matches(regex),
                    onClick = {
                        contentState.value = inputState.value
                        dialogOpenState.value = false
                        onValueChanged(contentState.value)
                    }
                ) {
                    Text(
                        text = stringResource(R.string.action_done),
                        color = actionColor,
                        style = MaterialTheme.typography.labelLarge
                    )
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { dialogOpenState.value = false }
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
}
