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

import android.content.Context
import android.view.View
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerDefaults
import androidx.compose.foundation.pager.PagerSnapDistance
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Air
import androidx.compose.material.icons.outlined.CloudQueue
import androidx.compose.material.icons.outlined.FormatListBulleted
import androidx.compose.material.icons.outlined.Navigation
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.ViewColumn
import androidx.compose.material.icons.outlined.WaterDrop
import androidx.compose.material.icons.outlined.WbSunny
import androidx.compose.material.icons.outlined.WbTwilight
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.LocalViewConfiguration
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import breezyweather.domain.location.model.Location
import breezyweather.domain.weather.model.Hourly
import breezyweather.domain.weather.reference.WeatherCode
import androidx.lifecycle.Observer
import kotlinx.coroutines.launch
import org.breezyweather.R
import org.breezyweather.common.bus.EventBus
import org.breezyweather.common.extensions.currentLocale
import org.breezyweather.common.extensions.formatMeasure
import org.breezyweather.common.extensions.formatValue
import org.breezyweather.common.extensions.getFormattedTime
import org.breezyweather.common.extensions.getHour
import org.breezyweather.common.extensions.is12Hour
import org.breezyweather.common.options.appearance.DetailScreen
import org.breezyweather.domain.weather.model.getDirection
import org.breezyweather.domain.settings.SettingsChangedMessage
import org.breezyweather.domain.settings.SettingsManager
import org.breezyweather.ui.theme.originos.OriginTheme
import org.breezyweather.ui.theme.originos.components.OriginGlassCard
import org.breezyweather.ui.theme.resource.providers.ResourceProvider
import org.breezyweather.unit.formatting.UnitWidth
import org.breezyweather.unit.speed.SpeedUnit
import org.breezyweather.unit.temperature.TemperatureUnit
import org.breezyweather.unit.precipitation.PrecipitationUnit
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToInt

private const val HOURS_PER_PAGE = 6
private val HourlyPillShape = RoundedCornerShape(percent = 50)
private val HourlyPrecipBarShape = RoundedCornerShape(99.dp)

enum class OriginHourlyMode(val detailScreen: DetailScreen) {
    CONDITIONS(DetailScreen.TAG_CONDITIONS),
    PRECIPITATION(DetailScreen.TAG_PRECIPITATION),
    WIND(DetailScreen.TAG_WIND),
}

enum class OriginHourlyViewStyle {
    PAGED,
    LIST,
}

@Immutable
private sealed interface HourlyTimelineItem {
    val stableKey: String

    @Immutable
    data class HourDisplay(
        override val stableKey: String,
        val isNow: Boolean,
        val timeLabel: String,
        val weatherCode: WeatherCode?,
        val isDaylight: Boolean,
        val tempLabel: String,
        val weatherText: String,
        val precipProb: Int,
        val precipProbLabel: String,
        val precipMm: Double,
        val precipAmountLabel: String,
        val precipListLabel: String,
        val windSpeedLabel: String,
        val windSpeedShortLabel: String,
        val windListLabel: String,
        val windDegree: Float?,
        val windDirectionShort: String,
    ) : HourlyTimelineItem

    @Immutable
    data class SunDisplay(
        override val stableKey: String,
        val timeLabel: String,
        val isSunrise: Boolean,
    ) : HourlyTimelineItem
}

@Composable
fun OriginHourlySection(
    location: Location,
    resourceProvider: ResourceProvider,
    temperatureUnit: TemperatureUnit,
    onOpenDetail: (DetailScreen) -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val locale = currentLocale()
    val is12Hour = is12Hour()
    val hostView = LocalView.current
    val touchSlop = LocalViewConfiguration.current.touchSlop
    val coroutineScope = rememberCoroutineScope()
    val weather = location.weather ?: return
    val hourlyList = remember(weather) {
        weather.fullNextHourlyForecast.take(24)
    }
    if (hourlyList.isEmpty()) return

    val colors = OriginTheme.colors
    val typography = OriginTheme.typography
    val animationsEnabled = rememberOriginAnimationsEnabled()

    var mode by rememberSaveable { mutableStateOf(OriginHourlyMode.CONDITIONS) }
    var viewStyle by rememberSaveable { mutableStateOf(OriginHourlyViewStyle.PAGED) }

    val settings = remember(context) { SettingsManager.getInstance(context) }
    var speedUnit by remember(context) { mutableStateOf(settings.getSpeedUnit(context)) }
    var precipitationUnit by remember(context) { mutableStateOf(settings.getPrecipitationUnit(context)) }
    DisposableEffect(context) {
        val observer = Observer<SettingsChangedMessage> {
            val nextSpeed = settings.getSpeedUnit(context)
            if (speedUnit != nextSpeed) speedUnit = nextSpeed
            val nextPrecip = settings.getPrecipitationUnit(context)
            if (precipitationUnit != nextPrecip) precipitationUnit = nextPrecip
        }
        val bus = EventBus.instance.with(SettingsChangedMessage::class.java)
        bus.observeForever(observer)
        onDispose { bus.removeObserver(observer) }
    }

    // Precompute formatted display models so paging flings allocate zero strings/formatters per frame
    val nowLabel = stringResource(R.string.origin_hourly_now)
    val allEntries = remember(
        hourlyList,
        weather.dailyForecast,
        location,
        temperatureUnit,
        locale,
        is12Hour,
        nowLabel,
        speedUnit,
        precipitationUnit
    ) {
        buildTimelineItems(
            nowLabel = nowLabel,
            context = context,
            locale = locale,
            is12Hour = is12Hour,
            hourlyList = hourlyList,
            location = location,
            temperatureUnit = temperatureUnit,
            speedUnit = speedUnit,
            precipitationUnit = precipitationUnit
        )
    }

    // Include inline sunrise/sunset in Conditions mode; keep pure hourly cadence for Rain/Wind modes
    val activeEntries = remember(allEntries, mode) {
        if (mode == OriginHourlyMode.CONDITIONS) {
            allEntries
        } else {
            allEntries.filterIsInstance<HourlyTimelineItem.HourDisplay>()
        }
    }

    val pages = remember(activeEntries) {
        activeEntries.chunked(HOURS_PER_PAGE)
    }
    val maxPrecipMm = remember(hourlyList) {
        (hourlyList.maxOfOrNull { it.precipitation?.total?.inMillimeters ?: 0.0 } ?: 0.0)
            .coerceAtLeast(2.0)
    }

    val pagerState = rememberPagerState(initialPage = 0, pageCount = { pages.size.coerceAtLeast(1) })
    LaunchedEffect(location.formattedId) {
        if (pagerState.currentPage != 0) {
            pagerState.scrollToPage(0)
        }
    }
    LaunchedEffect(pages.size) {
        val lastIdx = (pages.size - 1).coerceAtLeast(0)
        if (pagerState.currentPage > lastIdx) {
            pagerState.scrollToPage(lastIdx)
        }
    }

    val rainAtString = stringResource(R.string.origin_hourly_summary_rain_at)
    val steadyString = stringResource(R.string.origin_hourly_summary_steady)
    val windGustsString = stringResource(R.string.origin_hourly_summary_wind_gusts)
    val windMaxString = stringResource(R.string.origin_hourly_summary_wind_max)

    val summaryText = remember(
        weather,
        hourlyList,
        location,
        locale,
        is12Hour,
        context,
        speedUnit,
        rainAtString,
        steadyString,
        windGustsString,
        windMaxString
    ) {
        buildHourlySummary(
            rainAtString = rainAtString,
            steadyString = steadyString,
            windGustsString = windGustsString,
            windMaxString = windMaxString,
            context = context,
            locale = locale,
            is12Hour = is12Hour,
            location = location,
            hourlyList = hourlyList
        )
    }

    // Consume leftover horizontal scroll & fling inside the pager so SwipeSwitchLayout never hijacks it
    val horizontalConsumeConnection = remember {
        object : NestedScrollConnection {
            override fun onPostScroll(
                consumed: Offset,
                available: Offset,
                source: NestedScrollSource,
            ): Offset = Offset(x = available.x, y = 0f)

            override suspend fun onPostFling(
                consumed: Velocity,
                available: Velocity,
            ): Velocity = Velocity(x = available.x, y = 0f)
        }
    }

    val pagerFlingBehavior = PagerDefaults.flingBehavior(
        state = pagerState,
        pagerSnapDistance = PagerSnapDistance.atMost(1),
        snapAnimationSpec = spring(
            dampingRatio = Spring.DampingRatioNoBouncy,
            stiffness = Spring.StiffnessMediumLow
        )
    )

    val onOpenModeDetail = remember(onOpenDetail, mode) {
        { onOpenDetail(mode.detailScreen) }
    }
    val onOpenSunDetail = remember(onOpenDetail) {
        { onOpenDetail(DetailScreen.TAG_SUN_MOON) }
    }

    OriginGlassCard(
        modifier = modifier,
        contentPadding = PaddingValues(top = 13.dp, bottom = 11.dp)
    ) {
        // Classic concise top summary aligned to OriginDailySection typography & 20dp margin
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = onOpenModeDetail
                )
                .padding(horizontal = 20.dp)
        ) {
            if (!summaryText.isNullOrBlank()) {
                Text(
                    text = summaryText,
                    style = typography.bodyCompact.copy(
                        fontSize = 13.sp,
                        lineHeight = 17.5.sp,
                        fontWeight = FontWeight.Normal
                    ),
                    color = colors.onGlassSecondary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            } else {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Schedule,
                        contentDescription = null,
                        tint = colors.onGlassMuted,
                        modifier = Modifier.size(13.dp)
                    )
                    Text(
                        text = stringResource(R.string.hourly_forecast),
                        style = typography.bodyCompact.copy(
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.Normal
                        ),
                        color = colors.onGlassMuted,
                        maxLines = 1
                    )
                }
            }
        }

        HorizontalDivider(
            modifier = Modifier.padding(horizontal = 20.dp, vertical = 10.dp),
            thickness = 0.5.dp,
            color = colors.glassDivider
        )

        AnimatedContent(
            targetState = viewStyle,
            transitionSpec = {
                if (animationsEnabled) {
                    (fadeIn(animationSpec = tween(180)) togetherWith fadeOut(animationSpec = tween(140)))
                        .using(SizeTransform(clip = false))
                } else {
                    (EnterTransition.None togetherWith ExitTransition.None)
                        .using(SizeTransform(clip = false))
                }
            },
            label = "originHourlyViewStyle"
        ) { currentStyle ->
            when (currentStyle) {
                OriginHourlyViewStyle.PAGED -> {
                    HorizontalPager(
                        state = pagerState,
                        beyondViewportPageCount = 1,
                        flingBehavior = pagerFlingBehavior,
                        key = { pageIdx ->
                            pages.getOrNull(pageIdx)?.firstOrNull()?.stableKey ?: "page_$pageIdx"
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .disallowParentHorizontalIntercept(
                                hostView = hostView,
                                touchSlop = touchSlop,
                                enabled = pages.size > 1
                            )
                            .nestedScroll(horizontalConsumeConnection)
                    ) { pageIdx ->
                        val pageEntries = pages.getOrNull(pageIdx).orEmpty()
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 10.dp),
                            verticalAlignment = Alignment.Top
                        ) {
                            pageEntries.forEach { entry ->
                                Box(
                                    modifier = Modifier.weight(1f),
                                    contentAlignment = Alignment.TopCenter
                                ) {
                                    when (entry) {
                                        is HourlyTimelineItem.HourDisplay -> {
                                            HourlyPagedColumn(
                                                entry = entry,
                                                mode = mode,
                                                maxPrecipMm = maxPrecipMm,
                                                animationsEnabled = animationsEnabled,
                                                resourceProvider = resourceProvider,
                                                onClick = onOpenModeDetail
                                            )
                                        }

                                        is HourlyTimelineItem.SunDisplay -> {
                                            SunEventPagedColumn(
                                                entry = entry,
                                                onClick = onOpenSunDetail
                                            )
                                        }
                                    }
                                }
                            }
                            repeat((HOURS_PER_PAGE - pageEntries.size).coerceAtLeast(0)) {
                                Spacer(modifier = Modifier.weight(1f))
                            }
                        }
                    }
                }

                OriginHourlyViewStyle.LIST -> {
                    val listHours = remember(allEntries) {
                        allEntries.filterIsInstance<HourlyTimelineItem.HourDisplay>().take(12)
                    }
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp)
                    ) {
                        listHours.forEachIndexed { idx, item ->
                            HourlyListRow(
                                item = item,
                                mode = mode,
                                animationsEnabled = animationsEnabled,
                                resourceProvider = resourceProvider,
                                onClick = onOpenModeDetail
                            )
                            if (idx < listHours.lastIndex) {
                                HorizontalDivider(
                                    thickness = 0.5.dp,
                                    color = colors.glassDivider.copy(alpha = 0.45f)
                                )
                            }
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        // Integrated sleek single-line footer: mode switcher (left) · page dots (center) · List/Hours toggle (right)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier.weight(1f),
                contentAlignment = Alignment.CenterStart
            ) {
                Row(
                    modifier = Modifier
                        .heightIn(min = 34.dp)
                        .clip(HourlyPillShape)
                        .background(Color.White.copy(alpha = 0.08f))
                        .padding(3.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    HourlyModeChip(
                        icon = Icons.Outlined.CloudQueue,
                        selected = mode == OriginHourlyMode.CONDITIONS,
                        animationsEnabled = animationsEnabled,
                        contentDescription = stringResource(R.string.origin_hourly_mode_conditions),
                        onClick = { mode = OriginHourlyMode.CONDITIONS }
                    )
                    HourlyModeChip(
                        icon = Icons.Outlined.WaterDrop,
                        selected = mode == OriginHourlyMode.PRECIPITATION,
                        animationsEnabled = animationsEnabled,
                        contentDescription = stringResource(R.string.origin_hourly_mode_precipitation),
                        onClick = { mode = OriginHourlyMode.PRECIPITATION }
                    )
                    HourlyModeChip(
                        icon = Icons.Outlined.Air,
                        selected = mode == OriginHourlyMode.WIND,
                        animationsEnabled = animationsEnabled,
                        contentDescription = stringResource(R.string.origin_hourly_mode_wind),
                        onClick = { mode = OriginHourlyMode.WIND }
                    )
                }
            }

            if (viewStyle == OriginHourlyViewStyle.PAGED && pages.size > 1) {
                HourlyPageIndicators(
                    pagerState = pagerState,
                    pageCount = pages.size,
                    animationsEnabled = animationsEnabled,
                    onSelectPage = { pageIdx ->
                        coroutineScope.launch {
                            if (animationsEnabled) {
                                pagerState.animateScrollToPage(pageIdx)
                            } else {
                                pagerState.scrollToPage(pageIdx)
                            }
                        }
                    }
                )
            }

            Box(
                modifier = Modifier.weight(1f),
                contentAlignment = Alignment.CenterEnd
            ) {
                Row(
                    modifier = Modifier
                        .heightIn(min = 34.dp)
                        .clip(HourlyPillShape)
                        .background(Color.White.copy(alpha = 0.08f))
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            role = Role.Button,
                            onClick = {
                                viewStyle = if (viewStyle == OriginHourlyViewStyle.PAGED) {
                                    OriginHourlyViewStyle.LIST
                                } else {
                                    OriginHourlyViewStyle.PAGED
                                }
                            }
                        )
                        .padding(horizontal = 11.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        imageVector = if (viewStyle == OriginHourlyViewStyle.PAGED) {
                            Icons.Outlined.FormatListBulleted
                        } else {
                            Icons.Outlined.ViewColumn
                        },
                        contentDescription = null,
                        tint = colors.onGlassSecondary,
                        modifier = Modifier.size(13.dp)
                    )
                    Text(
                        text = stringResource(
                            if (viewStyle == OriginHourlyViewStyle.PAGED) {
                                R.string.origin_hourly_view_cards
                            } else {
                                R.string.origin_hourly_view_hours
                            }
                        ),
                        style = typography.bodyCompact.copy(
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Medium
                        ),
                        color = colors.onGlassSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

/**
 * Claims horizontal drag gestures early on [PointerEventPass.Initial] so the parent
 * [org.breezyweather.ui.common.widgets.SwipeSwitchLayout] never steals a horizontal swipe
 * meant for the 6-hour [HorizontalPager], while leaving vertical page scrolling untouched.
 */
private fun Modifier.disallowParentHorizontalIntercept(
    hostView: View,
    touchSlop: Float,
    enabled: Boolean,
): Modifier = if (!enabled) {
    this
} else {
    pointerInput(hostView, touchSlop) {
        awaitEachGesture {
            val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
            val startPos = down.position
            var decided = false
            try {
                while (true) {
                    val event = awaitPointerEvent(pass = PointerEventPass.Initial)
                    val active = event.changes.firstOrNull { it.pressed }
                    if (active == null) break
                    if (!decided) {
                        val dx = abs(active.position.x - startPos.x)
                        val dy = abs(active.position.y - startPos.y)
                        val threshold = touchSlop * 0.45f
                        if (dx > threshold || dy > threshold) {
                            decided = true
                            hostView.parent?.requestDisallowInterceptTouchEvent(dx >= dy)
                        }
                    }
                }
            } finally {
                hostView.parent?.requestDisallowInterceptTouchEvent(false)
            }
        }
    }
}

@Composable
private fun HourlyPageIndicators(
    pagerState: PagerState,
    pageCount: Int,
    animationsEnabled: Boolean,
    onSelectPage: (Int) -> Unit,
) {
    val colors = OriginTheme.colors
    val currentPage = pagerState.currentPage
    Row(
        modifier = Modifier.padding(horizontal = 6.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically
    ) {
        repeat(pageCount) { pageIdx ->
            val isActive = currentPage == pageIdx
            val pageDescription = stringResource(
                R.string.origin_hourly_page_indicator,
                pageIdx + 1,
                pageCount
            )
            val dotWidth by animateDpAsState(
                targetValue = if (isActive) 14.dp else 4.5.dp,
                animationSpec = if (animationsEnabled) {
                    spring(
                        dampingRatio = Spring.DampingRatioNoBouncy,
                        stiffness = Spring.StiffnessMedium
                    )
                } else {
                    snap()
                },
                label = "hourlyPageDotWidth"
            )
            val dotColor by animateColorAsState(
                targetValue = if (isActive) {
                    colors.onGlassPrimary.copy(alpha = 0.88f)
                } else {
                    colors.onGlassMuted.copy(alpha = 0.36f)
                },
                animationSpec = if (animationsEnabled) tween(180) else snap(),
                label = "hourlyPageDotColor"
            )
            Box(
                modifier = Modifier
                    .clip(CircleShape)
                    .semantics {
                        role = Role.Button
                        contentDescription = pageDescription
                    }
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = { onSelectPage(pageIdx) }
                    )
                    .padding(horizontal = 2.5.dp, vertical = 10.dp),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .width(dotWidth)
                        .height(4.5.dp)
                        .clip(CircleShape)
                        .background(dotColor)
                )
            }
        }
    }
}

@Composable
private fun HourlyModeChip(
    icon: ImageVector,
    selected: Boolean,
    animationsEnabled: Boolean,
    contentDescription: String,
    onClick: () -> Unit,
) {
    val colors = OriginTheme.colors
    val bg by animateColorAsState(
        targetValue = if (selected) Color.White.copy(alpha = 0.20f) else Color.Transparent,
        animationSpec = if (animationsEnabled) tween(160) else snap(),
        label = "hourlyModeChipBg"
    )
    Box(
        modifier = Modifier
            .clip(HourlyPillShape)
            .background(bg)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                role = Role.Button,
                onClick = onClick
            )
            .padding(horizontal = 9.dp, vertical = 7.dp),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = if (selected) colors.onGlassPrimary else colors.onGlassMuted,
            modifier = Modifier.size(14.dp)
        )
    }
}

@Composable
private fun HourlyPagedColumn(
    entry: HourlyTimelineItem.HourDisplay,
    mode: OriginHourlyMode,
    maxPrecipMm: Double,
    animationsEnabled: Boolean,
    resourceProvider: ResourceProvider,
    onClick: () -> Unit,
) {
    val colors = OriginTheme.colors
    val typography = OriginTheme.typography

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onClick
            )
            .padding(vertical = 2.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = entry.timeLabel,
            style = typography.bodyCompact.copy(
                fontSize = 12.sp,
                lineHeight = 16.sp,
                fontWeight = if (entry.isNow) FontWeight.Medium else FontWeight.Normal
            ),
            color = if (entry.isNow) colors.onGlassPrimary else colors.onGlassMuted,
            maxLines = 1
        )

        Spacer(modifier = Modifier.height(5.dp))

        AnimatedContent(
            targetState = mode,
            transitionSpec = {
                if (animationsEnabled) {
                    (fadeIn(animationSpec = tween(180)) + scaleIn(initialScale = 0.94f, animationSpec = tween(180)))
                        .togetherWith(fadeOut(animationSpec = tween(130)))
                        .using(SizeTransform(clip = false))
                } else {
                    (EnterTransition.None togetherWith ExitTransition.None)
                        .using(SizeTransform(clip = false))
                }
            },
            label = "originHourlyColumnMode"
        ) { activeMode ->
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                // Minimum 40dp visual slot keeps every mode aligned vertically while allowing large fontScale growth
                Column(
                    modifier = Modifier.heightIn(min = 40.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    when (activeMode) {
                        OriginHourlyMode.CONDITIONS -> {
                            OriginWeatherIcon(
                                provider = resourceProvider,
                                weatherCode = entry.weatherCode,
                                isDaylight = entry.isDaylight,
                                size = 22.dp
                            )
                            if (entry.precipProb >= 15) {
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = entry.precipProbLabel,
                                    style = typography.bodyCompact.copy(
                                        fontSize = 10.5.sp,
                                        lineHeight = 13.sp,
                                        fontWeight = FontWeight.Normal
                                    ),
                                    color = colors.accentPrimary,
                                    maxLines = 1
                                )
                            }
                        }

                        OriginHourlyMode.PRECIPITATION -> {
                            val targetFillFrac = when {
                                entry.precipMm > 0.0 -> (entry.precipMm / maxPrecipMm).toFloat().coerceIn(0.18f, 1f)
                                entry.precipProb > 0 -> (entry.precipProb / 100f).coerceIn(0.12f, 1f)
                                else -> 0.08f
                            }
                            val hasPrecip = entry.precipProb > 0 || entry.precipMm > 0.0
                            var animatedTarget by remember(entry.stableKey, animationsEnabled) {
                                mutableFloatStateOf(if (animationsEnabled) 0f else targetFillFrac)
                            }
                            LaunchedEffect(targetFillFrac, animationsEnabled) {
                                animatedTarget = targetFillFrac
                            }
                            val fillFracState = animateFloatAsState(
                                targetValue = animatedTarget,
                                animationSpec = if (animationsEnabled) {
                                    spring(
                                        dampingRatio = Spring.DampingRatioNoBouncy,
                                        stiffness = Spring.StiffnessMediumLow
                                    )
                                } else {
                                    snap()
                                },
                                label = "hourlyPrecipBarFill"
                            )
                            val trackColor = colors.glassDivider.copy(alpha = 0.65f)
                            val fillColor = colors.accentPrimary
                            Box(
                                modifier = Modifier
                                    .width(3.dp)
                                    .height(20.dp)
                                    .clip(HourlyPrecipBarShape)
                                    .drawWithCache {
                                        val corner = CornerRadius(size.width * 0.5f, size.width * 0.5f)
                                        onDrawBehind {
                                            drawRoundRect(color = trackColor, cornerRadius = corner)
                                            if (hasPrecip) {
                                                val frac = fillFracState.value.coerceIn(0f, 1f)
                                                val barH = size.height * frac
                                                if (barH > 0.5f) {
                                                    drawRoundRect(
                                                        color = fillColor,
                                                        topLeft = Offset(0f, size.height - barH),
                                                        size = Size(size.width, barH),
                                                        cornerRadius = corner
                                                    )
                                                }
                                            }
                                        }
                                    }
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = entry.precipProbLabel,
                                style = typography.bodyCompact.copy(
                                    fontSize = 10.5.sp,
                                    lineHeight = 13.sp,
                                    fontWeight = FontWeight.Normal
                                ),
                                color = if (entry.precipProb >= 15) colors.accentPrimary else colors.onGlassMuted,
                                maxLines = 1
                            )
                        }

                        OriginHourlyMode.WIND -> {
                            val targetDegree = entry.windDegree?.let { it + 180f }
                            if (targetDegree != null) {
                                var animatedWindTarget by remember(entry.stableKey, animationsEnabled) {
                                    mutableFloatStateOf(if (animationsEnabled) targetDegree - 28f else targetDegree)
                                }
                                LaunchedEffect(targetDegree, animationsEnabled) {
                                    animatedWindTarget = targetDegree
                                }
                                val animatedRotation = animateFloatAsState(
                                    targetValue = animatedWindTarget,
                                    animationSpec = if (animationsEnabled) {
                                        spring(
                                            dampingRatio = Spring.DampingRatioMediumBouncy,
                                            stiffness = Spring.StiffnessLow
                                        )
                                    } else {
                                        snap()
                                    },
                                    label = "hourlyWindArrowAngle"
                                )
                                Icon(
                                    imageVector = Icons.Outlined.Navigation,
                                    contentDescription = null,
                                    tint = colors.onGlassPrimary.copy(alpha = 0.90f),
                                    modifier = Modifier
                                        .size(16.dp)
                                        .graphicsLayer { rotationZ = animatedRotation.value }
                                )
                            } else {
                                Icon(
                                    imageVector = Icons.Outlined.Air,
                                    contentDescription = null,
                                    tint = colors.onGlassSecondary,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                            if (entry.windDirectionShort.isNotEmpty()) {
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = entry.windDirectionShort,
                                    style = typography.bodyCompact.copy(
                                        fontSize = 10.5.sp,
                                        lineHeight = 13.sp,
                                        fontWeight = FontWeight.Normal
                                    ),
                                    color = colors.onGlassMuted,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(5.dp))

                Box(
                    modifier = Modifier.heightIn(min = 20.dp),
                    contentAlignment = Alignment.Center
                ) {
                    val bottomText = when (activeMode) {
                        OriginHourlyMode.CONDITIONS -> entry.tempLabel
                        OriginHourlyMode.PRECIPITATION -> entry.precipAmountLabel
                        OriginHourlyMode.WIND -> entry.windSpeedShortLabel
                    }
                    Text(
                        text = bottomText,
                        style = typography.bodyCompact.copy(
                            fontSize = if (activeMode == OriginHourlyMode.CONDITIONS) 15.sp else 12.5.sp,
                            lineHeight = 19.sp,
                            fontWeight = FontWeight.Medium
                        ),
                        color = colors.onGlassPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

@Composable
private fun SunEventPagedColumn(
    entry: HourlyTimelineItem.SunDisplay,
    onClick: () -> Unit,
) {
    val colors = OriginTheme.colors
    val typography = OriginTheme.typography

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onClick
            )
            .padding(vertical = 2.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = entry.timeLabel,
            style = typography.bodyCompact.copy(
                fontSize = 12.sp,
                lineHeight = 16.sp,
                fontWeight = FontWeight.Normal
            ),
            color = colors.onGlassMuted,
            maxLines = 1
        )

        Spacer(modifier = Modifier.height(5.dp))

        Box(
            modifier = Modifier.heightIn(min = 40.dp),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = if (entry.isSunrise) Icons.Outlined.WbSunny else Icons.Outlined.WbTwilight,
                contentDescription = null,
                tint = colors.accentSecondary,
                modifier = Modifier.size(21.dp)
            )
        }

        Spacer(modifier = Modifier.height(5.dp))

        Box(
            modifier = Modifier.heightIn(min = 20.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = stringResource(
                    if (entry.isSunrise) R.string.origin_sunrise else R.string.origin_sunset
                ),
                style = typography.bodyCompact.copy(
                    fontSize = 11.sp,
                    lineHeight = 15.sp,
                    fontWeight = FontWeight.Medium
                ),
                color = colors.onGlassPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun HourlyListRow(
    item: HourlyTimelineItem.HourDisplay,
    mode: OriginHourlyMode,
    animationsEnabled: Boolean,
    resourceProvider: ResourceProvider,
    onClick: () -> Unit,
) {
    val colors = OriginTheme.colors
    val typography = OriginTheme.typography

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = item.timeLabel,
            style = typography.bodyCompact.copy(
                fontSize = 14.sp,
                fontWeight = if (item.isNow) FontWeight.Medium else FontWeight.Normal
            ),
            color = if (item.isNow) colors.onGlassPrimary else colors.onGlassMuted,
            modifier = Modifier.widthIn(min = 54.dp),
            maxLines = 1
        )

        OriginWeatherIcon(
            provider = resourceProvider,
            weatherCode = item.weatherCode,
            isDaylight = item.isDaylight,
            size = 22.dp
        )

        Spacer(modifier = Modifier.width(10.dp))

        AnimatedContent(
            targetState = mode,
            transitionSpec = {
                if (animationsEnabled) {
                    (fadeIn(animationSpec = tween(180)) togetherWith fadeOut(animationSpec = tween(130)))
                        .using(SizeTransform(clip = false))
                } else {
                    (EnterTransition.None togetherWith ExitTransition.None)
                        .using(SizeTransform(clip = false))
                }
            },
            modifier = Modifier.weight(1f),
            label = "originHourlyListMode"
        ) { activeMode ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                val middleText = when (activeMode) {
                    OriginHourlyMode.CONDITIONS -> item.weatherText.ifBlank {
                        if (item.precipProb >= 15) item.precipProbLabel else ""
                    }
                    OriginHourlyMode.PRECIPITATION -> item.precipListLabel
                    OriginHourlyMode.WIND -> item.windListLabel
                }
                Text(
                    text = middleText,
                    style = typography.bodyCompact.copy(
                        fontSize = 13.5.sp,
                        fontWeight = FontWeight.Normal
                    ),
                    color = if (activeMode == OriginHourlyMode.PRECIPITATION && item.precipProb >= 15) {
                        colors.accentPrimary
                    } else {
                        colors.onGlassSecondary
                    },
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )

                Spacer(modifier = Modifier.width(8.dp))

                Text(
                    text = when (activeMode) {
                        OriginHourlyMode.CONDITIONS -> item.tempLabel
                        OriginHourlyMode.PRECIPITATION -> item.precipProbLabel
                        OriginHourlyMode.WIND -> item.windSpeedLabel
                    },
                    style = typography.bodyCompact.copy(
                        fontSize = 14.5.sp,
                        fontWeight = FontWeight.Medium
                    ),
                    color = colors.onGlassPrimary,
                    textAlign = TextAlign.End,
                    maxLines = 1
                )
            }
        }
    }
}

private fun buildHourlySummary(
    rainAtString: String,
    steadyString: String,
    windGustsString: String,
    windMaxString: String,
    context: Context,
    locale: Locale,
    is12Hour: Boolean,
    location: Location,
    hourlyList: List<Hourly>,
): String? {
    val weather = location.weather ?: return null
    val providerSummary = weather.current?.hourlyForecast?.trim()?.takeIf { it.isNotEmpty() }
    if (providerSummary != null) return providerSummary

    val window = hourlyList.take(8)
    if (window.isEmpty()) return null

    val upcomingRain = window.drop(1).firstOrNull {
        (it.precipitationProbability?.total?.inPercent ?: 0.0) >= 40.0 ||
            (it.precipitation?.total?.inMillimeters ?: 0.0) >= 0.4
    }
    val lead = if (upcomingRain != null) {
        val time = upcomingRain.date.getFormattedTime(location, locale, is12Hour)
        String.format(locale, rainAtString, time)
    } else {
        val condText = weather.current?.weatherText?.trim()?.takeIf { it.isNotEmpty() }
            ?: window.firstOrNull()?.weatherText?.trim()?.takeIf { it.isNotEmpty() }
        condText?.let { String.format(locale, steadyString, it) }
    }

    val maxGust = window.mapNotNull { it.wind?.gusts }.maxByOrNull { it.inMetersPerSecond }
    val maxWind = window.mapNotNull { it.wind?.speed }.maxByOrNull { it.inMetersPerSecond }
    val windNote = when {
        maxGust != null && maxGust.inMetersPerSecond >= 6.9 -> {
            val formatted = maxGust.formatMeasure(context, UnitWidth.SHORT, UnitWidth.SHORT)
            String.format(locale, windGustsString, formatted)
        }
        maxWind != null && maxWind.inMetersPerSecond >= 5.0 -> {
            val formatted = maxWind.formatMeasure(context, UnitWidth.SHORT, UnitWidth.SHORT)
            String.format(locale, windMaxString, formatted)
        }
        else -> null
    }

    return listOfNotNull(lead, windNote).joinToString(" ").ifBlank { null }
}

private fun buildTimelineItems(
    nowLabel: String,
    context: Context,
    locale: Locale,
    is12Hour: Boolean,
    hourlyList: List<Hourly>,
    location: Location,
    temperatureUnit: TemperatureUnit,
    speedUnit: SpeedUnit,
    precipitationUnit: PrecipitationUnit,
): List<HourlyTimelineItem> {
    val windowStart = hourlyList.firstOrNull()?.date?.time ?: Long.MAX_VALUE
    val windowEnd = hourlyList.lastOrNull()?.date?.time ?: Long.MIN_VALUE
    val sunEvents = ArrayList<Pair<java.util.Date, Boolean>>(4).apply {
        location.weather?.dailyForecast?.forEach { daily ->
            daily.sun?.riseDate?.let { rise ->
                if (rise.time in (windowStart + 1) until windowEnd) add(rise to true)
            }
            daily.sun?.setDate?.let { set ->
                if (set.time in (windowStart + 1) until windowEnd) add(set to false)
            }
        }
        sortBy { it.first.time }
    }

    val settings = SettingsManager.getInstance(context)
    val useNumberFormatter = settings.useNumberFormatter
    val useMeasureFormat = settings.useMeasureFormat
    val result = ArrayList<HourlyTimelineItem>(hourlyList.size + sunEvents.size)
    var nextSunIdx = 0
    hourlyList.forEachIndexed { index, hourly ->
        val isNow = index == 0
        val tempLabel = hourly.temperature?.temperature?.formatValue(
            unit = temperatureUnit,
            width = UnitWidth.NARROW,
            locale = locale,
            useNumberFormatter = useNumberFormatter,
            useMeasureFormat = useMeasureFormat
        )?.let { "$it°" } ?: "--"
        val precipProb = hourly.precipitationProbability?.total?.inPercent?.roundToInt() ?: 0
        val precipProbLabel = "$precipProb%"
        val precipTotal = hourly.precipitation?.total
        val precipMm = precipTotal?.inMillimeters ?: 0.0
        val precipAmountLabel = if (precipTotal != null && precipMm > 0.05) {
            precipTotal.formatMeasure(
                context = context,
                unit = precipitationUnit,
                valueWidth = UnitWidth.NARROW,
                unitWidth = UnitWidth.SHORT
            )
        } else {
            "—"
        }
        val windSpeed = hourly.wind?.speed
        val windSpeedLabel = windSpeed?.format(
            context = context,
            unit = speedUnit,
            valueWidth = UnitWidth.NARROW,
            unitWidth = UnitWidth.SHORT,
            locale = locale,
            useNumberFormatter = useNumberFormatter,
            useMeasureFormat = useMeasureFormat
        ) ?: "--"
        val windSpeedShortLabel = windSpeed?.formatValue(
            unit = speedUnit,
            width = UnitWidth.NARROW,
            locale = locale,
            useNumberFormatter = useNumberFormatter,
            useMeasureFormat = useMeasureFormat
        )?.let { value ->
            val unitSuffix = windSpeedLabel.removePrefix(value).trim()
            if (unitSuffix.length <= 4) "$value $unitSuffix" else value
        } ?: "--"
        val windDegree = hourly.wind?.degree?.takeIf { it >= 0.0 }?.toFloat()
        val windDirectionShort = hourly.wind?.getDirection(context, short = true).orEmpty()
        val windListLabel = when {
            windDirectionShort.isNotBlank() && windSpeedLabel != "--" -> "$windDirectionShort · $windSpeedLabel"
            windDirectionShort.isNotBlank() -> windDirectionShort
            windSpeedLabel != "--" -> windSpeedLabel
            else -> ""
        }

        result.add(
            HourlyTimelineItem.HourDisplay(
                stableKey = "hour_${hourly.date.time}_$index",
                isNow = isNow,
                timeLabel = if (isNow) nowLabel else hourly.date.getHour(location, context),
                weatherCode = hourly.weatherCode,
                isDaylight = hourly.isDaylight,
                tempLabel = tempLabel,
                weatherText = hourly.weatherText.orEmpty(),
                precipProb = precipProb,
                precipProbLabel = precipProbLabel,
                precipMm = precipMm,
                precipAmountLabel = precipAmountLabel,
                precipListLabel = "$precipProbLabel · $precipAmountLabel",
                windSpeedLabel = windSpeedLabel,
                windSpeedShortLabel = windSpeedShortLabel,
                windListLabel = windListLabel,
                windDegree = windDegree,
                windDirectionShort = windDirectionShort
            )
        )

        val nextHourTime = hourlyList.getOrNull(index + 1)?.date?.time
        if (nextHourTime != null) {
            while (nextSunIdx < sunEvents.size && sunEvents[nextSunIdx].first.time <= hourly.date.time) {
                nextSunIdx++
            }
            if (nextSunIdx < sunEvents.size) {
                val (eventDate, isSunrise) = sunEvents[nextSunIdx]
                if (eventDate.time > hourly.date.time && eventDate.time < nextHourTime) {
                    result.add(
                        HourlyTimelineItem.SunDisplay(
                            stableKey = "sun_${eventDate.time}_$isSunrise",
                            timeLabel = eventDate.getFormattedTime(location, locale, is12Hour),
                            isSunrise = isSunrise
                        )
                    )
                    nextSunIdx++
                }
            }
        }
    }
    return result
}
