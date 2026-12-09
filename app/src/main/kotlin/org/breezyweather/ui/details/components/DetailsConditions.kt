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

import android.content.res.Configuration
import android.view.View
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.draw.clip
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.HelpOutline
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.ButtonGroupDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.PlainTooltip
import androidx.compose.material3.Text
import androidx.compose.material3.ToggleButton
import androidx.compose.material3.ToggleButtonDefaults
import androidx.compose.material3.TooltipAnchorPosition
import androidx.compose.material3.TooltipBox
import androidx.compose.material3.TooltipDefaults
import androidx.compose.material3.rememberTooltipState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.dimensionResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.isTraversalGroup
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import breezyweather.domain.location.model.Location
import breezyweather.domain.weather.model.Daily
import breezyweather.domain.weather.model.Hourly
import breezyweather.domain.weather.model.Normals
import breezyweather.domain.weather.reference.WeatherCode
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
import kotlinx.coroutines.launch
import org.breezyweather.R
import org.breezyweather.common.extensions.currentLocale
import org.breezyweather.common.extensions.formatMeasure
import org.breezyweather.common.extensions.formatMeasureCompose
import org.breezyweather.common.extensions.formatTimeCompose
import org.breezyweather.common.extensions.getCalendarMonth
import org.breezyweather.common.extensions.getFormattedTime
import org.breezyweather.common.extensions.is12Hour
import org.breezyweather.common.extensions.roundDownToNearestMultiplier
import org.breezyweather.common.extensions.roundUpToNearestMultiplier
import org.breezyweather.common.extensions.toBitmap
import org.breezyweather.common.extensions.toDate
import org.breezyweather.common.options.appearance.DetailScreen
import org.breezyweather.domain.settings.SettingsManager
import org.breezyweather.ui.common.charts.compose.BreezyLineChart
import org.breezyweather.ui.common.charts.compose.IconCartesianMarker
import org.breezyweather.ui.common.widgets.AnimatableIconView
import org.breezyweather.ui.theme.originos.LocalIsOriginAtmosphericSurface
import org.breezyweather.ui.theme.originos.originBottomGestureEdgeFade
import org.breezyweather.ui.theme.resource.ResourceHelper
import org.breezyweather.ui.theme.resource.ResourcesProviderFactory
import org.breezyweather.unit.formatting.UnitWidth
import org.breezyweather.unit.ratio.Ratio
import org.breezyweather.unit.temperature.Temperature
import org.breezyweather.unit.temperature.Temperature.Companion.celsius
import org.breezyweather.unit.temperature.Temperature.Companion.deciCelsius
import org.breezyweather.unit.temperature.TemperatureUnit
import org.breezyweather.unit.temperature.toTemperature
import java.util.Date
import java.util.Locale
import kotlin.math.max
import kotlin.math.min

private val ConditionsPillShape = RoundedCornerShape(999.dp)

@Composable
fun DetailsConditions(
    location: Location,
    hourlyList: ImmutableList<Hourly>,
    daily: Daily,
    normals: Normals?,
    selectedChart: DetailScreen,
    setShowRealTemp: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    bottomContentPadding: Dp = 0.dp,
) {
    val context = LocalContext.current
    val locale = currentLocale()
    val is12Hour = is12Hour()
    val temperatureUnit = remember(context) {
        SettingsManager.getInstance(context).getTemperatureUnit(context)
    }
    val mappedValues = remember(hourlyList, selectedChart) {
        buildMap(hourlyList.size) {
            hourlyList.forEach { hourly ->
                val isValid = hourly.temperature?.temperature != null &&
                    if (selectedChart != DetailScreen.TAG_FEELS_LIKE) {
                        true
                    } else {
                        hourly.temperature?.feelsLikeTemperature != null
                    }
                if (isValid) {
                    put(hourly.date.time, hourly)
                }
            }
        }.toImmutableMap()
    }
    var activeItem: Pair<Date, Hourly>? by remember { mutableStateOf(null) }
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

    val tooltipState = rememberTooltipState(isPersistent = true)
    val coroutineScope = rememberCoroutineScope()
    val showRealTemp = selectedChart != DetailScreen.TAG_FEELS_LIKE

    val tempModelProducer = remember { CartesianChartModelProducer() }
    val tempChartAnimTracker = rememberChartAnimationTracker()
    LaunchedEffect(mappedValues, showRealTemp, temperatureUnit) {
        if (mappedValues.size >= DetailScreen.CHART_MIN_COUNT) {
            tempModelProducer.runTransaction {
                lineModel {
                    series(
                        x = mappedValues.keys,
                        y = mappedValues.values.map {
                            if (showRealTemp) {
                                it.temperature!!.temperature!!
                            } else {
                                it.temperature!!.feelsLikeTemperature!!
                            }.toDouble(temperatureUnit)
                        }
                    )
                    if (!showRealTemp) {
                        series(
                            x = mappedValues.keys,
                            y = mappedValues.values.map {
                                it.temperature!!.temperature!!.toDouble(temperatureUnit)
                            }
                        )
                    }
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

    val daytimeLabel = stringResource(R.string.daytime)
    val nighttimeLabel = stringResource(R.string.nighttime)
    val colonSeparator = stringResource(R.string.colon_separator)
    val hasDailySummary = (daily.day?.weatherSummary != null && daily.day!!.weatherText != daily.day!!.weatherSummary) ||
        (daily.night?.weatherSummary != null && daily.night!!.weatherText != daily.night!!.weatherSummary)
    val dailySummaryText = remember(hasDailySummary, daily.day?.weatherSummary, daily.night?.weatherSummary, daytimeLabel, nighttimeLabel, colonSeparator) {
        if (!hasDailySummary) {
            ""
        } else {
            buildString {
                if (daily.day?.weatherSummary == daily.night?.weatherSummary) {
                    append(daily.day!!.weatherSummary!!)
                } else {
                    daily.day?.weatherSummary?.let {
                        append(daytimeLabel)
                        append(colonSeparator)
                        append(it)
                    }
                    daily.night?.weatherSummary?.let {
                        if (it.isNotEmpty()) append("\n")
                        append(nighttimeLabel)
                        append(colonSeparator)
                        append(it)
                    }
                }
            }
        }
    }

    val heatingPrefix = stringResource(R.string.temperature_degree_day_heating) + colonSeparator
    val coolingPrefix = stringResource(R.string.temperature_degree_day_cooling) + colonSeparator
    val heatingSupportingText = remember(daily.degreeDay?.heating, temperatureUnit, context) {
        daily.degreeDay?.heating?.takeIf { it.value > 0 }
            ?.toDoubleDeviation(temperatureUnit)
            ?.toTemperature(temperatureUnit)
            ?.formatMeasure(context, temperatureUnit)
    }
    val heatingContentDesc = remember(daily.degreeDay?.heating, temperatureUnit, heatingPrefix, context) {
        daily.degreeDay?.heating?.takeIf { it.value > 0 }?.let {
            heatingPrefix +
                it.toDoubleDeviation(temperatureUnit)
                    .toTemperature(temperatureUnit)
                    .formatMeasure(context, temperatureUnit, unitWidth = UnitWidth.LONG)
        }
    }
    val coolingSupportingText = remember(daily.degreeDay?.cooling, temperatureUnit, context) {
        daily.degreeDay?.cooling?.takeIf { it.value > 0 }
            ?.toDoubleDeviation(temperatureUnit)
            ?.toTemperature(temperatureUnit)
            ?.formatMeasure(context, temperatureUnit)
    }
    val coolingContentDesc = remember(daily.degreeDay?.cooling, temperatureUnit, coolingPrefix, context) {
        daily.degreeDay?.cooling?.takeIf { it.value > 0 }?.let {
            coolingPrefix +
                it.toDoubleDeviation(temperatureUnit)
                    .toTemperature(temperatureUnit)
                    .formatMeasure(context, temperatureUnit, unitWidth = UnitWidth.LONG)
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
        item(key = "temp_header", contentType = "header") {
            TemperatureHeader(
                location,
                daily,
                activeItem,
                selectedChart != DetailScreen.TAG_FEELS_LIKE,
                normals,
                temperatureUnit
            )
        }
        item(key = "temp_header_spacer", contentType = "spacer") {
            Spacer(modifier = Modifier.height(dimensionResource(R.dimen.normal_margin)))
        }
        if (mappedValues.size >= DetailScreen.CHART_MIN_COUNT) {
            item(key = "temp_chart", contentType = "chart") {
                TemperatureChart(
                    location = location,
                    modelProducer = tempModelProducer,
                    mappedValues = mappedValues,
                    showRealTemp = showRealTemp,
                    normals = normals,
                    daily = daily,
                    temperatureUnit = temperatureUnit,
                    markerVisibilityListener = markerVisibilityListener,
                    animateIn = consumeChartAnimateIn(tempChartAnimTracker)
                )
            }
        } else {
            item(key = "temp_chart_unavailable", contentType = "unavailable_chart") {
                UnavailableChart(mappedValues.size)
            }
        }
        item(key = "temp_switcher", contentType = "switcher") {
            TemperatureSwitcher(setShowRealTemp, selectedChart != DetailScreen.TAG_FEELS_LIKE)
        }
        item(key = "temp_details_caption", contentType = "caption") {
            Text(
                text = stringResource(
                    if (selectedChart != DetailScreen.TAG_FEELS_LIKE) {
                        R.string.temperature_real_details
                    } else {
                        R.string.temperature_feels_like_details
                    }
                ),
                style = MaterialTheme.typography.bodySmall
            )
        }
        // TODO: Short explanation
        if (hasDailySummary) {
            item(key = "summary_spacer", contentType = "spacer") {
                Spacer(modifier = Modifier.height(dimensionResource(R.dimen.small_margin)))
            }
            item(key = "summary_header", contentType = "section_header") {
                DetailsSectionHeader(stringResource(R.string.daily_summary))
            }
            item(key = "summary_card", contentType = "card_text") {
                DetailsCardText(dailySummaryText)
            }
        }
        // TODO: Make a better design for degree day
        if (daily.degreeDay?.isValid == true) {
            item(key = "degree_day_spacer", contentType = "spacer") {
                Spacer(modifier = Modifier.height(dimensionResource(R.dimen.small_margin)))
            }
            if (heatingSupportingText != null) {
                item(key = "degree_day_heating", contentType = "degree_day") {
                    TooltipBox(
                        positionProvider = TooltipDefaults.rememberTooltipPositionProvider(TooltipAnchorPosition.Above),
                        tooltip = {
                            PlainTooltip {
                                Text(stringResource(R.string.temperature_degree_day_heating_explanation))
                            }
                        },
                        state = tooltipState
                    ) {
                        DetailsItem(
                            headlineText = stringResource(R.string.temperature_degree_day_heating),
                            supportingText = heatingSupportingText,
                            icon = R.drawable.ic_mode_heat,
                            modifier = Modifier
                                .semantics(mergeDescendants = true) {}
                                .clearAndSetSemantics {
                                    contentDescription = heatingContentDesc ?: ""
                                }
                                .clickable {
                                    coroutineScope.launch {
                                        tooltipState.show()
                                    }
                                },
                            withHelp = true
                        )
                    }
                }
            } else if (coolingSupportingText != null) {
                item(key = "degree_day_cooling", contentType = "degree_day") {
                    TooltipBox(
                        positionProvider = TooltipDefaults.rememberTooltipPositionProvider(TooltipAnchorPosition.Above),
                        tooltip = {
                            PlainTooltip {
                                Text(stringResource(R.string.temperature_degree_day_cooling_explanation))
                            }
                        },
                        state = tooltipState
                    ) {
                        DetailsItem(
                            headlineText = stringResource(R.string.temperature_degree_day_cooling),
                            supportingText = coolingSupportingText,
                            icon = R.drawable.ic_mode_cool,
                            modifier = Modifier
                                .semantics(mergeDescendants = true) {}
                                .clearAndSetSemantics {
                                    contentDescription = coolingContentDesc ?: ""
                                }
                                .clickable {
                                    coroutineScope.launch {
                                        tooltipState.show()
                                    }
                                },
                            withHelp = true
                        )
                    }
                }
            }
        }
        if (daily.day?.precipitationProbability != null ||
            daily.night?.precipitationProbability != null ||
            mappedProbabilityValues.isNotEmpty()
        ) {
            item(key = "prec_prob_top_spacer", contentType = "spacer") {
                Spacer(modifier = Modifier.height(dimensionResource(R.dimen.small_margin)))
            }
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
        bottomDetailsInset()
    }
}

@Composable
fun TemperatureHeader(
    location: Location,
    daily: Daily,
    activeItem: Pair<Date, Hourly>?,
    showRealTemp: Boolean,
    normals: Normals?,
    temperatureUnit: TemperatureUnit,
) {
    val locale = currentLocale()
    val is12Hour = is12Hour()

    activeItem?.let {
        WeatherConditionItem(
            header = {
                TextFixedHeight(
                    text = it.first.getFormattedTime(location, locale, is12Hour),
                    style = MaterialTheme.typography.labelMedium
                )
            },
            showRealTemp = showRealTemp,
            temperature = it.second.temperature,
            weatherCode = it.second.weatherCode,
            weatherText = it.second.weatherText,
            isDaytime = it.second.isDaylight,
            animated = false, // Doesn't redraw otherwise
            normals = null,
            monthFormatted = "",
            keepSpaceForSubtext = normals?.daytimeTemperature != null || normals?.nighttimeTemperature != null,
            temperatureUnit = temperatureUnit
        )
    } ?: WeatherConditionSummary(
        daily,
        showRealTemp,
        normals,
        daily.date.getCalendarMonth(location).getDisplayName(locale),
        temperatureUnit
    )
}

@Composable
private fun TemperatureSwitcher(
    onRealTempSwitch: (Boolean) -> Unit,
    showRealTemp: Boolean,
) {
    val trackColor = Color(0x16FFFFFF)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(ConditionsPillShape)
            .background(trackColor)
            .padding(3.dp),
        horizontalArrangement = Arrangement.spacedBy(3.dp)
    ) {
        Box(
            modifier = Modifier
                .weight(1f)
                .clip(ConditionsPillShape)
                .background(if (showRealTemp) Color(0x2EFFFFFF) else Color.Transparent)
                .clickable { onRealTempSwitch(true) }
                .padding(vertical = 7.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = stringResource(R.string.temperature_real),
                style = MaterialTheme.typography.labelLarge.copy(
                    fontWeight = if (showRealTemp) FontWeight.Medium else FontWeight.Normal
                ),
                color = if (showRealTemp) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1
            )
        }
        Box(
            modifier = Modifier
                .weight(1f)
                .clip(ConditionsPillShape)
                .background(if (!showRealTemp) Color(0x2EFFFFFF) else Color.Transparent)
                .clickable { onRealTempSwitch(false) }
                .padding(vertical = 7.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = stringResource(R.string.temperature_feels_like),
                style = MaterialTheme.typography.labelLarge.copy(
                    fontWeight = if (!showRealTemp) FontWeight.Medium else FontWeight.Normal
                ),
                color = if (!showRealTemp) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun WeatherConditionSummary(
    daily: Daily,
    showRealTemp: Boolean,
    normals: Normals?,
    monthFormatted: String,
    temperatureUnit: TemperatureUnit,
) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(dimensionResource(R.dimen.normal_margin)),
        modifier = Modifier
            .fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .semantics { isTraversalGroup = true }
        ) {
            daily.day?.let { day ->
                WeatherConditionItem(
                    header = { DaytimeLabel() },
                    showRealTemp = showRealTemp,
                    temperature = day.temperature,
                    weatherCode = day.weatherCode,
                    weatherText = day.weatherText,
                    isDaytime = true,
                    animated = true,
                    normals = normals,
                    monthFormatted = monthFormatted,
                    keepSpaceForSubtext = normals?.daytimeTemperature != null || normals?.nighttimeTemperature != null,
                    temperatureUnit = temperatureUnit
                )
            }
        }
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .semantics { isTraversalGroup = true }
        ) {
            daily.night?.let { night ->
                WeatherConditionItem(
                    header = { NighttimeLabelWithInfo() },
                    showRealTemp = showRealTemp,
                    temperature = night.temperature,
                    weatherCode = night.weatherCode,
                    weatherText = night.weatherText,
                    isDaytime = false,
                    animated = true,
                    normals = normals,
                    monthFormatted = monthFormatted,
                    keepSpaceForSubtext = normals?.daytimeTemperature != null || normals?.nighttimeTemperature != null,
                    temperatureUnit = temperatureUnit
                )
            }
        }
    }
}

@Composable
private fun WeatherConditionItem(
    header: @Composable () -> Unit,
    showRealTemp: Boolean,
    temperature: breezyweather.domain.weather.model.Temperature?,
    weatherCode: WeatherCode?,
    weatherText: String?,
    isDaytime: Boolean,
    animated: Boolean,
    normals: Normals?,
    monthFormatted: String,
    keepSpaceForSubtext: Boolean,
    temperatureUnit: TemperatureUnit,
    modifier: Modifier = Modifier,
) {
    val locale = currentLocale()
    val isLandscape = LocalConfiguration.current.orientation == Configuration.ORIENTATION_LANDSCAPE
    // Note: LocalConfiguration.current.orientation is safe to use (not a resource call)

    // Pre-compute content descriptions to avoid composable calls in clearAndSetSemantics
    // Use non-composable formatMeasure with Context to avoid @Composable in remember
    val context = LocalContext.current
    val tempContentDesc = temperature?.temperature?.formatMeasure(context, temperatureUnit, unitWidth = UnitWidth.LONG)
    val feelsLikeContentDesc = temperature?.feelsLikeTemperature?.formatMeasure(context, temperatureUnit, unitWidth = UnitWidth.LONG)
    val realTempContentDesc = temperature?.temperature?.let {
        stringResource(R.string.temperature_real) +
            stringResource(R.string.colon_separator) +
            it.formatMeasure(context, temperatureUnit, unitWidth = UnitWidth.LONG)
    }

    Column(
        modifier = modifier.fillMaxWidth()
    ) {
        header()
        Row {
            Column {
                (if (showRealTemp) temperature?.temperature else temperature?.feelsLikeTemperature).let { temp ->
                    TextFixedHeight(
                        text = temp?.formatMeasureCompose(locale, temperatureUnit, unitWidth = UnitWidth.NARROW) ?: "",
                        style = MaterialTheme.typography.displaySmall,
                        modifier = Modifier
                            .clearAndSetSemantics {
                                contentDescription = if (showRealTemp) (tempContentDesc ?: "") else (feelsLikeContentDesc ?: "")
                            }
                    )
                }
                if (!showRealTemp) {
                    TextFixedHeight(
                        text = temperature?.temperature?.let {
                            stringResource(R.string.temperature_real) +
                                stringResource(R.string.colon_separator) +
                                it.formatMeasureCompose(locale, temperatureUnit)
                        } ?: "",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier
                            .clearAndSetSemantics {
                                contentDescription = realTempContentDesc ?: ""
                            }
                    )
                } else {
                    NormalsDepartureLabel(
                        temperature?.temperature,
                        normals,
                        monthFormatted,
                        isDaytime,
                        keepSpaceForSubtext,
                        temperatureUnit
                    )
                }
            }
            if (isLandscape) {
                Spacer(Modifier.width(dimensionResource(R.dimen.large_margin)))
                WeatherCondition(weatherCode, weatherText, isDaytime = isDaytime, animated = animated)
            }
        }
        if (!isLandscape) {
            Spacer(Modifier.height(dimensionResource(R.dimen.small_margin)))
            WeatherCondition(weatherCode, weatherText, isDaytime = isDaytime, animated = animated)
        }
    }
}

@Composable
fun NormalsDepartureLabel(
    halfDayTemperature: Temperature?,
    normals: Normals?,
    monthFormatted: String,
    isDaytime: Boolean,
    keepSpaceForSubtext: Boolean,
    temperatureUnit: TemperatureUnit,
    modifier: Modifier = Modifier,
) {
    val normal = if (isDaytime) normals?.daytimeTemperature else normals?.nighttimeTemperature
    val locale = currentLocale()

    if (halfDayTemperature != null && normal != null) {
        val tooltipState = rememberTooltipState(isPersistent = true)
        val coroutineScope = rememberCoroutineScope()
        val departure = remember(halfDayTemperature, normal) {
            halfDayTemperature.toDouble(temperatureUnit) - normal.toDouble(temperatureUnit)
        }

        TooltipBox(
            positionProvider = TooltipDefaults.rememberTooltipPositionProvider(TooltipAnchorPosition.Below),
            tooltip = {
                PlainTooltip {
                    Text(
                        stringResource(
                            if (isDaytime) {
                                R.string.temperature_normals_deviation_explanation_maximum
                            } else {
                                R.string.temperature_normals_deviation_explanation_minimum
                            },
                            monthFormatted
                        )
                    )
                }
            },
            state = tooltipState
        ) {
            Row(
                modifier = modifier
                    .clickable {
                        coroutineScope.launch {
                            tooltipState.show()
                        }
                    }
                    .height(
                        with(LocalDensity.current) {
                            MaterialTheme.typography.labelLarge.lineHeight.toDp()
                        }
                    ),
                horizontalArrangement = Arrangement.spacedBy(dimensionResource(R.dimen.small_margin)),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = stringResource(R.string.temperature_normals_deviation) +
                        stringResource(R.string.colon_separator) +
                        "" +
                        departure.toTemperature(temperatureUnit).formatMeasure(LocalContext.current, temperatureUnit, unitWidth = UnitWidth.NARROW, showSign = true),
                    style = MaterialTheme.typography.labelLarge,
                    maxLines = 1
                )
                Icon(
                    imageVector = Icons.AutoMirrored.Outlined.HelpOutline,
                    // TooltipBox already takes care of adding the info that there is a tooltip:
                    contentDescription = null,
                    modifier = Modifier
                        .fillMaxHeight()
                )
            }
        }
    } else if (keepSpaceForSubtext) {
        TextFixedHeight(text = "", style = MaterialTheme.typography.labelLarge)
    }
}

@Composable
fun WeatherCondition(
    weatherCode: WeatherCode?,
    weatherText: String?,
    isDaytime: Boolean,
    animated: Boolean,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current

    val tooltipState = rememberTooltipState(isPersistent = true)
    val coroutineScope = rememberCoroutineScope()

    Row(
        horizontalArrangement = Arrangement.spacedBy(dimensionResource(R.dimen.small_margin)),
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier.fillMaxWidth()
    ) {
        if (weatherCode != null) {
            val isOrigin = LocalIsOriginAtmosphericSurface.current
            val iconProviderKey = remember(context) { SettingsManager.getInstance(context).iconProvider }
            val provider = remember(iconProviderKey) { ResourcesProviderFactory.newInstance }
            if (animated && !isOrigin) {
                AndroidView(
                    factory = {
                        AnimatableIconView(context).apply {
                            importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_NO
                            setAnimatableIcon(
                                provider.getWeatherIcons(weatherCode, isDaytime),
                                provider.getWeatherAnimators(weatherCode, isDaytime)
                            )
                            setOnClickListener {
                                startAnimators()
                            }
                        }
                    },
                    modifier = Modifier
                        .size(dimensionResource(R.dimen.small_weather_icon_size))
                )
            } else {
                val iconSizePx = with(LocalDensity.current) {
                    dimensionResource(R.dimen.small_weather_icon_size).roundToPx()
                }
                val iconBitmap = remember(iconProviderKey, weatherCode, isDaytime, iconSizePx) {
                    DetailsChartIconCache.getWeatherIcon(provider, iconProviderKey, weatherCode, isDaytime, iconSizePx)
                }
                Image(
                    bitmap = iconBitmap,
                    contentDescription = null,
                    modifier = Modifier
                        .size(dimensionResource(R.dimen.small_weather_icon_size))
                )
            }
        }
        TooltipBox(
            positionProvider = TooltipDefaults.rememberTooltipPositionProvider(TooltipAnchorPosition.Above),
            tooltip = {
                PlainTooltip {
                    Text(weatherText ?: "")
                }
            },
            state = tooltipState
        ) {
            TextFixedHeight(
                text = weatherText ?: "",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface,
                fontWeight = FontWeight.Medium,
                maxLines = 2,
                modifier = Modifier
                    .clickable {
                        coroutineScope.launch {
                            tooltipState.show()
                        }
                    }
            )
        }
    }
}

@Composable
private fun TemperatureChart(
    location: Location,
    modelProducer: CartesianChartModelProducer,
    mappedValues: ImmutableMap<Long, Hourly>,
    showRealTemp: Boolean,
    normals: Normals?,
    daily: Daily,
    temperatureUnit: TemperatureUnit,
    markerVisibilityListener: CartesianMarkerVisibilityListener,
    animateIn: Boolean,
) {
    val locale = currentLocale()
    val normalShortLabel = stringResource(R.string.temperature_normal_short)
    val context = LocalContext.current
    val iconProviderKey = remember(context) { SettingsManager.getInstance(context).iconProvider }
    val provider = remember(iconProviderKey) { ResourcesProviderFactory.newInstance }
    val step = temperatureUnit.chartStep
    val minY = remember(mappedValues, showRealTemp, normals, temperatureUnit) {
        if (showRealTemp) {
            mappedValues.values.minOf { it.temperature!!.temperature!!.inDeciCelsius }
        } else {
            min(
                mappedValues.values.minOf { it.temperature!!.temperature!!.inDeciCelsius },
                mappedValues.values.minOf { it.temperature!!.feelsLikeTemperature!!.inDeciCelsius }
            )
        }.let {
            normals?.nighttimeTemperature?.let { normal ->
                if (normal.inDeciCelsius < it) normal.inDeciCelsius else it
            } ?: it
        }.deciCelsius.toDouble(temperatureUnit).roundDownToNearestMultiplier(step)
    }
    val maxY = remember(mappedValues, showRealTemp, normals, temperatureUnit) {
        if (showRealTemp) {
            mappedValues.values.maxOf { it.temperature!!.temperature!!.inDeciCelsius }
        } else {
            max(
                mappedValues.values.maxOf { it.temperature!!.temperature!!.inDeciCelsius },
                mappedValues.values.maxOf { it.temperature!!.feelsLikeTemperature!!.inDeciCelsius }
            )
        }.let {
            normals?.daytimeTemperature?.let { normal ->
                if (normal.inDeciCelsius > it) normal.inDeciCelsius else it
            } ?: it
        }.deciCelsius.toDouble(temperatureUnit).roundUpToNearestMultiplier(step)
    }

    val iconSizePx = with(LocalDensity.current) { IconCartesianMarker.DEFAULT_ICON_SIZE.roundToPx() }

    // Pre-compute formatter - use non-composable formatMeasure to avoid @Composable calls in remember blocks
    val endAxisValueFormatter = remember(context, locale, temperatureUnit) {
        CartesianValueFormatter { _, value, _ ->
            value.toTemperature(temperatureUnit)
                .format(context, temperatureUnit, valueWidth = UnitWidth.NARROW, unitWidth = UnitWidth.NARROW, locale = locale)
        }
    }

    val topIcons = remember(mappedValues, iconProviderKey, iconSizePx) {
        buildMap(mappedValues.size) {
            mappedValues.forEach { (x, hourly) ->
                val code = hourly.weatherCode ?: return@forEach
                put(
                    x,
                    DetailsChartIconCache.getWeatherIcon(provider, iconProviderKey, code, hourly.isDaylight, iconSizePx)
                )
            }
        }
    }

    val trendHorizontalLines = remember(normals, temperatureUnit, normalShortLabel) {
        buildMap {
            normals?.let {
                it.daytimeTemperature?.let { normal ->
                    put(normal.toDouble(temperatureUnit), normalShortLabel)
                }
                it.nighttimeTemperature?.let { normal ->
                    put(normal.toDouble(temperatureUnit), normalShortLabel)
                }
            }
        }.toImmutableMap()
    }

    BreezyLineChart(
        location = location,
        modelProducer = modelProducer,
        theDay = daily.date,
        maxY = maxY,
        topIconValues = remember(mappedValues) { mappedValues.keys.toImmutableList() },
        topIconProvider = remember(topIcons) { { x: Long -> topIcons[x] } },
        endAxisValueFormatter = endAxisValueFormatter,
        colors = remember(temperatureUnit) {
            persistentListOf(
                persistentMapOf(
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
                ),
                persistentMapOf(
                    50f to Color(128, 128, 128, 160),
                    0f to Color(128, 128, 128, 160)
                )
            )
        },
        trendHorizontalLines = trendHorizontalLines,
        minY = minY,
        endAxisItemPlacer = remember(step) { VerticalAxis.ItemPlacer.step({ step }) },
        markerVisibilityListener = markerVisibilityListener,
        animateIn = animateIn
    )
}
