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

package org.breezyweather.background.receiver

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import breezyweather.data.location.LocationRepository
import dagger.hilt.android.AndroidEntryPoint
import org.breezyweather.background.weather.WeatherUpdateJob
import org.breezyweather.remoteviews.presenters.notification.WidgetNotificationIMP
import org.breezyweather.sources.RefreshHelper
import javax.inject.Inject

/**
 * Receiver to re-arm scheduled workers, widgets, and notifications after boot or app upgrade,
 * protecting background sync on aggressive OEM ROMs such as vivo OriginOS.
 */
@AndroidEntryPoint
class BootReceiver : BroadcastReceiver() {

    @Inject
    lateinit var refreshHelper: RefreshHelper

    @Inject
    lateinit var locationRepository: LocationRepository

    override fun onReceive(context: Context, intent: Intent) {
        val action = intent.action
        if (action.isNullOrEmpty()) return
        when (action) {
            Intent.ACTION_BOOT_COMPLETED, Intent.ACTION_MY_PACKAGE_REPLACED -> {
                launchAsyncBroadcast {
                    handleBootOrUpgrade(context)
                }
            }
        }
    }

    internal suspend fun handleBootOrUpgrade(context: Context) {
        val hasCurrentLocation = locationRepository
            .getAllLocations(withParameters = false)
            .any { it.isCurrentPosition }
        WeatherUpdateJob.setupTask(context, hasCurrentLocation = hasCurrentLocation)

        refreshHelper.updateWidgetIfNecessary(context)
        if (WidgetNotificationIMP.isEnabled(context)) {
            refreshHelper.updateNotificationIfNecessary(context)
        }
    }
}
