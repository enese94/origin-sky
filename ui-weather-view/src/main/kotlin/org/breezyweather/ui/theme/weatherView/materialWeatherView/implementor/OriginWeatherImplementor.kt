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

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RadialGradient
import android.graphics.RectF
import android.graphics.Shader
import androidx.annotation.Size
import androidx.core.graphics.withTranslation
import org.breezyweather.ui.theme.weatherView.WeatherView
import org.breezyweather.ui.theme.weatherView.WeatherView.WeatherKindRule
import org.breezyweather.ui.theme.weatherView.materialWeatherView.MaterialWeatherView.WeatherAnimationImplementor
import java.util.Random
import kotlin.math.PI
import kotlin.math.ceil
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin
import kotlin.math.tan

/**
 * OriginOS volumetric weather animation implementor:
 * renders feathered multi-lobe cloud decks, sunlit crepuscular glow vs. moonlit starry nights,
 * wind-angled tapered translucent rain streaks, drifting bokeh snow, and fluid air currents.
 */
class OriginWeatherImplementor(
    @Size(2) canvasSizes: IntArray,
    @WeatherKindRule private val weatherKind: Int,
    private val daylight: Boolean,
    private val animate: Boolean,
) : WeatherAnimationImplementor() {

    private class CloudLayerItem(
        val bitmap: Bitmap,
        var x: Float,
        val y: Float,
        val drawW: Float,
        val drawH: Float,
        val speedPxPerMs: Float,
        val parallaxFactor: Float,
        val alpha: Float,
    ) {
        val dst = RectF(x, y, x + drawW, y + drawH)

        fun update(dtMs: Long, viewWidth: Int) {
            x += speedPxPerMs * dtMs
            if (x > viewWidth + drawW * 0.15f) {
                x = -drawW * 1.10f
            } else if (x < -drawW * 1.15f) {
                x = viewWidth + drawW * 0.10f
            }
        }
    }

    private class RainParticle(
        val tier: Int,
        var x: Float,
        var y: Float,
        val len: Float,
        val widthPx: Float,
        val speedPxPerMs: Float,
        val alpha: Int,
    )

    private class SnowParticle(
        val sizePx: Float,
        var x: Float,
        var y: Float,
        val speedY: Float,
        val swayAmp: Float,
        val swayFreq: Float,
        var phase: Float,
        val alpha: Int,
    )

    private class HailParticle(
        var x: Float,
        var y: Float,
        val sizePx: Float,
        val speedPxPerMs: Float,
        val alpha: Int,
    )

    private class WindRibbon(
        var x: Float,
        val y: Float,
        val widthPx: Float,
        val ampPx: Float,
        val speedPxPerMs: Float,
        val alpha: Int,
        val path: Path,
    )

    private class AirMote(
        var x: Float,
        var y: Float,
        val radius: Float,
        val speedY: Float,
        var phase: Float,
        val alpha: Int,
    )

    private val viewW = canvasSizes[0].coerceAtLeast(1)
    private val viewH = canvasSizes[1].coerceAtLeast(1)
    private val minDim = min(viewW, viewH).coerceAtLeast(1).toFloat()
    private val densityScale = (minDim / 412f).coerceIn(0.8f, 3.6f)
    private val random = Random(42L + weatherKind * 31L + if (daylight) 0L else 100L)

    private val bitmapPaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
    private val rainPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
    }
    private val windPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
        strokeWidth = (1.6f * densityScale).coerceIn(1.5f, 4.5f)
    }

    private var solarLayer: OriginSolarLayer? = null
    private var moonBitmap: Bitmap? = null
    private var moonCoronaPaint: Paint? = null
    private var moonX = 0f
    private var moonY = 0f
    private var moonDrawSize = 0f
    private var moonCoronaRadius = 0f
    private var moonAlpha = 1f

    private var starfield: OriginStarfieldLayer? = null
    private var lightningLayer: OriginLightningLayer? = null
    private var bokehFlakeBitmap: Bitmap? = null

    private val clouds = mutableListOf<CloudLayerItem>()
    private val rainParticles = mutableListOf<RainParticle>()
    private val rainStreakBitmaps = mutableListOf<Bitmap>()
    private var rainHorizonHazePaint: Paint? = null
    private val snowParticles = mutableListOf<SnowParticle>()
    private val hailParticles = mutableListOf<HailParticle>()
    private val windRibbons = mutableListOf<WindRibbon>()
    private val rainDropMatrix = Matrix()
    private val rainMatrixValues = FloatArray(9).apply { this[8] = 1f }
    private val tmpRect = RectF()
    private val airMotes = mutableListOf<AirMote>()

    private var lastRotation3D = INITIAL_ROTATION_3D

    init {
        when (weatherKind) {
            WeatherView.WEATHER_KIND_CLEAR -> {
                if (daylight) {
                    solarLayer = OriginSolarLayer(viewW, viewH, subtle = false)
                    initCirrusWisps()
                    initAirMotes(20)
                } else {
                    initMoon(alpha = 0.94f, coronaAlpha = 1f)
                    starfield = OriginStarfieldLayer(
                        viewWidth = viewW,
                        viewHeight = viewH,
                        count = 75,
                        maxYFraction = 0.58f,
                        includeShootingStars = true,
                        animate = animate
                    )
                }
            }

            WeatherView.WEATHER_KIND_CLOUD -> {
                if (daylight) {
                    solarLayer = OriginSolarLayer(viewW, viewH, subtle = true)
                } else {
                    initMoon(alpha = 0.86f, coronaAlpha = 0.85f)
                    starfield = OriginStarfieldLayer(
                        viewWidth = viewW,
                        viewHeight = viewH,
                        count = 54,
                        maxYFraction = 0.50f,
                        includeShootingStars = false,
                        animate = animate
                    )
                }
                initCloudDeck(dense = false, storm = false)
            }

            WeatherView.WEATHER_KIND_CLOUDY -> {
                initCloudDeck(dense = true, storm = false)
            }

            WeatherView.WEATHER_KIND_FOG, WeatherView.WEATHER_KIND_HAZE -> {
                initMistDeck(isHaze = weatherKind == WeatherView.WEATHER_KIND_HAZE)
            }

            WeatherView.WEATHER_KIND_RAINY -> {
                initCloudDeck(dense = true, storm = false)
                initRain(countHeavy = false, withSleetFlakes = false)
            }

            WeatherView.WEATHER_KIND_SLEET -> {
                initCloudDeck(dense = true, storm = false)
                initRain(countHeavy = false, withSleetFlakes = true)
            }

            WeatherView.WEATHER_KIND_THUNDERSTORM -> {
                initCloudDeck(dense = true, storm = true)
                initRain(countHeavy = true, withSleetFlakes = false)
                lightningLayer = OriginLightningLayer(viewW, viewH)
            }

            WeatherView.WEATHER_KIND_THUNDER -> {
                initCloudDeck(dense = true, storm = true)
                lightningLayer = OriginLightningLayer(viewW, viewH)
            }

            WeatherView.WEATHER_KIND_SNOW -> {
                initCloudDeck(dense = true, storm = false)
                initSnow(count = 64)
            }

            WeatherView.WEATHER_KIND_HAIL -> {
                initCloudDeck(dense = true, storm = true)
                initHail(count = 36)
            }

            WeatherView.WEATHER_KIND_WIND -> {
                if (daylight) {
                    solarLayer = OriginSolarLayer(viewW, viewH, subtle = true)
                } else {
                    starfield = OriginStarfieldLayer(
                        viewWidth = viewW,
                        viewHeight = viewH,
                        count = 40,
                        maxYFraction = 0.45f,
                        includeShootingStars = false,
                        animate = animate
                    )
                }
                initCloudDeck(dense = false, storm = false, windFast = true)
                initWindRibbons()
            }

            WeatherView.WEATHER_KIND_NULL -> Unit

            else -> Unit
        }
    }

    private fun initMoon(alpha: Float, coronaAlpha: Float) {
        moonAlpha = alpha
        val bmpSize = (minDim * 0.14f).toInt().coerceIn(64, 168)
        moonBitmap = OriginAtmospherePrimitives.createMoonBitmap(bmpSize)
        moonDrawSize = minDim * 0.125f
        moonCoronaRadius = minDim * 0.34f
        moonX = viewW * 0.77f
        moonY = min(viewW * 0.21f, viewH * 0.18f)
        moonCoronaPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = RadialGradient(
                0f,
                0f,
                moonCoronaRadius.coerceAtLeast(1f),
                intArrayOf(
                    0x44BAE6FD,
                    0x1C93C5FD,
                    0x0093C5FD
                ),
                floatArrayOf(0f, 0.46f, 1f),
                Shader.TileMode.CLAMP
            )
            this.alpha = (coronaAlpha * 255).toInt()
        }
    }

    private fun initCirrusWisps() {
        val wispBmp = OriginAtmospherePrimitives.createSoftCloudPuffBitmap(
            widthPx = 380,
            heightPx = 150,
            topRimColor = 0x5CEAF4FF,
            bodyColor = 0x3AD8ECFF,
            shadowColor = 0x18B8D8FA
        )
        clouds += CloudLayerItem(
            bitmap = wispBmp,
            x = -viewW * 0.12f,
            y = viewH * 0.08f,
            drawW = viewW * 0.78f,
            drawH = viewW * 0.30f,
            speedPxPerMs = viewW * 0.000010f,
            parallaxFactor = 0.15f,
            alpha = 0.62f
        )
        clouds += CloudLayerItem(
            bitmap = wispBmp,
            x = viewW * 0.36f,
            y = viewH * 0.19f,
            drawW = viewW * 0.68f,
            drawH = viewW * 0.26f,
            speedPxPerMs = viewW * 0.000014f,
            parallaxFactor = 0.22f,
            alpha = 0.48f
        )
    }

    private fun initCloudDeck(
        dense: Boolean,
        storm: Boolean,
        windFast: Boolean = false,
    ) {
        val farBmp = when {
            storm && daylight -> OriginAtmospherePrimitives.createSoftCloudPuffBitmap(
                420, 210, 0xA8C8D6E6.toInt(), 0x8F8FA3BA.toInt(), 0x7A5E738C
            )
            storm -> OriginAtmospherePrimitives.createSoftCloudPuffBitmap(
                420, 210, 0x3894A3B8, 0x521E2D45, 0x62111C2E
            )
            daylight -> OriginAtmospherePrimitives.createSoftCloudPuffBitmap(
                420, 210,
                if (dense) 0xCCEDF4FC.toInt() else 0xEBFFFFFF.toInt(),
                if (dense) 0xB8CFE0F0.toInt() else 0xD2EFF6FF.toInt(),
                if (dense) 0x8C9FB7CE.toInt() else 0x78C0D6ED
            )
            else -> OriginAtmospherePrimitives.createSoftCloudPuffBitmap(
                420, 210,
                if (dense) 0x38CBD5E1 else 0x54E2E8F0,
                if (dense) 0x4A2E415E else 0x463B5175,
                0x5A152238
            )
        }
        val nearBmp = when {
            storm && daylight -> OriginAtmospherePrimitives.createSoftCloudPuffBitmap(
                440, 220, 0x9CB2C4D8.toInt(), 0x8C748A9F.toInt(), 0x824B6075.toInt()
            )
            storm -> OriginAtmospherePrimitives.createSoftCloudPuffBitmap(
                440, 220, 0x2E7C92AD, 0x54182438, 0x6A0D1626
            )
            daylight -> OriginAtmospherePrimitives.createSoftCloudPuffBitmap(
                440, 220,
                if (dense) 0xC2E4EEF8.toInt() else 0xF5FFFFFF.toInt(),
                if (dense) 0xB0C2D5E8.toInt() else 0xCCE8F2FF.toInt(),
                if (dense) 0x7E93ACC4.toInt() else 0x6EB8D0EA
            )
            else -> OriginAtmospherePrimitives.createSoftCloudPuffBitmap(
                440, 220,
                if (dense) 0x2E94A3B8 else 0x4CE2E8F0,
                if (dense) 0x4824354F else 0x44324769,
                0x5C121D30
            )
        }

        val speedMult = if (windFast) 2.8f else 1.0f
        val baseCount = if (dense) 5 else 4
        for (i in 0 until baseCount) {
            val isNear = i % 2 == 1
            val drawW = viewW * (if (isNear) 0.88f else 0.78f)
            val drawH = drawW * 0.48f
            val yFrac = if (dense) {
                -0.05f + (i % 3) * 0.085f
            } else {
                0.01f + (i % 2) * 0.11f
            }
            clouds += CloudLayerItem(
                bitmap = if (isNear) nearBmp else farBmp,
                x = viewW * (-0.25f + i * 0.34f),
                y = viewH * yFrac,
                drawW = drawW,
                drawH = drawH,
                speedPxPerMs = viewW * (if (isNear) 0.000018f else 0.000010f) * speedMult,
                parallaxFactor = if (isNear) 0.28f else 0.16f,
                alpha = if (dense) 0.82f else if (isNear) 0.78f else 0.64f
            )
        }
    }

    private fun initMistDeck(isHaze: Boolean) {
        val topRim = when {
            isHaze && daylight -> 0x70F8ECD8
            isHaze -> 0x3664748B
            daylight -> 0x8CF1F5F9.toInt()
            else -> 0x3694A3B8
        }
        val body = when {
            isHaze && daylight -> 0x62E2D4BF
            isHaze -> 0x38334155
            daylight -> 0x7ADCE6F2
            else -> 0x40273549
        }
        val veilBmp = OriginAtmospherePrimitives.createSoftCloudPuffBitmap(
            440, 200, topRim, body, body
        )
        for (i in 0..4) {
            val drawW = viewW * (0.95f + (i % 2) * 0.25f)
            val drawH = viewH * 0.24f
            clouds += CloudLayerItem(
                bitmap = veilBmp,
                x = viewW * (-0.30f + i * 0.28f),
                y = viewH * (0.04f + i * 0.11f),
                drawW = drawW,
                drawH = drawH,
                speedPxPerMs = viewW * (0.000008f + (i % 3) * 0.000004f),
                parallaxFactor = 0.14f + i * 0.03f,
                alpha = 0.72f
            )
        }
    }

    private fun initRain(countHeavy: Boolean, withSleetFlakes: Boolean) {
        val farCount = if (countHeavy) 42 else 34
        val midCount = if (countHeavy) 44 else 36
        val nearCount = if (countHeavy) 20 else 15
        val tierSpecs = listOf(
            // tier 0 far, 1 mid, 2 near
            Triple(farCount, 1.0f * densityScale, 0.00085f),
            Triple(midCount, 1.45f * densityScale, 0.00125f),
            Triple(nearCount, 2.0f * densityScale, 0.00168f)
        )
        val tierBaseLen = floatArrayOf(34f * densityScale, 58f * densityScale, 92f * densityScale)
        val tipColor = if (daylight) 0xFFF2F8FF.toInt() else 0xFFB8E0FF.toInt()
        val midColor = if (daylight) 0x80E2EEFA.toInt() else 0x7084C5F5

        for ((tier, len) in tierBaseLen.withIndex()) {
            val (count, strokeW, baseSpeed) = tierSpecs[tier]
            val bmpW = ceil(strokeW + 2f).toInt().coerceAtLeast(3)
            val bmpH = ceil(len + strokeW + 2f).toInt().coerceAtLeast(8)
            val streakBitmap = OriginAtmospherePrimitives.createRainStreakBitmap(
                widthPx = bmpW,
                heightPx = bmpH,
                strokeWidthPx = strokeW,
                midColor = midColor,
                tipColor = tipColor
            )
            rainStreakBitmaps += streakBitmap
            val minA = when (tier) {
                0 -> 24
                1 -> 50
                else -> 82
            }
            val maxA = when (tier) {
                0 -> 46
                1 -> 88
                else -> 132
            }
            for (i in 0 until count) {
                val dropLen = len * (0.82f + random.nextFloat() * 0.36f)
                rainParticles += RainParticle(
                    tier = tier,
                    x = random.nextFloat() * viewW * 1.25f - viewW * 0.10f,
                    y = random.nextFloat() * viewH,
                    len = dropLen,
                    widthPx = strokeW,
                    speedPxPerMs = viewH * baseSpeed * (0.85f + random.nextFloat() * 0.30f),
                    alpha = minA + random.nextInt((maxA - minA).coerceAtLeast(1))
                )
            }
        }

        if (withSleetFlakes) {
            initSnow(count = 24)
        }

        // Subtle misty horizon spray & faint surface glints near mid-lower sky
        val sprayTop = viewH * 0.32f
        val sprayBottom = viewH * 0.62f
        val sprayCol = if (daylight) 0x22E2F1FF else 0x1A7DD3FC
        rainHorizonHazePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                0f,
                sprayTop,
                0f,
                sprayBottom,
                intArrayOf(Color.TRANSPARENT, sprayCol, Color.TRANSPARENT),
                floatArrayOf(0f, 0.52f, 1f),
                Shader.TileMode.CLAMP
            )
        }
    }

    private fun initSnow(count: Int) {
        bokehFlakeBitmap = OriginAtmospherePrimitives.createBokehFlakeBitmap(48)
        for (i in 0 until count) {
            val tier = i % 3
            val size = (when (tier) {
                0 -> 6f + random.nextFloat() * 3f
                1 -> 10f + random.nextFloat() * 4f
                else -> 15f + random.nextFloat() * 5f
            }) * densityScale
            val speedY = viewH * (when (tier) {
                0 -> 0.000045f
                1 -> 0.000072f
                else -> 0.000105f
            }) * (0.82f + random.nextFloat() * 0.36f)
            snowParticles += SnowParticle(
                sizePx = size,
                x = random.nextFloat() * viewW,
                y = random.nextFloat() * viewH,
                speedY = speedY,
                swayAmp = (8f + random.nextFloat() * 14f) * densityScale,
                swayFreq = 0.0014f + random.nextFloat() * 0.0012f,
                phase = random.nextFloat() * 6.28f,
                alpha = when (tier) {
                    0 -> 75 + random.nextInt(35)
                    1 -> 115 + random.nextInt(45)
                    else -> 155 + random.nextInt(55)
                }
            )
        }
    }

    private fun initHail(count: Int) {
        bokehFlakeBitmap = OriginAtmospherePrimitives.createBokehFlakeBitmap(32)
        for (i in 0 until count) {
            val tier = i % 2
            hailParticles += HailParticle(
                x = random.nextFloat() * viewW * 1.15f,
                y = random.nextFloat() * viewH,
                sizePx = (if (tier == 0) 4.2f else 6.4f) * densityScale,
                speedPxPerMs = viewH * (if (tier == 0) 0.00095f else 0.00135f) * (0.85f + random.nextFloat() * 0.3f),
                alpha = if (tier == 0) 110 else 165
            )
        }
    }

    private fun initWindRibbons() {
        val ribbonColor = if (daylight) 0xFFE2F2FF.toInt() else 0xFF93C5FD.toInt()
        windPaint.shader = LinearGradient(
            0f,
            0f,
            viewW * 0.42f,
            0f,
            intArrayOf(Color.TRANSPARENT, ribbonColor, Color.TRANSPARENT),
            floatArrayOf(0f, 0.5f, 1f),
            Shader.TileMode.CLAMP
        )
        for (i in 0 until 14) {
            val widthPx = viewW * (0.28f + random.nextFloat() * 0.16f)
            val ampPx = (7f + random.nextFloat() * 9f) * densityScale
            val ribbonPath = Path().apply {
                moveTo(0f, 0f)
                quadTo(widthPx * 0.25f, -ampPx, widthPx * 0.50f, 0f)
                quadTo(widthPx * 0.75f, ampPx, widthPx, 0f)
            }
            windRibbons += WindRibbon(
                x = random.nextFloat() * viewW - viewW * 0.25f,
                y = viewH * (0.08f + (i / 14f) * 0.52f),
                widthPx = widthPx,
                ampPx = ampPx,
                speedPxPerMs = viewW * (0.00022f + random.nextFloat() * 0.00018f),
                alpha = 32 + random.nextInt(46),
                path = ribbonPath
            )
        }
    }

    private fun initAirMotes(count: Int) {
        bokehFlakeBitmap = OriginAtmospherePrimitives.createBokehFlakeBitmap(28)
        for (i in 0 until count) {
            airMotes += AirMote(
                x = random.nextFloat() * viewW,
                y = viewH * (0.08f + random.nextFloat() * 0.52f),
                radius = (4f + random.nextFloat() * 5f) * densityScale,
                speedY = -viewH * (0.000012f + random.nextFloat() * 0.000012f),
                phase = random.nextFloat() * 6.28f,
                alpha = 26 + random.nextInt(32)
            )
        }
    }

    override fun updateData(
        @Size(2) canvasSizes: IntArray,
        interval: Long,
        rotation2D: Float,
        rotation3D: Float,
    ) {
        val dt = interval.coerceIn(0L, 64L)
        val deltaRot3D = if (lastRotation3D == INITIAL_ROTATION_3D) 0f else (rotation3D - lastRotation3D)
        lastRotation3D = rotation3D

        solarLayer?.update(dt, animate)
        starfield?.update(dt)
        lightningLayer?.update(dt, animate)

        if (!animate) return

        for (i in 0 until clouds.size) {
            clouds[i].update(dt, viewW)
        }

        if (rainParticles.isNotEmpty()) {
            val tiltShift = (-sin(deltaRot3D * PI / 180.0) * 1.4).toFloat()
            val speedScale = dt * (1f + tiltShift * 0.12f)
            for (i in 0 until rainParticles.size) {
                val drop = rainParticles[i]
                val dy = drop.speedPxPerMs * speedScale
                drop.y += dy
                drop.x -= dy * RAIN_SLANT_TAN
                if (drop.y - drop.len > viewH) {
                    drop.y = -random.nextFloat() * viewH * 0.25f
                    drop.x = random.nextFloat() * viewW * 1.25f - viewW * 0.05f
                }
            }
        }
        val twoPi = 2f * PI.toFloat()
        for (i in 0 until snowParticles.size) {
            val flake = snowParticles[i]
            flake.y += flake.speedY * dt
            flake.phase = (flake.phase + flake.swayFreq * dt) % twoPi
            if (flake.y - flake.sizePx > viewH) {
                flake.y = -flake.sizePx
                flake.x = random.nextFloat() * viewW
            }
        }
        for (i in 0 until hailParticles.size) {
            val hail = hailParticles[i]
            val dy = hail.speedPxPerMs * dt
            hail.y += dy
            hail.x -= dy * 0.22f
            if (hail.y - hail.sizePx > viewH) {
                hail.y = -hail.sizePx * 2f
                hail.x = random.nextFloat() * viewW * 1.15f
            }
        }
        for (i in 0 until windRibbons.size) {
            val ribbon = windRibbons[i]
            ribbon.x += ribbon.speedPxPerMs * dt
            if (ribbon.x > viewW) {
                ribbon.x = -ribbon.widthPx
            }
        }
        for (i in 0 until airMotes.size) {
            val mote = airMotes[i]
            mote.y += mote.speedY * dt
            mote.phase = (mote.phase + 0.0012f * dt) % twoPi
            if (mote.y < viewH * 0.05f) {
                mote.y = viewH * 0.60f
                mote.x = random.nextFloat() * viewW
            }
        }
    }

    override val preferredFrameRate: Int
        get() {
            if (!animate) return FRAME_RATE_LOW
            if (rainParticles.isNotEmpty() || hailParticles.isNotEmpty() || windRibbons.isNotEmpty()) {
                return FRAME_RATE_HIGH
            }
            if (lightningLayer?.isFlashing == true || starfield?.hasActiveMeteor == true) {
                return FRAME_RATE_HIGH
            }
            return FRAME_RATE_LOW
        }

    override fun draw(
        @Size(2) canvasSizes: IntArray,
        canvas: Canvas,
        scrollRate: Float,
        rotation2D: Float,
        rotation3D: Float,
    ) {
        val clampedScroll = scrollRate.coerceIn(0f, 1f)
        val fade = 1f - 0.78f * clampedScroll
        val rot2Rad = (rotation2D * PI / 180.0).toFloat()
        val rot3Rad = (rotation3D * PI / 180.0).toFloat()

        // 1. Celestial background layers (Stars -> Sun / Moon -> Intra-cloud Lightning)
        starfield?.draw(canvas, fade, 1f, rotation2D, rotation3D)
        solarLayer?.draw(canvas, viewW, viewH, fade, rotation2D, rotation3D)

        moonBitmap?.let { moon ->
            val mx = moonX + sin(rot2Rad) * viewW * 0.06f
            val my = moonY - sin(rot3Rad) * viewH * 0.04f
            canvas.withTranslation(mx, my) {
                moonCoronaPaint?.let { corona ->
                    val savedAlpha = corona.alpha
                    corona.alpha = (savedAlpha * fade).toInt()
                    drawCircle(0f, 0f, moonCoronaRadius, corona)
                    corona.alpha = savedAlpha
                }
                bitmapPaint.alpha = (fade * moonAlpha * 255f).toInt()
                val half = moonDrawSize * 0.5f
                tmpRect.set(-half, -half, half, half)
                drawBitmap(moon, null, tmpRect, bitmapPaint)
            }
        }

        lightningLayer?.draw(canvas, fade)

        // 2. Volumetric cloud / mist deck
        val parallaxBaseX = sin(rot2Rad) * viewW * 0.06f
        val parallaxBaseY = -sin(rot3Rad) * viewH * 0.04f
        for (i in 0 until clouds.size) {
            val cloud = clouds[i]
            val left = cloud.x + parallaxBaseX * cloud.parallaxFactor
            val right = left + cloud.drawW
            if (right < 0f || left > viewW) continue
            val top = cloud.y + parallaxBaseY * cloud.parallaxFactor
            cloud.dst.set(left, top, right, top + cloud.drawH)
            bitmapPaint.alpha = (fade * cloud.alpha * 255f).toInt().coerceIn(0, 255)
            canvas.drawBitmap(cloud.bitmap, null, cloud.dst, bitmapPaint)
        }

        // 3. Subtle sunlit air motes (clear day)
        bokehFlakeBitmap?.let { moteBmp ->
            if (airMotes.isNotEmpty()) {
                val swayScale = 10f * densityScale
                for (i in 0 until airMotes.size) {
                    val mote = airMotes[i]
                    val mx = mote.x + sin(mote.phase) * swayScale
                    bitmapPaint.alpha = (fade * mote.alpha).toInt().coerceIn(0, 255)
                    tmpRect.set(
                        mx - mote.radius,
                        mote.y - mote.radius,
                        mx + mote.radius,
                        mote.y + mote.radius
                    )
                    canvas.drawBitmap(moteBmp, null, tmpRect, bitmapPaint)
                }
            }
        }

        // 4. Misty horizon spray & rain / hail / snow / wind
        rainHorizonHazePaint?.let { haze ->
            haze.alpha = (fade * 255f).toInt()
            canvas.drawRect(0f, viewH * 0.30f, viewW.toFloat(), viewH * 0.64f, haze)
        }

        if (rainParticles.isNotEmpty() && rainStreakBitmaps.isNotEmpty()) {
            val slantAngle = RAIN_SLANT_DEG + (rotation2D * 0.14f).coerceIn(-6f, 6f)
            val slantRad = slantAngle * PI / 180.0
            val cosA = cos(slantRad).toFloat()
            val sinA = sin(slantRad).toFloat()
            val m = rainMatrixValues
            m[0] = cosA
            m[3] = sinA
            for (i in 0 until rainParticles.size) {
                val drop = rainParticles[i]
                if (drop.y < 0f || drop.y - drop.len > viewH) continue
                val streakBmp = rainStreakBitmaps[drop.tier]
                val halfBmpW = streakBmp.width * 0.5f
                val scaleY = drop.len / streakBmp.height.toFloat()
                // Exact equivalent of T(drop.x, drop.y) * R(slantAngle) * S(1, scaleY) * T(-halfBmpW, -bmpH)
                m[1] = -sinA * scaleY
                m[2] = drop.x - cosA * halfBmpW + sinA * drop.len
                m[4] = cosA * scaleY
                m[5] = drop.y - sinA * halfBmpW - cosA * drop.len
                rainDropMatrix.setValues(m)
                bitmapPaint.alpha = (fade * drop.alpha).toInt().coerceIn(0, 255)
                canvas.drawBitmap(streakBmp, rainDropMatrix, bitmapPaint)
            }
        }

        bokehFlakeBitmap?.let { flakeBmp ->
            if (snowParticles.isNotEmpty()) {
                for (i in 0 until snowParticles.size) {
                    val flake = snowParticles[i]
                    val sx = flake.x + sin(flake.phase) * flake.swayAmp
                    val sy = flake.y
                    val half = flake.sizePx * 0.5f
                    bitmapPaint.alpha = (fade * flake.alpha).toInt().coerceIn(0, 255)
                    tmpRect.set(sx - half, sy - half, sx + half, sy + half)
                    canvas.drawBitmap(flakeBmp, null, tmpRect, bitmapPaint)
                }
            }
            if (hailParticles.isNotEmpty()) {
                rainPaint.shader = null
                rainPaint.color = if (daylight) 0x80E0F2FE.toInt() else 0x7093C5FD
                for (i in 0 until hailParticles.size) {
                    val hail = hailParticles[i]
                    // Subtle faint ice streak + bright hail core
                    rainPaint.strokeWidth = hail.sizePx * 0.42f
                    rainPaint.alpha = (fade * hail.alpha * 0.55f).toInt()
                    canvas.drawLine(
                        hail.x + hail.sizePx * 1.1f,
                        hail.y - hail.sizePx * 4.5f,
                        hail.x,
                        hail.y,
                        rainPaint
                    )
                    val half = hail.sizePx * 0.72f
                    bitmapPaint.alpha = (fade * hail.alpha).toInt().coerceIn(0, 255)
                    tmpRect.set(hail.x - half, hail.y - half, hail.x + half, hail.y + half)
                    canvas.drawBitmap(flakeBmp, null, tmpRect, bitmapPaint)
                }
            }
        }

        if (windRibbons.isNotEmpty()) {
            for (i in 0 until windRibbons.size) {
                val ribbon = windRibbons[i]
                if (ribbon.x + ribbon.widthPx < 0f || ribbon.x > viewW) continue
                windPaint.alpha = (fade * ribbon.alpha).toInt().coerceIn(0, 255)
                canvas.withTranslation(ribbon.x, ribbon.y) {
                    drawPath(ribbon.path, windPaint)
                }
            }
        }
    }

    companion object {
        private const val INITIAL_ROTATION_3D = 1000f
        private const val RAIN_SLANT_DEG = 9f
        private val RAIN_SLANT_TAN = tan(RAIN_SLANT_DEG * PI / 180.0).toFloat()
    }
}
