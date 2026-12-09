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

package org.breezyweather.ui.details.components

import androidx.appcompat.content.res.AppCompatResources
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.colorResource
import androidx.compose.ui.res.dimensionResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.isTraversalGroup
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.core.content.ContextCompat
import breezyweather.domain.location.model.Location
import breezyweather.domain.weather.model.Daily
import breezyweather.domain.weather.model.Hourly
import breezyweather.domain.weather.model.Wind
import com.patrykandpatrick.vico.compose.cartesian.axis.VerticalAxis
import com.patrykandpatrick.vico.compose.cartesian.data.CartesianChartModelProducer
import com.patrykandpatrick.vico.compose.cartesian.data.CartesianValueFormatter
import com.patrykandpatrick.vico.compose.cartesian.data.lineModel
import com.patrykandpatrick.vico.compose.cartesian.marker.CartesianMarker
import com.patrykandpatrick.vico.compose.cartesian.marker.CartesianMarkerVisibilityListener
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.ImmutableMap
import kotlinx.collections.immutable.persistentListOf
import kotlinx.collections.immutable.persistentMapOf
import kotlinx.collections.immutable.toImmutableList
import kotlinx.collections.immutable.toImmutableMap
import org.breezyweather.R
import org.breezyweather.common.extensions.currentLocale
import org.breezyweather.common.extensions.formatMeasure
import org.breezyweather.common.extensions.formatMeasureCompose
import org.breezyweather.common.extensions.getBeaufortScaleColor
import org.breezyweather.common.extensions.getBeaufortScaleStrength
import org.breezyweather.common.extensions.getBeaufortScaleStrengthCompose
import org.breezyweather.common.extensions.getFormattedTime
import org.breezyweather.common.extensions.is12Hour
import org.breezyweather.common.extensions.roundUpToNearestMultiplier
import org.breezyweather.common.extensions.toBitmap
import org.breezyweather.common.extensions.toDate
import org.breezyweather.common.options.appearance.DetailScreen
import org.breezyweather.common.utils.UnitUtils
import org.breezyweather.domain.settings.SettingsManager
import org.breezyweather.domain.weather.model.drawableArrow
import org.breezyweather.domain.weather.model.getDirection
import org.breezyweather.domain.weather.model.getIndex
import org.breezyweather.ui.common.charts.compose.BreezyLineChart
import org.breezyweather.ui.common.charts.compose.IconCartesianMarker
import org.breezyweather.ui.common.widgets.Material3ExpressiveCardListItem
import org.breezyweather.ui.theme.originos.originBottomGestureEdgeFade
import org.breezyweather.unit.formatting.UnitWidth
import org.breezyweather.unit.formatting.format
import org.breezyweather.unit.speed.Speed.Companion.beaufort
import org.breezyweather.unit.speed.Speed.Companion.metersPerSecond
import org.breezyweather.unit.speed.SpeedUnit
import org.breezyweather.unit.speed.toSpeed
import java.util.Date
import kotlin.math.max

@Composable
fun DetailsWind(
    location: Location,
    hourlyList: ImmutableList<Hourly>,
    daily: Daily,
    defaultValue: Pair<Date, Wind>?,
    modifier: Modifier = Modifier,
    bottomContentPadding: Dp = 0.dp,
) {
    val mappedValues = remember(hourlyList) {
        buildMap(hourlyList.size) {
            hourlyList.forEach { hourly ->
                val wind = hourly.wind ?: return@forEach
                if (wind.speed != null) {
                    put(hourly.date.time, wind)
                }
            }
        }.toImmutableMap()
    }
    var activeItem: Pair<Date, Wind>? by remember { mutableStateOf(null) }
    val currentMappedValues by rememberUpdatedState(mappedValues)
    val currentDefaultValue by rememberUpdatedState(defaultValue)
    val markerVisibilityListener = remember {
        object : CartesianMarkerVisibilityListener {
            override fun onShown(marker: CartesianMarker, targets: List<CartesianMarker.Target>) {
                activeItem = targets.firstOrNull()?.let { target ->
                    currentMappedValues.getOrElse(target.x.toLong()) { null }?.let {
                        Pair(target.x.toLong().toDate(), it)
                    }
                }
            }

            override fun onUpdated(marker: CartesianMarker, targets: List<CartesianMarker.Target>) {
                onShown(marker, targets)
            }

            override fun onHidden(marker: CartesianMarker) {
                activeItem = currentDefaultValue
            }
        }
    }
    val context = LocalContext.current
    val speedUnit = remember(context) {
        SettingsManager.getInstance(context).getSpeedUnit(context)
    }
    val modelProducer = remember { CartesianChartModelProducer() }
    val chartAnimTracker = rememberChartAnimationTracker()
    LaunchedEffect(mappedValues, speedUnit) {
        if (mappedValues.size >= DetailScreen.CHART_MIN_COUNT) {
            modelProducer.runTransaction {
                lineModel {
                    series(
                        x = mappedValues.keys,
                        y = mappedValues.values.map { it.speed!!.toDouble(speedUnit) }
                    )
                    if (mappedValues.values.any { it.gusts != null }) {
                        series(
                            x = mappedValues.keys,
                            y = mappedValues.values.map {
                                (it.gusts?.takeIf { g -> g > it.speed!! } ?: it.speed!!).toDouble(speedUnit)
                            }
                        )
                    }
                }
            }
        }
    }
    val listState = rememberLazyListState()

    LazyColumn(
        state = listState,
        modifier = modifier
            .fillMaxSize()
            .originBottomGestureEdgeFade(fadeHeight = bottomContentPadding, scrollableState = listState),
        contentPadding = PaddingValues(
            start = dimensionResource(R.dimen.normal_margin),
            top = dimensionResource(R.dimen.small_margin),
            end = dimensionResource(R.dimen.normal_margin),
            bottom = dimensionResource(R.dimen.small_margin) + bottomContentPadding
        )
    ) {
        item(key = "wind_header", contentType = "header") {
            WindHeader(location, daily, activeItem, defaultValue)
        }
        item(key = "wind_header_spacer", contentType = "spacer") {
            Spacer(modifier = Modifier.height(dimensionResource(R.dimen.normal_margin)))
        }
        if (mappedValues.size >= DetailScreen.CHART_MIN_COUNT) {
            item(key = "wind_chart", contentType = "chart") {
                WindChart(
                    location = location,
                    modelProducer = modelProducer,
                    mappedValues = mappedValues,
                    daily = daily,
                    markerVisibilityListener = markerVisibilityListener,
                    animateIn = consumeChartAnimateIn(chartAnimTracker)
                )
            }
        } else {
            item(key = "wind_chart_unavailable", contentType = "unavailable_chart") {
                UnavailableChart(mappedValues.size)
            }
        }
        item(key = "wind_about_spacer", contentType = "spacer") {
            Spacer(modifier = Modifier.height(dimensionResource(R.dimen.normal_margin)))
        }
        // TODO: Daily summary
        item(key = "wind_about_header", contentType = "section_header") {
            DetailsSectionHeader(stringResource(R.string.wind_speed_about))
        }
        item(key = "wind_about_card", contentType = "card_text") {
            DetailsCardText(stringResource(R.string.wind_speed_about_description))
        }
        item(key = "wind_scale_spacer", contentType = "spacer") {
            Spacer(modifier = Modifier.height(dimensionResource(R.dimen.normal_margin)))
        }
        item(key = "wind_scale_header", contentType = "section_header") {
            DetailsSectionHeader(stringResource(R.string.wind_strength_scale))
        }
        item(key = "wind_scale", contentType = "scale") {
            WindScale()
        }
        bottomDetailsInset()
    }
}

@Composable
fun WindHeader(
    location: Location,
    daily: Daily,
    activeItem: Pair<Date, Wind>?,
    defaultValue: Pair<Date, Wind>?,
) {
    val locale = currentLocale()
    val is12Hour = is12Hour()

    if (activeItem != null) {
        WindItem(
            {
                TextFixedHeight(
                    text = activeItem.first.getFormattedTime(location, locale, is12Hour),
                    style = MaterialTheme.typography.labelMedium
                )
            },
            activeItem.second
        )
    } else if (daily.day?.wind?.isValid == true || daily.night?.wind?.isValid == true) {
        WindSummary(daily.day?.wind, daily.night?.wind)
    } else {
        WindItem(
            {
                TextFixedHeight(
                    text = defaultValue?.first?.getFormattedTime(location, locale, is12Hour) ?: "",
                    style = MaterialTheme.typography.labelMedium
                )
            },
            activeItem?.second
        )
    }
}

@Composable
private fun WindSummary(
    daytimeWind: Wind?,
    nighttimeWind: Wind?,
) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(dimensionResource(R.dimen.small_margin)),
        modifier = Modifier
            .fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .semantics { isTraversalGroup = true }
        ) {
            daytimeWind?.let {
                WindItem(
                    { DaytimeLabel() },
                    it
                )
            }
        }
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .semantics { isTraversalGroup = true }
        ) {
            nighttimeWind?.let {
                WindItem(
                    { NighttimeLabelWithInfo() },
                    it
                )
            }
        }
    }
}

@Composable
private fun WindItem(
    header: @Composable () -> Unit,
    wind: Wind?,
    modifier: Modifier = Modifier,
) {
    val locale = currentLocale()
    val context = LocalContext.current
    val speedUnit = remember(context) { SettingsManager.getInstance(context).getSpeedUnit(context) }

    // Pre-compute semantic strings to avoid @Composable calls in clearAndSetSemantics lambdas
    val speedContentDesc = wind?.speed?.let { speed ->
        speed.formatMeasureCompose(locale, speedUnit, unitWidth = UnitWidth.LONG) +
            (
                wind.arrow?.let {
                    stringResource(org.breezyweather.unit.R.string.locale_separator) +
                        wind.getDirection(context, short = false)!!
                } ?: ""
            )
    }
    val gustsContentDesc = if (wind?.gusts != null && wind.speed != null && wind.gusts!! > wind.speed!!) {
        stringResource(R.string.wind_gusts_short) +
            stringResource(R.string.colon_separator) +
            wind.gusts!!.formatMeasureCompose(locale, speedUnit, unitWidth = UnitWidth.LONG)
    } else null

    Column(
        modifier = modifier.fillMaxWidth()
    ) {
        header()
        TextFixedHeight(
            text = buildAnnotatedString {
                wind?.speed?.let { speed ->
                    append(
                        UnitUtils.formatUnitsDifferentFontSize(
                            formattedMeasure = speed.formatMeasureCompose(locale, speedUnit),
                            fontSize = MaterialTheme.typography.headlineSmall.fontSize
                        )
                    )
                    wind.arrow?.let {
                        append(" ")
                        append(it)
                    }
                }
            },
            style = MaterialTheme.typography.displaySmall,
            modifier = Modifier
                .clearAndSetSemantics {
                    speedContentDesc?.let { contentDescription = it }
                }
        )
        if (wind?.gusts != null && wind.speed != null && wind.gusts!! > wind.speed!!) {
            TextFixedHeight(
                text = stringResource(R.string.wind_gusts_short) +
                    stringResource(R.string.colon_separator) +
                    wind.gusts!!.formatMeasureCompose(locale, speedUnit),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                overflow = TextOverflow.StartEllipsis,
                modifier = Modifier
                    .clearAndSetSemantics {
                        gustsContentDesc?.let { contentDescription = it }
                    }
            )
        } else {
            TextFixedHeight(
                text = "",
                style = MaterialTheme.typography.labelLarge,
                modifier = Modifier.clearAndSetSemantics {}
            )
        }
    }
}

@Composable
private fun WindChart(
    location: Location,
    modelProducer: CartesianChartModelProducer,
    mappedValues: ImmutableMap<Long, Wind>,
    daily: Daily,
    markerVisibilityListener: CartesianMarkerVisibilityListener,
    animateIn: Boolean,
) {
    val locale = currentLocale()
    val context = LocalContext.current

    val speedUnit = remember(context) { SettingsManager.getInstance(context).getSpeedUnit(context) }
    val step = speedUnit.chartStep
    val maxY = remember(mappedValues, speedUnit) {
        max(
            15.0, // TODO: Make this a const
            max(
                mappedValues.values.maxOfOrNull { it.gusts?.inMetersPerSecond ?: 0.0 } ?: 0.0,
                mappedValues.values.maxOf { it.speed!!.inMetersPerSecond }
            )
        ).metersPerSecond.toDouble(speedUnit).roundUpToNearestMultiplier(step)
    }
    val iconColor = MaterialTheme.colorScheme.onSurface
    val iconSizePx = with(LocalDensity.current) { IconCartesianMarker.DEFAULT_ICON_SIZE.roundToPx() }

    val endAxisValueFormatter = remember(context, locale, speedUnit) {
        CartesianValueFormatter { _, value, _ ->
            value.toSpeed(speedUnit).formatMeasure(context)
        }
    }
    val beaufort7Strength = 7.beaufort.getBeaufortScaleStrengthCompose(locale)
    val beaufort3Strength = 3.beaufort.getBeaufortScaleStrengthCompose(locale)

    // Pre-compute wind strength colors using ContextCompat (non-composable)
    val windStrengthColors = remember(context) {
        mapOf(
            R.color.windStrength_bf12 to ContextCompat.getColor(context, R.color.windStrength_bf12),
            R.color.windStrength_bf11 to ContextCompat.getColor(context, R.color.windStrength_bf11),
            R.color.windStrength_bf10 to ContextCompat.getColor(context, R.color.windStrength_bf10),
            R.color.windStrength_bf9 to ContextCompat.getColor(context, R.color.windStrength_bf9),
            R.color.windStrength_bf8 to ContextCompat.getColor(context, R.color.windStrength_bf8),
            R.color.windStrength_bf7 to ContextCompat.getColor(context, R.color.windStrength_bf7),
            R.color.windStrength_bf6 to ContextCompat.getColor(context, R.color.windStrength_bf6),
            R.color.windStrength_bf5 to ContextCompat.getColor(context, R.color.windStrength_bf5),
            R.color.windStrength_bf4 to ContextCompat.getColor(context, R.color.windStrength_bf4),
            R.color.windStrength_bf3 to ContextCompat.getColor(context, R.color.windStrength_bf3),
            R.color.windStrength_bf2 to ContextCompat.getColor(context, R.color.windStrength_bf2),
            R.color.windStrength_bf1 to ContextCompat.getColor(context, R.color.windStrength_bf1),
            R.color.windStrength_bf0 to ContextCompat.getColor(context, R.color.windStrength_bf0),
        )
    }
    val windStrengthColorsAlpha = remember(windStrengthColors) {
        windStrengthColors.mapValues { (_, color) -> Color(color).copy(alpha = 160f / 255f) }
    }

    val topIcons = remember(mappedValues, context, iconSizePx) {
        buildMap(mappedValues.size) {
            mappedValues.forEach { (x, wind) ->
                val drawableArrow = wind.drawableArrow ?: return@forEach
                val bmp = DetailsChartIconCache.getUntintedDrawableIcon(context, drawableArrow, iconSizePx)
                if (bmp != null) put(x, bmp)
            }
        }
    }
    val trendHorizontalLines = remember(maxY, speedUnit, beaufort7Strength, beaufort3Strength) {
        buildMap {
            if (maxY > 7.beaufort.toDouble(speedUnit)) {
                put(7.beaufort.toDouble(speedUnit), beaufort7Strength!!)
            }
            // TODO: Make this a const:
            if (maxY < (7.beaufort.inMetersPerSecond + 5.0).metersPerSecond.toDouble(speedUnit)) {
                put(3.beaufort.toDouble(speedUnit), beaufort3Strength!!)
            }
        }.toImmutableMap()
    }

    BreezyLineChart(
        location = location,
        modelProducer = modelProducer,
        theDay = daily.date,
        maxY = maxY,
        topIconValues = remember(mappedValues) { mappedValues.keys.toImmutableList() },
        topIconTint = iconColor,
        topIconProvider = remember(topIcons) { { x: Long -> topIcons[x] } },
        endAxisValueFormatter = endAxisValueFormatter,
        colors = remember(windStrengthColors, windStrengthColorsAlpha, speedUnit) {
            persistentListOf(
                persistentMapOf(
                    104.0.metersPerSecond.toDouble(speedUnit).toFloat() to Color(128, 128, 128),
                    77.0.metersPerSecond.toDouble(speedUnit).toFloat() to Color(205, 202, 112),
                    51.0.metersPerSecond.toDouble(speedUnit).toFloat() to Color(219, 212, 135),
                    46.0.metersPerSecond.toDouble(speedUnit).toFloat() to Color(231, 215, 215),
                    36.0.metersPerSecond.toDouble(speedUnit).toFloat() to Color(windStrengthColors[R.color.windStrength_bf12]!!),
                    30.5.metersPerSecond.toDouble(speedUnit).toFloat() to Color(windStrengthColors[R.color.windStrength_bf11]!!),
                    26.4.metersPerSecond.toDouble(speedUnit).toFloat() to Color(windStrengthColors[R.color.windStrength_bf10]!!),
                    24.475.metersPerSecond.toDouble(speedUnit).toFloat() to Color(109, 97, 163),
                    22.55.metersPerSecond.toDouble(speedUnit).toFloat() to Color(windStrengthColors[R.color.windStrength_bf9]!!),
                    18.9.metersPerSecond.toDouble(speedUnit).toFloat() to Color(windStrengthColors[R.color.windStrength_bf8]!!),
                    17.175.metersPerSecond.toDouble(speedUnit).toFloat() to Color(129, 58, 78),
                    15.45.metersPerSecond.toDouble(speedUnit).toFloat() to Color(windStrengthColors[R.color.windStrength_bf7]!!),
                    13.85.metersPerSecond.toDouble(speedUnit).toFloat() to Color(159, 127, 58),
                    12.25.metersPerSecond.toDouble(speedUnit).toFloat() to Color(windStrengthColors[R.color.windStrength_bf6]!!),
                    9.3.metersPerSecond.toDouble(speedUnit).toFloat() to Color(windStrengthColors[R.color.windStrength_bf5]!!),
                    6.7.metersPerSecond.toDouble(speedUnit).toFloat() to Color(windStrengthColors[R.color.windStrength_bf4]!!),
                    4.4.metersPerSecond.toDouble(speedUnit).toFloat() to Color(windStrengthColors[R.color.windStrength_bf3]!!),
                    2.4.metersPerSecond.toDouble(speedUnit).toFloat() to Color(windStrengthColors[R.color.windStrength_bf2]!!),
                    1.0.metersPerSecond.toDouble(speedUnit).toFloat() to Color(windStrengthColors[R.color.windStrength_bf1]!!),
                    0.0.metersPerSecond.toDouble(speedUnit).toFloat() to Color(windStrengthColors[R.color.windStrength_bf0]!!)
                ),
                persistentMapOf(
                    104.0.metersPerSecond.toDouble(speedUnit).toFloat() to Color(128, 128, 128, 160),
                    77.0.metersPerSecond.toDouble(speedUnit).toFloat() to Color(205, 202, 112, 160),
                    51.0.metersPerSecond.toDouble(speedUnit).toFloat() to Color(219, 212, 135, 160),
                    46.0.metersPerSecond.toDouble(speedUnit).toFloat() to Color(231, 215, 215, 160),
                    36.0.metersPerSecond.toDouble(speedUnit).toFloat() to windStrengthColorsAlpha[R.color.windStrength_bf12]!!,
                    30.5.metersPerSecond.toDouble(speedUnit).toFloat() to windStrengthColorsAlpha[R.color.windStrength_bf11]!!,
                    26.4.metersPerSecond.toDouble(speedUnit).toFloat() to windStrengthColorsAlpha[R.color.windStrength_bf10]!!,
                    24.475.metersPerSecond.toDouble(speedUnit).toFloat() to Color(109, 97, 163, 160),
                    22.55.metersPerSecond.toDouble(speedUnit).toFloat() to windStrengthColorsAlpha[R.color.windStrength_bf9]!!,
                    18.9.metersPerSecond.toDouble(speedUnit).toFloat() to windStrengthColorsAlpha[R.color.windStrength_bf8]!!,
                    17.175.metersPerSecond.toDouble(speedUnit).toFloat() to Color(129, 58, 78, 160),
                    15.45.metersPerSecond.toDouble(speedUnit).toFloat() to windStrengthColorsAlpha[R.color.windStrength_bf7]!!,
                    13.85.metersPerSecond.toDouble(speedUnit).toFloat() to Color(159, 127, 58, 160),
                    12.25.metersPerSecond.toDouble(speedUnit).toFloat() to windStrengthColorsAlpha[R.color.windStrength_bf6]!!,
                    9.3.metersPerSecond.toDouble(speedUnit).toFloat() to windStrengthColorsAlpha[R.color.windStrength_bf5]!!,
                    6.7.metersPerSecond.toDouble(speedUnit).toFloat() to windStrengthColorsAlpha[R.color.windStrength_bf4]!!,
                    4.4.metersPerSecond.toDouble(speedUnit).toFloat() to windStrengthColorsAlpha[R.color.windStrength_bf3]!!,
                    2.4.metersPerSecond.toDouble(speedUnit).toFloat() to windStrengthColorsAlpha[R.color.windStrength_bf2]!!,
                    1.0.metersPerSecond.toDouble(speedUnit).toFloat() to windStrengthColorsAlpha[R.color.windStrength_bf1]!!,
                    0.0.metersPerSecond.toDouble(speedUnit).toFloat() to windStrengthColorsAlpha[R.color.windStrength_bf0]!!
                )
            )
        },
        trendHorizontalLines = trendHorizontalLines,
        endAxisItemPlacer = remember(step) { VerticalAxis.ItemPlacer.step({ step }) },
        markerVisibilityListener = markerVisibilityListener,
        animateIn = animateIn
    )
}

@Immutable
private data class WindScaleRow(
    val color: Int,
    val indexText: String,
    val strengthText: String,
    val rangeText: String,
)

// TODO: Accessibility
@Composable
fun WindScale(
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val locale = currentLocale()
    val settings = remember(context) { SettingsManager.getInstance(context) }
    val speedUnit = remember(context, locale, settings) {
        settings.getSpeedUnit(context).let {
            if (it == SpeedUnit.BEAUFORT_SCALE) SpeedUnit.getDefaultUnit(locale) else it
        }
    }

    // Pre-compute display names to avoid context usage in lambdas
    val beaufortDisplayName = remember(context, locale) {
        SpeedUnit.BEAUFORT_SCALE.getDisplayName(context, locale)
    }
    val speedUnitDisplayName = remember(context, locale, speedUnit, settings) {
        speedUnit.getDisplayName(
            context,
            locale,
            useMeasureFormat = settings.useMeasureFormat
        )
    }
    val scaleRows = remember(context, locale, speedUnit, settings) {
        val useNumberFormatter = settings.useNumberFormatter
        val useMeasureFormat = settings.useMeasureFormat
        (0..12).map { index ->
            val beaufort = index.beaufort
            val nextBeaufort = if (index < 12) (index + 1).beaufort else null
            val startingValueFormatted = beaufort.formatValue(
                unit = speedUnit,
                locale = locale,
                useNumberFormatter = useNumberFormatter,
                useMeasureFormat = useMeasureFormat
            )
            val endingValueFormatted = nextBeaufort?.let {
                " – ${
                    it.toDouble(speedUnit).minus(0.1).toSpeed(speedUnit).formatValue(
                        unit = speedUnit,
                        locale = locale,
                        useNumberFormatter = useNumberFormatter,
                        useMeasureFormat = useMeasureFormat
                    )
                }"
            } ?: "+"
            WindScaleRow(
                color = beaufort.getBeaufortScaleColor(context),
                indexText = index.format(decimals = 0, locale = locale),
                strengthText = beaufort.getBeaufortScaleStrength(context)!!,
                rangeText = "$startingValueFormatted$endingValueFormatted"
            )
        }
    }

    Material3ExpressiveCardListItem(
        modifier = modifier,
        isFirst = true,
        isLast = true
    ) {
        Column(
            modifier = Modifier.padding(
                horizontal = dimensionResource(R.dimen.normal_margin),
                vertical = dimensionResource(R.dimen.small_margin)
            )
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(dimensionResource(R.dimen.small_margin)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    beaufortDisplayName,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.weight(1f)
                )
                Text(
                    stringResource(R.string.wind_strength_scale_description),
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.weight(1.5f)
                )
                Text(
                    speedUnitDisplayName,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.End,
                    modifier = Modifier.weight(1.5f)
                )
            }
            scaleRows.forEach { row ->
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(dimensionResource(R.dimen.small_margin)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = dimensionResource(R.dimen.small_margin))
                ) {
                    Row(
                        modifier = Modifier.weight(1f),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(dimensionResource(R.dimen.small_margin))
                    ) {
                        Icon(
                            modifier = Modifier
                                .size(dimensionResource(R.dimen.material_icon_size)),
                            painter = painterResource(R.drawable.ic_circle),
                            contentDescription = null,
                            tint = Color(row.color)
                        )
                        Text(
                            text = row.indexText
                        )
                    }
                    Text(
                        text = row.strengthText,
                        modifier = Modifier.weight(1.5f)
                    )
                    Text(
                        text = row.rangeText,
                        textAlign = TextAlign.End,
                        modifier = Modifier.weight(1.5f)
                    )
                }
            }
        }
    }
}
