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

package org.breezyweather.background.weather

import android.content.Context
import android.content.pm.ServiceInfo
import android.os.Build
import androidx.hilt.work.HiltWorker
import androidx.work.BackoffPolicy
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.ForegroundInfo
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkInfo
import androidx.work.WorkQuery
import androidx.work.WorkerParameters
import androidx.work.workDataOf
import breezyweather.data.location.LocationRepository
import breezyweather.data.weather.WeatherRepository
import breezyweather.domain.location.model.Location
import com.google.maps.android.SphericalUtil
import com.google.maps.android.model.LatLng
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.ensureActive
import org.breezyweather.BreezyWeather
import org.breezyweather.background.updater.AppUpdateChecker
import org.breezyweather.common.bus.EventBus
import org.breezyweather.common.extensions.createFileInCacheLogsDir
import org.breezyweather.common.extensions.getFormattedDate
import org.breezyweather.common.extensions.getIsoFormattedDate
import org.breezyweather.common.extensions.getUriCompat
import org.breezyweather.common.extensions.isOnline
import org.breezyweather.common.extensions.isRunning
import org.breezyweather.common.extensions.setForegroundSafely
import org.breezyweather.common.extensions.withIOContext
import org.breezyweather.common.extensions.workManager
import org.breezyweather.common.options.NotificationStyle
import org.breezyweather.common.source.LocationResult
import org.breezyweather.common.source.RefreshError
import org.breezyweather.common.source.WeatherResult
import org.breezyweather.domain.location.model.getPlace
import org.breezyweather.domain.settings.SettingsManager
import org.breezyweather.remoteviews.Notifications
import org.breezyweather.remoteviews.presenters.MultiCityWidgetIMP
import org.breezyweather.remoteviews.presenters.OriginMultiCityWidgetIMP
import org.breezyweather.sources.RefreshHelper
import org.breezyweather.sources.SourceManager
import org.breezyweather.ui.main.utils.RefreshErrorType
import java.io.File
import java.util.Date
import java.util.concurrent.CopyOnWriteArrayList
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicInteger
import kotlin.time.Duration.Companion.minutes

/**
 * Based on Mihon LibraryUpdateJob
 * Licensed under Apache License, Version 2.0
 * https://github.com/mihonapp/mihon/blob/88e9fefa59b3f7f77ab3ddcab1b039f81534c83e/app/src/main/java/eu/kanade/tachiyomi/data/library/LibraryUpdateJob.kt
 */
@HiltWorker
class WeatherUpdateJob @AssistedInject constructor(
    @Assisted private val context: Context,
    @Assisted workerParams: WorkerParameters,
    private val refreshHelper: RefreshHelper,
    private val sourceManager: SourceManager,
    private val locationRepository: LocationRepository,
    private val weatherRepository: WeatherRepository,
    private val updateChecker: AppUpdateChecker,
) : CoroutineWorker(context, workerParams) {

    private val notifier = WeatherUpdateNotifier(context)

    private var locationsToUpdate: List<Location> = mutableListOf()

    override suspend fun doWork(): Result {
        val isAutoWork = tags.contains(WORK_NAME_AUTO) || tags.contains(WORK_NAME_AUTO_OPPORTUNISTIC)
        if (isAutoWork) {
            // A manual refresh is already running; skip redundant auto retry
            if (context.workManager.isRunning(WORK_NAME_MANUAL)) {
                return Result.success()
            }
        }

        // Exit early in case there is no network and Android still executes the job
        if (!context.isOnline()) {
            return Result.retry()
        }

        // Avoid launching a background ForegroundService under Android 12+ auto sync
        // so vivo OriginOS never flags background execution as high-power FGS abuse
        if (!isAutoWork || Build.VERSION.SDK_INT < Build.VERSION_CODES.S) {
            setForegroundSafely()
        }

        val settings = SettingsManager.getInstance(context)
        val previousWeatherUpdateMs = settings.weatherUpdateLastTimestamp

        val locationFormattedId = inputData.getString(KEY_LOCATION)
        addLocationToQueue(locationFormattedId)

        return withIOContext {
            try {
                updateWeatherData(isAutoWork = isAutoWork, previousWeatherUpdateMs = previousWeatherUpdateMs)
                Result.success()
            } catch (e: Exception) {
                if (e is CancellationException) {
                    // Assume success although cancelled
                    Result.success()
                } else {
                    e.printStackTrace()
                    Result.failure()
                }
            } finally {
                notifier.cancelProgressNotification()
                /*if (
                    (
                        BreezyWeather.instance.isGitHubUpdateCheckerEnabled &&
                            SettingsManager.getInstance(context).isAppUpdateCheckEnabled
                        ) ||
                    Build.VERSION.SDK_INT < Build.VERSION_CODES.N
                ) {*/
                if (BreezyWeather.instance.isGitHubUpdateCheckerEnabled &&
                    SettingsManager.getInstance(context).isAppUpdateCheckEnabled
                ) {
                    try {
                        updateChecker.checkForUpdate(context, forceCheck = false)
                    } catch (e: Exception) {
                        e.printStackTrace()
                    }
                }
            }
        }
    }

    override suspend fun getForegroundInfo(): ForegroundInfo {
        val notifier = WeatherUpdateNotifier(context)
        return ForegroundInfo(
            Notifications.ID_WEATHER_PROGRESS,
            notifier.progressNotificationBuilder.build(),
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC
            } else {
                0
            }
        )
    }

    /**
     * Adds list of locations to be updated.
     *
     * @param locationFormattedId the ID of the location to update, or null if automatic detection.
     */
    private suspend fun addLocationToQueue(locationFormattedId: String?) {
        locationsToUpdate = if (locationFormattedId != null) {
            val location = locationRepository.getLocation(locationFormattedId)
            if (location != null) {
                listOf(
                    location.copy(
                        weather = weatherRepository.getWeatherByLocationId(location.formattedId)
                    )
                )
            } else {
                emptyList()
            }
        } else {
            val locationList = when {
                // Should be getAllLocations(), but some rare users have 100+ locations. No need to refresh all of them
                // in that case, they don't actually use them every day, they just add them as "bookmarks"
                refreshHelper.isBroadcastSourcesEnabled(context) -> locationRepository.getXLocations(5)
                SettingsManager.getInstance(context).isWidgetNotificationEnabled &&
                    SettingsManager.getInstance(context).widgetNotificationStyle == NotificationStyle.CITIES ->
                    locationRepository.getXLocations(4)
                MultiCityWidgetIMP.isInUse(context) || OriginMultiCityWidgetIMP.isEnabled(context) ->
                    locationRepository.getXLocations(3)
                else -> locationRepository.getXLocations(1)
            }

            locationList
                .map {
                    it.copy(
                        weather = weatherRepository.getWeatherByLocationId(it.formattedId)
                    )
                }
                .filterIndexed { i, location ->
                    // Only refresh secondary locations once a day as we only need daily info
                    i == 0 ||
                        location.weather?.base?.refreshTime == null ||
                        location.weather!!.base.refreshTime!!.getIsoFormattedDate(location) <
                        Date().getFormattedDate("yyyy-MM-dd")
                }
                .toMutableList()
        }
    }

    /**
     * Method that updates weather in [locationsToUpdate]. It's called in a background thread, so it's safe
     * to do heavy operations or network calls here.
     * For each weather it calls [updateLocation] and updates the notification showing the current
     * progress.
     *
     * @return an observable delivering the progress of each update.
     */
    private suspend fun updateWeatherData(
        isAutoWork: Boolean = false,
        previousWeatherUpdateMs: Long = 0L,
    ) {
        val settings = SettingsManager.getInstance(context)
        val nowMs = System.currentTimeMillis()
        val progressCount = AtomicInteger(0)
        val currentlyUpdatingLocation = CopyOnWriteArrayList<Location>()
        val newUpdates = CopyOnWriteArrayList<Pair<Location, Location>>()
        val skippedUpdates = CopyOnWriteArrayList<Pair<Location, String?>>()
        val failedUpdates = CopyOnWriteArrayList<Pair<Location, String?>>()

        val currentLocations = locationsToUpdate.filter { it.isCurrentPosition }
        val shouldCheckLocation = currentLocations.isNotEmpty() && (
            !isAutoWork ||
                OriginBackgroundSyncManager.shouldAttemptAutoLocationCheck(
                    context = context,
                    nowMs = nowMs,
                    lastLocationMs = settings.locationUpdateLastTimestamp,
                    locationInterval = settings.locationUpdateInterval,
                    hasUnusableCurrentLocation = currentLocations.any { !it.isUsable }
                )
            )

        /**
         * Update coordinates when a current-position location is due or manual
         */
        val updateCoordinatesErrors = if (shouldCheckLocation) {
            updateCoordinates().also { errors ->
                OriginBackgroundSyncManager.recordLocationAttempt(
                    context = context,
                    nowMs = nowMs,
                    succeeded = errors.isEmpty()
                )
            }
        } else {
            emptyList()
        }

        var stampedWeatherTimestamp = false

        locationsToUpdate.forEach { location ->
            withUpdateNotification(
                currentlyUpdatingLocation,
                progressCount,
                location
            ) {
                try {
                    val locationResult = if (location.isCurrentPosition && !shouldCheckLocation && location.isUsable) {
                        LocationResult(location)
                    } else {
                        updateLocation(location)
                    }
                    locationResult.errors.forEach {
                        val shortMessage = it.getMessage(context, sourceManager)
                        if (it.error != RefreshErrorType.NETWORK_UNAVAILABLE &&
                            it.error != RefreshErrorType.SERVER_TIMEOUT
                        ) {
                            failedUpdates.add(locationResult.location to shortMessage)
                        } else {
                            skippedUpdates.add(locationResult.location to shortMessage)
                        }
                    }
                    if (!locationResult.location.isUsable) {
                        // Report coordinate update errors only if we can’t re-use last known coordinates
                        updateCoordinatesErrors.forEach {
                            val shortMessage = it.getMessage(context, sourceManager)
                            failedUpdates.add(locationResult.location to shortMessage)
                        }
                    }
                    if (locationResult.location.isUsable && !locationResult.location.needsGeocodeRefresh) {
                        val coordinatesChanged = location.longitude != locationResult.location.longitude ||
                            location.latitude != locationResult.location.latitude
                        val skipNetworkWeather = OriginBackgroundSyncManager.shouldSkipNetworkWeatherFetch(
                            nowMs = nowMs,
                            lastWeatherMs = previousWeatherUpdateMs,
                            weatherInterval = settings.updateInterval,
                            coordinatesChanged = coordinatesChanged,
                            isAutoWork = isAutoWork
                        )
                        if (skipNetworkWeather && location.weather != null) {
                            if (hasLocationMetadataChanged(location, locationResult.location)) {
                                newUpdates.add(
                                    location to locationResult.location.copy(weather = location.weather)
                                )
                            }
                        } else {
                            if (!stampedWeatherTimestamp) {
                                settings.weatherUpdateLastTimestamp = nowMs
                                OriginBackgroundSyncManager.recordWeatherAttempt(context, nowMs)
                                stampedWeatherTimestamp = true
                            }
                            val ignoreCaching = SphericalUtil.computeDistanceBetween(
                                LatLng(locationResult.location.latitude, locationResult.location.longitude),
                                LatLng(location.latitude, location.longitude)
                            ) > RefreshHelper.CACHING_DISTANCE_LIMIT
                            val weatherResult = updateWeather(
                                locationResult.location,
                                coordinatesChanged,
                                ignoreCaching
                            )
                            newUpdates.add(
                                location to locationResult.location.copy(weather = weatherResult.weather)
                            )
                            weatherResult.errors.forEach {
                                failedUpdates.add(location to it.getMessage(context, sourceManager))
                            }
                        }
                    } else if (isAutoWork && previousWeatherUpdateMs <= 0L) {
                        OriginBackgroundSyncManager.recordWeatherAttempt(context, nowMs)
                    }
                } catch (e: Throwable) {
                    e.printStackTrace()
                    val errorMessage = if (e.message.isNullOrEmpty()) {
                        context.getString(RefreshErrorType.DATA_REFRESH_FAILED.shortMessage)
                    } else {
                        e.message
                    }
                    failedUpdates.add(location to errorMessage)
                }
                // }
            }
        }

        notifier.cancelProgressNotification()

        if (newUpdates.isNotEmpty()) {
            // We updated at least one location, so we need to reload location list and make some post-actions
            val locationList = locationRepository.getAllLocations().toMutableList()
            for (i in locationList.indices) {
                locationList[i] = locationList[i].copy(
                    weather = weatherRepository.getWeatherByLocationId(locationList[i].formattedId)
                )
            }

            // Update widgets and notification-widget
            refreshHelper.updateWidgetIfNecessary(context, locationList)
            refreshHelper.updateNotificationIfNecessary(context, locationList)

            // Update shortcuts
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N_MR1) {
                refreshHelper.refreshShortcuts(applicationContext, locationList)
            }

            val location = locationList[0]
            val indexOfFirstLocation = newUpdates.firstOrNull { it.first.formattedId == location.formattedId }

            // Send alert and precipitation for the first location
            if (indexOfFirstLocation != null) {
                Notifications.checkAndSendAlert(
                    applicationContext,
                    location,
                    locationsToUpdate.firstOrNull { it.formattedId == location.formattedId }?.weather
                )
                Notifications.checkAndSendPrecipitation(applicationContext, location)
            }

            refreshHelper.broadcastDataIfNecessary(
                context,
                locationList,
                newUpdates.map { it.first.formattedId }.toTypedArray()
            )

            // Inform main activity that we updated location
            newUpdates.forEach {
                EventBus.instance
                    .with(Location::class.java)
                    .postValue(it.second)
            }

            // Update live wallpaper
            refreshHelper.updateWallpaperIfNecessary(locationList)
        }

        if (failedUpdates.isNotEmpty()) {
            val errorUri = try {
                writeErrorFile(failedUpdates)?.getUriCompat(context)
            } catch (_: Exception) {
                null
            }
            notifier.showUpdateErrorNotification(
                failedUpdates.groupBy { it.first }.size,
                errorUri
            )
        }
        /*if (skippedUpdates.isNotEmpty()) {
            notifier.showUpdateSkippedNotification(skippedUpdates.size)
        }*/
    }

    /**
     * Updates the current location coordinates.
     *
     * @return errors if any
     */
    private suspend fun updateCoordinates(): List<RefreshError> {
        return refreshHelper.updateCurrentCoordinates(context, true)
    }

    /**
     * Updates the location with updated coordinates and reverse geocoding.
     *
     * @param location the location to update.
     * @return location updated.
     */
    private suspend fun updateLocation(location: Location): LocationResult {
        return refreshHelper.getLocation(context, location)
    }

    /**
     * Updates the weather for the given location and adds them to the database.
     *
     * @param location the location to update.
     * @return weather.
     */
    private suspend fun updateWeather(
        location: Location,
        coordinatesChanged: Boolean,
        ignoreCaching: Boolean,
    ): WeatherResult {
        return refreshHelper.getWeather(
            context,
            location,
            coordinatesChanged,
            ignoreCaching
        )
    }

    private suspend fun withUpdateNotification(
        updatingLocation: CopyOnWriteArrayList<Location>,
        completed: AtomicInteger,
        location: Location,
        block: suspend () -> Unit,
    ) {
        coroutineScope {
            ensureActive()

            updatingLocation.add(location)
            notifier.showProgressNotification(
                updatingLocation,
                completed.get(),
                locationsToUpdate.size
            )

            block()

            ensureActive()

            updatingLocation.remove(location)
            completed.getAndIncrement()
            notifier.showProgressNotification(
                updatingLocation,
                completed.get(),
                locationsToUpdate.size
            )
        }
    }

    /**
     * Writes basic file of update errors to cache dir.
     */
    private fun writeErrorFile(errors: List<Pair<Location, String?>>): File? {
        try {
            if (errors.isNotEmpty()) {
                val file = context.createFileInCacheLogsDir("breezyweather_update_errors.txt")
                file.bufferedWriter().use { out ->
                    out.write("Errors during refresh\n\n")
                    // Error file format:
                    // ! Location
                    //   - Error
                    errors.groupBy({ it.first }, { it.second }).forEach { (location, errors) ->
                        out.write("\n! ${location.getPlace(context, showCurrentPositionInPriority = true)}\n")
                        errors.forEach {
                            out.write("  - $it\n")
                        }
                    }
                }
                return file
            }
        } catch (_: Exception) {}
        return null
    }

    companion object {
        private const val TAG = "WeatherUpdate"
        private const val WORK_NAME_AUTO = "WeatherUpdate-auto"
        private const val WORK_NAME_AUTO_OPPORTUNISTIC = "WeatherUpdate-auto-opportunistic"
        private const val WORK_NAME_MANUAL = "WeatherUpdate-manual"

        /**
         * Key for location to update.
         */
        private const val KEY_LOCATION = "location"

        private const val MINUTES_PER_HOUR: Long = 60
        private const val BACKOFF_DELAY_MINUTES: Long = 10

        internal fun hasLocationMetadataChanged(before: Location, after: Location): Boolean {
            return before.latitude != after.latitude ||
                before.longitude != after.longitude ||
                before.timeZone.id != after.timeZone.id ||
                before.country != after.country ||
                before.countryCode != after.countryCode ||
                before.admin1 != after.admin1 ||
                before.admin2 != after.admin2 ||
                before.admin3 != after.admin3 ||
                before.admin4 != after.admin4 ||
                before.city != after.city ||
                before.cityId != after.cityId ||
                before.district != after.district ||
                before.customName != after.customName ||
                before.needsGeocodeRefresh != after.needsGeocodeRefresh ||
                before.copy(weather = null) != after.copy(weather = null)
        }

        fun cancelAllWorks(context: Context) {
            context.workManager.cancelAllWorkByTag(TAG)
            OriginBackgroundSyncManager.recordAppliedPeriodicSignature(context, null)
        }

        suspend fun ensureTaskScheduled(
            context: Context,
            hasCurrentLocation: Boolean = true,
        ) {
            val settings = SettingsManager.getInstance(context)
            val desiredSignature = OriginBackgroundSyncManager.computePeriodicSignature(
                weatherInterval = settings.updateInterval,
                locationInterval = settings.locationUpdateInterval,
                hasCurrentLocation = hasCurrentLocation,
                ignoreBatteryLow = settings.ignoreUpdatesWhenBatteryLow
            )
            val existingInfos = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                context.workManager.getWorkInfosForUniqueWork(WORK_NAME_AUTO).get()
            }
            val hasActiveWork = existingInfos.any {
                it.state == WorkInfo.State.ENQUEUED ||
                    it.state == WorkInfo.State.RUNNING ||
                    it.state == WorkInfo.State.BLOCKED
            }
            val lastAppliedSignature = OriginBackgroundSyncManager.getAppliedPeriodicSignature(context)
            if (OriginBackgroundSyncManager.shouldReschedulePeriodicWork(
                    desiredSignature = desiredSignature,
                    lastAppliedSignature = lastAppliedSignature,
                    hasActiveWork = hasActiveWork
                )
            ) {
                setupTask(context, hasCurrentLocation = hasCurrentLocation)
            }
        }

        fun setupTask(
            context: Context,
            hasCurrentLocation: Boolean = true,
        ) {
            val settings = SettingsManager.getInstance(context)
            val effectiveIntervalMinutes = OriginBackgroundSyncManager.computeEffectivePeriodicIntervalMinutes(
                weatherInterval = settings.updateInterval,
                locationInterval = settings.locationUpdateInterval,
                hasCurrentLocation = hasCurrentLocation
            )
            if (effectiveIntervalMinutes != null && effectiveIntervalMinutes >= 15L) {
                val constraints = Constraints(
                    requiredNetworkType = NetworkType.CONNECTED,
                    requiresBatteryNotLow = settings.ignoreUpdatesWhenBatteryLow
                )

                val request = PeriodicWorkRequestBuilder<WeatherUpdateJob>(
                    effectiveIntervalMinutes,
                    TimeUnit.MINUTES,
                    BACKOFF_DELAY_MINUTES,
                    TimeUnit.MINUTES
                )
                    .addTag(TAG)
                    .addTag(WORK_NAME_AUTO)
                    .setConstraints(constraints)
                    .setBackoffCriteria(BackoffPolicy.LINEAR, 10, TimeUnit.MINUTES)
                    .build()

                context.workManager.enqueueUniquePeriodicWork(
                    WORK_NAME_AUTO,
                    ExistingPeriodicWorkPolicy.UPDATE,
                    request
                )
                OriginBackgroundSyncManager.recordAppliedPeriodicSignature(
                    context,
                    "$effectiveIntervalMinutes:${settings.ignoreUpdatesWhenBatteryLow}"
                )
            } else {
                context.workManager.cancelUniqueWork(WORK_NAME_AUTO)
                OriginBackgroundSyncManager.recordAppliedPeriodicSignature(context, null)
            }
        }

        suspend fun startNow(
            context: Context,
            location: Location? = null,
        ): Boolean {
            val wm = context.workManager
            if (wm.isRunning(TAG)) {
                // Already running either as a scheduled or manual job
                return false
            }

            val inputData = workDataOf(
                KEY_LOCATION to location?.formattedId
            )
            val constraints = Constraints(
                requiredNetworkType = NetworkType.CONNECTED
            )
            val request = OneTimeWorkRequestBuilder<WeatherUpdateJob>()
                .addTag(TAG)
                .addTag(WORK_NAME_MANUAL)
                .setConstraints(constraints)
                .setBackoffCriteria(BackoffPolicy.LINEAR, BACKOFF_DELAY_MINUTES, TimeUnit.MINUTES)
                .setInputData(inputData)
                .build()
            wm.enqueueUniqueWork(WORK_NAME_MANUAL, ExistingWorkPolicy.KEEP, request)

            return true
        }

        suspend fun startOpportunisticAuto(context: Context): Boolean {
            val wm = context.workManager
            if (wm.isRunning(TAG)) {
                return false
            }

            val settings = SettingsManager.getInstance(context)
            val constraints = Constraints(
                requiredNetworkType = NetworkType.CONNECTED,
                requiresBatteryNotLow = settings.ignoreUpdatesWhenBatteryLow
            )
            val request = OneTimeWorkRequestBuilder<WeatherUpdateJob>()
                .addTag(TAG)
                .addTag(WORK_NAME_AUTO_OPPORTUNISTIC)
                .setConstraints(constraints)
                .setBackoffCriteria(BackoffPolicy.LINEAR, BACKOFF_DELAY_MINUTES, TimeUnit.MINUTES)
                .build()
            wm.enqueueUniqueWork(WORK_NAME_AUTO_OPPORTUNISTIC, ExistingWorkPolicy.KEEP, request)

            return true
        }

        suspend fun stop(context: Context) {
            val wm = context.workManager
            val workQuery = WorkQuery.Builder.fromTags(listOf(TAG))
                .addStates(listOf(WorkInfo.State.RUNNING))
                .build()
            val runningWorks = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                wm.getWorkInfos(workQuery).get()
            }
            // Should only return one work but just in case
            runningWorks.forEach {
                wm.cancelWorkById(it.id)

                // Re-enqueue cancelled scheduled work
                if (it.tags.contains(WORK_NAME_AUTO)) {
                    setupTask(context)
                }
            }
        }
    }
}
