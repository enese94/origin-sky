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

package org.breezyweather.background.forecast

import android.content.Context
import androidx.hilt.work.HiltWorker
import androidx.work.CoroutineWorker
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkerParameters
import breezyweather.data.location.LocationRepository
import breezyweather.data.weather.WeatherRepository
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject
import org.breezyweather.common.extensions.hasNotificationPermission
import org.breezyweather.common.extensions.isRunning
import org.breezyweather.common.extensions.workManager
import org.breezyweather.domain.settings.SettingsManager
import org.breezyweather.remoteviews.Notifications
import java.util.concurrent.TimeUnit

@HiltWorker
class TomorrowForecastNotificationJob @AssistedInject constructor(
    @Assisted private val context: Context,
    @Assisted workerParams: WorkerParameters,
    private val locationRepository: LocationRepository,
    private val weatherRepository: WeatherRepository,
) : CoroutineWorker(context, workerParams) {

    private val notifier = ForecastNotificationNotifier(context)

    override suspend fun doWork(): Result {
        return executeForecastNotificationWork(
            context = context,
            locationRepository = locationRepository,
            weatherRepository = weatherRepository,
            notifier = notifier,
            today = false,
            isEnabled = SettingsManager.getInstance(context).isTomorrowForecastEnabled,
            updatingNotificationId = Notifications.ID_UPDATING_TOMORROW_FORECAST,
            rescheduleNextDay = { setupTask(context, nextDay = true) }
        )
    }

    companion object {
        private const val TAG = "ForecastNotificationTomorrow"

        suspend fun isRunning(context: Context): Boolean {
            return context.workManager.isRunning(TAG)
        }

        fun setupTask(context: Context, nextDay: Boolean) {
            val settings = SettingsManager.getInstance(context)
            if (settings.isTomorrowForecastEnabled) {
                if (context.hasNotificationPermission) {
                    val request = OneTimeWorkRequestBuilder<TomorrowForecastNotificationJob>()
                        .setInitialDelay(
                            computeForecastAlarmDelayInMinutes(settings.tomorrowForecastTime, nextDay),
                            TimeUnit.MINUTES
                        )
                        .addTag(TAG)
                        .build()
                    context.workManager.enqueueUniqueWork(TAG, ExistingWorkPolicy.REPLACE, request)
                    return
                } else {
                    settings.isTomorrowForecastEnabled = false
                }
            }
            context.workManager.cancelUniqueWork(TAG)
        }

        fun stop(context: Context) {
            context.workManager.cancelUniqueWork(TAG)
        }
    }
}
