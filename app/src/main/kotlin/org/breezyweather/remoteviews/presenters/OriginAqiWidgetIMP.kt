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

package org.breezyweather.remoteviews.presenters

import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import android.view.View
import android.widget.RemoteViews
import breezyweather.domain.location.model.Location
import org.breezyweather.R
import org.breezyweather.background.receiver.widget.WidgetOriginAqiProvider
import org.breezyweather.common.extensions.currentLocale
import org.breezyweather.common.extensions.isDarkMode
import org.breezyweather.domain.location.model.getPlace
import org.breezyweather.domain.location.model.isDaylight
import org.breezyweather.domain.settings.SettingsManager
import org.breezyweather.domain.weather.model.getColor
import org.breezyweather.domain.weather.model.getIndex
import org.breezyweather.domain.weather.model.getName
import org.breezyweather.remoteviews.Widgets
import org.breezyweather.remoteviews.originos.OriginWidgetCanvasRenderer
import org.breezyweather.ui.theme.originos.OriginColorTokens
import kotlin.math.roundToInt

/**
 * Dedicated vivo OriginOS 7 Air Quality & PM2.5 widget (`2x1` / `2x2`) using razor-sharp
 * native launcher text over dynamic sky backdrop + high-DPI chromatic AQI gauge.
 */
class OriginAqiWidgetIMP : AbstractRemoteViewsPresenter() {

    companion object {

        private val AQI_GRADIENT = intArrayOf(
            0xFF22C55E.toInt(),
            0xFFEAB308.toInt(),
            0xFFF97316.toInt(),
            0xFFEF4444.toInt(),
            0xFF9333EA.toInt()
        )

        fun isEnabled(context: Context): Boolean {
            return AppWidgetManager.getInstance(context).getAppWidgetIds(
                ComponentName(context, WidgetOriginAqiProvider::class.java)
            ).isNotEmpty()
        }

        fun updateWidgetView(context: Context, location: Location?) {
            val appWidgetManager = AppWidgetManager.getInstance(context)
            val widgetIds = appWidgetManager.getAppWidgetIds(
                ComponentName(context, WidgetOriginAqiProvider::class.java)
            )
            if (widgetIds.isEmpty()) return

            val isDark = context.isDarkMode
            val weather = location?.weather
            val current = weather?.current
            val aqi = current?.airQuality
            val isDaylight = location?.isDaylight ?: true
            val scheme = OriginColorTokens.fromWeather(current?.weatherCode, isDaylight, isDark)
            val indexVal = aqi?.getIndex()
            val pm25Int = aqi?.pM25?.inMicrogramsPerCubicMeter?.roundToInt()
            val nullText = context.getString(R.string.null_data_text)
            val valueStr = indexVal?.toString() ?: nullText
            val compactValueStr = pm25Int?.toString() ?: indexVal?.toString() ?: nullText
            val levelStr = aqi?.getName(context) ?: nullText
            val cityName = location?.getPlace(context) ?: context.getString(R.string.app_name)
            val peakVal = weather?.nextHourlyForecast?.take(12).orEmpty()
                .mapNotNull {
                    it.airQuality?.pM25?.inMicrogramsPerCubicMeter?.roundToInt() ?: it.airQuality?.getIndex()
                }
                .maxOrNull()
                ?: pm25Int
                ?: indexVal
            val peakText = "${context.getString(R.string.origin_widget_peak)}  ${peakVal?.toString() ?: nullText}"
            val fraction = ((indexVal ?: 0) / 300f).coerceIn(0f, 1f)
            val aqiColor = aqi?.takeIf { it.getIndex() != null }
                ?.getColor(context)
                ?.takeIf { (it ushr 24) >= 0x80 }
                ?: 0xFF22C55E.toInt()
            val pm25 = pm25Int?.let { "PM2.5 $it" }
            val pm10 = aqi?.pM10?.inMicrogramsPerCubicMeter?.roundToInt()?.let { "PM10 $it" }
            val o3 = aqi?.o3?.inMicrogramsPerCubicMeter?.roundToInt()?.let { "O₃ $it" }
            val chipLine = listOfNotNull(pm25, pm10, o3).joinToString("  ·  ").ifEmpty { nullText }
            val glassStyle = SettingsManager.getInstance(context).originGlassStyle

            val bellCurveBitmap by lazy(LazyThreadSafetyMode.NONE) {
                OriginWidgetCanvasRenderer.renderPm25BellCurveBitmap(
                    peakFraction = (0.40f + fraction * 0.25f)
                )
            }
            val aqiBarBitmap by lazy(LazyThreadSafetyMode.NONE) {
                OriginWidgetCanvasRenderer.renderChromaticBarBitmap(
                    fraction = fraction,
                    colors = AQI_GRADIENT
                )
            }

            widgetIds.forEach { widgetId ->
                val views = OriginWidgetCanvasRenderer.initializeOriginRemoteViews(
                    appWidgetManager = appWidgetManager,
                    widgetId = widgetId,
                    defaultWidthDp = 156f,
                    defaultHeightDp = 118f
                ) { dpW, dpH, sizeCount ->
                    val isCompact = dpH < 130f
                    val backdrop = if (isCompact) {
                        OriginWidgetCanvasRenderer.renderDarkTelemetryBackdrop(
                            dpWidth = dpW,
                            dpHeight = dpH,
                            sizeCount = sizeCount,
                            accentTint = aqiColor,
                            glassStyle = glassStyle
                        )
                    } else {
                        OriginWidgetCanvasRenderer.renderAtmosphericBackdrop(
                            dpW,
                            dpH,
                            sizeCount,
                            scheme,
                            current?.weatherCode,
                            isDaylight,
                            glassStyle
                        )
                    }

                    RemoteViews(context.packageName, R.layout.widget_origin_aqi).apply {
                        setImageViewBitmap(R.id.widget_origin_bg, backdrop)
                        OriginWidgetCanvasRenderer.bindOriginGlassRim(
                            views = this,
                            glassStyle = glassStyle,
                            isDarkSurface = isCompact || isDark || !isDaylight
                        )
                        setViewVisibility(R.id.widget_origin_aqi_compact, if (isCompact) View.VISIBLE else View.GONE)
                        setViewVisibility(R.id.widget_origin_aqi_expanded, if (isCompact) View.GONE else View.VISIBLE)

                        if (isCompact) {
                            setTextViewText(R.id.widget_origin_aqi_compact_city, cityName)
                            setTextViewText(R.id.widget_origin_aqi_compact_value, compactValueStr)
                            setTextViewText(R.id.widget_origin_aqi_peak, peakText)
                            setImageViewBitmap(R.id.widget_origin_aqi_bell_curve, bellCurveBitmap)
                        } else {
                            setTextViewText(
                                R.id.widget_origin_metric_title,
                                context.getString(R.string.air_quality)
                            )
                            setTextViewText(R.id.widget_origin_city, cityName)
                            setTextViewText(R.id.widget_origin_aqi_value, valueStr)
                            setTextViewText(R.id.widget_origin_aqi_level, levelStr)
                            setImageViewBitmap(R.id.widget_origin_aqi_bar, aqiBarBitmap)
                            setTextViewText(R.id.widget_origin_aqi_chips, chipLine)
                        }
                        setOnClickPendingIntent(
                            android.R.id.background,
                            getWeatherPendingIntent(context, location, Widgets.ORIGIN_AQI_PENDING_INTENT_CODE)
                        )
                    }
                }
                appWidgetManager.updateAppWidget(widgetId, views)
            }
        }
    }
}
