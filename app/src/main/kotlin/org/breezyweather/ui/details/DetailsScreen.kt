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

package org.breezyweather.ui.details

import androidx.activity.compose.BackHandler
import androidx.activity.compose.LocalActivity
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FabPosition
import androidx.compose.material3.FloatingActionButtonMenu
import androidx.compose.material3.FloatingActionButtonMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.PrimaryScrollableTabRow
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.ToggleFloatingActionButton
import androidx.compose.material3.ToggleFloatingActionButtonDefaults.animateIcon
import androidx.compose.material3.animateFloatingActionButton
import androidx.compose.ui.text.style.TextOverflow
import org.breezyweather.domain.location.model.getPlace
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.isTraversalGroup
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.semantics.traversalIndex
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import breezyweather.domain.location.model.Location
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.persistentListOf
import kotlinx.collections.immutable.toImmutableList
import kotlinx.coroutines.launch
import org.breezyweather.R
import org.breezyweather.common.extensions.getCalendarMonth
import org.breezyweather.common.extensions.getFormattedDate
import org.breezyweather.common.extensions.getFormattedDayOfTheMonth
import org.breezyweather.common.extensions.getFormattedFullDayAndMonth
import org.breezyweather.common.extensions.getFormattedMediumDayAndMonthInAdditionalCalendar
import org.breezyweather.common.extensions.getWeek
import org.breezyweather.common.extensions.setSystemBarStyle
import org.breezyweather.common.extensions.toCalendarWithTimeZone
import org.breezyweather.common.extensions.toTimezoneSpecificHour
import org.breezyweather.common.options.appearance.CalendarHelper
import org.breezyweather.common.options.appearance.DetailScreen
import org.breezyweather.common.source.PollenIndexSource
import org.breezyweather.domain.weather.index.PollutantIndex
import org.breezyweather.domain.weather.model.getConcentration
import org.breezyweather.domain.weather.model.isToday
import org.breezyweather.domain.settings.SettingsManager
import org.breezyweather.ui.common.widgets.Material3Scaffold
import org.breezyweather.ui.common.widgets.insets.BWCenterAlignedTopAppBar
import org.breezyweather.ui.details.components.DetailsAirQuality
import org.breezyweather.ui.details.components.DetailsCloudCover
import org.breezyweather.ui.details.components.DetailsConditions
import org.breezyweather.ui.details.components.DetailsHumidity
import org.breezyweather.ui.details.components.DetailsPollen
import org.breezyweather.ui.details.components.DetailsPrecipitation
import org.breezyweather.ui.details.components.DetailsPressure
import org.breezyweather.ui.details.components.DetailsSunMoon
import org.breezyweather.ui.details.components.DetailsUV
import org.breezyweather.ui.details.components.DetailsVisibility
import org.breezyweather.ui.details.components.DetailsWind
import org.breezyweather.ui.theme.ThemeManager
import org.breezyweather.ui.theme.compose.BreezyWeatherTheme
import org.breezyweather.ui.theme.originos.LocalOriginBackdrop
import org.breezyweather.ui.theme.originos.LocalOriginOverlayBackdrop
import org.breezyweather.ui.theme.originos.OriginGlassSurfaceRole
import org.breezyweather.ui.theme.originos.OriginTheme
import org.breezyweather.ui.theme.originos.originGlassSurface
import org.breezyweather.ui.theme.originos.OriginWeatherTheme
import org.breezyweather.ui.theme.originos.originBottomGestureEdgeFade
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import com.kyant.backdrop.backdrops.layerBackdrop
import com.kyant.backdrop.backdrops.rememberLayerBackdrop
import java.util.Calendar
import java.util.Date

private val DetailsMetricPillShape = RoundedCornerShape(percent = 50)
private val DetailsDayTabShape = RoundedCornerShape(16.dp)

@Immutable
private data class DailyPagerTabModel(
    val timeMs: Long,
    val weekLabel: String,
    val dayOfMonth: String,
    val monthLabel: String,
    val a11yText: String,
)

@Composable
internal fun DailyWeatherScreen(
    onBackPressed: () -> Unit,
    detailsViewModel: DetailsViewModel = viewModel(),
) {
    val detailsUiState by detailsViewModel.uiState.collectAsState()

    val context = LocalContext.current
    val activity = LocalActivity.current

    val isLightTheme = ThemeManager.isLightTheme(context, detailsUiState.location)
    LaunchedEffect(activity) {
        // Keep light status bar icons over the OriginOS atmospheric backdrop
        activity?.window?.setSystemBarStyle(false)
    }

    OriginWeatherTheme(
        location = detailsUiState.location,
        darkTheme = !isLightTheme
    ) {
        val colors = OriginTheme.colors
        val typography = OriginTheme.typography
        val statusTop = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
        val navBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
        val detailsBackdrop = rememberLayerBackdrop()
        Box(modifier = Modifier.fillMaxSize()) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .layerBackdrop(detailsBackdrop)
                        .drawWithCache {
                            val skyBrush = colors.skyBackdropBrush
                            val topGlowCenter = Offset(size.width * 0.84f, size.height * 0.14f)
                            val topGlowRadius = (size.width * 0.72f).coerceAtLeast(1f)
                            val topGlowBrush = Brush.radialGradient(
                                colors = listOf(
                                    colors.accentPrimary.copy(alpha = 0.24f),
                                    Color.Transparent
                                ),
                                center = topGlowCenter,
                                radius = topGlowRadius
                            )
                            val bottomGlowCenter = Offset(size.width * 0.18f, size.height * 0.72f)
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
                    LocalOriginBackdrop provides detailsBackdrop,
                    LocalOriginOverlayBackdrop provides detailsBackdrop
                ) {
                    Column(
                        modifier = Modifier.fillMaxSize()
                    ) {
                // Unified OriginOS Full-Screen Header matching OriginTopHeaderBar & OriginDetailBottomSheet
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = statusTop + 10.dp, start = 16.dp, end = 16.dp, bottom = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .originGlassSurface(
                                shape = CircleShape,
                                role = OriginGlassSurfaceRole.CIRCLE_BUTTON
                            )
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null,
                                onClick = onBackPressed
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
                            contentDescription = stringResource(R.string.action_back),
                            tint = colors.onGlassPrimary,
                            modifier = Modifier.size(20.dp)
                        )
                    }

                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .padding(horizontal = 12.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                painter = painterResource(detailsUiState.selectedChart.iconId),
                                contentDescription = null,
                                tint = colors.accentPrimary,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = if (detailsUiState.selectedChart == DetailScreen.TAG_FEELS_LIKE) {
                                    stringResource(R.string.origin_feels_like_title)
                                } else {
                                    detailsUiState.selectedChart.getName(context)
                                },
                                style = typography.bodyCompact.copy(
                                    fontSize = 18.sp,
                                    lineHeight = 22.sp,
                                    fontWeight = FontWeight.Medium
                                ),
                                color = colors.onGlassPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        detailsUiState.location?.getPlace(context)?.takeIf { it.isNotBlank() }?.let { place ->
                            Text(
                                text = place,
                                style = typography.bodyCompact.copy(
                                    fontSize = 11.5.sp,
                                    lineHeight = 15.sp,
                                    fontWeight = FontWeight.Normal
                                ),
                                color = colors.onGlassMuted,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    Spacer(modifier = Modifier.size(40.dp))
                }

                detailsUiState.location?.let { loc ->
                    val weather = loc.weather
                    if (weather != null && weather.dailyForecast.isNotEmpty()) {
                        val scope = rememberCoroutineScope()
                        val availableScreens = remember(loc) {
                            DetailScreen.toDetailScreenList(loc)
                        }
                        val pages = remember(weather.dailyForecast) {
                            weather.dailyForecast.map { it.date }.toImmutableList()
                        }
                        val safeInitialPage = detailsUiState.initialIndex.coerceIn(0, weather.dailyForecast.lastIndex)
                        val pagerState = rememberPagerState(initialPage = safeInitialPage) {
                            weather.dailyForecast.size
                        }
                        val pagerPage by remember {
                            derivedStateOf { pagerState.currentPage }
                        }

                        OriginDetailMetricSelectorBar(
                            availableScreens = availableScreens,
                            selectedChart = detailsUiState.selectedChart,
                            onSelectChart = { chart -> detailsViewModel.setSelectedChart(chart) }
                        )

                        DailyPagerIndicator(
                            pages = pages,
                            selected = pagerPage,
                            location = loc,
                            onClick = {
                                scope.launch {
                                    pagerState.animateScrollToPage(it)
                                }
                            },
                            todayIndex = weather.todayIndex
                        )

                        HorizontalDivider(thickness = 0.5.dp, color = colors.glassDivider)

                        val pollenIndexSource = remember(loc) {
                            detailsViewModel.getPollenIndexSource(loc)
                        }

                        HorizontalPager(
                            state = pagerState,
                            key = { page -> pages.getOrNull(page)?.time ?: page },
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f)
                                .originBottomGestureEdgeFade()
                        ) { page ->
                            DailyPagerContent(
                                location = loc,
                                selected = page,
                                selectedChart = detailsUiState.selectedChart,
                                setSelectedChart = { chart -> detailsViewModel.setSelectedChart(chart) },
                                selectedPollutant = detailsUiState.selectedPollutant,
                                setSelectedPollutant = { pollutant -> detailsViewModel.setSelectedPollutant(pollutant) },
                                pollenIndexSource = pollenIndexSource,
                                bottomContentPadding = navBottom
                            )
                        }
                    }
                }
            }
        }
    }
}
}

@Composable
fun OriginDetailMetricSelectorBar(
    availableScreens: List<DetailScreen>,
    selectedChart: DetailScreen,
    onSelectChart: (DetailScreen) -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val colors = OriginTheme.colors
    val typography = OriginTheme.typography

    Row(
        modifier = modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 6.dp),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        availableScreens.forEach { screen ->
            val isSelected = selectedChart == screen ||
                (selectedChart == DetailScreen.TAG_FEELS_LIKE && screen == DetailScreen.TAG_CONDITIONS)
            val fillColor = when {
                isSelected -> colors.accentPrimary.copy(alpha = 0.24f)
                colors.isLightSky -> Color(0x180F1E36)
                else -> Color.White.copy(alpha = 0.12f)
            }
            Row(
                modifier = Modifier
                    .clip(DetailsMetricPillShape)
                    .background(fillColor, DetailsMetricPillShape)
                    .then(
                        if (isSelected) {
                            Modifier.border(
                                width = 0.6.dp,
                                color = colors.accentPrimary.copy(alpha = 0.42f),
                                shape = DetailsMetricPillShape
                            )
                        } else {
                            Modifier
                        }
                    )
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = { onSelectChart(screen) }
                    )
                    .padding(horizontal = 12.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    painter = painterResource(screen.iconId),
                    contentDescription = null,
                    tint = if (isSelected) colors.onGlassPrimary else colors.onGlassMuted,
                    modifier = Modifier.size(14.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = screen.getName(context),
                    style = typography.bodyCompact.copy(
                        fontSize = 12.5.sp,
                        lineHeight = 16.sp,
                        fontWeight = if (isSelected) FontWeight.Medium else FontWeight.Normal
                    ),
                    color = if (isSelected) colors.onGlassPrimary else colors.onGlassSecondary,
                    maxLines = 1
                )
            }
        }
    }
}

@Composable
fun DailyPagerIndicator(
    pages: ImmutableList<Date>,
    selected: Int,
    location: Location,
    onClick: (index: Int) -> Unit,
    modifier: Modifier = Modifier,
    todayIndex: Int? = null,
) {
    val context = LocalContext.current
    val alternateCalendar = remember(context) {
        CalendarHelper.getAlternateCalendarSetting(context)
    }
    val yesterdayShort = stringResource(R.string.daily_yesterday_short)
    val todayShort = stringResource(R.string.daily_today_short)
    val tomorrowShort = stringResource(R.string.daily_tomorrow_short)
    val yesterdayFull = stringResource(R.string.daily_yesterday)
    val todayFull = stringResource(R.string.daily_today)
    val tomorrowFull = stringResource(R.string.daily_tomorrow)
    val tabs = remember(
        pages,
        location,
        todayIndex,
        alternateCalendar,
        yesterdayShort,
        todayShort,
        tomorrowShort,
        yesterdayFull,
        todayFull,
        tomorrowFull,
        context
    ) {
        pages.mapIndexed { i, date ->
            val weekLabel = when {
                todayIndex == null -> date.getWeek(location, context)
                i == todayIndex - 1 -> yesterdayShort
                i == todayIndex -> todayShort
                i == todayIndex + 1 -> tomorrowShort
                else -> date.getWeek(location, context)
            }
            val a11yText = when {
                todayIndex == null -> date.getWeek(location, context, full = true)
                i == todayIndex - 1 -> yesterdayFull
                i == todayIndex -> todayFull
                i == todayIndex + 1 -> tomorrowFull
                else -> date.getWeek(location, context, full = true)
            } + " " + date.getFormattedFullDayAndMonth(location, context)
            val monthLabel = alternateCalendar?.let {
                date.getFormattedMediumDayAndMonthInAdditionalCalendar(location, context)
            } ?: date.getFormattedDate("MMM", location, context, withBestPattern = true)
            DailyPagerTabModel(
                timeMs = date.time,
                weekLabel = weekLabel,
                dayOfMonth = date.getFormattedDayOfTheMonth(location, context),
                monthLabel = monthLabel,
                a11yText = a11yText
            )
        }
    }
    val colors = OriginTheme.colors
    val typography = OriginTheme.typography
    val listState = rememberLazyListState()
    LaunchedEffect(selected) {
        if (pages.isNotEmpty()) {
            listState.animateScrollToItem((selected - 1).coerceAtLeast(0))
        }
    }
    LazyRow(
        state = listState,
        modifier = modifier.fillMaxWidth(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
            itemsIndexed(
                items = tabs,
                key = { i, tab -> "${tab.timeMs}_$i" },
                contentType = { _, _ -> "daily_pager_tab" }
            ) { i, tab ->
                val isSelected = selected == i
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier
                        .widthIn(min = 58.dp)
                        .clip(DetailsDayTabShape)
                        .then(
                            if (isSelected) {
                                Modifier
                                    .background(colors.accentPrimary.copy(alpha = 0.24f), DetailsDayTabShape)
                                    .border(
                                        width = 0.6.dp,
                                        color = colors.accentPrimary.copy(alpha = 0.42f),
                                        shape = DetailsDayTabShape
                                    )
                            } else {
                                Modifier
                            }
                        )
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            onClick = { onClick(i) }
                        )
                        .padding(horizontal = 10.dp, vertical = 6.dp)
                        .clearAndSetSemantics { contentDescription = tab.a11yText }
                ) {
                    Text(
                        text = tab.weekLabel,
                        style = typography.bodyCompact.copy(
                            fontSize = 11.sp,
                            lineHeight = 14.sp,
                            fontWeight = if (isSelected) FontWeight.Medium else FontWeight.Normal
                        ),
                        color = if (isSelected) colors.accentPrimary else colors.onGlassMuted,
                        maxLines = 1
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = tab.dayOfMonth,
                        style = typography.bodyCompact.copy(
                            fontSize = 18.sp,
                            lineHeight = 22.sp,
                            fontWeight = if (isSelected) FontWeight.Medium else FontWeight.Normal
                        ),
                        color = if (isSelected) colors.onGlassPrimary else colors.onGlassSecondary
                    )
                    Text(
                        text = tab.monthLabel,
                        style = typography.bodyCompact.copy(
                            fontSize = 10.5.sp,
                            lineHeight = 14.sp,
                            fontWeight = FontWeight.Normal
                        ),
                        color = if (isSelected) colors.accentPrimary else colors.onGlassMuted,
                        maxLines = 1
                    )
                }
            }
        }
}

@Composable
fun DailyPagerContent(
    location: Location,
    selected: Int,
    selectedChart: DetailScreen,
    setSelectedChart: (DetailScreen) -> Unit,
    selectedPollutant: PollutantIndex?,
    setSelectedPollutant: (PollutantIndex?) -> Unit,
    pollenIndexSource: PollenIndexSource?,
    modifier: Modifier = Modifier,
    bottomContentPadding: Dp = 0.dp,
) {
    val weather = location.weather ?: return
    val daily = remember(weather, selected) {
        weather.dailyForecast.getOrNull(selected)
    } ?: return

    val hourlyList = remember(weather, daily) {
        if (weather.hourlyForecast.isEmpty()) return@remember persistentListOf()
        val startingDate = daily.date.toTimezoneSpecificHour(location.timeZone, 0)
        val endingDate = daily.date.toCalendarWithTimeZone(location.timeZone).apply {
            add(Calendar.DAY_OF_MONTH, 1)
        }.time.toTimezoneSpecificHour(location.timeZone, 0)

        val firstHourlyIndex = weather.hourlyForecast.indexOfFirst {
            it.date >= startingDate
        }.let {
            if (it > 0 && weather.hourlyForecast[it].date > startingDate) it - 1 else it
        }
        if (firstHourlyIndex == -1) return@remember persistentListOf()

        val lastHourlyIndex = weather.hourlyForecast.indexOfFirst {
            it.date >= endingDate
        }.let { if (it == -1) weather.hourlyForecast.size - 1 else it }

        if (firstHourlyIndex > lastHourlyIndex) return@remember persistentListOf()

        // We are doing a subList to take into account 3-hourly/6-hourly
        // For example, a complete chart can be from 02:00 to 02:00 the next day
        weather.hourlyForecast.subList(firstHourlyIndex, lastHourlyIndex + 1).toImmutableList()
    }

    val currentUpdateTime = remember(weather) {
        weather.base.currentUpdateTime
            ?: weather.base.forecastUpdateTime
            ?: weather.base.refreshTime
    }

    val currentWithTime = remember(weather, daily, currentUpdateTime) {
        if (daily.isToday(location) && currentUpdateTime != null && currentUpdateTime > daily.date) {
            weather.current?.let { currentUpdateTime to it }
        } else {
            null
        }
    }

    Column(
        modifier = modifier
    ) {
        when (selectedChart) {
            DetailScreen.TAG_CONDITIONS, DetailScreen.TAG_FEELS_LIKE -> {
                val monthNormals = remember(weather.normals, daily.date, location) {
                    weather.normals[daily.date.getCalendarMonth(location)]
                }
                DetailsConditions(
                    location,
                    hourlyList,
                    daily,
                    monthNormals,
                    selectedChart,
                    { setSelectedChart(if (it) DetailScreen.TAG_CONDITIONS else DetailScreen.TAG_FEELS_LIKE) },
                    bottomContentPadding = bottomContentPadding
                )
            }
            DetailScreen.TAG_PRECIPITATION -> {
                DetailsPrecipitation(
                    location,
                    hourlyList,
                    daily,
                    bottomContentPadding = bottomContentPadding
                )
            }
            DetailScreen.TAG_WIND -> {
                DetailsWind(
                    location,
                    hourlyList,
                    daily,
                    currentWithTime?.let { (time, current) ->
                        current.wind?.takeIf { it.isValid }?.let { Pair(time, it) }
                    },
                    bottomContentPadding = bottomContentPadding
                )
            }
            DetailScreen.TAG_AIR_QUALITY -> {
                val supportedPollutants = remember(weather) {
                    PollutantIndex.entries
                        .filter { pollutant ->
                            weather.dailyForecast.any {
                                it.airQuality?.getConcentration(pollutant) != null
                            } ||
                                weather.hourlyForecast.any {
                                    it.airQuality?.getConcentration(pollutant) != null
                                } ||
                                weather.current?.airQuality?.getConcentration(pollutant) != null
                        }.toImmutableList()
                }

                DetailsAirQuality(
                    location,
                    supportedPollutants,
                    selectedPollutant,
                    setSelectedPollutant,
                    hourlyList,
                    daily,
                    currentWithTime?.let { (time, current) ->
                        current.airQuality?.takeIf { it.isValid }?.let { Pair(time, it) }
                    },
                    bottomContentPadding = bottomContentPadding
                )
            }
            DetailScreen.TAG_POLLEN -> {
                DetailsPollen(
                    daily.pollen,
                    pollenIndexSource,
                    bottomContentPadding = bottomContentPadding
                )
            }
            DetailScreen.TAG_UV_INDEX -> {
                DetailsUV(
                    location,
                    hourlyList,
                    daily,
                    currentWithTime?.let { (time, current) ->
                        current.uV?.takeIf { it.isValid }?.let { Pair(time, it) }
                    },
                    bottomContentPadding = bottomContentPadding
                )
            }
            DetailScreen.TAG_HUMIDITY -> {
                DetailsHumidity(
                    location,
                    hourlyList,
                    daily,
                    currentWithTime?.let { (time, current) ->
                        current.relativeHumidity?.let { Pair(time, it) }
                    },
                    currentWithTime?.let { (time, current) ->
                        current.dewPoint?.let { Pair(time, it) }
                    },
                    bottomContentPadding = bottomContentPadding
                )
            }
            DetailScreen.TAG_PRESSURE -> {
                DetailsPressure(
                    location,
                    hourlyList,
                    daily,
                    currentWithTime?.let { (time, current) ->
                        current.pressure?.let { Pair(time, it) }
                    },
                    bottomContentPadding = bottomContentPadding
                )
            }
            DetailScreen.TAG_CLOUD_COVER -> {
                DetailsCloudCover(
                    location,
                    hourlyList,
                    daily,
                    currentWithTime?.let { (time, current) ->
                        current.cloudCover?.let { Pair(time, it) }
                    },
                    bottomContentPadding = bottomContentPadding
                )
            }
            DetailScreen.TAG_VISIBILITY -> {
                DetailsVisibility(
                    location,
                    hourlyList,
                    daily,
                    currentWithTime?.let { (time, current) ->
                        current.visibility?.let { Pair(time, it) }
                    },
                    bottomContentPadding = bottomContentPadding
                )
            }
            DetailScreen.TAG_SUN_MOON -> {
                val sunTimes = remember(weather) {
                    weather.dailyForecast.mapNotNull { it.sun }
                }
                val moonTimes = remember(weather) {
                    weather.dailyForecast.mapNotNull { it.moon }
                }
                DetailsSunMoon(
                    location,
                    daily,
                    sunTimes,
                    moonTimes,
                    bottomContentPadding = bottomContentPadding
                )
            }
        }
    }
}
