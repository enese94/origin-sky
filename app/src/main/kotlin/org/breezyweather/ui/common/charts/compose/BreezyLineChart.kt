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
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.shadow.Shadow
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.colorResource
import androidx.compose.ui.res.dimensionResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.graphics.ColorUtils
import org.breezyweather.ui.theme.originos.LocalIsOriginAtmosphericSurface
import org.breezyweather.ui.theme.originos.OriginGlassSurfaceRole
import org.breezyweather.ui.theme.originos.OriginTheme
import org.breezyweather.ui.theme.originos.originGlassSurface
import breezyweather.domain.location.model.Location
import com.patrykandpatrick.vico.compose.cartesian.CartesianChartHost
import com.patrykandpatrick.vico.compose.cartesian.axis.Axis
import com.patrykandpatrick.vico.compose.cartesian.axis.BaseAxis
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
import com.patrykandpatrick.vico.compose.cartesian.layer.LineCartesianLayer
import com.patrykandpatrick.vico.compose.cartesian.layer.rememberLine
import com.patrykandpatrick.vico.compose.cartesian.layer.rememberLineCartesianLayer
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
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.ImmutableMap
import kotlinx.collections.immutable.persistentListOf
import kotlinx.collections.immutable.persistentMapOf
import org.breezyweather.R
import org.breezyweather.common.extensions.getFormattedTime
import org.breezyweather.common.extensions.getThemeColor
import org.breezyweather.common.extensions.is12Hour
import org.breezyweather.common.extensions.isRtl
import org.breezyweather.common.extensions.toCalendarWithTimeZone
import org.breezyweather.common.extensions.toTimezoneSpecificHour
import org.breezyweather.common.extensions.windowHeightInDp
import org.breezyweather.domain.settings.SettingsManager
import org.breezyweather.ui.theme.ThemeManager
import java.util.Calendar
import java.util.Date
import kotlin.math.max
import kotlin.math.roundToInt

/**
 * A line chart with time as X-Axis and a formatted value on Y-Axis
 *
 * @param location The location
 * @param modelProducer Model producer containing the data
 * @param maxY max Y value for this chart
 * @param endAxisValueFormatter value formatter for the right side
 * @param markerFormatter value formatter for the marker. Leave empty to hide the marker
 * @param topAxisValueFormatter text value formatter for a top axis. Leave null to draw no top
 *   axis. Use this for plain text labels; for images (e.g. weather condition icons, trend
 *   arrows), use [topIconValues]/[topIconProvider] instead.
 * @param topAxisItemPlacer decides which x values the top axis shows a label for.
 * @param topAxisSize the size reserved for the top axis.
 * @param topIconValues the x values for which an icon may be drawn above the chart. Leave empty
 *   to draw no icons and reserve no space for them. Not every value necessarily gets an icon:
 *   some may be skipped if there isn't room for all of them, the same way top axis labels used to
 *   be skipped in the past.
 * @param topIconProvider returns the icon to draw for a given x value (one of [topIconValues]),
 *   or null to draw nothing for it.
 * @param topIconTint if non-null, tints icons with this color. Use this for monochrome icons,
 *   such as arrows. Leave null for full-color icons, such as weather condition icons.
 */
@Composable
fun BreezyLineChart(
    location: Location,
    modelProducer: CartesianChartModelProducer,
    theDay: Date,
    maxY: Double,
    endAxisValueFormatter: CartesianValueFormatter,
    colors: ImmutableList<ImmutableMap<Float, Color>>,
    modifier: Modifier = Modifier,
    topAxisValueFormatter: CartesianValueFormatter? = null,
    topAxisItemPlacer: HorizontalAxis.ItemPlacer = remember {
        HorizontalAxis.ItemPlacer.aligned(
            shiftExtremeLines = false,
            addExtremeLabelPadding = false,
            shiftExtremeLabels = true
        )
    },
    topAxisSize: BaseAxis.Size = BaseAxis.Size.Auto(),
    topIconValues: ImmutableList<Long> = persistentListOf(),
    topIconProvider: (x: Long) -> ImageBitmap? = { null },
    topIconTint: Color? = null,
    endAxisItemPlacer: VerticalAxis.ItemPlacer = remember {
        VerticalAxis.ItemPlacer.step()
    },
    trendHorizontalLines: ImmutableMap<Double, String> = persistentMapOf(),
    minY: Double? = null,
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
    val isRtl = remember(context) { context.isRtl }
    val chartHeightDp = remember(context) {
        max(LINE_CHART_HEIGHT_MIN_DP.toFloat(), context.windowHeightInDp.div(4.3f)).dp
    }

    val startingDate = remember(theDay, location.timeZone) {
        theDay.toTimezoneSpecificHour(location.timeZone, 0)
    }
    val endingDate = remember(theDay, location.timeZone) {
        theDay.toCalendarWithTimeZone(location.timeZone).apply {
            add(Calendar.DAY_OF_MONTH, 1)
        }.time.toTimezoneSpecificHour(location.timeZone, 0)
    }
    val cartesianLayerRangeProvider = remember(startingDate, endingDate, minY, maxY) {
        CartesianLayerRangeProvider.fixed(
            minX = startingDate.time.toDouble(),
            maxX = endingDate.time.toDouble(),
            minY = minY,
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
    val areaAlpha = if (isOrigin) 0.22f else 0.5f

    val markerTextStyle = remember(isOrigin, originColors.onGlassPrimary, context) {
        TextStyle(
            color = if (isOrigin) {
                originColors.onGlassPrimary
            } else {
                Color(context.getThemeColor(com.google.android.material.R.attr.colorOnPrimary))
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
                style = LineTransparentTextStyle
            )
        } else {
            rememberTextComponent(
                style = markerTextStyle,
                background = rememberShapeComponent(
                    fill = markerBackgroundFill,
                    shape = LineMarkerPillShape,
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

    // Reuses the same item placer a top HorizontalAxis would use, so icon spacing matches what
    // top axis label spacing used to look like.
    val topIconItemPlacer = remember(topIconValues) {
        TimeTopAxisItemPlacer(topIconValues)
    }
    val topIconMarker = remember(topIconValues, topIconItemPlacer, topIconProvider, topIconTint) {
        if (topIconValues.isEmpty()) {
            null
        } else {
            IconCartesianMarker(
                itemPlacer = topIconItemPlacer,
                tint = topIconTint,
                iconProvider = { x -> topIconProvider(x.toLong()) }
            )
        }
    }

    val verticalAxisPos = if (isRtl) Axis.Position.Vertical.Start else Axis.Position.Vertical.End
    val lineStroke = remember(strokeThickness) {
        LineCartesianLayer.LineStroke.Continuous(strokeThickness)
    }
    val lineInterpolator = remember(isOrigin) {
        if (isOrigin) {
            LineCartesianLayer.Interpolator.cubic(curvature = 0.35f)
        } else {
            LineCartesianLayer.Interpolator.Sharp
        }
    }
    val lineSpecs = remember(colors, verticalAxisPos, areaAlpha) {
        val areaAlphaInt = (255 * areaAlpha).roundToInt()
        colors.mapIndexed { index, colorList ->
            val lineFill = LineCartesianLayer.LineFill.colorScale(verticalAxisPos) {
                colorList.entries.forEach {
                    it.value at it.key
                }
            }
            val areaFill = if (index == 0) {
                LineCartesianLayer.AreaFill.colorScale(verticalAxisPos) {
                    colorList.entries.forEach {
                        Color(
                            ColorUtils.setAlphaComponent(
                                it.value.toArgb(),
                                areaAlphaInt
                            )
                        ) at it.key
                    }
                }
            } else {
                null
            }
            lineFill to areaFill
        }
    }
    val lines = lineSpecs.map { (lineFill, areaFill) ->
        LineCartesianLayer.rememberLine(
            fill = lineFill,
            areaFill = areaFill,
            stroke = lineStroke,
            interpolator = lineInterpolator
        )
    }
    val lineProvider = remember(lines) {
        LineCartesianLayer.LineProvider.series(lines)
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
            // Wait two frames so Vico's initial modelProducer transaction has populated before revealing.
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
                topAxis = topAxisValueFormatter?.let {
                    HorizontalAxis.rememberTop(
                        line = if (isOrigin) null else rememberAxisLineComponent(fill = Fill(lineColor)),
                        label = rememberAxisLabelComponent(style = axisLabelStyle),
                        valueFormatter = it,
                        tick = null,
                        guideline = null,
                        itemPlacer = topAxisItemPlacer,
                        size = topAxisSize
                    )
                },
                persistentMarkers = remember(topIconMarker, topIconValues) {
                    topIconMarker?.let { iconMarker ->
                        { _ -> topIconValues.forEach { iconMarker at it } }
                    }
                },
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
                    shape = LineChartPlateShape,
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

private val LineChartPlateShape = RoundedCornerShape(22.dp)
private val LineMarkerPillShape = RoundedCornerShape(50)
private val LineTransparentTextStyle = TextStyle(color = Color.Transparent)
private const val LINE_CHART_HEIGHT_MIN_DP = 100
private const val LINE_THICKNESS_DP = 5f
private const val ORIGIN_LINE_THICKNESS_DP = 2.2f
private const val LABEL_BACKGROUND_SHADOW_RADIUS_DP = 4
private const val LABEL_BACKGROUND_SHADOW_SPREAD_DP = 2
