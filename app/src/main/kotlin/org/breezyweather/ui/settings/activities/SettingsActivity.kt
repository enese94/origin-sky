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

package org.breezyweather.ui.settings.activities

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import breezyweather.data.location.LocationRepository
import breezyweather.data.weather.WeatherRepository
import breezyweather.domain.location.model.Location
import breezyweather.domain.source.SourceFeature
import breezyweather.domain.weather.reference.WeatherCode
import com.google.accompanist.permissions.PermissionStatus
import com.google.accompanist.permissions.rememberMultiplePermissionsState
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.collections.immutable.toImmutableList
import kotlinx.coroutines.launch
import org.breezyweather.common.activities.BreezyActivity
import org.breezyweather.common.bus.EventBus
import org.breezyweather.common.extensions.hasPermission
import org.breezyweather.common.utils.helpers.IntentHelper
import org.breezyweather.common.utils.helpers.PermissionHelper
import org.breezyweather.domain.location.model.isDaylight
import org.breezyweather.domain.settings.SettingsChangedMessage
import org.breezyweather.domain.settings.SettingsManager
import org.breezyweather.sources.RefreshHelper
import org.breezyweather.sources.SourceManager
import org.breezyweather.ui.settings.compose.AppearanceSettingsScreen
import org.breezyweather.ui.settings.compose.BackgroundSettingsScreen
import org.breezyweather.ui.settings.compose.DebugSettingsScreen
import org.breezyweather.ui.settings.compose.LocationSettingsScreen
import org.breezyweather.ui.settings.compose.MainScreenSettingsScreen
import org.breezyweather.ui.settings.compose.ModulesSettingsScreen
import org.breezyweather.ui.settings.compose.NotificationsSettingsScreen
import org.breezyweather.ui.settings.compose.RootSettingsView
import org.breezyweather.ui.settings.compose.SettingsScreenRouter
import org.breezyweather.ui.settings.compose.UnitSettingsScreen
import org.breezyweather.ui.settings.compose.WeatherSourcesSettingsScreen
import org.breezyweather.ui.theme.ThemeManager
import org.breezyweather.ui.theme.originos.OriginSettingsTheme
import javax.inject.Inject

private const val PERMISSION_CODE_POST_NOTIFICATION = 0

@AndroidEntryPoint
class SettingsActivity : BreezyActivity() {

    @Inject lateinit var sourceManager: SourceManager

    @Inject lateinit var refreshHelper: RefreshHelper

    @Inject lateinit var locationRepository: LocationRepository

    @Inject lateinit var weatherRepository: WeatherRepository

    companion object {
        const val KEY_SETTINGS_ACTIVITY_START_DESTINATION =
            "SETTINGS_ACTIVITY_START_DESTINATION"
    }

    private val updateIntervalState = mutableStateOf(
        SettingsManager.getInstance(this).updateInterval
    )
    private val locationUpdateIntervalState = mutableStateOf(
        SettingsManager.getInstance(this).locationUpdateInterval
    )
    private val darkModeState = mutableStateOf(
        SettingsManager.getInstance(this).darkMode
    )
    private val dayNightModeForLocationsState = mutableStateOf(
        SettingsManager.getInstance(this).dayNightModeForLocations
    )
    private val originGlassStyleState = mutableStateOf(
        SettingsManager.getInstance(this).originGlassStyle
    )
    private val cardDisplayState = mutableStateOf(
        SettingsManager.getInstance(this).cardDisplayList
    )
    private val notificationEnabledState = mutableStateOf(
        SettingsManager.getInstance(this).isWidgetNotificationEnabled
    )
    private val todayForecastEnabledState = mutableStateOf(
        SettingsManager.getInstance(this).isTodayForecastEnabled
    )
    private val tomorrowForecastEnabledState = mutableStateOf(
        SettingsManager.getInstance(this).isTomorrowForecastEnabled
    )

    private var requestPostNotificationPermissionSucceedCallback: (() -> Unit)? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        setContent {
            var liveLocation by remember { mutableStateOf<Location?>(null) }
            LaunchedEffect(Unit) {
                val firstLocation = locationRepository.getFirstLocation(withParameters = false)
                val firstWeather = firstLocation?.let {
                    weatherRepository.getWeatherByLocationId(
                        locationFormattedId = it.formattedId,
                        withDaily = true,
                        withHourly = false,
                        withMinutely = false,
                        withAlerts = false,
                        withNormals = false
                    )
                }
                liveLocation = firstLocation?.copy(weather = firstWeather)
            }
            val systemDark = isSystemInDarkTheme()
            val currentDarkMode = darkModeState.value
            val currentDayNightMode = dayNightModeForLocationsState.value
            val hasWeather = liveLocation?.weather != null
            val weatherCode = liveLocation?.weather?.current?.weatherCode
                ?: liveLocation?.weather?.today?.day?.weatherCode
                ?: WeatherCode.PARTLY_CLOUDY
            val isDaylight = if (hasWeather) liveLocation!!.isDaylight else false
            val darkTheme = remember(liveLocation, currentDarkMode, currentDayNightMode, systemDark) {
                if (liveLocation != null) {
                    !ThemeManager.isLightTheme(this@SettingsActivity, liveLocation)
                } else {
                    systemDark
                }
            }
            OriginSettingsTheme(
                weatherCode = weatherCode,
                isDaylight = isDaylight,
                darkTheme = darkTheme
            ) {
                ContentView()
            }
        }

        EventBus.instance.with(SettingsChangedMessage::class.java).observeAutoRemove(this) {
            val settings = SettingsManager.getInstance(this)
            val darkMode = settings.darkMode
            if (darkModeState.value != darkMode) {
                darkModeState.value = darkMode
            }

            val dayNightModeForLocations = settings.dayNightModeForLocations
            if (dayNightModeForLocationsState.value != dayNightModeForLocations) {
                dayNightModeForLocationsState.value = dayNightModeForLocations
            }

            val originGlassStyle = settings.originGlassStyle
            if (originGlassStyleState.value != originGlassStyle) {
                originGlassStyleState.value = originGlassStyle
            }

            val updateInterval = settings.updateInterval
            if (updateIntervalState.value != updateInterval) {
                updateIntervalState.value = updateInterval
            }

            val locationUpdateInterval = settings.locationUpdateInterval
            if (locationUpdateIntervalState.value != locationUpdateInterval) {
                locationUpdateIntervalState.value = locationUpdateInterval
            }

            val cardDisplayList = settings.cardDisplayList
            if (cardDisplayState.value != cardDisplayList) {
                cardDisplayState.value = cardDisplayList
            }

            val notificationEnabled = settings.isWidgetNotificationEnabled
            if (notificationEnabledState.value != notificationEnabled) {
                notificationEnabledState.value = notificationEnabled
            }

            val todayForecastEnabled = settings.isTodayForecastEnabled
            if (todayForecastEnabledState.value != todayForecastEnabled) {
                todayForecastEnabledState.value = todayForecastEnabled
            }

            val tomorrowForecastEnabled = settings.isTomorrowForecastEnabled
            if (tomorrowForecastEnabledState.value != tomorrowForecastEnabled) {
                tomorrowForecastEnabledState.value = tomorrowForecastEnabled
            }
        }
    }

    override fun onRequestPermissionsResult(
        requestCode: Int,
        permissions: Array<out String>,
        grantResults: IntArray,
    ) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)

        if (requestCode == PERMISSION_CODE_POST_NOTIFICATION) {
            if (grantResults.count { it == PackageManager.PERMISSION_GRANTED } == grantResults.size) {
                // all granted.
                requestPostNotificationPermissionSucceedCallback?.let { it() }
                requestPostNotificationPermissionSucceedCallback = null
            }
            return
        }
    }

    @Composable
    private fun ContentView() {
        val scope = rememberCoroutineScope()
        val navController = rememberNavController()
        val onBack = remember { { onBackPressedDispatcher.onBackPressed() } }
        val onNavigateTo = remember(navController) { { route: String -> navController.navigate(route) } }
        val updateWidgetIfNecessary: (Context) -> Unit = remember(scope, refreshHelper) {
            { context ->
                scope.launch {
                    refreshHelper.updateWidgetIfNecessary(context)
                }
            }
        }
        val updateNotificationIfNecessary: (Context) -> Unit = remember(scope, refreshHelper) {
            { context ->
                scope.launch {
                    refreshHelper.updateNotificationIfNecessary(context)
                }
            }
        }
        val broadcastDataIfNecessary: (Context, String) -> Unit = remember(scope, refreshHelper) {
            { context, sourceId ->
                scope.launch {
                    refreshHelper.broadcastDataIfNecessary(context, sourceId)
                }
            }
        }
        val postNotificationPermissionEnsurer: (() -> Unit) -> Unit = remember {
            { callback -> postNotificationPermission(callback) }
        }
        val startDestination = remember(intent) {
            intent.getStringExtra(KEY_SETTINGS_ACTIVITY_START_DESTINATION)
                ?: SettingsScreenRouter.Root.route
        }

        val notificationPermissionState = rememberMultiplePermissionsState(
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                listOf(Manifest.permission.POST_NOTIFICATIONS)
            } else {
                // permission not needed
                emptyList()
            }
        )
        val hasNotificationPermission = notificationPermissionState.permissions.isEmpty() ||
            notificationPermissionState.permissions[0].status == PermissionStatus.Granted

        // Disable notification settings when notification permission is not granted. This prevents jobs from trying to
        // still post a notification.
        LaunchedEffect(hasNotificationPermission) {
            if (notificationPermissionState.permissions.isNotEmpty()) {
                if (notificationPermissionState.permissions[0].status != PermissionStatus.Granted) {
                    SettingsManager.getInstance(this@SettingsActivity).apply {
                        if (isTodayForecastEnabled) isTodayForecastEnabled = false
                        if (isTomorrowForecastEnabled) isTomorrowForecastEnabled = false
                    }
                } else {
                    // Ensure the notification widget is shown again when the notification permission is granted.
                    scope.launch { refreshHelper.updateNotificationIfNecessary(this@SettingsActivity) }
                }
            }
        }

        NavHost(
            navController = navController,
            startDestination = startDestination
        ) {
            composable(SettingsScreenRouter.Root.route) {
                RootSettingsView(
                    onNavigateTo = onNavigateTo,
                    onNavigateBack = onBack
                )
            }
            composable(SettingsScreenRouter.BackgroundUpdates.route) {
                BackgroundSettingsScreen(
                    context = this@SettingsActivity,
                    onNavigateBack = onBack,
                    updateInterval = updateIntervalState.value,
                    locationUpdateInterval = locationUpdateIntervalState.value
                )
            }
            composable(SettingsScreenRouter.Appearance.route) {
                AppearanceSettingsScreen(
                    context = this@SettingsActivity,
                    onNavigateTo = onNavigateTo,
                    onNavigateBack = onBack,
                    darkMode = darkModeState.value,
                    originGlassStyle = originGlassStyleState.value,
                    updateWidgetIfNecessary = updateWidgetIfNecessary
                )
            }
            composable(SettingsScreenRouter.Unit.route) {
                UnitSettingsScreen(
                    context = this@SettingsActivity,
                    onNavigateBack = onBack,
                    updateWidgetIfNecessary = updateWidgetIfNecessary,
                    updateNotificationIfNecessary = updateNotificationIfNecessary
                )
            }
            composable(SettingsScreenRouter.MainScreen.route) {
                val cardDisplays = remember(cardDisplayState.value) {
                    cardDisplayState.value.toImmutableList()
                }
                MainScreenSettingsScreen(
                    context = this@SettingsActivity,
                    onNavigateBack = onBack,
                    cardDisplayList = cardDisplays,
                    updateWidgetIfNecessary = updateWidgetIfNecessary
                )
            }
            composable(SettingsScreenRouter.Notifications.route) {
                NotificationsSettingsScreen(
                    context = this@SettingsActivity,
                    onNavigateBack = onBack,
                    hasNotificationPermission = hasNotificationPermission,
                    postNotificationPermissionEnsurer = postNotificationPermissionEnsurer,
                    todayForecastEnabled = todayForecastEnabledState.value,
                    tomorrowForecastEnabled = tomorrowForecastEnabledState.value
                )
            }
            composable(SettingsScreenRouter.Widgets.route) {
                val broadcastSources = remember(sourceManager) { sourceManager.getBroadcastSources() }
                ModulesSettingsScreen(
                    context = this@SettingsActivity,
                    onNavigateBack = onBack,
                    hasNotificationPermission = hasNotificationPermission,
                    notificationEnabled = notificationEnabledState.value,
                    postNotificationPermissionEnsurer = postNotificationPermissionEnsurer,
                    updateWidgetIfNecessary = updateWidgetIfNecessary,
                    updateNotificationIfNecessary = updateNotificationIfNecessary,
                    broadcastDataIfNecessary = broadcastDataIfNecessary,
                    broadcastSources = broadcastSources
                )
            }
            composable(SettingsScreenRouter.Location.route) {
                val locationSources = remember(sourceManager) { sourceManager.getLocationSources() }
                LocationSettingsScreen(
                    context = this@SettingsActivity,
                    onNavigateBack = onBack,
                    locationSources = locationSources,
                    locationUpdateInterval = locationUpdateIntervalState.value
                )
            }
            composable(SettingsScreenRouter.WeatherProviders.route) {
                val worldwideSources = remember(sourceManager) {
                    sourceManager.getSupportedFeatureSources(SourceFeature.FORECAST, Location())
                }
                val configurableSources = remember(sourceManager) {
                    sourceManager.getConfigurableSources()
                }
                WeatherSourcesSettingsScreen(
                    context = this@SettingsActivity,
                    onNavigateBack = onBack,
                    worldwideSources = worldwideSources,
                    configurableSources = configurableSources
                )
            }
            composable(SettingsScreenRouter.Debug.route) {
                DebugSettingsScreen(
                    context = this@SettingsActivity,
                    onNavigateBack = onBack,
                    hasNotificationPermission = hasNotificationPermission,
                    postNotificationPermissionEnsurer = postNotificationPermissionEnsurer
                )
            }
        }
    }

    private fun postNotificationPermission(
        succeedCallback: () -> Unit,
    ) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            !this.hasPermission(Manifest.permission.POST_NOTIFICATIONS)
        ) {
            requestPostNotificationPermissionSucceedCallback = succeedCallback

            PermissionHelper.requestPermissionWithFallback(
                activity = this,
                permission = Manifest.permission.POST_NOTIFICATIONS,
                requestCode = PERMISSION_CODE_POST_NOTIFICATION,
                fallback = { IntentHelper.startNotificationSettingsActivity(this) }
            )
        } else {
            succeedCallback()
        }
    }

    /*@Preview
    @Composable
    private fun DefaultPreview() {
        BreezyWeatherTheme {
            ContentView()
        }
    }*/
}
