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

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.PowerManager
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Air
import androidx.compose.material.icons.outlined.Bedtime
import androidx.compose.material.icons.outlined.BlurOn
import androidx.compose.material.icons.outlined.CompareArrows
import androidx.compose.material.icons.outlined.Compress
import androidx.compose.material.icons.outlined.DeviceThermostat
import androidx.compose.material.icons.outlined.Eco
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.WaterDrop
import androidx.compose.material.icons.outlined.WbSunny
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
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
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.Observer
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import breezyweather.domain.location.model.Location
import kotlinx.coroutines.delay
import org.breezyweather.R
import org.breezyweather.common.bus.EventBus
import org.breezyweather.common.extensions.currentLocale
import org.breezyweather.common.extensions.formatMeasure
import org.breezyweather.common.extensions.formatValue
import org.breezyweather.common.extensions.getCalendarMonth
import org.breezyweather.common.extensions.getDescriptionCompose
import org.breezyweather.common.extensions.getFormattedTime
import org.breezyweather.common.extensions.getHourIn24Format
import org.breezyweather.common.extensions.getVisibilityDescription
import org.breezyweather.common.extensions.is12Hour
import org.breezyweather.common.extensions.isMotionReduced
import org.breezyweather.common.extensions.powerManager
import org.breezyweather.common.extensions.toCalendarWithTimeZone
import org.breezyweather.domain.settings.SettingsChangedMessage
import org.breezyweather.domain.settings.SettingsManager
import org.breezyweather.domain.weather.index.PollenIndex
import org.breezyweather.domain.weather.model.getConcentration
import org.breezyweather.domain.weather.model.getDescription
import org.breezyweather.domain.weather.model.getDirection
import org.breezyweather.domain.weather.model.getIndex
import org.breezyweather.domain.weather.model.getIndexName
import org.breezyweather.domain.weather.model.getLevel
import org.breezyweather.domain.weather.model.getName
import org.breezyweather.domain.weather.model.getPollenWithMaxIndex
import org.breezyweather.domain.weather.model.getRiseProgress
import org.breezyweather.domain.weather.model.getUVColor
import org.breezyweather.domain.weather.model.validAirQuality
import org.breezyweather.domain.weather.model.validPollutants
import org.breezyweather.domain.weather.originos.PressureTrend
import org.breezyweather.domain.weather.originos.YesterdayComparisonHelper
import org.breezyweather.ui.theme.originos.LocalOriginAnimationsEnabled
import org.breezyweather.ui.theme.originos.OriginTheme
import org.breezyweather.ui.theme.originos.OriginThermalPalette
import org.breezyweather.ui.theme.originos.components.OriginGlassCard
import org.breezyweather.ui.theme.originos.components.OriginSectionHeader
import org.breezyweather.unit.formatting.UnitWidth
import org.breezyweather.unit.temperature.Temperature.Companion.deciCelsius
import org.breezyweather.unit.temperature.TemperatureUnit
import java.util.Calendar
import java.util.Date
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

private val AQI_SCALE_COLORS = listOf(
    Color(0xFF34D399),
    Color(0xFFFBBF24),
    Color(0xFFFB923C),
    Color(0xFFF87171),
    Color(0xFFC084FC),
    Color(0xFF9F1239)
)

private val UV_SCALE_COLORS = listOf(
    Color(0xFF34D399),
    Color(0xFFFBBF24),
    Color(0xFFFB923C),
    Color(0xFFF87171),
    Color(0xFFC084FC)
)

private val PollutantChipShape = RoundedCornerShape(12.dp)
private val BentoPillShape = RoundedCornerShape(999.dp)
private val PressureArrowBadgeShape = RoundedCornerShape(9.dp)

/**
 * Reads the hoisted OriginOS animations-enabled state provided by [org.breezyweather.ui.theme.originos.OriginWeatherTheme]
 * so scrolling cards share a single observer instead of registering per-card receivers.
 */
@Composable
internal fun rememberOriginAnimationsEnabled(): Boolean = LocalOriginAnimationsEnabled.current

/**
 * One-shot entry progress [State] (`0f` -> `1f`) keyed by [key] and [animationsEnabled].
 * Read its `.value` strictly inside draw or `graphicsLayer` lambdas to avoid recompositions.
 */
@Composable
internal fun rememberOriginEntryProgressState(
    key: Any?,
    animationsEnabled: Boolean,
    durationMillis: Int = 620,
): State<Float> {
    val progress = remember(key, animationsEnabled) {
        Animatable(if (animationsEnabled) 0f else 1f)
    }
    LaunchedEffect(key, animationsEnabled) {
        if (!animationsEnabled) {
            if (progress.value != 1f) progress.snapTo(1f)
        } else {
            progress.snapTo(0f)
            progress.animateTo(
                targetValue = 1f,
                animationSpec = tween(
                    durationMillis = durationMillis,
                    easing = FastOutSlowInEasing
                )
            )
        }
    }
    return progress.asState()
}

@Composable
private fun OriginChromaticScaleBar(
    fraction: Float,
    gradientColors: List<Color>,
    entryState: State<Float>,
    modifier: Modifier = Modifier,
    barHeight: Dp = 6.dp,
) {
    val clampedFraction = fraction.coerceIn(0f, 1f)
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(barHeight)
            .drawWithCache {
                val r = size.height / 2f
                val corner = CornerRadius(r, r)
                val barBrush = Brush.horizontalGradient(colors = gradientColors)
                val haloColor = Color(0x660F172A)
                val dotColor = Color(0xFFF8FAFC)
                val haloRadius = r * 1.65f
                val dotRadius = r * 1.2f

                onDrawBehind {
                    drawRoundRect(
                        brush = barBrush,
                        size = size,
                        cornerRadius = corner
                    )
                    val animatedFrac = (clampedFraction * entryState.value).coerceIn(0f, 1f)
                    val markerX = (size.width * animatedFrac).coerceIn(r, (size.width - r).coerceAtLeast(r))
                    val center = Offset(markerX, size.height * 0.5f)
                    drawCircle(color = haloColor, radius = haloRadius, center = center)
                    drawCircle(color = dotColor, radius = dotRadius, center = center)
                }
            }
    )
}

@Composable
fun OriginAirQualityCard(
    location: Location,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val locale = currentLocale()
    val weather = location.weather ?: return
    val aqi = weather.validAirQuality ?: return
    val score = aqi.getIndex() ?: return
    val level = remember(aqi, locale, context) { aqi.getName(context) ?: "" }
    val desc = remember(aqi, locale, context) { aqi.getDescription(context) ?: "" }
    val colors = OriginTheme.colors
    val typography = OriginTheme.typography
    val animationsEnabled = rememberOriginAnimationsEnabled()
    val entryState = rememberOriginEntryProgressState(location.formattedId, animationsEnabled)

    OriginGlassCard(
        modifier = modifier,
        contentPadding = PaddingValues(20.dp),
        onClick = onClick
    ) {
        OriginSectionHeader(
            title = stringResource(R.string.air_quality),
            imageVector = Icons.Outlined.BlurOn
        )
        Spacer(modifier = Modifier.height(10.dp))
        Row(
            verticalAlignment = Alignment.Bottom,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = score.toString(),
                style = typography.metricValueLarge,
                color = colors.onGlassPrimary
            )
            Text(
                text = level,
                style = typography.bodyCompact.copy(fontSize = 16.sp, fontWeight = FontWeight.SemiBold),
                color = colors.onGlassPrimary,
                modifier = Modifier.padding(bottom = 5.dp)
            )
        }
        Spacer(modifier = Modifier.height(10.dp))

        OriginChromaticScaleBar(
            fraction = (score / 250f).coerceIn(0f, 1f),
            gradientColors = AQI_SCALE_COLORS,
            entryState = entryState,
            barHeight = 8.dp
        )

        if (desc.isNotBlank()) {
            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = desc,
                style = typography.bodyCompact.copy(fontSize = 13.sp),
                color = colors.onGlassSecondary,
                maxLines = 4,
                overflow = TextOverflow.Ellipsis
            )
        }

        val topPollutants = remember(aqi) { aqi.validPollutants.take(4) }
        if (topPollutants.isNotEmpty()) {
            Spacer(modifier = Modifier.height(10.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                topPollutants.forEach { pollutant ->
                    val conc = aqi.getConcentration(pollutant)
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .clip(PollutantChipShape)
                            .background(colors.glassSurfaceElevated.copy(alpha = 0.5f))
                            .padding(horizontal = 8.dp, vertical = 6.dp)
                    ) {
                        Text(
                            text = stringResource(pollutant.shortName),
                            style = typography.captionTabular.copy(fontSize = 10.sp),
                            color = colors.onGlassMuted,
                            maxLines = 1
                        )
                        Text(
                            text = conc?.roundToInt()?.toString() ?: "--",
                            style = typography.captionTabular.copy(fontSize = 13.sp, fontWeight = FontWeight.SemiBold),
                            color = colors.onGlassPrimary,
                            maxLines = 1
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun OriginWindCard(
    location: Location,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val locale = currentLocale()
    val wind = location.weather?.current?.wind ?: return
    if (!wind.isValid) return
    val colors = OriginTheme.colors
    val typography = OriginTheme.typography
    val animationsEnabled = rememberOriginAnimationsEnabled()
    val beaufortText = remember(wind.speed, locale, context) {
        wind.speed?.inBeaufort?.toString() ?: wind.speed?.formatValue(context, UnitWidth.NARROW) ?: "--"
    }
    val dirLabel = remember(wind, locale, context) { wind.getDirection(context, short = true) ?: "" }

    val animatedDegreeState = animateFloatAsState(
        targetValue = (wind.degree?.takeIf { it >= 0.0 } ?: 0.0).toFloat(),
        animationSpec = if (animationsEnabled) {
            spring(
                dampingRatio = Spring.DampingRatioMediumBouncy,
                stiffness = Spring.StiffnessLow
            )
        } else {
            snap()
        },
        label = "windCompassDegree"
    )

    OriginGlassCard(
        modifier = modifier.heightIn(min = 188.dp),
        contentPadding = PaddingValues(18.dp),
        onClick = onClick
    ) {
        OriginSectionHeader(
            title = if (dirLabel.isNotBlank()) {
                stringResource(R.string.origin_wind_force_header, dirLabel)
            } else {
                stringResource(R.string.wind)
            },
            imageVector = Icons.Outlined.Air
        )
        Spacer(modifier = Modifier.height(10.dp))
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(118.dp),
            contentAlignment = Alignment.Center
        ) {
            Box(
                modifier = Modifier.size(114.dp),
                contentAlignment = Alignment.Center
            ) {
                val compassColor = colors.onGlassSecondary
                val primaryColor = colors.onGlassPrimary
                val hasWindDegree = wind.degree != null && wind.degree!! >= 0.0
                val compassNorth = stringResource(R.string.origin_compass_north)
                val compassSouth = stringResource(R.string.origin_compass_south)
                val compassEast = stringResource(R.string.origin_compass_east)
                val compassWest = stringResource(R.string.origin_compass_west)
                Box(
                    modifier = Modifier
                        .matchParentSize()
                        .drawWithCache {
                            val center = Offset(size.width * 0.5f, size.height * 0.5f)
                            val radius = size.minDimension * 0.46f

                            val majorTicksPath = Path()
                            val minorTicksPath = Path()
                            for (deg in 0 until 360 step 6) {
                                val rad = (deg - 90.0) * PI / 180.0
                                val isMajor = deg % 90 == 0
                                val inner = if (isMajor) radius - 5.dp.toPx() else radius - 3.dp.toPx()
                                val sx = center.x + (inner * cos(rad)).toFloat()
                                val sy = center.y + (inner * sin(rad)).toFloat()
                                val ex = center.x + (radius * cos(rad)).toFloat()
                                val ey = center.y + (radius * sin(rad)).toFloat()
                                val targetPath = if (isMajor) majorTicksPath else minorTicksPath
                                targetPath.moveTo(sx, sy)
                                targetPath.lineTo(ex, ey)
                            }
                            val majorStroke = Stroke(width = 1.4.dp.toPx(), cap = StrokeCap.Round)
                            val minorStroke = Stroke(width = 0.9.dp.toPx(), cap = StrokeCap.Round)
                            val majorTickColor = primaryColor.copy(alpha = 0.65f)
                            val minorTickColor = compassColor.copy(alpha = 0.34f)

                            val textPaint = android.graphics.Paint().apply {
                                isAntiAlias = true
                                color = android.graphics.Color.argb(225, 248, 250, 252)
                                textSize = 11.sp.toPx()
                                textAlign = android.graphics.Paint.Align.CENTER
                                isFakeBoldText = true
                            }
                            val labelDist = radius - 14.dp.toPx()
                            val baselineOffset = (textPaint.descent() + textPaint.ascent()) / 2f

                            val arrowStart = Offset(center.x, center.y + radius * 0.80f)
                            val arrowEnd = Offset(center.x, center.y - radius * 0.76f)
                            val arrowStrokeWidth = 1.6.dp.toPx()
                            val arrowTailRadius = 2.6.dp.toPx()
                            val arrowHead = Path().apply {
                                moveTo(center.x, center.y - radius * 0.90f)
                                lineTo(center.x - 4.2.dp.toPx(), center.y - radius * 0.66f)
                                lineTo(center.x + 4.2.dp.toPx(), center.y - radius * 0.66f)
                                close()
                            }
                            val arrowLineColor = primaryColor.copy(alpha = 0.72f)
                            val arrowTailColor = primaryColor.copy(alpha = 0.85f)
                            val hubRadius = 22.dp.toPx()
                            val hubColor = Color(0x4694A3B8)

                            onDrawBehind {
                                drawPath(majorTicksPath, color = majorTickColor, style = majorStroke)
                                drawPath(minorTicksPath, color = minorTickColor, style = minorStroke)

                                drawContext.canvas.nativeCanvas.apply {
                                    drawText(compassNorth, center.x, center.y - labelDist - baselineOffset, textPaint)
                                    drawText(compassSouth, center.x, center.y + labelDist - baselineOffset, textPaint)
                                    drawText(compassEast, center.x + labelDist, center.y - baselineOffset, textPaint)
                                    drawText(compassWest, center.x - labelDist, center.y - baselineOffset, textPaint)
                                }

                                if (hasWindDegree) {
                                    rotate(degrees = animatedDegreeState.value, pivot = center) {
                                        drawLine(
                                            color = arrowLineColor,
                                            start = arrowStart,
                                            end = arrowEnd,
                                            strokeWidth = arrowStrokeWidth,
                                            cap = StrokeCap.Round
                                        )
                                        drawPath(arrowHead, color = primaryColor)
                                        drawCircle(
                                            color = arrowTailColor,
                                            radius = arrowTailRadius,
                                            center = arrowStart
                                        )
                                    }
                                }

                                drawCircle(
                                    color = hubColor,
                                    radius = hubRadius,
                                    center = center
                                )
                            }
                        }
                )

                Text(
                    text = beaufortText,
                    style = typography.metricValue.copy(
                        fontSize = 24.sp,
                        lineHeight = 26.sp,
                        fontWeight = FontWeight.Medium
                    ),
                    color = colors.onGlassPrimary
                )
            }
        }
    }
}

@Composable
fun OriginUvCard(
    location: Location,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val locale = currentLocale()
    val uv = location.weather?.current?.uV ?: location.weather?.today?.uV ?: return
    val score = uv.index ?: return
    val uvColor = remember(uv, context) { Color(uv.getUVColor(context)) }
    val uvLevel = remember(uv, locale, context) { uv.getLevel(context) ?: "" }
    val colors = OriginTheme.colors
    val typography = OriginTheme.typography
    val animationsEnabled = rememberOriginAnimationsEnabled()
    val entryState = rememberOriginEntryProgressState(location.formattedId, animationsEnabled)

    OriginGlassCard(
        modifier = modifier.heightIn(min = 188.dp),
        contentPadding = PaddingValues(18.dp),
        onClick = onClick
    ) {
        OriginSectionHeader(
            title = stringResource(R.string.uv_index),
            imageVector = Icons.Outlined.WbSunny,
            iconTint = uvColor
        )
        Spacer(modifier = Modifier.height(14.dp))
        OriginChromaticScaleBar(
            fraction = (score.toFloat() / 11f).coerceIn(0f, 1f),
            gradientColors = UV_SCALE_COLORS,
            entryState = entryState,
            barHeight = 6.dp
        )
        Spacer(modifier = Modifier.height(34.dp))
        Row(verticalAlignment = Alignment.Bottom) {
            Text(
                text = stringResource(R.string.origin_uv_level_prefix),
                style = typography.captionTabular.copy(fontSize = 13.sp),
                color = colors.onGlassSecondary,
                modifier = Modifier.padding(bottom = 5.dp)
            )
            Spacer(modifier = Modifier.width(4.dp))
            Text(
                text = score.roundToInt().toString(),
                style = typography.metricValue,
                color = colors.onGlassPrimary
            )
        }
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = uvLevel,
            style = typography.bodyCompact.copy(fontSize = 16.sp, fontWeight = FontWeight.Medium),
            color = colors.onGlassPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
fun OriginFeelsLikeCard(
    location: Location,
    temperatureUnit: TemperatureUnit,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val locale = currentLocale()
    val tempObj = location.weather?.current?.temperature ?: return
    val feelsLike = tempObj.feelsLikeTemperature ?: return
    val actual = tempObj.temperature
    val colors = OriginTheme.colors
    val typography = OriginTheme.typography
    val animationsEnabled = rememberOriginAnimationsEnabled()
    val entryState = rememberOriginEntryProgressState(location.formattedId, animationsEnabled)

    val diff = if (actual != null) {
        (feelsLike.value - actual.value)
    } else {
        0L
    }

    val (valueOnly, unitSuffix) = remember(feelsLike, temperatureUnit, locale, context) {
        val v = feelsLike.formatValue(context, temperatureUnit, UnitWidth.NARROW)
        val u = feelsLike.formatMeasure(context, temperatureUnit, UnitWidth.NARROW, UnitWidth.NARROW)
            .removePrefix(v)
            .trim()
        v to u
    }
    val thermalStops = remember {
        OriginThermalPalette.temperatureRangeStops(
            minC = OriginThermalPalette.FIXED_SCALE_MIN_C,
            maxC = OriginThermalPalette.FIXED_SCALE_MAX_C,
            steps = 10
        )
    }
    val thermalFraction = OriginThermalPalette.temperatureFractionInFixedScale(feelsLike.inCelsius)
        .coerceIn(0.03f, 0.97f)

    OriginGlassCard(
        modifier = modifier.heightIn(min = 188.dp),
        contentPadding = PaddingValues(18.dp),
        onClick = onClick
    ) {
        OriginSectionHeader(
            title = stringResource(R.string.origin_feels_like_title),
            imageVector = Icons.Outlined.DeviceThermostat
        )
        Spacer(modifier = Modifier.height(14.dp))
        OriginChromaticScaleBar(
            fraction = thermalFraction,
            gradientColors = thermalStops,
            entryState = entryState,
            barHeight = 6.dp
        )
        Spacer(modifier = Modifier.height(34.dp))
        Row(verticalAlignment = Alignment.Bottom) {
            Text(
                text = valueOnly,
                style = typography.metricValue,
                color = colors.onGlassPrimary
            )
            if (unitSuffix.isNotEmpty()) {
                Spacer(modifier = Modifier.width(3.dp))
                Text(
                    text = unitSuffix,
                    style = typography.captionTabular.copy(fontSize = 13.sp),
                    color = colors.onGlassPrimary,
                    modifier = Modifier.padding(bottom = 5.dp)
                )
            }
        }
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = when {
                diff >= 15L -> stringResource(R.string.origin_feels_like_warmer)
                diff <= -15L -> stringResource(R.string.origin_feels_like_colder)
                else -> stringResource(R.string.origin_feels_like_similar)
            },
            style = typography.bodyCompact.copy(fontSize = 15.sp, fontWeight = FontWeight.Medium),
            color = colors.onGlassPrimary,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )
    }
}

private data class PrecipSixHourBlock(
    val label: String,
    val hasRain: Boolean,
    val fillFraction: Float,
)

@Composable
fun OriginPrecipitationCard(
    location: Location,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val locale = currentLocale()
    val is12Hour = is12Hour()
    val weather = location.weather ?: return
    val todayPrecip = weather.today?.day?.precipitation?.total
        ?: weather.today?.night?.precipitation?.total
        ?: return
    val todayPrecipText = remember(todayPrecip, locale, context) {
        todayPrecip.formatMeasure(context, valueWidth = UnitWidth.SHORT, unitWidth = UnitWidth.SHORT)
    }
    val prob = maxOf(
        weather.today?.day?.precipitationProbability?.total?.inPercent?.roundToInt() ?: 0,
        weather.today?.night?.precipitationProbability?.total?.inPercent?.roundToInt() ?: 0
    )
    val colors = OriginTheme.colors
    val typography = OriginTheme.typography
    val animationsEnabled = rememberOriginAnimationsEnabled()
    val entryState = rememberOriginEntryProgressState(location.formattedId, animationsEnabled, durationMillis = 660)

    val blocks = remember(weather.hourlyForecast, location, is12Hour) {
        val hours24 = weather.fullNextHourlyForecast
            .ifEmpty { weather.hourlyForecast }
            .take(24)
        val rawTotals = DoubleArray(4)
        val rawProbs = IntArray(4)
        val labels = Array(4) { idx ->
            val chunkStart = hours24.getOrNull(idx * 6)
            if (chunkStart != null) {
                if (is12Hour) {
                    val h24 = chunkStart.date.toCalendarWithTimeZone(location.timeZone)[Calendar.HOUR_OF_DAY]
                    val h12 = (h24 % 12).let { if (it == 0) 12 else it }
                    val suffix = if (h24 < 12) "a" else "p"
                    "$h12$suffix"
                } else {
                    "${chunkStart.date.getHourIn24Format(location)}h"
                }
            } else {
                "+${idx * 6}h"
            }
        }
        for (blockIdx in 0 until 4) {
            val from = blockIdx * 6
            val to = ((blockIdx + 1) * 6).coerceAtMost(hours24.size)
            if (from < to) {
                var sumMm = 0.0
                var maxP = 0
                for (h in from until to) {
                    val hr = hours24[h]
                    sumMm += hr.precipitation?.total?.inMillimeters ?: 0.0
                    val hp = hr.precipitationProbability?.total?.inPercent?.roundToInt() ?: 0
                    if (hp > maxP) maxP = hp
                }
                rawTotals[blockIdx] = sumMm
                rawProbs[blockIdx] = maxP
            }
        }
        val peakMm = rawTotals.maxOrNull()?.coerceAtLeast(2.0) ?: 2.0
        List(4) { idx ->
            val mm = rawTotals[idx]
            val p = rawProbs[idx]
            val frac = when {
                mm > 0.05 -> (mm / peakMm).toFloat().coerceIn(0.22f, 1f)
                p >= 15 -> (p / 100f * 0.48f).coerceIn(0.14f, 0.48f)
                else -> 0.08f
            }
            PrecipSixHourBlock(
                label = labels[idx],
                hasRain = mm > 0.05 || p >= 15,
                fillFraction = frac
            )
        }
    }

    OriginGlassCard(
        modifier = modifier.heightIn(min = 188.dp),
        contentPadding = PaddingValues(18.dp),
        onClick = onClick
    ) {
        OriginSectionHeader(
            title = stringResource(R.string.precipitation),
            imageVector = Icons.Outlined.WaterDrop,
            iconTint = colors.accentPrimary
        )
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = todayPrecipText,
            style = typography.metricValue,
            color = colors.onGlassPrimary,
            maxLines = 1
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = "${stringResource(R.string.precipitation_probability)}: $prob%",
            style = typography.captionTabular,
            color = colors.onGlassSecondary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Spacer(modifier = Modifier.height(10.dp))

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(36.dp)
                .drawWithCache {
                    val blockCount = blocks.size
                    val gapPx = 4.dp.toPx()
                    val minBarH = 3.dp.toPx()
                    val slotW = (size.width - gapPx * (blockCount - 1)) / blockCount
                    val corner = CornerRadius(5.dp.toPx(), 5.dp.toPx())
                    val trackColor = Color.White.copy(alpha = 0.11f)
                    val dryColor = colors.onGlassMuted.copy(alpha = 0.28f)
                    val activeBrush = Brush.verticalGradient(
                        colors = listOf(
                            colors.accentPrimary,
                            Color(0xFF38BDF8).copy(alpha = 0.68f)
                        )
                    )
                    val fractions = FloatArray(blockCount) { blocks[it].fillFraction }
                    val hasRain = BooleanArray(blockCount) { blocks[it].hasRain }

                    onDrawBehind {
                        val p = entryState.value
                        for (i in 0 until blockCount) {
                            val left = i * (slotW + gapPx)
                            drawRoundRect(
                                color = trackColor,
                                topLeft = Offset(left, 0f),
                                size = Size(slotW, size.height),
                                cornerRadius = corner
                            )
                            val staggered = ((p - i * 0.08f) / 0.76f).coerceIn(0f, 1f)
                            val barH = (size.height * fractions[i] * staggered).coerceAtLeast(minBarH)
                            val top = size.height - barH
                            if (hasRain[i]) {
                                drawRoundRect(
                                    brush = activeBrush,
                                    topLeft = Offset(left, top),
                                    size = Size(slotW, barH),
                                    cornerRadius = corner
                                )
                            } else {
                                drawRoundRect(
                                    color = dryColor,
                                    topLeft = Offset(left, top),
                                    size = Size(slotW, barH),
                                    cornerRadius = corner
                                )
                            }
                        }
                    }
                }
        )
        Spacer(modifier = Modifier.height(4.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            blocks.forEach { block ->
                Text(
                    text = block.label,
                    style = typography.captionTabular.copy(fontSize = 10.sp),
                    color = colors.onGlassMuted,
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                    softWrap = false,
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
fun OriginHumidityCard(
    location: Location,
    temperatureUnit: TemperatureUnit,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val locale = currentLocale()
    val current = location.weather?.current ?: return
    val humidity = current.relativeHumidity ?: return
    val colors = OriginTheme.colors
    val typography = OriginTheme.typography
    val animationsEnabled = rememberOriginAnimationsEnabled()
    val entryState = rememberOriginEntryProgressState(location.formattedId, animationsEnabled)

    val humidityValue = remember(humidity, locale, context) { humidity.formatValue(context, UnitWidth.NARROW) }
    val dewPointFormatted = remember(current.dewPoint, temperatureUnit, locale, context) {
        current.dewPoint?.formatMeasure(context, temperatureUnit, UnitWidth.NARROW, UnitWidth.NARROW)
    }
    val humidityPct = humidity.inPercent.toFloat().coerceIn(0f, 100f)
    val humidityFraction = (humidityPct / 100f).coerceIn(0f, 1f)

    OriginGlassCard(
        modifier = modifier.heightIn(min = 188.dp),
        contentPadding = PaddingValues(18.dp),
        onClick = onClick
    ) {
        OriginSectionHeader(
            title = stringResource(R.string.humidity),
            imageVector = Icons.Outlined.WaterDrop
        )
        Spacer(modifier = Modifier.height(10.dp))

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(20.dp)
                .drawWithCache {
                    val barH = 7.dp.toPx()
                    val barTop = (size.height - barH) * 0.5f
                    val r = barH * 0.5f
                    val corner = CornerRadius(r, r)
                    val comfortCorner = CornerRadius(2.dp.toPx(), 2.dp.toPx())
                    val trackColor = Color.White.copy(alpha = 0.14f)
                    val comfortBandColor = Color(0x422DD4BF)
                    val comfortTickColor = Color.White.copy(alpha = 0.52f)
                    val comfortStartX = size.width * 0.30f
                    val comfortEndX = size.width * 0.60f
                    val comfortBandSize = Size((comfortEndX - comfortStartX).coerceAtLeast(1f), barH)
                    val fillColors = when {
                        humidityPct < 30f -> listOf(Color(0xFFFBBF24), Color(0xFF38BDF8))
                        humidityPct <= 70f -> listOf(Color(0xFF38BDF8), Color(0xFF2DD4BF))
                        else -> listOf(Color(0xFF38BDF8), Color(0xFF2563EB))
                    }
                    val fillBrush = Brush.horizontalGradient(colors = fillColors)
                    val haloColor = Color(0x660F172A)
                    val dotColor = Color(0xFFF8FAFC)
                    val haloRadius = r * 1.55f
                    val dotRadius = r * 1.15f
                    val tickStroke = 1.1.dp.toPx()
                    val tickExtra = 2.5.dp.toPx()
                    val tickStartStart = Offset(comfortStartX, barTop - tickExtra)
                    val tickStartEnd = Offset(comfortStartX, barTop + barH + tickExtra)
                    val tickEndStart = Offset(comfortEndX, barTop - tickExtra)
                    val tickEndEnd = Offset(comfortEndX, barTop + barH + tickExtra)

                    onDrawBehind {
                        drawRoundRect(
                            color = trackColor,
                            topLeft = Offset(0f, barTop),
                            size = Size(size.width, barH),
                            cornerRadius = corner
                        )
                        drawRoundRect(
                            color = comfortBandColor,
                            topLeft = Offset(comfortStartX, barTop),
                            size = comfortBandSize,
                            cornerRadius = comfortCorner
                        )

                        val animatedFrac = (humidityFraction * entryState.value).coerceIn(0f, 1f)
                        val fillWidth = (size.width * animatedFrac).coerceAtLeast(barH)
                        drawRoundRect(
                            brush = fillBrush,
                            topLeft = Offset(0f, barTop),
                            size = Size(fillWidth, barH),
                            cornerRadius = corner
                        )

                        // Comfort-zone ticks at 30% and 60%
                        drawLine(
                            color = comfortTickColor,
                            start = tickStartStart,
                            end = tickStartEnd,
                            strokeWidth = tickStroke,
                            cap = StrokeCap.Round
                        )
                        drawLine(
                            color = comfortTickColor,
                            start = tickEndStart,
                            end = tickEndEnd,
                            strokeWidth = tickStroke,
                            cap = StrokeCap.Round
                        )

                        val markerX = (size.width * animatedFrac).coerceIn(r, (size.width - r).coerceAtLeast(r))
                        val center = Offset(markerX, size.height * 0.5f)
                        drawCircle(color = haloColor, radius = haloRadius, center = center)
                        drawCircle(color = dotColor, radius = dotRadius, center = center)
                    }
                }
        )

        Spacer(modifier = Modifier.height(4.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "0%",
                style = typography.captionTabular.copy(fontSize = 10.sp),
                color = colors.onGlassMuted
            )
            Box(
                modifier = Modifier
                    .clip(BentoPillShape)
                    .background(Color(0x222DD4BF))
                    .border(0.6.dp, Color(0x552DD4BF), BentoPillShape)
                    .padding(horizontal = 7.dp, vertical = 1.5.dp)
            ) {
                Text(
                    text = "30–60%",
                    style = typography.captionTabular.copy(fontSize = 10.sp, fontWeight = FontWeight.Medium),
                    color = colors.onGlassPrimary,
                    maxLines = 1
                )
            }
            Text(
                text = "100%",
                style = typography.captionTabular.copy(fontSize = 10.sp),
                color = colors.onGlassMuted
            )
        }

        Spacer(modifier = Modifier.height(8.dp))
        Row(verticalAlignment = Alignment.Bottom) {
            Text(
                text = humidityValue,
                style = typography.metricValue,
                color = colors.onGlassPrimary
            )
            Spacer(modifier = Modifier.width(3.dp))
            Text(
                text = "%",
                style = typography.captionTabular.copy(fontSize = 13.sp),
                color = colors.onGlassPrimary,
                modifier = Modifier.padding(bottom = 5.dp)
            )
        }
        Spacer(modifier = Modifier.height(4.dp))
        dewPointFormatted?.let { formattedDewPoint ->
            Text(
                text = stringResource(
                    R.string.origin_humidity_dew_point_desc,
                    formattedDewPoint
                ),
                style = typography.bodyCompact.copy(fontSize = 13.5.sp, fontWeight = FontWeight.Medium),
                color = colors.onGlassPrimary,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun OriginPressureCard(
    location: Location,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val locale = currentLocale()
    val weather = location.weather ?: return
    val pressure = weather.current?.pressure ?: return
    val hpa = pressure.inHectopascals.toFloat()
    val trend = remember(weather) { YesterdayComparisonHelper.getPressureTrend(weather) }
    val trendLabel = stringResource(trend.labelRes)
    val (pressureValue, pressureUnit) = remember(pressure, locale, context) {
        val v = pressure.formatValue(context, UnitWidth.NARROW)
        val u = pressure.formatMeasure(context, UnitWidth.NARROW, UnitWidth.SHORT)
            .removePrefix(v)
            .trim()
        v to u
    }
    val colors = OriginTheme.colors
    val typography = OriginTheme.typography
    val animationsEnabled = rememberOriginAnimationsEnabled()
    val entryState = rememberOriginEntryProgressState(location.formattedId, animationsEnabled, durationMillis = 700)

    OriginGlassCard(
        modifier = modifier.heightIn(min = 196.dp),
        contentPadding = PaddingValues(18.dp),
        onClick = onClick
    ) {
        OriginSectionHeader(
            title = stringResource(R.string.pressure),
            imageVector = Icons.Outlined.Compress
        )
        Spacer(modifier = Modifier.height(10.dp))
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 78.dp),
            contentAlignment = Alignment.BottomCenter
        ) {
            val norm = ((hpa - 970f) / 75f).coerceIn(0f, 1f)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(74.dp)
                    .drawWithCache {
                        val radius = (size.height * 0.68f).coerceAtMost(size.width * 0.44f)
                        val center = Offset(size.width * 0.5f, size.height * 0.72f)
                        val totalTicks = 28
                        val startDeg = -195f
                        val sweepDeg = 210f
                        val tickInner = radius - 6.dp.toPx()
                        val tickOuter = radius
                        val tickStartX = FloatArray(totalTicks)
                        val tickStartY = FloatArray(totalTicks)
                        val tickEndX = FloatArray(totalTicks)
                        val tickEndY = FloatArray(totalTicks)
                        for (i in 0 until totalTicks) {
                            val deg = startDeg + (i.toFloat() / (totalTicks - 1)) * sweepDeg
                            val rad = deg * PI / 180.0
                            val c = cos(rad).toFloat()
                            val s = sin(rad).toFloat()
                            tickStartX[i] = center.x + tickInner * c
                            tickStartY[i] = center.y + tickInner * s
                            tickEndX[i] = center.x + tickOuter * c
                            tickEndY[i] = center.y + tickOuter * s
                        }

                        val needleInner = radius - 11.dp.toPx()
                        val needleOuter = radius + 3.dp.toPx()
                        val tickStroke = 1.8.dp.toPx()
                        val needleStroke = 2.6.dp.toPx()
                        val sweepStroke = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round)
                        val arcTopLeft = Offset(center.x - radius, center.y - radius)
                        val arcSize = Size(radius * 2f, radius * 2f)

                        val litTickColor = Color.White.copy(alpha = 0.54f)
                        val dimTickColor = Color.White.copy(alpha = 0.22f)
                        val trackArcColor = Color.White.copy(alpha = 0.12f)
                        val sweepArcColor = colors.accentPrimary.copy(alpha = 0.85f)
                        val needleColor = Color(0xFFF8FAFC)
                        val haloColor = Color(0x660F172A)
                        val tipHaloR = 4.6.dp.toPx()
                        val tipDotR = 2.8.dp.toPx()

                        onDrawBehind {
                            val animatedNorm = (norm * entryState.value).coerceIn(0f, 1f)
                            val activeIndex = (animatedNorm * (totalTicks - 1)).roundToInt()
                                .coerceIn(0, totalTicks - 1)

                            drawArc(
                                color = trackArcColor,
                                startAngle = startDeg,
                                sweepAngle = sweepDeg,
                                useCenter = false,
                                topLeft = arcTopLeft,
                                size = arcSize,
                                style = sweepStroke
                            )
                            drawArc(
                                color = sweepArcColor,
                                startAngle = startDeg,
                                sweepAngle = (sweepDeg * animatedNorm).coerceAtLeast(1f),
                                useCenter = false,
                                topLeft = arcTopLeft,
                                size = arcSize,
                                style = sweepStroke
                            )

                            for (i in 0 until totalTicks) {
                                drawLine(
                                    color = if (i <= activeIndex) litTickColor else dimTickColor,
                                    start = Offset(tickStartX[i], tickStartY[i]),
                                    end = Offset(tickEndX[i], tickEndY[i]),
                                    strokeWidth = tickStroke,
                                    cap = StrokeCap.Round
                                )
                            }

                            val needleRad = (startDeg + sweepDeg * animatedNorm) * PI / 180.0
                            val nc = cos(needleRad).toFloat()
                            val ns = sin(needleRad).toFloat()
                            drawLine(
                                color = needleColor,
                                start = Offset(center.x + needleInner * nc, center.y + needleInner * ns),
                                end = Offset(center.x + needleOuter * nc, center.y + needleOuter * ns),
                                strokeWidth = needleStroke,
                                cap = StrokeCap.Round
                            )
                            val tipCenter = Offset(center.x + radius * nc, center.y + radius * ns)
                            drawCircle(color = haloColor, radius = tipHaloR, center = tipCenter)
                            drawCircle(color = needleColor, radius = tipDotR, center = tipCenter)
                        }
                    }
            )
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.padding(bottom = 10.dp)
            ) {
                val arrow = when (trend) {
                    PressureTrend.RISING -> "↑"
                    PressureTrend.FALLING -> "↓"
                    PressureTrend.STEADY -> "•"
                }
                Box(
                    modifier = Modifier
                        .size(18.dp)
                        .clip(PressureArrowBadgeShape)
                        .background(Color.White.copy(alpha = 0.20f)),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = arrow,
                        style = typography.captionTabular.copy(fontSize = 11.sp, fontWeight = FontWeight.Bold),
                        color = colors.onGlassPrimary
                    )
                }
                Spacer(modifier = Modifier.height(3.dp))
                Text(
                    text = trendLabel,
                    style = typography.bodyCompact.copy(fontSize = 13.sp, fontWeight = FontWeight.Medium),
                    color = colors.onGlassPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
        Spacer(modifier = Modifier.height(8.dp))
        Row(verticalAlignment = Alignment.Bottom) {
            Text(
                text = pressureValue,
                style = typography.metricValue,
                color = colors.onGlassPrimary,
                maxLines = 1
            )
            if (pressureUnit.isNotEmpty()) {
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                    text = pressureUnit,
                    style = typography.captionTabular.copy(fontSize = 13.sp),
                    color = colors.onGlassPrimary,
                    modifier = Modifier.padding(bottom = 5.dp)
                )
            }
        }
    }
}

@Composable
fun OriginVisibilityCard(
    location: Location,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val locale = currentLocale()
    val visibility = location.weather?.current?.visibility ?: return
    val (visValue, visUnit) = remember(visibility, locale, context) {
        val v = visibility.formatValue(context, UnitWidth.NARROW)
        val u = visibility.formatMeasure(context, UnitWidth.NARROW, UnitWidth.SHORT)
            .removePrefix(v)
            .trim()
        v to u
    }
    val visDesc = remember(visibility, locale, context) { visibility.getVisibilityDescription(context) }
    val visibilityKm = visibility.inKilometers.toFloat().coerceAtLeast(0f)
    val clarity = (visibilityKm / 24f).coerceIn(0f, 1f)
    val colors = OriginTheme.colors
    val typography = OriginTheme.typography
    val animationsEnabled = rememberOriginAnimationsEnabled()
    val entryState = rememberOriginEntryProgressState(location.formattedId, animationsEnabled)

    OriginGlassCard(
        modifier = modifier.heightIn(min = 196.dp),
        contentPadding = PaddingValues(18.dp),
        onClick = onClick
    ) {
        OriginSectionHeader(
            title = stringResource(R.string.visibility),
            imageVector = Icons.Outlined.Visibility
        )
        Spacer(modifier = Modifier.height(10.dp))
        // Horizon mist bands driven by visibilityKm: dense overlapping bands in fog, crisp wide spacing in clear air
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(66.dp)
                .drawWithCache {
                    val bandCount = when {
                        clarity < 0.25f -> 6
                        clarity < 0.65f -> 5
                        else -> 4
                    }
                    val mistThickness = (13.dp.toPx() * (1f - 0.68f * clarity)).coerceAtLeast(3.2.dp.toPx())
                    val topMargin = 6.dp.toPx()
                    val bottomMargin = size.height - 8.dp.toPx()
                    val usableH = (bottomMargin - topMargin - mistThickness).coerceAtLeast(8f)
                    // Lower clarity pulls bands closer & overlapping; high clarity spreads them cleanly
                    val spanFraction = 0.56f + 0.44f * clarity
                    val startOffset = usableH * (1f - spanFraction) * 0.5f
                    val bandTops = FloatArray(bandCount) { idx ->
                        val t = if (bandCount > 1) idx.toFloat() / (bandCount - 1) else 0.5f
                        topMargin + startOffset + usableH * spanFraction * t
                    }
                    val bandAlphas = FloatArray(bandCount) { idx ->
                        val depthWeight = 0.55f + 0.45f * (idx.toFloat() / (bandCount - 1).coerceAtLeast(1))
                        val baseAlpha = (0.38f - 0.22f * clarity).coerceIn(0.14f, 0.42f)
                        (baseAlpha * depthWeight).coerceIn(0.10f, 0.46f)
                    }
                    val bandBrushes = Array(bandCount) { idx ->
                        val a = bandAlphas[idx]
                        Brush.horizontalGradient(
                            colors = listOf(
                                Color.Transparent,
                                Color(0xFFF8FAFC).copy(alpha = a * 0.8f),
                                Color(0xFFF8FAFC).copy(alpha = a),
                                Color(0xFFF8FAFC).copy(alpha = a * 0.8f),
                                Color.Transparent
                            )
                        )
                    }
                    val bandCorner = CornerRadius(mistThickness * 0.5f, mistThickness * 0.5f)
                    val rayOrigin = Offset(size.width * 0.5f, size.height - 6.dp.toPx())
                    val maxRayReach = size.height - 14.dp.toPx()
                    val rayLength = maxRayReach * (0.28f + 0.72f * clarity)
                    val rayColor = Color(0xFFF8FAFC).copy(alpha = 0.55f + 0.40f * clarity)
                    val rayHaloColor = Color(0xFFF8FAFC).copy(alpha = 0.22f)
                    val rayStroke = 2.6.dp.toPx()
                    val markerRadius = 3.4.dp.toPx()
                    val markerHaloRadius = markerRadius * 1.7f
                    val originDotRadius = 3.2.dp.toPx()

                    onDrawBehind {
                        val p = entryState.value
                        for (i in 0 until bandCount) {
                            val stagger = ((p - i * 0.06f) / 0.80f).coerceIn(0f, 1f)
                            val bandW = size.width * (0.55f + 0.45f * stagger)
                            val left = (size.width - bandW) * 0.5f
                            drawRoundRect(
                                brush = bandBrushes[i],
                                topLeft = Offset(left, bandTops[i]),
                                size = Size(bandW, mistThickness),
                                cornerRadius = bandCorner,
                                alpha = stagger
                            )
                        }

                        val currentTipY = rayOrigin.y - rayLength * p
                        val tipCenter = Offset(rayOrigin.x, currentTipY)
                        drawLine(
                            color = rayColor,
                            start = rayOrigin,
                            end = tipCenter,
                            strokeWidth = rayStroke,
                            cap = StrokeCap.Round
                        )
                        drawCircle(
                            color = rayHaloColor,
                            radius = markerHaloRadius,
                            center = tipCenter
                        )
                        drawCircle(
                            color = rayColor,
                            radius = markerRadius,
                            center = tipCenter
                        )
                        drawCircle(
                            color = Color(0xFFF8FAFC),
                            radius = originDotRadius,
                            center = rayOrigin
                        )
                    }
                }
        )
        Spacer(modifier = Modifier.height(10.dp))
        Row(verticalAlignment = Alignment.Bottom) {
            Text(
                text = visValue,
                style = typography.metricValue,
                color = colors.onGlassPrimary,
                maxLines = 1
            )
            if (visUnit.isNotEmpty()) {
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                    text = visUnit,
                    style = typography.captionTabular.copy(fontSize = 13.sp),
                    color = colors.onGlassPrimary,
                    modifier = Modifier.padding(bottom = 5.dp)
                )
            }
        }
        visDesc?.let { desc ->
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = desc,
                style = typography.bodyCompact.copy(fontSize = 15.sp, fontWeight = FontWeight.Medium),
                color = colors.onGlassPrimary,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun OriginSunCard(
    location: Location,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val locale = currentLocale()
    val is12Hour = is12Hour()
    val today = location.weather?.today ?: return
    val sun = today.sun ?: return
    if (!sun.isValid) return
    val moon = today.moon
    val nowMs = System.currentTimeMillis()
    val riseMs = sun.riseDate?.time
    val setMs = sun.setDate?.time
    val isDaylight = riseMs != null && setMs != null && nowMs in riseMs..setMs
    val sunProgress = getRiseProgress(sun, location).toFloat().coerceIn(0f, 1f)
    val orbProgress = if (isDaylight) sunProgress else 0.5f
    val colors = OriginTheme.colors
    val typography = OriginTheme.typography
    val animationsEnabled = rememberOriginAnimationsEnabled()
    val entryState = rememberOriginEntryProgressState(location.formattedId, animationsEnabled, durationMillis = 740)
    val sunriseText = remember(sun.riseDate, location, locale, is12Hour) {
        sun.riseDate?.getFormattedTime(location, locale, is12Hour) ?: "--"
    }
    val sunsetText = remember(sun.setDate, location, locale, is12Hour) {
        sun.setDate?.getFormattedTime(location, locale, is12Hour) ?: "--"
    }
    val moonriseText = remember(moon?.riseDate, location, locale, is12Hour) {
        moon?.riseDate?.getFormattedTime(location, locale, is12Hour) ?: "--"
    }
    val moonsetText = remember(moon?.setDate, location, locale, is12Hour) {
        moon?.setDate?.getFormattedTime(location, locale, is12Hour) ?: "--"
    }

    OriginGlassCard(
        modifier = modifier,
        contentPadding = PaddingValues(18.dp),
        onClick = onClick
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = stringResource(R.string.origin_sun_moon_title),
                style = typography.bodyCompact.copy(fontSize = 14.sp, fontWeight = FontWeight.Medium),
                color = colors.onGlassSecondary
            )
            Box(
                modifier = Modifier
                    .clip(BentoPillShape)
                    .background(Color.White.copy(alpha = 0.08f))
                    .padding(horizontal = 12.dp, vertical = 5.dp)
            ) {
                Text(
                    text = stringResource(R.string.origin_see_details),
                    style = typography.captionTabular.copy(fontSize = 11.5.sp, fontWeight = FontWeight.Medium),
                    color = colors.onGlassPrimary
                )
            }
        }
        Spacer(modifier = Modifier.height(10.dp))
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(78.dp)
                .drawWithCache {
                    val leftPad = 14.dp.toPx()
                    val rightPad = size.width - 14.dp.toPx()
                    val bottomY = size.height - 6.dp.toPx()
                    val peakHeight = size.height * 0.72f
                    val steps = 48

                    fun curveY(t: Float): Float {
                        val bell = 0.5f * (1f - cos(2.0 * PI * t).toFloat())
                        return bottomY - peakHeight * bell
                    }

                    val xs = FloatArray(steps + 1)
                    val ys = FloatArray(steps + 1)
                    val fullPath = Path().apply {
                        for (i in 0..steps) {
                            val t = i.toFloat() / steps
                            val x = leftPad + (rightPad - leftPad) * t
                            val y = curveY(t)
                            xs[i] = x
                            ys[i] = y
                            if (i == 0) moveTo(x, y) else lineTo(x, y)
                        }
                    }
                    val litPath = Path()
                    val fullStroke = Stroke(width = 2.4.dp.toPx(), cap = StrokeCap.Round)
                    val fullTrackColor = Color.White.copy(alpha = 0.14f)
                    val litStroke = Stroke(width = 2.6.dp.toPx(), cap = StrokeCap.Round)
                    val litTrackColor = Color.White.copy(alpha = 0.36f)

                    val outerOrbRadius = 9.5.dp.toPx()
                    val glowRadius = outerOrbRadius * 1.48f
                    val outerOrbBgColor = Color(0xFF334155)
                    val outerOrbBorderColor = Color.White.copy(alpha = 0.65f)
                    val outerOrbBorderStroke = Stroke(width = 1.dp.toPx())
                    val sunCoreRadius = 4.6.dp.toPx()
                    val sunCoreColor = Color(0xFFFEF08A)
                    val sunGlowColor = Color(0x38FEF08A)
                    val moonCoreRadius = 4.2.dp.toPx()
                    val moonCoreColor = Color(0xFFF8FAFC)
                    val moonCutoutRadius = 3.6.dp.toPx()
                    val moonCutoutDx = 2.2.dp.toPx()
                    val moonCutoutDy = -1.2.dp.toPx()

                    onDrawBehind {
                        val currentProgress = (orbProgress * entryState.value).coerceIn(0f, 1f)
                        val litSteps = (currentProgress * steps).roundToInt().coerceIn(0, steps)
                        litPath.rewind()
                        if (litSteps > 0) {
                            litPath.moveTo(xs[0], ys[0])
                            for (i in 1..litSteps) {
                                litPath.lineTo(xs[i], ys[i])
                            }
                        }

                        val orbCenter = Offset(
                            leftPad + (rightPad - leftPad) * currentProgress,
                            curveY(currentProgress)
                        )

                        drawPath(path = fullPath, color = fullTrackColor, style = fullStroke)
                        if (litSteps > 0) {
                            drawPath(path = litPath, color = litTrackColor, style = litStroke)
                        }
                        if (isDaylight) {
                            drawCircle(color = sunGlowColor, radius = glowRadius, center = orbCenter)
                        }
                        drawCircle(color = outerOrbBgColor, radius = outerOrbRadius, center = orbCenter)
                        drawCircle(
                            color = outerOrbBorderColor,
                            radius = outerOrbRadius,
                            center = orbCenter,
                            style = outerOrbBorderStroke
                        )
                        if (isDaylight) {
                            drawCircle(color = sunCoreColor, radius = sunCoreRadius, center = orbCenter)
                        } else {
                            drawCircle(color = moonCoreColor, radius = moonCoreRadius, center = orbCenter)
                            drawCircle(
                                color = outerOrbBgColor,
                                radius = moonCutoutRadius,
                                center = Offset(orbCenter.x + moonCutoutDx, orbCenter.y + moonCutoutDy)
                            )
                        }
                    }
                }
        )
        HorizontalDivider(thickness = 0.6.dp, color = Color.White.copy(alpha = 0.14f))
        Spacer(modifier = Modifier.height(10.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = stringResource(R.string.origin_sunrise),
                    style = typography.captionTabular.copy(fontSize = 12.sp),
                    color = colors.onGlassMuted
                )
                Text(
                    text = sunriseText,
                    style = typography.captionTabular.copy(fontSize = 13.5.sp, fontWeight = FontWeight.Medium),
                    color = colors.onGlassPrimary
                )
                if (moon?.riseDate != null) {
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = stringResource(R.string.origin_moonrise),
                        style = typography.captionTabular.copy(fontSize = 12.sp),
                        color = colors.onGlassMuted
                    )
                    Text(
                        text = moonriseText,
                        style = typography.captionTabular.copy(fontSize = 13.5.sp, fontWeight = FontWeight.Medium),
                        color = colors.onGlassPrimary
                    )
                }
            }
            Column(
                horizontalAlignment = Alignment.End,
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = stringResource(R.string.origin_sunset),
                    style = typography.captionTabular.copy(fontSize = 12.sp),
                    color = colors.onGlassMuted
                )
                Text(
                    text = sunsetText,
                    style = typography.captionTabular.copy(fontSize = 13.5.sp, fontWeight = FontWeight.Medium),
                    color = colors.onGlassPrimary
                )
                if (moon?.setDate != null) {
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = stringResource(R.string.origin_moonset),
                        style = typography.captionTabular.copy(fontSize = 12.sp),
                        color = colors.onGlassMuted
                    )
                    Text(
                        text = moonsetText,
                        style = typography.captionTabular.copy(fontSize = 13.5.sp, fontWeight = FontWeight.Medium),
                        color = colors.onGlassPrimary
                    )
                }
            }
        }
    }
}

@Composable
fun OriginMoonCard(
    location: Location,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val locale = currentLocale()
    val is12Hour = is12Hour()
    val today = location.weather?.today ?: return
    val moonPhase = today.moonPhase
    val moonAstro = today.moon
    if (moonPhase?.isValid != true && moonAstro?.isValid != true) return
    val angle = (moonPhase?.angle ?: 180).toDouble()
    val illuminationPct = (0.5 * (1.0 - cos(angle * PI / 180.0)) * 100.0).roundToInt().coerceIn(0, 100)
    val colors = OriginTheme.colors
    val typography = OriginTheme.typography
    val moonRiseText = remember(moonAstro?.riseDate, location, locale, is12Hour) {
        moonAstro?.riseDate?.getFormattedTime(location, locale, is12Hour) ?: "--"
    }
    val moonSetText = remember(moonAstro?.setDate, location, locale, is12Hour) {
        moonAstro?.setDate?.getFormattedTime(location, locale, is12Hour) ?: "--"
    }

    OriginGlassCard(
        modifier = modifier,
        contentPadding = PaddingValues(18.dp),
        onClick = onClick
    ) {
        OriginSectionHeader(
            title = moonPhase?.getDescriptionCompose() ?: stringResource(R.string.ephemeris_moon),
            imageVector = Icons.Outlined.Bedtime
        )
        Spacer(modifier = Modifier.height(10.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "$illuminationPct%",
                    style = typography.metricValue,
                    color = colors.onGlassPrimary
                )
                Text(
                    text = stringResource(R.string.origin_moon_illumination),
                    style = typography.captionTabular,
                    color = colors.onGlassSecondary
                )
            }
            val borderColor = colors.glassBorderSpecular
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .drawWithCache {
                        val r = size.minDimension * 0.45f
                        val center = Offset(size.width * 0.5f, size.height * 0.5f)
                        val litFrac = (illuminationPct / 100f).coerceIn(0.05f, 1f)
                        val baseColor = Color(0xFF1E293B)
                        val litColor = Color(0xFFE2E8F0).copy(alpha = 0.25f + 0.75f * litFrac)
                        val litRadius = r * (0.4f + 0.6f * litFrac)
                        val litCenter = Offset(
                            center.x + (if (angle <= 180.0) r * (1f - litFrac) * 0.35f else -r * (1f - litFrac) * 0.35f),
                            center.y
                        )
                        val borderStroke = Stroke(width = 1.dp.toPx())
                        onDrawBehind {
                            drawCircle(color = baseColor, radius = r, center = center)
                            drawCircle(color = litColor, radius = litRadius, center = litCenter)
                            drawCircle(
                                color = borderColor,
                                radius = r,
                                center = center,
                                style = borderStroke
                            )
                        }
                    }
            )
        }
        Spacer(modifier = Modifier.height(8.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = moonRiseText,
                style = typography.captionTabular,
                color = colors.onGlassSecondary
            )
            Text(
                text = moonSetText,
                style = typography.captionTabular,
                color = colors.onGlassSecondary
            )
        }
    }
}

@Composable
fun OriginAveragesCard(
    location: Location,
    temperatureUnit: TemperatureUnit,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val locale = currentLocale()
    val weather = location.weather ?: return
    val todayHigh = weather.today?.day?.temperature?.temperature ?: return
    val todayDate = weather.today?.date
    val month = remember(todayDate, location) { (todayDate ?: Date()).getCalendarMonth(location) }
    val normals = weather.normals[month]
    val comp = remember(location, temperatureUnit) {
        YesterdayComparisonHelper.getYesterdayComparison(context, location, temperatureUnit)
    }
    val normalDeltaLabel = remember(location, temperatureUnit) {
        YesterdayComparisonHelper.getNormalsDeltaLabel(context, location, temperatureUnit)
    }

    val referenceTemp = normals?.daytimeTemperature ?: comp?.yesterdayHigh ?: return
    val todayHighText = remember(todayHigh, temperatureUnit, locale, context) {
        todayHigh.formatMeasure(context, temperatureUnit, UnitWidth.NARROW, UnitWidth.NARROW)
    }
    val referenceTempText = remember(referenceTemp, temperatureUnit, locale, context) {
        referenceTemp.formatMeasure(context, temperatureUnit, UnitWidth.NARROW, UnitWidth.NARROW)
    }
    val referenceTitle = if (normals?.daytimeTemperature != null) {
        stringResource(R.string.origin_averages_normal_high)
    } else {
        stringResource(R.string.origin_averages_yesterday_high)
    }
    val subtitle = normalDeltaLabel ?: comp?.label ?: ""

    val todayC = todayHigh.inCelsius
    val refC = referenceTemp.inCelsius
    val deltaC = todayC - refC
    val unitDelta = (todayHigh.value - referenceTemp.value).deciCelsius.toDoubleDeviation(temperatureUnit).roundToInt()
    val anomalyChipText = when {
        unitDelta > 0 -> "+$unitDelta°"
        unitDelta < 0 -> "$unitDelta°"
        else -> "0°"
    }
    val todayColor = OriginThermalPalette.colorForTemperatureCelsius(todayC)
    val refColor = OriginThermalPalette.colorForTemperatureCelsius(refC)
    val anomalyColor = OriginThermalPalette.colorForTemperatureAnomaly(deltaC)
    val animationsEnabled = rememberOriginAnimationsEnabled()
    val entryState = rememberOriginEntryProgressState(location.formattedId, animationsEnabled)

    val colors = OriginTheme.colors
    val typography = OriginTheme.typography

    OriginGlassCard(
        modifier = modifier.heightIn(min = 188.dp),
        contentPadding = PaddingValues(18.dp),
        onClick = onClick
    ) {
        OriginSectionHeader(
            title = stringResource(R.string.origin_averages_title),
            imageVector = Icons.Outlined.CompareArrows
        )
        Spacer(modifier = Modifier.height(10.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column {
                Text(
                    text = todayHighText,
                    style = typography.metricValue.copy(fontSize = 23.sp),
                    color = colors.onGlassPrimary
                )
                Text(
                    text = stringResource(R.string.origin_averages_today_high),
                    style = typography.captionTabular.copy(fontSize = 11.sp),
                    color = colors.onGlassMuted
                )
            }
            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = referenceTempText,
                    style = typography.metricValue.copy(fontSize = 23.sp),
                    color = colors.onGlassSecondary
                )
                Text(
                    text = referenceTitle,
                    style = typography.captionTabular.copy(fontSize = 11.sp),
                    color = colors.onGlassMuted
                )
            }
        }
        Spacer(modifier = Modifier.height(10.dp))

        // Comparative WMO-colored thermal bars (Today High vs Reference High)
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(16.dp)
                .drawWithCache {
                    val minAnchorC = minOf(todayC, refC) - 6.0
                    val maxAnchorC = maxOf(todayC, refC) + 4.0
                    val spanC = (maxAnchorC - minAnchorC).coerceAtLeast(1.0)
                    val todayFrac = ((todayC - minAnchorC) / spanC).toFloat().coerceIn(0.24f, 1f)
                    val refFrac = ((refC - minAnchorC) / spanC).toFloat().coerceIn(0.24f, 1f)
                    val barH = 5.dp.toPx()
                    val gap = 4.dp.toPx()
                    val r = barH * 0.5f
                    val corner = CornerRadius(r, r)
                    val trackColor = Color.White.copy(alpha = 0.12f)
                    val todayStops = OriginThermalPalette.temperatureRangeStops(minAnchorC, todayC, steps = 5)
                    val todayBrush = Brush.horizontalGradient(
                        colors = todayStops,
                        startX = 0f,
                        endX = (size.width * todayFrac).coerceAtLeast(barH)
                    )
                    val refFillColor = refColor.copy(alpha = 0.65f)
                    val dotRadius = r * 1.15f
                    val topY = 0f
                    val bottomY = barH + gap

                    onDrawBehind {
                        val p = entryState.value

                        drawRoundRect(
                            color = trackColor,
                            topLeft = Offset(0f, topY),
                            size = Size(size.width, barH),
                            cornerRadius = corner
                        )
                        drawRoundRect(
                            brush = todayBrush,
                            topLeft = Offset(0f, topY),
                            size = Size((size.width * todayFrac * p).coerceAtLeast(barH), barH),
                            cornerRadius = corner
                        )
                        drawCircle(
                            color = todayColor,
                            radius = dotRadius,
                            center = Offset(
                                (size.width * todayFrac * p).coerceIn(r, (size.width - r).coerceAtLeast(r)),
                                topY + r
                            )
                        )

                        drawRoundRect(
                            color = trackColor,
                            topLeft = Offset(0f, bottomY),
                            size = Size(size.width, barH),
                            cornerRadius = corner
                        )
                        drawRoundRect(
                            color = refFillColor,
                            topLeft = Offset(0f, bottomY),
                            size = Size((size.width * refFrac * p).coerceAtLeast(barH), barH),
                            cornerRadius = corner
                        )
                    }
                }
        )

        Spacer(modifier = Modifier.height(10.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier
                    .clip(BentoPillShape)
                    .background(anomalyColor.copy(alpha = 0.20f))
                    .border(0.75.dp, anomalyColor.copy(alpha = 0.68f), BentoPillShape)
                    .padding(horizontal = 8.dp, vertical = 3.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(6.dp)
                        .clip(CircleShape)
                        .background(anomalyColor)
                )
                Text(
                    text = anomalyChipText,
                    style = typography.captionTabular.copy(fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold),
                    color = colors.onGlassPrimary,
                    maxLines = 1
                )
            }
            if (subtitle.isNotBlank()) {
                Text(
                    text = subtitle,
                    style = typography.captionTabular.copy(fontSize = 11.5.sp),
                    color = colors.onGlassSecondary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
fun OriginPollenCard(
    location: Location,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val locale = currentLocale()
    val pollen = location.weather?.today?.pollen ?: return
    val globalIndex = remember(pollen) { pollen.getIndex() } ?: return
    val dominant = remember(pollen) { pollen.getPollenWithMaxIndex() }
    val colors = OriginTheme.colors
    val typography = OriginTheme.typography

    val pollenColor = remember(globalIndex, context) { Color(PollenIndex.getPollenIndexToColor(context, globalIndex)) }
    val indexName = remember(pollen, globalIndex, locale, context) {
        pollen.getIndexName(context) ?: globalIndex.toString()
    }
    val dominantName = dominant?.pollenName?.let { stringResource(it) } ?: ""
    val dominantIndexName = remember(pollen, dominant, locale, context) {
        dominant?.let { pollen.getIndexName(context, it) } ?: ""
    }

    OriginGlassCard(
        modifier = modifier,
        contentPadding = PaddingValues(18.dp),
        onClick = onClick
    ) {
        OriginSectionHeader(
            title = stringResource(R.string.pollen),
            imageVector = Icons.Outlined.Eco,
            iconTint = pollenColor
        )
        Spacer(modifier = Modifier.height(10.dp))
        Text(
            text = indexName,
            style = typography.metricValue.copy(fontSize = 22.sp),
            color = colors.onGlassPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Spacer(modifier = Modifier.height(8.dp))
        if (dominant != null) {
            Text(
                text = "$dominantName: $dominantIndexName",
                style = typography.captionTabular,
                color = colors.onGlassSecondary,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun OriginClockCard(
    location: Location,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val locale = currentLocale()
    val is12Hour = is12Hour()
    val lifecycleOwner = LocalLifecycleOwner.current
    var now by remember(location.formattedId) { mutableStateOf(Date()) }
    LaunchedEffect(lifecycleOwner, location.formattedId) {
        lifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
            while (true) {
                now = Date()
                val currentMs = System.currentTimeMillis()
                val delayToNextMinute = 60_000L - (currentMs % 60_000L)
                delay(delayToNextMinute.coerceAtLeast(250L))
            }
        }
    }
    val colors = OriginTheme.colors
    val typography = OriginTheme.typography
    val formattedTime = remember(now, location, locale, is12Hour) {
        now.getFormattedTime(location, locale, is12Hour)
    }
    val timeZoneDisplayName = remember(location.timeZone, locale) {
        location.timeZone.getDisplayName(false, java.util.TimeZone.SHORT, locale)
    }

    OriginGlassCard(
        modifier = modifier,
        contentPadding = PaddingValues(18.dp),
        onClick = onClick
    ) {
        OriginSectionHeader(
            title = stringResource(R.string.clock),
            imageVector = Icons.Outlined.Schedule
        )
        Spacer(modifier = Modifier.height(10.dp))
        Text(
            text = formattedTime,
            style = typography.metricValue,
            color = colors.onGlassPrimary
        )
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = timeZoneDisplayName,
            style = typography.captionTabular,
            color = colors.onGlassSecondary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}
