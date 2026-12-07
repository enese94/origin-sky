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

package org.breezyweather.background.receiver.widget

import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.Context
import android.os.Bundle
import breezyweather.data.location.LocationRepository
import breezyweather.data.weather.WeatherRepository
import dagger.hilt.android.AndroidEntryPoint
import org.breezyweather.remoteviews.presenters.OriginClockWeatherWidgetIMP
import javax.inject.Inject

@AndroidEntryPoint
class WidgetOriginClockWeatherProvider : AppWidgetProvider() {

    @Inject
    lateinit var locationRepository: LocationRepository

    @Inject
    lateinit var weatherRepository: WeatherRepository

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray,
    ) {
        super.onUpdate(context, appWidgetManager, appWidgetIds)
        updateWidgets(context, triggerSyncIfStale = true)
    }

    override fun onAppWidgetOptionsChanged(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetId: Int,
        newOptions: Bundle,
    ) {
        updateWidgets(context, triggerSyncIfStale = false)
    }

    private fun updateWidgets(context: Context, triggerSyncIfStale: Boolean) {
        OriginWidgetProviderHelper.launchUpdate(
            receiver = this,
            context = context,
            locationRepository = locationRepository,
            weatherRepository = weatherRepository,
            withHourly = false,
            triggerSyncIfStale = triggerSyncIfStale,
            isEnabled = OriginClockWeatherWidgetIMP::isEnabled,
            updateView = OriginClockWeatherWidgetIMP::updateWidgetView
        )
    }
}
