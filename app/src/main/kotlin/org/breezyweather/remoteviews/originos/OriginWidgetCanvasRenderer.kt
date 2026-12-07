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

package org.breezyweather.remoteviews.originos

import android.appwidget.AppWidgetManager
import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.DashPathEffect
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.PorterDuff
import android.graphics.PorterDuffXfermode
import android.graphics.RadialGradient
import android.graphics.RectF
import android.graphics.Shader
import android.os.Build
import android.os.Bundle
import android.util.SizeF
import android.view.View
import android.widget.RemoteViews
import androidx.annotation.ColorInt
import androidx.compose.ui.graphics.toArgb
import androidx.core.graphics.ColorUtils
import androidx.core.graphics.createBitmap
import androidx.core.graphics.drawable.toBitmap
import androidx.core.graphics.withScale
import androidx.core.os.BundleCompat
import breezyweather.domain.location.model.Location
import breezyweather.domain.weather.model.Hourly
import breezyweather.domain.weather.reference.WeatherCode
import org.breezyweather.R
import org.breezyweather.common.extensions.formatMeasure
import org.breezyweather.common.extensions.getHour
import org.breezyweather.common.options.appearance.OriginGlassStyle
import org.breezyweather.domain.location.model.isDaylight
import org.breezyweather.ui.theme.originos.OriginColorScheme
import org.breezyweather.ui.theme.originos.OriginThermalPalette
import org.breezyweather.ui.theme.resource.ResourceHelper
import org.breezyweather.ui.theme.resource.providers.ResourceProvider
import org.breezyweather.unit.formatting.UnitWidth
import org.breezyweather.unit.temperature.Temperature
import org.breezyweather.unit.temperature.TemperatureUnit
import kotlin.math.exp
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

/**
 * Hybrid OriginOS 7 widget renderer:
 * - All text (`TextView`, `TextClock`) renders natively in Android XML RemoteViews at 100%
 *   screen DPI with tabular numerals (`tnum`), eliminating bitmap text blur.
 * - Backgrounds are lightweight dynamic atmospheric sky bitmaps with celestial/weather layers
 *   (sun halo, starry night, cloud wisps, rain sheen, specular rim border).
 * - Narrow graphic strips (hourly Bezier curves, chromatic UV/AQI gauges, thermal bars) render
 *   at high pixel density within strict RemoteViews Binder limits.
 */
object OriginWidgetCanvasRenderer {

    val SLATE_50: Int = 0xFFF8FAFC.toInt()
    val SLATE_BORDER_HALO: Int = 0x660F172A

    private data class AtmosphericBackdropKey(
        val pxW: Int,
        val pxH: Int,
        val skyTop: Int,
        val skyMid: Int,
        val skyBottom: Int,
        val accentPrimary: Int,
        val isLightSky: Boolean,
        val weatherCode: WeatherCode?,
        val isDaylight: Boolean,
        val glassStyle: OriginGlassStyle,
    )

    private data class DarkTelemetryBackdropKey(
        val pxW: Int,
        val pxH: Int,
        val accentTint: Int,
        val glassStyle: OriginGlassStyle,
    )

    private val backdropCacheLock = Any()
    private val backdropCache = object : LinkedHashMap<Any, Bitmap>(16, 0.75f, true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<Any, Bitmap>?): Boolean = size > 12
    }

    fun initializeOriginRemoteViews(
        appWidgetManager: AppWidgetManager,
        widgetId: Int,
        defaultWidthDp: Float,
        defaultHeightDp: Float,
        build: (dpWidth: Float, dpHeight: Float, sizeCount: Int) -> RemoteViews,
    ): RemoteViews {
        val options = appWidgetManager.getAppWidgetOptions(widgetId)
        val parcelableSizes = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            BundleCompat.getParcelableArrayList(
                options,
                AppWidgetManager.OPTION_APPWIDGET_SIZES,
                SizeF::class.java
            )
        } else {
            null
        }

        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S || parcelableSizes.isNullOrEmpty()) {
            val landscapeSize = extractSizeDp(options, portrait = false, defaultWidthDp, defaultHeightDp)
            val portraitSize = extractSizeDp(options, portrait = true, defaultWidthDp, defaultHeightDp)
            if (landscapeSize == portraitSize) {
                return build(landscapeSize.first, landscapeSize.second, 1)
            }
            return RemoteViews(
                build(landscapeSize.first, landscapeSize.second, 2),
                build(portraitSize.first, portraitSize.second, 2)
            )
        }

        val distinctSizes = parcelableSizes.distinctBy {
            "${it.width.roundToInt()}x${it.height.roundToInt()}"
        }.take(4)

        val count = max(1, distinctSizes.size)
        val map = LinkedHashMap<SizeF, RemoteViews>(count)
        for (size in distinctSizes) {
            val dpW = if (size.width > 16f) size.width else defaultWidthDp
            val dpH = if (size.height > 16f) size.height else defaultHeightDp
            map[size] = build(dpW, dpH, count)
        }
        return RemoteViews(map)
    }

    private fun extractSizeDp(
        bundle: Bundle,
        portrait: Boolean,
        defaultW: Float,
        defaultH: Float,
    ): Pair<Float, Float> {
        val rawW = if (portrait) {
            bundle.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH)
        } else {
            bundle.getInt(AppWidgetManager.OPTION_APPWIDGET_MAX_WIDTH)
        }
        val rawH = if (portrait) {
            bundle.getInt(AppWidgetManager.OPTION_APPWIDGET_MAX_HEIGHT)
        } else {
            bundle.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT)
        }
        val dpW = if (rawW >= 40) rawW.toFloat() else defaultW
        val dpH = if (rawH >= 40) rawH.toFloat() else defaultH
        return dpW to dpH
    }

    /**
     * Binds the crisp native-DPI XML vector rim overlay (`R.id.widget_origin_rim`) to match the
     * active [OriginGlassStyle] and light/dark surface contrast.
     */
    fun bindOriginGlassRim(
        views: RemoteViews,
        glassStyle: OriginGlassStyle,
        isDarkSurface: Boolean,
    ) {
        val rimRes = when (glassStyle) {
            OriginGlassStyle.LIQUID_GLASS -> {
                if (isDarkSurface) {
                    R.drawable.widget_origin_rim_dark_liquid
                } else {
                    R.drawable.widget_origin_rim_liquid
                }
            }
            OriginGlassStyle.FROSTED_GLASS -> {
                if (isDarkSurface) {
                    R.drawable.widget_origin_rim_dark_frosted
                } else {
                    R.drawable.widget_origin_rim_frosted
                }
            }
            OriginGlassStyle.SIMPLE_BLUR -> 0
        }
        if (rimRes != 0) {
            views.setViewVisibility(R.id.widget_origin_rim, View.VISIBLE)
            views.setImageViewResource(R.id.widget_origin_rim, rimRes)
        } else {
            views.setImageViewResource(R.id.widget_origin_rim, 0)
            views.setViewVisibility(R.id.widget_origin_rim, View.GONE)
        }
    }

    private fun computeBackdropDimensions(
        dpWidth: Float,
        dpHeight: Float,
        minHeightDp: Float,
        minPxH: Int,
        sizeCount: Int,
    ): Pair<Pair<Int, Int>, Pair<Float, Float>> {
        val safeDpW = dpWidth.coerceAtLeast(60f)
        val safeDpH = dpHeight.coerceAtLeast(minHeightDp)
        val maxSidePx = if (sizeCount > 2) 300f else 380f
        val scale = min(2.0f, maxSidePx / max(safeDpW, safeDpH)).coerceIn(0.85f, 2.0f)

        val pxW = (safeDpW * scale).roundToInt().coerceAtLeast(80)
        val pxH = (safeDpH * scale).roundToInt().coerceAtLeast(minPxH)
        return (pxW to pxH) to (safeDpW to safeDpH)
    }

    /**
     * Pre-Android 12 (`< API 31`) does not support `android:clipToOutline` in XML RemoteViews;
     * mask outer corners AFTER blur and interior glass finish to match `16dp` `material3_widget_corner_radius`.
     */
    private fun applyPreSWidgetCornerMask(
        canvas: Canvas,
        safeDpW: Float,
        safeDpH: Float,
        cornerRadiusDp: Float = 16f,
    ) {
        if (Build.VERSION.SDK_INT !in 1 until Build.VERSION_CODES.S) return
        val maskPath = Path().apply {
            addRoundRect(RectF(0f, 0f, safeDpW, safeDpH), cornerRadiusDp, cornerRadiusDp, Path.Direction.CW)
            fillType = Path.FillType.INVERSE_WINDING
        }
        val clearPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            xfermode = PorterDuffXfermode(PorterDuff.Mode.CLEAR)
        }
        canvas.drawPath(maskPath, clearPaint)
    }

    /**
     * Renders ONLY the smooth OriginOS atmospheric sky backdrop (no text, no rasterized rim)
     * full-bleed across the entire bitmap so launcher corner clipping and XML rim remain razor sharp.
     */
    fun renderAtmosphericBackdrop(
        dpWidth: Float,
        dpHeight: Float,
        sizeCount: Int,
        scheme: OriginColorScheme,
        weatherCode: WeatherCode?,
        isDaylight: Boolean,
        glassStyle: OriginGlassStyle = OriginGlassStyle.LIQUID_GLASS,
    ): Bitmap {
        val (pxSize, dpSize) = computeBackdropDimensions(
            dpWidth = dpWidth,
            dpHeight = dpHeight,
            minHeightDp = 60f,
            minPxH = 80,
            sizeCount = sizeCount
        )
        val (pxW, pxH) = pxSize
        val (safeDpW, safeDpH) = dpSize
        val cacheKey = AtmosphericBackdropKey(
            pxW = pxW,
            pxH = pxH,
            skyTop = scheme.skyTop.toArgb(),
            skyMid = scheme.skyMid.toArgb(),
            skyBottom = scheme.skyBottom.toArgb(),
            accentPrimary = scheme.accentPrimary.toArgb(),
            isLightSky = scheme.isLightSky,
            weatherCode = weatherCode,
            isDaylight = isDaylight,
            glassStyle = glassStyle
        )
        synchronized(backdropCacheLock) {
            backdropCache[cacheKey]?.let { if (!it.isRecycled) return it }
        }
        val bitmap = createBitmap(pxW, pxH, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)

        canvas.withScale(pxW / safeDpW, pxH / safeDpH) {
            val bounds = RectF(0f, 0f, safeDpW, safeDpH)
            val skyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                shader = LinearGradient(
                    0f,
                    0f,
                    0f,
                    safeDpH,
                    intArrayOf(
                        scheme.skyTop.toArgb(),
                        scheme.skyMid.toArgb(),
                        scheme.skyBottom.toArgb()
                    ),
                    floatArrayOf(0f, 0.54f, 1f),
                    Shader.TileMode.CLAMP
                )
            }
            drawRect(bounds, skyPaint)

            // Dynamic celestial / weather ambiance layer matching local weather
            drawWeatherAmbiance(this, safeDpW, safeDpH, scheme, weatherCode, isDaylight)

            // Calibrated progressive daylight legibility gradient on bright skies so white
            // headers, temperatures, and sub-panels stay crisp without dulling the blue sky
            val veilPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                shader = if (isDaylight && scheme.isLightSky) {
                    LinearGradient(
                        0f,
                        0f,
                        0f,
                        safeDpH,
                        intArrayOf(0x160F1E36, 0x340F1E36, 0x4C0B1930),
                        floatArrayOf(0f, 0.52f, 1f),
                        Shader.TileMode.CLAMP
                    )
                } else {
                    val scrimColor = if (isDaylight) 0x1A0F1E36 else 0x220F172A
                    LinearGradient(
                        0f,
                        safeDpH * 0.54f,
                        0f,
                        safeDpH,
                        intArrayOf(Color.TRANSPARENT, scrimColor),
                        null,
                        Shader.TileMode.CLAMP
                    )
                }
            }
            drawRect(bounds, veilPaint)
        }

        // Blur BEFORE any corner masking while every pixel is 100% opaque (zero black corner bleed)
        when (glassStyle) {
            OriginGlassStyle.FROSTED_GLASS -> applyFastBitmapBlur(bitmap, radius = 9)
            OriginGlassStyle.SIMPLE_BLUR -> applyFastBitmapBlur(bitmap, radius = 4)
            OriginGlassStyle.LIQUID_GLASS -> Unit
        }

        // Interior specular / satin finish only (rim stroke is rendered crisply by XML overlay)
        canvas.withScale(pxW / safeDpW, pxH / safeDpH) {
            val bounds = RectF(0f, 0f, safeDpW, safeDpH)
            drawWidgetGlassFinish(
                canvas = this,
                bounds = bounds,
                glassStyle = glassStyle,
                accentTint = scheme.accentPrimary.toArgb(),
                isDarkSurface = !isDaylight,
                isLightDaySky = isDaylight && scheme.isLightSky
            )
            applyPreSWidgetCornerMask(this, safeDpW, safeDpH)
        }
        synchronized(backdropCacheLock) {
            backdropCache[cacheKey] = bitmap
        }
        return bitmap
    }

    /**
     * Dark charcoal telemetry card matching vivo OriginOS 2x1 UV & PM2.5 widgets,
     * rendered full-bleed so native outline clipping and XML rim stay razor sharp.
     */
    fun renderDarkTelemetryBackdrop(
        dpWidth: Float,
        dpHeight: Float,
        sizeCount: Int,
        accentTint: Int = 0xFF334155.toInt(),
        glassStyle: OriginGlassStyle = OriginGlassStyle.LIQUID_GLASS,
    ): Bitmap {
        val (pxSize, dpSize) = computeBackdropDimensions(
            dpWidth = dpWidth,
            dpHeight = dpHeight,
            minHeightDp = 48f,
            minPxH = 64,
            sizeCount = sizeCount
        )
        val (pxW, pxH) = pxSize
        val (safeDpW, safeDpH) = dpSize
        val cacheKey = DarkTelemetryBackdropKey(
            pxW = pxW,
            pxH = pxH,
            accentTint = accentTint,
            glassStyle = glassStyle
        )
        synchronized(backdropCacheLock) {
            backdropCache[cacheKey]?.let { if (!it.isRecycled) return it }
        }
        val bitmap = createBitmap(pxW, pxH, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)

        canvas.withScale(pxW / safeDpW, pxH / safeDpH) {
            val bounds = RectF(0f, 0f, safeDpW, safeDpH)
            val baseColors = when (glassStyle) {
                OriginGlassStyle.LIQUID_GLASS -> intArrayOf(0xEB1E2532.toInt(), 0xEB2A3242.toInt())
                OriginGlassStyle.FROSTED_GLASS -> intArrayOf(0xF02D3748.toInt(), 0xF0384457.toInt())
                OriginGlassStyle.SIMPLE_BLUR -> intArrayOf(0xE0202632.toInt(), 0xE0242B38.toInt())
            }
            val basePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                shader = LinearGradient(
                    0f,
                    0f,
                    safeDpW,
                    safeDpH,
                    baseColors,
                    null,
                    Shader.TileMode.CLAMP
                )
            }
            drawRect(bounds, basePaint)

            val tintGlow = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                shader = RadialGradient(
                    safeDpW * 0.84f,
                    safeDpH * 0.18f,
                    max(safeDpW, safeDpH) * 0.72f,
                    intArrayOf(
                        ColorUtils.setAlphaComponent(accentTint, 34),
                        Color.TRANSPARENT
                    ),
                    null,
                    Shader.TileMode.CLAMP
                )
            }
            drawRect(bounds, tintGlow)

            drawWidgetGlassFinish(
                canvas = this,
                bounds = bounds,
                glassStyle = glassStyle,
                accentTint = accentTint,
                isDarkSurface = true
            )
            applyPreSWidgetCornerMask(this, safeDpW, safeDpH)
        }
        synchronized(backdropCacheLock) {
            backdropCache[cacheKey] = bitmap
        }
        return bitmap
    }

    private fun drawWidgetGlassFinish(
        canvas: Canvas,
        bounds: RectF,
        glassStyle: OriginGlassStyle,
        @ColorInt accentTint: Int,
        isDarkSurface: Boolean,
        isLightDaySky: Boolean = false,
    ) {
        val w = bounds.width()
        val h = bounds.height()
        when (glassStyle) {
            OriginGlassStyle.LIQUID_GLASS -> {
                // Optical top meniscus highlight + subtle refractive caustic sheen
                val topSheen = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    shader = LinearGradient(
                        0f,
                        0f,
                        0f,
                        h * 0.44f,
                        intArrayOf(
                            when {
                                isDarkSurface -> 0x38FFFFFF
                                isLightDaySky -> 0x30FFFFFF
                                else -> 0x42FFFFFF
                            },
                            ColorUtils.setAlphaComponent(accentTint, if (isLightDaySky) 14 else 22),
                            Color.TRANSPARENT
                        ),
                        floatArrayOf(0f, 0.35f, 1f),
                        Shader.TileMode.CLAMP
                    )
                }
                canvas.drawRect(bounds, topSheen)

                val caustic = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    shader = RadialGradient(
                        w * 0.24f,
                        -h * 0.08f,
                        max(w, h) * 0.68f,
                        intArrayOf(
                            if (isLightDaySky) 0x26FFFFFF else 0x3CFFFFFF,
                            ColorUtils.setAlphaComponent(accentTint, if (isLightDaySky) 16 else 26),
                            Color.TRANSPARENT
                        ),
                        floatArrayOf(0f, 0.45f, 1f),
                        Shader.TileMode.CLAMP
                    )
                }
                canvas.drawRect(bounds, caustic)
            }

            OriginGlassStyle.FROSTED_GLASS -> {
                // Calibrated satin frosted veil: keep subtle on bright daylight skies so white text pops
                val frostColors = when {
                    isDarkSurface -> intArrayOf(0x24F8FAFC, 0x18E2E8F0, 0x20F1F5F9)
                    isLightDaySky -> intArrayOf(0x1CF8FAFC, 0x12E2E8F0, 0x16F1F5F9)
                    else -> intArrayOf(0x2AF8FAFC, 0x1EE2E8F0, 0x24F1F5F9)
                }
                val frostVeil = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    shader = LinearGradient(
                        0f,
                        0f,
                        w,
                        h,
                        frostColors,
                        floatArrayOf(0f, 0.52f, 1f),
                        Shader.TileMode.CLAMP
                    )
                }
                canvas.drawRect(bounds, frostVeil)

                // Subtle deterministic micro-frosted satin texture speckles
                val grainPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    style = Paint.Style.FILL
                    color = if (isLightDaySky) 0x10FFFFFF else 0x14FFFFFF
                }
                val step = 13f
                var row = 0
                var y = 6f
                while (y < h) {
                    var x = if (row % 2 == 0) 5f else 11.5f
                    while (x < w) {
                        canvas.drawCircle(x, y, 0.55f, grainPaint)
                        x += step
                    }
                    y += step
                    row++
                }
            }

            OriginGlassStyle.SIMPLE_BLUR -> {
                // Minimal airy borderless translucent blur wash — zero specular glint or border
                val cleanHaze = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = if (isDarkSurface) 0x140F172A else 0x0E0F172A
                }
                canvas.drawRect(bounds, cleanHaze)
            }
        }
    }

    /**
     * Fast 2-pass alpha-weighted separable box blur approximating a Gaussian blur on widget
     * backdrops (weights RGB by pixel alpha so transparent pixels never bleed dark halos).
     */
    private fun applyFastBitmapBlur(bitmap: Bitmap, radius: Int) {
        val w = bitmap.width
        val h = bitmap.height
        if (radius < 1 || w < 4 || h < 4) return
        val pixels = IntArray(w * h)
        val temp = IntArray(w * h)
        bitmap.getPixels(pixels, 0, w, 0, 0, w, h)
        val r = radius.coerceAtMost(min(w, h) / 4).coerceAtLeast(1)

        repeat(2) {
            // Horizontal pass
            for (y in 0 until h) {
                val row = y * w
                var aSum = 0
                var rSum = 0
                var gSum = 0
                var bSum = 0
                for (i in -r..r) {
                    val p = pixels[row + i.coerceIn(0, w - 1)]
                    val pa = (p ushr 24) and 0xFF
                    aSum += pa
                    rSum += ((p ushr 16) and 0xFF) * pa
                    gSum += ((p ushr 8) and 0xFF) * pa
                    bSum += (p and 0xFF) * pa
                }
                for (x in 0 until w) {
                    val origA = (pixels[row + x] ushr 24) and 0xFF
                    temp[row + x] = if (aSum > 0 && origA > 0) {
                        (origA shl 24) or
                            ((rSum / aSum).coerceIn(0, 255) shl 16) or
                            ((gSum / aSum).coerceIn(0, 255) shl 8) or
                            (bSum / aSum).coerceIn(0, 255)
                    } else {
                        0
                    }
                    val outP = pixels[row + (x - r).coerceIn(0, w - 1)]
                    val inP = pixels[row + (x + r + 1).coerceIn(0, w - 1)]
                    val outA = (outP ushr 24) and 0xFF
                    val inA = (inP ushr 24) and 0xFF
                    aSum += inA - outA
                    rSum += ((inP ushr 16) and 0xFF) * inA - ((outP ushr 16) and 0xFF) * outA
                    gSum += ((inP ushr 8) and 0xFF) * inA - ((outP ushr 8) and 0xFF) * outA
                    bSum += (inP and 0xFF) * inA - (outP and 0xFF) * outA
                }
            }
            // Vertical pass
            for (x in 0 until w) {
                var aSum = 0
                var rSum = 0
                var gSum = 0
                var bSum = 0
                for (i in -r..r) {
                    val p = temp[i.coerceIn(0, h - 1) * w + x]
                    val pa = (p ushr 24) and 0xFF
                    aSum += pa
                    rSum += ((p ushr 16) and 0xFF) * pa
                    gSum += ((p ushr 8) and 0xFF) * pa
                    bSum += (p and 0xFF) * pa
                }
                for (y in 0 until h) {
                    val idx = y * w + x
                    val origA = (temp[idx] ushr 24) and 0xFF
                    pixels[idx] = if (aSum > 0 && origA > 0) {
                        (origA shl 24) or
                            ((rSum / aSum).coerceIn(0, 255) shl 16) or
                            ((gSum / aSum).coerceIn(0, 255) shl 8) or
                            (bSum / aSum).coerceIn(0, 255)
                    } else {
                        0
                    }
                    val outP = temp[(y - r).coerceIn(0, h - 1) * w + x]
                    val inP = temp[(y + r + 1).coerceIn(0, h - 1) * w + x]
                    val outA = (outP ushr 24) and 0xFF
                    val inA = (inP ushr 24) and 0xFF
                    aSum += inA - outA
                    rSum += ((inP ushr 16) and 0xFF) * inA - ((outP ushr 16) and 0xFF) * outA
                    gSum += ((inP ushr 8) and 0xFF) * inA - ((outP ushr 8) and 0xFF) * outA
                    bSum += (inP and 0xFF) * inA - (outP and 0xFF) * outA
                }
            }
        }
        bitmap.setPixels(pixels, 0, w, 0, 0, w, h)
    }

    private fun drawWeatherAmbiance(
        canvas: Canvas,
        w: Float,
        h: Float,
        scheme: OriginColorScheme,
        weatherCode: WeatherCode?,
        isDaylight: Boolean,
    ) {
        val glowColor = scheme.skyHorizonGlow.toArgb()
        val peakGlowAlpha = if (isDaylight && scheme.isLightSky) 70 else 108
        val glowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = RadialGradient(
                w * 0.80f,
                h * 0.16f,
                max(w, h) * 0.85f,
                intArrayOf(
                    ColorUtils.setAlphaComponent(glowColor, peakGlowAlpha),
                    ColorUtils.setAlphaComponent(glowColor, 24),
                    Color.TRANSPARENT
                ),
                floatArrayOf(0f, 0.55f, 1f),
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawRect(0f, 0f, w, h, glowPaint)

        when (weatherCode) {
            WeatherCode.CLEAR, null -> {
                if (isDaylight) {
                    val sunPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                        shader = RadialGradient(
                            w * 0.84f,
                            h * 0.16f,
                            max(w, h) * 0.62f,
                            intArrayOf(0x4CFFF4B8, 0x1CFDE68A, Color.TRANSPARENT),
                            floatArrayOf(0f, 0.42f, 1f),
                            Shader.TileMode.CLAMP
                        )
                    }
                    canvas.drawRect(0f, 0f, w, h, sunPaint)

                    // Subtle diagonal crepuscular beam glow
                    val beamPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                        shader = LinearGradient(
                            w * 0.90f,
                            0f,
                            w * 0.25f,
                            h * 0.78f,
                            intArrayOf(0x1EFFF8D6, 0x0AFFF3C4, Color.TRANSPARENT),
                            floatArrayOf(0f, 0.52f, 1f),
                            Shader.TileMode.CLAMP
                        )
                    }
                    canvas.drawRect(0f, 0f, w, h, beamPaint)
                } else {
                    drawNightStars(canvas, w, h)
                    drawMiniatureMoon(canvas, w * 0.80f, h * 0.22f, min(w, h) * 0.085f, alphaScale = 0.92f)
                }
            }

            WeatherCode.PARTLY_CLOUDY -> {
                if (isDaylight) {
                    val sunRimPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                        shader = RadialGradient(
                            w * 0.78f,
                            h * 0.16f,
                            max(w, h) * 0.48f,
                            intArrayOf(0x40FFF4C2, 0x18FDE68A, Color.TRANSPARENT),
                            floatArrayOf(0f, 0.48f, 1f),
                            Shader.TileMode.CLAMP
                        )
                    }
                    canvas.drawRect(0f, 0f, w, h, sunRimPaint)
                } else {
                    drawNightStars(canvas, w, h, alphaScale = 0.55f)
                    drawMiniatureMoon(canvas, w * 0.78f, h * 0.20f, min(w, h) * 0.075f, alphaScale = 0.78f)
                }
                drawWidgetCloudCluster(canvas, w, h, isDaylight = isDaylight, dense = false)
            }

            WeatherCode.CLOUDY -> {
                drawWidgetCloudCluster(canvas, w, h, isDaylight = isDaylight, dense = true)
            }

            WeatherCode.RAIN, WeatherCode.SLEET, WeatherCode.HAIL,
            WeatherCode.THUNDERSTORM, WeatherCode.THUNDER,
            -> {
                drawWidgetCloudCluster(canvas, w, h, isDaylight = isDaylight, dense = true, storm = true)

                val tipColor = if (isDaylight) 0xA8F2F8FF.toInt() else 0x88B8E0FF.toInt()
                val midColor = if (isDaylight) 0x4CE2EEFA else 0x3C84C5F5
                val streakPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    style = Paint.Style.STROKE
                    strokeCap = Paint.Cap.ROUND
                }
                for (i in 0..13) {
                    val isNear = i % 2 == 0
                    val sx = w * (0.06f + i * 0.068f)
                    val sy = h * (0.08f + (i % 3) * 0.16f)
                    val len = (if (isNear) 17f else 11f) + (i % 3) * 4f
                    val ex = sx - len * 0.17f
                    val ey = sy + len
                    streakPaint.strokeWidth = if (isNear) 1.25f else 0.85f
                    streakPaint.shader = LinearGradient(
                        sx,
                        sy,
                        ex,
                        ey,
                        intArrayOf(Color.TRANSPARENT, midColor, tipColor),
                        floatArrayOf(0f, 0.55f, 1f),
                        Shader.TileMode.CLAMP
                    )
                    canvas.drawLine(sx, sy, ex, ey, streakPaint)
                }
                if (weatherCode == WeatherCode.THUNDERSTORM || weatherCode == WeatherCode.THUNDER) {
                    val pocketGlow = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                        shader = RadialGradient(
                            w * 0.58f,
                            h * 0.18f,
                            max(w, h) * 0.42f,
                            intArrayOf(0x68E0F2FE, 0x24FDE047, Color.TRANSPARENT),
                            floatArrayOf(0f, 0.45f, 1f),
                            Shader.TileMode.CLAMP
                        )
                    }
                    canvas.drawRect(0f, 0f, w, h, pocketGlow)
                }
            }

            WeatherCode.SNOW -> {
                drawWidgetCloudCluster(canvas, w, h, isDaylight = isDaylight, dense = true)
                val flakePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
                val flakes = listOf(
                    0.12f to 0.18f, 0.25f to 0.34f, 0.39f to 0.15f,
                    0.53f to 0.29f, 0.68f to 0.17f, 0.83f to 0.35f,
                    0.20f to 0.56f, 0.61f to 0.50f, 0.80f to 0.60f,
                    0.46f to 0.43f
                )
                val coreColor = if (isDaylight) 0xA8FFFFFF.toInt() else 0x8CE0F2FE.toInt()
                val haloColor = if (isDaylight) 0x38FFFFFF else 0x2CB8E0FF
                flakes.forEachIndexed { i, (fx, fy) ->
                    val cx = w * fx
                    val cy = h * fy
                    val r = if (i % 2 == 0) 2.2f else 1.4f
                    flakePaint.shader = RadialGradient(
                        cx,
                        cy,
                        r * 2.2f,
                        intArrayOf(coreColor, haloColor, Color.TRANSPARENT),
                        floatArrayOf(0f, 0.45f, 1f),
                        Shader.TileMode.CLAMP
                    )
                    canvas.drawCircle(cx, cy, r * 2.2f, flakePaint)
                }
            }

            WeatherCode.WIND -> {
                drawWidgetCloudCluster(canvas, w, h, isDaylight = isDaylight, dense = false)
                val arcColor = if (isDaylight) 0x52FFFFFF else 0x4493C5FD
                val breezePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    style = Paint.Style.STROKE
                    strokeWidth = 1.2f
                    strokeCap = Paint.Cap.ROUND
                    shader = LinearGradient(
                        w * 0.12f,
                        0f,
                        w * 0.86f,
                        0f,
                        intArrayOf(Color.TRANSPARENT, arcColor, Color.TRANSPARENT),
                        floatArrayOf(0f, 0.5f, 1f),
                        Shader.TileMode.CLAMP
                    )
                }
                val arcPath = Path()
                val rows = listOf(0.24f, 0.38f, 0.52f)
                rows.forEachIndexed { idx, fy ->
                    val y = h * fy
                    val startX = w * (0.14f + idx * 0.08f)
                    val endX = w * (0.76f + idx * 0.05f)
                    val midX = (startX + endX) * 0.5f
                    arcPath.reset()
                    arcPath.moveTo(startX, y)
                    arcPath.quadTo((startX + midX) * 0.5f, y - 5f, midX, y)
                    arcPath.quadTo((midX + endX) * 0.5f, y + 5f, endX, y)
                    canvas.drawPath(arcPath, breezePaint)
                }
            }

            else -> {
                val mistColor = if (isDaylight) 0x44F1F5F9 else 0x2694A3B8
                val mistPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    shader = LinearGradient(
                        0f,
                        h * 0.18f,
                        w,
                        h * 0.82f,
                        intArrayOf(Color.TRANSPARENT, mistColor, Color.TRANSPARENT),
                        null,
                        Shader.TileMode.CLAMP
                    )
                }
                canvas.drawRect(0f, 0f, w, h, mistPaint)
            }
        }
    }

    private fun drawMiniatureMoon(
        canvas: Canvas,
        cx: Float,
        cy: Float,
        radius: Float,
        alphaScale: Float,
    ) {
        val haloPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = RadialGradient(
                cx,
                cy,
                radius * 3.4f,
                intArrayOf(
                    ColorUtils.setAlphaComponent(0xFFBAE6FD.toInt(), (72 * alphaScale).roundToInt()),
                    ColorUtils.setAlphaComponent(0xFF93C5FD.toInt(), (26 * alphaScale).roundToInt()),
                    Color.TRANSPARENT
                ),
                floatArrayOf(0f, 0.45f, 1f),
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawCircle(cx, cy, radius * 3.4f, haloPaint)

        val discPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = RadialGradient(
                cx - radius * 0.25f,
                cy - radius * 0.25f,
                radius * 1.4f,
                intArrayOf(
                    ColorUtils.setAlphaComponent(0xFFFFFDF5.toInt(), (235 * alphaScale).roundToInt()),
                    ColorUtils.setAlphaComponent(0xFFE2ECF8.toInt(), (220 * alphaScale).roundToInt()),
                    ColorUtils.setAlphaComponent(0xFFB4C8DE.toInt(), (190 * alphaScale).roundToInt())
                ),
                floatArrayOf(0f, 0.62f, 1f),
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawCircle(cx, cy, radius, discPaint)
    }

    private fun drawWidgetCloudCluster(
        canvas: Canvas,
        w: Float,
        h: Float,
        isDaylight: Boolean,
        dense: Boolean,
        storm: Boolean = false,
    ) {
        val rim = when {
            storm && isDaylight -> 0x4EC8D6E6
            storm -> 0x2694A3B8
            isDaylight -> if (dense) 0x56EFF6FF else 0x64FFFFFF
            else -> if (dense) 0x28CBD5E1 else 0x34E2E8F0
        }
        val body = when {
            storm && isDaylight -> 0x3E8FA3BA
            storm -> 0x2E1E2D45
            isDaylight -> if (dense) 0x42CFE0F0 else 0x48E8F2FF
            else -> 0x2633496B
        }
        val lobes = listOf(
            Triple(0.18f, 0.14f, 0.34f) to body,
            Triple(0.42f, 0.08f, 0.44f) to rim,
            Triple(0.68f, 0.15f, 0.38f) to body,
            Triple(0.86f, 0.11f, 0.30f) to rim
        )
        for ((geom, col) in lobes) {
            val (fx, fy, fr) = geom
            val mid = ColorUtils.setAlphaComponent(col, (Color.alpha(col) * 0.40f).roundToInt())
            val puffPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                shader = RadialGradient(
                    w * fx,
                    h * fy,
                    max(w, h) * fr,
                    intArrayOf(col, mid, Color.TRANSPARENT),
                    floatArrayOf(0f, 0.52f, 1f),
                    Shader.TileMode.CLAMP
                )
            }
            canvas.drawRect(0f, 0f, w, h, puffPaint)
        }
    }

    private fun drawNightStars(
        canvas: Canvas,
        w: Float,
        h: Float,
        alphaScale: Float = 1.0f,
    ) {
        val whitePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.FILL
            color = ColorUtils.setAlphaComponent(0xFFF8FAFC.toInt(), (195 * alphaScale).roundToInt())
        }
        val icePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.FILL
            color = ColorUtils.setAlphaComponent(0xFFBAE6FD.toInt(), (140 * alphaScale).roundToInt())
        }
        val softPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.FILL
            color = ColorUtils.setAlphaComponent(0xFFCBD5E1.toInt(), (95 * alphaScale).roundToInt())
        }
        val stars = listOf(
            0.09f to 0.14f, 0.17f to 0.28f, 0.24f to 0.10f, 0.31f to 0.36f,
            0.39f to 0.18f, 0.47f to 0.24f, 0.54f to 0.09f, 0.61f to 0.31f,
            0.68f to 0.15f, 0.74f to 0.38f, 0.85f to 0.11f, 0.90f to 0.29f,
            0.93f to 0.18f, 0.13f to 0.48f, 0.44f to 0.46f, 0.77f to 0.52f,
            0.58f to 0.56f, 0.29f to 0.58f
        )
        stars.forEachIndexed { idx, (fx, fy) ->
            val r = when {
                idx % 5 == 0 -> 1.15f
                idx % 3 == 0 -> 0.85f
                else -> 0.55f
            }
            val p = when {
                idx % 5 == 0 -> whitePaint
                idx % 3 == 0 -> icePaint
                else -> softPaint
            }
            canvas.drawCircle(w * fx, h * fy, r, p)
        }
    }

    fun renderWeatherIconBitmap(
        provider: ResourceProvider,
        code: WeatherCode?,
        isDaylight: Boolean,
        sizePx: Int = 96,
    ): Bitmap? {
        if (code == null) return null
        return ResourceHelper.getWeatherIcon(provider, code, isDaylight)
            .toBitmap(sizePx, sizePx)
    }

    /**
     * High-DPI narrow strip bitmap purely for hourly Bezier temperature curves.
     */
    fun renderCurveStripBitmap(
        values: List<Float>,
        @ColorInt lineColor: Int = SLATE_50,
        widthPx: Int = 520,
        heightPx: Int = 78,
        highlightIndex: Int = 0,
    ): Bitmap {
        val bitmap = createBitmap(widthPx, heightPx, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        if (values.size < 2) return bitmap

        val padX = widthPx * 0.08f
        val padY = heightPx * 0.22f
        val area = RectF(padX, padY, widthPx - padX, heightPx - padY)
        val minV = values.minOrNull() ?: return bitmap
        val maxV = values.maxOrNull() ?: return bitmap
        val span = (maxV - minV).coerceAtLeast(1.5f)
        val stepX = area.width() / (values.size - 1).coerceAtLeast(1)

        val points = values.mapIndexed { idx, v ->
            val x = area.left + idx * stepX
            val normalized = (v - minV) / span
            val y = area.bottom - normalized * area.height()
            x to y
        }

        val linePath = Path()
        val fillPath = Path()
        linePath.moveTo(points.first().first, points.first().second)
        fillPath.moveTo(points.first().first, heightPx.toFloat())
        fillPath.lineTo(points.first().first, points.first().second)

        for (i in 0 until points.lastIndex) {
            val (x0, y0) = points[i]
            val (x1, y1) = points[i + 1]
            val cx = (x0 + x1) * 0.5f
            linePath.cubicTo(cx, y0, cx, y1, x1, y1)
            fillPath.cubicTo(cx, y0, cx, y1, x1, y1)
        }
        fillPath.lineTo(points.last().first, heightPx.toFloat())
        fillPath.close()

        val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.FILL
            shader = LinearGradient(
                0f,
                area.top,
                0f,
                heightPx.toFloat(),
                intArrayOf(
                    ColorUtils.setAlphaComponent(lineColor, 58),
                    ColorUtils.setAlphaComponent(lineColor, 4)
                ),
                null,
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawPath(fillPath, fillPaint)

        val mainStrokeWidth = max(3.6f, heightPx * 0.055f)
        val strokeHaloPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = mainStrokeWidth + 3.2f
            strokeCap = Paint.Cap.ROUND
            strokeJoin = Paint.Join.ROUND
            color = 0x520A192F
        }
        canvas.drawPath(linePath, strokeHaloPaint)

        val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = mainStrokeWidth
            strokeCap = Paint.Cap.ROUND
            strokeJoin = Paint.Join.ROUND
            color = lineColor
        }
        canvas.drawPath(linePath, strokePaint)

        val dotShadowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.FILL
            color = 0x520A192F
        }
        val dotPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.FILL
            color = 0xFFFFFFFF.toInt()
        }
        val haloPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.FILL
            color = ColorUtils.setAlphaComponent(lineColor, 110)
        }
        points.forEachIndexed { idx, (px, py) ->
            if (idx == highlightIndex) {
                canvas.drawCircle(px, py, heightPx * 0.125f, dotShadowPaint)
                canvas.drawCircle(px, py, heightPx * 0.11f, haloPaint)
                canvas.drawCircle(px, py, heightPx * 0.068f, dotPaint)
            } else {
                canvas.drawCircle(px, py, heightPx * 0.065f, dotShadowPaint)
                canvas.drawCircle(px, py, heightPx * 0.042f, dotPaint)
            }
        }
        return bitmap
    }

    /**
     * Recessed dark slate groove (`0x5C0B1629` + subtle `0x24FFFFFF` rim) so colorful
     * thermal/chromatic bars stay legible over both bright blue daytime skies and dark slate cards.
     */
    private fun drawRecessedSlateGroove(
        canvas: Canvas,
        grooveRect: RectF,
        cornerRadius: Float,
        borderStrokePx: Float = 1.3f,
    ) {
        val grooveFillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.FILL
            color = 0x5C0B1629
        }
        canvas.drawRoundRect(grooveRect, cornerRadius, cornerRadius, grooveFillPaint)

        val grooveBorderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = borderStrokePx
            color = 0x24FFFFFF
        }
        canvas.drawRoundRect(grooveRect, cornerRadius, cornerRadius, grooveBorderPaint)
    }

    /**
     * High-DPI narrow chromatic bar with thumb indicator for UV / AQI / 2x2 Sky Thermal widgets.
     */
    fun renderChromaticBarBitmap(
        fraction: Float,
        colors: IntArray,
        widthPx: Int = 540,
        heightPx: Int = 34,
    ): Bitmap {
        val bitmap = createBitmap(widthPx, heightPx, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        val padX = heightPx * 0.55f
        val barH = heightPx * 0.36f
        val top = (heightPx - barH) * 0.5f
        val rect = RectF(padX, top, widthPx - padX, top + barH)
        val radius = barH * 0.5f

        val groovePad = (heightPx * 0.08f).coerceIn(2.0f, 3.0f)
        val grooveRect = RectF(
            rect.left - groovePad,
            rect.top - groovePad,
            rect.right + groovePad,
            rect.bottom + groovePad
        )
        drawRecessedSlateGroove(
            canvas = canvas,
            grooveRect = grooveRect,
            cornerRadius = grooveRect.height() * 0.5f,
            borderStrokePx = 1.4f
        )

        val trackPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.FILL
            shader = LinearGradient(rect.left, 0f, rect.right, 0f, colors, null, Shader.TileMode.CLAMP)
        }
        canvas.drawRoundRect(rect, radius, radius, trackPaint)

        val clamped = fraction.coerceIn(0.03f, 0.97f)
        val thumbX = rect.left + clamped * rect.width()
        val thumbY = rect.centerY()
        val thumbRadius = heightPx * 0.30f

        val haloPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.FILL
            color = 0x7A0B1629
        }
        val thumbPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.FILL
            color = SLATE_50
        }
        canvas.drawCircle(thumbX, thumbY, thumbRadius + 2.5f, haloPaint)
        canvas.drawCircle(thumbX, thumbY, thumbRadius, thumbPaint)
        return bitmap
    }

    /**
     * High-DPI relative temperature range bar for daily rows in Extra Large / Clock widgets,
     * colored with the fixed year-round WMO/ECMWF/IPMA [OriginThermalPalette] inside a recessed dark groove.
     */
    fun renderThermalBarBitmap(
        lowTemp: Float,
        highTemp: Float,
        globalMin: Float,
        globalMax: Float,
        lowTempC: Double = lowTemp.toDouble(),
        highTempC: Double = highTemp.toDouble(),
        widthPx: Int = 220,
        heightPx: Int = 20,
    ): Bitmap {
        val bitmap = createBitmap(widthPx, heightPx, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        val grooveH = heightPx * 0.56f
        val grooveTop = (heightPx - grooveH) * 0.5f
        val grooveRect = RectF(2f, grooveTop, widthPx - 2f, grooveTop + grooveH)
        drawRecessedSlateGroove(
            canvas = canvas,
            grooveRect = grooveRect,
            cornerRadius = grooveH * 0.5f,
            borderStrokePx = 1.2f
        )

        val inset = 1.4f
        val barRect = RectF(
            grooveRect.left + inset,
            grooveRect.top + inset,
            grooveRect.right - inset,
            grooveRect.bottom - inset
        )
        val radius = barRect.height() * 0.5f

        val lo = min(lowTemp, highTemp)
        val hi = max(lowTemp, highTemp)
        val span = (globalMax - globalMin).coerceAtLeast(1f)
        val startFrac = ((lo - globalMin) / span).coerceIn(0f, 0.9f)
        val endFrac = ((hi - globalMin) / span).coerceIn(startFrac + 0.08f, 1f)
        val fillRect = RectF(
            barRect.left + startFrac * barRect.width(),
            barRect.top,
            barRect.left + endFrac * barRect.width(),
            barRect.bottom
        )
        val gradientColors = OriginThermalPalette.temperatureRangeArgb(
            minC = minOf(lowTempC, highTempC),
            maxC = maxOf(lowTempC, highTempC)
        )
        val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.FILL
            shader = LinearGradient(fillRect.left, 0f, fillRect.right, 0f, gradientColors, null, Shader.TileMode.CLAMP)
        }
        canvas.drawRoundRect(fillRect, radius, radius, fillPaint)
        return bitmap
    }

    fun formatTemp(
        context: Context,
        temp: Temperature?,
        unit: TemperatureUnit,
    ): String {
        return temp?.formatMeasure(
            context,
            unit,
            valueWidth = UnitWidth.NARROW,
            unitWidth = UnitWidth.NARROW
        ) ?: context.getString(R.string.null_data_text)
    }

    fun formatHighLow(
        context: Context,
        location: Location?,
        unit: TemperatureUnit,
    ): String {
        val today = location?.weather?.today ?: return ""
        val hi = today.day?.temperature?.temperature?.formatMeasure(
            context,
            unit,
            valueWidth = UnitWidth.NARROW,
            unitWidth = UnitWidth.NARROW
        )
        val lo = today.night?.temperature?.temperature?.formatMeasure(
            context,
            unit,
            valueWidth = UnitWidth.NARROW,
            unitWidth = UnitWidth.NARROW
        )
        return if (hi != null && lo != null) {
            context.getString(R.string.origin_widget_high_low_format, hi, lo)
        } else {
            ""
        }
    }

    /**
     * vivo OriginOS 4x2 Sky Curve strip: horizontal dashed baseline + white smooth temperature
     * curve + glowing white/gold ringed dot + vertical dashed drop stem toward first hour icon.
     */
    fun renderOriginSkyCurveBitmap(
        values: List<Float>,
        widthPx: Int = 620,
        heightPx: Int = 110,
        highlightIndex: Int = 0,
    ): Bitmap {
        val bitmap = createBitmap(widthPx, heightPx, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        if (values.size < 2) return bitmap

        val cols = values.size
        val colW = widthPx.toFloat() / cols.toFloat()
        val areaTop = heightPx * 0.24f
        val areaBottom = heightPx * 0.68f
        val minV = values.minOrNull() ?: return bitmap
        val maxV = values.maxOrNull() ?: return bitmap
        val span = (maxV - minV).coerceAtLeast(2.0f)

        val points = values.mapIndexed { idx, v ->
            val x = colW * (idx + 0.5f)
            val norm = ((v - minV) / span).coerceIn(0f, 1f)
            val y = areaBottom - norm * (areaBottom - areaTop)
            x to y
        }

        val activePt = points[highlightIndex.coerceIn(0, points.lastIndex)]

        // Horizontal dashed baseline passing through active node height
        val dashPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 2.0f
            color = 0x5CF8FAFC
            pathEffect = DashPathEffect(floatArrayOf(8f, 7f), 0f)
        }
        val basePath = Path().apply {
            moveTo(0f, activePt.second)
            lineTo(widthPx.toFloat(), activePt.second)
        }
        canvas.drawPath(basePath, dashPaint)

        // Vertical dashed stem from active node down to icon row
        val stemPath = Path().apply {
            moveTo(activePt.first, activePt.second + 14f)
            lineTo(activePt.first, heightPx.toFloat() - 2f)
        }
        canvas.drawPath(stemPath, dashPaint)

        // Smooth edge-to-edge cubic curve
        val linePath = Path().apply {
            moveTo(0f, points.first().second)
            lineTo(points.first().first, points.first().second)
            for (i in 0 until points.lastIndex) {
                val (x0, y0) = points[i]
                val (x1, y1) = points[i + 1]
                val cx = (x0 + x1) * 0.5f
                cubicTo(cx, y0, cx, y1, x1, y1)
            }
            lineTo(widthPx.toFloat(), points.last().second)
        }

        val strokeHaloPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 7.4f
            strokeCap = Paint.Cap.ROUND
            strokeJoin = Paint.Join.ROUND
            color = 0x520A192F
        }
        canvas.drawPath(linePath, strokeHaloPaint)

        val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 4.2f
            strokeCap = Paint.Cap.ROUND
            strokeJoin = Paint.Join.ROUND
            color = 0xFFFFFFFF.toInt()
        }
        canvas.drawPath(linePath, strokePaint)

        // Subtle dark halo + glowing white outer ring + gold center dot on active slot
        val activeShadowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.FILL
            color = 0x520A192F
        }
        val ringBgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.FILL
            color = 0xFFFFFFFF.toInt()
        }
        val ringGoldPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.FILL
            color = 0xFFF59E0B.toInt()
        }
        val innerDotPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.FILL
            color = 0xFFFFFFFF.toInt()
        }
        canvas.drawCircle(activePt.first, activePt.second, 14.5f, activeShadowPaint)
        canvas.drawCircle(activePt.first, activePt.second, 12.5f, ringBgPaint)
        canvas.drawCircle(activePt.first, activePt.second, 9.5f, ringGoldPaint)
        canvas.drawCircle(activePt.first, activePt.second, 4.2f, innerDotPaint)
        return bitmap
    }

    /**
     * vivo OriginOS 2x2 Sky Thermal bar anchored to the fixed WMO/ECMWF/IPMA [OriginThermalPalette].
     */
    fun renderOriginThermalDotBarBitmap(
        fraction: Float,
        minC: Double = 8.0,
        maxC: Double = 24.0,
        widthPx: Int = 380,
        heightPx: Int = 26,
    ): Bitmap {
        return renderChromaticBarBitmap(
            fraction = fraction,
            colors = OriginThermalPalette.temperatureRangeArgb(
                minC = minOf(minC, maxC),
                maxC = maxOf(minC, maxC)
            ),
            widthPx = widthPx,
            heightPx = heightPx
        )
    }

    /**
     * vivo OriginOS 2x1 PM2.5 bell-curve sparkline over faint horizontal dotted axis.
     */
    fun renderPm25BellCurveBitmap(
        peakFraction: Float,
        widthPx: Int = 180,
        heightPx: Int = 64,
    ): Bitmap {
        val bitmap = createBitmap(widthPx, heightPx, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        val baseY = heightPx * 0.78f
        val peakHeight = heightPx * 0.56f
        val padX = 12f
        val spanW = widthPx - padX * 2f

        val dashPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 2.0f
            color = 0x45CBD5E1
            pathEffect = DashPathEffect(floatArrayOf(5f, 5f), 0f)
        }
        val basePath = Path().apply {
            moveTo(padX, baseY)
            lineTo(widthPx - padX, baseY)
        }
        canvas.drawPath(basePath, dashPaint)

        val clampedPeak = peakFraction.coerceIn(0.28f, 0.72f)
        val steps = 36
        val curvePath = Path()
        val fillPath = Path()
        for (i in 0..steps) {
            val t = i.toFloat() / steps
            val x = padX + spanW * t
            val dist = (t - clampedPeak) / 0.16f
            val gauss = exp((-dist * dist).toDouble()).toFloat()
            val y = baseY - peakHeight * gauss
            if (i == 0) {
                curvePath.moveTo(x, y)
                fillPath.moveTo(x, baseY)
                fillPath.lineTo(x, y)
            } else {
                curvePath.lineTo(x, y)
                fillPath.lineTo(x, y)
            }
        }
        fillPath.lineTo(widthPx - padX, baseY)
        fillPath.close()

        val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.FILL
            shader = LinearGradient(
                0f,
                baseY - peakHeight,
                0f,
                baseY,
                intArrayOf(0x3DF8FAFC, 0x05F8FAFC),
                null,
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawPath(fillPath, fillPaint)

        val linePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 3.0f
            strokeCap = Paint.Cap.ROUND
            color = 0xDDF8FAFC.toInt()
        }
        canvas.drawPath(curvePath, linePaint)

        val peakX = padX + spanW * clampedPeak
        val peakY = baseY - peakHeight
        val dotPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.FILL
            color = SLATE_50
        }
        canvas.drawCircle(peakX, peakY, 4.5f, dotPaint)
        return bitmap
    }

    /**
     * Compact 2x1 UV capsule gauge matching vivo OriginOS screenshot (grey pill + active green/amber fill).
     */
    fun renderCompactUvPillBitmap(
        fraction: Float,
        @ColorInt activeColor: Int,
        widthPx: Int = 132,
        heightPx: Int = 16,
    ): Bitmap {
        val bitmap = createBitmap(widthPx, heightPx, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        val barH = heightPx * 0.62f
        val top = (heightPx - barH) * 0.5f
        val track = RectF(2f, top, widthPx - 2f, top + barH)
        val r = barH * 0.5f

        val trackPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.FILL
            color = 0x38CBD5E1
        }
        canvas.drawRoundRect(track, r, r, trackPaint)

        val fillFrac = fraction.coerceIn(0.18f, 1.0f)
        val fillRect = RectF(track.left, track.top, track.left + track.width() * fillFrac, track.bottom)
        val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.FILL
            color = activeColor
        }
        canvas.drawRoundRect(fillRect, r, r, fillPaint)
        return bitmap
    }

    fun preRenderHourlySlotIcons(
        provider: ResourceProvider,
        location: Location?,
        count: Int,
        sizePx: Int = 72,
    ): List<Bitmap?> {
        val hours: List<Hourly> = location?.weather?.nextHourlyForecast.orEmpty()
        return List(count) { i ->
            val hour = hours.getOrNull(i) ?: return@List null
            renderWeatherIconBitmap(provider, hour.weatherCode, hour.isDaylight, sizePx)
        }
    }

    fun bindHourlySlots(
        views: RemoteViews,
        context: Context,
        provider: ResourceProvider,
        location: Location?,
        unit: TemperatureUnit,
        timeIds: IntArray,
        iconIds: IntArray,
        tempIds: IntArray,
        firstSlotNow: Boolean = false,
        preRenderedIcons: List<Bitmap?>? = null,
    ) {
        val hours: List<Hourly> = location?.weather?.nextHourlyForecast.orEmpty()
        val nullText = context.getString(R.string.null_data_text)
        val nowLabel = context.getString(R.string.origin_hourly_now)
        for (i in timeIds.indices) {
            val hour = hours.getOrNull(i)
            if (hour != null && location != null) {
                val timeLabel = if (i == 0 && firstSlotNow) nowLabel else hour.date.getHour(location, context)
                views.setTextViewText(timeIds[i], timeLabel)
                tempIds.getOrNull(i)?.let { tId ->
                    views.setTextViewText(tId, formatTemp(context, hour.temperature?.temperature, unit))
                }
                iconIds.getOrNull(i)?.let { iconId ->
                    val iconBmp = if (preRenderedIcons != null) {
                        preRenderedIcons.getOrNull(i)
                    } else {
                        renderWeatherIconBitmap(provider, hour.weatherCode, hour.isDaylight, 72)
                    }
                    iconBmp?.let { views.setImageViewBitmap(iconId, it) }
                }
            } else {
                views.setTextViewText(timeIds[i], "--")
                tempIds.getOrNull(i)?.let { tId -> views.setTextViewText(tId, nullText) }
            }
        }
    }
}
