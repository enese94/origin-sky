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

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.RadialGradient
import android.graphics.Shader
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.view.Surface
import androidx.compose.runtime.Stable
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.setValue
import androidx.core.graphics.ColorUtils
import org.breezyweather.ui.theme.weatherView.WeatherView
import org.breezyweather.ui.theme.weatherView.WeatherView.WeatherKindRule
import org.breezyweather.ui.theme.weatherView.materialWeatherView.DelayRotateController
import org.breezyweather.ui.theme.weatherView.materialWeatherView.MaterialWeatherView.WeatherAnimationImplementor
import org.breezyweather.ui.theme.weatherView.materialWeatherView.OriginAtmosphericPalette
import org.breezyweather.ui.theme.weatherView.materialWeatherView.WeatherImplementorFactory
import kotlin.math.abs
import kotlin.math.acos
import kotlin.math.sqrt

/**
 * Headless Compose-driven sky renderer replacing the occluded native [MaterialWeatherView].
 *
 * Separates simulation advancement ([step], called at most once per frame tick) from pure
 * rendering ([draw]), so `LayerBackdropNode`'s double draw pass (screen + offscreen backdrop)
 * never advances particle physics twice or corrupts frame deltas.
 */
@Stable
internal class OriginSkyCanvasState(
    private val context: Context,
) {
    var frameTick by mutableLongStateOf(0L)
        private set

    private val _tiltAngleOffsetState = mutableFloatStateOf(0f)

    /**
     * Smooth gravity roll offset in degrees for glass specular highlights.
     * Read strictly inside draw/highlight lambdas to avoid recomposition.
     */
    val tiltAngleOffsetState: State<Float>
        get() = _tiltAngleOffsetState

    @WeatherKindRule
    private var weatherKind: Int = WeatherView.WEATHER_KIND_NULL
    private var daylight: Boolean = true
    private var animatable: Boolean = true
    private val canvasSize = intArrayOf(0, 0)

    private var impl: WeatherAnimationImplementor? = null
    private var rot2D = DelayRotateController(0.0)
    private var rot3D = DelayRotateController(0.0)

    @Volatile
    var targetRotation2D: Float = 0f

    @Volatile
    var targetRotation3D: Float = 0f

    private var lastStepNs: Long = 0L

    private val skyPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val horizonGlowPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private var cachedWidth: Int = -1
    private var cachedHeight: Int = -1
    private var cachedKind: Int = Int.MIN_VALUE
    private var cachedDaylight: Boolean = false

    fun configure(
        @WeatherKindRule weatherKind: Int,
        daylight: Boolean,
        animate: Boolean,
        width: Int,
        height: Int,
    ) {
        if (width <= 0 || height <= 0) return

        val needsImplementorRebuild = this.weatherKind != weatherKind ||
            this.daylight != daylight ||
            this.animatable != animate ||
            canvasSize[0] != width ||
            canvasSize[1] != height ||
            (weatherKind != WeatherView.WEATHER_KIND_NULL && impl == null)

        if (!needsImplementorRebuild) return

        this.weatherKind = weatherKind
        this.daylight = daylight
        this.animatable = animate
        canvasSize[0] = width
        canvasSize[1] = height
        cachedKind = Int.MIN_VALUE

        impl = if (weatherKind == WeatherView.WEATHER_KIND_NULL) {
            null
        } else {
            WeatherImplementorFactory.getWeatherImplementor(
                context = context,
                weatherKind = weatherKind,
                daytime = daylight,
                sizes = canvasSize,
                animate = animate
            )?.also { created ->
                created.updateData(
                    canvasSize,
                    0L,
                    rot2D.rotation.toFloat(),
                    rot3D.rotation.toFloat()
                )
            }
        }
        lastStepNs = 0L
        frameTick++
    }

    fun resetFrameClock() {
        lastStepNs = 0L
    }

    fun resetTilt() {
        targetRotation2D = 0f
        targetRotation3D = 0f
        rot2D = DelayRotateController(0.0)
        rot3D = DelayRotateController(0.0)
        if (_tiltAngleOffsetState.floatValue != 0f) {
            _tiltAngleOffsetState.floatValue = 0f
        }
    }

    fun step(frameTimeNs: Long) {
        if (canvasSize[0] <= 0 || canvasSize[1] <= 0) return
        val dtMs = if (lastStepNs == 0L) {
            0L
        } else {
            ((frameTimeNs - lastStepNs) / 1_000_000L).coerceIn(0L, 64L)
        }
        lastStepNs = frameTimeNs

        rot2D.updateRotation(targetRotation2D.toDouble(), dtMs.toDouble())
        rot3D.updateRotation(targetRotation3D.toDouble(), dtMs.toDouble())

        val nextTiltOffset = (rot2D.rotation.toFloat() * 0.45f).coerceIn(-28f, 28f)
        if (abs(_tiltAngleOffsetState.floatValue - nextTiltOffset) > 0.01f) {
            _tiltAngleOffsetState.floatValue = nextTiltOffset
        }

        impl?.updateData(
            canvasSize,
            dtMs,
            rot2D.rotation.toFloat(),
            rot3D.rotation.toFloat()
        )
        frameTick = frameTimeNs
    }

    /**
     * Pure, idempotent render call safe for `LayerBackdrop` multi-pass recording.
     */
    fun draw(
        canvas: Canvas,
        width: Int,
        height: Int,
        scrollRate: Float,
    ) {
        if (width <= 0 || height <= 0) return

        if (cachedWidth != width ||
            cachedHeight != height ||
            cachedKind != weatherKind ||
            cachedDaylight != daylight
        ) {
            val spec = OriginAtmosphericPalette.getSpec(weatherKind, daylight)
            skyPaint.shader = LinearGradient(
                0f,
                0f,
                0f,
                height.toFloat(),
                intArrayOf(spec.skyTop, spec.skyMid, spec.skyBottom),
                floatArrayOf(0f, 0.45f, 1f),
                Shader.TileMode.CLAMP
            )
            val midGlow = ColorUtils.setAlphaComponent(
                spec.horizonGlow,
                (Color.alpha(spec.horizonGlow) * 0.35f).toInt()
            )
            horizonGlowPaint.shader = RadialGradient(
                width * 0.5f,
                height * 0.44f,
                (maxOf(width, height) * 0.92f).coerceAtLeast(1f),
                intArrayOf(spec.horizonGlow, midGlow, Color.TRANSPARENT),
                floatArrayOf(0f, 0.45f, 1f),
                Shader.TileMode.CLAMP
            )
            cachedWidth = width
            cachedHeight = height
            cachedKind = weatherKind
            cachedDaylight = daylight
        }

        canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), skyPaint)
        canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), horizonGlowPaint)

        impl?.draw(
            canvasSize,
            canvas,
            scrollRate,
            rot2D.rotation.toFloat(),
            rot3D.rotation.toFloat()
        )
    }

    fun createGravityListener(displayRotationProvider: () -> Int): SensorEventListener =
        object : SensorEventListener {
            override fun onSensorChanged(ev: SensorEvent) {
                val aX = ev.values[0]
                val aY = ev.values[1]
                val aZ = ev.values[2]

                val g2D = sqrt((aX * aX + aY * aY).toDouble()).coerceAtLeast(1e-6)
                val g3D = sqrt((aX * aX + aY * aY + aZ * aZ).toDouble()).coerceAtLeast(1e-6)

                val cos2D = (aY / g2D).coerceIn(-1.0, 1.0)
                val cos3D = (g2D / g3D).coerceIn(-1.0, 1.0)

                var r2D = Math.toDegrees(acos(cos2D)).toFloat() * if (aX >= 0f) 1f else -1f
                val r3D = Math.toDegrees(acos(cos3D)).toFloat() * if (aZ >= 0f) 1f else -1f

                when (displayRotationProvider()) {
                    Surface.ROTATION_90 -> r2D -= 90f
                    Surface.ROTATION_270 -> r2D += 90f
                    Surface.ROTATION_180 -> r2D += if (r2D > 0f) -180f else 180f
                }

                if (abs(r3D) in 60f..120f) {
                    r2D *= (abs(abs(r3D) - 90f) / 30f)
                }

                targetRotation2D = r2D
                targetRotation3D = r3D
            }

            override fun onAccuracyChanged(sensor: Sensor, accuracy: Int) = Unit
        }
}
