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
import androidx.work.ListenableWorker.Result
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkerParameters
import breezyweather.data.location.LocationRepository
import breezyweather.data.weather.WeatherRepository
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject
import org.breezyweather.common.extensions.cancelNotification
import org.breezyweather.common.extensions.hasNotificationPermission
import org.breezyweather.common.extensions.isRunning
import org.breezyweather.common.extensions.withIOContext
import org.breezyweather.common.extensions.workManager
import org.breezyweather.common.utils.helpers.LogHelper
import org.breezyweather.domain.settings.SettingsManager
import org.breezyweather.remoteviews.Notifications
import java.util.Calendar
import java.util.concurrent.TimeUnit

@HiltWorker
class TodayForecastNotificationJob @AssistedInject constructor(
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
            today = true,
            isEnabled = SettingsManager.getInstance(context).isTodayForecastEnabled,
            updatingNotificationId = Notifications.ID_UPDATING_TODAY_FORECAST,
            rescheduleNextDay = { setupTask(context, nextDay = true) }
        )
    }

    companion object {
        private const val TAG = "ForecastNotificationToday"

        suspend fun isRunning(context: Context): Boolean {
            return context.workManager.isRunning(TAG)
        }

        fun setupTask(context: Context, nextDay: Boolean) {
            val settings = SettingsManager.getInstance(context)
            if (settings.isTodayForecastEnabled) {
                if (context.hasNotificationPermission) {
                    val request = OneTimeWorkRequestBuilder<TodayForecastNotificationJob>()
                        .setInitialDelay(
                            computeForecastAlarmDelayInMinutes(settings.todayForecastTime, nextDay),
                            TimeUnit.MINUTES
                        )
                        .addTag(TAG)
                        .build()
                    context.workManager.enqueueUniqueWork(TAG, ExistingWorkPolicy.REPLACE, request)
                    return
                } else {
                    settings.isTodayForecastEnabled = false
                }
            }
            context.workManager.cancelUniqueWork(TAG)
        }

        fun stop(context: Context) {
            context.workManager.cancelUniqueWork(TAG)
        }
    }
}

internal suspend fun executeForecastNotificationWork(
    context: Context,
    locationRepository: LocationRepository,
    weatherRepository: WeatherRepository,
    notifier: ForecastNotificationNotifier,
    today: Boolean,
    isEnabled: Boolean,
    updatingNotificationId: Int,
    rescheduleNextDay: () -> Unit,
): Result = withIOContext {
    try {
        if (isEnabled) {
            val location = locationRepository.getFirstLocation(withParameters = false)
            if (location != null) {
                notifier.showComplete(
                    location.copy(
                        weather = weatherRepository.getWeatherByLocationId(
                            location.formattedId,
                            withDaily = true,
                            withHourly = false,
                            withMinutely = false,
                            withAlerts = false,
                            withNormals = false
                        )
                    ),
                    today = today
                )
            } else {
                notifier.dismiss(today = today)
            }
        } else {
            notifier.dismiss(today = today)
        }
        Result.success()
    } catch (e: Exception) {
        e.message?.let { LogHelper.log(msg = it) }
        Result.failure()
    } finally {
        context.cancelNotification(updatingNotificationId)

        // Add a new job for the next day
        rescheduleNextDay()
    }
}

/**
 * Computes the delay in minutes until the next occurrence of [time] ("HH:mm"),
 * using [Calendar] arithmetic so DST transitions (23h / 25h days) are respected.
 */
internal fun computeForecastAlarmDelayInMinutes(
    time: String,
    nextDay: Boolean,
    now: Calendar = Calendar.getInstance(),
): Long {
    val parts = time.split(":")
    val targetHour = parts[0].toInt()
    val targetMinute = parts[1].toInt()

    val target = (now.clone() as Calendar).apply {
        set(Calendar.HOUR_OF_DAY, targetHour)
        set(Calendar.MINUTE, targetMinute)
        set(Calendar.SECOND, 0)
        set(Calendar.MILLISECOND, 0)
        if (nextDay || timeInMillis <= now.timeInMillis) {
            add(Calendar.DAY_OF_YEAR, 1)
        }
    }

    val deltaMillis = (target.timeInMillis - now.timeInMillis).coerceAtLeast(1L)
    return (deltaMillis + 59_999L) / 60_000L
}
