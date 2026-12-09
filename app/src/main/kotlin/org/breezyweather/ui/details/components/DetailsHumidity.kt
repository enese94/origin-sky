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

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.dimensionResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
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
import org.breezyweather.common.extensions.formatPercent
import org.breezyweather.common.extensions.formatPercentCompose
import org.breezyweather.common.extensions.is12Hour
import org.breezyweather.common.extensions.getFormattedTime
import org.breezyweather.common.extensions.roundDownToNearestMultiplier
import org.breezyweather.common.extensions.roundUpToNearestMultiplier
import org.breezyweather.common.extensions.toDate
import org.breezyweather.common.options.appearance.DetailScreen
import org.breezyweather.domain.settings.SettingsManager
import org.breezyweather.domain.weather.model.getFullLabel
import org.breezyweather.domain.weather.model.getRangeContentDescriptionSummary
import org.breezyweather.domain.weather.model.getRangeSummary
import org.breezyweather.ui.common.charts.compose.BreezyLineChart
import org.breezyweather.ui.common.charts.compose.TimeTopAxisItemPlacer
import org.breezyweather.ui.theme.originos.originBottomGestureEdgeFade
import org.breezyweather.unit.formatting.UnitWidth
import org.breezyweather.unit.ratio.Ratio
import org.breezyweather.unit.ratio.Ratio.Companion.percent
import org.breezyweather.unit.temperature.Temperature
import org.breezyweather.unit.temperature.Temperature.Companion.celsius
import org.breezyweather.unit.temperature.TemperatureUnit
import org.breezyweather.unit.temperature.toTemperature
import java.util.Date

@Composable
fun DetailsHumidity(
    location: Location,
    hourlyList: ImmutableList<Hourly>,
    daily: Daily,
    defaultHumidityValue: Pair<Date, Ratio>?,
    defaultDewPointValue: Pair<Date, Temperature>?,
    modifier: Modifier = Modifier,
    bottomContentPadding: Dp = 0.dp,
) {
    val locale = currentLocale()
    val context = LocalContext.current
    val temperatureUnit = remember(context) {
        SettingsManager.getInstance(context).getTemperatureUnit(context)
    }
    val hundredPercentFormatted = remember(context, locale) {
        100.percent.formatPercent(context, UnitWidth.NARROW)
    }
    val mappedHumidityValues = remember(hourlyList) {
        buildMap(hourlyList.size) {
            hourlyList.forEach { hourly ->
                val relativeHumidity = hourly.relativeHumidity ?: return@forEach
                put(hourly.date.time, relativeHumidity)
            }
        }.toImmutableMap()
    }
    var activeHumidityItem: Pair<Date, Ratio>? by remember { mutableStateOf(null) }
    val currentMappedHumidityValues by rememberUpdatedState(mappedHumidityValues)
    val humidityMarkerVisibilityListener = remember {
        object : CartesianMarkerVisibilityListener {
            override fun onShown(marker: CartesianMarker, targets: List<CartesianMarker.Target>) {
                activeHumidityItem = targets.firstOrNull()?.let { target ->
                    currentMappedHumidityValues.getOrElse(target.x.toLong()) { null }?.let {
                        Pair(target.x.toLong().toDate(), it)
                    }
                }
            }

            override fun onUpdated(marker: CartesianMarker, targets: List<CartesianMarker.Target>) {
                onShown(marker, targets)
            }

            override fun onHidden(marker: CartesianMarker) {
                activeHumidityItem = null
            }
        }
    }

    val mappedDewPointValues = remember(hourlyList) {
        buildMap(hourlyList.size) {
            hourlyList.forEach { hourly ->
                val dewPoint = hourly.dewPoint ?: return@forEach
                put(hourly.date.time, dewPoint)
            }
        }.toImmutableMap()
    }
    var activeDewPointItem: Pair<Date, Temperature>? by remember { mutableStateOf(null) }
    val currentMappedDewPointValues by rememberUpdatedState(mappedDewPointValues)
    val dewPointMarkerVisibilityListener = remember {
        object : CartesianMarkerVisibilityListener {
            override fun onShown(marker: CartesianMarker, targets: List<CartesianMarker.Target>) {
                activeDewPointItem = targets.firstOrNull()?.let { target ->
                    currentMappedDewPointValues.getOrElse(target.x.toLong()) { null }?.let {
                        Pair(target.x.toLong().toDate(), it)
                    }
                }
            }

            override fun onUpdated(marker: CartesianMarker, targets: List<CartesianMarker.Target>) {
                onShown(marker, targets)
            }

            override fun onHidden(marker: CartesianMarker) {
                activeDewPointItem = null
            }
        }
    }
    val humidityModelProducer = remember { CartesianChartModelProducer() }
    val humidityChartAnimTracker = rememberChartAnimationTracker()
    LaunchedEffect(mappedHumidityValues) {
        if (mappedHumidityValues.size >= DetailScreen.CHART_MIN_COUNT) {
            humidityModelProducer.runTransaction {
                lineModel {
                    series(
                        x = mappedHumidityValues.keys,
                        y = mappedHumidityValues.values.map { it.inPercent }
                    )
                }
            }
        }
    }

    val dewPointModelProducer = remember { CartesianChartModelProducer() }
    val dewPointChartAnimTracker = rememberChartAnimationTracker()
    LaunchedEffect(mappedDewPointValues, temperatureUnit) {
        if (mappedDewPointValues.size >= DetailScreen.CHART_MIN_COUNT) {
            dewPointModelProducer.runTransaction {
                lineModel {
                    series(
                        x = mappedDewPointValues.keys,
                        y = mappedDewPointValues.values.map { it.toDouble(temperatureUnit) }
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
        item(key = "humidity_header", contentType = "header") {
            HumidityHeader(location, daily, activeHumidityItem, defaultHumidityValue)
        }
        item(key = "humidity_header_spacer", contentType = "spacer") {
            Spacer(modifier = Modifier.height(dimensionResource(R.dimen.normal_margin)))
        }
        if (mappedHumidityValues.size >= DetailScreen.CHART_MIN_COUNT) {
            item(key = "humidity_chart", contentType = "chart") {
                HumidityChart(
                    location = location,
                    modelProducer = humidityModelProducer,
                    mappedValues = mappedHumidityValues,
                    daily = daily,
                    markerVisibilityListener = humidityMarkerVisibilityListener,
                    animateIn = consumeChartAnimateIn(humidityChartAnimTracker)
                )
            }
        } else {
            item(key = "humidity_chart_unavailable", contentType = "unavailable_chart") {
                UnavailableChart(mappedHumidityValues.size)
            }
        }
        // TODO: Daily summary
        item(key = "humidity_about_spacer", contentType = "spacer") {
            Spacer(modifier = Modifier.height(dimensionResource(R.dimen.normal_margin)))
        }
        item(key = "humidity_about_header", contentType = "section_header") {
            DetailsSectionHeader(stringResource(R.string.humidity_about))
        }
        item(key = "humidity_about_card", contentType = "card_text") {
            DetailsCardText(stringResource(R.string.humidity_about_description))
        }
        item(key = "dew_point_divider", contentType = "divider") {
            DetailsSectionDivider()
        }
        item(key = "dew_point_title", contentType = "section_title") {
            Text(
                text = stringResource(R.string.dew_point),
                style = MaterialTheme.typography.headlineSmall
            )
        }
        item(key = "dew_point_title_spacer", contentType = "spacer") {
            Spacer(modifier = Modifier.height(dimensionResource(R.dimen.normal_margin)))
        }
        item(key = "dew_point_header", contentType = "header") {
            DewPointHeader(location, daily, activeDewPointItem, defaultDewPointValue, temperatureUnit)
        }
        item(key = "dew_point_header_spacer", contentType = "spacer") {
            Spacer(modifier = Modifier.height(dimensionResource(R.dimen.normal_margin)))
        }
        if (mappedDewPointValues.size >= DetailScreen.CHART_MIN_COUNT) {
            item(key = "dew_point_chart", contentType = "chart") {
                DewPointChart(
                    location = location,
                    modelProducer = dewPointModelProducer,
                    mappedValues = mappedDewPointValues,
                    daily = daily,
                    temperatureUnit = temperatureUnit,
                    markerVisibilityListener = dewPointMarkerVisibilityListener,
                    animateIn = consumeChartAnimateIn(dewPointChartAnimTracker)
                )
            }
        } else {
            item(key = "dew_point_chart_unavailable", contentType = "unavailable_chart") {
                UnavailableChart(mappedDewPointValues.size)
            }
        }
        item(key = "dew_point_about_spacer", contentType = "spacer") {
            Spacer(modifier = Modifier.height(dimensionResource(R.dimen.normal_margin)))
        }
        item(key = "dew_point_about_header", contentType = "section_header") {
            DetailsSectionHeader(stringResource(R.string.dew_point_about))
        }
        item(key = "dew_point_about_card", contentType = "card_text") {
            DetailsCardText(
                stringResource(
                    R.string.dew_point_about_description,
                    hundredPercentFormatted
                )
            )
        }
        bottomDetailsInset()
    }
}

@Composable
fun HumidityHeader(
    location: Location,
    daily: Daily,
    activeItem: Pair<Date, Ratio>?,
    defaultValue: Pair<Date, Ratio>?,
) {
    val locale = currentLocale()
    val is12Hour = is12Hour()

    if (activeItem != null) {
        HumidityItem(
            header = {
                TextFixedHeight(
                    text = activeItem.first.getFormattedTime(location, locale, is12Hour),
                    style = MaterialTheme.typography.labelMedium
                )
            },
            relativeHumidity = activeItem.second
        )
    } else if (daily.relativeHumidity?.min != null && daily.relativeHumidity!!.max != null) {
        HumiditySummary(location, daily)
    } else {
        HumidityItem(
            header = {
                TextFixedHeight(
                    text = defaultValue?.first?.getFormattedTime(location, locale, is12Hour) ?: "",
                    style = MaterialTheme.typography.labelMedium
                )
            },
            relativeHumidity = defaultValue?.second
        )
    }
}

@Composable
private fun HumiditySummary(
    location: Location,
    daily: Daily,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current

    Column(
        modifier = modifier.fillMaxWidth()
    ) {
        TextFixedHeight(
            text = daily.getFullLabel(location, context),
            style = MaterialTheme.typography.labelMedium
        )
        TextFixedHeight(
            text = daily.relativeHumidity?.getRangeSummary(context) ?: "",
            style = MaterialTheme.typography.displaySmall
        )
    }
}

@Composable
private fun HumidityItem(
    header: @Composable () -> Unit,
    relativeHumidity: Ratio?,
    modifier: Modifier = Modifier,
) {
    val locale = currentLocale()

    Column(
        modifier = modifier.fillMaxWidth()
    ) {
        header()
        TextFixedHeight(
            text = relativeHumidity?.formatPercentCompose(locale) ?: "",
            style = MaterialTheme.typography.displaySmall
        )
    }
}

@Composable
private fun HumidityChart(
    location: Location,
    modelProducer: CartesianChartModelProducer,
    mappedValues: ImmutableMap<Long, Ratio>,
    daily: Daily,
    markerVisibilityListener: CartesianMarkerVisibilityListener,
    animateIn: Boolean,
) {
    val locale = currentLocale()

    val maxY = 100.0
    val context = LocalContext.current

    val endAxisValueFormatter = remember(context, locale) {
        CartesianValueFormatter { _, value, _ -> value.percent.formatPercent(context) }
    }
    val topAxisValueFormatter = remember(mappedValues, context, locale) {
        CartesianValueFormatter { _, value, _ ->
            mappedValues.getOrElse(value.toLong()) { null }?.formatPercent(context, UnitWidth.NARROW) ?: "-"
        }
    }

    BreezyLineChart(
        location = location,
        modelProducer = modelProducer,
        theDay = daily.date,
        maxY = maxY,
        topAxisItemPlacer = remember(mappedValues) {
            TimeTopAxisItemPlacer(mappedValues.keys.toImmutableList())
        },
        endAxisValueFormatter = endAxisValueFormatter,
        colors = remember {
            persistentListOf(
                persistentMapOf(
                    100f to Color(56, 70, 114),
                    97f to Color(56, 98, 157),
                    93f to Color(56, 123, 173),
                    90f to Color(56, 132, 173),
                    87f to Color(56, 135, 173),
                    83f to Color(56, 148, 173),
                    80f to Color(56, 157, 173),
                    75f to Color(56, 160, 173),
                    70f to Color(56, 174, 173),
                    60f to Color(56, 173, 121),
                    50f to Color(105, 173, 56),
                    40f to Color(173, 146, 56),
                    30f to Color(173, 110, 56),
                    0f to Color(173, 85, 56)
                )
            )
        },
        topAxisValueFormatter = topAxisValueFormatter,
        endAxisItemPlacer = remember { VerticalAxis.ItemPlacer.step({ 20.0 }) }, // Every 20 %
        markerVisibilityListener = markerVisibilityListener,
        animateIn = animateIn
    )
}

@Composable
fun DewPointHeader(
    location: Location,
    daily: Daily,
    activeItem: Pair<Date, Temperature>?,
    defaultValue: Pair<Date, Temperature>?,
    temperatureUnit: TemperatureUnit,
) {
    val locale = currentLocale()
    val is12Hour = is12Hour()

    if (activeItem != null) {
        DewPointItem(
            header = {
                TextFixedHeight(
                    text = activeItem.first.getFormattedTime(location, locale, is12Hour),
                    style = MaterialTheme.typography.labelMedium
                )
            },
            dewPoint = activeItem.second,
            temperatureUnit = temperatureUnit
        )
    } else if (daily.dewPoint?.min != null && daily.dewPoint!!.max != null) {
        DewPointSummary(location, daily, temperatureUnit)
    } else {
        DewPointItem(
            header = {
                TextFixedHeight(
                    text = defaultValue?.first?.getFormattedTime(location, locale, is12Hour) ?: "",
                    style = MaterialTheme.typography.labelMedium
                )
            },
            dewPoint = defaultValue?.second,
            temperatureUnit = temperatureUnit
        )
    }
}

@Composable
private fun DewPointSummary(
    location: Location,
    daily: Daily,
    temperatureUnit: TemperatureUnit,
    modifier: Modifier = Modifier,
) {
    val locale = currentLocale()
    val context = LocalContext.current
    // Pre-compute content description to avoid @Composable calls in clearAndSetSemantics
    val dewPointContentDescription = daily.dewPoint?.getRangeContentDescriptionSummary(context, temperatureUnit)
    val fullLabel = daily.getFullLabel(location, context)
    val rangeSummary = daily.dewPoint?.getRangeSummary(context, temperatureUnit) ?: ""

    Column(
        modifier = modifier.fillMaxWidth()
    ) {
        TextFixedHeight(
            text = fullLabel,
            style = MaterialTheme.typography.labelMedium
        )
        TextFixedHeight(
            text = rangeSummary,
            style = MaterialTheme.typography.displaySmall,
            modifier = Modifier
                .clearAndSetSemantics {
                    dewPointContentDescription?.let {
                        contentDescription = it
                    }
                }
        )
    }
}

@Composable
private fun DewPointItem(
    header: @Composable () -> Unit,
    dewPoint: Temperature?,
    temperatureUnit: TemperatureUnit,
    modifier: Modifier = Modifier,
) {
    val locale = currentLocale()
    val context = LocalContext.current
    // Pre-compute content description and text to avoid @Composable calls in clearAndSetSemantics
    val dewPointContentDescription = dewPoint?.formatMeasure(context, temperatureUnit, unitWidth = UnitWidth.LONG)
    val dewPointText = dewPoint?.formatMeasureCompose(locale, temperatureUnit, unitWidth = UnitWidth.NARROW) ?: ""

    Column(
        modifier = modifier.fillMaxWidth()
    ) {
        header()
        TextFixedHeight(
            text = dewPointText,
            style = MaterialTheme.typography.displaySmall,
            modifier = Modifier
                .clearAndSetSemantics {
                    dewPointContentDescription?.let {
                        contentDescription = it
                    }
                }
        )
    }
}

@Composable
private fun DewPointChart(
    location: Location,
    modelProducer: CartesianChartModelProducer,
    mappedValues: ImmutableMap<Long, Temperature>,
    daily: Daily,
    temperatureUnit: TemperatureUnit,
    markerVisibilityListener: CartesianMarkerVisibilityListener,
    animateIn: Boolean,
) {
    val locale = currentLocale()

    val step = temperatureUnit.chartStep
    val maxY = remember(mappedValues, temperatureUnit) {
        mappedValues.values.max().toDouble(temperatureUnit).roundUpToNearestMultiplier(step)
    }
    val minY = remember(mappedValues, temperatureUnit) {
        mappedValues.values.min().toDouble(temperatureUnit).roundDownToNearestMultiplier(step)
    }

    val context = LocalContext.current

    val endAxisValueFormatter = remember(context, locale, temperatureUnit) {
        CartesianValueFormatter { _, value, _ ->
            value.toTemperature(temperatureUnit)
                .formatMeasure(context, temperatureUnit, valueWidth = UnitWidth.NARROW, unitWidth = UnitWidth.NARROW)
        }
    }
    val topAxisValueFormatter = remember(mappedValues, context, locale, temperatureUnit) {
        CartesianValueFormatter { _, value, _ ->
            mappedValues.getOrElse(value.toLong()) { null }?.formatMeasure(
                context,
                temperatureUnit,
                valueWidth = UnitWidth.NARROW,
                unitWidth = UnitWidth.NARROW
            ) ?: "-"
        }
    }

    BreezyLineChart(
        location = location,
        modelProducer = modelProducer,
        theDay = daily.date,
        maxY = maxY,
        topAxisItemPlacer = remember(mappedValues) {
            TimeTopAxisItemPlacer(mappedValues.keys.toImmutableList())
        },
        endAxisValueFormatter = endAxisValueFormatter,
        colors = remember(temperatureUnit) {
            persistentListOf(
                persistentMapOf(
                    // TODO: Duplicate of temperature colors
                    47.celsius.toDouble(temperatureUnit).toFloat() to Color(71, 14, 0),
                    30.celsius.toDouble(temperatureUnit).toFloat() to Color(232, 83, 25),
                    21.celsius.toDouble(temperatureUnit).toFloat() to Color(243, 183, 4),
                    10.celsius.toDouble(temperatureUnit).toFloat() to Color(128, 147, 24),
                    1.celsius.toDouble(temperatureUnit).toFloat() to Color(68, 125, 99),
                    0.celsius.toDouble(temperatureUnit).toFloat() to Color(93, 133, 198),
                    -4.celsius.toDouble(temperatureUnit).toFloat() to Color(100, 166, 189),
                    -8.celsius.toDouble(temperatureUnit).toFloat() to Color(106, 191, 181),
                    -15.celsius.toDouble(temperatureUnit).toFloat() to Color(157, 219, 217),
                    -25.celsius.toDouble(temperatureUnit).toFloat() to Color(143, 89, 169),
                    -40.celsius.toDouble(temperatureUnit).toFloat() to Color(162, 70, 145),
                    -55.celsius.toDouble(temperatureUnit).toFloat() to Color(202, 172, 195),
                    -70.celsius.toDouble(temperatureUnit).toFloat() to Color(115, 70, 105)
                )
            )
        },
        topAxisValueFormatter = topAxisValueFormatter,
        minY = minY,
        endAxisItemPlacer = remember(step) { VerticalAxis.ItemPlacer.step({ step }) },
        markerVisibilityListener = markerVisibilityListener,
        animateIn = animateIn
    )
}
