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
import android.graphics.Bitmap
import android.view.View
import android.widget.RemoteViews
import breezyweather.domain.location.model.Location
import org.breezyweather.R
import org.breezyweather.background.receiver.widget.WidgetOriginSkyWindowProvider
import org.breezyweather.common.extensions.isDarkMode
import org.breezyweather.domain.location.model.getPlace
import org.breezyweather.domain.location.model.isDaylight
import org.breezyweather.domain.settings.SettingsManager
import org.breezyweather.domain.weather.model.getIndex
import org.breezyweather.remoteviews.Widgets
import org.breezyweather.remoteviews.originos.OriginWidgetCanvasRenderer
import org.breezyweather.ui.theme.originos.OriginColorTokens
import org.breezyweather.ui.theme.resource.ResourcesProviderFactory
import org.breezyweather.ui.theme.resource.providers.ResourceProvider
import org.breezyweather.unit.temperature.TemperatureUnit

/**
 * Adaptive vivo OriginOS 7 Sky Window widget presenter.
 * Serves native launcher-resolution XML layouts across `1x1`, `4x1`, `2x2`, and `4x2`
 * over a dynamic atmospheric backdrop + high-DPI Bezier hourly curve strip.
 */
class OriginSkyWindowWidgetIMP : AbstractRemoteViewsPresenter() {

    companion object {

        fun isEnabled(context: Context): Boolean {
            return AppWidgetManager.getInstance(context).getAppWidgetIds(
                ComponentName(context, WidgetOriginSkyWindowProvider::class.java)
            ).isNotEmpty()
        }

        fun updateWidgetView(context: Context, location: Location?) {
            val appWidgetManager = AppWidgetManager.getInstance(context)
            val widgetIds = appWidgetManager.getAppWidgetIds(
                ComponentName(context, WidgetOriginSkyWindowProvider::class.java)
            )
            if (widgetIds.isEmpty()) return

            val provider = ResourcesProviderFactory.newInstance
            val settings = SettingsManager.getInstance(context)
            val temperatureUnit = settings.getTemperatureUnit(context)
            val glassStyle = settings.originGlassStyle
            val isDark = context.isDarkMode

            val weather = location?.weather
            val current = weather?.current
            val isDaylight = location?.isDaylight ?: true
            val scheme = OriginColorTokens.fromWeather(current?.weatherCode, isDaylight, isDark)
            val heroIcon = lazy(LazyThreadSafetyMode.NONE) {
                OriginWidgetCanvasRenderer.renderWeatherIconBitmap(
                    provider = provider,
                    code = current?.weatherCode,
                    isDaylight = isDaylight,
                    sizePx = 112
                )
            }
            val hourlyIcons = lazy(LazyThreadSafetyMode.NONE) {
                OriginWidgetCanvasRenderer.preRenderHourlySlotIcons(
                    provider = provider,
                    location = location,
                    count = 5
                )
            }
            val thermalDotBarBitmap = lazy(LazyThreadSafetyMode.NONE) {
                val curD = current?.temperature?.temperature?.toDouble(temperatureUnit)?.toFloat()
                val minD = weather?.today?.night?.temperature?.temperature?.toDouble(temperatureUnit)?.toFloat()
                val maxD = weather?.today?.day?.temperature?.temperature?.toDouble(temperatureUnit)?.toFloat()
                val thermalFraction = if (curD != null && minD != null && maxD != null && maxD > minD) {
                    ((curD - minD) / (maxD - minD)).coerceIn(0.05f, 0.95f)
                } else {
                    0.42f
                }
                val minC = weather?.today?.night?.temperature?.temperature?.inCelsius ?: 8.0
                val maxC = weather?.today?.day?.temperature?.temperature?.inCelsius ?: 24.0
                OriginWidgetCanvasRenderer.renderOriginThermalDotBarBitmap(
                    fraction = thermalFraction,
                    minC = minC,
                    maxC = maxC
                )
            }
            val curveBitmap = lazy(LazyThreadSafetyMode.NONE) {
                val curveValues = weather?.nextHourlyForecast?.take(5).orEmpty()
                    .mapNotNull { it.temperature?.temperature?.toDouble(temperatureUnit)?.toFloat() }
                if (curveValues.size >= 2) {
                    OriginWidgetCanvasRenderer.renderOriginSkyCurveBitmap(values = curveValues)
                } else {
                    null
                }
            }

            widgetIds.forEach { widgetId ->
                val views = OriginWidgetCanvasRenderer.initializeOriginRemoteViews(
                    appWidgetManager = appWidgetManager,
                    widgetId = widgetId,
                    defaultWidthDp = 156f,
                    defaultHeightDp = 156f
                ) { dpW, dpH, sizeCount ->
                    buildRemoteViews(
                        context = context,
                        provider = provider,
                        location = location,
                        unit = temperatureUnit,
                        scheme = scheme,
                        glassStyle = glassStyle,
                        isDark = isDark,
                        heroIcon = heroIcon,
                        hourlyIcons = hourlyIcons,
                        thermalDotBarBitmap = thermalDotBarBitmap,
                        curveBitmap = curveBitmap,
                        dpW = dpW,
                        dpH = dpH,
                        sizeCount = sizeCount
                    )
                }
                appWidgetManager.updateAppWidget(widgetId, views)
            }
        }

        private fun buildRemoteViews(
            context: Context,
            provider: ResourceProvider,
            location: Location?,
            unit: TemperatureUnit,
            scheme: org.breezyweather.ui.theme.originos.OriginColorScheme,
            glassStyle: org.breezyweather.common.options.appearance.OriginGlassStyle,
            isDark: Boolean,
            heroIcon: Lazy<Bitmap?>,
            hourlyIcons: Lazy<List<Bitmap?>>,
            thermalDotBarBitmap: Lazy<Bitmap>,
            curveBitmap: Lazy<Bitmap?>,
            dpW: Float,
            dpH: Float,
            sizeCount: Int,
        ): RemoteViews {
            val weather = location?.weather
            val current = weather?.current
            val isDaylight = location?.isDaylight ?: true
            val backdrop = OriginWidgetCanvasRenderer.renderAtmosphericBackdrop(
                dpWidth = dpW,
                dpHeight = dpH,
                sizeCount = sizeCount,
                scheme = scheme,
                weatherCode = current?.weatherCode,
                isDaylight = isDaylight,
                glassStyle = glassStyle
            )
            val city = location?.getPlace(context) ?: context.getString(R.string.app_name)
            val tempStr = OriginWidgetCanvasRenderer.formatTemp(context, current?.temperature?.temperature, unit)
            val hlText = OriginWidgetCanvasRenderer.formatHighLow(context, location, unit)
            val condText = current?.weatherText.orEmpty()
            val todayLo = OriginWidgetCanvasRenderer.formatTemp(
                context,
                weather?.today?.night?.temperature?.temperature,
                unit
            )
            val todayHi = OriginWidgetCanvasRenderer.formatTemp(
                context,
                weather?.today?.day?.temperature?.temperature,
                unit
            )
            val compactRange = if (weather?.today?.day?.temperature?.temperature != null &&
                weather.today?.night?.temperature?.temperature != null
            ) {
                "${todayLo.replace("°C", "").replace("°F", "").trim()}~$todayHi"
            } else {
                hlText
            }

            val layoutId = when {
                dpW < 120f && dpH < 120f -> R.layout.widget_origin_sky_1x1
                dpW >= 215f && dpH < 122f -> R.layout.widget_origin_sky_4x1
                dpW >= 215f && dpH >= 122f -> R.layout.widget_origin_sky_4x2
                else -> R.layout.widget_origin_sky_2x2
            }

            return RemoteViews(context.packageName, layoutId).apply {
                setImageViewBitmap(R.id.widget_origin_bg, backdrop)
                OriginWidgetCanvasRenderer.bindOriginGlassRim(
                    views = this,
                    glassStyle = glassStyle,
                    isDarkSurface = isDark || !isDaylight
                )
                setTextViewText(R.id.widget_origin_city, city)
                setTextViewText(R.id.widget_origin_temp, tempStr)

                when (layoutId) {
                    R.layout.widget_origin_sky_1x1 -> {
                        heroIcon.value?.let { setImageViewBitmap(R.id.widget_origin_icon, it) }
                        setTextViewText(R.id.widget_origin_hl, compactRange.ifEmpty { condText })
                    }

                    R.layout.widget_origin_sky_4x1 -> {
                        heroIcon.value?.let { setImageViewBitmap(R.id.widget_origin_icon, it) }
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
                                R.id.origin_h4_time
                            ),
                            iconIds = intArrayOf(
                                R.id.origin_h1_icon,
                                R.id.origin_h2_icon,
                                R.id.origin_h3_icon,
                                R.id.origin_h4_icon
                            ),
                            tempIds = intArrayOf(
                                R.id.origin_h1_temp,
                                R.id.origin_h2_temp,
                                R.id.origin_h3_temp,
                                R.id.origin_h4_temp
                            ),
                            preRenderedIcons = hourlyIcons.value
                        )
                    }

                    R.layout.widget_origin_sky_2x2 -> {
                        heroIcon.value?.let { setImageViewBitmap(R.id.widget_origin_icon, it) }
                        setTextViewText(R.id.widget_origin_cond, condText)
                        setTextViewText(R.id.origin_min_temp, todayLo)
                        setTextViewText(R.id.origin_max_temp, todayHi)
                        setImageViewBitmap(R.id.widget_origin_thermal_bar, thermalDotBarBitmap.value)
                    }

                    R.layout.widget_origin_sky_4x2 -> {
                        val aqiIdx = current?.airQuality?.getIndex()
                        setTextViewText(R.id.widget_origin_cond, condText)
                        setTextViewText(R.id.widget_origin_hl, compactRange)
                        if (aqiIdx != null) {
                            setViewVisibility(R.id.widget_origin_aqi, View.VISIBLE)
                            setTextViewText(R.id.widget_origin_aqi, "AQI $aqiIdx")
                        } else {
                            setViewVisibility(R.id.widget_origin_aqi, View.GONE)
                        }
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
                                R.id.origin_h5_time
                            ),
                            iconIds = intArrayOf(
                                R.id.origin_h1_icon,
                                R.id.origin_h2_icon,
                                R.id.origin_h3_icon,
                                R.id.origin_h4_icon,
                                R.id.origin_h5_icon
                            ),
                            tempIds = intArrayOf(),
                            firstSlotNow = true,
                            preRenderedIcons = hourlyIcons.value
                        )
                        curveBitmap.value?.let { setImageViewBitmap(R.id.widget_origin_curve, it) }
                    }
                }

                setOnClickPendingIntent(
                    android.R.id.background,
                    getWeatherPendingIntent(context, location, Widgets.ORIGIN_SKY_WINDOW_PENDING_INTENT_CODE)
                )
            }
        }
    }
}
