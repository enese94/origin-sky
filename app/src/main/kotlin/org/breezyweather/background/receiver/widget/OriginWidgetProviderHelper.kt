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

import android.content.BroadcastReceiver
import android.content.Context
import breezyweather.data.location.LocationRepository
import breezyweather.data.weather.WeatherRepository
import breezyweather.domain.location.model.Location
import org.breezyweather.background.receiver.launchAsyncBroadcast
import org.breezyweather.background.weather.OriginBackgroundSyncManager

internal object OriginWidgetProviderHelper {

    fun launchUpdate(
        receiver: BroadcastReceiver,
        context: Context,
        locationRepository: LocationRepository,
        weatherRepository: WeatherRepository,
        withHourly: Boolean,
        triggerSyncIfStale: Boolean = true,
        isEnabled: (Context) -> Boolean,
        updateView: (Context, Location?) -> Unit,
    ) {
        if (!isEnabled(context)) return
        receiver.launchAsyncBroadcast {
            val location = locationRepository.getFirstLocation(withParameters = false)
            updateView(
                context,
                location?.copy(
                    weather = weatherRepository.getWeatherByLocationId(
                        location.formattedId,
                        withDaily = true,
                        withHourly = withHourly,
                        withMinutely = false,
                        withAlerts = false,
                        withNormals = false
                    )
                )
            )
            if (triggerSyncIfStale) {
                OriginBackgroundSyncManager.triggerIfStale(
                    context = context,
                    hasCurrentLocation = location?.isCurrentPosition == true
                )
            }
        }
    }
}
