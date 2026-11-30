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

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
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
import androidx.compose.runtime.LaunchedEffect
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
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import breezyweather.domain.location.model.Location
import kotlinx.coroutines.delay
import org.breezyweather.R
import org.breezyweather.common.extensions.currentLocale
import org.breezyweather.common.extensions.formatMeasure
import org.breezyweather.common.extensions.formatPercent
import org.breezyweather.common.extensions.formatValue
import org.breezyweather.common.extensions.getCalendarMonth
import breezyweather.domain.weather.model.MoonPhase
import org.breezyweather.common.extensions.getDescriptionCompose
import org.breezyweather.common.extensions.getFormattedTime
import org.breezyweather.common.extensions.getVisibilityDescription
import org.breezyweather.common.extensions.is12Hour
import org.breezyweather.domain.weather.index.PollenIndex
import org.breezyweather.domain.weather.index.PollutantIndex
import org.breezyweather.domain.weather.model.getColor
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
import org.breezyweather.ui.theme.originos.OriginTheme
import org.breezyweather.ui.theme.originos.components.OriginGlassCard
import org.breezyweather.ui.theme.originos.components.OriginSectionHeader
import org.breezyweather.unit.formatting.UnitWidth
import org.breezyweather.unit.temperature.TemperatureUnit
import java.util.Calendar
import java.util.Date
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

@Composable
fun OriginAirQualityCard(
    location: Location,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val weather = location.weather ?: return
    val aqi = weather.validAirQuality ?: return
    val score = aqi.getIndex() ?: return
    val level = aqi.getName(context) ?: ""
    val desc = aqi.getDescription(context) ?: ""
    val colors = OriginTheme.colors
    val typography = OriginTheme.typography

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

        // Continuous chromatic AQI bar (Green -> Yellow -> Orange -> Red -> Purple -> Maroon)
        val fraction = (score / 250f).coerceIn(0f, 1f)
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(8.dp)
        ) {
            val r = size.height / 2f
            drawRoundRect(
                brush = Brush.horizontalGradient(
                    colors = listOf(
                        Color(0xFF34D399),
                        Color(0xFFFBBF24),
                        Color(0xFFFB923C),
                        Color(0xFFF87171),
                        Color(0xFFC084FC),
                        Color(0xFF9F1239)
                    )
                ),
                size = size,
                cornerRadius = CornerRadius(r, r)
            )
            val markerX = (size.width * fraction).coerceIn(r, size.width - r)
            drawCircle(
                color = Color(0x660F172A),
                radius = r * 1.4f,
                center = Offset(markerX, size.height * 0.5f)
            )
            drawCircle(
                color = Color(0xFFF8FAFC),
                radius = r * 1.0f,
                center = Offset(markerX, size.height * 0.5f)
            )
        }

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
                            .clip(RoundedCornerShape(12.dp))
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
    val wind = location.weather?.current?.wind ?: return
    if (!wind.isValid) return
    val colors = OriginTheme.colors
    val typography = OriginTheme.typography
    val speedValueOnly = wind.speed?.formatValue(context, UnitWidth.NARROW) ?: "--"
    val beaufortText = wind.speed?.inBeaufort?.toString() ?: speedValueOnly
    val dirLabel = wind.getDirection(context, short = true) ?: ""

    val animatedDegree by animateFloatAsState(
        targetValue = (wind.degree?.takeIf { it >= 0.0 } ?: 0.0).toFloat(),
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessLow
        ),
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
                                    rotate(degrees = animatedDegree, pivot = center) {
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
private fun WindStatRow(label: String, value: String) {
    val colors = OriginTheme.colors
    val typography = OriginTheme.typography
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = typography.bodyCompact.copy(fontSize = 13.sp),
            color = colors.onGlassSecondary
        )
        Text(
            text = value,
            style = typography.bodyCompact.copy(fontSize = 14.sp, fontWeight = FontWeight.SemiBold),
            color = colors.onGlassPrimary
        )
    }
}

@Composable
fun OriginUvCard(
    location: Location,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val uv = location.weather?.current?.uV ?: location.weather?.today?.uV ?: return
    val score = uv.index ?: return
    val colors = OriginTheme.colors
    val typography = OriginTheme.typography

    OriginGlassCard(
        modifier = modifier.heightIn(min = 188.dp),
        contentPadding = PaddingValues(18.dp),
        onClick = onClick
    ) {
        OriginSectionHeader(
            title = stringResource(R.string.uv_index),
            imageVector = Icons.Outlined.WbSunny,
            iconTint = Color(uv.getUVColor(context))
        )
        Spacer(modifier = Modifier.height(14.dp))
        val fraction = (score.toFloat() / 11f).coerceIn(0f, 1f)
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(6.dp)
        ) {
            val r = size.height / 2f
            drawRoundRect(
                brush = Brush.horizontalGradient(
                    colors = listOf(
                        Color(0xFF34D399),
                        Color(0xFFFBBF24),
                        Color(0xFFFB923C),
                        Color(0xFFF87171),
                        Color(0xFFC084FC)
                    )
                ),
                size = size,
                cornerRadius = CornerRadius(r, r)
            )
            val markerX = (size.width * fraction).coerceIn(r, size.width - r)
            drawCircle(
                color = Color(0xFFF8FAFC),
                radius = r * 1.4f,
                center = Offset(markerX, size.height * 0.5f)
            )
        }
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
            text = uv.getLevel(context) ?: "",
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
    val tempObj = location.weather?.current?.temperature ?: return
    val feelsLike = tempObj.feelsLikeTemperature ?: return
    val actual = tempObj.temperature
    val colors = OriginTheme.colors
    val typography = OriginTheme.typography

    val diff = if (actual != null) {
        (feelsLike.value - actual.value)
    } else {
        0L
    }

    val valueOnly = feelsLike.formatValue(context, temperatureUnit, UnitWidth.NARROW)
    val unitSuffix = feelsLike.formatMeasure(context, temperatureUnit, UnitWidth.NARROW, UnitWidth.NARROW)
        .removePrefix(valueOnly)
        .trim()
    val thermalFraction = ((feelsLike.inCelsius.toFloat() + 10f) / 50f).coerceIn(0.06f, 0.94f)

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
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(6.dp)
        ) {
            val r = size.height / 2f
            drawRoundRect(
                brush = Brush.horizontalGradient(
                    colors = listOf(
                        Color(0xFF38BDF8),
                        Color(0xFF2DD4BF),
                        Color(0xFFFACC15),
                        Color(0xFFFB923C),
                        Color(0xFFF43F5E)
                    )
                ),
                size = size,
                cornerRadius = CornerRadius(r, r)
            )
            val markerX = (size.width * thermalFraction).coerceIn(r, size.width - r)
            drawCircle(
                color = Color(0xFFF8FAFC),
                radius = r * 1.4f,
                center = Offset(markerX, size.height * 0.5f)
            )
        }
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

@Composable
fun OriginPrecipitationCard(
    location: Location,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val weather = location.weather ?: return
    val todayPrecip = weather.today?.day?.precipitation?.total
        ?: weather.today?.night?.precipitation?.total
        ?: return
    val prob = maxOf(
        weather.today?.day?.precipitationProbability?.total?.inPercent?.roundToInt() ?: 0,
        weather.today?.night?.precipitationProbability?.total?.inPercent?.roundToInt() ?: 0
    )
    val colors = OriginTheme.colors
    val typography = OriginTheme.typography

    OriginGlassCard(
        modifier = modifier,
        contentPadding = PaddingValues(18.dp),
        onClick = onClick
    ) {
        OriginSectionHeader(
            title = stringResource(R.string.precipitation),
            imageVector = Icons.Outlined.WaterDrop,
            iconTint = colors.accentPrimary
        )
        Spacer(modifier = Modifier.height(10.dp))
        Text(
            text = todayPrecip.formatMeasure(context, valueWidth = UnitWidth.SHORT, unitWidth = UnitWidth.SHORT),
            style = typography.metricValue,
            color = colors.onGlassPrimary,
            maxLines = 1
        )
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = "${stringResource(R.string.precipitation_probability)}: $prob%",
            style = typography.captionTabular,
            color = colors.onGlassSecondary,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )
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
    val current = location.weather?.current ?: return
    val humidity = current.relativeHumidity ?: return
    val colors = OriginTheme.colors
    val typography = OriginTheme.typography

    val humidityValue = humidity.formatValue(context, UnitWidth.NARROW)

    OriginGlassCard(
        modifier = modifier.heightIn(min = 188.dp),
        contentPadding = PaddingValues(18.dp),
        onClick = onClick
    ) {
        OriginSectionHeader(
            title = stringResource(R.string.humidity),
            imageVector = Icons.Outlined.WaterDrop
        )
        Spacer(modifier = Modifier.height(54.dp))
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
        current.dewPoint?.let { dewPoint ->
            Text(
                text = stringResource(
                    R.string.origin_humidity_dew_point_desc,
                    dewPoint.formatMeasure(context, temperatureUnit, UnitWidth.NARROW, UnitWidth.NARROW)
                ),
                style = typography.bodyCompact.copy(fontSize = 14.sp, fontWeight = FontWeight.Medium),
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
    val weather = location.weather ?: return
    val pressure = weather.current?.pressure ?: return
    val hpa = pressure.inHectopascals.toFloat()
    val trend = remember(weather) { YesterdayComparisonHelper.getPressureTrend(weather) }
    val trendLabel = stringResource(trend.labelRes)
    val pressureValue = pressure.formatValue(context, UnitWidth.NARROW)
    val pressureUnit = pressure.formatMeasure(context, UnitWidth.NARROW, UnitWidth.SHORT)
        .removePrefix(pressureValue)
        .trim()
    val colors = OriginTheme.colors
    val typography = OriginTheme.typography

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
            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(74.dp)
            ) {
                val radius = (size.height * 0.68f).coerceAtMost(size.width * 0.44f)
                val center = Offset(size.width * 0.5f, size.height * 0.72f)
                val totalTicks = 28
                val startDeg = -195f
                val sweepDeg = 210f
                val activeIndex = (norm * (totalTicks - 1)).roundToInt().coerceIn(0, totalTicks - 1)

                for (i in 0 until totalTicks) {
                    val deg = startDeg + (i.toFloat() / (totalTicks - 1)) * sweepDeg
                    val rad = deg * PI / 180.0
                    val isActive = i == activeIndex
                    val innerR = if (isActive) radius - 9.dp.toPx() else radius - 6.dp.toPx()
                    val outerR = if (isActive) radius + 2.dp.toPx() else radius
                    drawLine(
                        color = if (isActive) Color(0xFFF8FAFC) else Color.White.copy(alpha = 0.28f),
                        start = Offset(
                            center.x + (innerR * cos(rad)).toFloat(),
                            center.y + (innerR * sin(rad)).toFloat()
                        ),
                        end = Offset(
                            center.x + (outerR * cos(rad)).toFloat(),
                            center.y + (outerR * sin(rad)).toFloat()
                        ),
                        strokeWidth = if (isActive) 3.dp.toPx() else 1.8.dp.toPx(),
                        cap = StrokeCap.Round
                    )
                }
            }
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
                        .clip(RoundedCornerShape(9.dp))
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
    val visibility = location.weather?.current?.visibility ?: return
    val visValue = visibility.formatValue(context, UnitWidth.NARROW)
    val visUnit = visibility.formatMeasure(context, UnitWidth.NARROW, UnitWidth.SHORT)
        .removePrefix(visValue)
        .trim()
    val colors = OriginTheme.colors
    val typography = OriginTheme.typography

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
        // Radar-fan dotted matrix matching vivo OriginOS Visibility card
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(66.dp)
        ) {
            val origin = Offset(size.width * 0.5f, size.height - 6.dp.toPx())
            val arcRadii = listOf(14.dp.toPx(), 27.dp.toPx(), 40.dp.toPx(), 53.dp.toPx())
            val arcAnglesDeg = listOf(
                listOf(-30f, 0f, 30f),
                listOf(-38f, -18f, 0f, 18f, 38f),
                listOf(-42f, -24f, -10f, 10f, 24f, 42f),
                listOf(-36f, -16f, 0f, 16f, 36f)
            )
            val topCenterY = origin.y - arcRadii.last()

            // Center beam
            drawLine(
                color = Color(0xFFF8FAFC),
                start = origin,
                end = Offset(origin.x, topCenterY),
                strokeWidth = 3.2.dp.toPx(),
                cap = StrokeCap.Round
            )

            arcRadii.forEachIndexed { ringIdx, r ->
                arcAnglesDeg[ringIdx].forEach { deg ->
                    val rad = (deg - 90f) * PI / 180.0
                    val dotCenter = Offset(
                        origin.x + (r * cos(rad)).toFloat(),
                        origin.y + (r * sin(rad)).toFloat()
                    )
                    val isCenterDot = deg == 0f
                    val alpha = if (isCenterDot) 0.96f else (0.72f - kotlin.math.abs(deg) / 110f).coerceIn(0.32f, 0.78f)
                    drawCircle(
                        color = Color(0xFFF8FAFC).copy(alpha = alpha),
                        radius = if (isCenterDot) 3.4.dp.toPx() else 3.2.dp.toPx(),
                        center = dotCenter
                    )
                }
            }
            drawCircle(
                color = Color(0xFFF8FAFC),
                radius = 3.6.dp.toPx(),
                center = origin
            )
        }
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
        visibility.getVisibilityDescription(context)?.let { desc ->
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
                    .clip(RoundedCornerShape(999.dp))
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

                    val fullPath = Path().apply {
                        for (i in 0..steps) {
                            val t = i.toFloat() / steps
                            val x = leftPad + (rightPad - leftPad) * t
                            val y = curveY(t)
                            if (i == 0) moveTo(x, y) else lineTo(x, y)
                        }
                    }
                    val fullStroke = Stroke(width = 2.4.dp.toPx(), cap = StrokeCap.Round)
                    val fullTrackColor = Color.White.copy(alpha = 0.14f)

                    val litSteps = (orbProgress * steps).roundToInt().coerceIn(1, steps)
                    val litPath = Path().apply {
                        for (i in 0..litSteps) {
                            val t = i.toFloat() / steps
                            val x = leftPad + (rightPad - leftPad) * t
                            val y = curveY(t)
                            if (i == 0) moveTo(x, y) else lineTo(x, y)
                        }
                    }
                    val litStroke = Stroke(width = 2.6.dp.toPx(), cap = StrokeCap.Round)
                    val litTrackColor = Color.White.copy(alpha = 0.34f)

                    val orbCenter = Offset(
                        leftPad + (rightPad - leftPad) * orbProgress,
                        curveY(orbProgress)
                    )
                    val outerOrbRadius = 9.5.dp.toPx()
                    val outerOrbBgColor = Color(0xFF334155)
                    val outerOrbBorderColor = Color.White.copy(alpha = 0.65f)
                    val outerOrbBorderStroke = Stroke(width = 1.dp.toPx())
                    val sunCoreRadius = 4.6.dp.toPx()
                    val sunCoreColor = Color(0xFFFEF08A)
                    val moonCoreRadius = 4.2.dp.toPx()
                    val moonCoreColor = Color(0xFFF8FAFC)
                    val moonCutoutRadius = 3.6.dp.toPx()
                    val moonCutoutCenter = Offset(orbCenter.x + 2.2.dp.toPx(), orbCenter.y - 1.2.dp.toPx())

                    onDrawBehind {
                        drawPath(path = fullPath, color = fullTrackColor, style = fullStroke)
                        drawPath(path = litPath, color = litTrackColor, style = litStroke)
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
                            drawCircle(color = outerOrbBgColor, radius = moonCutoutRadius, center = moonCutoutCenter)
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
                    text = sun.riseDate?.getFormattedTime(location, locale, is12Hour) ?: "--",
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
                        text = moon.riseDate?.getFormattedTime(location, locale, is12Hour) ?: "--",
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
                    text = sun.setDate?.getFormattedTime(location, locale, is12Hour) ?: "--",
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
                        text = moon.setDate?.getFormattedTime(location, locale, is12Hour) ?: "--",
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
    val context = LocalContext.current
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
            Canvas(modifier = Modifier.size(40.dp)) {
                val r = size.minDimension * 0.45f
                val center = Offset(size.width * 0.5f, size.height * 0.5f)
                drawCircle(color = Color(0xFF1E293B), radius = r, center = center)
                val litFrac = (illuminationPct / 100f).coerceIn(0.05f, 1f)
                drawCircle(
                    color = Color(0xFFE2E8F0).copy(alpha = 0.25f + 0.75f * litFrac),
                    radius = r * (0.4f + 0.6f * litFrac),
                    center = Offset(
                        center.x + (if (angle <= 180.0) r * (1f - litFrac) * 0.35f else -r * (1f - litFrac) * 0.35f),
                        center.y
                    )
                )
                drawCircle(
                    color = colors.glassBorderSpecular,
                    radius = r,
                    center = center,
                    style = Stroke(width = 1.dp.toPx())
                )
            }
        }
        Spacer(modifier = Modifier.height(8.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = moonAstro?.riseDate?.getFormattedTime(location, locale, is12Hour) ?: "--",
                style = typography.captionTabular,
                color = colors.onGlassSecondary
            )
            Text(
                text = moonAstro?.setDate?.getFormattedTime(location, locale, is12Hour) ?: "--",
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
    val month = (weather.today?.date ?: Date()).getCalendarMonth(location)
    val normals = weather.normals[month]
    val comp = remember(location, temperatureUnit) {
        YesterdayComparisonHelper.getYesterdayComparison(context, location, temperatureUnit)
    }
    val normalDeltaLabel = remember(location, temperatureUnit) {
        YesterdayComparisonHelper.getNormalsDeltaLabel(context, location, temperatureUnit)
    }

    val referenceTemp = normals?.daytimeTemperature ?: comp?.yesterdayHigh ?: return
    val referenceTitle = if (normals?.daytimeTemperature != null) {
        stringResource(R.string.origin_averages_normal_high)
    } else {
        stringResource(R.string.origin_averages_yesterday_high)
    }
    val subtitle = normalDeltaLabel ?: comp?.label ?: ""

    val colors = OriginTheme.colors
    val typography = OriginTheme.typography

    OriginGlassCard(
        modifier = modifier,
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
                    text = todayHigh.formatMeasure(context, temperatureUnit, UnitWidth.NARROW, UnitWidth.NARROW),
                    style = typography.metricValue.copy(fontSize = 24.sp),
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
                    text = referenceTemp.formatMeasure(context, temperatureUnit, UnitWidth.NARROW, UnitWidth.NARROW),
                    style = typography.metricValue.copy(fontSize = 24.sp),
                    color = colors.onGlassSecondary
                )
                Text(
                    text = referenceTitle,
                    style = typography.captionTabular.copy(fontSize = 11.sp),
                    color = colors.onGlassMuted
                )
            }
        }
        if (subtitle.isNotBlank()) {
            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = subtitle,
                style = typography.captionTabular,
                color = colors.onGlassSecondary,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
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
    val pollen = location.weather?.today?.pollen ?: return
    val globalIndex = pollen.getIndex() ?: return
    val dominant = pollen.getPollenWithMaxIndex()
    val colors = OriginTheme.colors
    val typography = OriginTheme.typography

    val dominantName = dominant?.pollenName?.let { stringResource(it) } ?: ""
    val dominantIndexName = dominant?.let { pollen.getIndexName(context, it) } ?: ""

    OriginGlassCard(
        modifier = modifier,
        contentPadding = PaddingValues(18.dp),
        onClick = onClick
    ) {
        OriginSectionHeader(
            title = stringResource(R.string.pollen),
            imageVector = Icons.Outlined.Eco,
            iconTint = Color(PollenIndex.getPollenIndexToColor(context, globalIndex))
        )
        Spacer(modifier = Modifier.height(10.dp))
        Text(
            text = pollen.getIndexName(context) ?: globalIndex.toString(),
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
            text = now.getFormattedTime(location, locale, is12Hour),
            style = typography.metricValue,
            color = colors.onGlassPrimary
        )
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = location.timeZone.getDisplayName(false, java.util.TimeZone.SHORT, locale),
            style = typography.captionTabular,
            color = colors.onGlassSecondary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}
