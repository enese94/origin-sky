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
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.dimensionResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import breezyweather.domain.location.model.Location
import breezyweather.domain.weather.model.Daily
import breezyweather.domain.weather.model.Hourly
import breezyweather.domain.weather.model.UV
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
import org.breezyweather.common.extensions.is12Hour
import org.breezyweather.common.extensions.getColorResource
import org.breezyweather.common.extensions.getFormattedTime
import org.breezyweather.common.extensions.toDate
import org.breezyweather.common.options.appearance.DetailScreen
import org.breezyweather.common.utils.UnitUtils
import org.breezyweather.domain.weather.model.getConcentration
import org.breezyweather.domain.weather.model.getIndex
import org.breezyweather.domain.weather.model.getLevel
import org.breezyweather.domain.weather.model.getUVColor
import org.breezyweather.ui.common.charts.compose.BreezyLineChart
import org.breezyweather.ui.common.charts.compose.TimeTopAxisItemPlacer
import org.breezyweather.ui.common.widgets.Material3ExpressiveCardListItem
import org.breezyweather.ui.theme.originos.originBottomGestureEdgeFade
import org.breezyweather.unit.formatting.format
import java.util.Date
import kotlin.math.max
import kotlin.math.roundToInt

@Composable
fun DetailsUV(
    location: Location,
    hourlyList: ImmutableList<Hourly>,
    daily: Daily,
    defaultValue: Pair<Date, UV>?,
    modifier: Modifier = Modifier,
    bottomContentPadding: Dp = 0.dp,
) {
    val mappedValues = remember(hourlyList) {
        buildMap(hourlyList.size) {
            hourlyList.forEach { hourly ->
                val uV = hourly.uV ?: return@forEach
                if (uV.isValid) {
                    put(hourly.date.time, uV)
                }
            }
        }.toImmutableMap()
    }
    var activeItem: Pair<Date, UV>? by remember { mutableStateOf(null) }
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
                        y = mappedValues.values.map { it.index ?: 0 }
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
        item(key = "uv_header", contentType = "header") {
            UVHeader(location, daily, activeItem, defaultValue)
        }
        item(key = "uv_header_spacer", contentType = "spacer") {
            Spacer(modifier = Modifier.height(dimensionResource(R.dimen.normal_margin)))
        }
        if (mappedValues.size >= DetailScreen.CHART_MIN_COUNT) {
            item(key = "uv_chart", contentType = "chart") {
                UVChart(
                    location = location,
                    modelProducer = modelProducer,
                    mappedValues = mappedValues,
                    daily = daily,
                    markerVisibilityListener = markerVisibilityListener,
                    animateIn = consumeChartAnimateIn(chartAnimTracker)
                )
            }
        } else {
            item(key = "uv_chart_unavailable", contentType = "unavailable_chart") {
                UnavailableChart(mappedValues.size)
            }
        }
        /*if (dayUV?.isValid == true) {
            // TODO: UV description of the maximum value
            // TODO: Sun protection recommended from XX:XX to YY:YY
        }*/
        item(key = "uv_about_spacer", contentType = "spacer") {
            Spacer(modifier = Modifier.height(dimensionResource(R.dimen.normal_margin)))
        }
        item(key = "uv_about_header", contentType = "section_header") {
            DetailsSectionHeader(stringResource(R.string.uv_index_about))
        }
        item(key = "uv_about_card", contentType = "card_text") {
            DetailsCardText(stringResource(R.string.uv_index_about_description))
        }
        item(key = "uv_scale_spacer", contentType = "spacer") {
            Spacer(modifier = Modifier.height(dimensionResource(R.dimen.normal_margin)))
        }
        item(key = "uv_scale_header", contentType = "section_header") {
            DetailsSectionHeader(stringResource(R.string.uv_index_scale))
        }
        item(key = "uv_scale", contentType = "scale") {
            UVScale()
        }
        bottomDetailsInset()
    }
}

@Composable
fun UVHeader(
    location: Location,
    daily: Daily,
    activeItem: Pair<Date, UV>?,
    defaultValue: Pair<Date, UV>?,
) {
    val locale = currentLocale()
    val is12Hour = is12Hour()

    if (activeItem != null) {
        UVItem(
            header = activeItem.first.getFormattedTime(location, locale, is12Hour),
            uV = activeItem.second
        )
    } else if (daily.uV?.isValid == true) {
        UVItem(
            header = stringResource(R.string.uv_index_maximum_value),
            uV = daily.uV
        )
    } else {
        UVItem(
            header = defaultValue?.first?.getFormattedTime(location, locale, is12Hour),
            uV = defaultValue?.second
        )
    }
}

@Composable
private fun UVItem(
    header: String?,
    uV: UV?,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val locale = currentLocale()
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
            tint = uV?.getUVColor(context)?.let { Color(it) } ?: Color.Transparent
        )
        Column {
            TextFixedHeight(
                text = header ?: "",
                style = MaterialTheme.typography.labelMedium
            )
            TextFixedHeight(
                text = buildAnnotatedString {
                    uV?.index?.let {
                        append(it.format(decimals = 1, locale = locale))
                        append(" ")
                    }
                    uV?.getLevel(context)?.let {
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
private fun UVChart(
    location: Location,
    modelProducer: CartesianChartModelProducer,
    mappedValues: ImmutableMap<Long, UV>,
    daily: Daily,
    markerVisibilityListener: CartesianMarkerVisibilityListener,
    animateIn: Boolean,
) {
    val context = LocalContext.current
    val locale = currentLocale()
    val alertLabel = stringResource(R.string.uv_alert_level)
    val colorLevel5 = context.getColorResource(R.color.colorLevel_5)
    val colorLevel4 = context.getColorResource(R.color.colorLevel_4)
    val colorLevel3 = context.getColorResource(R.color.colorLevel_3)
    val colorLevel2 = context.getColorResource(R.color.colorLevel_2)
    val colorLevel1 = context.getColorResource(R.color.colorLevel_1)

    val maxY = remember(mappedValues) {
        max(
            UV.UV_INDEX_HIGH,
            // TODO: Make this a const:
            (mappedValues.values.maxOfOrNull { it.index ?: 0.0 } ?: 0.0).roundToInt().plus(1.0)
        )
    }

    val endAxisValueFormatter = remember(locale) {
        CartesianValueFormatter { _, value, _ ->
            value.roundToInt().format(decimals = 0, locale = locale)
        }
    }
    val topAxisValueFormatter = remember(mappedValues, locale) {
        CartesianValueFormatter { _, value, _ ->
            mappedValues.getOrElse(value.toLong()) { null }?.index?.roundToInt()
                ?.format(decimals = 0, locale = locale)
                ?: "-"
        }
    }
    val trendHorizontalLines = remember(alertLabel) {
        persistentMapOf(UV.UV_INDEX_MIDDLE to alertLabel)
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
        colors = remember(colorLevel5, colorLevel4, colorLevel3, colorLevel2, colorLevel1) {
            persistentListOf(
                persistentMapOf(
                    19f to Color(255, 255, 255),
                    11f to colorLevel5,
                    10f to colorLevel4,
                    7f to colorLevel3,
                    5f to colorLevel2,
                    2f to colorLevel1,
                    0f to Color(110, 110, 110)
                )
            )
        },
        topAxisValueFormatter = topAxisValueFormatter,
        trendHorizontalLines = trendHorizontalLines,
        endAxisItemPlacer = remember { VerticalAxis.ItemPlacer.step({ 1.0 }) }, // Every rounded UVI
        markerVisibilityListener = markerVisibilityListener,
        animateIn = animateIn
    )
}

@Immutable
private data class UVScaleRow(
    val color: Int,
    val level: String,
    val rangeText: String,
)

// TODO: Accessibility
@Composable
fun UVScale(
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val locale = currentLocale()
    val scaleRows = remember(context, locale) {
        UV.uvThresholds.mapIndexed { index, startingValue ->
            val endingValue = UV.uvThresholds.getOrElse(index + 1) { null }
                ?.let { " – ${(it - 1).format(decimals = 0, locale = locale)}" }
                ?: "+"
            val uv = UV(index = startingValue.toDouble())
            UVScaleRow(
                color = uv.getUVColor(context),
                level = uv.getLevel(context)!!,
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
                    stringResource(R.string.uv_index_description),
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.weight(2f)
                )
                Text(
                    stringResource(R.string.uv_index),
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
                            text = row.level
                        )
                    }
                    Text(
                        row.rangeText,
                        textAlign = TextAlign.End,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
    }
}
