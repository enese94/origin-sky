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

import android.graphics.BitmapFactory
import android.util.LruCache
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import okhttp3.Call
import okhttp3.Callback
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.Response
import org.breezyweather.BreezyWeather
import org.breezyweather.BuildConfig
import java.io.IOException
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException
import kotlin.math.PI
import kotlin.math.atan
import kotlin.math.cos
import kotlin.math.ln
import kotlin.math.pow
import kotlin.math.sinh
import kotlin.math.tan

@Serializable
data class RainViewerResponse(
    val host: String = "https://tilecache.rainviewer.com",
    val radar: RainViewerRadar? = null,
)

@Serializable
data class RainViewerRadar(
    val past: List<RainViewerFrame> = emptyList(),
    val nowcast: List<RainViewerFrame> = emptyList(),
)

@Serializable
data class RainViewerFrame(
    val time: Long,
    val path: String,
)

data class RadarFrameItem(
    val timeSeconds: Long,
    val path: String,
    val isForecast: Boolean,
)

@Singleton
class RadarTileRepository @Inject constructor(
    private val okHttpClient: OkHttpClient,
) {
    private val json = Json {
        ignoreUnknownKeys = true
        isLenient = true
    }

    private val tileCache = LruCache<String, ImageBitmap>(96)

    suspend fun fetchRadarFrames(): List<RadarFrameItem> = withContext(Dispatchers.IO) {
        try {
            val request = Request.Builder()
                .url("https://api.rainviewer.com/public/weather-maps.json")
                .header("User-Agent", resolveUserAgent())
                .build()
            okHttpClient.newCall(request).await().use { response ->
                if (!response.isSuccessful) return@withContext emptyList()
                val body = response.body.string()
                val parsed = json.decodeFromString<RainViewerResponse>(body)
                val host = parsed.host.trimEnd('/')
                val pastFrames = parsed.radar?.past.orEmpty().map {
                    RadarFrameItem(
                        timeSeconds = it.time,
                        path = "$host${it.path}",
                        isForecast = false
                    )
                }
                val forecastFrames = parsed.radar?.nowcast.orEmpty().map {
                    RadarFrameItem(
                        timeSeconds = it.time,
                        path = "$host${it.path}",
                        isForecast = true
                    )
                }
                (pastFrames + forecastFrames)
            }
        } catch (e: CancellationException) {
            throw e
        } catch (_: Throwable) {
            emptyList()
        }
    }

    suspend fun fetchTile(url: String): ImageBitmap? {
        tileCache.get(url)?.let { return it }
        return withContext(Dispatchers.IO) {
            try {
                val request = Request.Builder()
                    .url(url)
                    .header("User-Agent", resolveUserAgent())
                    .build()
                okHttpClient.newCall(request).await().use { response ->
                    if (!response.isSuccessful) return@withContext null
                    val bytes = response.body.bytes()
                    val bmp = BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
                        ?.asImageBitmap()
                        ?: return@withContext null
                    tileCache.put(url, bmp)
                    bmp
                }
            } catch (e: CancellationException) {
                throw e
            } catch (_: Throwable) {
                null
            }
        }
    }

    fun clearCache() {
        tileCache.evictAll()
    }

    companion object {
        internal fun resolveUserAgent(): String {
            return runCatching { BreezyWeather.instance.userAgent }
                .getOrNull()
                ?.takeIf { it.isNotBlank() }
                ?: "OriginSky/${BuildConfig.VERSION_NAME} (${BuildConfig.REPORT_ISSUE})"
        }

        private suspend fun Call.await(): Response = suspendCancellableCoroutine { continuation ->
            continuation.invokeOnCancellation {
                cancel()
            }
            enqueue(
                object : Callback {
                    override fun onResponse(call: Call, response: Response) {
                        continuation.resume(response)
                    }

                    override fun onFailure(call: Call, e: IOException) {
                        if (continuation.isCancelled) return
                        continuation.resumeWithException(e)
                    }
                }
            )
        }

        fun baseMapTileUrl(z: Int, x: Int, y: Int, darkStyle: Boolean): String {
            return "https://tile.openstreetmap.org/$z/$x/$y.png"
        }

        fun radarTileUrl(frameBaseUrl: String, z: Int, x: Int, y: Int): String {
            return "$frameBaseUrl/256/$z/$x/$y/2/1_1.png"
        }

        fun lonToTileX(lon: Double, zoom: Int): Double {
            val n = 2.0.pow(zoom.toDouble())
            return ((lon + 180.0) / 360.0) * n
        }

        fun latToTileY(lat: Double, zoom: Int): Double {
            val clampedLat = lat.coerceIn(-85.0511, 85.0511)
            val latRad = Math.toRadians(clampedLat)
            val n = 2.0.pow(zoom.toDouble())
            return (1.0 - ln(tan(latRad) + 1.0 / cos(latRad)) / PI) / 2.0 * n
        }

        fun tileXToLon(x: Double, zoom: Int): Double {
            val n = 2.0.pow(zoom.toDouble())
            return (x / n) * 360.0 - 180.0
        }

        fun tileYToLat(y: Double, zoom: Int): Double {
            val n = 2.0.pow(zoom.toDouble())
            val latRad = atan(sinh(PI * (1.0 - 2.0 * y / n)))
            return Math.toDegrees(latRad)
        }
    }
}

internal class RadarTileLruTracker(
    private val maxEntries: Int = MAX_UI_LOADED_TILES,
) {
    init {
        require(maxEntries > 0) { "maxEntries must be positive" }
    }

    private val accessOrder = LinkedHashMap<String, Unit>(maxEntries + 1, 0.75f, true)

    fun touch(key: String) {
        if (accessOrder.containsKey(key)) {
            accessOrder[key]
        }
    }

    fun recordInsert(key: String): List<String> {
        accessOrder[key] = Unit
        if (accessOrder.size <= maxEntries) return emptyList()
        val evicted = mutableListOf<String>()
        val iterator = accessOrder.entries.iterator()
        while (accessOrder.size > maxEntries && iterator.hasNext()) {
            evicted.add(iterator.next().key)
            iterator.remove()
        }
        return evicted
    }

    fun clear() {
        accessOrder.clear()
    }

    val size: Int
        get() = accessOrder.size

    companion object {
        const val MAX_UI_LOADED_TILES = 64
    }
}
