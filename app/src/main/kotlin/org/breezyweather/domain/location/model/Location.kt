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

package org.breezyweather.domain.location.model

import android.content.Context
import breezyweather.domain.location.model.Location
import breezyweather.domain.location.model.Location.Companion.CLOSE_DISTANCE
import breezyweather.domain.source.SourceFeature
import com.google.maps.android.SphericalUtil
import com.google.maps.android.model.LatLng
import org.breezyweather.BuildConfig
import org.breezyweather.R
import org.breezyweather.common.source.ConfigurableSource
import org.breezyweather.common.source.NonFreeNetSource
import org.breezyweather.common.source.RemovedSource
import org.breezyweather.domain.weather.model.getRiseProgress
import org.breezyweather.sources.SourceManager

fun Location.getPlace(context: Context, showCurrentPositionInPriority: Boolean = false): String {
    if (showCurrentPositionInPriority && isCurrentPosition) {
        return context.getString(R.string.location_current)
    }
    if (!customName.isNullOrEmpty()) {
        return customName!!
    }
    if (cityAndDistrict.isNotEmpty()) {
        return cityAndDistrict
    }
    if (cityAndDistrict.isEmpty() && isCurrentPosition) {
        return context.getString(R.string.location_current)
    }
    return "$latitude, $longitude"
}

val Location.isDaylight: Boolean
    get() {
        val sunRiseProgress = getRiseProgress(
            astro = this.weather?.today?.sun,
            location = this
        )
        return 0 < sunRiseProgress && sunRiseProgress < 1
    }

fun Location.applyDefaultPreset(sourceManager: SourceManager): Location {
    val forecastSource = sourceManager.getBestSourceForFeatureOrDefault(this, SourceFeature.FORECAST)!!.id

    return copy(
        forecastSource = forecastSource,
        currentSource = sourceManager.getBestSourceForFeature(this, SourceFeature.CURRENT)?.id
            ?: sourceManager.getDefaultSourceForFeature(this, SourceFeature.CURRENT)?.id?.let {
                // If current source is the default (Open-Meteo), let it be null to fallback to forecast,
                // instead of using Open-Meteo "forecast" as current, which would make it inconsistent
                if (it != forecastSource) null else it
            },
        airQualitySource = sourceManager.getBestSourceForFeatureOrDefault(this, SourceFeature.AIR_QUALITY)?.id,
        pollenSource = sourceManager.getBestSourceForFeatureOrDefault(this, SourceFeature.POLLEN)?.id,
        minutelySource = sourceManager.getBestSourceForFeatureOrDefault(this, SourceFeature.MINUTELY)?.id,
        alertSource = sourceManager.getBestSourceForFeatureOrDefault(this, SourceFeature.ALERT)?.id,
        normalsSource = sourceManager.getBestSourceForFeatureOrDefault(this, SourceFeature.NORMALS)?.id,
        reverseGeocodingSource = sourceManager
            .getBestSourceForFeatureOrDefault(this, SourceFeature.REVERSE_GEOCODING)?.id
    )
}

/**
 * Replaces or clears secondary weather sources that are no longer supported by their assigned provider
 * (for example, after switching an AccuWeather key to the Developer portal).
 */
fun Location.sanitizeUnsupportedSecondarySources(sourceManager: SourceManager): Location {
    fun resolveSecondarySource(sourceId: String?, feature: SourceFeature): String? {
        if (sourceId.isNullOrEmpty()) return sourceId
        val service = sourceManager.getWeatherSource(sourceId) ?: return sourceId
        if (service is RemovedSource) return sourceId
        if (service.supportedFeatures.containsKey(feature) &&
            service.isFeatureSupportedForLocation(this, feature)
        ) {
            return sourceId
        }
        val fallback = sourceManager.getBestSourceForFeatureOrDefault(this, feature)
            ?.takeIf { candidate ->
                candidate.id != sourceId &&
                    candidate.supportedFeatures.containsKey(feature) &&
                    candidate.isFeatureSupportedForLocation(this, feature) &&
                    (candidate !is ConfigurableSource || candidate.isConfigured) &&
                    (BuildConfig.FLAVOR != "freenet" || candidate !is NonFreeNetSource)
            }
            ?.id
        return if (feature == SourceFeature.CURRENT && fallback == forecastSource) {
            null
        } else {
            fallback
        }
    }

    val sanitizedCurrent = resolveSecondarySource(currentSource, SourceFeature.CURRENT)
    val sanitizedAirQuality = resolveSecondarySource(airQualitySource, SourceFeature.AIR_QUALITY)
    val sanitizedPollen = resolveSecondarySource(pollenSource, SourceFeature.POLLEN)
    val sanitizedMinutely = resolveSecondarySource(minutelySource, SourceFeature.MINUTELY)
    val sanitizedAlert = resolveSecondarySource(alertSource, SourceFeature.ALERT)
    val sanitizedNormals = resolveSecondarySource(normalsSource, SourceFeature.NORMALS)

    return if (
        sanitizedCurrent == currentSource &&
        sanitizedAirQuality == airQualitySource &&
        sanitizedPollen == pollenSource &&
        sanitizedMinutely == minutelySource &&
        sanitizedAlert == alertSource &&
        sanitizedNormals == normalsSource
    ) {
        this
    } else {
        copy(
            currentSource = sanitizedCurrent,
            airQualitySource = sanitizedAirQuality,
            pollenSource = sanitizedPollen,
            minutelySource = sanitizedMinutely,
            alertSource = sanitizedAlert,
            normalsSource = sanitizedNormals
        )
    }
}

fun Location.isCloseTo(location: Location): Boolean {
    return cityId == location.cityId ||
        SphericalUtil.computeDistanceBetween(
            LatLng(location.latitude, location.longitude),
            LatLng(latitude, longitude)
        ) < CLOSE_DISTANCE
}
