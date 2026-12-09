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

package org.breezyweather.ui.common.charts.compose

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.colorResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.graphics.ColorUtils
import com.patrykandpatrick.vico.compose.common.Insets
import org.breezyweather.ui.theme.originos.LocalIsOriginAtmosphericSurface
import org.breezyweather.ui.theme.originos.OriginGlassSurfaceRole
import org.breezyweather.ui.theme.originos.OriginTheme
import org.breezyweather.ui.theme.originos.originGlassSurface
import breezyweather.domain.location.model.Location
import com.patrykandpatrick.vico.compose.cartesian.CartesianChartHost
import com.patrykandpatrick.vico.compose.cartesian.axis.Axis
import com.patrykandpatrick.vico.compose.cartesian.axis.HorizontalAxis
import com.patrykandpatrick.vico.compose.cartesian.axis.VerticalAxis
import com.patrykandpatrick.vico.compose.cartesian.axis.rememberAxisGuidelineComponent
import com.patrykandpatrick.vico.compose.cartesian.axis.rememberAxisLabelComponent
import com.patrykandpatrick.vico.compose.cartesian.axis.rememberAxisLineComponent
import com.patrykandpatrick.vico.compose.cartesian.axis.rememberAxisTickComponent
import com.patrykandpatrick.vico.compose.cartesian.data.CartesianChartModelProducer
import com.patrykandpatrick.vico.compose.cartesian.data.CartesianLayerRangeProvider
import com.patrykandpatrick.vico.compose.cartesian.data.CartesianValueFormatter
import com.patrykandpatrick.vico.compose.cartesian.layer.LineCartesianLayer
import com.patrykandpatrick.vico.compose.cartesian.layer.rememberLine
import com.patrykandpatrick.vico.compose.cartesian.layer.rememberLineCartesianLayer
import com.patrykandpatrick.vico.compose.cartesian.marker.CartesianMarkerController
import com.patrykandpatrick.vico.compose.cartesian.rememberCartesianChart
import com.patrykandpatrick.vico.compose.cartesian.rememberVicoScrollState
import com.patrykandpatrick.vico.compose.common.Fill
import kotlinx.collections.immutable.ImmutableList
import org.breezyweather.R
import org.breezyweather.common.extensions.getFormattedTime
import org.breezyweather.common.extensions.getThemeColor
import org.breezyweather.common.extensions.is12Hour
import org.breezyweather.common.extensions.isRtl
import org.breezyweather.common.extensions.toDate
import org.breezyweather.common.extensions.windowHeightInDp
import org.breezyweather.domain.settings.SettingsManager
import org.breezyweather.ui.theme.ThemeManager
import java.util.Date
import kotlin.math.PI
import kotlin.math.max
import kotlin.math.roundToInt

/**
 * A line chart with time as X-Axis and a formatted value on Y-Axis
 *
 * @param location The location
 * @param modelProducer Model producer containing the data
 * @param endAxisValueFormatter value formatter for the right side
 */
@Composable
fun EphemerisChart(
    location: Location,
    modelProducer: CartesianChartModelProducer,
    endAxisValueFormatter: CartesianValueFormatter,
    lineColors: ImmutableList<Int>,
    startingDate: Long,
    endingDate: Long,
    modifier: Modifier = Modifier,
    animateIn: Boolean = true,
) {
    val context = LocalContext.current
    val isOrigin = LocalIsOriginAtmosphericSurface.current
    val originColors = OriginTheme.colors

    val isElementsAnimationEnabled = remember(context) {
        SettingsManager.getInstance(context).isElementsAnimationEnabled
    }
    val is12Hour = remember(context) { context.is12Hour }
    val isRtl = remember(context) { context.isRtl }
    val chartHeightDp = remember(context) {
        max(LINE_CHART_HEIGHT_MIN_DP.toFloat(), context.windowHeightInDp.div(4.3f)).dp
    }

    // 90 is the zenith, but add a safe-zone
    val cartesianLayerRangeProvider = remember(startingDate, endingDate) {
        CartesianLayerRangeProvider.fixed(
            minX = startingDate.toDouble(),
            maxX = endingDate.toDouble(),
            minY = -90.0,
            maxY = 90.0
        )
    }

    val timeValueFormatter = remember(location, context, is12Hour) {
        CartesianValueFormatter { _, value, _ ->
            Date(value.toLong()).getFormattedTime(location, context, is12Hour)
        }
    }
    val bottomAxisItemPlacer = remember(startingDate, location.timeZone) {
        TimeHorizontalAxisItemPlacer(startingDate.toDate(), location.timeZone)
    }

    val lineColor = if (isOrigin) {
        originColors.glassDivider
    } else {
        remember(context) {
            Color(context.getThemeColor(com.google.android.material.R.attr.colorOutline))
        }
    }
    val guidelineColor = if (isOrigin) originColors.glassDivider.copy(alpha = 0.65f) else lineColor
    val verticalGuidelineColor = if (isOrigin) originColors.glassDivider.copy(alpha = 0.28f) else lineColor
    val labelColor = if (isOrigin) {
        originColors.onGlassMuted
    } else {
        colorResource(
            if (ThemeManager.isLightTheme(context, location)) R.color.colorTextGrey else R.color.colorTextGrey2nd
        )
    }
    val axisLabelStyle = remember(isOrigin, labelColor) {
        if (isOrigin) {
            TextStyle(
                color = labelColor,
                fontSize = 10.5.sp,
                fontFamily = FontFamily.SansSerif,
                fontWeight = FontWeight.Normal,
                fontFeatureSettings = "tnum"
            )
        } else {
            TextStyle(color = labelColor)
        }
    }
    val strokeThickness = if (isOrigin) ORIGIN_LINE_THICKNESS_DP.dp else LINE_THICKNESS_DP.dp
    val areaAlpha = if (isOrigin) 0.24f else 0.5f

    val verticalAxisPos = if (isRtl) Axis.Position.Vertical.Start else Axis.Position.Vertical.End
    val lineStroke = remember(strokeThickness) {
        LineCartesianLayer.LineStroke.Continuous(strokeThickness)
    }
    val lineInterpolator = remember {
        LineCartesianLayer.Interpolator.cubic(
            curvature = ((PI - 2.0) / PI).toFloat()
        )
    }
    val lineSpecs = remember(lineColors, verticalAxisPos, areaAlpha) {
        val belowAlpha = (255 * 0.42).roundToInt()
        val areaAlphaInt = (255 * areaAlpha).roundToInt()
        lineColors.map { fillColor ->
            val lineFill = LineCartesianLayer.LineFill.colorScale(verticalAxisPos) {
                Color(fillColor) at 0.1f
                Color(ColorUtils.setAlphaComponent(fillColor, belowAlpha)) at -0.1f
            }
            val areaFill = LineCartesianLayer.AreaFill.colorScale(verticalAxisPos) {
                Color(ColorUtils.setAlphaComponent(fillColor, areaAlphaInt)) at 0.1f
                Color.Transparent at -0.1f
            }
            lineFill to areaFill
        }
    }
    val lines = lineSpecs.map { (lineFill, areaFill) ->
        LineCartesianLayer.rememberLine(
            fill = lineFill,
            stroke = lineStroke,
            areaFill = areaFill,
            interpolator = lineInterpolator
        )
    }
    val lineProvider = remember(lines) {
        LineCartesianLayer.LineProvider.series(lines)
    }

    val shouldReveal = animateIn && isElementsAnimationEnabled
    val revealProgress = remember(modelProducer) { Animatable(if (shouldReveal) 0f else 1f) }
    LaunchedEffect(modelProducer, shouldReveal) {
        if (shouldReveal && revealProgress.value < 1f) {
            withFrameNanos { }
            withFrameNanos { }
            revealProgress.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = 420, easing = FastOutSlowInEasing)
            )
        } else if (!shouldReveal) {
            revealProgress.snapTo(1f)
        }
    }

    val chartHost: @Composable (Modifier) -> Unit = { hostModifier ->
        CartesianChartHost(
            chart = rememberCartesianChart(
                rememberLineCartesianLayer(
                    lineProvider = lineProvider,
                    rangeProvider = cartesianLayerRangeProvider
                ),
                endAxis = VerticalAxis.rememberEnd(
                    line = if (isOrigin) null else rememberAxisLineComponent(fill = Fill(lineColor)),
                    label = rememberAxisLabelComponent(
                        style = axisLabelStyle,
                        margins = if (isOrigin) Insets(start = 6.dp) else Insets.Zero
                    ),
                    valueFormatter = endAxisValueFormatter,
                    tick = if (isOrigin) null else rememberAxisTickComponent(fill = Fill(lineColor)),
                    guideline = rememberAxisGuidelineComponent(
                        fill = Fill(guidelineColor),
                        thickness = if (isOrigin) 0.6.dp else 1.dp
                    ),
                    itemPlacer = remember {
                        SpecificVerticalAxisItemPlacer(listOf(0.0, 90.0))
                    }
                ),
                bottomAxis = HorizontalAxis.rememberBottom(
                    line = rememberAxisLineComponent(
                        fill = Fill(lineColor),
                        thickness = if (isOrigin) 0.8.dp else 1.dp
                    ),
                    label = rememberAxisLabelComponent(
                        style = axisLabelStyle,
                        margins = if (isOrigin) Insets(top = 4.dp) else Insets.Zero
                    ),
                    valueFormatter = timeValueFormatter,
                    tick = if (isOrigin) null else rememberAxisTickComponent(fill = Fill(lineColor)),
                    guideline = rememberAxisGuidelineComponent(
                        fill = Fill(verticalGuidelineColor),
                        thickness = if (isOrigin) 0.6.dp else 1.dp
                    ),
                    itemPlacer = bottomAxisItemPlacer
                ),
                markerController = CartesianMarkerController.rememberShowOnPress(consumeMoveEvents = true)
            ),
            modelProducer = modelProducer,
            modifier = hostModifier
                .height(chartHeightDp)
                .drawWithContent {
                    val p = revealProgress.value
                    if (p >= 1f) {
                        drawContent()
                    } else if (p > 0f) {
                        clipRect(right = size.width * p) {
                            this@drawWithContent.drawContent()
                        }
                    }
                },
            scrollState = rememberVicoScrollState(scrollEnabled = false),
            animateIn = false,
            animationSpec = null
        )
    }

    if (isOrigin) {
        Box(
            modifier = modifier
                .fillMaxWidth()
                .originGlassSurface(
                    shape = EphemerisChartPlateShape,
                    role = OriginGlassSurfaceRole.CHART_PLATE
                )
                .padding(horizontal = 12.dp, vertical = 10.dp)
        ) {
            chartHost(Modifier.fillMaxWidth())
        }
    } else {
        chartHost(modifier)
    }
}

private val EphemerisChartPlateShape = RoundedCornerShape(22.dp)
private const val LINE_CHART_HEIGHT_MIN_DP = 100
private const val LINE_THICKNESS_DP = 5f
private const val ORIGIN_LINE_THICKNESS_DP = 2.2f
