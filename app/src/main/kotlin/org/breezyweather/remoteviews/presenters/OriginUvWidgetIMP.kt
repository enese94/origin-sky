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
import org.breezyweather.background.receiver.widget.WidgetOriginUvProvider
import org.breezyweather.common.extensions.currentLocale
import org.breezyweather.common.extensions.isDarkMode
import org.breezyweather.domain.location.model.getPlace
import org.breezyweather.domain.location.model.isDaylight
import org.breezyweather.domain.settings.SettingsManager
import org.breezyweather.domain.weather.model.getLevel
import org.breezyweather.domain.weather.model.getUVColor
import org.breezyweather.remoteviews.Widgets
import org.breezyweather.remoteviews.originos.OriginWidgetCanvasRenderer
import org.breezyweather.ui.theme.originos.OriginColorTokens
import org.breezyweather.unit.formatting.format

/**
 * Dedicated vivo OriginOS 7 UV Index widget (`2x1` / `2x2`) using native launcher-DPI text
 * over a dynamic sky backdrop + high-DPI chromatic gauge bar.
 */
class OriginUvWidgetIMP : AbstractRemoteViewsPresenter() {

    companion object {

        private val UV_GRADIENT = intArrayOf(
            0xFF22C55E.toInt(),
            0xFFEAB308.toInt(),
            0xFFF97316.toInt(),
            0xFFEF4444.toInt(),
            0xFFA855F7.toInt()
        )

        internal fun resolveOriginUvSpfText(indexValue: Double?): String = when {
            indexValue == null -> "--"
            indexValue < 3.0 -> "8-12"
            indexValue < 6.0 -> "15+"
            indexValue < 8.0 -> "30+"
            else -> "50+"
        }

        fun isEnabled(context: Context): Boolean {
            return AppWidgetManager.getInstance(context).getAppWidgetIds(
                ComponentName(context, WidgetOriginUvProvider::class.java)
            ).isNotEmpty()
        }

        fun updateWidgetView(context: Context, location: Location?) {
            val appWidgetManager = AppWidgetManager.getInstance(context)
            val widgetIds = appWidgetManager.getAppWidgetIds(
                ComponentName(context, WidgetOriginUvProvider::class.java)
            )
            if (widgetIds.isEmpty()) return

            val isDark = context.isDarkMode
            val weather = location?.weather
            val current = weather?.current
            val uv = current?.uV?.takeIf { it.index != null }
                ?: weather?.today?.uV?.takeIf { it.index != null }
                ?: current?.uV
            val isDaylight = location?.isDaylight ?: true
            val scheme = OriginColorTokens.fromWeather(current?.weatherCode, isDaylight, isDark)
            val indexValue = uv?.index
            val nullText = context.getString(R.string.null_data_text)
            val valueStr = indexValue?.format(decimals = 0, locale = context.currentLocale) ?: nullText
            val levelStr = uv?.getLevel(context) ?: nullText
            val cityName = location?.getPlace(context) ?: context.getString(R.string.app_name)
            val advice = when {
                indexValue == null -> nullText
                indexValue < 3.0 -> context.getString(R.string.origin_uv_advice_low)
                indexValue < 6.0 -> context.getString(R.string.origin_uv_advice_moderate)
                else -> context.getString(R.string.origin_uv_advice_high)
            }
            val fraction = ((indexValue ?: 0.0) / 11.0).toFloat()
            val uvColor = uv?.takeIf { it.index != null }
                ?.getUVColor(context)
                ?.takeIf { (it ushr 24) >= 0x80 }
                ?: 0xFF22C55E.toInt()
            val spfText = resolveOriginUvSpfText(indexValue)
            val glassStyle = SettingsManager.getInstance(context).originGlassStyle

            val compactPillBitmap by lazy(LazyThreadSafetyMode.NONE) {
                OriginWidgetCanvasRenderer.renderCompactUvPillBitmap(
                    fraction = fraction,
                    activeColor = uvColor
                )
            }
            val uvBarBitmap by lazy(LazyThreadSafetyMode.NONE) {
                OriginWidgetCanvasRenderer.renderChromaticBarBitmap(
                    fraction = fraction,
                    colors = UV_GRADIENT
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
                            accentTint = uvColor,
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

                    RemoteViews(context.packageName, R.layout.widget_origin_uv).apply {
                        setImageViewBitmap(R.id.widget_origin_bg, backdrop)
                        OriginWidgetCanvasRenderer.bindOriginGlassRim(
                            views = this,
                            glassStyle = glassStyle,
                            isDarkSurface = isCompact || isDark || !isDaylight
                        )
                        setViewVisibility(R.id.widget_origin_uv_compact, if (isCompact) View.VISIBLE else View.GONE)
                        setViewVisibility(R.id.widget_origin_uv_expanded, if (isCompact) View.GONE else View.VISIBLE)

                        if (isCompact) {
                            setTextViewText(R.id.widget_origin_uv_compact_city, cityName)
                            setTextViewText(R.id.widget_origin_uv_compact_level, levelStr)
                            setTextViewText(R.id.widget_origin_uv_spf_value, spfText)
                            setTextColor(R.id.widget_origin_uv_spf_value, uvColor)
                            setImageViewBitmap(R.id.widget_origin_uv_compact_pill, compactPillBitmap)
                        } else {
                            setTextViewText(
                                R.id.widget_origin_metric_title,
                                context.getString(R.string.origin_widget_uv_short)
                            )
                            setTextViewText(R.id.widget_origin_city, cityName)
                            setTextViewText(R.id.widget_origin_uv_value, valueStr)
                            setTextViewText(R.id.widget_origin_uv_level, levelStr)
                            setImageViewBitmap(R.id.widget_origin_uv_bar, uvBarBitmap)
                            setTextViewText(R.id.widget_origin_uv_advice, advice)
                        }
                        setOnClickPendingIntent(
                            android.R.id.background,
                            getWeatherPendingIntent(context, location, Widgets.ORIGIN_UV_PENDING_INTENT_CODE)
                        )
                    }
                }
                appWidgetManager.updateAppWidget(widgetId, views)
            }
        }
    }
}
