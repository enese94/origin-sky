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
import org.breezyweather.background.receiver.widget.WidgetOriginClockWeatherProvider
import org.breezyweather.common.extensions.isDarkMode
import org.breezyweather.domain.location.model.getPlace
import org.breezyweather.domain.location.model.isDaylight
import org.breezyweather.domain.settings.SettingsManager
import org.breezyweather.domain.weather.model.getWeek
import org.breezyweather.remoteviews.Widgets
import org.breezyweather.remoteviews.originos.OriginWidgetCanvasRenderer
import org.breezyweather.ui.theme.originos.OriginColorTokens
import org.breezyweather.ui.theme.resource.ResourcesProviderFactory

/**
 * vivo OriginOS 7 Clock + Weather adaptive widget (`4x1` / `4x2`) featuring live `<TextClock>`,
 * localized date, hero weather state, and 4-day forecast strip.
 */
class OriginClockWeatherWidgetIMP : AbstractRemoteViewsPresenter() {

    companion object {

        fun isEnabled(context: Context): Boolean {
            return AppWidgetManager.getInstance(context).getAppWidgetIds(
                ComponentName(context, WidgetOriginClockWeatherProvider::class.java)
            ).isNotEmpty()
        }

        fun updateWidgetView(context: Context, location: Location?) {
            val appWidgetManager = AppWidgetManager.getInstance(context)
            val widgetIds = appWidgetManager.getAppWidgetIds(
                ComponentName(context, WidgetOriginClockWeatherProvider::class.java)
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
            val heroIcon = OriginWidgetCanvasRenderer.renderWeatherIconBitmap(
                provider = provider,
                code = current?.weatherCode,
                isDaylight = isDaylight,
                sizePx = 96
            )
            val city = location?.getPlace(context) ?: context.getString(R.string.app_name)
            val tempStr = OriginWidgetCanvasRenderer.formatTemp(
                context,
                current?.temperature?.temperature,
                unit
            )
            val hlText = OriginWidgetCanvasRenderer.formatHighLow(context, location, unit)
            val cond = current?.weatherText
            val subtitle = listOfNotNull(cond?.ifEmpty { null }, hlText.ifEmpty { null }).joinToString(" · ")
            val daily = weather?.dailyForecastStartingToday?.take(4).orEmpty()
            val dailyIcons = List(4) { idx ->
                val day = daily.getOrNull(idx) ?: return@List null
                OriginWidgetCanvasRenderer.renderWeatherIconBitmap(
                    provider,
                    day.day?.weatherCode,
                    true,
                    64
                )
            }
            val slots = arrayOf(
                Triple(R.id.origin_d1_name, R.id.origin_d1_icon, R.id.origin_d1_hi),
                Triple(R.id.origin_d2_name, R.id.origin_d2_icon, R.id.origin_d2_hi),
                Triple(R.id.origin_d3_name, R.id.origin_d3_icon, R.id.origin_d3_hi),
                Triple(R.id.origin_d4_name, R.id.origin_d4_icon, R.id.origin_d4_hi)
            )

            widgetIds.forEach { widgetId ->
                val views = OriginWidgetCanvasRenderer.initializeOriginRemoteViews(
                    appWidgetManager = appWidgetManager,
                    widgetId = widgetId,
                    defaultWidthDp = 292f,
                    defaultHeightDp = 156f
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

                    RemoteViews(context.packageName, R.layout.widget_origin_clock).apply {
                        setImageViewBitmap(R.id.widget_origin_bg, backdrop)
                        OriginWidgetCanvasRenderer.bindOriginGlassRim(
                            views = this,
                            glassStyle = glassStyle,
                            isDarkSurface = isDark || !isDaylight
                        )
                        setTextViewText(R.id.widget_origin_city, city)
                        setTextViewText(R.id.widget_origin_temp, tempStr)
                        setTextViewText(R.id.widget_origin_hl, subtitle)
                        heroIcon?.let { setImageViewBitmap(R.id.widget_origin_icon, it) }

                        setViewVisibility(
                            R.id.widget_origin_clock_days,
                            if (dpH >= 122f) View.VISIBLE else View.GONE
                        )
                        if (dpH >= 122f && location != null) {
                            slots.forEachIndexed { idx, (nameId, iconId, hiId) ->
                                val day = daily.getOrNull(idx)
                                if (day != null) {
                                    val label = if (idx ==
                                        0
                                    ) {
                                        context.getString(R.string.daily_today)
                                    } else {
                                        day.getWeek(location, context)
                                    }
                                    setTextViewText(nameId, label)
                                    setViewVisibility(iconId, View.VISIBLE)
                                    dailyIcons.getOrNull(idx)?.let { setImageViewBitmap(iconId, it) }
                                    val hi = OriginWidgetCanvasRenderer.formatTemp(
                                        context,
                                        day.day?.temperature?.temperature,
                                        unit
                                    )
                                    val lo = OriginWidgetCanvasRenderer.formatTemp(
                                        context,
                                        day.night?.temperature?.temperature,
                                        unit
                                    )
                                    setTextViewText(hiId, "$hi/$lo")
                                } else {
                                    setTextViewText(nameId, "")
                                    setImageViewBitmap(iconId, null)
                                    setViewVisibility(iconId, View.INVISIBLE)
                                    setTextViewText(hiId, "")
                                }
                            }
                        }

                        setOnClickPendingIntent(
                            android.R.id.background,
                            getWeatherPendingIntent(context, location, Widgets.ORIGIN_CLOCK_PENDING_INTENT_CODE)
                        )
                    }
                }
                appWidgetManager.updateAppWidget(widgetId, views)
            }
        }
    }
}
