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

package org.breezyweather.ui.search

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import breezyweather.domain.location.model.Location
import org.breezyweather.R
import org.breezyweather.common.extensions.isDarkMode
import org.breezyweather.domain.settings.SettingsManager
import org.breezyweather.ui.main.originos.OriginAirQualityCard
import org.breezyweather.ui.main.originos.OriginDailySection
import org.breezyweather.ui.main.originos.OriginHeroSection
import org.breezyweather.ui.main.originos.OriginHighlightsCard
import org.breezyweather.ui.main.originos.OriginHourlySection
import org.breezyweather.ui.theme.originos.DisableSheetNavigationBarContrast
import org.breezyweather.ui.theme.originos.OriginTheme
import org.breezyweather.ui.theme.originos.OriginWeatherTheme
import org.breezyweather.ui.theme.originos.components.OriginGlassPill
import org.breezyweather.ui.theme.originos.originBottomGestureEdgeFade
import org.breezyweather.ui.theme.resource.ResourcesProviderFactory

/**
 * Full-bleed iOS/OriginOS-style Location Weather Preview Modal shown when tapping
 * a search result before confirming "Add" to the user's city list.
 */
@Composable
fun OriginLocationPreviewSheet(
    location: Location,
    isLoading: Boolean,
    hasError: Boolean,
    onConfigureSources: () -> Unit,
    onAddClick: () -> Unit,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val temperatureUnit = remember(context) {
        SettingsManager.getInstance(context).getTemperatureUnit(context)
    }
    val resourceProvider = remember { ResourcesProviderFactory.newInstance }

    OriginWeatherTheme(
        location = location,
        darkTheme = context.isDarkMode
    ) {
        val colors = OriginTheme.colors
        val typography = OriginTheme.typography

        ModalBottomSheet(
            onDismissRequest = onDismiss,
            sheetState = sheetState,
            dragHandle = null,
            containerColor = colors.skyBottom,
            contentColor = colors.onGlassPrimary,
            contentWindowInsets = { WindowInsets(0) },
            shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
        ) {
            DisableSheetNavigationBarContrast()
            val navBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .fillMaxHeight(0.92f)
                    .background(colors.skyBackdropBrush)
            ) {
                Column(modifier = Modifier.fillMaxSize()) {
                    // Top action bar: Cancel | Sources | Add
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        TextButton(onClick = onDismiss) {
                            Text(
                                text = stringResource(android.R.string.cancel),
                                style = typography.bodyCompact.copy(fontSize = 16.sp, fontWeight = FontWeight.Medium),
                                color = colors.onGlassPrimary
                            )
                        }

                        OriginGlassPill(
                            text = stringResource(R.string.origin_search_sources),
                            leadingVector = Icons.Outlined.Tune,
                            onClick = onConfigureSources
                        )

                        TextButton(onClick = onAddClick) {
                            Text(
                                text = stringResource(R.string.action_add_as_location).let {
                                    // Keep concise "Add" style while localized
                                    if (it.length > 14) "+" else it
                                },
                                style = typography.bodyCompact.copy(fontSize = 16.sp, fontWeight = FontWeight.Bold),
                                color = colors.accentSecondary
                            )
                        }
                    }

                    when {
                        isLoading && location.weather == null -> {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(bottom = navBottom),
                                contentAlignment = Alignment.Center
                            ) {
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    CircularProgressIndicator(color = colors.onGlassPrimary)
                                    Spacer(modifier = Modifier.height(14.dp))
                                    Text(
                                        text = stringResource(R.string.origin_search_preview_loading),
                                        style = typography.bodyCompact,
                                        color = colors.onGlassSecondary
                                    )
                                }
                            }
                        }

                        hasError && location.weather == null -> {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(
                                        start = 24.dp,
                                        top = 24.dp,
                                        end = 24.dp,
                                        bottom = 24.dp + navBottom
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Text(
                                        text = stringResource(R.string.origin_search_preview_failed),
                                        style = typography.bodyCompact,
                                        color = colors.onGlassPrimary,
                                        textAlign = TextAlign.Center
                                    )
                                    Spacer(modifier = Modifier.height(16.dp))
                                    Row(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(percent = 50))
                                            .background(colors.glassSurfaceElevated)
                                            .clickable(onClick = onAddClick)
                                            .padding(horizontal = 20.dp, vertical = 10.dp)
                                    ) {
                                        Text(
                                            text = stringResource(R.string.action_add_as_location),
                                            style = typography.bodyCompact.copy(fontWeight = FontWeight.SemiBold),
                                            color = colors.onGlassPrimary
                                        )
                                    }
                                }
                            }
                        }

                        else -> {
                            LazyColumn(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .originBottomGestureEdgeFade(fadeHeight = navBottom),
                                contentPadding = PaddingValues(bottom = navBottom + 28.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                item(key = "preview_hero") {
                                    OriginHeroSection(
                                        location = location,
                                        temperatureUnit = temperatureUnit,
                                        onAqiClick = {},
                                        onHeroTempClick = {}
                                    )
                                }
                                item(key = "preview_highlights") {
                                    Box(modifier = Modifier.padding(horizontal = 16.dp)) {
                                        OriginHighlightsCard(
                                            location = location,
                                            temperatureUnit = temperatureUnit,
                                            onClick = {}
                                        )
                                    }
                                }
                                item(key = "preview_hourly") {
                                    Box(modifier = Modifier.padding(horizontal = 16.dp)) {
                                        OriginHourlySection(
                                            location = location,
                                            resourceProvider = resourceProvider,
                                            temperatureUnit = temperatureUnit,
                                            onOpenDetail = {}
                                        )
                                    }
                                }
                                item(key = "preview_daily") {
                                    Box(modifier = Modifier.padding(horizontal = 16.dp)) {
                                        OriginDailySection(
                                            location = location,
                                            resourceProvider = resourceProvider,
                                            temperatureUnit = temperatureUnit,
                                            onDayClick = {}
                                        )
                                    }
                                }
                                item(key = "preview_aqi") {
                                    Box(modifier = Modifier.padding(horizontal = 16.dp)) {
                                        OriginAirQualityCard(
                                            location = location,
                                            onClick = {}
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
