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

package org.breezyweather.sources.android

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.location.Location
import android.location.LocationManager
import android.os.Build
import android.os.Looper
import androidx.core.location.LocationListenerCompat
import androidx.core.location.LocationManagerCompat
import androidx.core.location.LocationRequestCompat
import io.reactivex.rxjava3.core.Observable
import kotlinx.coroutines.delay
import kotlinx.coroutines.rx3.rxObservable
import org.breezyweather.common.exceptions.LocationAccessOffException
import org.breezyweather.common.exceptions.LocationException
import org.breezyweather.common.source.LocationPositionWrapper
import org.breezyweather.common.source.LocationSource
import org.breezyweather.common.utils.helpers.LogHelper
import java.util.concurrent.atomic.AtomicBoolean
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds

@SuppressLint("MissingPermission")
@Singleton
class AndroidLocationService @Inject constructor() : LocationSource {

    override val id = "native"
    override val name = "Android"

    private fun bestProvider(locationManager: LocationManager): String = when {
        Build.VERSION.SDK_INT >= Build.VERSION_CODES.S &&
            locationManager.allProviders.contains(LocationManager.FUSED_PROVIDER) -> LocationManager.FUSED_PROVIDER
        locationManager.allProviders.contains(LocationManager.NETWORK_PROVIDER) -> LocationManager.NETWORK_PROVIDER
        locationManager.allProviders.contains(LocationManager.GPS_PROVIDER) -> LocationManager.GPS_PROVIDER
        else -> LocationManager.PASSIVE_PROVIDER
    }

    override fun requestLocation(context: Context): Observable<LocationPositionWrapper> {
        if (!hasPermissions(context)) {
            LogHelper.log(msg = "Location permissions missing")
            throw LocationException()
        }

        val locationManager = context.applicationContext.getSystemService(Context.LOCATION_SERVICE) as LocationManager

        if (!LocationManagerCompat.isLocationEnabled(locationManager)) {
            LogHelper.log(msg = "Location service not enabled")
            throw LocationAccessOffException()
        }

        return rxObservable {
            // Fast battery-safe cache check: reuse recent (< 5 min, <= 1500m) system fix
            getLastKnownLocation(locationManager)?.let { cached ->
                val ageMs = System.currentTimeMillis() - cached.time
                val accurateEnough = !cached.hasAccuracy() || cached.accuracy <= 1500f
                if (ageMs in 0..FRESH_CACHE_MILLIS && accurateEnough) {
                    send(LocationPositionWrapper(longitude = cached.longitude, latitude = cached.latitude))
                    return@rxObservable
                }
            }

            val delivered = AtomicBoolean(false)
            lateinit var listener: LocationListenerCompat
            listener = LocationListenerCompat { location ->
                if (!delivered.compareAndSet(false, true)) return@LocationListenerCompat
                clearLocationUpdates(locationManager, listener)
                val result = trySend(LocationPositionWrapper(longitude = location.longitude, latitude = location.latitude))
                if (!result.isSuccess) {
                    close(LocationException())
                }
            }

            try {
                try {
                    LocationManagerCompat.requestLocationUpdates(
                        locationManager,
                        bestProvider(locationManager),
                        LocationRequestCompat.Builder(1000).apply {
                            setQuality(LocationRequestCompat.QUALITY_BALANCED_POWER_ACCURACY)
                        }.build(),
                        listener,
                        Looper.getMainLooper()
                    )
                } catch (e: SecurityException) {
                    getLastKnownLocation(locationManager)?.let { cached ->
                        send(LocationPositionWrapper(longitude = cached.longitude, latitude = cached.latitude))
                        return@rxObservable
                    }
                    throw e
                }
                delay(TIMEOUT_MILLIS)

                if (!delivered.get()) {
                    // Fall back to the last known location if it failed to find the location in the given time frame
                    clearLocationUpdates(locationManager, listener)
                    getLastKnownLocation(locationManager)?.let {
                        send(LocationPositionWrapper(longitude = it.longitude, latitude = it.latitude))
                    } ?: run {
                        // Actually it’s a timeout, but it is more reasonable to say it failed to find location
                        throw LocationException()
                    }
                }
            } finally {
                clearLocationUpdates(locationManager, listener)
            }
        }
    }

    private fun clearLocationUpdates(
        locationManager: LocationManager,
        listener: LocationListenerCompat,
    ) {
        locationManager.removeUpdates(listener)
    }

    override val permissions: Array<String>
        get() = arrayOf(
            Manifest.permission.ACCESS_COARSE_LOCATION,
            Manifest.permission.ACCESS_FINE_LOCATION
        )

    companion object {
        private val TIMEOUT_MILLIS = 10.seconds.inWholeMilliseconds
        private val FRESH_CACHE_MILLIS = 5.minutes.inWholeMilliseconds

        private fun getLastKnownLocation(
            locationManager: LocationManager,
        ): Location? {
            val lastKnownFused = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                locationManager.getLastKnownLocation(LocationManager.FUSED_PROVIDER)
            } else {
                null
            }
            return lastKnownFused
                ?: locationManager.getLastKnownLocation(LocationManager.NETWORK_PROVIDER)
                ?: locationManager.getLastKnownLocation(LocationManager.GPS_PROVIDER)
                ?: locationManager.getLastKnownLocation(LocationManager.PASSIVE_PROVIDER)
        }
    }
}
