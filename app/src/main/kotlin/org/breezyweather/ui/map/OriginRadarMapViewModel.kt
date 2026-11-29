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

package org.breezyweather.ui.map

import androidx.compose.ui.graphics.ImageBitmap
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import breezyweather.data.location.LocationRepository
import breezyweather.data.weather.WeatherRepository
import breezyweather.domain.location.model.Location
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

enum class WeatherMapLayer {
    PRECIPITATION,
    TEMPERATURE,
    WIND,
    AIR_QUALITY,
}

data class OriginRadarMapUiState(
    val locations: List<Location> = emptyList(),
    val selectedLocation: Location? = null,
    val selectedLayer: WeatherMapLayer = WeatherMapLayer.PRECIPITATION,
    val radarFrames: List<RadarFrameItem> = emptyList(),
    val activeFrameIndex: Int = 0,
    val isLoadingFrames: Boolean = true,
    val framesUnavailable: Boolean = false,
)

@HiltViewModel
class OriginRadarMapViewModel @Inject constructor(
    private val locationRepository: LocationRepository,
    private val weatherRepository: WeatherRepository,
    private val radarTileRepository: RadarTileRepository,
    savedStateHandle: SavedStateHandle,
) : ViewModel() {

    private val initialFormattedId: String? = savedStateHandle.get<String>(OriginRadarMapActivity.KEY_FORMATTED_ID)

    private val _uiState = MutableStateFlow(OriginRadarMapUiState())
    val uiState: StateFlow<OriginRadarMapUiState> = _uiState.asStateFlow()

    init {
        loadLocations()
        loadRadarFrames()
    }

    private fun loadLocations() {
        viewModelScope.launch {
            val allLocations = locationRepository.getAllLocations().map { loc ->
                loc.copy(weather = weatherRepository.getWeatherByLocationId(loc.formattedId))
            }
            val selected = allLocations.firstOrNull { it.formattedId == initialFormattedId }
                ?: allLocations.firstOrNull()
            _uiState.value = _uiState.value.copy(
                locations = allLocations,
                selectedLocation = selected
            )
        }
    }

    fun loadRadarFrames() {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isLoadingFrames = true, framesUnavailable = false)
            val frames = radarTileRepository.fetchRadarFrames()
            val defaultIdx = frames.indexOfLast { !it.isForecast }.let { if (it >= 0) it else 0 }
            _uiState.value = _uiState.value.copy(
                radarFrames = frames,
                activeFrameIndex = defaultIdx,
                isLoadingFrames = false,
                framesUnavailable = frames.isEmpty()
            )
        }
    }

    fun selectLayer(layer: WeatherMapLayer) {
        _uiState.value = _uiState.value.copy(selectedLayer = layer)
    }

    fun selectLocation(location: Location) {
        _uiState.value = _uiState.value.copy(selectedLocation = location)
    }

    fun setActiveFrameIndex(index: Int) {
        val frames = _uiState.value.radarFrames
        if (frames.isEmpty()) return
        _uiState.value = _uiState.value.copy(
            activeFrameIndex = index.coerceIn(0, frames.lastIndex)
        )
    }

    suspend fun loadTile(url: String): ImageBitmap? = radarTileRepository.fetchTile(url)
}
