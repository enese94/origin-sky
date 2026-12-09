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
import androidx.compose.ui.graphics.shadow.Shadow
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.colorResource
import androidx.compose.ui.res.dimensionResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.breezyweather.ui.theme.originos.LocalIsOriginAtmosphericSurface
import org.breezyweather.ui.theme.originos.OriginGlassSurfaceRole
import org.breezyweather.ui.theme.originos.OriginTheme
import org.breezyweather.ui.theme.originos.originGlassSurface
import breezyweather.domain.location.model.Location
import com.patrykandpatrick.vico.compose.cartesian.CartesianChartHost
import com.patrykandpatrick.vico.compose.cartesian.axis.HorizontalAxis
import com.patrykandpatrick.vico.compose.cartesian.axis.VerticalAxis
import com.patrykandpatrick.vico.compose.cartesian.axis.rememberAxisGuidelineComponent
import com.patrykandpatrick.vico.compose.cartesian.axis.rememberAxisLabelComponent
import com.patrykandpatrick.vico.compose.cartesian.axis.rememberAxisLineComponent
import com.patrykandpatrick.vico.compose.cartesian.axis.rememberAxisTickComponent
import com.patrykandpatrick.vico.compose.cartesian.data.CartesianChartModelProducer
import com.patrykandpatrick.vico.compose.cartesian.data.CartesianLayerRangeProvider
import com.patrykandpatrick.vico.compose.cartesian.data.CartesianValueFormatter
import com.patrykandpatrick.vico.compose.cartesian.decoration.HorizontalLine
import com.patrykandpatrick.vico.compose.cartesian.layer.ColumnCartesianLayer
import com.patrykandpatrick.vico.compose.cartesian.layer.rememberColumnCartesianLayer
import com.patrykandpatrick.vico.compose.cartesian.marker.CartesianMarkerController
import com.patrykandpatrick.vico.compose.cartesian.marker.CartesianMarkerVisibilityListener
import com.patrykandpatrick.vico.compose.cartesian.marker.DefaultCartesianMarker
import com.patrykandpatrick.vico.compose.cartesian.marker.rememberDefaultCartesianMarker
import com.patrykandpatrick.vico.compose.cartesian.rememberCartesianChart
import com.patrykandpatrick.vico.compose.cartesian.rememberVicoScrollState
import com.patrykandpatrick.vico.compose.common.Fill
import com.patrykandpatrick.vico.compose.common.Insets
import com.patrykandpatrick.vico.compose.common.Position
import com.patrykandpatrick.vico.compose.common.component.TextComponent
import com.patrykandpatrick.vico.compose.common.component.rememberLineComponent
import com.patrykandpatrick.vico.compose.common.component.rememberShapeComponent
import com.patrykandpatrick.vico.compose.common.component.rememberTextComponent
import kotlinx.collections.immutable.ImmutableMap
import kotlinx.collections.immutable.persistentMapOf
import org.breezyweather.R
import org.breezyweather.common.extensions.getFormattedTime
import org.breezyweather.common.extensions.getThemeColor
import org.breezyweather.common.extensions.is12Hour
import org.breezyweather.common.extensions.toCalendarWithTimeZone
import org.breezyweather.common.extensions.toTimezoneSpecificHour
import org.breezyweather.common.extensions.windowHeightInDp
import org.breezyweather.domain.settings.SettingsManager
import org.breezyweather.ui.theme.ThemeManager
import java.util.Calendar
import java.util.Date
import kotlin.math.max

/**
 * A bar chart with time as X-Axis and a formatted value on Y-Axis
 *
 * @param location The location
 * @param modelProducer Model producer containing the data
 * @param maxY max Y value for this chart
 * @param endAxisValueFormatter value formatter for the right side
 * @param markerFormatter value formatter for the marker. Leave empty to hide the marker
 */
@Composable
fun BreezyBarChart(
    location: Location,
    modelProducer: CartesianChartModelProducer,
    theDay: Date,
    maxY: Double,
    endAxisValueFormatter: CartesianValueFormatter,
    barColorFill: Fill,
    modifier: Modifier = Modifier,
    endAxisItemPlacer: VerticalAxis.ItemPlacer = remember {
        VerticalAxis.ItemPlacer.step()
    },
    trendHorizontalLines: ImmutableMap<Double, String> = persistentMapOf(),
    markerFormatter: DefaultCartesianMarker.ValueFormatter? = null,
    markerVisibilityListener: CartesianMarkerVisibilityListener? = null,
    animateIn: Boolean = true,
) {
    val context = LocalContext.current
    val isOrigin = LocalIsOriginAtmosphericSurface.current
    val originColors = OriginTheme.colors

    val settings = remember(context) { SettingsManager.getInstance(context) }
    val isTrendHorizontalLinesEnabled = remember(settings) { settings.isTrendHorizontalLinesEnabled }
    val isElementsAnimationEnabled = remember(settings) { settings.isElementsAnimationEnabled }
    val is12Hour = remember(context) { context.is12Hour }
    val chartHeightDp = remember(context) {
        max(BAR_CHART_HEIGHT_MIN_DP.toFloat(), context.windowHeightInDp.div(4.3f)).dp
    }

    val startingDate = remember(theDay, location.timeZone) {
        theDay.toTimezoneSpecificHour(location.timeZone, 0)
    }
    val endingDate = remember(theDay, location.timeZone) {
        theDay.toCalendarWithTimeZone(location.timeZone).apply {
            add(Calendar.DAY_OF_MONTH, 1)
        }.time.toTimezoneSpecificHour(location.timeZone, 0)
    }
    val cartesianLayerRangeProvider = remember(startingDate, endingDate, maxY) {
        CartesianLayerRangeProvider.fixed(
            minX = startingDate.time.toDouble(),
            maxX = endingDate.time.toDouble(),
            maxY = maxY
        )
    }

    val lineColor = if (isOrigin) {
        originColors.glassDivider
    } else {
        remember(context) {
            Color(context.getThemeColor(com.google.android.material.R.attr.colorOutline))
        }
    }
    val guidelineColor = if (isOrigin) {
        originColors.glassDivider.copy(alpha = 0.65f)
    } else {
        lineColor
    }
    val verticalGuidelineColor = if (isOrigin) {
        originColors.glassDivider.copy(alpha = 0.28f)
    } else {
        lineColor
    }
    val labelColor = if (isOrigin) {
        originColors.onGlassMuted
    } else {
        colorResource(
            if (ThemeManager.isLightTheme(context, location)) {
                R.color.colorTextGrey
            } else {
                R.color.colorTextGrey2nd
            }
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

    val markerTextStyle = remember(isOrigin, originColors.onGlassPrimary, context) {
        TextStyle(
            color = if (isOrigin) {
                originColors.onGlassPrimary
            } else {
                Color(
                    context.getThemeColor(com.google.android.material.R.attr.colorOnPrimary)
                )
            },
            fontSize = if (isOrigin) 11.5.sp else 12.sp,
            fontFamily = FontFamily.SansSerif,
            fontWeight = FontWeight.Medium,
            fontFeatureSettings = "tnum",
            textAlign = TextAlign.Center
        )
    }
    val markerShadows = remember(isOrigin) {
        if (isOrigin) {
            emptyList()
        } else {
            listOf(
                Shadow(
                    radius = LABEL_BACKGROUND_SHADOW_RADIUS_DP.dp,
                    spread = LABEL_BACKGROUND_SHADOW_SPREAD_DP.dp
                )
            )
        }
    }
    val markerBackgroundFill = remember(isOrigin, originColors.glassSurfaceElevated, context) {
        Fill(
            if (isOrigin) {
                originColors.glassSurfaceElevated
            } else {
                Color(context.getThemeColor(androidx.appcompat.R.attr.colorPrimary))
            }
        )
    }
    val marker = rememberDefaultCartesianMarker(
        label = if (markerFormatter == null) {
            // TODO: Report upstream to have a way to hide it
            rememberTextComponent(
                style = TransparentTextStyle
            )
        } else {
            rememberTextComponent(
                style = markerTextStyle,
                background = rememberShapeComponent(
                    fill = markerBackgroundFill,
                    shape = BarMarkerPillShape,
                    shadows = markerShadows
                ),
                padding = Insets(
                    if (isOrigin) 10.dp else dimensionResource(R.dimen.normal_margin),
                    if (isOrigin) 4.dp else dimensionResource(R.dimen.small_margin)
                ),
                minWidth = TextComponent.MinWidth.fixed(40.dp)
            )
        },
        guideline = rememberLineComponent(
            fill = Fill(if (isOrigin) originColors.onGlassMuted.copy(alpha = 0.55f) else labelColor),
            thickness = if (isOrigin) 0.9.dp else 1.dp
        ),
        valueFormatter = markerFormatter ?: remember {
            DefaultCartesianMarker.ValueFormatter.default(colorCode = false)
        }
    )

    val timeValueFormatter = remember(location, context, is12Hour) {
        CartesianValueFormatter { _, value, _ ->
            Date(value.toLong()).getFormattedTime(location, context, is12Hour)
        }
    }
    val bottomAxisItemPlacer = remember(startingDate, location.timeZone) {
        TimeHorizontalAxisItemPlacer(startingDate, location.timeZone)
    }

    val barComponent = rememberLineComponent(
        fill = if (isOrigin) Fill(originColors.accentPrimary) else barColorFill,
        thickness = if (isOrigin) ORIGIN_BAR_THICKNESS_DP.dp else BAR_THICKNESS_DP.dp,
        shape = if (isOrigin) OriginBarShape else ClassicBarShape
    )
    val columnProvider = remember(barComponent) {
        ColumnCartesianLayer.ColumnProvider.series(barComponent)
    }

    val trendLineComponent = rememberLineComponent(
        fill = Fill(guidelineColor),
        thickness = if (isOrigin) 0.7.dp else 1.dp
    )
    val trendLabelComponent = rememberTextComponent(style = axisLabelStyle)
    val decorations = remember(
        isTrendHorizontalLinesEnabled,
        trendHorizontalLines,
        trendLineComponent,
        trendLabelComponent
    ) {
        if (isTrendHorizontalLinesEnabled && trendHorizontalLines.isNotEmpty()) {
            trendHorizontalLines.entries.map { line ->
                HorizontalLine(
                    y = { line.key },
                    verticalLabelPosition = Position.Vertical.Bottom,
                    line = trendLineComponent,
                    labelComponent = trendLabelComponent,
                    label = { line.value }
                )
            }
        } else {
            emptyList()
        }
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
            rememberCartesianChart(
                rememberColumnCartesianLayer(
                    columnProvider = columnProvider,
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
                    itemPlacer = endAxisItemPlacer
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
                decorations = decorations,
                marker = marker,
                markerVisibilityListener = markerVisibilityListener,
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
                    shape = BarChartPlateShape,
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

private val BarChartPlateShape = RoundedCornerShape(22.dp)
private val BarMarkerPillShape = RoundedCornerShape(50)
private val OriginBarShape = RoundedCornerShape(topStartPercent = 50, topEndPercent = 50)
private val ClassicBarShape = RoundedCornerShape(15)
private val TransparentTextStyle = TextStyle(color = Color.Transparent)
private const val BAR_CHART_HEIGHT_MIN_DP = 100
private const val BAR_THICKNESS_DP = 500f
private const val ORIGIN_BAR_THICKNESS_DP = 7f
private const val LABEL_BACKGROUND_SHADOW_RADIUS_DP = 4
private const val LABEL_BACKGROUND_SHADOW_SPREAD_DP = 2
