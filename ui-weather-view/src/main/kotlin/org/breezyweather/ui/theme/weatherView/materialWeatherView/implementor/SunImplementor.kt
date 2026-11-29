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

package org.breezyweather.ui.theme.weatherView.materialWeatherView.implementor

import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RadialGradient
import android.graphics.Shader
import androidx.annotation.ColorInt
import androidx.annotation.Size
import org.breezyweather.ui.theme.weatherView.materialWeatherView.MaterialWeatherView.WeatherAnimationImplementor
import kotlin.math.min
import kotlin.math.sin

/**
 * Clear day implementor supporting both classic rotating Material shapes and
 * OriginOS 7 volumetric solar glow with soft crepuscular rays.
 */
class SunImplementor @JvmOverloads constructor(
    @Size(2) canvasSizes: IntArray,
    animate: Boolean,
    darkMode: Boolean,
    private val isOriginStyle: Boolean = true,
) : WeatherAnimationImplementor() {
    private val mAnimate = animate
    private val mPaint = Paint().apply {
        style = Paint.Style.FILL
        isAntiAlias = true
        color = if (darkMode) Color.BLACK else Color.WHITE
    }
    private val mAngles = FloatArray(3)
    private val mUnitSizes: FloatArray = floatArrayOf(
        (0.5 * 0.47 * canvasSizes[0]).toFloat(),
        (1.7794 * 0.5 * 0.47 * canvasSizes[0]).toFloat(),
        (3.0594 * 0.5 * 0.47 * canvasSizes[0]).toFloat()
    )
    private val minDim = min(canvasSizes[0], canvasSizes[1]).coerceAtLeast(1).toFloat()
    private val outerHaloRadius = (minDim * 0.85f).coerceAtLeast(1f)
    private val coronaRadius = (minDim * 0.42f).coerceAtLeast(1f)
    private val coreRadius = (minDim * 0.14f).coerceAtLeast(1f)
    private val outerHaloShader = RadialGradient(
        0f,
        0f,
        outerHaloRadius,
        intArrayOf(0x3DFFF8DB, 0x1CFFDD99, 0x00FFDD99),
        floatArrayOf(0f, 0.45f, 1f),
        Shader.TileMode.CLAMP
    )
    private val coronaShader = RadialGradient(
        0f,
        0f,
        coronaRadius,
        intArrayOf(0x66FFFFFF, 0x2EFFF3C4, 0x00FFF3C4),
        floatArrayOf(0f, 0.52f, 1f),
        Shader.TileMode.CLAMP
    )
    private val coreShader = RadialGradient(
        0f,
        0f,
        coreRadius,
        intArrayOf(0xF0FFFFFF.toInt(), 0x8CFFFCE8.toInt(), 0x00FFFCE8),
        floatArrayOf(0f, 0.42f, 1f),
        Shader.TileMode.CLAMP
    )

    override fun updateData(
        @Size(2) canvasSizes: IntArray,
        interval: Long,
        rotation2D: Float,
        rotation3D: Float,
    ) {
        if (!mAnimate) return
        for (i in mAngles.indices) {
            val cycleMs = if (isOriginStyle) 14000 + 3500 * i else 3000 + 1000 * i
            mAngles[i] = ((mAngles[i] + 90.0 / cycleMs * interval) % 360.0).toFloat()
        }
    }

    override fun draw(
        @Size(2) canvasSizes: IntArray,
        canvas: Canvas,
        scrollRate: Float,
        rotation2D: Float,
        rotation3D: Float,
    ) {
        if (scrollRate >= 1f) return
        val fade = (1f - scrollRate).coerceIn(0f, 1f)

        if (isOriginStyle) {
            val deltaX = (sin(rotation2D * Math.PI / 180.0) * 0.18 * canvasSizes[0]).toFloat()
            val deltaY = (sin(rotation3D * Math.PI / 180.0) * -0.18 * canvasSizes[0]).toFloat()
            val sunX = canvasSizes[0] * 0.82f + deltaX
            val sunY = min(canvasSizes[0] * 0.28f, canvasSizes[1] * 0.30f) + deltaY

            canvas.save()
            canvas.translate(sunX, sunY)

            // 1. Wide atmospheric bloom
            mPaint.shader = outerHaloShader
            mPaint.alpha = (fade * 255).toInt()
            canvas.drawCircle(0f, 0f, outerHaloRadius, mPaint)

            // 2. Soft rotating crepuscular light rays
            mPaint.shader = coronaShader
            mPaint.alpha = (fade * 0.42f * 255).toInt()
            canvas.save()
            canvas.rotate(mAngles[0] * 0.35f)
            val rayLength = outerHaloRadius * 0.92f
            val raySpread = coreRadius * 0.85f
            for (i in 0 until 6) {
                canvas.drawOval(
                    -raySpread,
                    -rayLength,
                    raySpread,
                    rayLength,
                    mPaint
                )
                canvas.rotate(30f)
            }
            canvas.restore()

            // 3. Mid solar corona & luminous core
            mPaint.shader = coronaShader
            mPaint.alpha = (fade * 255).toInt()
            canvas.drawCircle(0f, 0f, coronaRadius, mPaint)

            mPaint.shader = coreShader
            mPaint.alpha = (fade * 255).toInt()
            canvas.drawCircle(0f, 0f, coreRadius, mPaint)

            mPaint.shader = null
            canvas.restore()
            return
        }

        val deltaX = (sin(rotation2D * Math.PI / 180.0) * 0.3 * canvasSizes[0]).toFloat()
        val deltaY = (sin(rotation3D * Math.PI / 180.0) * -0.3 * canvasSizes[0]).toFloat()
        canvas.translate(canvasSizes[0] + deltaX, (SUN_POSITION * canvasSizes[0] + deltaY).toFloat())

        SUN_ALPHAS.forEachIndexed { index, alpha ->
            mPaint.alpha = (fade * 255 * alpha).toInt()
            canvas.rotate(mAngles[index])
            for (i in 0..3) {
                canvas.drawRect(
                    -mUnitSizes[index],
                    -mUnitSizes[index],
                    mUnitSizes[index],
                    mUnitSizes[index],
                    mPaint
                )
                canvas.rotate(22.5f)
            }
            canvas.rotate(-90 - mAngles[index])
        }
    }

    companion object {
        const val SUN_POSITION = 0.5 // Old: 0.0333. Moved lower to avoid overlap with top icons
        const val SMALL_SUN_ALPHA = 0.16
        const val MEDIUM_SUN_ALPHA = 0.08
        const val LARGE_SUN_ALPHA = 0.04
        private val SUN_ALPHAS = doubleArrayOf(SMALL_SUN_ALPHA, MEDIUM_SUN_ALPHA, LARGE_SUN_ALPHA)

        @get:ColorInt
        val themeColor: Int
            get() = Color.rgb(253, 188, 76)
    }
}
