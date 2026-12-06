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
import org.breezyweather.background.receiver.widget.WidgetOriginLargeProvider
import org.breezyweather.common.extensions.currentLocale
import org.breezyweather.common.extensions.isDarkMode
import org.breezyweather.domain.location.model.getPlace
import org.breezyweather.domain.location.model.isDaylight
import org.breezyweather.domain.settings.SettingsManager
import org.breezyweather.domain.weather.model.getIndex
import org.breezyweather.domain.weather.model.getShortDescription
import org.breezyweather.domain.weather.model.getWeek
import org.breezyweather.remoteviews.Widgets
import org.breezyweather.remoteviews.originos.OriginWidgetCanvasRenderer
import org.breezyweather.ui.theme.originos.OriginColorTokens
import org.breezyweather.ui.theme.resource.ResourcesProviderFactory
import org.breezyweather.unit.formatting.format
import kotlin.math.max

/**
 * Extra-large (`4x4` / `2x4`) vivo OriginOS 7 + iOS dashboard widget using razor-sharp
 * native XML typography + high-DPI curve/thermal bar strips.
 */
class OriginLargeWidgetIMP : AbstractRemoteViewsPresenter() {

    companion object {

        fun isEnabled(context: Context): Boolean {
            return AppWidgetManager.getInstance(context).getAppWidgetIds(
                ComponentName(context, WidgetOriginLargeProvider::class.java)
            ).isNotEmpty()
        }

        fun updateWidgetView(context: Context, location: Location?) {
            val appWidgetManager = AppWidgetManager.getInstance(context)
            val widgetIds = appWidgetManager.getAppWidgetIds(
                ComponentName(context, WidgetOriginLargeProvider::class.java)
            )
            if (widgetIds.isEmpty()) return

            val provider = ResourcesProviderFactory.newInstance
            val settings = SettingsManager.getInstance(context)
            val unit = settings.getTemperatureUnit(context)
            val glassStyle = settings.originGlassStyle
            val isDark = context.isDarkMode

            val weather = location?.weather
            val current = weather?.current
            val isDaylight = location?.isDaylight ?: true
            val scheme = OriginColorTokens.fromWeather(current?.weatherCode, isDaylight, isDark)

            // Pre-render size-independent bitmaps once so RemoteViews.BitmapCache deduplicates by reference
            val heroIcon = OriginWidgetCanvasRenderer.renderWeatherIconBitmap(
                provider = provider,
                code = current?.weatherCode,
                isDaylight = isDaylight,
                sizePx = 112
            )
            val hourlyIcons = OriginWidgetCanvasRenderer.preRenderHourlySlotIcons(
                provider = provider,
                location = location,
                count = 6
            )
            val curveValues = weather?.nextHourlyForecast?.take(6).orEmpty()
                .mapNotNull { it.temperature?.temperature?.toDouble(unit)?.toFloat() }
            val curveBitmap = if (curveValues.size >= 2) {
                OriginWidgetCanvasRenderer.renderCurveStripBitmap(
                    values = curveValues,
                    lineColor = OriginWidgetCanvasRenderer.SLATE_50,
                    widthPx = 620,
                    heightPx = 74
                )
            } else {
                null
            }

            val dailyList = weather?.dailyForecastStartingToday?.take(4).orEmpty()
            val lowsC = dailyList.mapNotNull { it.night?.temperature?.temperature?.inCelsius }
            val highsC = dailyList.mapNotNull { it.day?.temperature?.temperature?.inCelsius }
            val globalMinC = lowsC.minOrNull() ?: 0.0
            val globalMaxC = max(highsC.maxOrNull() ?: (globalMinC + 10.0), globalMinC + 1.0)

            val dailyIcons = List(4) { idx ->
                val day = dailyList.getOrNull(idx) ?: return@List null
                OriginWidgetCanvasRenderer.renderWeatherIconBitmap(
                    provider = provider,
                    code = day.day?.weatherCode,
                    isDaylight = true,
                    sizePx = 64
                )
            }
            val thermalBars = List(4) { idx ->
                val day = dailyList.getOrNull(idx) ?: return@List null
                val loC = day.night?.temperature?.temperature?.inCelsius
                val hiC = day.day?.temperature?.temperature?.inCelsius
                if (loC != null && hiC != null) {
                    OriginWidgetCanvasRenderer.renderThermalBarBitmap(
                        lowTemp = loC.toFloat(),
                        highTemp = hiC.toFloat(),
                        globalMin = globalMinC.toFloat(),
                        globalMax = globalMaxC.toFloat(),
                        lowTempC = loC,
                        highTempC = hiC
                    )
                } else {
                    null
                }
            }

            val city = location?.getPlace(context) ?: context.getString(R.string.app_name)
            val tempStr = OriginWidgetCanvasRenderer.formatTemp(
                context,
                current?.temperature?.temperature,
                unit
            )
            val hlText = OriginWidgetCanvasRenderer.formatHighLow(context, location, unit)
            val condText = current?.weatherText.orEmpty()
            val uvSource = current?.uV?.takeIf { it.index != null } ?: weather?.today?.uV
            val uvStr = uvSource?.index?.format(decimals = 0, locale = context.currentLocale)?.let { "UV $it" }
            val windStr = current?.wind?.getShortDescription(context)
            val aqiStr = current?.airQuality?.getIndex()?.let { "AQI $it" }
            val telemetry = listOfNotNull(uvStr, windStr, aqiStr).joinToString("   ·   ")

            val dayIds = arrayOf(
                Triple(
                    R.id.origin_d1_name,
                    R.id.origin_d1_icon,
                    Triple(R.id.origin_d1_lo, R.id.origin_d1_bar, R.id.origin_d1_hi)
                ),
                Triple(
                    R.id.origin_d2_name,
                    R.id.origin_d2_icon,
                    Triple(R.id.origin_d2_lo, R.id.origin_d2_bar, R.id.origin_d2_hi)
                ),
                Triple(
                    R.id.origin_d3_name,
                    R.id.origin_d3_icon,
                    Triple(R.id.origin_d3_lo, R.id.origin_d3_bar, R.id.origin_d3_hi)
                ),
                Triple(
                    R.id.origin_d4_name,
                    R.id.origin_d4_icon,
                    Triple(R.id.origin_d4_lo, R.id.origin_d4_bar, R.id.origin_d4_hi)
                )
            )

            widgetIds.forEach { widgetId ->
                val views = OriginWidgetCanvasRenderer.initializeOriginRemoteViews(
                    appWidgetManager = appWidgetManager,
                    widgetId = widgetId,
                    defaultWidthDp = 292f,
                    defaultHeightDp = 292f
                ) { dpW, dpH, sizeCount ->
                    val backdrop = OriginWidgetCanvasRenderer.renderAtmosphericBackdrop(
                        dpW,
                        dpH,
                        sizeCount,
                        scheme,
                        current?.weatherCode,
                        isDaylight,
                        glassStyle
                    )

                    RemoteViews(context.packageName, R.layout.widget_origin_large).apply {
                        setImageViewBitmap(R.id.widget_origin_bg, backdrop)
                        OriginWidgetCanvasRenderer.bindOriginGlassRim(
                            views = this,
                            glassStyle = glassStyle,
                            isDarkSurface = isDark || !isDaylight
                        )
                        setTextViewText(R.id.widget_origin_city, city)
                        setTextViewText(R.id.widget_origin_cond, condText)
                        setTextViewText(R.id.widget_origin_hl, hlText)
                        setTextViewText(R.id.widget_origin_temp, tempStr)
                        heroIcon?.let { setImageViewBitmap(R.id.widget_origin_icon, it) }

                        OriginWidgetCanvasRenderer.bindHourlySlots(
                            views = this,
                            context = context,
                            provider = provider,
                            location = location,
                            unit = unit,
                            timeIds = intArrayOf(
                                R.id.origin_h1_time,
                                R.id.origin_h2_time,
                                R.id.origin_h3_time,
                                R.id.origin_h4_time,
                                R.id.origin_h5_time,
                                R.id.origin_h6_time
                            ),
                            iconIds = intArrayOf(
                                R.id.origin_h1_icon,
                                R.id.origin_h2_icon,
                                R.id.origin_h3_icon,
                                R.id.origin_h4_icon,
                                R.id.origin_h5_icon,
                                R.id.origin_h6_icon
                            ),
                            tempIds = intArrayOf(
                                R.id.origin_h1_temp,
                                R.id.origin_h2_temp,
                                R.id.origin_h3_temp,
                                R.id.origin_h4_temp,
                                R.id.origin_h5_temp,
                                R.id.origin_h6_temp
                            ),
                            preRenderedIcons = hourlyIcons
                        )

                        curveBitmap?.let { setImageViewBitmap(R.id.widget_origin_curve, it) }

                        dayIds.forEachIndexed { idx, (nameId, iconId, numIds) ->
                            val (loId, barId, hiId) = numIds
                            val day = dailyList.getOrNull(idx)
                            if (day != null && location != null) {
                                val label = if (idx ==
                                    0
                                ) {
                                    context.getString(R.string.daily_today)
                                } else {
                                    day.getWeek(location, context)
                                }
                                setTextViewText(nameId, label)
                                dailyIcons.getOrNull(idx)?.let { setImageViewBitmap(iconId, it) }

                                setTextViewText(
                                    loId,
                                    OriginWidgetCanvasRenderer.formatTemp(
                                        context,
                                        day.night?.temperature?.temperature,
                                        unit
                                    )
                                )
                                setTextViewText(
                                    hiId,
                                    OriginWidgetCanvasRenderer.formatTemp(
                                        context,
                                        day.day?.temperature?.temperature,
                                        unit
                                    )
                                )
                                thermalBars.getOrNull(idx)?.let { setImageViewBitmap(barId, it) }
                            }
                        }

                        if (telemetry.isNotEmpty()) {
                            setViewVisibility(R.id.widget_origin_telemetry, View.VISIBLE)
                            setTextViewText(R.id.widget_origin_telemetry, telemetry)
                        } else {
                            setViewVisibility(R.id.widget_origin_telemetry, View.GONE)
                        }
                        setOnClickPendingIntent(
                            android.R.id.background,
                            getWeatherPendingIntent(context, location, Widgets.ORIGIN_LARGE_PENDING_INTENT_CODE)
                        )
                    }
                }
                appWidgetManager.updateAppWidget(widgetId, views)
            }
        }
    }
}
