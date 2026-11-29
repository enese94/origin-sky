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

package org.breezyweather.ui.search

import android.app.Application
import androidx.lifecycle.viewModelScope
import breezyweather.domain.location.model.Location
import breezyweather.domain.location.model.LocationAddressInfo
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.breezyweather.BreezyWeather
import org.breezyweather.common.activities.BreezyViewModel
import org.breezyweather.common.extensions.currentLocale
import org.breezyweather.common.extensions.launchIO
import org.breezyweather.common.source.LocationSearchSource
import org.breezyweather.common.utils.helpers.SnackbarHelper
import org.breezyweather.ui.main.utils.RefreshErrorType
import javax.inject.Inject

@HiltViewModel
class SearchViewModel @Inject constructor(
    application: Application?,
    repository: SearchActivityRepository,
) : BreezyViewModel(application!!) {
    private val _listResource = MutableStateFlow<Pair<List<Location>, LoadableLocationStatus>>(
        Pair(emptyList(), LoadableLocationStatus.SUCCESS)
    )
    val listResource = _listResource.asStateFlow()
    private val _locationSearchSource: MutableStateFlow<String> = MutableStateFlow(
        repository.lastSelectedLocationSearchSource
    )
    val locationSearchSource = _locationSearchSource.asStateFlow()
    private val _dialogLocationSearchSourceOpenState: MutableStateFlow<Boolean> = MutableStateFlow(false)
    val dialogLocationSearchSourceOpenState = _dialogLocationSearchSourceOpenState.asStateFlow()
    private val _selectedLocation: MutableStateFlow<Location?> = MutableStateFlow(null)
    val selectedLocation = _selectedLocation.asStateFlow()
    private val _dialogLocationSourcesOpenState: MutableStateFlow<Boolean> = MutableStateFlow(false)
    val dialogLocationSourcesOpenState = _dialogLocationSourcesOpenState.asStateFlow()
    private val _previewSheetOpenState: MutableStateFlow<Boolean> = MutableStateFlow(false)
    val previewSheetOpenState = _previewSheetOpenState.asStateFlow()
    private val _isPreviewLoading: MutableStateFlow<Boolean> = MutableStateFlow(false)
    val isPreviewLoading = _isPreviewLoading.asStateFlow()
    private val _previewError: MutableStateFlow<Boolean> = MutableStateFlow(false)
    val previewError = _previewError.asStateFlow()
    private val _isLoading: MutableStateFlow<Boolean> = MutableStateFlow(false)
    val isLoading = _isLoading.asStateFlow()
    private val mRepository: SearchActivityRepository = repository

    fun requestLocationList(str: String) {
        mRepository.cancel()
        mRepository.searchLocationList(
            getApplication(),
            str.trim(),
            locationSearchSource.value
        ) { result: Pair<List<LocationAddressInfo>?, RefreshErrorType?>?, _: Boolean ->
            result?.second?.let { msg ->
                msg.showDialogAction?.let { showDialogAction ->
                    SnackbarHelper.showSnackbar(
                        content = (getApplication() as Application).getString(msg.shortMessage),
                        action = (getApplication() as Application).getString(msg.actionButtonMessage)
                    ) {
                        BreezyWeather.instance.topActivity?.let { topActivity ->
                            showDialogAction(topActivity)
                        }
                    }
                } ?: SnackbarHelper.showSnackbar((getApplication() as Application).getString(msg.shortMessage))
                _listResource.value = Pair(emptyList(), LoadableLocationStatus.ERROR)
            } ?: run {
                result?.first?.let {
                    _listResource.value = Pair(
                        it.filter { locAddrInfo ->
                            locAddrInfo.longitude != null &&
                                locAddrInfo.latitude != null &&
                                (locAddrInfo.longitude != 0.0 || locAddrInfo.latitude != 0.0)
                        }
                            .map { locAddrInfo ->
                                Location().toLocationWithAddressInfo(
                                    (getApplication() as Application).currentLocale,
                                    locAddrInfo,
                                    overwriteCoordinates = true
                                )
                            }.filter { loc ->
                                loc.hasValidCountryCode
                            },
                        LoadableLocationStatus.SUCCESS
                    )
                } ?: run {
                    _listResource.value = Pair(emptyList(), LoadableLocationStatus.ERROR)
                }
            }
        }
        _listResource.value = Pair(emptyList(), LoadableLocationStatus.LOADING)
    }

    fun setEnabledSource(locSearchSource: String) {
        mRepository.lastSelectedLocationSearchSource = locSearchSource
        _locationSearchSource.value = locSearchSource
    }

    fun setSelectedLocation(
        location: Location,
        locationSearchSource: LocationSearchSource,
    ) {
        viewModelScope.launchIO {
            _isLoading.value = true
            val prepared = mRepository.getLocationWithAppliedPreference(
                mRepository.getLocationWithDisambiguatedCountryCode(location, locationSearchSource, getApplication()),
                getApplication()
            )
            _selectedLocation.value = prepared
            _isLoading.value = false
            _previewError.value = false
            _previewSheetOpenState.value = true
            fetchPreviewWeather(prepared)
        }
    }

    fun updatePreviewSourcesAndRefresh(updatedLocation: Location) {
        viewModelScope.launchIO {
            _selectedLocation.value = updatedLocation
            _previewError.value = false
            fetchPreviewWeather(updatedLocation)
        }
    }

    private suspend fun fetchPreviewWeather(location: Location) {
        _isPreviewLoading.value = true
        _previewError.value = false
        try {
            val (resolvedLoc, result) = mRepository.previewWeather(getApplication(), location)
            _selectedLocation.value = resolvedLoc
            _previewError.value = result.weather == null
        } catch (_: Throwable) {
            _previewError.value = true
        } finally {
            _isPreviewLoading.value = false
        }
    }

    fun openDialogLocationSourcesFromPreview() {
        _dialogLocationSourcesOpenState.value = true
    }

    fun closePreviewSheet() {
        _previewSheetOpenState.value = false
        _isPreviewLoading.value = false
        _previewError.value = false
    }

    fun openDialogLocationSearchSource() {
        _dialogLocationSearchSourceOpenState.value = true
    }

    fun closeDialogLocationSearchSource() {
        _dialogLocationSearchSourceOpenState.value = false
    }

    fun closeDialogLocationSources() {
        _dialogLocationSourcesOpenState.value = false
    }

    override fun onCleared() {
        super.onCleared()
        mRepository.cancel()
    }
}
