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

import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import breezyweather.domain.location.model.Location
import breezyweather.domain.weather.reference.WeatherCode
import org.breezyweather.R
import org.breezyweather.common.extensions.currentLocale
import org.breezyweather.common.extensions.formatValue
import org.breezyweather.common.extensions.getFormattedShortDayAndMonth
import org.breezyweather.common.extensions.getWeek
import org.breezyweather.domain.weather.model.isToday
import org.breezyweather.ui.theme.originos.OriginTheme
import org.breezyweather.ui.theme.originos.OriginThermalPalette
import org.breezyweather.ui.theme.originos.components.OriginGlassCard
import org.breezyweather.ui.theme.resource.providers.ResourceProvider
import org.breezyweather.unit.formatting.UnitWidth
import org.breezyweather.unit.temperature.TemperatureUnit
import kotlin.math.roundToInt

private val DailyPillShape = RoundedCornerShape(percent = 50)

@Immutable
private data class DailyRowUiModel(
    val dateLabel: String,
    val dayLabel: String,
    val isToday: Boolean,
    val weatherCode: WeatherCode?,
    val precipProb: Int,
    val precipProbLabel: String,
    val lowTempText: String,
    val highTempText: String,
    val lowTempC: Double?,
    val highTempC: Double?,
)

@Immutable
private data class DailyRowLayoutSpec(
    val rowFontSize: TextUnit,
    val dateSlotWidth: Dp,
    val leftZoneWidth: Dp,
    val iconLeadingSpacer: Dp,
    val iconSlotWidth: Dp,
    val precipSlotWidth: Dp,
    val thermalLeadingSpacer: Dp,
    val lowTempSlotWidth: Dp,
    val highTempSlotWidth: Dp,
    val dateStyle: TextStyle,
    val dayTodayStyle: TextStyle,
    val dayRegularStyle: TextStyle,
    val precipStyle: TextStyle,
    val lowTempStyle: TextStyle,
    val highTempStyle: TextStyle,
)

@Composable
fun OriginDailySection(
    location: Location,
    resourceProvider: ResourceProvider,
    temperatureUnit: TemperatureUnit,
    onDayClick: (dailyIndexInWeather: Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val weather = location.weather ?: return
    val startingIndex = weather.todayIndex ?: 0
    val days = remember(weather.dailyForecast, startingIndex) {
        weather.dailyForecastStartingToday.take(15)
    }
    if (days.isEmpty()) return

    val colors = OriginTheme.colors
    val typography = OriginTheme.typography
    val animationsEnabled = rememberOriginAnimationsEnabled()
    val density = LocalDensity.current
    val textMeasurer = rememberTextMeasurer()
    val windowWidthDp = with(density) { LocalWindowInfo.current.containerSize.width.toDp().value }
    val locale = currentLocale()
    val todayLabel = stringResource(R.string.daily_today)
    val tomorrowLabel = stringResource(R.string.daily_tomorrow)

    val globalRangeC = remember(days) {
        var minC = Double.POSITIVE_INFINITY
        var maxC = Double.NEGATIVE_INFINITY
        days.forEach { d ->
            d.night?.temperature?.temperature?.inCelsius?.let {
                if (it < minC) minC = it
                if (it > maxC) maxC = it
            }
            d.day?.temperature?.temperature?.inCelsius?.let {
                if (it < minC) minC = it
                if (it > maxC) maxC = it
            }
        }
        if (minC.isFinite() && maxC.isFinite()) minC to maxC else null
    }
    val currentTempC = weather.current?.temperature?.temperature?.inCelsius

    var expanded by rememberSaveable { mutableStateOf(false) }

    val allRowModels = remember(
        days,
        location,
        context,
        temperatureUnit,
        locale,
        todayLabel,
        tomorrowLabel
    ) {
        val firstIsToday = days.firstOrNull()?.isToday(location) == true
        days.mapIndexed { offset, daily ->
            val isToday = daily.isToday(location)
            val dayLabel = when {
                isToday -> todayLabel
                offset == 1 && firstIsToday -> tomorrowLabel
                else -> daily.date.getWeek(location, context, full = true)
            }
            val lowTemp = daily.night?.temperature?.temperature
            val highTemp = daily.day?.temperature?.temperature
            val precipProb = maxOf(
                daily.day?.precipitationProbability?.total?.inPercent?.roundToInt() ?: 0,
                daily.night?.precipitationProbability?.total?.inPercent?.roundToInt() ?: 0
            )
            DailyRowUiModel(
                dateLabel = daily.date.getFormattedShortDayAndMonth(location, context),
                dayLabel = dayLabel,
                isToday = isToday,
                weatherCode = daily.day?.weatherCode ?: daily.night?.weatherCode,
                precipProb = precipProb,
                precipProbLabel = if (precipProb >= 15) "$precipProb%" else "",
                lowTempText = lowTemp?.formatValue(context, temperatureUnit, UnitWidth.NARROW) ?: "--",
                highTempText = highTemp?.formatValue(context, temperatureUnit, UnitWidth.NARROW) ?: "--",
                lowTempC = lowTemp?.inCelsius,
                highTempC = highTemp?.inCelsius
            )
        }
    }

    val rowModels = remember(allRowModels, expanded) {
        if (expanded || allRowModels.size <= 8) allRowModels else allRowModels.take(8)
    }

    val showPrecipColumn = remember(rowModels) {
        rowModels.any { it.precipProb >= 15 }
    }

    val layoutSpec = remember(
        rowModels,
        showPrecipColumn,
        windowWidthDp,
        density,
        textMeasurer,
        typography.bodyCompact,
        typography.captionTabular
    ) {
        computeDailyRowLayoutSpec(
            rows = rowModels,
            showPrecipColumn = showPrecipColumn,
            windowWidthDp = windowWidthDp,
            density = density,
            textMeasurer = textMeasurer,
            bodyCompact = typography.bodyCompact,
            captionTabular = typography.captionTabular
        )
    }

    val extraRowsReveal = remember { Animatable(if (expanded) 1f else 0f) }
    LaunchedEffect(expanded, animationsEnabled) {
        if (!expanded) {
            extraRowsReveal.snapTo(0f)
        } else if (!animationsEnabled) {
            extraRowsReveal.snapTo(1f)
        } else {
            extraRowsReveal.snapTo(0f)
            extraRowsReveal.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = 340, easing = FastOutSlowInEasing)
            )
        }
    }
    val extraRevealState: State<Float> = extraRowsReveal.asState()

    val containerModifier = if (animationsEnabled) {
        modifier.animateContentSize(
            animationSpec = spring(
                dampingRatio = Spring.DampingRatioNoBouncy,
                stiffness = Spring.StiffnessMediumLow
            )
        )
    } else {
        modifier
    }

    OriginGlassCard(
        modifier = containerModifier,
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp)
    ) {
        rowModels.forEachIndexed { offset, row ->
            DailyForecastRow(
                row = row,
                layoutSpec = layoutSpec,
                showPrecipColumn = showPrecipColumn,
                globalMinC = globalRangeC?.first,
                globalMaxC = globalRangeC?.second,
                currentTempC = currentTempC,
                resourceProvider = resourceProvider,
                dayIndex = startingIndex + offset,
                onDayClick = onDayClick,
                extraRevealIndex = if (offset >= 8 && animationsEnabled) offset - 8 else -1,
                extraRevealState = extraRevealState
            )
        }

        if (days.size > 8) {
            Spacer(modifier = Modifier.height(10.dp))
            Box(
                modifier = Modifier
                    .align(Alignment.CenterHorizontally)
                    .widthIn(min = 190.dp)
                    .clip(DailyPillShape)
                    .background(Color(0x20FFFFFF))
                    .clickable { expanded = !expanded }
                    .padding(vertical = 11.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = stringResource(if (expanded) R.string.origin_see_less else R.string.origin_see_more),
                    style = typography.bodyCompact.copy(fontSize = 14.5.sp, fontWeight = FontWeight.Medium),
                    color = colors.onGlassPrimary
                )
            }
            Spacer(modifier = Modifier.height(4.dp))
        }
    }
}

@Composable
private fun DailyForecastRow(
    row: DailyRowUiModel,
    layoutSpec: DailyRowLayoutSpec,
    showPrecipColumn: Boolean,
    globalMinC: Double?,
    globalMaxC: Double?,
    currentTempC: Double?,
    resourceProvider: ResourceProvider,
    dayIndex: Int,
    onDayClick: (Int) -> Unit,
    extraRevealIndex: Int,
    extraRevealState: State<Float>,
    modifier: Modifier = Modifier,
) {
    val colors = OriginTheme.colors
    val onRowClick = remember(onDayClick, dayIndex) {
        { onDayClick(dayIndex) }
    }
    val revealModifier = if (extraRevealIndex >= 0) {
        Modifier.graphicsLayer {
            val p = ((extraRevealState.value - extraRevealIndex * 0.06f) / 0.58f).coerceIn(0f, 1f)
            alpha = p
            translationY = (1f - p) * 10f
        }
    } else {
        Modifier
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .then(modifier)
            .then(revealModifier)
            .clickable(onClick = onRowClick)
            .padding(vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Stable left zone keeps all weather icons aligned at one X coordinate without a wide gap on short labels.
        Row(
            modifier = Modifier.width(layoutSpec.leftZoneWidth),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = row.dateLabel,
                style = layoutSpec.dateStyle,
                color = colors.onGlassPrimary,
                modifier = Modifier.width(layoutSpec.dateSlotWidth),
                maxLines = 1,
                softWrap = false
            )

            Spacer(modifier = Modifier.width(4.dp))

            Text(
                text = row.dayLabel,
                style = if (row.isToday) layoutSpec.dayTodayStyle else layoutSpec.dayRegularStyle,
                color = if (row.isToday) colors.onGlassPrimary else colors.onGlassMuted,
                modifier = Modifier.weight(1f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }

        Spacer(modifier = Modifier.width(layoutSpec.iconLeadingSpacer))

        Box(
            modifier = Modifier.width(layoutSpec.iconSlotWidth),
            contentAlignment = Alignment.Center
        ) {
            OriginWeatherIcon(
                provider = resourceProvider,
                weatherCode = row.weatherCode,
                isDaylight = true,
                size = 20.dp
            )
        }

        if (showPrecipColumn) {
            Spacer(modifier = Modifier.width(3.dp))

            Box(
                modifier = Modifier.width(layoutSpec.precipSlotWidth),
                contentAlignment = Alignment.CenterStart
            ) {
                if (row.precipProbLabel.isNotEmpty()) {
                    Text(
                        text = row.precipProbLabel,
                        style = layoutSpec.precipStyle,
                        color = colors.onGlassSecondary,
                        maxLines = 1,
                        softWrap = false
                    )
                }
            }
        }

        Spacer(modifier = Modifier.width(layoutSpec.thermalLeadingSpacer))

        Text(
            text = row.lowTempText,
            style = layoutSpec.lowTempStyle,
            color = colors.onGlassMuted,
            textAlign = TextAlign.End,
            maxLines = 1,
            softWrap = false,
            modifier = Modifier.width(layoutSpec.lowTempSlotWidth)
        )

        Spacer(modifier = Modifier.width(6.dp))

        DailyThermalRangeBar(
            globalMinC = globalMinC,
            globalMaxC = globalMaxC,
            dayMinC = row.lowTempC,
            dayMaxC = row.highTempC,
            currentTempC = if (row.isToday) currentTempC else null,
            modifier = Modifier.weight(1f)
        )

        Spacer(modifier = Modifier.width(6.dp))

        Text(
            text = row.highTempText,
            style = layoutSpec.highTempStyle,
            color = colors.onGlassPrimary,
            textAlign = TextAlign.End,
            maxLines = 1,
            softWrap = false,
            modifier = Modifier.width(layoutSpec.highTempSlotWidth)
        )
    }
}

/**
 * Computes consistent column widths across all visible rows from the active week's formatted labels
 * so icons, precipitation figures, and thermal bars align vertically while expanding the range bar.
 */
private fun computeDailyRowLayoutSpec(
    rows: List<DailyRowUiModel>,
    showPrecipColumn: Boolean,
    windowWidthDp: Float,
    density: Density,
    textMeasurer: TextMeasurer,
    bodyCompact: TextStyle,
    captionTabular: TextStyle,
): DailyRowLayoutSpec {
    val fontScale = density.fontScale.coerceIn(1f, 1.35f)
    val isCompactWidth = windowWidthDp < 384f
    val isNarrowWidth = isCompactWidth || fontScale > 1.15f
    val rowFontSize = if (isNarrowWidth) 13.5.sp else 14.sp

    val dateStyle = bodyCompact.copy(
        fontSize = rowFontSize,
        fontWeight = FontWeight.Normal,
        fontFeatureSettings = "tnum"
    )
    val dayRegularStyle = bodyCompact.copy(
        fontSize = rowFontSize,
        fontWeight = FontWeight.Normal
    )
    val dayTodayStyle = bodyCompact.copy(
        fontSize = rowFontSize,
        fontWeight = FontWeight.Medium
    )
    val lowTempStyle = dateStyle
    val highTempStyle = bodyCompact.copy(
        fontSize = rowFontSize,
        fontWeight = FontWeight.Medium,
        fontFeatureSettings = "tnum"
    )
    val precipStyle = captionTabular.copy(
        fontSize = 10.sp,
        fontFeatureSettings = "tnum"
    )

    val dateSlotWidthDp = measureMaxWidthDp(
        texts = rows.map { it.dateLabel },
        textMeasurer = textMeasurer,
        style = dateStyle,
        density = density,
        extraPadDp = 2f,
        minWidthDp = (if (isCompactWidth) 38f else 40f) * fontScale
    ).coerceAtMost(54f * fontScale)

    val lowTempSlotWidthDp = measureMaxWidthDp(
        texts = rows.map { it.lowTempText },
        textMeasurer = textMeasurer,
        style = lowTempStyle,
        density = density,
        extraPadDp = 3f,
        minWidthDp = 13f * fontScale
    )
    val highTempSlotWidthDp = measureMaxWidthDp(
        texts = rows.map { it.highTempText },
        textMeasurer = textMeasurer,
        style = highTempStyle,
        density = density,
        extraPadDp = 3f,
        minWidthDp = 14f * fontScale
    )

    val precipSlotWidthDp = if (showPrecipColumn) {
        measureMaxWidthDp(
            texts = rows.mapNotNull { row -> row.precipProbLabel.takeIf { it.isNotEmpty() } },
            textMeasurer = textMeasurer,
            style = precipStyle,
            density = density,
            extraPadDp = 1.5f,
            minWidthDp = 25f * fontScale
        )
    } else {
        0f
    }

    val iconLeadingSpacerDp = if (isCompactWidth) 4f else 6f
    val iconSlotWidthDp = 22f
    val precipBlockDp = if (showPrecipColumn) 3f + precipSlotWidthDp else 0f
    val thermalLeadingSpacerDp = if (isCompactWidth || showPrecipColumn) 8f else 10f
    val barGapDp = 6f
    val minBarWidthDp = if (isCompactWidth) 36f else 48f

    val rightMinimumDp = iconLeadingSpacerDp +
        iconSlotWidthDp +
        precipBlockDp +
        thermalLeadingSpacerDp +
        lowTempSlotWidthDp +
        barGapDp * 2f +
        minBarWidthDp +
        highTempSlotWidthDp

    val baseLeftZoneDp = when {
        windowWidthDp >= 600f -> 176f
        isCompactWidth -> 136f
        else -> 152f
    }
    val scaledLeftZoneDp = baseLeftZoneDp * fontScale.coerceAtMost(1.22f)
    // Reserve card outer (32dp) + inner (32dp) horizontal padding plus minimum thermal bar width.
    val innerCardWidthDp = (windowWidthDp.coerceAtMost(960f) - 64f).coerceAtLeast(220f)
    val maxLeftZoneDp = (innerCardWidthDp - rightMinimumDp).coerceAtLeast(108f)
    val leftZoneWidthDp = scaledLeftZoneDp.coerceAtMost(maxLeftZoneDp)

    return DailyRowLayoutSpec(
        rowFontSize = rowFontSize,
        dateSlotWidth = dateSlotWidthDp.dp,
        leftZoneWidth = leftZoneWidthDp.dp,
        iconLeadingSpacer = iconLeadingSpacerDp.dp,
        iconSlotWidth = iconSlotWidthDp.dp,
        precipSlotWidth = precipSlotWidthDp.dp,
        thermalLeadingSpacer = thermalLeadingSpacerDp.dp,
        lowTempSlotWidth = lowTempSlotWidthDp.dp,
        highTempSlotWidth = highTempSlotWidthDp.dp,
        dateStyle = dateStyle,
        dayTodayStyle = dayTodayStyle,
        dayRegularStyle = dayRegularStyle,
        precipStyle = precipStyle,
        lowTempStyle = lowTempStyle,
        highTempStyle = highTempStyle
    )
}

private fun measureMaxWidthDp(
    texts: List<String>,
    textMeasurer: TextMeasurer,
    style: TextStyle,
    density: Density,
    extraPadDp: Float,
    minWidthDp: Float,
): Float {
    var maxPx = 0
    for (text in texts) {
        if (text.isEmpty()) continue
        val widthPx = textMeasurer.measure(
            text = text,
            style = style,
            maxLines = 1,
            softWrap = false
        ).size.width
        if (widthPx > maxPx) maxPx = widthPx
    }
    val measuredDp = with(density) { maxPx.toDp().value }
    return maxOf(minWidthDp, measuredDp + extraPadDp)
}

@Composable
private fun DailyThermalRangeBar(
    globalMinC: Double?,
    globalMaxC: Double?,
    dayMinC: Double?,
    dayMaxC: Double?,
    currentTempC: Double?,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .height(12.dp)
            .drawWithCache {
                val barH = 4.5.dp.toPx()
                val barTop = (size.height - barH) * 0.5f
                val r = barH * 0.5f
                val corner = CornerRadius(r, r)
                val trackColor = Color.White.copy(alpha = 0.16f)

                var segLeft = 0f
                var segWidth = 0f
                var segBrush: Brush? = null
                var dotCenter: Offset? = null

                if (globalMinC != null && globalMaxC != null && (dayMinC != null || dayMaxC != null)) {
                    val rawLow = dayMinC ?: dayMaxC!!
                    val rawHigh = dayMaxC ?: dayMinC!!
                    val lowC = minOf(rawLow, rawHigh)
                    val highC = maxOf(rawLow, rawHigh)
                    val span = (globalMaxC - globalMinC).coerceAtLeast(1.0)
                    val startFrac = ((lowC - globalMinC) / span).toFloat().coerceIn(0f, 1f)
                    val endFrac = ((highC - globalMinC) / span).toFloat().coerceIn(startFrac, 1f)

                    val rawLeft = size.width * startFrac
                    val rawRight = size.width * endFrac
                    val minW = barH.coerceAtMost(size.width)
                    val rawW = (rawRight - rawLeft).coerceAtLeast(minW)
                    segLeft = rawLeft.coerceIn(0f, (size.width - rawW).coerceAtLeast(0f))
                    segWidth = rawW.coerceAtMost(size.width - segLeft)

                    val stops = OriginThermalPalette.temperatureRangeStops(lowC, highC, steps = 6)
                    segBrush = Brush.horizontalGradient(
                        colors = stops,
                        startX = segLeft,
                        endX = (segLeft + segWidth).coerceAtLeast(segLeft + 1f)
                    )

                    if (currentTempC != null && currentTempC.isFinite()) {
                        val clampedCurrent = currentTempC.coerceIn(lowC, highC)
                        val currFrac = ((clampedCurrent - globalMinC) / span).toFloat().coerceIn(0f, 1f)
                        val minDotX = (segLeft + r).coerceAtMost(size.width - r)
                        val maxDotX = (segLeft + segWidth - r).coerceAtLeast(minDotX)
                        val dotX = (size.width * currFrac).coerceIn(minDotX, maxDotX)
                        dotCenter = Offset(dotX, size.height * 0.5f)
                    }
                }

                val glowColor = Color.White.copy(alpha = 0.28f)
                val outlineColor = Color(0xB80F172A)
                val coreColor = Color(0xFFF8FAFC)
                val glowRadius = r * 2.15f
                val outlineRadius = r * 1.55f
                val coreRadius = r * 1.05f

                onDrawBehind {
                    drawRoundRect(
                        color = trackColor,
                        topLeft = Offset(0f, barTop),
                        size = Size(size.width, barH),
                        cornerRadius = corner
                    )
                    segBrush?.let { brush ->
                        drawRoundRect(
                            brush = brush,
                            topLeft = Offset(segLeft, barTop),
                            size = Size(segWidth, barH),
                            cornerRadius = corner
                        )
                    }
                    dotCenter?.let { center ->
                        drawCircle(color = glowColor, radius = glowRadius, center = center)
                        drawCircle(color = outlineColor, radius = outlineRadius, center = center)
                        drawCircle(color = coreColor, radius = coreRadius, center = center)
                    }
                }
            }
    )
}
