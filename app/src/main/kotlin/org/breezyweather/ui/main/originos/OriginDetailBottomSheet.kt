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

package org.breezyweather.ui.main.originos

import android.os.Build
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.CompareArrows
import androidx.compose.material.icons.outlined.OpenInFull
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import breezyweather.domain.location.model.Location
import com.kyant.backdrop.backdrops.layerBackdrop
import com.kyant.backdrop.backdrops.rememberLayerBackdrop
import kotlinx.collections.immutable.toImmutableList
import kotlinx.coroutines.launch
import org.breezyweather.R
import org.breezyweather.common.options.appearance.DetailScreen
import org.breezyweather.common.source.PollenIndexSource
import org.breezyweather.domain.settings.SettingsManager
import org.breezyweather.domain.weather.index.PollutantIndex
import org.breezyweather.domain.weather.originos.YesterdayComparisonHelper
import org.breezyweather.ui.details.DailyPagerContent
import org.breezyweather.ui.details.DailyPagerIndicator
import org.breezyweather.ui.details.OriginDetailMetricSelectorBar
import org.breezyweather.ui.details.rememberDetailsPagerCache
import org.breezyweather.ui.theme.originos.DisableSheetNavigationBarContrast
import org.breezyweather.ui.theme.originos.LocalOriginBackdrop
import org.breezyweather.ui.theme.originos.LocalOriginOverlayBackdrop
import org.breezyweather.ui.theme.originos.OriginGlassSurfaceRole
import org.breezyweather.ui.theme.originos.OriginTheme
import org.breezyweather.ui.theme.originos.components.OriginGlassPill
import org.breezyweather.ui.theme.originos.originBottomGestureEdgeFade
import org.breezyweather.ui.theme.originos.originGlassSurface

private val DetailSheetTopShape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
private val DetailSheetHandleShape = RoundedCornerShape(999.dp)

@Composable
fun OriginDetailBottomSheet(
    location: Location,
    initialChart: DetailScreen,
    initialDailyIndex: Int,
    pollenIndexSource: PollenIndexSource?,
    onOpenFullScreen: (DetailScreen, Int) -> Unit,
    onDismiss: () -> Unit,
) {
    val weather = location.weather ?: return
    if (weather.dailyForecast.isEmpty()) return

    val context = LocalContext.current
    val colors = OriginTheme.colors
    val typography = OriginTheme.typography
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val scope = rememberCoroutineScope()

    val chartSaver = remember(initialChart) {
        Saver<DetailScreen, String>(
            save = { it.name },
            restore = { name -> DetailScreen.entries.firstOrNull { it.name == name } ?: initialChart }
        )
    }
    var selectedChart by rememberSaveable(initialChart, stateSaver = chartSaver) {
        mutableStateOf(initialChart)
    }
    val pollutantSaver = remember {
        Saver<PollutantIndex?, String>(
            save = { it?.name },
            restore = { name -> PollutantIndex.entries.firstOrNull { it.name == name } }
        )
    }
    var selectedPollutant by rememberSaveable(stateSaver = pollutantSaver) {
        mutableStateOf(null)
    }

    val availableScreens = remember(location) {
        DetailScreen.toDetailScreenList(location)
    }
    val safeInitialIndex = initialDailyIndex.coerceIn(0, weather.dailyForecast.lastIndex)
    val pages = remember(weather.dailyForecast) {
        weather.dailyForecast.map { it.date }.toImmutableList()
    }
    val pagerState = rememberPagerState(initialPage = safeInitialIndex) {
        weather.dailyForecast.size
    }
    val pagerCache = rememberDetailsPagerCache(weather, location.timeZone)

    LaunchedEffect(safeInitialIndex) {
        if (pagerState.currentPage != safeInitialIndex) {
            pagerState.scrollToPage(safeInitialIndex)
        }
    }

    val showComparisonPill = selectedChart == DetailScreen.TAG_CONDITIONS ||
        selectedChart == DetailScreen.TAG_FEELS_LIKE
    val comparisonText = remember(showComparisonPill, location, context) {
        if (!showComparisonPill) {
            ""
        } else {
            val temperatureUnit = SettingsManager.getInstance(context).getTemperatureUnit(context)
            val yesterdayComp = YesterdayComparisonHelper.getYesterdayComparison(context, location, temperatureUnit)
            val normalsLabel = YesterdayComparisonHelper.getNormalsDeltaLabel(context, location, temperatureUnit)
            listOfNotNull(
                yesterdayComp?.label?.takeIf { it.isNotBlank() },
                normalsLabel?.takeIf { it.isNotBlank() }
            ).joinToString(" · ")
        }
    }
    val onSelectChart = remember { { chart: DetailScreen -> selectedChart = chart } }
    val onSelectPollutant = remember { { pollutant: PollutantIndex? -> selectedPollutant = pollutant } }
    val headerTitleStyle = remember(typography) {
        typography.bodyCompact.copy(
            fontSize = 18.sp,
            lineHeight = 22.sp,
            fontWeight = FontWeight.Medium
        )
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = colors.skyBottom,
        scrimColor = Color(0xA60F172A),
        contentColor = colors.onGlassPrimary,
        contentWindowInsets = { WindowInsets(0) },
        shape = DetailSheetTopShape,
        dragHandle = null
    ) {
        DisableSheetNavigationBarContrast()
        val navBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight(0.88f)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .drawWithCache {
                        val skyBrush = Brush.verticalGradient(
                            colors = listOf(colors.skyTop, colors.skyMid, colors.skyBottom)
                        )
                        val topGlowCenter = Offset(size.width * 0.82f, size.height * 0.16f)
                        val topGlowRadius = (size.width * 0.72f).coerceAtLeast(1f)
                        val topGlowBrush = Brush.radialGradient(
                            colors = listOf(
                                colors.accentPrimary.copy(alpha = 0.24f),
                                Color.Transparent
                            ),
                            center = topGlowCenter,
                            radius = topGlowRadius
                        )
                        val bottomGlowCenter = Offset(size.width * 0.20f, size.height * 0.72f)
                        val bottomGlowRadius = (size.width * 0.70f).coerceAtLeast(1f)
                        val bottomGlowBrush = Brush.radialGradient(
                            colors = listOf(
                                colors.skyHorizonGlow.copy(alpha = 0.22f),
                                Color.Transparent
                            ),
                            center = bottomGlowCenter,
                            radius = bottomGlowRadius
                        )
                        onDrawBehind {
                            drawRect(skyBrush)
                            drawCircle(
                                brush = topGlowBrush,
                                center = topGlowCenter,
                                radius = topGlowRadius
                            )
                            drawCircle(
                                brush = bottomGlowBrush,
                                center = bottomGlowCenter,
                                radius = bottomGlowRadius
                            )
                        }
                    }
            )
            CompositionLocalProvider(
                LocalOriginBackdrop provides null,
                LocalOriginOverlayBackdrop provides null
            ) {
                Column(
                    modifier = Modifier.fillMaxSize()
                ) {
            Box(
                modifier = Modifier
                    .align(Alignment.CenterHorizontally)
                    .padding(top = 10.dp, bottom = 4.dp)
                    .size(width = 34.dp, height = 4.dp)
                    .clip(DetailSheetHandleShape)
                    .background(Color(0x45FFFFFF))
            )
            // Modal Top Header aligned to OriginTopHeaderBar scale
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        painter = painterResource(selectedChart.iconId),
                        contentDescription = null,
                        tint = colors.accentPrimary,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = if (selectedChart == DetailScreen.TAG_FEELS_LIKE) {
                            stringResource(R.string.origin_feels_like_title)
                        } else {
                            selectedChart.getName(context)
                        },
                        style = headerTitleStyle,
                        color = colors.onGlassPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .clickable { onOpenFullScreen(selectedChart, pagerState.currentPage) },
                        contentAlignment = Alignment.Center
                    ) {
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .originGlassSurface(
                                    shape = CircleShape,
                                    role = OriginGlassSurfaceRole.CIRCLE_BUTTON
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.OpenInFull,
                                contentDescription = stringResource(R.string.origin_open_full_details),
                                tint = colors.onGlassPrimary,
                                modifier = Modifier.size(17.dp)
                            )
                        }
                    }
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .clickable(onClick = onDismiss),
                        contentAlignment = Alignment.Center
                    ) {
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .originGlassSurface(
                                    shape = CircleShape,
                                    role = OriginGlassSurfaceRole.CIRCLE_BUTTON
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Close,
                                contentDescription = stringResource(R.string.action_close),
                                tint = colors.onGlassPrimary,
                                modifier = Modifier.size(17.dp)
                            )
                        }
                    }
                }
            }

            // Unified OriginOS Metric Selector Pills (shared with Full-Screen DetailsScreen)
            OriginDetailMetricSelectorBar(
                availableScreens = availableScreens,
                selectedChart = selectedChart,
                onSelectChart = onSelectChart
            )

            // Yesterday & Historical Normals contextual pill on Conditions / Feels Like
            if (showComparisonPill && comparisonText.isNotBlank()) {
                Box(modifier = Modifier.padding(horizontal = 16.dp, vertical = 3.dp)) {
                    OriginGlassPill(
                        text = comparisonText,
                        leadingVector = Icons.Outlined.CompareArrows,
                        accentColor = colors.accentSecondary
                    )
                }
            }

            DailyPagerIndicator(
                pages = pages,
                selectedProvider = { pagerState.currentPage },
                location = location,
                onClick = { targetPage ->
                    scope.launch {
                        pagerState.animateScrollToPage(targetPage)
                    }
                },
                todayIndex = weather.todayIndex
            )

            HorizontalDivider(thickness = 0.5.dp, color = colors.glassDivider)

            HorizontalPager(
                state = pagerState,
                key = { page -> pages.getOrNull(page)?.time ?: page },
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
            ) { page ->
                DailyPagerContent(
                    location = location,
                    selected = page,
                    selectedChart = selectedChart,
                    setSelectedChart = onSelectChart,
                    selectedPollutant = selectedPollutant,
                    setSelectedPollutant = onSelectPollutant,
                    pollenIndexSource = pollenIndexSource,
                    pagerCache = pagerCache,
                    bottomContentPadding = navBottom
                )
            }
        }
            }
        }
    }
}
