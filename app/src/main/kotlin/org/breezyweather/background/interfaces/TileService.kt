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

package org.breezyweather.background.interfaces

import android.annotation.SuppressLint
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import android.service.quicksettings.Tile
import android.service.quicksettings.TileService
import androidx.annotation.RequiresApi
import breezyweather.data.location.LocationRepository
import breezyweather.data.weather.WeatherRepository
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import org.breezyweather.common.extensions.formatMeasure
import org.breezyweather.domain.location.model.isDaylight
import org.breezyweather.domain.settings.SettingsManager
import org.breezyweather.ui.main.MainActivity
import org.breezyweather.ui.theme.resource.ResourceHelper
import org.breezyweather.ui.theme.resource.ResourcesProviderFactory
import javax.inject.Inject
import kotlin.coroutines.CoroutineContext

/**
 * Tile service.
 */
@AndroidEntryPoint
class TileService : TileService(), CoroutineScope {

    private val serviceJob = SupervisorJob()
    private var refreshJob: Job? = null

    override val coroutineContext: CoroutineContext
        get() = serviceJob + Dispatchers.IO

    @Inject
    lateinit var locationRepository: LocationRepository

    @Inject
    lateinit var weatherRepository: WeatherRepository

    override fun onTileAdded() {
        refreshTile(this, qsTile)
    }

    override fun onTileRemoved() {
        refreshJob?.cancel()
    }

    override fun onStartListening() {
        refreshTile(this, qsTile)
    }

    override fun onStopListening() {
        refreshJob?.cancel()
    }

    override fun onDestroy() {
        serviceJob.cancel()
        super.onDestroy()
    }

    @SuppressLint("StartActivityAndCollapseDeprecated")
    override fun onClick() {
        val intent = Intent(MainActivity.ACTION_MAIN)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            .addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            this.startActivityAndCollapse(
                PendingIntent.getActivity(this, 0, intent, PendingIntent.FLAG_IMMUTABLE)
            )
        } else {
            @Suppress("DEPRECATION")
            this.startActivityAndCollapse(intent)
        }
    }

    private fun refreshTile(context: Context, tile: Tile?) {
        if (tile == null) return
        refreshJob?.cancel()
        refreshJob = launch {
            try {
                val location = locationRepository.getFirstLocation(withParameters = false) ?: return@launch
                val locationRefreshed = location.copy(
                    weather = weatherRepository.getWeatherByLocationId(
                        location.formattedId,
                        withDaily = true, // isDaylight
                        withHourly = false,
                        withMinutely = false,
                        withAlerts = false,
                        withNormals = false
                    )
                )
                locationRefreshed.weather?.current?.let { current ->
                    val settings = SettingsManager.getInstance(context)
                    tile.apply {
                        current.weatherCode?.let {
                            icon = ResourceHelper.getMinimalIcon(
                                ResourcesProviderFactory.newInstance,
                                it,
                                locationRefreshed.isDaylight
                            )
                        }
                        label = current.temperature?.temperature?.formatMeasure(
                            context,
                            settings.getTemperatureUnit(context)
                        )
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                            subtitle = current.weatherText
                        }
                        state = Tile.STATE_ACTIVE
                    }
                    tile.updateTile()
                }
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                // Ignore transient errors if tile is torn down mid-query
            }
        }
    }
}
