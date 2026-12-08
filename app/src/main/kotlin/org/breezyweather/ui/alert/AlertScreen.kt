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

package org.breezyweather.ui.alert

import androidx.activity.compose.LocalActivity
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.toShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.dimensionResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.fromHtml
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import breezyweather.domain.location.model.Location
import breezyweather.domain.weather.model.Alert
import breezyweather.domain.weather.reference.AlertSeverity
import org.breezyweather.R
import org.breezyweather.common.actionmodecallback.BreezySelectionContainer
import androidx.compose.foundation.isSystemInDarkTheme
import org.breezyweather.common.extensions.plus
import org.breezyweather.common.extensions.setSystemBarStyle
import org.breezyweather.domain.settings.SettingsManager
import org.breezyweather.domain.weather.model.getFormattedDates
import org.breezyweather.ui.common.widgets.Material3ExpressiveCardListItem
import org.breezyweather.ui.common.widgets.Material3Scaffold
import org.breezyweather.ui.common.widgets.generateCollapsedScrollBehavior
import org.breezyweather.ui.common.widgets.getCardListItemMarginDp
import org.breezyweather.ui.common.widgets.insets.FitStatusBarTopAppBar
import org.breezyweather.ui.common.widgets.insets.bottomInsetItem
import org.breezyweather.ui.theme.ThemeManager
import org.breezyweather.ui.theme.compose.BreezyWeatherTheme
import org.breezyweather.ui.theme.originos.OriginTheme
import org.breezyweather.ui.theme.originos.OriginWeatherTheme
import org.breezyweather.ui.theme.originos.components.OriginGlassCard
import org.breezyweather.ui.theme.originos.components.OriginGlassPill
import org.breezyweather.ui.theme.originos.originBottomGestureEdgeFade

private val AlertInstructionBoxShape = RoundedCornerShape(16.dp)

@Composable
internal fun AlertScreen(
    onBackPressed: () -> Unit,
    alertViewModel: AlertViewModel = viewModel(),
) {
    val alertUiState by alertViewModel.uiState.collectAsState()

    val listState = rememberLazyListState()
    val activity = LocalActivity.current

    // Keep light status/navigation bar icons unconditionally over the atmospheric OriginOS backdrop
    LaunchedEffect(activity) {
        activity?.window?.setSystemBarStyle(false)
    }

    LaunchedEffect(alertUiState.location) {
        alertUiState.location?.weather?.alertList?.let { alerts ->
            if (alerts.isNotEmpty()) {
                if (!alertUiState.alertId.isNullOrEmpty()) {
                    val alertIndex = alerts.indexOfFirst { it.alertId == alertUiState.alertId }
                    if (alertIndex != -1) {
                        listState.scrollToItem(alertIndex)
                    } else {
                        listState.scrollToItem(0)
                    }
                } else {
                    listState.scrollToItem(0)
                }
            }
        }
    }

    OriginAlertSpaceScreen(
        location = alertUiState.location,
        alerts = alertUiState.location?.weather?.alertList ?: emptyList(),
        listState = listState,
        onBackPressed = onBackPressed
    )
}

@Composable
private fun OriginAlertSpaceScreen(
    location: Location?,
    alerts: List<Alert>,
    listState: androidx.compose.foundation.lazy.LazyListState,
    onBackPressed: () -> Unit,
) {
    val context = LocalContext.current
    val statusTop = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val navBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()

    OriginWeatherTheme(
        location = location,
        darkTheme = isSystemInDarkTheme()
    ) {
        val colors = OriginTheme.colors
        val typography = OriginTheme.typography

        val horizontalSafeInsets = WindowInsets.navigationBars
            .union(WindowInsets.displayCutout)
            .only(WindowInsetsSides.Horizontal)

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(colors.skyBackdropBrush)
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .windowInsetsPadding(horizontalSafeInsets)
                        .padding(top = statusTop + 8.dp, start = 8.dp, end = 16.dp, bottom = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = onBackPressed) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
                            contentDescription = stringResource(R.string.action_close),
                            tint = colors.onGlassPrimary
                        )
                    }
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = stringResource(R.string.alerts),
                        style = typography.cityTitle.copy(fontSize = 22.sp, lineHeight = 26.sp),
                        color = colors.onGlassPrimary
                    )
                }

                LazyColumn(
                    state = listState,
                    modifier = Modifier
                        .fillMaxSize()
                        .originBottomGestureEdgeFade(fadeHeight = navBottom),
                    contentPadding = horizontalSafeInsets.asPaddingValues().plus(
                        PaddingValues(
                            start = 16.dp,
                            end = 16.dp,
                            top = 4.dp,
                            bottom = navBottom + 24.dp
                        )
                    ),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    itemsIndexed(
                        items = alerts,
                        key = { index, alert -> "${alert.alertId}_$index" },
                        contentType = { _, _ -> "alert_card" }
                    ) { _, alert ->
                        val alertColor = Color(alert.color)
                        val severityLabel = when (alert.severity) {
                            AlertSeverity.EXTREME -> stringResource(R.string.origin_alert_severity_extreme)
                            AlertSeverity.SEVERE -> stringResource(R.string.origin_alert_severity_severe)
                            AlertSeverity.MODERATE -> stringResource(R.string.origin_alert_severity_moderate)
                            AlertSeverity.MINOR -> stringResource(R.string.origin_alert_severity_minor)
                            else -> stringResource(R.string.alert)
                        }
                        val formattedDescription = remember(alert.description) {
                            alert.description?.takeIf { it.isNotBlank() }?.let { raw ->
                                AnnotatedString.fromHtml(raw.replace("\n", "<br />"))
                            }
                        }
                        val formattedDates = remember(alert.startDate, alert.endDate, location, context) {
                            location?.let { loc -> alert.getFormattedDates(loc, context) }.orEmpty()
                        }

                        OriginGlassCard(
                            elevated = true,
                            contentPadding = PaddingValues(20.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                OriginGlassPill(
                                    text = severityLabel,
                                    leadingVector = Icons.Outlined.WarningAmber,
                                    accentColor = alertColor,
                                    containerColor = alertColor.copy(alpha = 0.22f)
                                )
                                if (formattedDates.isNotEmpty()) {
                                    Text(
                                        text = formattedDates,
                                        style = typography.captionTabular,
                                        color = colors.onGlassSecondary,
                                        modifier = Modifier.padding(start = 8.dp)
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.height(12.dp))

                            BreezySelectionContainer {
                                Column {
                                    Text(
                                        text = alert.headline?.ifEmpty {
                                            stringResource(R.string.alert)
                                        } ?: stringResource(R.string.alert),
                                        style = typography.cityTitle.copy(fontSize = 20.sp, lineHeight = 25.sp),
                                        color = colors.onGlassPrimary
                                    )

                                    if (formattedDescription != null) {
                                        Spacer(modifier = Modifier.height(10.dp))
                                        Text(
                                            text = formattedDescription,
                                            style = typography.bodyCompact.copy(fontSize = 15.sp, lineHeight = 22.sp),
                                            color = colors.onGlassSecondary
                                        )
                                    }
                                }
                            }

                            if (!alert.instruction.isNullOrBlank()) {
                                Spacer(modifier = Modifier.height(14.dp))
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(AlertInstructionBoxShape)
                                        .background(alertColor.copy(alpha = 0.14f))
                                        .border(0.8.dp, alertColor.copy(alpha = 0.45f), AlertInstructionBoxShape)
                                        .padding(14.dp)
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(
                                            imageVector = Icons.Outlined.Shield,
                                            contentDescription = null,
                                            tint = alertColor,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(
                                            text = stringResource(R.string.origin_alert_safety_instructions),
                                            style = typography.cardHeader,
                                            color = colors.onGlassPrimary
                                        )
                                    }
                                    Spacer(modifier = Modifier.height(6.dp))
                                    BreezySelectionContainer {
                                        Text(
                                            text = alert.instruction!!,
                                            style = typography.bodyCompact.copy(lineHeight = 20.sp),
                                            color = colors.onGlassPrimary
                                        )
                                    }
                                }
                            }

                            if (!alert.source.isNullOrBlank()) {
                                Spacer(modifier = Modifier.height(12.dp))
                                HorizontalDivider(thickness = 0.6.dp, color = colors.glassDivider)
                                Spacer(modifier = Modifier.height(8.dp))
                                Text(
                                    text = stringResource(R.string.alert_source, alert.source!!),
                                    style = typography.captionTabular,
                                    color = colors.onGlassMuted
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
