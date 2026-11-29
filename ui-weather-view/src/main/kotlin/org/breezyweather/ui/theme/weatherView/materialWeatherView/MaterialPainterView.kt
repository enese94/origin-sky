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

package org.breezyweather.ui.theme.weatherView.materialWeatherView

import android.annotation.SuppressLint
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
import android.view.OrientationEventListener
import android.view.View
import androidx.annotation.FloatRange
import androidx.annotation.Size
import androidx.core.content.res.ResourcesCompat
import androidx.core.graphics.ColorUtils
import androidx.core.graphics.withTranslation
import org.breezyweather.ui.theme.weatherView.WeatherView.WeatherKindRule
import org.breezyweather.ui.theme.weatherView.isLandscape
import org.breezyweather.ui.theme.weatherView.sensorManager
import kotlin.math.abs
import kotlin.math.acos
import kotlin.math.sqrt

@SuppressLint("ViewConstructor")
class MaterialPainterView(
    context: Context,

    @WeatherKindRule private var weatherKind: Int,
    private var daylight: Boolean,

    isDrawable: Boolean,
    currentScrollRate: Float,

    var gravitySensorEnabled: Boolean,
    var animatable: Boolean,
    var isOriginStyle: Boolean = true,
) : View(context) {

    private var intervalComputer: IntervalComputer? = null

    private var impl: MaterialWeatherView.WeatherAnimationImplementor? = null
    private var implWeatherKind = Int.MIN_VALUE
    private var implDaylight = false
    private var implAnimatable = false
    private var implOriginStyle = false
    private var implWidth = -1
    private var implHeight = -1
    private var rotators: Array<MaterialWeatherView.RotateController>? = null

    private val skyPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val horizonGlowPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private var skyLinearShader: LinearGradient? = null
    private var horizonGlowShader: RadialGradient? = null
    private var cachedSkyWidth = -1
    private var cachedSkyHeight = -1
    private var cachedSkyKind = -1
    private var cachedSkyDaylight = false

    private var gravitySensor: Sensor? = null
    private var sensorsRegistered = false

    @Size(2)
    private var canvasSize = IntArray(2)
    private var rotation2D = 0f
    private var rotation3D = 0f

    @FloatRange(from = 0.0)
    private var lastScrollRate = 0f

    @FloatRange(from = 0.0)
    var scrollRate = 0f
        set(value) {
            if (field == value) return
            field = value

            if (drawable && ((lastScrollRate >= 1f && field < 1f) || (!animatable && (field < 1f || lastScrollRate < 1f)))) {
                postInvalidate()
            }
        }

    var drawable = false
        set(value) {
            if (field == value) {
                return
            }
            field = value

            if (value) {
                resetDrawer()
                return
            }

            unregisterSensors()
        }

    private var hasDrawn = false
    private var mDeviceOrientation: DeviceOrientation? = null

    private enum class DeviceOrientation {
        TOP,
        LEFT,
        BOTTOM,
        RIGHT,
    }

    private val mGravityListener: SensorEventListener = object : SensorEventListener {

        override fun onSensorChanged(ev: SensorEvent) {
            // x : (+) fall to the left / (-) fall to the right.
            // y : (+) stand / (-) head stand.
            // z : (+) look down / (-) look up.
            // rotation2D : (+) anticlockwise / (-) clockwise.
            // rotation3D : (+) look down / (-) look up.
            if (gravitySensorEnabled) {
                val aX = ev.values[0]
                val aY = ev.values[1]
                val aZ = ev.values[2]

                val g2D = sqrt((aX * aX + aY * aY).toDouble()).coerceAtLeast(1e-6)
                val g3D = sqrt((aX * aX + aY * aY + aZ * aZ).toDouble()).coerceAtLeast(1e-6)

                val cos2D = 1.0.coerceAtMost(aY / g2D).coerceAtLeast(-1.0)
                val cos3D = 1.0.coerceAtMost(g2D / g3D).coerceAtLeast(-1.0)

                rotation2D = Math.toDegrees(acos(cos2D)).toFloat() * if (aX >= 0) 1 else -1
                rotation3D = Math.toDegrees(acos(cos3D)).toFloat() * if (aZ >= 0) 1 else -1

                when (mDeviceOrientation) {
                    DeviceOrientation.TOP -> {
                        // do nothing.
                    }

                    DeviceOrientation.LEFT -> {
                        rotation2D -= 90f
                    }

                    DeviceOrientation.RIGHT -> {
                        rotation2D += 90f
                    }

                    DeviceOrientation.BOTTOM -> {
                        if (rotation2D > 0) {
                            rotation2D -= 180f
                        } else {
                            rotation2D += 180f
                        }
                    }

                    else -> {
                        // do nothing.
                    }
                }
                if (60 < abs(rotation3D) && abs(rotation3D) < 120) {
                    rotation2D *= (abs(abs(rotation3D) - 90) / 30.0).toFloat()
                }
            } else {
                rotation2D = 0f
                rotation3D = 0f
            }
        }

        override fun onAccuracyChanged(sensor: Sensor, i: Int) {
            // do nothing.
        }
    }

    private val orientationListener: OrientationEventListener = object : OrientationEventListener(
        getContext()
    ) {
        override fun onOrientationChanged(orientation: Int) {
            mDeviceOrientation = getDeviceOrientation(orientation)
        }

        private fun getDeviceOrientation(orientation: Int): DeviceOrientation {
            return if (context.isLandscape) {
                if (orientation in 1..179) {
                    DeviceOrientation.RIGHT
                } else {
                    DeviceOrientation.LEFT
                }
            } else {
                if (270 < orientation || orientation < 90) {
                    DeviceOrientation.TOP
                } else {
                    DeviceOrientation.BOTTOM
                }
            }
        }
    }

    init {
        gravitySensor = context.sensorManager?.getDefaultSensor(Sensor.TYPE_GRAVITY)

        val metrics = resources.displayMetrics
        canvasSize = intArrayOf(
            metrics.widthPixels,
            metrics.heightPixels
        )

        drawable = isDrawable
        lastScrollRate = currentScrollRate
        scrollRate = currentScrollRate
        mDeviceOrientation = DeviceOrientation.TOP

        background = if (isOriginStyle) {
            null
        } else {
            getWeatherBackgroundDrawable(weatherKind, daylight)
        }
    }

    @JvmOverloads
    fun update(
        @WeatherKindRule weatherKind: Int,
        daylight: Boolean,
        gravitySensorEnabled: Boolean,
        animate: Boolean,
        originStyle: Boolean = this.isOriginStyle,
    ) {
        this.weatherKind = weatherKind
        this.daylight = daylight
        this.gravitySensorEnabled = gravitySensorEnabled
        this.animatable = animate
        this.isOriginStyle = originStyle
        cachedSkyKind = -1

        syncSensors()

        if (drawable) {
            ensureWeatherImplementor()
            setIntervalComputer()
            postInvalidate()
        }

        background = if (isOriginStyle) {
            null
        } else {
            getWeatherBackgroundDrawable(weatherKind, daylight)
        }
    }

    override fun onDetachedFromWindow() {
        super.onDetachedFromWindow()
        drawable = false
    }

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        super.onSizeChanged(w, h, oldw, oldh)

        if (measuredWidth != 0 && measuredHeight != 0) {
            val width = measuredWidth
            val height = measuredHeight

            if (canvasSize[0] != width || canvasSize[1] != height) {
                canvasSize[0] = width
                canvasSize[1] = height
                ensureWeatherImplementor()
            }
        }
    }

    // this is inefficient for cases when animations are disabled,
    // as basic view clears canvas on each call, forcing us to redraw with same data
    // maybe use TextureView/SurfaceView or save to bitmap?
    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)

        if (isOriginStyle) {
            drawOriginSkyBackdrop(canvas)
        }

        if (intervalComputer == null || rotators == null || impl == null) {
            return
        }

        intervalComputer!!.invalidate()
        rotators!![0].updateRotation(rotation2D.toDouble(), intervalComputer!!.interval)
        rotators!![1].updateRotation(rotation3D.toDouble(), intervalComputer!!.interval)

        var interval = intervalComputer!!.interval
        if (!animatable) {
            if (hasDrawn) {
                interval = 0.0
            } else {
                hasDrawn = true
            }
        }

        impl!!.updateData(
            canvasSize,
            interval.toLong(),
            rotators!![0].rotation.toFloat(),
            rotators!![1].rotation.toFloat()
        )

        if (impl != null && rotators != null) {
            canvas.withTranslation(
                (measuredWidth - canvasSize[0]) / 2f,
                (measuredHeight - canvasSize[1]) / 2f
            ) {
                impl!!.draw(
                    canvasSize,
                    this,
                    scrollRate,
                    rotators!![0].rotation.toFloat(),
                    rotators!![1].rotation.toFloat()
                )
            }
        }

        if (!drawable) {
            return
        }
        if (lastScrollRate >= 1 && scrollRate >= 1) {
            lastScrollRate = scrollRate
            setIntervalComputer()
            return
        }
        lastScrollRate = scrollRate

        if (!animatable && hasDrawn) {
            return
        }

        postInvalidate()
    }

    private fun resetDrawer() {
        syncSensors()

        ensureWeatherImplementor()
        setIntervalComputer()
        postInvalidate()
    }

    private fun syncSensors() {
        if (drawable && gravitySensorEnabled && animatable) {
            gravitySensor?.let { sensor ->
                if (!sensorsRegistered) {
                    context.sensorManager?.registerListener(
                        mGravityListener,
                        sensor,
                        SensorManager.SENSOR_DELAY_GAME
                    )
                    if (orientationListener.canDetectOrientation()) {
                        orientationListener.enable()
                    }
                    sensorsRegistered = true
                }
            }
        } else {
            unregisterSensors()
        }
    }

    private fun unregisterSensors() {
        if (sensorsRegistered) {
            context.sensorManager?.unregisterListener(mGravityListener, gravitySensor)
            orientationListener.disable()
            sensorsRegistered = false
        }
        if (!gravitySensorEnabled || !animatable) {
            rotation2D = 0f
            rotation3D = 0f
        }
    }

    private fun getWeatherBackgroundDrawable(
        weatherKind: Int,
        daylight: Boolean,
    ) = ResourcesCompat.getDrawable(
        resources,
        WeatherImplementorFactory.getBackgroundId(weatherKind, daylight),
        null
    )

    private fun drawOriginSkyBackdrop(canvas: Canvas) {
        val w = width.coerceAtLeast(canvasSize[0]).coerceAtLeast(1)
        val h = height.coerceAtLeast(canvasSize[1]).coerceAtLeast(1)
        if (skyLinearShader == null ||
            cachedSkyWidth != w ||
            cachedSkyHeight != h ||
            cachedSkyKind != weatherKind ||
            cachedSkyDaylight != daylight
        ) {
            val spec = OriginAtmosphericPalette.getSpec(weatherKind, daylight)
            skyLinearShader = LinearGradient(
                0f,
                0f,
                0f,
                h.toFloat(),
                intArrayOf(spec.skyTop, spec.skyMid, spec.skyBottom),
                floatArrayOf(0f, 0.45f, 1f),
                Shader.TileMode.CLAMP
            )
            val midGlow = ColorUtils.setAlphaComponent(
                spec.horizonGlow,
                (Color.alpha(spec.horizonGlow) * 0.35f).toInt()
            )
            horizonGlowShader = RadialGradient(
                w * 0.5f,
                h * 0.44f,
                (maxOf(w, h) * 0.92f).coerceAtLeast(1f),
                intArrayOf(spec.horizonGlow, midGlow, Color.TRANSPARENT),
                floatArrayOf(0f, 0.45f, 1f),
                Shader.TileMode.CLAMP
            )
            skyPaint.shader = skyLinearShader
            horizonGlowPaint.shader = horizonGlowShader
            cachedSkyWidth = w
            cachedSkyHeight = h
            cachedSkyKind = weatherKind
            cachedSkyDaylight = daylight
        }
        canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), skyPaint)
        canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), horizonGlowPaint)
    }

    private fun ensureWeatherImplementor() {
        if (impl != null &&
            implWeatherKind == weatherKind &&
            implDaylight == daylight &&
            implAnimatable == animatable &&
            implOriginStyle == isOriginStyle &&
            implWidth == canvasSize[0] &&
            implHeight == canvasSize[1]
        ) {
            return
        }
        hasDrawn = false
        implWeatherKind = weatherKind
        implDaylight = daylight
        implAnimatable = animatable
        implOriginStyle = isOriginStyle
        implWidth = canvasSize[0]
        implHeight = canvasSize[1]
        impl = WeatherImplementorFactory.getWeatherImplementor(
            context,
            weatherKind,
            daylight,
            canvasSize,
            animatable,
            isOriginStyle
        )
        rotators = arrayOf(
            DelayRotateController(
                rotation2D.toDouble()
            ),
            DelayRotateController(
                rotation3D.toDouble()
            )
        )
    }

    private fun setIntervalComputer() {
        if (intervalComputer == null) {
            intervalComputer =
                IntervalComputer()
        } else {
            intervalComputer!!.reset()
        }
    }
}
