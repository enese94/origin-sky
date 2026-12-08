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
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RadialGradient
import android.graphics.RectF
import android.graphics.Shader
import android.util.LruCache
import androidx.annotation.ColorInt
import androidx.core.graphics.ColorUtils
import androidx.core.graphics.createBitmap
import androidx.core.graphics.withClip
import androidx.core.graphics.withRotation
import androidx.core.graphics.withTranslation
import java.util.Random
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin

internal object OriginAtmospherePrimitives {

    private const val BITMAP_CACHE_MAX_KB = 4 * 1024 // 4 MB

    private val bitmapCache = object : LruCache<String, Bitmap>(BITMAP_CACHE_MAX_KB) {
        override fun sizeOf(key: String, value: Bitmap): Int =
            (value.allocationByteCount / 1024).coerceAtLeast(1)
    }

    private inline fun getOrCreateBitmap(key: String, create: () -> Bitmap): Bitmap {
        synchronized(bitmapCache) {
            bitmapCache.get(key)?.takeUnless { it.isRecycled }?.let { return it }
        }
        val created = create()
        synchronized(bitmapCache) {
            bitmapCache.get(key)?.takeUnless { it.isRecycled }?.let { return it }
            bitmapCache.put(key, created)
        }
        return created
    }

    /**
     * Pre-renders a feathered volumetric multi-lobe cloud puff with zero hard circular edges.
     * Every lobe fades smoothly to transparent alpha so overlapping clouds blend organically.
     */
    fun createSoftCloudPuffBitmap(
        widthPx: Int,
        heightPx: Int,
        @ColorInt topRimColor: Int,
        @ColorInt bodyColor: Int,
        @ColorInt shadowColor: Int,
    ): Bitmap {
        val w = widthPx.coerceAtLeast(64)
        val h = heightPx.coerceAtLeast(32)
        return getOrCreateBitmap("cloud:$w:$h:$topRimColor:$bodyColor:$shadowColor") {
            val bitmap = createBitmap(w, h, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(bitmap)
            val paint = Paint(Paint.ANTI_ALIAS_FLAG)

            data class Lobe(val cx: Float, val cy: Float, val r: Float, val color: Int)

            val lobes = listOf(
                // Base body & soft shadow belly lobes
                Lobe(w * 0.34f, h * 0.62f, w * 0.25f, shadowColor),
                Lobe(w * 0.64f, h * 0.60f, w * 0.24f, shadowColor),
                Lobe(w * 0.24f, h * 0.52f, w * 0.21f, bodyColor),
                Lobe(w * 0.76f, h * 0.54f, w * 0.20f, bodyColor),
                Lobe(w * 0.50f, h * 0.50f, w * 0.28f, bodyColor),
                // Sunlit / moonlit upper rim lobes
                Lobe(w * 0.42f, h * 0.37f, w * 0.21f, topRimColor),
                Lobe(w * 0.60f, h * 0.41f, w * 0.18f, topRimColor)
            )

            for (lobe in lobes) {
                val midColor = ColorUtils.setAlphaComponent(
                    lobe.color,
                    (Color.alpha(lobe.color) * 0.46f).toInt()
                )
                val outerFade = ColorUtils.setAlphaComponent(
                    lobe.color,
                    (Color.alpha(lobe.color) * 0.10f).toInt()
                )
                paint.shader = RadialGradient(
                    lobe.cx,
                    lobe.cy,
                    lobe.r.coerceAtLeast(1f),
                    intArrayOf(lobe.color, midColor, outerFade, Color.TRANSPARENT),
                    floatArrayOf(0f, 0.38f, 0.74f, 1f),
                    Shader.TileMode.CLAMP
                )
                canvas.drawCircle(lobe.cx, lobe.cy, lobe.r, paint)
            }
            bitmap
        }
    }

    /**
     * Pre-renders a subtle, realistic luminous moon disc with faint lunar maria shading.
     */
    fun createMoonBitmap(sizePx: Int): Bitmap {
        val s = sizePx.coerceAtLeast(48)
        return getOrCreateBitmap("moon:$s") {
            val bitmap = createBitmap(s, s, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(bitmap)
            val cx = s * 0.5f
            val cy = s * 0.5f
            val r = s * 0.44f
            val paint = Paint(Paint.ANTI_ALIAS_FLAG)

            val clip = Path().apply { addCircle(cx, cy, r, Path.Direction.CW) }
            canvas.withClip(clip) {
                paint.shader = RadialGradient(
                    cx - r * 0.28f,
                    cy - r * 0.28f,
                    r * 1.45f,
                    intArrayOf(0xFFFFFDF5.toInt(), 0xFFE6EEF8.toInt(), 0xFFB8CCE2.toInt()),
                    floatArrayOf(0f, 0.62f, 1f),
                    Shader.TileMode.CLAMP
                )
                drawCircle(cx, cy, r, paint)

                // Delicate lunar maria patches
                val patches = listOf(
                    Triple(cx - r * 0.24f, cy - r * 0.14f, r * 0.30f),
                    Triple(cx + r * 0.18f, cy - r * 0.26f, r * 0.22f),
                    Triple(cx + r * 0.12f, cy + r * 0.18f, r * 0.26f),
                    Triple(cx - r * 0.30f, cy + r * 0.24f, r * 0.18f)
                )
                for ((px, py, pr) in patches) {
                    paint.shader = RadialGradient(
                        px,
                        py,
                        pr,
                        intArrayOf(0x1E6C84A6, 0x0C6C84A6, Color.TRANSPARENT),
                        floatArrayOf(0f, 0.58f, 1f),
                        Shader.TileMode.CLAMP
                    )
                    drawCircle(px, py, pr, paint)
                }
            }
            bitmap
        }
    }

    /**
     * Pre-renders a soft radial-falloff luminous snow bokeh sprite.
     */
    fun createBokehFlakeBitmap(sizePx: Int): Bitmap {
        val s = sizePx.coerceAtLeast(16)
        return getOrCreateBitmap("bokeh:$s") {
            val bitmap = createBitmap(s, s, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(bitmap)
            val c = s * 0.5f
            val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                shader = RadialGradient(
                    c,
                    c,
                    c,
                    intArrayOf(0xF0FFFFFF.toInt(), 0x99E0F2FE.toInt(), 0x26BAE6FD, Color.TRANSPARENT),
                    floatArrayOf(0f, 0.36f, 0.72f, 1f),
                    Shader.TileMode.CLAMP
                )
            }
            canvas.drawCircle(c, c, c, paint)
            bitmap
        }
    }

    /**
     * Pre-renders and caches a vertical tapered rain streak sprite shared across city switches.
     */
    fun createRainStreakBitmap(
        widthPx: Int,
        heightPx: Int,
        strokeWidthPx: Float,
        @ColorInt midColor: Int,
        @ColorInt tipColor: Int,
    ): Bitmap {
        val w = widthPx.coerceAtLeast(3)
        val h = heightPx.coerceAtLeast(8)
        val strokeKey = (strokeWidthPx * 100f).toInt()
        return getOrCreateBitmap("rain:$w:$h:$strokeKey:$midColor:$tipColor") {
            val streakBitmap = createBitmap(w, h)
            val streakCanvas = Canvas(streakBitmap)
            val streakPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.STROKE
                strokeCap = Paint.Cap.ROUND
                strokeWidth = strokeWidthPx
                shader = LinearGradient(
                    0f,
                    0f,
                    0f,
                    h.toFloat(),
                    intArrayOf(Color.TRANSPARENT, midColor, tipColor),
                    floatArrayOf(0f, 0.62f, 1f),
                    Shader.TileMode.CLAMP
                )
            }
            val cx = w * 0.5f
            val pad = strokeWidthPx * 0.5f
            streakCanvas.drawLine(cx, pad, cx, h - pad, streakPaint)
            streakBitmap
        }
    }
}

/**
 * Volumetric sunlit bloom + gently breathing diagonal crepuscular shafts for clear/partly cloudy days.
 */
internal class OriginSolarLayer(
    viewWidth: Int,
    viewHeight: Int,
    private val subtle: Boolean,
) {
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val minDim = min(viewWidth, viewHeight).coerceAtLeast(1).toFloat()
    private val outerHaloRadius = minDim * if (subtle) 0.72f else 0.90f
    private val coronaRadius = minDim * if (subtle) 0.36f else 0.44f
    private val coreRadius = minDim * if (subtle) 0.11f else 0.145f

    private val outerHaloShader = RadialGradient(
        0f,
        0f,
        outerHaloRadius,
        intArrayOf(
            if (subtle) 0x33FFF7D6 else 0x52FFF7D6,
            if (subtle) 0x14FFE6A3 else 0x24FFE6A3,
            Color.TRANSPARENT
        ),
        floatArrayOf(0f, 0.48f, 1f),
        Shader.TileMode.CLAMP
    )
    private val coronaShader = RadialGradient(
        0f,
        0f,
        coronaRadius,
        intArrayOf(
            if (subtle) 0x4DFFFFFF else 0x78FFFFFF,
            if (subtle) 0x22FFF3C4 else 0x38FFF3C4,
            Color.TRANSPARENT
        ),
        floatArrayOf(0f, 0.54f, 1f),
        Shader.TileMode.CLAMP
    )
    private val coreShader = RadialGradient(
        0f,
        0f,
        coreRadius,
        intArrayOf(
            if (subtle) 0xBAFFFFFF.toInt() else 0xF5FFFFFF.toInt(),
            if (subtle) 0x60FFFCE8 else 0x99FFFCE8.toInt(),
            Color.TRANSPARENT
        ),
        floatArrayOf(0f, 0.45f, 1f),
        Shader.TileMode.CLAMP
    )

    private data class Shaft(
        val angleDeg: Float,
        val path: Path,
        val shader: LinearGradient,
        val phaseOffset: Float,
        val baseAlpha: Float,
    )

    private val shafts: List<Shaft>
    private var elapsedSec = 0f

    init {
        val shaftLen = minDim * 0.95f
        val beamSpecs = listOf(
            Triple(-142f, 0.08f, if (subtle) 0.16f else 0.26f),
            Triple(-126f, 0.13f, if (subtle) 0.20f else 0.34f),
            Triple(-108f, 0.10f, if (subtle) 0.14f else 0.24f),
            Triple(-92f, 0.07f, if (subtle) 0.10f else 0.18f)
        )
        shafts = beamSpecs.mapIndexed { idx, (angle, spreadFactor, alpha) ->
            val halfNear = coreRadius * 0.42f
            val halfFar = shaftLen * spreadFactor
            val path = Path().apply {
                moveTo(0f, -halfNear)
                lineTo(shaftLen, -halfFar)
                lineTo(shaftLen, halfFar)
                lineTo(0f, halfNear)
                close()
            }
            val shader = LinearGradient(
                0f,
                0f,
                shaftLen,
                0f,
                intArrayOf(0x30FFF8D6, 0x14FFF4C2, Color.TRANSPARENT),
                floatArrayOf(0f, 0.46f, 1f),
                Shader.TileMode.CLAMP
            )
            Shaft(angle, path, shader, idx * 1.4f, alpha)
        }
    }

    fun update(intervalMs: Long, animate: Boolean) {
        if (!animate) return
        elapsedSec = (elapsedSec + intervalMs / 1000f) % 628.3f
    }

    fun draw(
        canvas: Canvas,
        viewWidth: Int,
        viewHeight: Int,
        fade: Float,
        rotation2D: Float,
        rotation3D: Float,
    ) {
        val deltaX = (sin(rotation2D * PI / 180.0) * 0.14 * viewWidth).toFloat()
        val deltaY = (sin(rotation3D * PI / 180.0) * -0.14 * viewWidth).toFloat()
        val sunX = viewWidth * 0.80f + deltaX
        val sunY = min(viewWidth * 0.24f, viewHeight * 0.22f) + deltaY
        val breathe = 0.94f + 0.06f * sin(elapsedSec * 0.65f)

        canvas.withTranslation(sunX, sunY) {
            // Wide warm atmospheric bloom
            paint.shader = outerHaloShader
            paint.alpha = (fade * breathe * 255f).toInt()
            drawCircle(0f, 0f, outerHaloRadius, paint)

            // Soft diagonal crepuscular rays drifting down toward lower-left
            for (i in 0 until shafts.size) {
                val shaft = shafts[i]
                val shaftPulse = 0.72f + 0.28f * sin(elapsedSec * 0.45f + shaft.phaseOffset)
                paint.shader = shaft.shader
                paint.alpha = (fade * shaft.baseAlpha * shaftPulse * 255f).toInt()
                val wobble = sin(elapsedSec * 0.25f + shaft.phaseOffset) * 1.6f
                canvas.withRotation(shaft.angleDeg + wobble) {
                    drawPath(shaft.path, paint)
                }
            }

            // Inner solar corona & luminous core
            paint.shader = coronaShader
            paint.alpha = (fade * 255f).toInt()
            drawCircle(0f, 0f, coronaRadius, paint)

            paint.shader = coreShader
            paint.alpha = (fade * 255f).toInt()
            drawCircle(0f, 0f, coreRadius, paint)

            paint.shader = null
        }
    }
}

/**
 * Altitude-weighted twinkling starfield + rare subtle shooting stars for night skies.
 */
internal class OriginStarfieldLayer(
    private val viewWidth: Int,
    private val viewHeight: Int,
    count: Int,
    maxYFraction: Float,
    private val includeShootingStars: Boolean,
    private val animate: Boolean,
) {
    private class Star(
        val x: Float,
        val y: Float,
        val radius: Float,
        @ColorInt val color: Int,
        val baseAlpha: Float,
        val periodMs: Float,
        var phaseMs: Float,
        val hasGlow: Boolean,
    )

    private class ShootingStar(
        private val w: Int,
        private val h: Int,
        private val random: Random,
    ) {
        var x = 0f
        var y = 0f
        var length = 0f
        var speed = 0f
        var delayMs = 0f
        var progressMs = 0f
        var active = false

        init {
            reset(initial = true)
        }

        private fun reset(initial: Boolean) {
            active = false
            progressMs = 0f
            delayMs = (if (initial) 2500f else 6500f) + random.nextFloat() * 11000f
            x = w * (0.35f + random.nextFloat() * 0.58f)
            y = h * (0.04f + random.nextFloat() * 0.18f)
            length = w * (0.14f + random.nextFloat() * 0.12f)
            speed = w * 0.00105f
        }

        fun update(dtMs: Long) {
            if (!active) {
                progressMs += dtMs
                if (progressMs >= delayMs) {
                    active = true
                    progressMs = 0f
                }
                return
            }
            val move = speed * dtMs
            x -= move * 0.86f
            y += move * 0.50f
            progressMs += dtMs
            if (x < -length || y > h * 0.52f || progressMs > 1200f) {
                reset(initial = false)
            }
        }

        val alphaFactor: Float
            get() {
                if (!active) return 0f
                val t = (progressMs / 950f).coerceIn(0f, 1f)
                return sin(t * PI).toFloat()
            }
    }

    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val shootPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
        strokeWidth = (min(viewWidth, viewHeight) * 0.0032f).coerceIn(1.5f, 3.2f)
    }
    private val shootShader = LinearGradient(
        0f,
        0f,
        -(viewWidth * 0.22f).coerceAtLeast(1f),
        0f,
        intArrayOf(0xFFE0F2FE.toInt(), 0x70BAE6FD, Color.TRANSPARENT),
        floatArrayOf(0f, 0.35f, 1f),
        Shader.TileMode.CLAMP
    ).also { shootPaint.shader = it }

    private val stars: Array<Star>
    private val shootingStars: Array<ShootingStar>

    val hasActiveMeteor: Boolean
        get() = shootingStars.any { it.active }

    init {
        val random = Random(1337L + count)
        val palette = intArrayOf(
            0xFFF8FAFC.toInt(), // crisp star white
            0xFFE0F2FE.toInt(), // cool ice-white
            0xFFBAE6FD.toInt(), // pale sky blue
            0xFFFEF3C7.toInt()  // faint warm star
        )
        val minDim = min(viewWidth, viewHeight).coerceAtLeast(1).toFloat()
        stars = Array(count) { i ->
            // Skew Y upward for realistic sky horizon perspective
            val u = random.nextFloat()
            val yFrac = (u * u * 0.42f + u * 0.58f) * maxYFraction
            val brightness = (1f - (yFrac / maxYFraction) * 0.55f) * (0.45f + 0.55f * random.nextFloat())
            val isHeroStar = i % 9 == 0
            val r = minDim * (if (isHeroStar) 0.0036f else 0.0014f + random.nextFloat() * 0.0015f)
            Star(
                x = viewWidth * (0.04f + random.nextFloat() * 0.92f),
                y = viewHeight * (0.03f + yFrac),
                radius = r.coerceAtLeast(1f),
                color = palette[i % palette.size],
                baseAlpha = brightness.coerceIn(0.24f, 0.92f),
                periodMs = 2800f + random.nextFloat() * 3600f,
                phaseMs = random.nextFloat() * 5000f,
                hasGlow = isHeroStar
            )
        }
        shootingStars = Array(if (animate && includeShootingStars) 2 else 0) {
            ShootingStar(viewWidth, viewHeight, random)
        }
    }

    fun update(dtMs: Long) {
        if (!animate) return
        for (star in stars) {
            star.phaseMs = (star.phaseMs + dtMs) % star.periodMs
        }
        for (s in shootingStars) {
            s.update(dtMs)
        }
    }

    fun draw(
        canvas: Canvas,
        fade: Float,
        alphaScale: Float,
        rotation2D: Float,
        rotation3D: Float,
    ) {
        val parallaxX = (sin(rotation2D * PI / 180.0) * 0.035f * viewWidth).toFloat()
        val parallaxY = (sin(rotation3D * PI / 180.0) * -0.025f * viewHeight).toFloat()
        paint.shader = null
        paint.style = Paint.Style.FILL

        for (star in stars) {
            val twinkle = 0.52f + 0.48f * sin((star.phaseMs / star.periodMs) * 2.0 * PI).toFloat()
            val alpha = (fade * alphaScale * star.baseAlpha * twinkle * 255f).toInt().coerceIn(0, 255)
            if (alpha <= 2) continue
            val sx = star.x + parallaxX
            val sy = star.y + parallaxY
            if (star.hasGlow) {
                paint.color = star.color
                paint.alpha = (alpha * 0.24f).toInt()
                canvas.drawCircle(sx, sy, star.radius * 2.8f, paint)
            }
            paint.color = star.color
            paint.alpha = alpha
            canvas.drawCircle(sx, sy, star.radius, paint)
        }

        for (meteor in shootingStars) {
            if (!meteor.active) continue
            val a = (fade * alphaScale * meteor.alphaFactor * 230f).toInt().coerceIn(0, 255)
            if (a <= 2) continue
            shootPaint.alpha = a
            canvas.withTranslation(meteor.x + parallaxX, meteor.y + parallaxY) {
                canvas.withRotation(150f) {
                    drawLine(0f, 0f, meteor.length, 0f, shootPaint)
                }
            }
        }
    }
}

/**
 * Localized intra-cloud sheet lightning illuminating storm cloud pockets in cool ice-white (zero purple).
 */
internal class OriginLightningLayer(
    private val viewWidth: Int,
    private val viewHeight: Int,
) {
    private val random = Random()
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val pocketShaders: Array<RadialGradient>
    private var activePocket = 0
    private var progressMs = 0L
    private var delayMs = 4500L
    private var alpha = 0f

    val isFlashing: Boolean
        get() = alpha > 0.01f || progressMs > delayMs - 60L

    init {
        val pockets = listOf(
            0.30f to 0.14f,
            0.66f to 0.17f,
            0.48f to 0.12f
        )
        val radius = maxOf(viewWidth, viewHeight) * 0.42f
        pocketShaders = pockets.map { (fx, fy) ->
            RadialGradient(
                viewWidth * fx,
                viewHeight * fy,
                radius.coerceAtLeast(1f),
                intArrayOf(0x88E0F2FE.toInt(), 0x3893C5FD, Color.TRANSPARENT),
                floatArrayOf(0f, 0.52f, 1f),
                Shader.TileMode.CLAMP
            )
        }.toTypedArray()
        resetDelay()
    }

    private fun resetDelay() {
        progressMs = 0L
        delayMs = 4200L + random.nextInt(5200)
        activePocket = random.nextInt(pocketShaders.size)
        alpha = 0f
    }

    fun update(dtMs: Long, animate: Boolean) {
        if (!animate) {
            alpha = 0f
            return
        }
        progressMs += dtMs
        val totalWindow = delayMs + FLASH_DURATION_MS
        if (progressMs >= totalWindow) {
            resetDelay()
            return
        }
        val t = (progressMs - delayMs).toFloat()
        alpha = when {
            t < 0f -> 0f
            t < 75f -> (t / 75f) * 0.95f
            t < 155f -> 0.95f * (1f - (t - 75f) / 80f)
            t < 210f -> 0.12f + ((t - 155f) / 55f) * 0.52f
            t < FLASH_DURATION_MS -> 0.64f * (1f - (t - 210f) / (FLASH_DURATION_MS - 210f))
            else -> 0f
        }.coerceIn(0f, 1f)
    }

    fun draw(canvas: Canvas, fade: Float) {
        if (alpha <= 0.01f) return
        paint.shader = pocketShaders[activePocket]
        paint.alpha = (fade * alpha * 0.52f * 255f).toInt().coerceIn(0, 255)
        canvas.drawRect(0f, 0f, viewWidth.toFloat(), viewHeight * 0.60f, paint)
        paint.shader = null
    }

    companion object {
        private const val FLASH_DURATION_MS = 390L
    }
}
