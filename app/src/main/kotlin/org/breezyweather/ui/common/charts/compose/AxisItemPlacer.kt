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

import com.patrykandpatrick.vico.compose.cartesian.CartesianDrawingContext
import com.patrykandpatrick.vico.compose.cartesian.CartesianMeasuringContext
import com.patrykandpatrick.vico.compose.cartesian.axis.Axis
import com.patrykandpatrick.vico.compose.cartesian.axis.HorizontalAxis
import com.patrykandpatrick.vico.compose.cartesian.axis.VerticalAxis
import com.patrykandpatrick.vico.compose.cartesian.layer.CartesianLayerDimensions
import kotlinx.collections.immutable.ImmutableList
import org.breezyweather.common.extensions.toTimezoneSpecificHour
import java.util.Date
import java.util.TimeZone
import kotlin.math.ceil
import kotlin.math.floor
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.milliseconds

/**
 * Add steps every 6 hours, taking into account DST
 */
class TimeHorizontalAxisItemPlacer(
    theDay: Date,
    timeZone: TimeZone,
    shiftExtremeLines: Boolean = false,
) : HorizontalAxis.ItemPlacer by HorizontalAxis.ItemPlacer.segmented(
    shiftExtremeLines = shiftExtremeLines
) {

    private val measuredValues = buildList {
        // add(theDay.time.toDouble())
        for (i in 6..18 step 6) {
            add(theDay.toTimezoneSpecificHour(timeZone, i).time.toDouble())
        }
    }

    override fun getLabelValues(
        context: CartesianDrawingContext,
        visibleXRange: ClosedFloatingPointRange<Double>,
        fullXRange: ClosedFloatingPointRange<Double>,
        maxLabelWidth: Float,
    ): List<Double> = measuredValues

    override fun getLineValues(
        context: CartesianDrawingContext,
        visibleXRange: ClosedFloatingPointRange<Double>,
        fullXRange: ClosedFloatingPointRange<Double>,
        maxLabelWidth: Float,
    ) = null
}

/**
 * Place ticks based on available space, and available points
 */
class TimeTopAxisItemPlacer(
    private val possibleValues: ImmutableList<Long>,
    shiftExtremeLines: Boolean = false,
) : HorizontalAxis.ItemPlacer by HorizontalAxis.ItemPlacer.segmented(
    shiftExtremeLines = shiftExtremeLines
) {

    private val possibleValuesDouble: List<Double> = possibleValues.map { it.toDouble() }
    private var cachedMinX: Double = Double.NaN
    private var cachedMaxX: Double = Double.NaN
    private var cachedWidth: Float = Float.NaN
    private var cachedMaxLabelWidth: Float = Float.NaN
    private var cachedLabels: List<Double> = emptyList()

    override fun getLabelValues(
        context: CartesianDrawingContext,
        visibleXRange: ClosedFloatingPointRange<Double>,
        fullXRange: ClosedFloatingPointRange<Double>,
        maxLabelWidth: Float,
    ): List<Double> {
        val minX = context.ranges.minX
        val maxX = context.ranges.maxX
        val width = context.layerBounds.width
        if (minX == cachedMinX && maxX == cachedMaxX && width == cachedWidth && maxLabelWidth == cachedMaxLabelWidth) {
            return cachedLabels
        }
        // Can be 23, 24 or 25 hours
        val nbHoursDisplayed = (maxX - minX).milliseconds.inWholeHours
        if (nbHoursDisplayed <= 0L || maxLabelWidth <= 0f || width <= 0f) {
            return emptyList()
        }
        // Divide layer width by max label width to know how many labels can fit. For example 16
        val maxLabelsThatCanFit = floor(width / maxLabelWidth).coerceAtLeast(1f)
        // If there are 16 labels that can fit in a 24-hour chart, then a minimum of 2 hours is needed between hours
        val hoursToSkip = ceil(nbHoursDisplayed / maxLabelsThatCanFit).coerceAtLeast(1f).toInt()

        val stepSkip = (hoursToSkip - 1).coerceAtLeast(1)
        val firstDisplayableLabel = (minX.milliseconds + stepSkip.hours)
            .inWholeMilliseconds
        val lastDisplayableLabel = (maxX.milliseconds - stepSkip.hours)
            .inWholeMilliseconds
        val minGapMs = hoursToSkip.hours.inWholeMilliseconds

        val labelsToDisplay = ArrayList<Double>(possibleValues.size)

        var previousValue = 0L
        for (i in possibleValues.indices) {
            val value = possibleValues[i]
            if (value in firstDisplayableLabel..lastDisplayableLabel && value >= (previousValue + minGapMs)) {
                labelsToDisplay.add(value.toDouble())
                previousValue = value
            }
        }

        cachedMinX = minX
        cachedMaxX = maxX
        cachedWidth = width
        cachedMaxLabelWidth = maxLabelWidth
        cachedLabels = labelsToDisplay
        return labelsToDisplay
    }

    override fun getLineValues(
        context: CartesianDrawingContext,
        visibleXRange: ClosedFloatingPointRange<Double>,
        fullXRange: ClosedFloatingPointRange<Double>,
        maxLabelWidth: Float,
    ) = null

    override fun getWidthMeasurementLabelValues(
        context: CartesianMeasuringContext,
        layerDimensions: CartesianLayerDimensions,
        fullXRange: ClosedFloatingPointRange<Double>,
    ): List<Double> = possibleValuesDouble
}

/**
 * @param measuredValues the values you would like to see on the Y-axis
 */
class SpecificVerticalAxisItemPlacer(
    private val measuredValues: List<Double>,
) : VerticalAxis.ItemPlacer by VerticalAxis.ItemPlacer.step() {

    override fun getLabelValues(
        context: CartesianDrawingContext,
        axisHeight: Float,
        maxLabelHeight: Float,
        position: Axis.Position.Vertical,
    ): List<Double> = measuredValues
}
