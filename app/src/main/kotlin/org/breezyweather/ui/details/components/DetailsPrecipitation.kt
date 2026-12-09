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

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.dimensionResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.isTraversalGroup
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.buildAnnotatedString
import breezyweather.domain.location.model.Location
import breezyweather.domain.weather.model.Daily
import breezyweather.domain.weather.model.Hourly
import breezyweather.domain.weather.model.PrecipitationDuration
import breezyweather.domain.weather.model.PrecipitationProbability
import com.patrykandpatrick.vico.compose.cartesian.axis.VerticalAxis
import com.patrykandpatrick.vico.compose.cartesian.data.CartesianChartModelProducer
import com.patrykandpatrick.vico.compose.cartesian.data.CartesianValueFormatter
import com.patrykandpatrick.vico.compose.cartesian.data.columnModel
import com.patrykandpatrick.vico.compose.cartesian.data.lineModel
import com.patrykandpatrick.vico.compose.cartesian.marker.CartesianMarker
import com.patrykandpatrick.vico.compose.cartesian.marker.CartesianMarkerVisibilityListener
import com.patrykandpatrick.vico.compose.common.Fill
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.ImmutableMap
import kotlinx.collections.immutable.persistentListOf
import kotlinx.collections.immutable.persistentMapOf
import kotlinx.collections.immutable.toImmutableMap
import org.breezyweather.R
import org.breezyweather.common.extensions.currentLocale
import org.breezyweather.common.extensions.formatMeasure
import org.breezyweather.common.extensions.formatMeasureCompose
import org.breezyweather.common.extensions.formatPercentCompose
import org.breezyweather.common.extensions.formatTimeCompose
import org.breezyweather.common.extensions.is12Hour
import org.breezyweather.common.extensions.getFormattedTime
import org.breezyweather.common.extensions.roundUpToNearestMultiplier
import org.breezyweather.common.extensions.toDate
import org.breezyweather.common.extensions.formatPercent
import org.breezyweather.unit.ratio.RatioUnit
import org.breezyweather.common.options.appearance.DetailScreen
import org.breezyweather.common.utils.UnitUtils
import org.breezyweather.domain.settings.SettingsManager
import org.breezyweather.ui.common.charts.compose.BreezyBarChart
import org.breezyweather.ui.common.charts.compose.BreezyLineChart
import org.breezyweather.ui.theme.originos.originBottomGestureEdgeFade
import org.breezyweather.unit.formatting.UnitWidth
import org.breezyweather.unit.precipitation.Precipitation
import org.breezyweather.unit.precipitation.Precipitation.Companion.millimeters
import org.breezyweather.unit.precipitation.toPrecipitation
import org.breezyweather.unit.ratio.Ratio
import org.breezyweather.unit.ratio.Ratio.Companion.percent
import java.util.Date
import kotlin.math.max
import kotlin.time.Duration
import kotlin.time.DurationUnit

@Composable
fun DetailsPrecipitation(
    location: Location,
    hourlyList: ImmutableList<Hourly>,
    daily: Daily,
    modifier: Modifier = Modifier,
    bottomContentPadding: Dp = 0.dp,
) {
    val mappedQuantityValues = remember(hourlyList) {
        buildMap(hourlyList.size) {
            hourlyList.forEach { hourly ->
                val precipitationTotal = hourly.precipitation?.total ?: return@forEach
                put(hourly.date.time, precipitationTotal)
            }
        }.toImmutableMap()
    }
    var activeQuantityItem: Pair<Date, Precipitation>? by remember {
        mutableStateOf(null)
    }
    val currentMappedQuantityValues by rememberUpdatedState(mappedQuantityValues)
    val quantityMarkerVisibilityListener = remember {
        object : CartesianMarkerVisibilityListener {
            override fun onShown(marker: CartesianMarker, targets: List<CartesianMarker.Target>) {
                activeQuantityItem = targets.firstOrNull()?.let { target ->
                    currentMappedQuantityValues.getOrElse(target.x.toLong()) { null }?.let {
                        Pair(target.x.toLong().toDate(), it)
                    }
                }
            }

            override fun onUpdated(marker: CartesianMarker, targets: List<CartesianMarker.Target>) {
                onShown(marker, targets)
            }

            override fun onHidden(marker: CartesianMarker) {
                activeQuantityItem = null
            }
        }
    }

    val mappedProbabilityValues = remember(hourlyList) {
        buildMap(hourlyList.size) {
            hourlyList.forEach { hourly ->
                val precipitationProbabilityTotal = hourly.precipitationProbability?.total ?: return@forEach
                put(hourly.date.time, precipitationProbabilityTotal)
            }
        }.toImmutableMap()
    }
    var activeProbabilityItem: Pair<Date, Ratio>? by remember { mutableStateOf(null) }
    val currentMappedProbabilityValues by rememberUpdatedState(mappedProbabilityValues)
    val probabilityMarkerVisibilityListener = remember {
        object : CartesianMarkerVisibilityListener {
            override fun onShown(marker: CartesianMarker, targets: List<CartesianMarker.Target>) {
                activeProbabilityItem = targets.firstOrNull()?.let { target ->
                    currentMappedProbabilityValues.getOrElse(target.x.toLong()) { null }?.let {
                        Pair(target.x.toLong().toDate(), it)
                    }
                }
            }

            override fun onUpdated(marker: CartesianMarker, targets: List<CartesianMarker.Target>) {
                onShown(marker, targets)
            }

            override fun onHidden(marker: CartesianMarker) {
                activeProbabilityItem = null
            }
        }
    }
    val context = LocalContext.current
    val precipitationUnit = remember(context) {
        SettingsManager.getInstance(context).getPrecipitationUnit(context)
    }
    val quantityModelProducer = remember { CartesianChartModelProducer() }
    val quantityChartAnimTracker = rememberChartAnimationTracker()
    LaunchedEffect(mappedQuantityValues, precipitationUnit) {
        if (mappedQuantityValues.size >= DetailScreen.CHART_MIN_COUNT) {
            quantityModelProducer.runTransaction {
                columnModel {
                    series(
                        x = mappedQuantityValues.keys,
                        y = mappedQuantityValues.values.map { it.toDouble(precipitationUnit) }
                    )
                }
            }
        }
    }

    val probModelProducer = remember { CartesianChartModelProducer() }
    val probChartAnimTracker = rememberChartAnimationTracker()
    LaunchedEffect(mappedProbabilityValues) {
        if (mappedProbabilityValues.size >= DetailScreen.CHART_MIN_COUNT) {
            probModelProducer.runTransaction {
                lineModel {
                    series(
                        x = mappedProbabilityValues.keys,
                        y = mappedProbabilityValues.values.map { it.inPercent }
                    )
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
        item(key = "prec_header", contentType = "header") {
            PrecipitationHeader(location, daily, activeQuantityItem)
        }
        item(key = "prec_header_spacer", contentType = "spacer") {
            Spacer(modifier = Modifier.height(dimensionResource(R.dimen.normal_margin)))
        }
        if (mappedQuantityValues.size >= DetailScreen.CHART_MIN_COUNT) {
            item(key = "prec_chart", contentType = "chart") {
                PrecipitationChart(
                    location = location,
                    modelProducer = quantityModelProducer,
                    mappedValues = mappedQuantityValues,
                    daily = daily,
                    markerVisibilityListener = quantityMarkerVisibilityListener,
                    animateIn = consumeChartAnimateIn(quantityChartAnimTracker)
                )
            }
        } else {
            item(key = "prec_chart_unavailable", contentType = "unavailable_chart") {
                UnavailableChart(mappedQuantityValues.size)
            }
        }
        item(key = "prec_details", contentType = "details") {
            PrecipitationDetails(daily.day?.precipitation, daily.night?.precipitation)
        }
        if (daily.day?.precipitationProbability != null ||
            daily.night?.precipitationProbability != null ||
            mappedProbabilityValues.isNotEmpty()
        ) {
            item(key = "prec_prob_divider", contentType = "divider") {
                DetailsSectionDivider()
            }
            item(key = "prec_prob_title", contentType = "section_title") {
                Text(
                    text = stringResource(R.string.precipitation_probability),
                    style = MaterialTheme.typography.headlineSmall
                )
            }
            item(key = "prec_prob_title_spacer", contentType = "spacer") {
                Spacer(modifier = Modifier.height(dimensionResource(R.dimen.small_margin)))
            }
            item(key = "prec_prob_header", contentType = "header") {
                PrecipitationProbabilityHeader(location, daily, activeProbabilityItem)
            }
            item(key = "prec_prob_header_spacer", contentType = "spacer") {
                Spacer(modifier = Modifier.height(dimensionResource(R.dimen.normal_margin)))
            }
            if (mappedProbabilityValues.size >= DetailScreen.CHART_MIN_COUNT) {
                item(key = "prec_prob_chart", contentType = "chart") {
                    PrecipitationProbabilityChart(
                        location = location,
                        modelProducer = probModelProducer,
                        daily = daily,
                        markerVisibilityListener = probabilityMarkerVisibilityListener,
                        animateIn = consumeChartAnimateIn(probChartAnimTracker)
                    )
                }
            } else {
                item(key = "prec_prob_chart_unavailable", contentType = "unavailable_chart") {
                    UnavailableChart(mappedProbabilityValues.size)
                }
            }
            // TODO: Short explanation
            item(key = "prec_prob_details", contentType = "details") {
                PrecipitationProbabilityDetails(
                    daily.day?.precipitationProbability,
                    daily.night?.precipitationProbability
                )
            }
        }
        if ((daily.day?.precipitationDuration?.total?.inWholeMinutes ?: 0) > 0 ||
            (daily.night?.precipitationDuration?.total?.inWholeMinutes ?: 0) > 0
        ) {
            item(key = "prec_dur_divider", contentType = "divider") {
                DetailsSectionDivider()
            }
            item(key = "prec_dur_title", contentType = "section_title") {
                Text(
                    text = stringResource(R.string.precipitation_duration),
                    style = MaterialTheme.typography.headlineSmall
                )
            }
            item(key = "prec_dur_title_spacer", contentType = "spacer") {
                Spacer(modifier = Modifier.height(dimensionResource(R.dimen.small_margin)))
            }
            item(key = "prec_dur_summary", contentType = "details") {
                PrecipitationDurationSummary(
                    daily.day?.precipitationDuration,
                    daily.night?.precipitationDuration
                )
            }
        }
        bottomDetailsInset()
    }
}

@Composable
fun PrecipitationHeader(
    location: Location,
    daily: Daily,
    activeItem: Pair<Date, Precipitation>?,
) {
    val locale = currentLocale()
    val is12Hour = is12Hour()

    activeItem?.let {
        PrecipitationItem(
            header = {
                TextFixedHeight(
                    text = it.first.getFormattedTime(location, locale, is12Hour),
                    style = MaterialTheme.typography.labelMedium
                )
            },
            precipitation = it.second
        )
    } ?: PrecipitationSummary(daily.day?.precipitation, daily.night?.precipitation)
}

@Composable
private fun PrecipitationItem(
    header: @Composable () -> Unit,
    precipitation: Precipitation?,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val precipitationUnit = remember(context) {
        SettingsManager.getInstance(context).getPrecipitationUnit(context)
    }

    Column(
        modifier = modifier.fillMaxWidth()
    ) {
        header()
        TextFixedHeight(
            text = precipitation?.let { prec ->
                UnitUtils.formatUnitsDifferentFontSize(
                    formattedMeasure = prec.formatMeasure(context, precipitationUnit),
                    fontSize = MaterialTheme.typography.headlineSmall.fontSize
                )
            } ?: AnnotatedString(""),
            style = MaterialTheme.typography.displaySmall,
            modifier = Modifier
                .clearAndSetSemantics {
                    precipitation?.let { prec ->
                        contentDescription = prec.formatMeasure(context, precipitationUnit, unitWidth = UnitWidth.LONG)
                    }
                }
        )
    }
}

@Composable
private fun PrecipitationSummary(
    daytimePrecipitation: breezyweather.domain.weather.model.Precipitation?,
    nighttimePrecipitation: breezyweather.domain.weather.model.Precipitation?,
) {
    val context = LocalContext.current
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
            daytimePrecipitation?.total?.let {
                PrecipitationItem(
                    header = { DaytimeLabel() },
                    precipitation = it
                )
            }
        }
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .semantics { isTraversalGroup = true }
        ) {
            nighttimePrecipitation?.total?.let {
                PrecipitationItem(
                    header = { NighttimeLabelWithInfo() },
                    precipitation = it
                )
            }
        }
    }
}

@Composable
internal fun PrecipitationChart(
    location: Location,
    modelProducer: CartesianChartModelProducer,
    mappedValues: ImmutableMap<Long, Precipitation>,
    daily: Daily,
    markerVisibilityListener: CartesianMarkerVisibilityListener,
    animateIn: Boolean = true,
) {
    val context = LocalContext.current
    val locale = currentLocale()

    val precipitationUnit = remember(context) {
        SettingsManager.getInstance(context).getPrecipitationUnit(context)
    }
    val step = precipitationUnit.chartStep
    val maxY = remember(mappedValues, precipitationUnit) {
        max(
            breezyweather.domain.weather.model.Precipitation.PRECIPITATION_HOURLY_HEAVY,
            mappedValues.values.maxOf { it.inMillimeters }
        ).millimeters.toDouble(precipitationUnit).roundUpToNearestMultiplier(step)
    }
    val heavyLabel = stringResource(R.string.precipitation_intensity_heavy)
    val mediumLabel = stringResource(R.string.precipitation_intensity_medium)
    val lightLabel = stringResource(R.string.precipitation_intensity_light)

    val endAxisValueFormatter = remember(context, locale, precipitationUnit) {
        CartesianValueFormatter { _, value, _ ->
            value.toPrecipitation(precipitationUnit).formatMeasure(
                context,
                precipitationUnit,
                UnitWidth.NARROW,
                UnitWidth.NARROW
            )
        }
    }
    val trendHorizontalLines = remember(maxY, precipitationUnit, heavyLabel, mediumLabel, lightLabel) {
        buildMap {
            put(
                breezyweather.domain.weather.model.Precipitation.PRECIPITATION_HOURLY_HEAVY
                    .millimeters.toDouble(precipitationUnit),
                heavyLabel
            )
            if (maxY < breezyweather.domain.weather.model.Precipitation.PRECIPITATION_HOURLY_HEAVY.times(2.0)
                    .millimeters.toDouble(precipitationUnit)
            ) {
                put(
                    breezyweather.domain.weather.model.Precipitation.PRECIPITATION_HOURLY_MEDIUM
                        .millimeters.toDouble(precipitationUnit),
                    mediumLabel
                )
                put(
                    breezyweather.domain.weather.model.Precipitation.PRECIPITATION_HOURLY_LIGHT
                        .millimeters.toDouble(precipitationUnit),
                    lightLabel
                )
            }
        }.toImmutableMap()
    }

    BreezyBarChart(
        location = location,
        modelProducer = modelProducer,
        theDay = daily.date,
        maxY = maxY,
        endAxisValueFormatter = endAxisValueFormatter,
        barColorFill = remember { Fill(Color(60, 116, 160)) },
        trendHorizontalLines = trendHorizontalLines,
        endAxisItemPlacer = remember(step) { VerticalAxis.ItemPlacer.step({ step }) },
        markerVisibilityListener = markerVisibilityListener,
        animateIn = animateIn
    )
}

@Composable
private fun PrecipitationDetails(
    daytimePrecipitation: breezyweather.domain.weather.model.Precipitation?,
    nighttimePrecipitation: breezyweather.domain.weather.model.Precipitation?,
) {
    val (daytimePrecipitationItems, nighttimePrecipitationItems) = remember(daytimePrecipitation, nighttimePrecipitation) {
        val dayItems = mutableListOf<Pair<Int, Precipitation?>>()
        val nightItems = mutableListOf<Pair<Int, Precipitation?>>()

        if ((daytimePrecipitation?.rain?.value ?: 0) > 0 || (nighttimePrecipitation?.rain?.value ?: 0) > 0) {
            dayItems.add(Pair(R.string.precipitation_rain, daytimePrecipitation?.rain))
            nightItems.add(Pair(R.string.precipitation_rain, nighttimePrecipitation?.rain))
        }
        if ((daytimePrecipitation?.snow?.value ?: 0) > 0 || (nighttimePrecipitation?.snow?.value ?: 0) > 0) {
            dayItems.add(Pair(R.string.precipitation_snow, daytimePrecipitation?.snow))
            nightItems.add(Pair(R.string.precipitation_snow, nighttimePrecipitation?.snow))
        }
        if ((daytimePrecipitation?.ice?.value ?: 0) > 0 || (nighttimePrecipitation?.ice?.value ?: 0) > 0) {
            dayItems.add(Pair(R.string.precipitation_ice, daytimePrecipitation?.ice))
            nightItems.add(Pair(R.string.precipitation_ice, nighttimePrecipitation?.ice))
        }
        if ((daytimePrecipitation?.thunderstorm?.value ?: 0) > 0 ||
            (nighttimePrecipitation?.thunderstorm?.value ?: 0) > 0
        ) {
            dayItems.add(Pair(R.string.precipitation_thunderstorm, daytimePrecipitation?.thunderstorm))
            nightItems.add(Pair(R.string.precipitation_thunderstorm, nighttimePrecipitation?.thunderstorm))
        }
        dayItems to nightItems
    }

    if (daytimePrecipitationItems.isNotEmpty()) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(dimensionResource(R.dimen.small_margin)),
            modifier = Modifier
                .padding(top = dimensionResource(R.dimen.normal_margin))
                .fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .semantics { isTraversalGroup = true }
            ) {
                DaytimeLabel()
                daytimePrecipitationItems.forEach {
                    DailyPrecipitationDetail(it)
                }
            }
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .semantics { isTraversalGroup = true }
            ) {
                NighttimeLabelWithInfo()
                nighttimePrecipitationItems.forEach {
                    DailyPrecipitationDetail(it)
                }
            }
        }
    }
}

@Composable
fun DailyPrecipitationDetail(
    item: Pair<Int, Precipitation?>,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val locale = currentLocale()
    val unit = remember(context, item.first) {
        if (item.first == R.string.precipitation_snow) {
            SettingsManager.getInstance(context).getSnowfallUnit(context)
        } else {
            SettingsManager.getInstance(context).getPrecipitationUnit(context)
        }
    }
    val contentDesc = item.second?.let { prec ->
        stringResource(item.first) +
            stringResource(R.string.colon_separator) +
            prec.formatMeasureCompose(locale, unit, unitWidth = UnitWidth.LONG)
    }
    DetailsItem(
        headlineText = stringResource(item.first),
        supportingText = item.second?.formatMeasureCompose(locale, unit)
            ?: stringResource(R.string.null_data_text),
        modifier = modifier
            .padding(top = dimensionResource(R.dimen.normal_margin))
            .semantics(mergeDescendants = true) {}
            .clearAndSetSemantics {
                contentDesc?.let { contentDescription = it }
            }
    )
}

@Composable
fun PrecipitationProbabilityHeader(
    location: Location,
    daily: Daily,
    activeItem: Pair<Date, Ratio>?,
) {
    val locale = currentLocale()
    val is12Hour = is12Hour()

    activeItem?.let {
        PrecipitationProbabilityItem(
            header = {
                TextFixedHeight(
                    text = it.first.getFormattedTime(location, locale, is12Hour),
                    style = MaterialTheme.typography.labelMedium
                )
            },
            precipitationProbability = it.second
        )
    } ?: PrecipitationProbabilitySummary(daily.day?.precipitationProbability, daily.night?.precipitationProbability)
}

@Composable
private fun PrecipitationProbabilityItem(
    header: @Composable () -> Unit,
    precipitationProbability: Ratio?,
    modifier: Modifier = Modifier,
) {
    val locale = currentLocale()

    Column(
        modifier = modifier.fillMaxWidth()
    ) {
        if (precipitationProbability != null) {
            header()
        } else {
            TextFixedHeight(
                text = "",
                style = MaterialTheme.typography.labelMedium
            )
        }
        TextFixedHeight(
            text = precipitationProbability?.formatPercentCompose(locale) ?: "",
            style = MaterialTheme.typography.displaySmall
        )
    }
}

@Composable
private fun PrecipitationProbabilitySummary(
    daytimePrecipitationProbability: PrecipitationProbability?,
    nighttimePrecipitationProbability: PrecipitationProbability?,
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
            PrecipitationProbabilityItem(
                { DaytimeLabel() },
                daytimePrecipitationProbability?.total
            )
        }
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .semantics { isTraversalGroup = true }
        ) {
            PrecipitationProbabilityItem(
                { NighttimeLabelWithInfo() },
                nighttimePrecipitationProbability?.total
            )
        }
    }
}

@Composable
internal fun PrecipitationProbabilityChart(
    location: Location,
    modelProducer: CartesianChartModelProducer,
    daily: Daily,
    markerVisibilityListener: CartesianMarkerVisibilityListener,
    animateIn: Boolean = true,
) {
    val locale = currentLocale()

    val maxY = 100.0
    val context = LocalContext.current

    val endAxisValueFormatter = remember(context, locale) {
        CartesianValueFormatter { _, value, _ -> value.percent.formatPercent(context) }
    }

    BreezyLineChart(
        location = location,
        modelProducer = modelProducer,
        theDay = daily.date,
        maxY = maxY,
        endAxisValueFormatter = endAxisValueFormatter,
        colors = remember {
            persistentListOf(
                persistentMapOf(
                    // TODO
                    100f to Color(60, 116, 160),
                    0f to Color(60, 116, 160)
                )
            )
        },
        endAxisItemPlacer = remember { VerticalAxis.ItemPlacer.step({ 20.0 }) }, // Every 20 %
        markerVisibilityListener = markerVisibilityListener,
        animateIn = animateIn
    )
}

@Composable
internal fun PrecipitationProbabilityDetails(
    daytimePrecProb: PrecipitationProbability?,
    nighttimePrecProb: PrecipitationProbability?,
) {
    val (daytimePrecProbItems, nighttimePrecProbItems) = remember(daytimePrecProb, nighttimePrecProb) {
        val dayItems = mutableListOf<Pair<Int, Ratio?>>()
        val nightItems = mutableListOf<Pair<Int, Ratio?>>()

        if ((daytimePrecProb?.rain?.value ?: 0) > 0 || (nighttimePrecProb?.rain?.value ?: 0) > 0) {
            dayItems.add(Pair(R.string.precipitation_rain, daytimePrecProb?.rain))
            nightItems.add(Pair(R.string.precipitation_rain, nighttimePrecProb?.rain))
        }
        if ((daytimePrecProb?.snow?.value ?: 0) > 0 || (nighttimePrecProb?.snow?.value ?: 0) > 0) {
            dayItems.add(Pair(R.string.precipitation_snow, daytimePrecProb?.snow))
            nightItems.add(Pair(R.string.precipitation_snow, nighttimePrecProb?.snow))
        }
        if ((daytimePrecProb?.ice?.value ?: 0) > 0 || (nighttimePrecProb?.ice?.value ?: 0) > 0) {
            dayItems.add(Pair(R.string.precipitation_ice, daytimePrecProb?.ice))
            nightItems.add(Pair(R.string.precipitation_ice, nighttimePrecProb?.ice))
        }
        if ((daytimePrecProb?.thunderstorm?.value ?: 0) > 0 || (nighttimePrecProb?.thunderstorm?.value ?: 0) > 0) {
            dayItems.add(Pair(R.string.precipitation_thunderstorm, daytimePrecProb?.thunderstorm))
            nightItems.add(Pair(R.string.precipitation_thunderstorm, nighttimePrecProb?.thunderstorm))
        }
        dayItems to nightItems
    }

    if (daytimePrecProbItems.isNotEmpty()) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(dimensionResource(R.dimen.small_margin)),
            modifier = Modifier
                .padding(top = dimensionResource(R.dimen.normal_margin))
                .fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .semantics { isTraversalGroup = true }
            ) {
                DaytimeLabel()
                daytimePrecProbItems.forEach {
                    DailyPrecipitationProbabilityDetail(it)
                }
            }
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .semantics { isTraversalGroup = true }
            ) {
                NighttimeLabelWithInfo()
                nighttimePrecProbItems.forEach {
                    DailyPrecipitationProbabilityDetail(it)
                }
            }
        }
    }
}

@Composable
internal fun DailyPrecipitationProbabilityDetail(
    item: Pair<Int, Ratio?>,
    modifier: Modifier = Modifier,
) {
    val locale = currentLocale()

    val contentDesc = item.second?.let { pp ->
        stringResource(item.first) +
            stringResource(R.string.colon_separator) +
            pp.formatPercentCompose(locale)
    }
    DetailsItem(
        headlineText = stringResource(item.first),
        supportingText = item.second?.formatPercentCompose(locale) ?: stringResource(R.string.null_data_text),
        modifier = modifier
            .padding(top = dimensionResource(R.dimen.normal_margin))
            .semantics(mergeDescendants = true) {}
            .clearAndSetSemantics {
                contentDesc?.let { contentDescription = it }
            }
    )
}

@Composable
private fun PrecipitationDurationSummary(
    daytimePrecDur: PrecipitationDuration?,
    nighttimePrecDur: PrecipitationDuration?,
) {
    val locale = currentLocale()
    val (daytimePrecDurItems, nighttimePrecDurItems) = remember(daytimePrecDur, nighttimePrecDur) {
        val dayItems = mutableListOf<Pair<Int, Duration?>>()
        val nightItems = mutableListOf<Pair<Int, Duration?>>()

        if ((daytimePrecDur?.rain?.inWholeMinutes ?: 0) > 0 || (nighttimePrecDur?.rain?.inWholeMinutes ?: 0) > 0) {
            dayItems.add(Pair(R.string.precipitation_rain, daytimePrecDur?.rain))
            nightItems.add(Pair(R.string.precipitation_rain, nighttimePrecDur?.rain))
        }
        if ((daytimePrecDur?.snow?.inWholeMinutes ?: 0) > 0 || (nighttimePrecDur?.snow?.inWholeMinutes ?: 0) > 0) {
            dayItems.add(Pair(R.string.precipitation_snow, daytimePrecDur?.snow))
            nightItems.add(Pair(R.string.precipitation_snow, nighttimePrecDur?.snow))
        }
        if ((daytimePrecDur?.ice?.inWholeMinutes ?: 0) > 0 || (nighttimePrecDur?.ice?.inWholeMinutes ?: 0) > 0) {
            dayItems.add(Pair(R.string.precipitation_ice, daytimePrecDur?.ice))
            nightItems.add(Pair(R.string.precipitation_ice, nighttimePrecDur?.ice))
        }
        if ((daytimePrecDur?.thunderstorm?.inWholeMinutes ?: 0) > 0 ||
            (nighttimePrecDur?.thunderstorm?.inWholeMinutes ?: 0) > 0
        ) {
            dayItems.add(Pair(R.string.precipitation_thunderstorm, daytimePrecDur?.thunderstorm))
            nightItems.add(Pair(R.string.precipitation_thunderstorm, nighttimePrecDur?.thunderstorm))
        }
        dayItems to nightItems
    }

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
            DaytimeLabel()
            val daytimeTotalContentDesc = daytimePrecDur?.total?.formatTimeCompose(
                locale = locale,
                smallestUnit = DurationUnit.MINUTES,
                unitWidth = UnitWidth.LONG
            )
            Text(
                text = buildAnnotatedString {
                    daytimePrecDur?.total?.let {
                        append(
                            UnitUtils.formatUnitsDifferentFontSize(
                                formattedMeasure = it.formatTimeCompose(locale),
                                fontSize = MaterialTheme.typography.headlineSmall.fontSize
                            )
                        )
                    } ?: run {
                        append(stringResource(R.string.null_data_text))
                    }
                },
                style = MaterialTheme.typography.displaySmall,
                modifier = Modifier
                    .clearAndSetSemantics {
                        daytimeTotalContentDesc?.let { contentDescription = it }
                    }
            )
            daytimePrecDurItems.forEach {
                DailyPrecipitationDurationDetail(it)
            }
        }
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .semantics { isTraversalGroup = true }
        ) {
            NighttimeLabelWithInfo()
            val nighttimeTotalContentDesc = nighttimePrecDur?.total?.formatTimeCompose(
                locale = locale,
                smallestUnit = DurationUnit.MINUTES,
                unitWidth = UnitWidth.LONG
            )
            Text(
                text = buildAnnotatedString {
                    nighttimePrecDur?.total?.let {
                        append(
                            UnitUtils.formatUnitsDifferentFontSize(
                                formattedMeasure = it.formatTimeCompose(locale),
                                fontSize = MaterialTheme.typography.headlineSmall.fontSize
                            )
                        )
                    } ?: run {
                        append(stringResource(R.string.null_data_text))
                    }
                },
                style = MaterialTheme.typography.displaySmall,
                modifier = Modifier
                    .clearAndSetSemantics {
                        nighttimeTotalContentDesc?.let { contentDescription = it }
                    }
            )
            nighttimePrecDurItems.forEach {
                DailyPrecipitationDurationDetail(it)
            }
        }
    }
}

@Composable
fun DailyPrecipitationDurationDetail(
    item: Pair<Int, Duration?>,
    modifier: Modifier = Modifier,
) {
    val locale = currentLocale()
    val contentDesc = item.second?.let { dur ->
        stringResource(item.first) +
            stringResource(R.string.colon_separator) +
            dur.formatTimeCompose(
                locale = locale,
                smallestUnit = DurationUnit.MINUTES,
                unitWidth = UnitWidth.LONG
            )
    }
    DetailsItem(
        headlineText = stringResource(item.first),
        supportingText = item.second?.let { dur -> dur.formatTimeCompose(locale) },
        modifier = modifier
            .padding(top = dimensionResource(R.dimen.normal_margin))
            .semantics(mergeDescendants = true) {}
            .clearAndSetSemantics {
                contentDesc?.let { contentDescription = it }
            }
    )
}
