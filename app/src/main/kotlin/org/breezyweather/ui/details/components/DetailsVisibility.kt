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
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.dimensionResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import breezyweather.domain.location.model.Location
import breezyweather.domain.weather.model.Daily
import breezyweather.domain.weather.model.Hourly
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
import org.breezyweather.common.extensions.formatValue
import org.breezyweather.common.extensions.formatValueCompose
import org.breezyweather.common.extensions.is12Hour
import org.breezyweather.common.extensions.getFormattedTime
import org.breezyweather.common.extensions.getVisibilityDescription
import org.breezyweather.common.extensions.roundUpToNearestMultiplier
import org.breezyweather.common.extensions.toDate
import org.breezyweather.common.extensions.visibilityScaleThresholds
import org.breezyweather.common.options.appearance.DetailScreen
import org.breezyweather.common.utils.UnitUtils
import org.breezyweather.domain.settings.SettingsManager
import org.breezyweather.domain.weather.model.getFullLabel
import org.breezyweather.domain.weather.model.getRangeContentDescriptionSummary
import org.breezyweather.domain.weather.model.getRangeDescriptionSummary
import org.breezyweather.domain.weather.model.getRangeSummary
import org.breezyweather.ui.common.charts.compose.BreezyLineChart
import org.breezyweather.ui.common.charts.compose.TimeTopAxisItemPlacer
import org.breezyweather.ui.common.widgets.Material3ExpressiveCardListItem
import org.breezyweather.ui.theme.originos.originBottomGestureEdgeFade
import org.breezyweather.unit.distance.Distance
import org.breezyweather.unit.distance.Distance.Companion.meters
import org.breezyweather.unit.distance.toDistance
import org.breezyweather.unit.formatting.UnitWidth
import org.breezyweather.unit.formatting.format
import java.util.Date
import kotlin.math.max

@Composable
fun DetailsVisibility(
    location: Location,
    hourlyList: ImmutableList<Hourly>,
    daily: Daily,
    defaultValue: Pair<Date, Distance>?,
    modifier: Modifier = Modifier,
    bottomContentPadding: Dp = 0.dp,
) {
    val mappedValues = remember(hourlyList) {
        buildMap(hourlyList.size) {
            hourlyList.forEach { hourly ->
                val visibility = hourly.visibility ?: return@forEach
                put(hourly.date.time, visibility)
            }
        }.toImmutableMap()
    }
    var activeItem: Pair<Date, Distance>? by remember { mutableStateOf(null) }
    val currentMappedValues by rememberUpdatedState(mappedValues)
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
                activeItem = null
            }
        }
    }
    val context = LocalContext.current
    val distanceUnit = remember(context) {
        SettingsManager.getInstance(context).getDistanceUnit(context)
    }
    val modelProducer = remember { CartesianChartModelProducer() }
    val chartAnimTracker = rememberChartAnimationTracker()
    LaunchedEffect(mappedValues, distanceUnit) {
        if (mappedValues.size >= DetailScreen.CHART_MIN_COUNT) {
            modelProducer.runTransaction {
                lineModel {
                    series(
                        x = mappedValues.keys,
                        y = mappedValues.values.map { it.toDouble(distanceUnit) }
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
        item(key = "vis_header", contentType = "header") {
            VisibilityHeader(location, daily, activeItem, defaultValue)
        }
        item(key = "vis_header_spacer", contentType = "spacer") {
            Spacer(modifier = Modifier.height(dimensionResource(R.dimen.normal_margin)))
        }
        if (mappedValues.size >= DetailScreen.CHART_MIN_COUNT) {
            item(key = "vis_chart", contentType = "chart") {
                VisibilityChart(
                    location = location,
                    modelProducer = modelProducer,
                    mappedValues = mappedValues,
                    daily = daily,
                    markerVisibilityListener = markerVisibilityListener,
                    animateIn = consumeChartAnimateIn(chartAnimTracker)
                )
            }
        } else {
            item(key = "vis_chart_unavailable", contentType = "unavailable_chart") {
                UnavailableChart(mappedValues.size)
            }
        }
        item(key = "vis_about_spacer", contentType = "spacer") {
            Spacer(modifier = Modifier.height(dimensionResource(R.dimen.normal_margin)))
        }
        // TODO: Daily summary
        item(key = "vis_about_header", contentType = "section_header") {
            DetailsSectionHeader(stringResource(R.string.visibility_about))
        }
        item(key = "vis_about_card", contentType = "card_text") {
            DetailsCardText(stringResource(R.string.visibility_about_description))
        }
        item(key = "vis_scale_spacer", contentType = "spacer") {
            Spacer(modifier = Modifier.height(dimensionResource(R.dimen.normal_margin)))
        }
        item(key = "vis_scale_header", contentType = "section_header") {
            DetailsSectionHeader(stringResource(R.string.visibility_scale))
        }
        item(key = "vis_scale", contentType = "scale") {
            VisibilityScale()
        }
        bottomDetailsInset()
    }
}

@Composable
fun VisibilityHeader(
    location: Location,
    daily: Daily,
    activeItem: Pair<Date, Distance>?,
    defaultValue: Pair<Date, Distance>?,
) {
    val locale = currentLocale()
    val is12Hour = is12Hour()

    if (activeItem != null) {
        VisibilityItem(
            header = {
                TextFixedHeight(
                    text = activeItem.first.getFormattedTime(location, locale, is12Hour),
                    style = MaterialTheme.typography.labelMedium
                )
            },
            visibility = activeItem.second
        )
    } else if (daily.visibility?.min != null && daily.visibility!!.max != null) {
        VisibilitySummary(location, daily)
    } else {
        VisibilityItem(
            header = {
                TextFixedHeight(
                    text = defaultValue?.first?.getFormattedTime(location, locale, is12Hour) ?: "",
                    style = MaterialTheme.typography.labelMedium
                )
            },
            visibility = defaultValue?.second
        )
    }
}

@Composable
private fun VisibilityItem(
    header: @Composable () -> Unit,
    visibility: Distance?,
) {
    val locale = currentLocale()
    val context = LocalContext.current
    val distanceUnit = remember(context) { SettingsManager.getInstance(context).getDistanceUnit(context) }

    // Pre-compute semantic string to avoid @Composable call in clearAndSetSemantics
    val visibilityContentDesc = visibility?.formatMeasureCompose(locale, distanceUnit, unitWidth = UnitWidth.LONG)

    Column(
        modifier = Modifier
            .fillMaxWidth()
    ) {
        header()
        TextFixedHeight(
            text = visibility?.let { vis ->
                UnitUtils.formatUnitsDifferentFontSize(
                    formattedMeasure = vis.formatMeasureCompose(locale, distanceUnit),
                    fontSize = MaterialTheme.typography.headlineSmall.fontSize
                )
            } ?: buildAnnotatedString {},
            style = MaterialTheme.typography.displaySmall,
            modifier = Modifier
                .clearAndSetSemantics {
                    visibilityContentDesc?.let { contentDescription = it }
                }
        )
        TextFixedHeight(
            text = visibility?.getVisibilityDescription(context) ?: "",
            style = MaterialTheme.typography.labelMedium
        )
    }
}

@Composable
private fun VisibilitySummary(
    location: Location,
    daily: Daily,
) {
    val locale = currentLocale()
    val context = LocalContext.current

    Column(
        modifier = Modifier
            .fillMaxWidth()
    ) {
        TextFixedHeight(
            text = daily.getFullLabel(location, context),
            style = MaterialTheme.typography.labelMedium
        )
        TextFixedHeight(
            text = buildAnnotatedString {
                daily.visibility?.getRangeSummary(context)?.let {
                    append(
                        UnitUtils.formatUnitsDifferentFontSize(
                            formattedMeasure = it,
                            fontSize = MaterialTheme.typography.headlineSmall.fontSize
                        )
                    )
                }
            },
            style = MaterialTheme.typography.displaySmall,
            modifier = Modifier
                .clearAndSetSemantics {
                    daily.visibility?.getRangeContentDescriptionSummary(context)?.let {
                        contentDescription = it
                    }
                }
        )
        TextFixedHeight(
            text = daily.visibility?.getRangeDescriptionSummary(context) ?: "",
            style = MaterialTheme.typography.labelMedium
        )
    }
}

@Composable
private fun VisibilityChart(
    location: Location,
    modelProducer: CartesianChartModelProducer,
    mappedValues: ImmutableMap<Long, Distance>,
    daily: Daily,
    markerVisibilityListener: CartesianMarkerVisibilityListener,
    animateIn: Boolean,
) {
    val context = LocalContext.current
    val locale = currentLocale()

    val distanceUnit = remember(context) { SettingsManager.getInstance(context).getDistanceUnit(context) }
    val maxY = remember(mappedValues, distanceUnit) {
        max(
            // This value makes it, once rounded, a minimum of 75000 ft
            22850.0, // TODO: Make this a const
            mappedValues.values.maxOf { it.inMeters }
        ).meters.toDouble(distanceUnit)
    }
    val step = remember(maxY, distanceUnit) {
        distanceUnit.chartStep(maxY)
    }
    val maxYRounded = remember(maxY, step) {
        maxY.roundUpToNearestMultiplier(step)
    }

    val endAxisValueFormatter = remember(context, locale, distanceUnit) {
        CartesianValueFormatter { _, value, _ ->
            value.toDistance(distanceUnit).formatMeasure(context)
        }
    }
    val topAxisValueFormatter = remember(mappedValues, context, locale) {
        CartesianValueFormatter { _, value, _ ->
            mappedValues.getOrElse(value.toLong()) { null }?.formatValue(context) ?: "-"
        }
    }

    BreezyLineChart(
        location = location,
        modelProducer = modelProducer,
        theDay = daily.date,
        maxY = maxYRounded,
        topAxisItemPlacer = remember(mappedValues) {
            TimeTopAxisItemPlacer(mappedValues.keys.toImmutableList())
        },
        endAxisValueFormatter = endAxisValueFormatter,
        colors = remember(distanceUnit) {
            persistentListOf(
                persistentMapOf(
                    20000.meters.toDouble(distanceUnit).toFloat() to Color(119, 141, 120),
                    15000.meters.toDouble(distanceUnit).toFloat() to Color(91, 167, 99),
                    9000.meters.toDouble(distanceUnit).toFloat() to Color(90, 169, 90),
                    8000.meters.toDouble(distanceUnit).toFloat() to Color(98, 122, 160),
                    6000.meters.toDouble(distanceUnit).toFloat() to Color(98, 122, 160),
                    5000.meters.toDouble(distanceUnit).toFloat() to Color(167, 91, 91),
                    2200.meters.toDouble(distanceUnit).toFloat() to Color(167, 91, 91),
                    1600.meters.toDouble(distanceUnit).toFloat() to Color(162, 97, 160),
                    0.meters.toDouble(distanceUnit).toFloat() to Color(166, 93, 165)
                )
            )
        },
        topAxisValueFormatter = topAxisValueFormatter,
        endAxisItemPlacer = remember(step) { VerticalAxis.ItemPlacer.step({ step }) },
        markerVisibilityListener = markerVisibilityListener,
        animateIn = animateIn
    )
}

@Immutable
private data class VisibilityScaleRow(
    val description: String,
    val rangeText: String,
)

// TODO: Accessibility
@Composable
fun VisibilityScale(
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val locale = currentLocale()
    val settings = remember(context) { SettingsManager.getInstance(context) }
    val distanceUnit = remember(context, settings) { settings.getDistanceUnit(context) }
    val unitDisplayName = remember(context, locale, distanceUnit, settings) {
        distanceUnit.getDisplayName(
            context,
            locale,
            useMeasureFormat = settings.useMeasureFormat
        )
    }
    val scaleRows = remember(context, locale, distanceUnit) {
        visibilityScaleThresholds.mapIndexed { index, startingValue ->
            val startingValueFormatted = startingValue.toDouble(distanceUnit)
                .format(decimals = distanceUnit.decimals.short, locale = locale)
            val endingValueFormatted = visibilityScaleThresholds.getOrElse(index + 1) { null }
                ?.let {
                    " – ${
                        it.toDouble(distanceUnit).minus(if (distanceUnit.decimals.short == 0) 1.0 else 0.1)
                            .format(decimals = distanceUnit.decimals.short, locale = locale)
                    }"
                }
                ?: "+"
            VisibilityScaleRow(
                description = startingValue.toDouble(distanceUnit).plus(0.1).toDistance(distanceUnit)
                    .getVisibilityDescription(context)!!,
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
                    stringResource(R.string.wind_strength_scale_description),
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.weight(1.5f)
                )
                Text(
                    unitDisplayName,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.End,
                    modifier = Modifier.weight(1f)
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
                    Text(
                        text = row.description,
                        modifier = Modifier.weight(1.5f)
                    )
                    Text(
                        text = row.rangeText,
                        textAlign = TextAlign.End,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
    }
}
