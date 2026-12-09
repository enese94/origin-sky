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
import androidx.compose.ui.semantics.semantics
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
import kotlinx.collections.immutable.toImmutableMap
import org.breezyweather.R
import org.breezyweather.common.extensions.CLOUD_COVER_BKN
import org.breezyweather.common.extensions.CLOUD_COVER_FEW
import org.breezyweather.common.extensions.CLOUD_COVER_OVC
import org.breezyweather.common.extensions.CLOUD_COVER_SCT
import org.breezyweather.common.extensions.CLOUD_COVER_SKC
import org.breezyweather.common.extensions.currentLocale
import org.breezyweather.common.extensions.formatPercent
import org.breezyweather.common.extensions.formatPercentCompose
import org.breezyweather.common.extensions.formatTimeCompose
import org.breezyweather.common.extensions.formatValueCompose
import org.breezyweather.common.extensions.getCloudCoverDescription
import org.breezyweather.common.extensions.getCloudCoverDescriptionCompose
import org.breezyweather.common.extensions.getFormattedTime
import org.breezyweather.common.extensions.is12Hour
import org.breezyweather.common.extensions.toDate
import org.breezyweather.common.options.appearance.DetailScreen
import org.breezyweather.domain.weather.model.getConcentration
import org.breezyweather.domain.weather.model.getFullLabel
import org.breezyweather.domain.weather.model.getRangeDescriptionSummary
import org.breezyweather.domain.weather.model.getRangeSummary
import org.breezyweather.ui.common.charts.compose.BreezyLineChart
import org.breezyweather.ui.common.widgets.Material3ExpressiveCardListItem
import org.breezyweather.ui.theme.originos.originBottomGestureEdgeFade
import org.breezyweather.unit.formatting.UnitWidth
import org.breezyweather.unit.ratio.Ratio
import org.breezyweather.unit.ratio.Ratio.Companion.percent
import java.util.Date
import kotlin.time.Duration
import kotlin.time.DurationUnit

@Composable
fun DetailsCloudCover(
    location: Location,
    hourlyList: ImmutableList<Hourly>,
    daily: Daily,
    defaultValue: Pair<Date, Ratio>?,
    modifier: Modifier = Modifier,
    bottomContentPadding: Dp = 0.dp,
) {
    val mappedValues = remember(hourlyList) {
        buildMap(hourlyList.size) {
            hourlyList.forEach { hourly ->
                val cloudCover = hourly.cloudCover ?: return@forEach
                put(hourly.date.time, cloudCover)
            }
        }.toImmutableMap()
    }
    var activeItem: Pair<Date, Ratio>? by remember { mutableStateOf(null) }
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
    val modelProducer = remember { CartesianChartModelProducer() }
    val chartAnimTracker = rememberChartAnimationTracker()
    LaunchedEffect(mappedValues) {
        if (mappedValues.size >= DetailScreen.CHART_MIN_COUNT) {
            modelProducer.runTransaction {
                lineModel {
                    series(
                        x = mappedValues.keys,
                        y = mappedValues.values.map { it.inPercent }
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
        item(key = "cloud_header", contentType = "header") {
            CloudCoverHeader(location, daily, activeItem, defaultValue)
        }
        item(key = "cloud_header_spacer", contentType = "spacer") {
            Spacer(modifier = Modifier.height(dimensionResource(R.dimen.normal_margin)))
        }
        if (mappedValues.size >= DetailScreen.CHART_MIN_COUNT) {
            item(key = "cloud_chart", contentType = "chart") {
                CloudCoverChart(
                    location = location,
                    modelProducer = modelProducer,
                    daily = daily,
                    markerVisibilityListener = markerVisibilityListener,
                    animateIn = consumeChartAnimateIn(chartAnimTracker)
                )
            }
        } else {
            item(key = "cloud_chart_unavailable", contentType = "unavailable_chart") {
                UnavailableChart(mappedValues.size)
            }
        }
        daily.sunshineDuration?.let { sunshineDuration ->
            item(key = "sunshine_spacer", contentType = "spacer") {
                Spacer(modifier = Modifier.height(dimensionResource(R.dimen.normal_margin)))
            }
            item(key = "sunshine_item", contentType = "sunshine") {
                SunshineItem(sunshineDuration)
            }
        }
        item(key = "cloud_summary_spacer", contentType = "spacer") {
            Spacer(modifier = Modifier.height(dimensionResource(R.dimen.normal_margin)))
        }
        daily.cloudCover?.summary?.let {
            if (it.isNotEmpty()) {
                item(key = "cloud_summary_header", contentType = "section_header") {
                    DetailsSectionHeader(stringResource(R.string.daily_summary))
                }
                item(key = "cloud_summary_card", contentType = "card_text") {
                    DetailsCardText(it)
                }
            }
        }
        item(key = "cloud_about_header", contentType = "section_header") {
            DetailsSectionHeader(stringResource(R.string.cloud_cover_about))
        }
        item(key = "cloud_about_card", contentType = "card_text") {
            DetailsCardText(stringResource(R.string.cloud_cover_about_description))
        }
        item(key = "cloud_scale_spacer", contentType = "spacer") {
            Spacer(modifier = Modifier.height(dimensionResource(R.dimen.normal_margin)))
        }
        item(key = "cloud_scale_header", contentType = "section_header") {
            DetailsSectionHeader(stringResource(R.string.cloud_cover_scale))
        }
        item(key = "cloud_scale", contentType = "scale") {
            CloudCoverScale()
        }
        bottomDetailsInset()
    }
}

@Composable
private fun CloudCoverHeader(
    location: Location,
    daily: Daily,
    activeItem: Pair<Date, Ratio>?,
    defaultValue: Pair<Date, Ratio>?,
) {
    val locale = currentLocale()
    val is12Hour = is12Hour()

    if (activeItem != null) {
        CloudCoverItem(
            header = activeItem.first.getFormattedTime(location, locale, is12Hour),
            cloudCover = activeItem.second
        )
    } else if (daily.cloudCover?.min != null && daily.cloudCover!!.max != null) {
        CloudCoverSummary(location, daily)
    } else {
        CloudCoverItem(
            header = defaultValue?.first?.getFormattedTime(location, locale, is12Hour),
            cloudCover = defaultValue?.second
        )
    }
}

@Composable
private fun CloudCoverItem(
    header: String?,
    cloudCover: Ratio?,
    modifier: Modifier = Modifier,
) {
    val locale = currentLocale()

    Column(
        modifier = modifier.fillMaxWidth()
    ) {
        TextFixedHeight(
            text = header ?: "",
            style = MaterialTheme.typography.labelMedium
        )
        TextFixedHeight(
            text = cloudCover?.formatPercentCompose(locale) ?: "",
            style = MaterialTheme.typography.displaySmall
        )
        TextFixedHeight(
            text = cloudCover?.getCloudCoverDescriptionCompose(locale) ?: "",
            style = MaterialTheme.typography.labelMedium
        )
    }
}

@Composable
private fun CloudCoverSummary(
    location: Location,
    daily: Daily,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val locale = currentLocale()
    Column(
        modifier = modifier.fillMaxWidth()
    ) {
        TextFixedHeight(
            text = daily.getFullLabel(location, context),
            style = MaterialTheme.typography.labelMedium
        )
        TextFixedHeight(
            text = daily.cloudCover?.getRangeSummary(context) ?: "",
            style = MaterialTheme.typography.displaySmall
        )
        TextFixedHeight(
            text = daily.cloudCover?.getRangeDescriptionSummary(context) ?: "",
            style = MaterialTheme.typography.labelMedium
        )
    }
}

@Composable
private fun CloudCoverChart(
    location: Location,
    modelProducer: CartesianChartModelProducer,
    daily: Daily,
    markerVisibilityListener: CartesianMarkerVisibilityListener,
    animateIn: Boolean,
) {
    val context = LocalContext.current
    val locale = currentLocale()

    val endAxisValueFormatter = remember(context, locale) {
        CartesianValueFormatter { _, value, _ -> value.percent.formatPercent(context) }
    }

    BreezyLineChart(
        location = location,
        modelProducer = modelProducer,
        theDay = daily.date,
        maxY = 100.0,
        endAxisValueFormatter = endAxisValueFormatter,
        colors = remember {
            persistentListOf(
                persistentMapOf(
                    100f to Color(213, 213, 205),
                    98f to Color(198, 201, 201),
                    95f to Color(171, 180, 179),
                    50f to Color(116, 116, 116),
                    10f to Color(132, 119, 70),
                    0f to Color(146, 130, 70)
                )
            )
        },
        endAxisItemPlacer = remember { VerticalAxis.ItemPlacer.step({ 20.0 }) }, // Every 20 %
        markerVisibilityListener = markerVisibilityListener,
        animateIn = animateIn
    )
}

@Composable
fun SunshineItem(
    sunshineDuration: Duration,
    modifier: Modifier = Modifier,
) {
    val locale = currentLocale()
    val sunshineDurationText = sunshineDuration.formatTimeCompose(locale, smallestUnit = DurationUnit.MINUTES)
    val sunshineDurationLongText = sunshineDuration.formatTimeCompose(
        locale = locale,
        smallestUnit = DurationUnit.MINUTES,
        unitWidth = UnitWidth.LONG
    )
    val sunshineDurationLabel = stringResource(R.string.sunshine_duration)
    val colonSeparator = stringResource(R.string.colon_separator)

    DetailsItem(
        headlineText = sunshineDurationLabel,
        supportingText = sunshineDurationText,
        icon = R.drawable.ic_sunshine_duration,
        modifier = modifier
            .semantics(mergeDescendants = true) {}
            .clearAndSetSemantics {
                contentDescription = "$sunshineDurationLabel$colonSeparator$sunshineDurationLongText"
            }
    )
}

private val CloudCoverScaleThresholds = listOf(
    0.0.percent,
    CLOUD_COVER_SKC.percent,
    CLOUD_COVER_FEW.percent,
    CLOUD_COVER_SCT.percent,
    CLOUD_COVER_BKN.percent,
    CLOUD_COVER_OVC.percent
)

// TODO: Accessibility
@Composable
fun CloudCoverScale(
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val locale = currentLocale()
    val scaleDescriptions = remember(context) {
        CloudCoverScaleThresholds.dropLast(1).map { it.getCloudCoverDescription(context)!! }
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
                    "%",
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.End,
                    modifier = Modifier.weight(1f)
                )
            }
            CloudCoverScaleThresholds.dropLast(1).forEachIndexed { index, startingValue ->
                val startingValueFormatted = startingValue.formatValueCompose(locale)
                val endingValueFormatted = CloudCoverScaleThresholds.getOrElse(index + 1) { null }
                    ?.let { it.formatValueCompose(locale) }
                    ?.let { " – $it" }
                    ?: "+"
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(dimensionResource(R.dimen.small_margin)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = dimensionResource(R.dimen.small_margin))
                ) {
                    Text(
                        text = scaleDescriptions[index],
                        modifier = Modifier.weight(1.5f)
                    )
                    Text(
                        text = "$startingValueFormatted$endingValueFormatted",
                        textAlign = TextAlign.End,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
    }
}
