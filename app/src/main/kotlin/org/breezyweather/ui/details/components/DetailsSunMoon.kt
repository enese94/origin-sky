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

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import org.breezyweather.ui.theme.originos.LocalIsOriginAtmosphericSurface
import org.breezyweather.ui.theme.originos.OriginTheme
import org.breezyweather.ui.theme.originos.originBottomGestureEdgeFade
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.colorResource
import androidx.compose.ui.res.dimensionResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.font.FontStyle
import androidx.core.content.ContextCompat
import breezyweather.domain.location.model.Location
import breezyweather.domain.weather.model.Astro
import breezyweather.domain.weather.model.Daily
import breezyweather.domain.weather.model.MoonPhase
import com.patrykandpatrick.vico.compose.cartesian.data.CartesianChartModelProducer
import com.patrykandpatrick.vico.compose.cartesian.data.CartesianValueFormatter
import com.patrykandpatrick.vico.compose.cartesian.data.lineModel
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.ImmutableMap
import kotlinx.collections.immutable.persistentListOf
import kotlinx.collections.immutable.toImmutableMap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.breezyweather.BreezyWeather
import org.breezyweather.R
import org.breezyweather.common.extensions.currentLocale
import org.breezyweather.common.extensions.formatTimeCompose
import org.breezyweather.common.extensions.is12Hour
import org.breezyweather.common.extensions.getFormattedDate
import org.breezyweather.common.extensions.getFormattedTime
import org.breezyweather.common.extensions.getThemeColor
import org.breezyweather.common.extensions.toCalendarWithTimeZone
import org.breezyweather.common.extensions.toDate
import org.breezyweather.common.extensions.toTimezoneSpecificHour
import org.breezyweather.domain.weather.model.getDescription
import org.breezyweather.ui.common.charts.compose.EphemerisChart
import org.breezyweather.ui.common.widgets.Material3ExpressiveCardListItem
import org.breezyweather.ui.common.widgets.defaultCardListItemElevation
import org.breezyweather.ui.theme.weatherView.materialWeatherView.WeatherThemeColors
import org.breezyweather.unit.formatting.UnitWidth
import org.breezyweather.unit.temperature.TemperatureUnit
import org.shredzone.commons.suncalc.MoonPosition
import org.shredzone.commons.suncalc.SunPosition
import java.util.Calendar
import java.util.Date
import kotlin.math.cos
import kotlin.math.sin
import kotlin.time.DurationUnit

@Composable
fun DetailsSunMoon(
    location: Location,
    today: Daily,
    sunTimes: ImmutableList<Astro>,
    moonTimes: ImmutableList<Astro>,
    modifier: Modifier = Modifier,
    bottomContentPadding: Dp = 0.dp,
) {
    val hasAstroChart = today.sun?.isValid == true || today.moon?.isValid == true
    val startingDate = remember(today, location.timeZone) {
        today.date.toTimezoneSpecificHour(location.timeZone)
    }
    val endingDate = remember(today, location.timeZone) {
        today.date.toCalendarWithTimeZone(location.timeZone).apply {
            add(Calendar.DAY_OF_MONTH, 1)
        }.time.toTimezoneSpecificHour(location.timeZone, 0)
    }
    val hasMoonSeries = remember(moonTimes) {
        moonTimes.any { it.riseDate != null } && moonTimes.any { it.setDate != null }
    }
    val modelProducer = remember { CartesianChartModelProducer() }
    val chartAnimTracker = rememberChartAnimationTracker()

    LaunchedEffect(hasAstroChart, today, sunTimes, moonTimes, location) {
        if (hasAstroChart) {
            val (mappedSunValues, mappedMoonValues) = withContext(Dispatchers.Default) {
                val sun = getMappedAstroValues(location, sunTimes, isSun = true, startingDate, endingDate)
                val moon = getMappedAstroValues(location, moonTimes, isSun = false, startingDate, endingDate)
                sun to moon
            }
            modelProducer.runTransaction {
                lineModel {
                    if (mappedMoonValues.isNotEmpty()) {
                        series(
                            x = mappedMoonValues.keys,
                            y = mappedMoonValues.values
                        )
                    }
                    if (mappedSunValues.isNotEmpty()) {
                        series(
                            x = mappedSunValues.keys,
                            y = mappedSunValues.values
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
        if (hasAstroChart) {
            item(key = "ephemeris_chart", contentType = "chart") {
                EphemerisChart(
                    location = location,
                    modelProducer = modelProducer,
                    startingDate = startingDate,
                    endingDate = endingDate,
                    hasMoonSeries = hasMoonSeries,
                    animateIn = consumeChartAnimateIn(chartAnimTracker)
                )
            }
        }
        item(key = "ephemeris_card", contentType = "ephemeris_card") {
            if (today.sun?.isValid == true || today.moon?.isValid == true || today.moonPhase?.isValid == true) {
                Spacer(modifier = Modifier.height(dimensionResource(R.dimen.normal_margin)))
                Material3ExpressiveCardListItem(
                    elevation = defaultCardListItemElevation,
                    isFirst = true,
                    isLast = true
                ) {
                    if (today.sun?.isValid == true) {
                        DailySun(location, today.sun!!)
                    }
                    if (today.twilight?.isValid == true) {
                        DailyTwilight(location, today.twilight!!)
                    }
                    if (today.moon?.isValid == true) {
                        DailyMoon(location, today.moon!!)
                    }
                    if (today.moonPhase?.isValid == true) {
                        DailyMoonPhase(today.moonPhase!!)
                    }
                }
            } else {
                Text(
                    text = stringResource(R.string.chart_no_daily_data),
                    fontStyle = FontStyle.Italic,
                    modifier = Modifier.padding(dimensionResource(R.dimen.normal_margin))
                )
            }
        }
        item(key = "ephemeris_about_spacer", contentType = "spacer") {
            Spacer(modifier = Modifier.height(dimensionResource(R.dimen.normal_margin)))
        }
        item(key = "ephemeris_about_header", contentType = "section_header") {
            DetailsSectionHeader(stringResource(R.string.ephemeris_about))
        }
        item(key = "ephemeris_about_card", contentType = "card_text") {
            DetailsCardText(
                stringResource(R.string.ephemeris_about_rise) +
                    " " +
                    stringResource(R.string.ephemeris_about_set) +
                    "\n\n" +
                    stringResource(R.string.ephemeris_about_dawn) +
                    " " +
                    stringResource(R.string.ephemeris_about_dusk)
            )
        }
        bottomDetailsInset()
    }
}

@Composable
fun EphemerisChart(
    location: Location,
    modelProducer: CartesianChartModelProducer,
    startingDate: Date,
    endingDate: Date,
    hasMoonSeries: Boolean,
    animateIn: Boolean = true,
) {
    val context = LocalContext.current
    val locale = currentLocale()

    val endAxisValueFormatter = remember(context, locale) {
        CartesianValueFormatter { _, value, _ ->
            TemperatureUnit.CELSIUS.format(
                context = context,
                value = value,
                valueWidth = UnitWidth.NARROW,
                unitWidth = UnitWidth.NARROW,
                locale = locale
            )
        }
    }
    val lineColors = remember(hasMoonSeries) {
        if (hasMoonSeries) {
            persistentListOf(
                WeatherThemeColors.getBrighterColor(WeatherThemeColors.MOON_THEME_COLOR), // Moon
                WeatherThemeColors.SUN_THEME_COLOR // Sun
            )
        } else {
            persistentListOf(
                WeatherThemeColors.SUN_THEME_COLOR // Sun
            )
        }
    }

    EphemerisChart(
        location = location,
        modelProducer = modelProducer,
        endAxisValueFormatter = endAxisValueFormatter,
        lineColors = lineColors,
        startingDate = startingDate.time,
        endingDate = endingDate.time,
        animateIn = animateIn
    )
}

internal fun getMappedAstroValues(
    location: Location,
    astro: List<Astro>,
    isSun: Boolean,
    startingDate: Date,
    endingDate: Date,
): ImmutableMap<Long, Double> {
    return buildMap {
        val riseTimes = mutableListOf<Long>()
        val setTimes = mutableListOf<Long>()
        var riseCounter = 0
        var setCounter = 0
        var noon: Long
        var nadir: Long
        var halfUp: Long
        var halfDown: Long
        var altitude: Double
        astro.forEach {
            if (it.riseDate != null) {
                riseTimes.add(it.riseDate!!.time)
            }
            if (it.setDate != null) {
                setTimes.add(it.setDate!!.time)
            }
        }

        // Bookend the riseTimes and setTimes with an extra cycle on each end
        // so the charts on the first and the last day look complete
        if (riseTimes.size > 1 && setTimes.size > 1) {
            riseTimes.add(0, riseTimes[0] - (riseTimes[1] - riseTimes[0]))
            setTimes.add(0, setTimes[0] - (setTimes[1] - setTimes[0]))
            riseTimes.add(
                riseTimes[riseTimes.lastIndex] + (riseTimes[riseTimes.lastIndex] - riseTimes[riseTimes.lastIndex - 1])
            )
            setTimes.add(
                setTimes[setTimes.lastIndex] + (setTimes[setTimes.lastIndex] - setTimes[setTimes.lastIndex - 1])
            )
        }

        // Seek last rise/set prior to startingDate to be the starting counter,
        // so we don't waste computation on noons and nadirs that won't show on the chart
        while (riseCounter < riseTimes.size && riseTimes[riseCounter] < startingDate.time) {
            riseCounter++
        }
        if (riseCounter > 0) {
            riseCounter--
        }
        while (setCounter < setTimes.size && setTimes[setCounter] < startingDate.time) {
            setCounter++
        }
        if (setCounter > 0) {
            setCounter--
        }

        // Seek the first rise/set after endingDate to be the ending counter,
        // so we don't waste computation on noons and nadirs that won't show on the chart
        var riseCounterLimit: Int = riseTimes.lastIndex
        var setCounterLimit: Int = setTimes.lastIndex
        while (riseCounterLimit >= 0 && riseTimes[riseCounterLimit] > endingDate.time) {
            riseCounterLimit--
        }
        if (riseCounterLimit < riseTimes.lastIndex) {
            riseCounterLimit++
        }
        while (setCounterLimit >= 0 && setTimes[setCounterLimit] > endingDate.time) {
            setCounterLimit--
        }
        if (setCounterLimit < setTimes.lastIndex) {
            setCounterLimit++
        }

        // loop within our set boundary of rise and set times
        while (riseCounter <= riseCounterLimit && setCounter <= setCounterLimit) {
            if (riseTimes[riseCounter] < setTimes[setCounter]) {
                // calculate noon
                halfUp = setTimes[setCounter].minus(riseTimes[riseCounter]).div(2)
                noon = riseTimes[riseCounter].plus(halfUp)
                altitude = getAltitude(location, noon.toDate(), isSun)
                put(noon, altitude)
                riseCounter++
            } else {
                // calculate nadir
                halfDown = riseTimes[riseCounter].minus(setTimes[setCounter]).div(2)
                nadir = setTimes[setCounter].plus(halfDown)
                altitude = getAltitude(location, nadir.toDate(), isSun)
                put(nadir, altitude)
                setCounter++
            }
        }
    }.toImmutableMap()
}

private fun getAltitude(
    location: Location,
    date: Date,
    isSun: Boolean,
): Double {
    return if (isSun) {
        SunPosition.compute().on(date).at(location.latitude, location.longitude).execute().altitude
    } else {
        MoonPosition.compute().on(date).at(location.latitude, location.longitude).execute().altitude
    }
}

@Composable
fun DailySun(
    location: Location,
    sun: Astro,
    modifier: Modifier = Modifier,
) {
    val locale = currentLocale()
    val is12Hour = is12Hour()
    val sunriseTime = sun.riseDate?.getFormattedTime(location, locale, is12Hour)
    val sunsetTime = sun.setDate?.getFormattedTime(location, locale, is12Hour)
    val isOrigin = LocalIsOriginAtmosphericSurface.current
    val itemColors = if (isOrigin) {
        ListItemDefaults.colors(
            containerColor = Color.Transparent,
            headlineColor = OriginTheme.colors.onGlassPrimary
        )
    } else {
        ListItemDefaults.colors()
    }

    // Pre-compute semantic strings to avoid @Composable calls in clearAndSetSemantics
    val ephemerisSunriseAt = stringResource(R.string.ephemeris_sunrise_at)
    val ephemerisSunsetAt = stringResource(R.string.ephemeris_sunset_at)
    val localeSeparator = stringResource(org.breezyweather.unit.R.string.locale_separator)
    val sunshineDuration = stringResource(R.string.sunshine_duration)
    val durationDesc = sun.duration?.let { it.formatTimeCompose(
        locale = locale,
        smallestUnit = DurationUnit.MINUTES,
        unitWidth = UnitWidth.LONG
    ) }

    ListItem(
        colors = itemColors,
        leadingContent = {
            Image(
                painter = painterResource(R.drawable.weather_clear_day_mini_xml),
                contentDescription = null,
                colorFilter = ColorFilter.tint(
                    if (isOrigin) OriginTheme.colors.accentSecondary else colorResource(R.color.colorTextContent)
                )
            )
        },
        headlineContent = {
            Text(
                text = if (!isOrigin && BreezyWeather.instance.debugMode) {
                    (
                        sun.riseDate?.getFormattedDate("yyyy-MM-dd HH:mm", location, locale)
                            ?: stringResource(R.string.null_data_text)
                        ) +
                        "↑ / " +
                        (
                            sun.setDate?.getFormattedDate("yyyy-MM-dd HH:mm", location, locale)
                                ?: stringResource(R.string.null_data_text)
                            ) +
                        "↓" +
                        (sun.duration?.let { " / " + it.formatTimeCompose(locale) } ?: "")
                } else {
                    (
                        sunriseTime ?: stringResource(R.string.null_data_text)
                        ) +
                        " ↑  ·  " +
                        (
                            sunsetTime ?: stringResource(R.string.null_data_text)
                            ) +
                        " ↓" +
                        (sun.duration?.let { "  ·  " + it.formatTimeCompose(locale) } ?: "")
                },
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
        },
        tonalElevation = defaultCardListItemElevation,
        modifier = modifier
            .clearAndSetSemantics {
                val talkBackBuilder = StringBuilder()
                if (sunriseTime != null) {
                    talkBackBuilder.append(String.format(ephemerisSunriseAt, sunriseTime))
                }
                if (sunsetTime != null) {
                    if (talkBackBuilder.toString().isNotEmpty()) {
                        talkBackBuilder.append(localeSeparator)
                    }
                    talkBackBuilder.append(String.format(ephemerisSunsetAt, sunsetTime))
                }
                durationDesc?.let {
                    if (talkBackBuilder.toString().isNotEmpty()) {
                        talkBackBuilder.append(localeSeparator)
                    }
                    talkBackBuilder.append(sunshineDuration)
                    talkBackBuilder.append(it)
                }
                contentDescription = talkBackBuilder.toString()
            }
    )
}

@Composable
fun DailyTwilight(
    location: Location,
    twilight: Astro,
    modifier: Modifier = Modifier,
) {
    val locale = currentLocale()
    val is12Hour = is12Hour()
    val dawn = twilight.riseDate?.getFormattedTime(location, locale, is12Hour)
    val dusk = twilight.setDate?.getFormattedTime(location, locale, is12Hour)
    val isOrigin = LocalIsOriginAtmosphericSurface.current
    val itemColors = if (isOrigin) {
        ListItemDefaults.colors(
            containerColor = Color.Transparent,
            headlineColor = OriginTheme.colors.onGlassPrimary
        )
    } else {
        ListItemDefaults.colors()
    }

    // Pre-compute semantic strings to avoid @Composable calls in clearAndSetSemantics
    val ephemerisDawnAt = stringResource(R.string.ephemeris_dawn_at)
    val ephemerisDuskAt = stringResource(R.string.ephemeris_dusk_at)
    val localeSeparator = stringResource(org.breezyweather.unit.R.string.locale_separator)

    ListItem(
        colors = itemColors,
        leadingContent = {
            Image(
                painter = painterResource(R.drawable.ic_twilight),
                contentDescription = null,
                colorFilter = ColorFilter.tint(
                    if (isOrigin) OriginTheme.colors.onGlassSecondary else colorResource(R.color.colorTextContent)
                )
            )
        },
        headlineContent = {
            Text(
                text = if (!isOrigin && BreezyWeather.instance.debugMode) {
                    (
                        twilight.riseDate?.getFormattedDate("yyyy-MM-dd HH:mm", location, locale)
                            ?: stringResource(R.string.null_data_text)
                        ) +
                        "↑ / " +
                        (
                            twilight.setDate?.getFormattedDate("yyyy-MM-dd HH:mm", location, locale)
                                ?: stringResource(R.string.null_data_text)
                            ) +
                        "↓"
                } else {
                    (
                        dawn ?: stringResource(R.string.null_data_text)
                        ) +
                        " ↑  ·  " +
                        (
                            dusk ?: stringResource(R.string.null_data_text)
                            ) +
                        " ↓"
                },
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
        },
        tonalElevation = defaultCardListItemElevation,
        modifier = modifier
            .clearAndSetSemantics {
                val talkBackBuilder = StringBuilder()
                if (dawn != null) {
                    talkBackBuilder.append(String.format(ephemerisDawnAt, dawn))
                }
                if (dusk != null) {
                    if (talkBackBuilder.toString().isNotEmpty()) {
                        talkBackBuilder.append(localeSeparator)
                    }
                    talkBackBuilder.append(String.format(ephemerisDuskAt, dusk))
                }
                contentDescription = talkBackBuilder.toString()
            }
    )
}

@Composable
fun DailyMoon(
    location: Location,
    moon: Astro,
    modifier: Modifier = Modifier,
) {
    val locale = currentLocale()
    val is12Hour = is12Hour()
    val moonriseTime = moon.riseDate?.getFormattedTime(location, locale, is12Hour)
    val moonsetTime = moon.setDate?.getFormattedTime(location, locale, is12Hour)
    val isOrigin = LocalIsOriginAtmosphericSurface.current
    val itemColors = if (isOrigin) {
        ListItemDefaults.colors(
            containerColor = Color.Transparent,
            headlineColor = OriginTheme.colors.onGlassPrimary
        )
    } else {
        ListItemDefaults.colors()
    }

    // Pre-compute semantic strings to avoid @Composable calls in clearAndSetSemantics
    val ephemerisMoonriseAt = stringResource(R.string.ephemeris_moonrise_at)
    val ephemerisMoonsetAt = stringResource(R.string.ephemeris_moonset_at)
    val localeSeparator = stringResource(org.breezyweather.unit.R.string.locale_separator)

    ListItem(
        colors = itemColors,
        leadingContent = {
            Image(
                painter = painterResource(R.drawable.weather_clear_night_mini_xml),
                contentDescription = null,
                colorFilter = ColorFilter.tint(
                    if (isOrigin) OriginTheme.colors.accentPrimary else colorResource(R.color.colorTextContent)
                )
            )
        },
        headlineContent = {
            Text(
                text = if (!isOrigin && BreezyWeather.instance.debugMode) {
                    (
                        moon.riseDate?.getFormattedDate("yyyy-MM-dd HH:mm", location, locale)
                            ?: stringResource(R.string.null_data_text)
                        ) +
                        "↑ / " +
                        (
                            moon.setDate?.getFormattedDate("yyyy-MM-dd HH:mm", location, locale)
                                ?: stringResource(R.string.null_data_text)
                            ) +
                        "↓"
                } else {
                    (
                        moonriseTime ?: stringResource(R.string.null_data_text)
                        ) +
                        " ↑  ·  " +
                        (
                            moonsetTime ?: stringResource(R.string.null_data_text)
                            ) +
                        " ↓"
                },
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
        },
        tonalElevation = defaultCardListItemElevation,
        modifier = modifier
            .clearAndSetSemantics {
                val talkBackBuilder = StringBuilder()
                if (moonriseTime != null) {
                    talkBackBuilder.append(String.format(ephemerisMoonriseAt, moonriseTime))
                }
                if (moonsetTime != null) {
                    if (talkBackBuilder.toString().isNotEmpty()) {
                        talkBackBuilder.append(localeSeparator)
                    }
                    talkBackBuilder.append(String.format(ephemerisMoonsetAt, moonsetTime))
                }
                contentDescription = talkBackBuilder.toString()
            }
    )
}

@Composable
fun DailyMoonPhase(
    moonPhase: MoonPhase,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val isOrigin = LocalIsOriginAtmosphericSurface.current
    val itemColors = if (isOrigin) {
        ListItemDefaults.colors(
            containerColor = Color.Transparent,
            headlineColor = OriginTheme.colors.onGlassPrimary
        )
    } else {
        ListItemDefaults.colors()
    }
    val lightColor = remember(context) {
        Color(ContextCompat.getColor(context, R.color.colorTextLight2nd))
    }
    val darkColor = remember(context) {
        Color(ContextCompat.getColor(context, R.color.colorTextDark2nd))
    }
    val strokeColor = remember(context) {
        Color(context.getThemeColor(R.attr.colorBodyText))
    }
    val description = remember(moonPhase, context) {
        moonPhase.getDescription(context) ?: ""
    }
    val surfaceAngle = remember(moonPhase.angle) {
        val raw = moonPhase.angle!!.toFloat()
        if (raw >= 360f) raw % 360f else raw
    }
    ListItem(
        colors = itemColors,
        leadingContent = {
            Canvas(
                modifier = Modifier.size(dimensionResource(R.dimen.material_icon_size))
            ) {
                val pad = 4.dp.toPx().toInt().toFloat()
                val lineWidth = 1.dp.toPx()
                val left = pad
                val top = pad
                val bgWidth = (size.width - pad * 2f).coerceAtLeast(0f)
                val bgHeight = (size.height - pad * 2f).coerceAtLeast(0f)
                val centerX = left + bgWidth / 2f
                val centerY = top + bgHeight / 2f
                val radius = bgWidth / 2f
                val bgTopLeft = Offset(left, top)
                val bgSize = Size(bgWidth, bgHeight)
                val center = Offset(centerX, centerY)

                when {
                    surfaceAngle == 0f -> {
                        drawCircle(color = darkColor, radius = radius, center = center)
                    }
                    surfaceAngle < 90f -> {
                        drawCircle(color = lightColor, radius = radius, center = center)
                        drawArc(darkColor, 90f, 180f, true, topLeft = bgTopLeft, size = bgSize)
                        val halfWidth = (radius * cos(Math.toRadians(surfaceAngle.toDouble()))).toFloat()
                        drawArc(
                            darkColor,
                            270f,
                            180f,
                            true,
                            topLeft = Offset(centerX - halfWidth, top),
                            size = Size(halfWidth * 2f, bgHeight)
                        )
                    }
                    surfaceAngle == 90f -> {
                        drawCircle(color = darkColor, radius = radius, center = center)
                        drawArc(lightColor, 270f, 180f, true, topLeft = bgTopLeft, size = bgSize)
                    }
                    surfaceAngle < 180f -> {
                        drawCircle(color = darkColor, radius = radius, center = center)
                        drawArc(lightColor, 270f, 180f, true, topLeft = bgTopLeft, size = bgSize)
                        val halfWidth = (radius * sin(Math.toRadians((surfaceAngle - 90f).toDouble()))).toFloat()
                        drawArc(
                            lightColor,
                            90f,
                            180f,
                            true,
                            topLeft = Offset(centerX - halfWidth, top),
                            size = Size(halfWidth * 2f, bgHeight)
                        )
                    }
                    surfaceAngle == 180f -> {
                        drawCircle(color = lightColor, radius = radius, center = center)
                    }
                    surfaceAngle < 270f -> {
                        drawCircle(color = darkColor, radius = radius, center = center)
                        drawArc(lightColor, 90f, 180f, true, topLeft = bgTopLeft, size = bgSize)
                        val halfWidth = (radius * cos(Math.toRadians((surfaceAngle - 180f).toDouble()))).toFloat()
                        drawArc(
                            lightColor,
                            270f,
                            180f,
                            true,
                            topLeft = Offset(centerX - halfWidth, top),
                            size = Size(halfWidth * 2f, bgHeight)
                        )
                    }
                    surfaceAngle == 270f -> {
                        drawCircle(color = darkColor, radius = radius, center = center)
                        drawArc(lightColor, 90f, 180f, true, topLeft = bgTopLeft, size = bgSize)
                    }
                    else -> {
                        drawCircle(color = lightColor, radius = radius, center = center)
                        drawArc(darkColor, 270f, 180f, true, topLeft = bgTopLeft, size = bgSize)
                        val halfWidth = (radius * cos(Math.toRadians((360f - surfaceAngle).toDouble()))).toFloat()
                        drawArc(
                            darkColor,
                            90f,
                            180f,
                            true,
                            topLeft = Offset(centerX - halfWidth, top),
                            size = Size(halfWidth * 2f, bgHeight)
                        )
                    }
                }

                if (surfaceAngle < 90f || surfaceAngle > 270f) {
                    drawLine(
                        color = darkColor,
                        start = Offset(centerX, top),
                        end = Offset(centerX, top + bgHeight),
                        strokeWidth = lineWidth,
                        cap = StrokeCap.Round
                    )
                } else if (surfaceAngle > 90f && surfaceAngle < 270f) {
                    drawLine(
                        color = lightColor,
                        start = Offset(centerX, top),
                        end = Offset(centerX, top + bgHeight),
                        strokeWidth = lineWidth,
                        cap = StrokeCap.Round
                    )
                }
                drawCircle(
                    color = strokeColor,
                    radius = radius,
                    center = center,
                    style = Stroke(width = lineWidth, cap = StrokeCap.Round)
                )
            }
        },
        headlineContent = {
            Text(
                text = description,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
        },
        tonalElevation = defaultCardListItemElevation,
        modifier = modifier
    )
}
