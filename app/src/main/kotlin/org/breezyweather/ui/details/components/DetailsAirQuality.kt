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

import androidx.annotation.ColorInt
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.draw.clip
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material3.ButtonGroup
import androidx.compose.material3.ButtonGroupDefaults
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.ToggleButton
import androidx.compose.material3.ToggleButtonDefaults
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
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.dimensionResource
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import breezyweather.domain.location.model.Location
import breezyweather.domain.weather.model.AirQuality
import breezyweather.domain.weather.model.Daily
import breezyweather.domain.weather.model.Hourly
import com.patrykandpatrick.vico.compose.cartesian.data.CartesianChartModelProducer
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
import org.breezyweather.common.extensions.is12Hour
import org.breezyweather.common.extensions.getFormattedTime
import org.breezyweather.common.extensions.roundUpToNearestMultiplier
import org.breezyweather.common.extensions.toDate
import org.breezyweather.common.options.appearance.DetailScreen
import org.breezyweather.common.utils.UnitUtils
import org.breezyweather.domain.settings.SettingsManager
import org.breezyweather.domain.weather.index.PollutantIndex
import org.breezyweather.domain.weather.model.getColor
import org.breezyweather.domain.weather.model.getConcentration
import org.breezyweather.domain.weather.model.getDescription
import org.breezyweather.domain.weather.model.getIndex
import org.breezyweather.domain.weather.model.getName
import org.breezyweather.ui.common.charts.compose.BreezyLineChart
import org.breezyweather.ui.common.charts.compose.SpecificVerticalAxisItemPlacer
import org.breezyweather.ui.common.charts.compose.TimeTopAxisItemPlacer
import org.breezyweather.ui.common.widgets.Material3ExpressiveCardListItem
import org.breezyweather.ui.theme.originos.originBottomGestureEdgeFade
import org.breezyweather.unit.formatting.UnitWidth
import org.breezyweather.unit.formatting.format
import java.util.Date
import java.util.Locale
import kotlin.math.max
import kotlin.math.roundToInt

private val PRIMARY_DETAIL_POLLUTANTS = persistentListOf(
    PollutantIndex.PM25,
    PollutantIndex.PM10,
    PollutantIndex.O3,
    PollutantIndex.NO2
)

private val SECONDARY_DETAIL_POLLUTANTS = persistentListOf(PollutantIndex.SO2, PollutantIndex.CO)

private val AqiPillShape = RoundedCornerShape(999.dp)
private val AqiProgressTrackShape = RoundedCornerShape(5.dp)

@Immutable
data class AqiItem(
    val pollutantType: PollutantIndex,
    @field:ColorInt val color: Int,
    val progress: Float,
    val max: Float,
    val title: String,
    val content: String,
    val talkBack: String,
)

@Composable
fun DetailsAirQuality(
    location: Location,
    supportedPollutants: ImmutableList<PollutantIndex>,
    selectedPollutant: PollutantIndex?,
    setSelectedPollutant: (PollutantIndex?) -> Unit,
    hourlyList: ImmutableList<Hourly>,
    daily: Daily,
    defaultValue: Pair<Date, AirQuality>?,
    modifier: Modifier = Modifier,
    bottomContentPadding: Dp = 0.dp,
) {
    val context = LocalContext.current
    val locale = currentLocale()
    val mappedValues = remember(hourlyList, selectedPollutant) {
        buildMap(hourlyList.size) {
            hourlyList.forEach { hourly ->
                val airQuality = hourly.airQuality ?: return@forEach
                val isValid = selectedPollutant?.let { airQuality.getConcentration(it) != null }
                    ?: airQuality.isIndexValid
                if (isValid) {
                    put(hourly.date.time, airQuality)
                }
            }
        }.toImmutableMap()
    }
    var activeItem: Pair<Date, AirQuality>? by remember { mutableStateOf(null) }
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
    val selectedAirQuality = remember(daily, defaultValue) {
        if (daily.airQuality?.isValid == true) {
            daily.airQuality
        } else {
            defaultValue?.second
        }
    }

    // Pre-load string resources for pollutant names (stringResource is @Composable, can't be called in buildList lambda)
    val primaryPollutantNames = PRIMARY_DETAIL_POLLUTANTS.associateWith { stringResource(it.shortName) }
    val primaryPollutantVoicedNames = PRIMARY_DETAIL_POLLUTANTS.associateWith { stringResource(it.voicedName) }
    val secondaryPollutantNames = SECONDARY_DETAIL_POLLUTANTS.associateWith { stringResource(it.shortName) }
    val secondaryPollutantVoicedNames = SECONDARY_DETAIL_POLLUTANTS.associateWith { stringResource(it.voicedName) }
    val colonSeparator = stringResource(R.string.colon_separator)

    val detailedPollutants = remember(selectedAirQuality, context, locale) {
        buildList {
            selectedAirQuality?.let { airQuality ->
                // We use air quality index for the progress bar instead of concentration for more realistic bar
                PRIMARY_DETAIL_POLLUTANTS
                    .forEach { pollutantIndex ->
                        airQuality.getConcentration(pollutantIndex)?.let { concentration ->
                            val unit = PollutantIndex.getUnit(pollutantIndex)
                            add(
                                AqiItem(
                                    pollutantIndex,
                                    airQuality.getColor(context, pollutantIndex),
                                    airQuality.getIndex(pollutantIndex)!!.toFloat(),
                                    PollutantIndex.indexExcessivePollution.toFloat(),
                                    primaryPollutantNames[pollutantIndex] ?: "",
                                    unit.formatMeasure(context, concentration),
                                    (primaryPollutantVoicedNames[pollutantIndex] ?: "") +
                                        colonSeparator +
                                        unit.formatMeasure(context, concentration, unitWidth = UnitWidth.LONG)
                                )
                            )
                        }
                    }
                SECONDARY_DETAIL_POLLUTANTS
                    .forEach { pollutantIndex ->
                        (airQuality.getConcentration(pollutantIndex) ?: 0.0).let { concentration ->
                            if (concentration > 0) {
                                val unit = PollutantIndex.getUnit(pollutantIndex)
                                add(
                                    AqiItem(
                                        pollutantIndex,
                                        airQuality.getColor(context, pollutantIndex),
                                        airQuality.getIndex(pollutantIndex)!!.toFloat(),
                                        PollutantIndex.indexExcessivePollution.toFloat(),
                                        secondaryPollutantNames[pollutantIndex] ?: "",
                                        unit.formatMeasure(context, concentration),
                                        (secondaryPollutantVoicedNames[pollutantIndex] ?: "") +
                                            colonSeparator +
                                            unit.formatMeasure(context, concentration, unitWidth = UnitWidth.LONG)
                                    )
                                )
                            }
                        }
                    }
            }
        }.toImmutableList()
    }
    val primaryPollutant = remember(detailedPollutants) {
        detailedPollutants.maxByOrNull { it.progress }
    }

    val modelProducer = remember { CartesianChartModelProducer() }
    val chartAnimTracker = rememberChartAnimationTracker()
    LaunchedEffect(mappedValues, selectedPollutant) {
        if (mappedValues.size >= DetailScreen.CHART_MIN_COUNT) {
            modelProducer.runTransaction {
                lineModel {
                    series(
                        x = mappedValues.keys,
                        y = mappedValues.values.map {
                            if (selectedPollutant == null) {
                                it.getIndex()!!
                            } else {
                                it.getConcentration(selectedPollutant)!!
                            }
                        }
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
        item(key = "aqi_header", contentType = "header") {
            AirQualityHeader(location, daily, selectedPollutant, activeItem, defaultValue)
        }
        item(key = "aqi_header_spacer", contentType = "spacer") {
            Spacer(modifier = Modifier.height(dimensionResource(R.dimen.normal_margin)))
        }
        if (mappedValues.size >= DetailScreen.CHART_MIN_COUNT) {
            item(key = "aqi_chart", contentType = "chart") {
                AirQualityChart(
                    location = location,
                    modelProducer = modelProducer,
                    selectedPollutant = selectedPollutant,
                    mappedValues = mappedValues,
                    daily = daily,
                    markerVisibilityListener = markerVisibilityListener,
                    animateIn = consumeChartAnimateIn(chartAnimTracker)
                )
            }
        } else {
            item(key = "aqi_chart_unavailable", contentType = "unavailable_chart") {
                UnavailableChart(mappedValues.size)
            }
        }
        if (supportedPollutants.isNotEmpty()) {
            item(key = "aqi_switcher_spacer", contentType = "spacer") {
                Spacer(modifier = Modifier.height(dimensionResource(R.dimen.normal_margin)))
            }
            item(key = "aqi_switcher", contentType = "switcher") {
                AirQualitySwitcher(
                    supportedPollutants,
                    setSelectedPollutant,
                    selectedPollutant
                )
            }
        }
        selectedPollutant?.let { pollutant ->
            item(key = "pollutant_about_spacer", contentType = "spacer") {
                Spacer(modifier = Modifier.height(dimensionResource(R.dimen.normal_margin)))
            }
            item(key = "pollutant_about_header", contentType = "section_header") {
                DetailsSectionHeader(
                    UnitUtils.formatPollutantName(
                        stringResource(pollutant.aboutPollutant, stringResource(pollutant.shortName))
                    )
                )
            }
            item(key = "pollutant_about_card", contentType = "card_text") {
                DetailsCardText(stringResource(pollutant.sources))
            }
        } ?: run {
            selectedAirQuality?.let { airQuality ->
                item(key = "aqi_health_spacer", contentType = "spacer") {
                    Spacer(modifier = Modifier.height(dimensionResource(R.dimen.normal_margin)))
                }
                item(key = "aqi_health_header", contentType = "section_header") {
                    DetailsSectionHeader(stringResource(R.string.air_quality_health_information))
                }
                item(key = "aqi_health_card", contentType = "card_text") {
                    DetailsCardText(airQuality.getDescription(context) ?: "")
                }
                primaryPollutant?.let {
                    item(key = "aqi_primary_spacer", contentType = "spacer") {
                        Spacer(modifier = Modifier.height(dimensionResource(R.dimen.normal_margin)))
                    }
                    item(key = "aqi_primary_header", contentType = "section_header") {
                        DetailsSectionHeader(
                            buildAnnotatedString { append(stringResource(R.string.air_quality_pollutant_primary)) },
                            if (it.pollutantType != PollutantIndex.PM10 && it.pollutantType != PollutantIndex.PM25) {
                                UnitUtils.formatPollutantName(it.pollutantType.getFullName(context))
                            } else {
                                buildAnnotatedString {
                                    append(it.pollutantType.getFullName(context))
                                }
                            }
                        )
                    }
                    item(key = "aqi_primary_card", contentType = "card_text") {
                        DetailsCardText(stringResource(it.pollutantType.sources))
                    }
                }
                item(key = "aqi_details_spacer", contentType = "spacer") {
                    Spacer(modifier = Modifier.height(dimensionResource(R.dimen.normal_margin)))
                }
                item(key = "aqi_details_header", contentType = "section_header") {
                    DetailsSectionHeader(stringResource(R.string.air_quality_pollutant_details))
                }
                item(key = "aqi_details_grid", contentType = "details") {
                    AirQualityDetails(detailedPollutants)
                }
            }
        }
        item(key = "aqi_about_spacer", contentType = "spacer") {
            Spacer(modifier = Modifier.height(dimensionResource(R.dimen.normal_margin)))
        }
        item(key = "aqi_about_header", contentType = "section_header") {
            DetailsSectionHeader(stringResource(R.string.air_quality_index_about))
        }
        item(key = "aqi_about_card", contentType = "card_text") {
            DetailsCardText(
                stringResource(R.string.air_quality_index_about_description_1),
                stringResource(R.string.air_quality_index_about_description_2)
            )
        }
        item(key = "aqi_scale_spacer", contentType = "spacer") {
            Spacer(modifier = Modifier.height(dimensionResource(R.dimen.normal_margin)))
        }
        item(key = "aqi_scale_header", contentType = "section_header") {
            selectedPollutant?.aboutIndex?.let {
                DetailsSectionHeader(
                    UnitUtils.formatPollutantName(
                        stringResource(it, stringResource(selectedPollutant.shortName))
                    )
                )
            } ?: DetailsSectionHeader(
                stringResource(R.string.air_quality_index_scale)
            )
        }
        item(key = "aqi_scale", contentType = "scale") {
            AirQualityScale(selectedPollutant)
        }
        bottomDetailsInset()
    }
}

@Composable
private fun AirQualityHeader(
    location: Location,
    daily: Daily,
    selectedPollutant: PollutantIndex?,
    activeItem: Pair<Date, AirQuality>?,
    defaultValue: Pair<Date, AirQuality>?,
) {
    val locale = currentLocale()
    val is12Hour = is12Hour()

    if (activeItem != null) {
        AirQualityItem(
            header = activeItem.first.getFormattedTime(location, locale, is12Hour),
            selectedPollutant = selectedPollutant,
            airQuality = activeItem.second,
            locale = locale
        )
    } else if (daily.airQuality?.isValid == true) {
        AirQualityItem(
            header = stringResource(R.string.air_quality_average),
            selectedPollutant = selectedPollutant,
            airQuality = daily.airQuality,
            locale = locale
        )
    } else {
        AirQualityItem(
            header = defaultValue?.first?.getFormattedTime(location, locale, is12Hour),
            selectedPollutant = selectedPollutant,
            airQuality = defaultValue?.second,
            locale = locale
        )
    }
}

@Composable
private fun AirQualityItem(
    header: String?,
    selectedPollutant: PollutantIndex?,
    airQuality: AirQuality?,
    locale: Locale,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    Row(
        horizontalArrangement = Arrangement.spacedBy(dimensionResource(R.dimen.small_margin)),
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier
            .fillMaxWidth()
    ) {
        Icon(
            modifier = Modifier
                .size(dimensionResource(R.dimen.material_icon_size)),
            painter = painterResource(R.drawable.ic_circle),
            contentDescription = null,
            tint = airQuality?.getColor(context, selectedPollutant)?.let { Color(it) } ?: Color.Transparent
        )
        Column {
            TextFixedHeight(
                text = header ?: "",
                style = MaterialTheme.typography.labelMedium
            )
            TextFixedHeight(
                text = buildAnnotatedString {
                    if (selectedPollutant == null) {
                        airQuality?.getIndex()?.let {
                            append(it.format(decimals = 0, locale = locale))
                            append(" ")
                        }
                    } else {
                        airQuality?.getConcentration(selectedPollutant)?.let {
                            append(
                                UnitUtils.formatUnitsDifferentFontSize(
                                    formattedMeasure = PollutantIndex.getUnit(selectedPollutant)
                                        .formatMeasureCompose(locale, it),
                                    fontSize = MaterialTheme.typography.headlineSmall.fontSize
                                )
                            )
                            append(" ")
                        }
                    }
                    airQuality?.getName(context, selectedPollutant)?.let {
                        withStyle(
                            style = SpanStyle(
                                fontSize = MaterialTheme.typography.headlineSmall.fontSize,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        ) {
                            append(it)
                        }
                    }
                },
                style = MaterialTheme.typography.displaySmall
            )
        }
    }
}

@Composable
private fun AirQualityChart(
    location: Location,
    modelProducer: CartesianChartModelProducer,
    selectedPollutant: PollutantIndex?,
    mappedValues: ImmutableMap<Long, AirQuality>,
    daily: Daily,
    markerVisibilityListener: CartesianMarkerVisibilityListener,
    animateIn: Boolean,
) {
    val context = LocalContext.current
    val locale = currentLocale()
    val resources = LocalResources.current

    val maxY = remember(mappedValues, selectedPollutant) {
        max(
            selectedPollutant?.maxY ?: PollutantIndex.aqiThresholds[4],
            mappedValues.values.maxOf {
                if (selectedPollutant == null) {
                    it.getIndex()!!
                } else {
                    it.getConcentration(selectedPollutant)?.roundUpToNearestMultiplier(1.0)?.roundToInt() ?: 0
                }
            }
        )
    }

    val reversedLevelColors = remember {
        resources.getIntArray(PollutantIndex.colorsArrayId).reversed().map { Color(it) }
    }

    BreezyLineChart(
        location = location,
        modelProducer = modelProducer,
        theDay = daily.date,
        maxY = maxY.toDouble(),
        topAxisItemPlacer = remember(mappedValues) {
            TimeTopAxisItemPlacer(mappedValues.keys.toImmutableList())
        },
        endAxisValueFormatter = remember(selectedPollutant, context, locale) {
            { _, value, _ ->
                if (selectedPollutant == null) {
                    value.roundToInt().format(decimals = 0, locale = locale)
                } else {
                    PollutantIndex.getUnit(selectedPollutant).formatMeasure(context, value)
                }
            }
        },
        colors = remember(selectedPollutant, reversedLevelColors) {
            persistentListOf(
                (selectedPollutant?.thresholds ?: PollutantIndex.aqiThresholds)
                    .reversed()
                    .map { it.toFloat() }
                    .zip(reversedLevelColors)
                    .toMap()
                    .toImmutableMap()
            )
        },
        trendHorizontalLines = remember(selectedPollutant) {
            persistentMapOf(
                (selectedPollutant?.let { it.thresholds[3] } ?: PollutantIndex.aqiThresholds[3]).toDouble() to
                    resources.getStringArray(R.array.air_quality_levels)[3]
            )
        },
        topAxisValueFormatter = remember(mappedValues, selectedPollutant) {
            { _: Any?, value: Double, _: Any? ->
                mappedValues.getOrElse(value.toLong()) { null }
                    ?.let {
                        if (selectedPollutant == null) {
                            it.getIndex()!!
                        } else {
                            it.getConcentration(selectedPollutant)!!.roundToInt()
                        }.format(
                            decimals = 0,
                            locale = locale
                        )
                    } ?: "-"
            }
        },
        endAxisItemPlacer = remember(selectedPollutant, maxY) {
            SpecificVerticalAxisItemPlacer(
                (selectedPollutant?.thresholds ?: PollutantIndex.aqiThresholds)
                    .map { it.toDouble() }
                    .toMutableList()
                    .apply {
                        if (maxY > last()) {
                            add(maxY.toDouble())
                        }
                    }
            )
        },
        markerVisibilityListener = markerVisibilityListener,
        animateIn = animateIn
    )
}

// TODO: Redundancy
@Composable
private fun AirQualitySwitcher(
    supportedPollutants: ImmutableList<PollutantIndex>,
    setSelectedPollutant: (PollutantIndex?) -> Unit,
    selectedPollutant: PollutantIndex?,
) {
    val trackColor = Color(0x16FFFFFF)
    val activeColor = Color(0x2EFFFFFF)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState())
            .clip(AqiPillShape)
            .background(trackColor)
            .padding(3.dp),
        horizontalArrangement = Arrangement.spacedBy(3.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        val aqiSelected = selectedPollutant == null
        Box(
            modifier = Modifier
                .clip(AqiPillShape)
                .background(if (aqiSelected) activeColor else Color.Transparent)
                .clickable { setSelectedPollutant(null) }
                .padding(horizontal = 13.dp, vertical = 6.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = stringResource(R.string.air_quality_index_short),
                style = MaterialTheme.typography.labelLarge.copy(
                    fontWeight = if (aqiSelected) FontWeight.Medium else FontWeight.Normal
                ),
                color = if (aqiSelected) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1
            )
        }
        supportedPollutants.forEach { pollutant ->
            val isSelected = selectedPollutant == pollutant
            Box(
                modifier = Modifier
                    .clip(AqiPillShape)
                    .background(if (isSelected) activeColor else Color.Transparent)
                    .clickable { setSelectedPollutant(pollutant) }
                    .padding(horizontal = 12.dp, vertical = 6.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = UnitUtils.formatPollutantName(stringResource(pollutant.shortName)),
                    style = MaterialTheme.typography.labelLarge.copy(
                        fontWeight = if (isSelected) FontWeight.Medium else FontWeight.Normal
                    ),
                    color = if (isSelected) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1
                )
            }
        }
    }
}

@Composable
fun AirQualityDetails(
    detailedPollutants: ImmutableList<AqiItem>,
    modifier: Modifier = Modifier,
) {
    Material3ExpressiveCardListItem(
        modifier = modifier,
        isFirst = true,
        isLast = true
    ) {
        FlowRow(
            maxItemsInEachRow = 2,
            modifier = Modifier
                .padding(dimensionResource(R.dimen.small_margin))
        ) {
            detailedPollutants.forEach {
                DetailsAirQualityItem(
                    it,
                    Modifier
                        .fillMaxWidth(0.5f)
                        .padding(dimensionResource(R.dimen.small_margin))
                )
            }
        }
    }
}

@Composable
fun DetailsAirQualityItem(
    aqiItem: AqiItem,
    modifier: Modifier = Modifier,
) {
    val color = Color(aqiItem.color)
    // Our maximum is max, while a value between 0.0 and 1.0 is expected
    val progress = (aqiItem.progress / aqiItem.max).coerceAtMost(1.0f)
    Column(
        modifier = modifier
            .semantics(mergeDescendants = true) {}
            .clearAndSetSemantics {
                contentDescription = aqiItem.talkBack
            }
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = UnitUtils.formatPollutantName(aqiItem.title),
                fontWeight = FontWeight.Bold
            )
            Text(
                text = aqiItem.progress.roundToInt().toString(),
                color = color,
                style = MaterialTheme.typography.labelMedium.copy(
                    fontWeight = FontWeight.SemiBold,
                    fontFeatureSettings = "tnum"
                )
            )
        }
        Spacer(modifier = Modifier.height(4.dp))
        LinearProgressIndicator(
            modifier = Modifier
                .height(10.dp)
                // We don't use trackColor cause it leaves an empty space between color and trackColor with round shape
                .background(color = color.copy(alpha = 0.14f), shape = AqiProgressTrackShape)
                .fillMaxWidth(),
            progress = { progress },
            color = color,
            trackColor = Color.Transparent, // Uses the background color from Modifier
            strokeCap = StrokeCap.Round,
            drawStopIndicator = {}
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            modifier = Modifier.align(Alignment.End),
            text = aqiItem.content,
            style = MaterialTheme.typography.bodyMedium.copy(fontFeatureSettings = "tnum")
        )
    }
}

@Immutable
private data class AqiScaleRow(
    @field:ColorInt val color: Int,
    val name: String,
    val harmlessExposure: String,
    val rangeText: String,
)

// TODO: Accessibility
@Composable
fun AirQualityScale(
    selectedPollutant: PollutantIndex?,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val locale = currentLocale()
    val settings = remember(context) { SettingsManager.getInstance(context) }

    // Pre-compute string resources
    val airQualityIndexShort = stringResource(R.string.air_quality_index_short)

    // Pre-compute display name for selected pollutant unit
    val pollutantUnitDisplayName = remember(selectedPollutant, locale, settings, airQualityIndexShort) {
        selectedPollutant?.let {
            PollutantIndex.getUnit(it).getDisplayName(
                context,
                locale,
                useMeasureFormat = settings.useMeasureFormat
            )
        } ?: airQualityIndexShort
    }

    // Pre-compute AQI color, name, harmless exposure, and formatted range for each threshold
    val aqiScaleRows = remember(selectedPollutant, context, locale) {
        val thresholds = selectedPollutant?.thresholds ?: PollutantIndex.aqiThresholds
        thresholds.mapIndexed { index, startingValue ->
            val aqi = if (selectedPollutant == null) {
                startingValue
            } else {
                selectedPollutant.getIndex(startingValue.toDouble())
            }
            val endingValue = thresholds
                .getOrElse(index + 1) { null }
                ?.let { " – ${(it - 1).format(decimals = 0, locale = locale)}" }
                ?: "+"
            AqiScaleRow(
                color = PollutantIndex.getAqiToColor(context, aqi),
                name = PollutantIndex.getAqiToName(context, aqi)!!,
                harmlessExposure = PollutantIndex.getAqiToHarmlessExposure(context, aqi)!!,
                rangeText = "${startingValue.format(decimals = 0, locale = locale)}$endingValue"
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
                    stringResource(R.string.air_quality_index_description),
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.weight(2f)
                )
                Text(
                    stringResource(R.string.air_quality_index_harmless_exposure),
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.weight(1.5f)
                )
                Text(
                    pollutantUnitDisplayName,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.End,
                    modifier = Modifier.weight(1.5f)
                )
            }
            aqiScaleRows.forEach { row ->
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(dimensionResource(R.dimen.small_margin)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = dimensionResource(R.dimen.small_margin))
                ) {
                    Row(
                        modifier = Modifier.weight(2f),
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
                            text = row.name
                        )
                    }
                    Text(
                        text = row.harmlessExposure,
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
