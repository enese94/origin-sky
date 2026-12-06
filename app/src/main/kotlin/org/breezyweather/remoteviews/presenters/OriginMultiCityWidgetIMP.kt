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
import org.breezyweather.background.receiver.widget.WidgetOriginMultiCityProvider
import org.breezyweather.common.extensions.isDarkMode
import org.breezyweather.domain.location.model.getPlace
import org.breezyweather.domain.location.model.isDaylight
import org.breezyweather.domain.settings.SettingsManager
import org.breezyweather.remoteviews.Widgets
import org.breezyweather.remoteviews.originos.OriginWidgetCanvasRenderer
import org.breezyweather.ui.theme.originos.OriginColorTokens
import org.breezyweather.ui.theme.resource.ResourcesProviderFactory

/**
 * vivo OriginOS 7 Multi-City Stacks widget displaying up to 3 saved cities
 * inside translucent glass columns over an atmospheric sky backdrop.
 */
class OriginMultiCityWidgetIMP : AbstractRemoteViewsPresenter() {

    companion object {

        fun isEnabled(context: Context): Boolean {
            return AppWidgetManager.getInstance(context).getAppWidgetIds(
                ComponentName(context, WidgetOriginMultiCityProvider::class.java)
            ).isNotEmpty()
        }

        fun updateWidgetView(context: Context, locationList: List<Location>) {
            val appWidgetManager = AppWidgetManager.getInstance(context)
            val widgetIds = appWidgetManager.getAppWidgetIds(
                ComponentName(context, WidgetOriginMultiCityProvider::class.java)
            )
            if (widgetIds.isEmpty()) return

            val provider = ResourcesProviderFactory.newInstance
            val settings = SettingsManager.getInstance(context)
            val unit = settings.getTemperatureUnit(context)
            val glassStyle = settings.originGlassStyle
            val isDark = context.isDarkMode

            val primary = locationList.firstOrNull()
            val isDaylight = primary?.isDaylight ?: true
            val scheme = OriginColorTokens.fromWeather(
                primary?.weather?.current?.weatherCode,
                isDaylight,
                isDark
            )
            val cardIcons = List(3) { idx ->
                val loc = locationList.getOrNull(idx) ?: return@List null
                OriginWidgetCanvasRenderer.renderWeatherIconBitmap(
                    provider,
                    loc.weather?.current?.weatherCode,
                    loc.isDaylight,
                    84
                )
            }
            val cardIds = arrayOf(
                CardIds(
                    R.id.origin_mc_card1,
                    R.id.origin_mc_city1,
                    R.id.origin_mc_cond1,
                    R.id.origin_mc_icon1,
                    R.id.origin_mc_temp1,
                    R.id.origin_mc_hl1
                ),
                CardIds(
                    R.id.origin_mc_card2,
                    R.id.origin_mc_city2,
                    R.id.origin_mc_cond2,
                    R.id.origin_mc_icon2,
                    R.id.origin_mc_temp2,
                    R.id.origin_mc_hl2
                ),
                CardIds(
                    R.id.origin_mc_card3,
                    R.id.origin_mc_city3,
                    R.id.origin_mc_cond3,
                    R.id.origin_mc_icon3,
                    R.id.origin_mc_temp3,
                    R.id.origin_mc_hl3
                )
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
                        primary?.weather?.current?.weatherCode,
                        isDaylight,
                        glassStyle
                    )

                    RemoteViews(context.packageName, R.layout.widget_origin_multicity).apply {
                        setImageViewBitmap(R.id.widget_origin_bg, backdrop)
                        OriginWidgetCanvasRenderer.bindOriginGlassRim(
                            views = this,
                            glassStyle = glassStyle,
                            isDarkSurface = isDark || !isDaylight
                        )
                        cardIds.forEachIndexed { idx, ids ->
                            val loc = locationList.getOrNull(idx)
                            if (loc != null) {
                                setViewVisibility(ids.container, View.VISIBLE)
                                setTextViewText(ids.city, loc.getPlace(context))
                                setTextViewText(ids.cond, loc.weather?.current?.weatherText.orEmpty())
                                cardIcons.getOrNull(idx)?.let { setImageViewBitmap(ids.icon, it) }
                                setTextViewText(
                                    ids.temp,
                                    OriginWidgetCanvasRenderer.formatTemp(
                                        context,
                                        loc.weather?.current?.temperature?.temperature,
                                        unit
                                    )
                                )
                                setTextViewText(
                                    ids.hl,
                                    OriginWidgetCanvasRenderer.formatHighLow(context, loc, unit)
                                )
                                setOnClickPendingIntent(
                                    ids.container,
                                    getWeatherPendingIntent(
                                        context,
                                        loc,
                                        Widgets.ORIGIN_MULTICITY_PENDING_INTENT_CODE_BASE + idx
                                    )
                                )
                            } else {
                                setViewVisibility(ids.container, View.GONE)
                            }
                        }
                        setOnClickPendingIntent(
                            android.R.id.background,
                            getWeatherPendingIntent(
                                context,
                                primary,
                                Widgets.ORIGIN_MULTICITY_PENDING_INTENT_CODE_BASE
                            )
                        )
                    }
                }
                appWidgetManager.updateAppWidget(widgetId, views)
            }
        }
    }

    private data class CardIds(
        val container: Int,
        val city: Int,
        val cond: Int,
        val icon: Int,
        val temp: Int,
        val hl: Int,
    )
}
