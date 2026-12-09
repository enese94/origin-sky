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

import android.os.Build
import androidx.activity.compose.LocalActivity
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Air
import androidx.compose.material.icons.outlined.BlurOn
import androidx.compose.material.icons.outlined.DeviceThermostat
import androidx.compose.material.icons.outlined.MyLocation
import androidx.compose.material.icons.outlined.Pause
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.Remove
import androidx.compose.material.icons.outlined.WaterDrop
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.State
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import org.breezyweather.R
import org.breezyweather.common.extensions.formatMeasure
import org.breezyweather.common.extensions.formatValue
import org.breezyweather.common.extensions.getFormattedTime
import org.breezyweather.common.extensions.is12Hour
import org.breezyweather.common.extensions.isDarkMode
import org.breezyweather.common.extensions.setSystemBarStyle
import org.breezyweather.domain.location.model.getPlace
import org.breezyweather.domain.settings.SettingsManager
import org.breezyweather.domain.weather.model.getColor
import org.breezyweather.domain.weather.model.getDirection
import org.breezyweather.domain.weather.model.getIndex
import org.breezyweather.domain.weather.model.getName
import org.breezyweather.domain.weather.model.validAirQuality
import org.breezyweather.ui.theme.originos.LocalOriginAnimationsEnabled
import org.breezyweather.ui.theme.originos.LocalOriginBackdrop
import org.breezyweather.ui.theme.originos.LocalOriginOverlayBackdrop
import org.breezyweather.ui.theme.originos.OriginGlassSurfaceRole
import org.breezyweather.ui.theme.originos.OriginTheme
import org.breezyweather.ui.theme.originos.OriginThermalPalette
import org.breezyweather.ui.theme.originos.OriginWeatherTheme
import org.breezyweather.ui.theme.originos.originGlassSurface
import androidx.compose.runtime.CompositionLocalProvider
import com.kyant.backdrop.backdrops.layerBackdrop
import com.kyant.backdrop.backdrops.rememberLayerBackdrop
import org.breezyweather.ui.theme.originos.components.OriginGlassCard
import org.breezyweather.ui.theme.originos.components.OriginGlassPill
import org.breezyweather.unit.formatting.UnitWidth
import java.util.Date
import kotlin.math.PI
import kotlin.math.ceil
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.sin

private data class RadarHeatSpot(
    val latitude: Double,
    val longitude: Double,
    val radius: Float,
    val brush: Brush,
)

private data class TileGridKey(
    val minTx: Int,
    val maxTx: Int,
    val minTy: Int,
    val maxTy: Int,
    val zoom: Int,
    val tileCount: Int,
)

@Stable
private class RadarCameraState(
    initialLat: Double = 38.7223,
    initialLon: Double = -9.1393,
    initialZoom: Int = 6,
) {
    var centerLat by mutableDoubleStateOf(initialLat)
    var centerLon by mutableDoubleStateOf(initialLon)
    var zoomLevel by mutableIntStateOf(initialZoom)
    var viewportSize by mutableStateOf(IntSize(1080, 1920))
    var pinchAccumulator: Float = 1f
}

private data class VisibleRadarTile(
    val tx: Int,
    val ty: Int,
    val baseUrl: String,
    val radarUrl: String?,
)

private val StaticZeroWindPhaseState: State<Float> = mutableFloatStateOf(0f)
private val RadarGridColor = Color(0x1494A3B8)
private val RadarGridStroke = Stroke(width = 1f)
private val WindStreakBaseColor = Color(0xFF7DD3FC)
private val ZoomControlsShape = RoundedCornerShape(22.dp)

private val PrecipitationLegendBrush = Brush.horizontalGradient(
    listOf(
        Color(0xFF38BDF8),
        Color(0xFF34D399),
        Color(0xFFFBBF24),
        Color(0xFFFB7185),
        Color(0xFFC084FC)
    )
)
private val TemperatureLegendBrush = Brush.horizontalGradient(
    listOf(
        Color(0xFF3B82F6),
        Color(0xFF22D3EE),
        Color(0xFFFACC15),
        Color(0xFFF97316),
        Color(0xFFEF4444)
    )
)
private val WindLegendBrush = Brush.horizontalGradient(
    listOf(
        Color(0xFF38BDF8),
        Color(0xFF34D399),
        Color(0xFFFBBF24),
        Color(0xFFF87171)
    )
)
private val AirQualityLegendBrush = Brush.horizontalGradient(
    listOf(
        Color(0xFF34D399),
        Color(0xFFFBBF24),
        Color(0xFFFB923C),
        Color(0xFFF87171),
        Color(0xFFC084FC)
    )
)

@Composable
fun OriginRadarMapScreen(
    onBackPressed: () -> Unit,
    viewModel: OriginRadarMapViewModel = viewModel(),
) {
    val uiState by viewModel.uiState.collectAsState()
    val context = LocalContext.current
    val activity = LocalActivity.current
    val isDark = context.isDarkMode
    val temperatureUnit = remember(context) { SettingsManager.getInstance(context).getTemperatureUnit(context) }

    val selectedLoc = uiState.selectedLocation
    val camera = remember { RadarCameraState() }
    var isPlaying by remember { mutableStateOf(false) }

    LaunchedEffect(selectedLoc?.formattedId) {
        if (selectedLoc != null) {
            camera.centerLat = selectedLoc.latitude
            camera.centerLon = selectedLoc.longitude
        }
    }

    LaunchedEffect(activity) {
        activity?.window?.setSystemBarStyle(false)
    }

    LaunchedEffect(isPlaying, uiState.radarFrames.size) {
        if (isPlaying && uiState.radarFrames.isNotEmpty()) {
            while (true) {
                delay(700L)
                val next = (uiState.activeFrameIndex + 1) % uiState.radarFrames.size
                viewModel.setActiveFrameIndex(next)
            }
        }
    }

    val loadedTiles = remember { mutableStateMapOf<String, ImageBitmap>() }
    val tileLru = remember { RadarTileLruTracker() }
    val density = LocalDensity.current
    val tileSizePx = with(density) { 256.dp.toPx() }

    DisposableEffect(Unit) {
        onDispose {
            loadedTiles.clear()
            tileLru.clear()
        }
    }

    val activeFrame = uiState.radarFrames.getOrNull(uiState.activeFrameIndex)

    // Track only the discrete tile-grid window in composition so continuous panning never
    // recomposes OriginRadarMapScreen or cancels in-flight tile downloads on every pixel.
    val tileGridKey by remember(camera, tileSizePx) {
        derivedStateOf {
            val z = camera.zoomLevel
            val vp = camera.viewportSize
            val centerTileX = RadarTileRepository.lonToTileX(camera.centerLon, z)
            val centerTileY = RadarTileRepository.latToTileY(camera.centerLat, z)
            val halfTilesX = (vp.width / 2f) / tileSizePx
            val halfTilesY = (vp.height / 2f) / tileSizePx
            val minTx = floor(centerTileX - halfTilesX).toInt()
            val maxTx = ceil(centerTileX + halfTilesX).toInt()
            val maxGrid = (1 shl z) - 1
            val minTy = floor(centerTileY - halfTilesY).toInt().coerceIn(0, maxGrid)
            val maxTy = ceil(centerTileY + halfTilesY).toInt().coerceIn(0, maxGrid)
            TileGridKey(
                minTx = minTx,
                maxTx = maxTx,
                minTy = minTy,
                maxTy = maxTy,
                zoom = z,
                tileCount = 1 shl z
            )
        }
    }

    val visibleTiles = remember(tileGridKey, activeFrame?.path, uiState.selectedLayer) {
        val includeRadar = uiState.selectedLayer == WeatherMapLayer.PRECIPITATION && activeFrame != null
        val radarPath = activeFrame?.path
        buildList {
            for (ty in tileGridKey.minTy..tileGridKey.maxTy) {
                for (tx in tileGridKey.minTx..tileGridKey.maxTx) {
                    val wrappedX = ((tx % tileGridKey.tileCount) + tileGridKey.tileCount) % tileGridKey.tileCount
                    val baseUrl = RadarTileRepository.baseMapTileUrl(tileGridKey.zoom, wrappedX, ty, darkStyle = true)
                    val radarUrl = if (includeRadar && radarPath != null) {
                        RadarTileRepository.radarTileUrl(radarPath, tileGridKey.zoom, wrappedX, ty)
                    } else {
                        null
                    }
                    add(
                        VisibleRadarTile(
                            tx = tx,
                            ty = ty,
                            baseUrl = baseUrl,
                            radarUrl = radarUrl
                        )
                    )
                }
            }
        }
    }

    LaunchedEffect(visibleTiles, isDark) {
        val seen = HashSet<String>(visibleTiles.size * 2)
        visibleTiles.forEach { tile ->
            val urls = if (tile.radarUrl != null) {
                arrayOf(tile.baseUrl, tile.radarUrl)
            } else {
                arrayOf(tile.baseUrl)
            }
            for (url in urls) {
                if (!seen.add(url)) continue
                if (loadedTiles.containsKey(url)) {
                    tileLru.touch(url)
                } else {
                    launch {
                        viewModel.loadTile(url)?.let { bmp ->
                            loadedTiles[url] = bmp
                            tileLru.recordInsert(url).forEach { evictedUrl ->
                                loadedTiles.remove(evictedUrl)
                            }
                        }
                    }
                }
            }
        }
    }

    OriginWeatherTheme(location = selectedLoc, darkTheme = true) {
        val animationsEnabled = LocalOriginAnimationsEnabled.current
        // Keep windPhase as State<Float> so the animation ticks strictly inside the sibling
        // WindStreamlinesOverlay draw lambda (zero screen recompositions at 60/120fps).
        val windPhaseState: State<Float> = if (uiState.selectedLayer == WeatherMapLayer.WIND && animationsEnabled) {
            val windAnimTransition = rememberInfiniteTransition(label = "windParticles")
            windAnimTransition.animateFloat(
                initialValue = 0f,
                targetValue = 1f,
                animationSpec = infiniteRepeatable(
                    animation = tween(durationMillis = 2800, easing = LinearEasing),
                    repeatMode = RepeatMode.Restart
                ),
                label = "windPhase"
            )
        } else {
            StaticZeroWindPhaseState
        }

        val colors = OriginTheme.colors
        val typography = OriginTheme.typography
        val statusTop = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
        val navBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
        val supportsRenderEffect = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
        val radarBackdrop = if (supportsRenderEffect) rememberLayerBackdrop() else null
        val heatRadiusPx = with(density) { 110.dp.toPx() }
        // Cache radial brushes at Offset.Zero per city so pan/zoom allocates zero Brush objects.
        val heatSpots = remember(
            uiState.locations,
            uiState.selectedLayer,
            heatRadiusPx,
            context
        ) {
            when (uiState.selectedLayer) {
                WeatherMapLayer.TEMPERATURE -> uiState.locations.mapNotNull { loc ->
                    val tempC = loc.weather?.current?.temperature?.temperature?.inCelsius ?: return@mapNotNull null
                    val tint = temperatureHeatColor(tempC)
                    RadarHeatSpot(
                        latitude = loc.latitude,
                        longitude = loc.longitude,
                        radius = heatRadiusPx,
                        brush = Brush.radialGradient(
                            colors = listOf(tint.copy(alpha = 0.45f), Color.Transparent),
                            center = Offset.Zero,
                            radius = heatRadiusPx
                        )
                    )
                }
                WeatherMapLayer.AIR_QUALITY -> uiState.locations.mapNotNull { loc ->
                    val aqi = loc.weather?.validAirQuality ?: return@mapNotNull null
                    val tint = Color(aqi.getColor(context))
                    RadarHeatSpot(
                        latitude = loc.latitude,
                        longitude = loc.longitude,
                        radius = heatRadiusPx,
                        brush = Brush.radialGradient(
                            colors = listOf(tint.copy(alpha = 0.48f), Color.Transparent),
                            center = Offset.Zero,
                            radius = heatRadiusPx
                        )
                    )
                }
                else -> emptyList()
            }
        }

        CompositionLocalProvider(
            LocalOriginBackdrop provides radarBackdrop,
            LocalOriginOverlayBackdrop provides radarBackdrop
        ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color(0xFF0C1524))
                .onSizeChanged { camera.viewportSize = it }
                .pointerInput(camera, tileSizePx) {
                    detectTransformGestures { _, pan, zoom, _ ->
                        val z = camera.zoomLevel
                        val currentTileX = RadarTileRepository.lonToTileX(camera.centerLon, z)
                        val currentTileY = RadarTileRepository.latToTileY(camera.centerLat, z)
                        val newTileX = currentTileX - (pan.x / tileSizePx)
                        val newTileY = (currentTileY - (pan.y / tileSizePx))
                            .coerceIn(0.2, (1 shl z) - 0.2)
                        camera.centerLon = ((RadarTileRepository.tileXToLon(newTileX, z) + 540.0) % 360.0) - 180.0
                        camera.centerLat = RadarTileRepository.tileYToLat(newTileY, z).coerceIn(-80.0, 80.0)

                        camera.pinchAccumulator *= zoom
                        if (camera.pinchAccumulator >= 1.35f && z < 10) {
                            camera.zoomLevel = z + 1
                            camera.pinchAccumulator = 1f
                        } else if (camera.pinchAccumulator <= 0.72f && z > 3) {
                            camera.zoomLevel = z - 1
                            camera.pinchAccumulator = 1f
                        }
                    }
                }
        ) {
            // Map Canvas: Grid + Base Map Tiles + Active Weather Layer Overlay
            val visibleTilesState = rememberUpdatedState(visibleTiles)
            val heatSpotsState = rememberUpdatedState(heatSpots)
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .then(if (radarBackdrop != null) Modifier.layerBackdrop(radarBackdrop) else Modifier)
                    .drawWithCache {
                        val cachedTileSizePx = 256.dp.toPx()
                        val dstSize = IntSize(
                            ceil(cachedTileSizePx).toInt() + 1,
                            ceil(cachedTileSizePx).toInt() + 1
                        )
                        val gridStep = 64.dp.toPx()
                        val gridPath = Path().apply {
                            var gx = 0f
                            while (gx < size.width) {
                                moveTo(gx, 0f)
                                lineTo(gx, size.height)
                                gx += gridStep
                            }
                            var gy = 0f
                            while (gy < size.height) {
                                moveTo(0f, gy)
                                lineTo(size.width, gy)
                                gy += gridStep
                            }
                        }
                        onDrawBehind {
                            val halfW = size.width / 2f
                            val halfH = size.height / 2f
                            val z = camera.zoomLevel
                            val centerTileX = RadarTileRepository.lonToTileX(camera.centerLon, z)
                            val centerTileY = RadarTileRepository.latToTileY(camera.centerLat, z)
                            val tiles = visibleTilesState.value
                            val spots = heatSpotsState.value

                            // Subtle atmospheric radar grid fallback underneath tiles
                            drawPath(
                                path = gridPath,
                                color = RadarGridColor,
                                style = RadarGridStroke
                            )

                            for (i in 0 until tiles.size) {
                                val tile = tiles[i]
                                val dstLeft = (halfW + (tile.tx - centerTileX) * cachedTileSizePx).roundToInt()
                                val dstTop = (halfH + (tile.ty - centerTileY) * cachedTileSizePx).roundToInt()
                                val dstOffset = IntOffset(dstLeft, dstTop)

                                loadedTiles[tile.baseUrl]?.let { bmp ->
                                    drawImage(
                                        image = bmp,
                                        dstOffset = dstOffset,
                                        dstSize = dstSize,
                                        colorFilter = DARK_SLATE_MAP_COLOR_FILTER
                                    )
                                }

                                val radarUrl = tile.radarUrl
                                if (radarUrl != null) {
                                    loadedTiles[radarUrl]?.let { radarBmp ->
                                        drawImage(
                                            image = radarBmp,
                                            dstOffset = dstOffset,
                                            dstSize = dstSize,
                                            alpha = 0.78f
                                        )
                                    }
                                }
                            }

                            // Spatial overlays for Temperature and Air Quality (cached brushes, translated in draw pass)
                            for (i in 0 until spots.size) {
                                val spot = spots[i]
                                val tx = RadarTileRepository.lonToTileX(spot.longitude, z)
                                val ty = RadarTileRepository.latToTileY(spot.latitude, z)
                                val sx = (halfW + (tx - centerTileX) * cachedTileSizePx).toFloat()
                                val sy = (halfH + (ty - centerTileY) * cachedTileSizePx).toFloat()
                                translate(left = sx, top = sy) {
                                    drawCircle(
                                        brush = spot.brush,
                                        radius = spot.radius,
                                        center = Offset.Zero
                                    )
                                }
                            }
                        }
                    }
            )

            // Wind streamlines rendered in a sibling overlay outside .layerBackdrop(radarBackdrop)
            // so animated streaks never invalidate the glass backdrop or recompose the screen.
            if (uiState.selectedLayer == WeatherMapLayer.WIND) {
                val windDeg = (selectedLoc?.weather?.current?.wind?.degree?.takeIf { it >= 0.0 } ?: 240.0)
                WindStreamlinesOverlay(
                    windDeg = windDeg,
                    windPhaseState = windPhaseState
                )
            }

            // City Pin Markers overlaid at projected coordinates (positioned in layout/layer phase
            // so panning causes zero recompositions of markers or overlays)
            val pinLabels = remember(uiState.locations, uiState.selectedLayer, temperatureUnit, context) {
                uiState.locations.associate { loc ->
                    val pinText = when (uiState.selectedLayer) {
                        WeatherMapLayer.TEMPERATURE, WeatherMapLayer.PRECIPITATION ->
                            loc.weather?.current?.temperature?.temperature?.let {
                                "${it.formatValue(context, temperatureUnit, UnitWidth.NARROW)}°"
                            } ?: "•"
                        WeatherMapLayer.WIND ->
                            loc.weather?.current?.wind?.speed?.formatMeasure(
                                context,
                                UnitWidth.NARROW,
                                UnitWidth.NARROW
                            ) ?: "•"
                        WeatherMapLayer.AIR_QUALITY ->
                            loc.weather?.validAirQuality?.getIndex()?.toString() ?: "•"
                    }
                    loc.formattedId to "${loc.getPlace(context)} $pinText"
                }
            }
            val pinTextStyle = remember(typography) {
                typography.captionTabular.copy(
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }
            uiState.locations.forEach { loc ->
                val isFocused = loc.formattedId == selectedLoc?.formattedId
                val onPinClick = remember(loc, viewModel, camera) {
                    {
                        viewModel.selectLocation(loc)
                        camera.centerLat = loc.latitude
                        camera.centerLon = loc.longitude
                    }
                }
                Box(
                    modifier = Modifier
                        .offset {
                            val z = camera.zoomLevel
                            val vp = camera.viewportSize
                            val centerTileX = RadarTileRepository.lonToTileX(camera.centerLon, z)
                            val centerTileY = RadarTileRepository.latToTileY(camera.centerLat, z)
                            val tx = RadarTileRepository.lonToTileX(loc.longitude, z)
                            val ty = RadarTileRepository.latToTileY(loc.latitude, z)
                            val sx = (vp.width / 2f + (tx - centerTileX) * tileSizePx).toFloat()
                            val sy = (vp.height / 2f + (ty - centerTileY) * tileSizePx).toFloat()
                            IntOffset(
                                (sx - 36f).roundToInt(),
                                (sy - 24f).roundToInt()
                            )
                        }
                        .graphicsLayer {
                            val z = camera.zoomLevel
                            val vp = camera.viewportSize
                            val centerTileX = RadarTileRepository.lonToTileX(camera.centerLon, z)
                            val centerTileY = RadarTileRepository.latToTileY(camera.centerLat, z)
                            val tx = RadarTileRepository.lonToTileX(loc.longitude, z)
                            val ty = RadarTileRepository.latToTileY(loc.latitude, z)
                            val sx = (vp.width / 2f + (tx - centerTileX) * tileSizePx).toFloat()
                            val sy = (vp.height / 2f + (ty - centerTileY) * tileSizePx).toFloat()
                            alpha = if (sx in -80f..(vp.width + 80f) && sy in -80f..(vp.height + 80f)) 1f else 0f
                        }
                        .clip(CircleShape)
                        .background(
                            if (isFocused) colors.accentPrimary else Color(0xD90F172A)
                        )
                        .border(
                            width = 1.dp,
                            color = if (isFocused) Color.White else colors.glassBorderSpecular,
                            shape = CircleShape
                        )
                        .clickable(onClick = onPinClick)
                        .padding(horizontal = 10.dp, vertical = 5.dp)
                ) {
                    Text(
                        text = pinLabels[loc.formattedId] ?: loc.getPlace(context),
                        style = pinTextStyle,
                        color = if (isFocused) Color(0xFF0F172A) else colors.onGlassPrimary,
                        maxLines = 1
                    )
                }
            }

            val horizontalSafeInsets = WindowInsets.navigationBars
                .union(WindowInsets.displayCutout)
                .only(WindowInsetsSides.Horizontal)

            // Floating Top Bar + City Quick Jump Chips
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .align(Alignment.TopCenter)
                    .windowInsetsPadding(horizontalSafeInsets)
                    .padding(top = statusTop + 8.dp, start = 16.dp, end = 16.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(Color(0xBF0F172A))
                            .border(0.8.dp, colors.glassBorderBrush, CircleShape)
                    ) {
                        IconButton(onClick = onBackPressed) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
                                contentDescription = stringResource(R.string.action_close),
                                tint = colors.onGlassPrimary
                            )
                        }
                    }

                    OriginGlassPill(
                        text = layerTitle(uiState.selectedLayer),
                        leadingVector = layerIcon(uiState.selectedLayer),
                        accentColor = colors.accentPrimary,
                        containerColor = Color(0xCC0F172A)
                    )

                    Row(
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(Color(0xBF0F172A))
                            .border(0.8.dp, colors.glassBorderBrush, CircleShape)
                    ) {
                        IconButton(
                            onClick = {
                                selectedLoc?.let {
                                    camera.centerLat = it.latitude
                                    camera.centerLon = it.longitude
                                }
                            }
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.MyLocation,
                                contentDescription = stringResource(R.string.origin_radar_recenter),
                                tint = colors.onGlassPrimary
                            )
                        }
                    }
                }

                if (uiState.locations.size > 1) {
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        uiState.locations.forEach { loc ->
                            val isSelected = loc.formattedId == selectedLoc?.formattedId
                            OriginGlassPill(
                                text = loc.getPlace(context),
                                containerColor = if (isSelected) {
                                    colors.accentPrimary.copy(alpha = 0.35f)
                                } else {
                                    Color(0xB30F172A)
                                },
                                onClick = {
                                    viewModel.selectLocation(loc)
                                    camera.centerLat = loc.latitude
                                    camera.centerLon = loc.longitude
                                }
                            )
                        }
                    }
                }
            }

            // Floating Zoom Controls (Right Side)
            Column(
                modifier = Modifier
                    .align(Alignment.CenterEnd)
                    .windowInsetsPadding(horizontalSafeInsets)
                    .padding(end = 14.dp)
                    .originGlassSurface(
                        shape = ZoomControlsShape,
                        role = OriginGlassSurfaceRole.PILL,
                        tintOverride = Color(0xBF0F172A)
                    ),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                IconButton(
                    onClick = { if (camera.zoomLevel < 10) camera.zoomLevel += 1 },
                    enabled = camera.zoomLevel < 10
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Add,
                        contentDescription = stringResource(R.string.origin_radar_zoom_in),
                        tint = colors.onGlassPrimary
                    )
                }
                IconButton(
                    onClick = { if (camera.zoomLevel > 3) camera.zoomLevel -= 1 },
                    enabled = camera.zoomLevel > 3
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Remove,
                        contentDescription = stringResource(R.string.origin_radar_zoom_out),
                        tint = colors.onGlassPrimary
                    )
                }
            }

            // Floating Bottom Liquid Glass Control Deck
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .align(Alignment.BottomCenter)
                    .windowInsetsPadding(horizontalSafeInsets)
                    .padding(bottom = navBottom + 14.dp, start = 14.dp, end = 14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // Layer Selector Chips
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    WeatherMapLayer.entries.forEach { layer ->
                        val active = uiState.selectedLayer == layer
                        OriginGlassPill(
                            text = layerTitle(layer),
                            leadingVector = layerIcon(layer),
                            accentColor = if (active) colors.accentSecondary else colors.onGlassSecondary,
                            containerColor = if (active) {
                                colors.accentPrimary.copy(alpha = 0.38f)
                            } else {
                                Color(0xCC0F172A)
                            },
                            onClick = { viewModel.selectLayer(layer) }
                        )
                    }
                }

                OriginGlassCard(
                    elevated = true,
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
                    enableBlurEffect = false
                ) {
                    // Precipitation Radar Scrubber + Play/Pause
                    if (uiState.selectedLayer == WeatherMapLayer.PRECIPITATION) {
                        when {
                            uiState.isLoadingFrames -> {
                                Text(
                                    text = stringResource(R.string.origin_radar_loading),
                                    style = typography.captionTabular,
                                    color = colors.onGlassSecondary
                                )
                            }
                            uiState.framesUnavailable || uiState.radarFrames.isEmpty() -> {
                                Text(
                                    text = stringResource(R.string.origin_radar_offline),
                                    style = typography.captionTabular,
                                    color = colors.onGlassSecondary
                                )
                            }
                            else -> {
                                val frame = uiState.radarFrames[uiState.activeFrameIndex]
                                val timeText = remember(frame.timeSeconds, selectedLoc, context) {
                                    Date(frame.timeSeconds * 1000L)
                                        .getFormattedTime(selectedLoc, context, context.is12Hour)
                                }
                                val badge = stringResource(
                                    if (frame.isForecast) {
                                        R.string.origin_radar_nowcast_badge
                                    } else {
                                        R.string.origin_radar_past_badge
                                    }
                                )
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(36.dp)
                                            .clip(CircleShape)
                                            .background(colors.accentPrimary.copy(alpha = 0.25f))
                                            .clickable { isPlaying = !isPlaying },
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = if (isPlaying) {
                                                Icons.Outlined.Pause
                                            } else {
                                                Icons.Outlined.PlayArrow
                                            },
                                            contentDescription = null,
                                            tint = colors.onGlassPrimary,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                    Spacer(modifier = Modifier.width(10.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Text(
                                                text = "$badge • $timeText",
                                                style = typography.captionTabular.copy(fontWeight = FontWeight.SemiBold),
                                                color = colors.onGlassPrimary
                                            )
                                            Text(
                                                text = "${uiState.activeFrameIndex + 1}/${uiState.radarFrames.size}",
                                                style = typography.captionTabular,
                                                color = colors.onGlassMuted
                                            )
                                        }
                                        Slider(
                                            value = uiState.activeFrameIndex.toFloat(),
                                            onValueChange = {
                                                isPlaying = false
                                                viewModel.setActiveFrameIndex(it.roundToInt())
                                            },
                                            valueRange = 0f..(uiState.radarFrames.lastIndex.coerceAtLeast(1)).toFloat(),
                                            colors = SliderDefaults.colors(
                                                thumbColor = colors.onGlassPrimary,
                                                activeTrackColor = colors.accentPrimary,
                                                inactiveTrackColor = colors.glassDivider
                                            ),
                                            modifier = Modifier.height(28.dp)
                                        )
                                    }
                                }
                                Spacer(modifier = Modifier.height(8.dp))
                            }
                        }
                    }

                    // Scale Legend + Active City Telemetry
                    LayerLegendRow(layer = uiState.selectedLayer)

                    selectedLoc?.let { loc ->
                        Spacer(modifier = Modifier.height(10.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = loc.getPlace(context),
                                    style = typography.bodyCompact.copy(fontWeight = FontWeight.SemiBold),
                                    color = colors.onGlassPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = when (uiState.selectedLayer) {
                                        WeatherMapLayer.PRECIPITATION ->
                                            loc.weather?.current?.weatherText ?: ""
                                        WeatherMapLayer.TEMPERATURE ->
                                            loc.weather?.current?.weatherText ?: ""
                                        WeatherMapLayer.WIND ->
                                            loc.weather?.current?.wind?.let { w ->
                                                "${w.getDirection(context, short = false) ?: ""} • ${
                                                    w.gusts?.formatMeasure(context) ?: ""
                                                }".trim(' ', '•')
                                            } ?: ""
                                        WeatherMapLayer.AIR_QUALITY ->
                                            loc.weather?.validAirQuality?.getName(context) ?: ""
                                    },
                                    style = typography.captionTabular,
                                    color = colors.onGlassSecondary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Text(
                                text = when (uiState.selectedLayer) {
                                    WeatherMapLayer.PRECIPITATION, WeatherMapLayer.TEMPERATURE ->
                                        loc.weather?.current?.temperature?.temperature?.formatMeasure(
                                            context,
                                            temperatureUnit,
                                            UnitWidth.NARROW,
                                            UnitWidth.SHORT
                                        ) ?: "--"
                                    WeatherMapLayer.WIND ->
                                        loc.weather?.current?.wind?.speed?.formatMeasure(context) ?: "--"
                                    WeatherMapLayer.AIR_QUALITY ->
                                        loc.weather?.validAirQuality?.getIndex()?.let { "IQA $it" } ?: "--"
                                },
                                style = typography.metricValue.copy(fontSize = 22.sp, fontWeight = FontWeight.SemiBold),
                                color = colors.onGlassPrimary
                            )
                        }
                    }
                }
            }
        }
        }
    }
}

@Composable
private fun WindStreamlinesOverlay(
    windDeg: Double,
    windPhaseState: State<Float>,
) {
    val windDegState = rememberUpdatedState(windDeg)
    Box(
        modifier = Modifier
            .fillMaxSize()
            .drawWithCache {
                val cols = 6
                val rows = 9
                val flowRad = Math.toRadians(windDegState.value + 180.0 - 90.0)
                val dx = cos(flowRad).toFloat()
                val dy = sin(flowRad).toFloat()
                val cellW = size.width / cols
                val cellH = size.height / rows
                val streakLen = 42.dp.toPx()
                val travelSpan = 80.dp.toPx()
                val strokeW = 2.2.dp.toPx()
                val dxStreak = dx * streakLen
                val dyStreak = dy * streakLen
                val baseX = FloatArray(cols) { c -> (c + 0.5f) * cellW }
                val baseY = FloatArray(rows) { r -> (r + 0.5f) * cellH }
                val basePhase = FloatArray(rows * cols) { idx ->
                    val r = idx / cols
                    val c = idx % cols
                    r * 0.17f + c * 0.23f
                }
                onDrawBehind {
                    val windPhase = windPhaseState.value
                    for (r in 0 until rows) {
                        val yCenter = baseY[r]
                        val rowOffset = r * cols
                        for (c in 0 until cols) {
                            val phaseOffset = (basePhase[rowOffset + c] + windPhase) % 1f
                            val travel = (phaseOffset - 0.5f) * travelSpan
                            val startX = baseX[c] + dx * travel
                            val startY = yCenter + dy * travel
                            val alpha = sin(phaseOffset * PI).toFloat().coerceIn(0f, 1f) * 0.75f
                            drawLine(
                                color = WindStreakBaseColor.copy(alpha = alpha),
                                start = Offset(startX, startY),
                                end = Offset(startX + dxStreak, startY + dyStreak),
                                strokeWidth = strokeW,
                                cap = StrokeCap.Round
                            )
                        }
                    }
                }
            }
    )
}

@Composable
private fun LayerLegendRow(layer: WeatherMapLayer) {
    val colors = OriginTheme.colors
    val typography = OriginTheme.typography
    val legendBrush = when (layer) {
        WeatherMapLayer.PRECIPITATION -> PrecipitationLegendBrush
        WeatherMapLayer.TEMPERATURE -> TemperatureLegendBrush
        WeatherMapLayer.WIND -> WindLegendBrush
        WeatherMapLayer.AIR_QUALITY -> AirQualityLegendBrush
    }

    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text(
            text = when (layer) {
                WeatherMapLayer.PRECIPITATION -> stringResource(R.string.origin_radar_legend_light)
                WeatherMapLayer.TEMPERATURE -> "0°"
                WeatherMapLayer.WIND -> "0 km/h"
                WeatherMapLayer.AIR_QUALITY -> "0"
            },
            style = typography.captionTabular.copy(fontSize = 10.sp),
            color = colors.onGlassMuted
        )
        Box(
            modifier = Modifier
                .weight(1f)
                .height(6.dp)
                .clip(CircleShape)
                .background(legendBrush)
        )
        Text(
            text = when (layer) {
                WeatherMapLayer.PRECIPITATION -> stringResource(R.string.origin_radar_legend_heavy)
                WeatherMapLayer.TEMPERATURE -> "40°"
                WeatherMapLayer.WIND -> "80+"
                WeatherMapLayer.AIR_QUALITY -> "250+"
            },
            style = typography.captionTabular.copy(fontSize = 10.sp),
            color = colors.onGlassMuted
        )
    }
}

@Composable
private fun layerTitle(layer: WeatherMapLayer): String = when (layer) {
    WeatherMapLayer.PRECIPITATION -> stringResource(R.string.origin_radar_layer_precipitation)
    WeatherMapLayer.TEMPERATURE -> stringResource(R.string.origin_radar_layer_temperature)
    WeatherMapLayer.WIND -> stringResource(R.string.origin_radar_layer_wind)
    WeatherMapLayer.AIR_QUALITY -> stringResource(R.string.origin_radar_layer_aqi)
}

private fun layerIcon(layer: WeatherMapLayer): ImageVector = when (layer) {
    WeatherMapLayer.PRECIPITATION -> Icons.Outlined.WaterDrop
    WeatherMapLayer.TEMPERATURE -> Icons.Outlined.DeviceThermostat
    WeatherMapLayer.WIND -> Icons.Outlined.Air
    WeatherMapLayer.AIR_QUALITY -> Icons.Outlined.BlurOn
}

private fun temperatureHeatColor(tempC: Double): Color =
    OriginThermalPalette.colorForTemperatureCelsius(tempC)

private val DARK_SLATE_MAP_COLOR_FILTER = ColorFilter.colorMatrix(
    ColorMatrix(
        floatArrayOf(
            -0.27f, -0.50f, -0.09f, 0f, 226f,
            -0.25f, -0.47f, -0.09f, 0f, 228f,
            -0.20f, -0.38f, -0.07f, 0f, 218f,
            0f, 0f, 0f, 1f, 0f
        )
    )
)
