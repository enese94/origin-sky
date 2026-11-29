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
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.RadialGradient
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.net.Uri
import androidx.compose.ui.graphics.toArgb
import androidx.core.content.FileProvider
import androidx.core.graphics.createBitmap
import breezyweather.domain.location.model.Location
import org.breezyweather.R
import org.breezyweather.common.extensions.formatMeasure
import org.breezyweather.common.extensions.formatPercent
import org.breezyweather.common.extensions.formatValue
import org.breezyweather.common.extensions.getFormattedFullDayAndMonth
import org.breezyweather.common.extensions.getWeek
import org.breezyweather.common.extensions.toBitmap
import org.breezyweather.domain.location.model.getPlace
import org.breezyweather.domain.location.model.isDaylight
import org.breezyweather.domain.settings.SettingsManager
import org.breezyweather.domain.weather.model.getColor
import org.breezyweather.domain.weather.model.getIndex
import org.breezyweather.domain.weather.model.getName
import org.breezyweather.domain.weather.model.validAirQuality
import org.breezyweather.ui.theme.originos.OriginColorTokens
import org.breezyweather.ui.theme.resource.ResourceHelper
import org.breezyweather.ui.theme.resource.providers.ResourceProvider
import org.breezyweather.unit.formatting.UnitWidth
import java.io.File
import java.io.FileOutputStream
import java.util.Date
import kotlin.math.roundToInt

enum class OriginShareCardStyle {
    ATMOSPHERIC,
    CRYSTAL_GLASS,
    MIDNIGHT,
}

object ShareCardBitmapRenderer {

    private const val CARD_WIDTH = 1080
    private const val CARD_HEIGHT = 1440

    fun render(
        context: Context,
        location: Location,
        resourceProvider: ResourceProvider,
        style: OriginShareCardStyle,
    ): Bitmap {
        val bitmap = createBitmap(CARD_WIDTH, CARD_HEIGHT)
        val canvas = Canvas(bitmap)
        val weather = location.weather
        val settings = SettingsManager.getInstance(context)
        val tempUnit = settings.getTemperatureUnit(context)

        val scheme = OriginColorTokens.fromWeather(
            weatherCode = weather?.current?.weatherCode,
            isDaylight = location.isDaylight,
            isDarkMode = style == OriginShareCardStyle.MIDNIGHT
        )

        val (topColor, midColor, bottomColor) = when (style) {
            OriginShareCardStyle.ATMOSPHERIC -> Triple(
                scheme.skyTop.toArgb(),
                scheme.skyMid.toArgb(),
                scheme.skyBottom.toArgb()
            )
            OriginShareCardStyle.CRYSTAL_GLASS -> Triple(
                Color.rgb(20, 62, 118),
                Color.rgb(42, 108, 178),
                Color.rgb(88, 158, 224)
            )
            OriginShareCardStyle.MIDNIGHT -> Triple(
                Color.rgb(12, 18, 38),
                Color.rgb(24, 36, 70),
                Color.rgb(42, 62, 105)
            )
        }

        // 1. Full-bleed atmospheric gradient
        val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                0f,
                0f,
                0f,
                CARD_HEIGHT.toFloat(),
                intArrayOf(topColor, midColor, bottomColor),
                floatArrayOf(0f, 0.55f, 1f),
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawRect(0f, 0f, CARD_WIDTH.toFloat(), CARD_HEIGHT.toFloat(), bgPaint)

        // 2. Solar / Lunar atmospheric bloom
        val glowColor = if (location.isDaylight && style != OriginShareCardStyle.MIDNIGHT) {
            Color.argb(120, 253, 230, 138)
        } else {
            Color.argb(95, 125, 211, 252)
        }
        val glowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = RadialGradient(
                CARD_WIDTH * 0.80f,
                CARD_HEIGHT * 0.16f,
                460f,
                intArrayOf(glowColor, Color.TRANSPARENT),
                floatArrayOf(0f, 1f),
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawCircle(CARD_WIDTH * 0.80f, CARD_HEIGHT * 0.16f, 460f, glowPaint)

        // 3. Top Header: City + Date
        val cityPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(248, 250, 252)
            textSize = 62f
            typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL)
        }
        val datePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(210, 241, 245, 249)
            textSize = 30f
            typeface = Typeface.create("sans-serif", Typeface.NORMAL)
        }
        val place = location.getPlace(context)
        val dateText = Date().getFormattedFullDayAndMonth(location, context)
        canvas.drawText(place, 76f, 148f, cityPaint)
        canvas.drawText(dateText, 76f, 198f, datePaint)

        // 4. Current weather icon
        weather?.current?.weatherCode?.let { code ->
            val iconBmp = ResourceHelper.getWeatherIcon(resourceProvider, code, location.isDaylight)
                .toBitmap(148, 148)
            canvas.drawBitmap(iconBmp, CARD_WIDTH - 224f, 92f, null)
        }

        // 5. Hero Temperature ("tnum" tabular numerals) + Condition + High/Low
        val heroPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(248, 250, 252)
            textSize = 236f
            typeface = Typeface.create("sans-serif-thin", Typeface.NORMAL)
            fontFeatureSettings = "tnum"
        }
        val tempStr = weather?.current?.temperature?.temperature?.let {
            "${it.formatValue(context, tempUnit, UnitWidth.NARROW)}°"
        } ?: "--°"
        canvas.drawText(tempStr, 72f, 470f, heroPaint)

        val condPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(248, 250, 252)
            textSize = 44f
            typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL)
        }
        val condition = weather?.current?.weatherText ?: ""
        canvas.drawText(condition, 76f, 540f, condPaint)

        val high = weather?.today?.day?.temperature?.temperature?.formatMeasure(
            context,
            tempUnit,
            UnitWidth.NARROW,
            UnitWidth.NARROW
        )
        val low = weather?.today?.night?.temperature?.temperature?.formatMeasure(
            context,
            tempUnit,
            UnitWidth.NARROW,
            UnitWidth.NARROW
        )
        if (high != null && low != null) {
            val rangePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.argb(225, 241, 245, 249)
                textSize = 34f
                fontFeatureSettings = "tnum"
            }
            canvas.drawText(
                context.getString(R.string.origin_high_low_format, high, low),
                76f,
                596f,
                rangePaint
            )
        }

        // 6. AQI Pill if available
        weather?.validAirQuality?.let { aqi ->
            val score = aqi.getIndex()
            val name = aqi.getName(context)
            if (score != null && !name.isNullOrBlank()) {
                val pillRect = RectF(76f, 636f, 480f, 704f)
                val pillFill = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = Color.argb(72, 15, 23, 42)
                }
                val pillBorder = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    this.style = Paint.Style.STROKE
                    strokeWidth = 2f
                    color = Color.argb(95, 255, 255, 255)
                }
                canvas.drawRoundRect(pillRect, 34f, 34f, pillFill)
                canvas.drawRoundRect(pillRect, 34f, 34f, pillBorder)

                val dotPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = aqi.getColor(context)
                }
                canvas.drawCircle(114f, 670f, 10f, dotPaint)

                val aqiTextPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = Color.rgb(248, 250, 252)
                    textSize = 28f
                    fontFeatureSettings = "tnum"
                    typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL)
                }
                canvas.drawText(
                    "${context.getString(R.string.air_quality)} $score • $name",
                    138f,
                    680f,
                    aqiTextPaint
                )
            }
        }

        // 7. Frosted Glass Summary Panel (Metrics + 4-day mini forecast)
        val panelRect = RectF(64f, 760f, CARD_WIDTH - 64f, 1300f)
        val panelFill = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = if (style == OriginShareCardStyle.CRYSTAL_GLASS) {
                Color.argb(92, 255, 255, 255)
            } else {
                Color.argb(88, 12, 24, 48)
            }
        }
        val panelBorder = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            this.style = Paint.Style.STROKE
            strokeWidth = 2f
            shader = LinearGradient(
                0f,
                panelRect.top,
                0f,
                panelRect.bottom,
                Color.argb(115, 255, 255, 255),
                Color.argb(25, 255, 255, 255),
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawRoundRect(panelRect, 48f, 48f, panelFill)
        canvas.drawRoundRect(panelRect, 48f, 48f, panelBorder)

        val panelTextPrimary = if (style == OriginShareCardStyle.CRYSTAL_GLASS) {
            Color.rgb(15, 23, 42)
        } else {
            Color.rgb(248, 250, 252)
        }
        val panelTextSecondary = if (style == OriginShareCardStyle.CRYSTAL_GLASS) {
            Color.rgb(51, 65, 85)
        } else {
            Color.argb(200, 226, 232, 240)
        }

        val labelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = panelTextSecondary
            textSize = 26f
        }
        val valPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = panelTextPrimary
            textSize = 40f
            fontFeatureSettings = "tnum"
            typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL)
        }

        // Row of 3 key metrics inside panel
        val windVal = weather?.current?.wind?.speed?.formatMeasure(context, UnitWidth.NARROW, UnitWidth.SHORT) ?: "--"
        val humidityVal = weather?.current?.relativeHumidity?.formatPercent(context, UnitWidth.NARROW) ?: "--"
        val uvVal = weather?.current?.uV?.index?.roundToInt()?.toString() ?: "--"

        val colWidth = (panelRect.width() - 96f) / 3f
        val metrics = listOf(
            context.getString(R.string.wind) to windVal,
            context.getString(R.string.humidity) to humidityVal,
            context.getString(R.string.uv_index) to uvVal
        )
        metrics.forEachIndexed { idx, (label, value) ->
            val x = panelRect.left + 48f + idx * colWidth
            canvas.drawText(label.uppercase(), x, panelRect.top + 84f, labelPaint)
            canvas.drawText(value, x, panelRect.top + 138f, valPaint)
        }

        // Divider
        val divPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(55, 255, 255, 255)
            strokeWidth = 1.5f
        }
        canvas.drawLine(
            panelRect.left + 44f,
            panelRect.top + 184f,
            panelRect.right - 44f,
            panelRect.top + 184f,
            divPaint
        )

        // 4-day mini forecast strip inside panel
        val days = weather?.dailyForecastStartingToday?.take(4).orEmpty()
        val dayColW = (panelRect.width() - 88f) / 4f
        val dayLabelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = panelTextSecondary
            textSize = 28f
            textAlign = Paint.Align.CENTER
        }
        val dayTempPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = panelTextPrimary
            textSize = 30f
            textAlign = Paint.Align.CENTER
            fontFeatureSettings = "tnum"
            typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL)
        }
        days.forEachIndexed { idx, daily ->
            val cx = panelRect.left + 44f + dayColW * (idx + 0.5f)
            val label = if (idx == 0) {
                context.getString(R.string.daily_today)
            } else {
                daily.date.getWeek(location, context, full = false)
            }
            canvas.drawText(label, cx, panelRect.top + 250f, dayLabelPaint)

            (daily.day?.weatherCode ?: daily.night?.weatherCode)?.let { code ->
                val bmp = ResourceHelper.getWeatherIcon(resourceProvider, code, true).toBitmap(72, 72)
                canvas.drawBitmap(bmp, cx - 36f, panelRect.top + 286f, null)
            }

            val dHigh = daily.day?.temperature?.temperature?.formatValue(context, tempUnit, UnitWidth.NARROW) ?: "--"
            val dLow = daily.night?.temperature?.temperature?.formatValue(context, tempUnit, UnitWidth.NARROW) ?: "--"
            canvas.drawText("${dHigh}° / ${dLow}°", cx, panelRect.top + 414f, dayTempPaint)
        }

        // 8. Footer signature
        val footerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(180, 241, 245, 249)
            textSize = 26f
            textAlign = Paint.Align.CENTER
        }
        canvas.drawText(
            context.getString(R.string.app_name),
            CARD_WIDTH * 0.5f,
            CARD_HEIGHT - 64f,
            footerPaint
        )

        return bitmap
    }

    fun writeToShareUri(context: Context, bitmap: Bitmap): Uri? {
        return try {
            val shareDir = File(context.cacheDir, "share").apply { mkdirs() }
            val outFile = File(shareDir, "origin_weather_card.png")
            FileOutputStream(outFile).use { fos ->
                bitmap.compress(Bitmap.CompressFormat.PNG, 95, fos)
            }
            FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", outFile)
        } catch (_: Throwable) {
            null
        }
    }
}
