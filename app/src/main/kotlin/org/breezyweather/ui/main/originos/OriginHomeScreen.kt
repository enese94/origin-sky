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

package org.breezyweather.ui.main.originos

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.hardware.Sensor
import android.hardware.SensorManager
import android.os.Build
import android.os.PowerManager
import android.view.MotionEvent
import android.view.Surface
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.rememberNestedScrollInteropConnection
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.Observer
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import breezyweather.domain.location.model.Location
import breezyweather.domain.source.SourceFeature
import com.kyant.backdrop.BackdropEffectScope
import com.kyant.backdrop.backdrops.layerBackdrop
import com.kyant.backdrop.backdrops.rememberCombinedBackdrop
import com.kyant.backdrop.backdrops.rememberLayerBackdrop
import com.kyant.backdrop.drawPlainBackdrop
import com.kyant.backdrop.effects.blur
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest
import org.breezyweather.R
import org.breezyweather.common.bus.EventBus
import org.breezyweather.common.extensions.isMotionReduced
import org.breezyweather.common.extensions.powerManager
import org.breezyweather.common.options.appearance.BackgroundAnimationMode
import org.breezyweather.common.options.appearance.CardDisplay
import org.breezyweather.common.options.appearance.DetailScreen
import org.breezyweather.common.source.PollenIndexSource
import org.breezyweather.domain.settings.SettingsChangedMessage
import org.breezyweather.domain.settings.SettingsManager
import org.breezyweather.domain.weather.model.hasMinutelyPrecipitation
import org.breezyweather.domain.weather.model.isIndexValid
import org.breezyweather.domain.weather.model.validAirQuality
import org.breezyweather.domain.weather.originos.LifestyleIndex
import org.breezyweather.domain.weather.originos.LifestyleIndexCalculator
import org.breezyweather.sources.SourceManager
import org.breezyweather.ui.theme.originos.LocalOriginBackdrop
import org.breezyweather.ui.theme.originos.LocalOriginOverlayBackdrop
import org.breezyweather.ui.theme.originos.LocalOriginTiltOffset
import org.breezyweather.ui.theme.originos.OriginGlassSurfaceRole
import org.breezyweather.ui.theme.originos.OriginTheme
import org.breezyweather.ui.theme.originos.OriginWeatherTheme
import org.breezyweather.ui.theme.originos.originGlassSurface
import org.breezyweather.ui.theme.resource.providers.ResourceProvider
import org.breezyweather.ui.theme.weatherView.WeatherView
import org.breezyweather.ui.theme.WeatherViewController
import java.util.Calendar
import java.util.Date
import org.breezyweather.common.extensions.toCalendarWithTimeZone

internal data class OriginHomeLayoutSpec(
    val bentoColumns: Int,
    val contentMaxWidthDp: Int?,
)

internal fun computeOriginHomeLayoutSpec(screenWidthDp: Int): OriginHomeLayoutSpec {
    return when {
        screenWidthDp >= 840 -> OriginHomeLayoutSpec(
            bentoColumns = 4,
            contentMaxWidthDp = 960
        )
        screenWidthDp >= 600 -> OriginHomeLayoutSpec(
            bentoColumns = 3,
            contentMaxWidthDp = 760
        )
        else -> OriginHomeLayoutSpec(
            bentoColumns = 2,
            contentMaxWidthDp = null
        )
    }
}

internal sealed interface OriginHomeBlock {
    data class FullWidth(val card: CardDisplay) : OriginHomeBlock
    data class BentoRow(val cards: List<CardDisplay>) : OriginHomeBlock
}

private class CitySwitchTracker(
    var lastLocationId: String?,
    var lastIndicatorIndex: Int,
    var direction: Int = 1,
)

private class RetainedLocationRef(
    var value: Location?,
)

/**
 * Holds pull-to-refresh gesture bookkeeping outside Compose composition so normal touch
 * down/up gestures perform zero snapshot writes and pull drags cause zero recompositions
 * of [OriginHomeScreen].
 */
private class PullGestureState {
    var gestureStartedAtTop: Boolean = false
    var crossedHapticThreshold: Boolean = false
    var consumeNextPullFling: Boolean = false
    var isDraggingPull by mutableStateOf(false)
    var rawPullPx by mutableFloatStateOf(0f)
}

@Composable
fun OriginHomeScreen(
    location: Location?,
    hasCurrentLocation: Boolean = true,
    resourceProvider: ResourceProvider,
    sourceManager: SourceManager,
    indicatorIndex: Int,
    indicatorTotal: Int,
    isDarkTheme: Boolean,
    isRefreshing: Boolean = false,
    isFragmentHidden: Boolean = false,
    onForceRefresh: () -> Unit = {},
    onCanScrollUpChanged: (Boolean) -> Unit = {},
    onAddLocationClick: () -> Unit,
    onAddCurrentLocationClick: () -> Unit = {},
    onManageLocationsClick: () -> Unit,
    onEditLocationClick: () -> Unit,
    onSettingsClick: () -> Unit,
    onCardDisplayClick: () -> Unit,
    onOpenInOtherAppClick: () -> Unit,
    onMapClick: () -> Unit,
    onShareClick: () -> Unit,
    onPreviousLocation: () -> Unit,
    onNextLocation: () -> Unit,
    onOpenAlert: (String?) -> Unit,
    onOpenFullDetails: (DetailScreen, Int) -> Unit,
) {
    val context = LocalContext.current
    val configuration = LocalConfiguration.current
    val layoutSpec = remember(configuration.screenWidthDp) {
        computeOriginHomeLayoutSpec(configuration.screenWidthDp)
    }
    val density = LocalDensity.current
    val haptic = LocalHapticFeedback.current
    val settings = remember(context) { SettingsManager.getInstance(context) }
    val temperatureUnit = remember(context, location) { settings.getTemperatureUnit(context) }
    val fallbackListState = rememberLazyListState()
    var activeListState by remember { mutableStateOf(fallbackListState) }
    var activeHeroHeightPx by remember { mutableIntStateOf(0) }
    val currentActiveListState by rememberUpdatedState(activeListState)
    val nestedScrollInterop = rememberNestedScrollInteropConnection()

    val currentOnForceRefresh by rememberUpdatedState(onForceRefresh)
    val currentIsRefreshing by rememberUpdatedState(isRefreshing)

    // Deliberate long downward pull only when gesture starts at the very top of the screen
    val pullTriggerPx = with(density) { 155.dp.toPx() }
    val maxPullPx = with(density) { 215.dp.toPx() }
    val refreshShiftPx = with(density) { 42.dp.toPx() }
    val dragMultiplier = 0.48f
    val pullState = remember { PullGestureState() }
    val pullSpringSpec = remember {
        spring<Float>(
            dampingRatio = Spring.DampingRatioNoBouncy,
            stiffness = Spring.StiffnessMediumLow
        )
    }
    val displayPullAnim = remember { Animatable(0f) }
    val contentShiftAnim = remember { Animatable(if (isRefreshing) refreshShiftPx else 0f) }

    LaunchedEffect(pullState, pullSpringSpec) {
        snapshotFlow { if (pullState.isDraggingPull) pullState.rawPullPx else 0f }
            .collectLatest { target ->
                displayPullAnim.animateTo(target, pullSpringSpec)
            }
    }
    LaunchedEffect(pullState, refreshShiftPx, pullSpringSpec) {
        snapshotFlow {
            when {
                currentIsRefreshing -> refreshShiftPx
                pullState.isDraggingPull -> (pullState.rawPullPx * 0.30f).coerceAtLeast(0f)
                else -> 0f
            }
        }.collectLatest { target ->
            contentShiftAnim.animateTo(target, pullSpringSpec)
        }
    }

    val displayPullPxState = displayPullAnim.asState()
    val contentShiftPxState = contentShiftAnim.asState()

    val longPullNestedScroll = remember(pullTriggerPx, maxPullPx, pullState) {
        object : NestedScrollConnection {
            override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
                if (source != NestedScrollSource.UserInput || currentIsRefreshing) return Offset.Zero
                val list = currentActiveListState
                val atTop = list.firstVisibleItemIndex == 0 && list.firstVisibleItemScrollOffset == 0
                val isVerticalDown = available.y > 0f &&
                    (pullState.isDraggingPull || available.y > kotlin.math.abs(available.x) * 1.15f)
                if (isVerticalDown && pullState.gestureStartedAtTop && atTop) {
                    pullState.isDraggingPull = true
                    val next = (pullState.rawPullPx + available.y * dragMultiplier).coerceAtMost(maxPullPx)
                    if (!pullState.crossedHapticThreshold && next >= pullTriggerPx) {
                        pullState.crossedHapticThreshold = true
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    } else if (pullState.crossedHapticThreshold && next < pullTriggerPx * 0.92f) {
                        pullState.crossedHapticThreshold = false
                    }
                    pullState.rawPullPx = next
                    return Offset(x = 0f, y = available.y)
                }
                if (available.y < 0f && pullState.rawPullPx > 0f) {
                    val deltaPull = minOf(pullState.rawPullPx, -available.y * dragMultiplier)
                    pullState.rawPullPx = (pullState.rawPullPx - deltaPull).coerceAtLeast(0f)
                    if (pullState.rawPullPx <= 0.5f) {
                        pullState.rawPullPx = 0f
                        pullState.isDraggingPull = false
                        pullState.crossedHapticThreshold = false
                    }
                    return Offset(x = 0f, y = -(deltaPull / dragMultiplier))
                }
                return Offset.Zero
            }

            override suspend fun onPreFling(available: Velocity): Velocity {
                if (pullState.consumeNextPullFling || (pullState.isDraggingPull && pullState.rawPullPx > 0f)) {
                    pullState.consumeNextPullFling = false
                    return Velocity(x = 0f, y = available.y)
                }
                return Velocity.Zero
            }
        }
    }

    val detailRequestSaver = remember {
        Saver<Pair<DetailScreen, Int>?, String>(
            save = { pair -> pair?.let { "${it.first.name}:${it.second}" } },
            restore = { raw ->
                val sep = raw.indexOf(':')
                if (sep <= 0) {
                    null
                } else {
                    val screen = DetailScreen.entries.firstOrNull { it.name == raw.substring(0, sep) }
                    val dayIdx = raw.substring(sep + 1).toIntOrNull()
                    if (screen != null && dayIdx != null) screen to dayIdx else null
                }
            }
        )
    }
    var activeDetailRequest by rememberSaveable(stateSaver = detailRequestSaver) {
        mutableStateOf(null)
    }
    var activeLifestyleType by rememberSaveable { mutableStateOf<String?>(null) }
    var shareSheetOpen by rememberSaveable { mutableStateOf(false) }
    val isOccluded = activeDetailRequest != null || activeLifestyleType != null || shareSheetOpen

    LaunchedEffect(activeListState) {
        snapshotFlow {
            activeListState.firstVisibleItemIndex > 0 || activeListState.firstVisibleItemScrollOffset > 0
        }.collect { canScrollUp ->
            onCanScrollUpChanged(canScrollUp)
        }
    }

    val pollenIndexSource: PollenIndexSource? = remember(location) {
        location?.let {
            sourceManager.getPollenIndexSource(
                if (!it.pollenSource.isNullOrEmpty()) it.pollenSource!! else it.forecastSource
            )
        }
    }

    val navBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val statusTop = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val topHeaderHeight = statusTop + 64.dp
    val collapseSpanPx = with(density) { 130.dp.toPx() }
    val hasCurrentWeather = location?.weather != null
    val activeCollapseProgressState = remember(collapseSpanPx, hasCurrentWeather) {
        derivedStateOf {
            if (!hasCurrentWeather) {
                0f
            } else {
                val currentList = activeListState
                if (currentList.firstVisibleItemIndex > 0) {
                    1f
                } else {
                    (currentList.firstVisibleItemScrollOffset / collapseSpanPx).coerceIn(0f, 1f)
                }
            }
        }
    }

    val scrollFadeSpanPx = with(density) { statusTop.toPx() + 420.dp.toPx() }
    val defaultHeroHeightPx = with(density) { 210.dp.toPx() }
    val itemSpacingPx = with(density) { 12.dp.toPx() }
    val fallbackItemStridePx = with(density) { 200.dp.toPx() }
    val scrollRateState = remember(
        scrollFadeSpanPx,
        defaultHeroHeightPx,
        itemSpacingPx,
        fallbackItemStridePx
    ) {
        derivedStateOf {
            val currentList = activeListState
            val firstIdx = currentList.firstVisibleItemIndex
            val firstOffset = currentList.firstVisibleItemScrollOffset.toFloat()
            val approxScrollY = if (firstIdx == 0) {
                firstOffset
            } else {
                val heroPx = if (activeHeroHeightPx > 0) activeHeroHeightPx.toFloat() else defaultHeroHeightPx
                heroPx + itemSpacingPx + (firstIdx - 1) * fallbackItemStridePx + firstOffset
            }
            (approxScrollY / scrollFadeSpanPx).coerceIn(0f, 1f)
        }
    }
    val isSkyVisible by remember(scrollRateState) {
        derivedStateOf { scrollRateState.value < 1f }
    }

    OriginWeatherTheme(
        location = location,
        darkTheme = isDarkTheme,
        animateLiquidPhase = isSkyVisible && !isOccluded && !isFragmentHidden
    ) {
        val colors = OriginTheme.colors
        val typography = OriginTheme.typography
        val lifecycleOwner = LocalLifecycleOwner.current
        val hostView = LocalView.current

        var mainScreenBackgroundEnabled by remember(context) {
            mutableStateOf(settings.mainScreenBackgroundEnabled)
        }
        var backgroundAnimationMode by remember(context) {
            mutableStateOf(settings.backgroundAnimationMode)
        }
        var gravitySensorEnabled by remember(context) {
            mutableStateOf(settings.isGravitySensorEnabled)
        }
        var motionReduced by remember(context) {
            mutableStateOf(context.isMotionReduced)
        }
        var powerSaveMode by remember(context) {
            mutableStateOf(context.powerManager.isPowerSaveMode)
        }

        DisposableEffect(context, lifecycleOwner) {
            val observer = Observer<SettingsChangedMessage> {
                if (mainScreenBackgroundEnabled != settings.mainScreenBackgroundEnabled) {
                    mainScreenBackgroundEnabled = settings.mainScreenBackgroundEnabled
                }
                if (backgroundAnimationMode != settings.backgroundAnimationMode) {
                    backgroundAnimationMode = settings.backgroundAnimationMode
                }
                if (gravitySensorEnabled != settings.isGravitySensorEnabled) {
                    gravitySensorEnabled = settings.isGravitySensorEnabled
                }
            }
            val bus = EventBus.instance.with(SettingsChangedMessage::class.java)
            bus.observeForever(observer)

            val powerSaveReceiver = object : BroadcastReceiver() {
                override fun onReceive(ctx: Context?, intent: Intent?) {
                    val nextPowerSave = context.powerManager.isPowerSaveMode
                    if (powerSaveMode != nextPowerSave) powerSaveMode = nextPowerSave
                }
            }
            ContextCompat.registerReceiver(
                context,
                powerSaveReceiver,
                IntentFilter(PowerManager.ACTION_POWER_SAVE_MODE_CHANGED),
                ContextCompat.RECEIVER_NOT_EXPORTED
            )

            val lifecycleObserver = LifecycleEventObserver { _, event ->
                if (event == Lifecycle.Event.ON_RESUME) {
                    val nextMotion = context.isMotionReduced
                    if (motionReduced != nextMotion) motionReduced = nextMotion
                    val nextPowerSave = context.powerManager.isPowerSaveMode
                    if (powerSaveMode != nextPowerSave) powerSaveMode = nextPowerSave
                }
            }
            lifecycleOwner.lifecycle.addObserver(lifecycleObserver)

            onDispose {
                bus.removeObserver(observer)
                try {
                    context.unregisterReceiver(powerSaveReceiver)
                } catch (_: IllegalArgumentException) {
                }
                lifecycleOwner.lifecycle.removeObserver(lifecycleObserver)
            }
        }

        val weatherKind = if (mainScreenBackgroundEnabled) {
            WeatherViewController.getWeatherKind(location)
        } else {
            WeatherView.WEATHER_KIND_NULL
        }
        val daylight = WeatherViewController.isDaylight(location)
        val isBackgroundAnimationEnabled = when (backgroundAnimationMode) {
            BackgroundAnimationMode.SYSTEM -> !motionReduced
            BackgroundAnimationMode.ENABLED -> true
            BackgroundAnimationMode.DISABLED -> false
        }
        val shouldAnimateSky = mainScreenBackgroundEnabled &&
            weatherKind != WeatherView.WEATHER_KIND_NULL &&
            isBackgroundAnimationEnabled &&
            !powerSaveMode

        val skyState = remember(context) { OriginSkyCanvasState(context) }
        var canvasWidthPx by remember { mutableIntStateOf(0) }
        var canvasHeightPx by remember { mutableIntStateOf(0) }

        LaunchedEffect(skyState, weatherKind, daylight, shouldAnimateSky, canvasWidthPx, canvasHeightPx) {
            skyState.configure(weatherKind, daylight, shouldAnimateSky, canvasWidthPx, canvasHeightPx)
        }

        val isHighFrameRateWeather = when (weatherKind) {
            WeatherView.WEATHER_KIND_RAINY,
            WeatherView.WEATHER_KIND_SLEET,
            WeatherView.WEATHER_KIND_HAIL,
            WeatherView.WEATHER_KIND_WIND,
            WeatherView.WEATHER_KIND_THUNDERSTORM,
            WeatherView.WEATHER_KIND_THUNDER,
            -> true
            else -> false
        }
        val frameIntervalNs = if (isHighFrameRateWeather) 15_500_000L else 32_000_000L

        val isHomeSkyActive = shouldAnimateSky && isSkyVisible && !isOccluded && !isFragmentHidden

        // Lifecycle-aware adaptive sky animation loop (~60fps for rain/hail/wind/storms, ~30fps otherwise);
        // halts when animations are off, battery saver is active, occluded, hidden, or scrolled past the sky span.
        LaunchedEffect(skyState, isHomeSkyActive, isHighFrameRateWeather, frameIntervalNs, lifecycleOwner) {
            if (!isHomeSkyActive) return@LaunchedEffect
            lifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                skyState.resetFrameClock()
                var lastTickNs = 0L
                while (true) {
                    if (!isHighFrameRateWeather) {
                        delay(28L)
                    }
                    withFrameNanos { frameTimeNs ->
                        if (lastTickNs == 0L || frameTimeNs - lastTickNs >= frameIntervalNs) {
                            lastTickNs = frameTimeNs
                            skyState.step(frameTimeNs)
                        }
                    }
                }
            }
        }

        // Register gravity sensor only while sky animations are active, visible, and unoccluded
        LaunchedEffect(skyState, context, gravitySensorEnabled, isHomeSkyActive, lifecycleOwner) {
            if (!gravitySensorEnabled || !isHomeSkyActive) {
                skyState.resetTilt()
                return@LaunchedEffect
            }
            val sensorManager = context.getSystemService(SensorManager::class.java) ?: return@LaunchedEffect
            val gravitySensor = sensorManager.getDefaultSensor(Sensor.TYPE_GRAVITY) ?: return@LaunchedEffect
            val listener = skyState.createGravityListener { hostView.display?.rotation ?: Surface.ROTATION_0 }
            lifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                sensorManager.registerListener(listener, gravitySensor, SensorManager.SENSOR_DELAY_GAME)
                try {
                    awaitCancellation()
                } finally {
                    sensorManager.unregisterListener(listener, gravitySensor)
                    skyState.resetTilt()
                }
            }
        }

        val supportsRenderEffect = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
        val skyBackdrop = rememberLayerBackdrop()
        val cardsBackdrop = rememberLayerBackdrop()
        val overlayBackdrop = rememberCombinedBackdrop(skyBackdrop, cardsBackdrop)

        CompositionLocalProvider(
            LocalOriginBackdrop provides if (supportsRenderEffect) skyBackdrop else null,
            LocalOriginOverlayBackdrop provides if (supportsRenderEffect) overlayBackdrop else null,
            LocalOriginTiltOffset provides skyState.tiltAngleOffsetState
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .pointerInput(Unit) {
                        awaitEachGesture {
                            awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
                            val list = currentActiveListState
                            pullState.gestureStartedAtTop = list.firstVisibleItemIndex == 0 &&
                                list.firstVisibleItemScrollOffset == 0
                            pullState.crossedHapticThreshold = false
                            pullState.consumeNextPullFling = false
                            var releasedNormally = false
                            try {
                                while (true) {
                                    val event = awaitPointerEvent(pass = PointerEventPass.Initial)
                                    if (event.motionEvent?.actionMasked == MotionEvent.ACTION_CANCEL ||
                                        event.type == PointerEventType.Exit
                                    ) {
                                        releasedNormally = false
                                        break
                                    }
                                    if (event.changes.none { it.pressed }) {
                                        releasedNormally = true
                                        break
                                    }
                                }
                            } finally {
                                val hadActivePull = pullState.isDraggingPull && pullState.rawPullPx > 0f
                                val shouldTrigger = releasedNormally &&
                                    hadActivePull &&
                                    pullState.rawPullPx >= pullTriggerPx &&
                                    !currentIsRefreshing
                                pullState.consumeNextPullFling = releasedNormally && hadActivePull
                                pullState.isDraggingPull = false
                                pullState.rawPullPx = 0f
                                pullState.crossedHapticThreshold = false
                                pullState.gestureStartedAtTop = false
                                if (shouldTrigger) {
                                    currentOnForceRefresh()
                                }
                            }
                        }
                    }
            ) {
                // 1. Live weather sky rendered directly into a single Compose Canvas (sibling, never nested!)
                Canvas(
                    modifier = Modifier
                        .fillMaxSize()
                        .onSizeChanged { size ->
                            canvasWidthPx = size.width
                            canvasHeightPx = size.height
                            skyState.configure(weatherKind, daylight, shouldAnimateSky, size.width, size.height)
                        }
                        .then(if (supportsRenderEffect) Modifier.layerBackdrop(skyBackdrop) else Modifier)
                ) {
                    @Suppress("UNUSED_EXPRESSION")
                    skyState.frameTick
                    drawIntoCanvas { canvas ->
                        skyState.draw(
                            canvas = canvas.nativeCanvas,
                            width = size.width.toInt(),
                            height = size.height.toInt(),
                            scrollRate = scrollRateState.value
                        )
                    }
                }

                // 2. Scrollable forecast cards recorded into sibling cardsBackdrop so floating chrome
                //    composites skyBackdrop + cardsBackdrop via rememberCombinedBackdrop without nesting.
                val citySwitchTracker = remember {
                    CitySwitchTracker(
                        lastLocationId = location?.formattedId,
                        lastIndicatorIndex = indicatorIndex
                    )
                }
                val citySwitchDirection = remember(location?.formattedId, indicatorIndex, indicatorTotal) {
                    val currentId = location?.formattedId
                    if (citySwitchTracker.lastLocationId != currentId) {
                        citySwitchTracker.direction = when {
                            indicatorTotal <= 1 -> 1
                            indicatorTotal > 2 && indicatorIndex == 0 && citySwitchTracker.lastIndicatorIndex == indicatorTotal - 1 -> 1
                            indicatorTotal > 2 && indicatorIndex == indicatorTotal - 1 && citySwitchTracker.lastIndicatorIndex == 0 -> -1
                            indicatorIndex >= citySwitchTracker.lastIndicatorIndex -> 1
                            else -> -1
                        }
                        citySwitchTracker.lastLocationId = currentId
                    }
                    citySwitchTracker.lastIndicatorIndex = indicatorIndex
                    citySwitchTracker.direction
                }

                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .then(if (supportsRenderEffect) Modifier.layerBackdrop(cardsBackdrop) else Modifier)
                ) {
                    AnimatedContent(
                        targetState = location?.formattedId,
                        modifier = Modifier.fillMaxSize(),
                        transitionSpec = {
                            if (motionReduced) {
                                EnterTransition.None togetherWith ExitTransition.None
                            } else {
                                val enterSlide = citySwitchDirection
                                (fadeIn(animationSpec = tween(durationMillis = 240)) +
                                    slideInHorizontally(animationSpec = tween(durationMillis = 280)) { width ->
                                        enterSlide * (width / 8)
                                    })
                                    .togetherWith(
                                        fadeOut(animationSpec = tween(durationMillis = 180)) +
                                            slideOutHorizontally(animationSpec = tween(durationMillis = 240)) { width ->
                                                -enterSlide * (width / 10)
                                            }
                                    )
                            }
                        },
                        label = "originCitySwitchTransition"
                    ) { targetId ->
                        val retainedRef = remember(targetId) { RetainedLocationRef(location) }
                        val pageLocation = if (targetId == location?.formattedId) {
                            retainedRef.value = location
                            location
                        } else {
                            retainedRef.value
                        }
                        val pageListState = rememberLazyListState()
                        val isCurrentTarget = targetId == location?.formattedId
                        SideEffect {
                            if (isCurrentTarget && activeListState !== pageListState) {
                                activeListState = pageListState
                                activeHeroHeightPx = 0
                            }
                        }

                        val contentShiftPxProvider = remember(contentShiftPxState) {
                            { contentShiftPxState.value }
                        }
                        val onOpenDetailCallback = remember {
                            { screen: DetailScreen, dayIdx: Int ->
                                activeDetailRequest = screen to dayIdx
                            }
                        }
                        val onLifestyleClickCallback = remember {
                            { item: LifestyleIndex ->
                                activeLifestyleType = item.type.name
                            }
                        }
                        OriginCityWeatherFeed(
                            location = pageLocation,
                            listState = pageListState,
                            layoutSpec = layoutSpec,
                            settings = settings,
                            resourceProvider = resourceProvider,
                            sourceManager = sourceManager,
                            temperatureUnit = temperatureUnit,
                            topHeaderHeight = topHeaderHeight,
                            navBottom = navBottom,
                            collapseSpanPx = collapseSpanPx,
                            motionReduced = motionReduced,
                            contentShiftPxProvider = contentShiftPxProvider,
                            longPullNestedScroll = longPullNestedScroll,
                            nestedScrollInterop = nestedScrollInterop,
                            onHeroHeightChanged = { heightPx ->
                                if (isCurrentTarget && activeHeroHeightPx != heightPx) {
                                    activeHeroHeightPx = heightPx
                                }
                            },
                            onOpenDetail = onOpenDetailCallback,
                            onOpenAlert = onOpenAlert,
                            onLifestyleClick = onLifestyleClickCallback
                        )
                    }
                } // end contentBackdrop Box

                val adaptiveChromeModifier = remember(layoutSpec.contentMaxWidthDp) {
                    layoutSpec.contentMaxWidthDp?.let { maxDp ->
                        Modifier.widthIn(max = maxDp.dp)
                    } ?: Modifier
                }
                val isHeaderBackdropVisible by remember(activeCollapseProgressState) {
                    derivedStateOf { activeCollapseProgressState.value > 0.001f }
                }
                val headerSurfaceTint = remember(colors.skyTop, colors.isLightSky) {
                    if (colors.isLightSky) {
                        lerp(colors.skyTop, Color(0xFF0F1E36), 0.35f).copy(alpha = 0.36f)
                    } else {
                        colors.skyTop.copy(alpha = 0.36f)
                    }
                }
                val headerFallbackColor = remember(colors.skyTop) {
                    lerp(colors.skyTop, Color(0xFF0F1E36), 0.30f).copy(alpha = 0.86f)
                }
                val headerHairlineColor = remember { Color.White.copy(alpha = 0.18f) }
                val headerShapeProvider: () -> Shape = remember { { RectangleShape } }
                val headerBlurEffects: BackdropEffectScope.() -> Unit = remember {
                    {
                        blur(radius = 22.dp.toPx())
                    }
                }
                val headerDrawSurface: DrawScope.() -> Unit = remember(headerSurfaceTint) {
                    { drawRect(headerSurfaceTint) }
                }

                Box(
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .fillMaxWidth()
                        .clipToBounds(),
                    contentAlignment = Alignment.TopCenter
                ) {
                    // Only attach the 22dp GPU blur scrim once scrolled past alpha > 0.001f
                    // so the idle top-of-page home screen pays zero header blur bandwidth.
                    if (isHeaderBackdropVisible) {
                        Box(
                            modifier = Modifier
                                .matchParentSize()
                                .graphicsLayer {
                                    alpha = activeCollapseProgressState.value
                                }
                                .then(
                                    if (supportsRenderEffect) {
                                        Modifier.drawPlainBackdrop(
                                            backdrop = overlayBackdrop,
                                            shape = headerShapeProvider,
                                            effects = headerBlurEffects,
                                            onDrawSurface = headerDrawSurface
                                        )
                                    } else {
                                        Modifier.drawBehind {
                                            drawRect(headerFallbackColor)
                                        }
                                    }
                                )
                        )
                    }

                    OriginTopHeaderBar(
                        location = location,
                        hasCurrentLocation = hasCurrentLocation,
                        onManageLocationsClick = onManageLocationsClick,
                        onAddClick = onAddLocationClick,
                        onAddCurrentLocationClick = onAddCurrentLocationClick,
                        onForceRefreshClick = { currentOnForceRefresh() },
                        onShareClick = {
                            if (location?.weather != null) {
                                shareSheetOpen = true
                            } else {
                                onShareClick()
                            }
                        },
                        onEditLocationClick = onEditLocationClick,
                        onSettingsClick = onSettingsClick,
                        onCardDisplayClick = onCardDisplayClick,
                        onOpenInOtherAppClick = onOpenInOtherAppClick,
                        temperatureUnit = temperatureUnit,
                        collapseProgressState = activeCollapseProgressState,
                        modifier = adaptiveChromeModifier
                    )

                    if (isHeaderBackdropVisible) {
                        Box(
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .fillMaxWidth()
                                .height(0.5.dp)
                                .graphicsLayer {
                                    alpha = activeCollapseProgressState.value
                                }
                                .drawBehind {
                                    drawRect(headerHairlineColor)
                                }
                        )
                    }
                }

            // Sleek OriginOS long-pull refresh pill right beneath the top header bar
            val showPullPill by remember(isRefreshing) {
                derivedStateOf {
                    isRefreshing || displayPullPxState.value > 12f
                }
            }
            val pullProgressProvider = remember(displayPullPxState, pullTriggerPx) {
                { (displayPullPxState.value / pullTriggerPx).coerceIn(0f, 1f) }
            }
            AnimatedVisibility(
                visible = showPullPill,
                enter = fadeIn(),
                exit = fadeOut(),
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(top = topHeaderHeight + 4.dp)
                    .graphicsLayer {
                        val pullPx = displayPullPxState.value
                        val progress = (pullPx / pullTriggerPx).coerceIn(0f, 1f)
                        translationY = if (isRefreshing) 0f else (pullPx * 0.08f)
                        alpha = if (isRefreshing) 1f else (progress * 1.4f).coerceIn(0f, 1f)
                    }
            ) {
                OriginPullRefreshIndicatorPill(
                    isRefreshing = isRefreshing,
                    progressProvider = pullProgressProvider
                )
            }

                OriginFloatingBottomBar(
                    indicatorIndex = indicatorIndex,
                    indicatorTotal = indicatorTotal,
                    isCurrentPosition = location?.isCurrentPosition == true,
                    onMapClick = onMapClick,
                    onPreviousLocation = onPreviousLocation,
                    onNextLocation = onNextLocation,
                    onManageLocationsClick = onManageLocationsClick,
                    isMotionReduced = motionReduced,
                    modifier = adaptiveChromeModifier.align(Alignment.BottomCenter)
                )
            }
        }

        if (location != null && activeDetailRequest != null) {
            val (chart, dayIdx) = activeDetailRequest!!
            OriginDetailBottomSheet(
                location = location,
                initialChart = chart,
                initialDailyIndex = dayIdx,
                pollenIndexSource = pollenIndexSource,
                onOpenFullScreen = { selectedChart, currentDay ->
                    activeDetailRequest = null
                    onOpenFullDetails(selectedChart, currentDay)
                },
                onDismiss = { activeDetailRequest = null }
            )
        }

        val activeLifestyleIndex = remember(activeLifestyleType, location, context) {
            val targetType = activeLifestyleType ?: return@remember null
            val loc = location ?: return@remember null
            LifestyleIndexCalculator.calculate(context, loc).firstOrNull { it.type.name == targetType }
        }
        activeLifestyleIndex?.let { item ->
            OriginLifestyleDetailSheet(
                index = item,
                onDismiss = { activeLifestyleType = null }
            )
        }

        if (shareSheetOpen && location?.weather != null) {
            OriginShareWeatherSheet(
                location = location,
                resourceProvider = resourceProvider,
                onShareTextFallback = onShareClick,
                onDismiss = { shareSheetOpen = false }
            )
        }
    }
}

@Composable
private fun OriginCityWeatherFeed(
    location: Location?,
    listState: LazyListState,
    layoutSpec: OriginHomeLayoutSpec,
    settings: SettingsManager,
    resourceProvider: ResourceProvider,
    sourceManager: SourceManager,
    temperatureUnit: org.breezyweather.unit.temperature.TemperatureUnit,
    topHeaderHeight: androidx.compose.ui.unit.Dp,
    navBottom: androidx.compose.ui.unit.Dp,
    collapseSpanPx: Float,
    motionReduced: Boolean,
    contentShiftPxProvider: () -> Float,
    longPullNestedScroll: NestedScrollConnection,
    nestedScrollInterop: NestedScrollConnection,
    onHeroHeightChanged: (Int) -> Unit,
    onOpenDetail: (DetailScreen, Int) -> Unit,
    onOpenAlert: (String?) -> Unit,
    onLifestyleClick: (LifestyleIndex) -> Unit,
) {
    val colors = OriginTheme.colors
    val typography = OriginTheme.typography
    val weather = location?.weather
    val hasWeather = weather != null
    val collapseProgressState = remember(listState, collapseSpanPx, hasWeather) {
        derivedStateOf {
            if (!hasWeather) {
                0f
            } else if (listState.firstVisibleItemIndex > 0) {
                1f
            } else {
                (listState.firstVisibleItemScrollOffset / collapseSpanPx).coerceIn(0f, 1f)
            }
        }
    }

    val configuredCards = remember(location, settings.cardDisplayList) {
        val raw = settings.cardDisplayList
        // Ensure legacy saved preferences still expose Highlights and Lifestyle when migrating
        val withOriginDefaults = buildList {
            if (CardDisplay.CARD_HIGHLIGHTS !in raw &&
                CardDisplay.CARD_FEELS_LIKE !in raw &&
                CardDisplay.CARD_AVERAGES !in raw &&
                CardDisplay.CARD_LIFESTYLE !in raw
            ) {
                addAll(raw)
                add(CardDisplay.CARD_FEELS_LIKE)
                add(CardDisplay.CARD_AVERAGES)
                add(CardDisplay.CARD_HIGHLIGHTS)
                add(CardDisplay.CARD_LIFESTYLE)
            } else {
                addAll(raw.filterNot { it == CardDisplay.CARD_HIGHLIGHTS })
                if (CardDisplay.CARD_HIGHLIGHTS in raw) {
                    add(CardDisplay.CARD_HIGHLIGHTS)
                }
            }
        }
        filterVisibleCards(withOriginDefaults, location)
    }

    val homeBlocks = remember(configuredCards, layoutSpec.bentoColumns) {
        groupCardsIntoBentoBlocks(configuredCards, layoutSpec.bentoColumns)
    }

    val adaptiveCardWidthModifier = Modifier
        .windowInsetsPadding(WindowInsets.displayCutout.only(WindowInsetsSides.Horizontal))
        .let { base ->
            layoutSpec.contentMaxWidthDp?.let { maxDp ->
                base.widthIn(max = maxDp.dp)
            } ?: base
        }
        .fillMaxWidth()

    LazyColumn(
        state = listState,
        modifier = Modifier
            .fillMaxSize()
            .graphicsLayer {
                translationY = contentShiftPxProvider()
            }
            .nestedScroll(longPullNestedScroll)
            .nestedScroll(nestedScrollInterop),
        contentPadding = PaddingValues(
            top = topHeaderHeight,
            bottom = navBottom + 104.dp
        ),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        if (location == null || weather == null) {
            item(key = "empty_state", contentType = "empty_state") {
                Box(
                    modifier = adaptiveCardWidthModifier
                        .padding(top = 120.dp, start = 24.dp, end = 24.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = stringResource(R.string.action_pull_down_to_refresh),
                        style = typography.bodyCompact,
                        color = colors.onGlassPrimary,
                        textAlign = TextAlign.Center
                    )
                }
            }
        } else {
            item(key = "hero", contentType = "hero") {
                Box(
                    modifier = adaptiveCardWidthModifier.onSizeChanged { size ->
                        onHeroHeightChanged(size.height)
                    }
                ) {
                    OriginHeroSection(
                        location = location,
                        temperatureUnit = temperatureUnit,
                        collapseProgressState = collapseProgressState,
                        isMotionReduced = motionReduced,
                        onAqiClick = {
                            onOpenDetail(DetailScreen.TAG_AIR_QUALITY, weather.todayIndex ?: 0)
                        },
                        onHeroTempClick = {
                            onOpenDetail(DetailScreen.TAG_CONDITIONS, weather.todayIndex ?: 0)
                        }
                    )
                }
            }

            val activeAlerts = weather.currentAlertList
            if (activeAlerts.isNotEmpty()) {
                item(key = "alert_banner", contentType = "alert_banner") {
                    Box(modifier = adaptiveCardWidthModifier.padding(horizontal = 16.dp)) {
                        OriginAlertBannerCard(
                            alerts = activeAlerts,
                            location = location,
                            onAlertClick = { alert -> onOpenAlert(alert.alertId) }
                        )
                    }
                }
            }

            homeBlocks.forEachIndexed { index, block ->
                when (block) {
                    is OriginHomeBlock.FullWidth -> {
                        item(
                            key = "full_${block.card.id}_$index",
                            contentType = block.card
                        ) {
                            Box(modifier = adaptiveCardWidthModifier.padding(horizontal = 16.dp)) {
                                RenderFullWidthCard(
                                    card = block.card,
                                    location = location,
                                    resourceProvider = resourceProvider,
                                    temperatureUnit = temperatureUnit,
                                    onOpenDetail = { screen, dayIdx ->
                                        onOpenDetail(screen, dayIdx ?: (weather.todayIndex ?: 0))
                                    },
                                    onLifestyleClick = onLifestyleClick
                                )
                            }
                        }
                    }
                    is OriginHomeBlock.BentoRow -> {
                        val rowKey = block.cards.joinToString("_") { it.id }
                        item(
                            key = "row_${rowKey}_$index",
                            contentType = "bento_row_${block.cards.size}"
                        ) {
                            Row(
                                modifier = adaptiveCardWidthModifier
                                    .height(IntrinsicSize.Max)
                                    .padding(horizontal = 16.dp),
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                for (col in 0 until layoutSpec.bentoColumns) {
                                    val card = block.cards.getOrNull(col)
                                    if (card != null) {
                                        RenderBentoHalfCard(
                                            card = card,
                                            location = location,
                                            temperatureUnit = temperatureUnit,
                                            onOpenDetail = { screen ->
                                                onOpenDetail(screen, weather.todayIndex ?: 0)
                                            },
                                            modifier = Modifier
                                                .weight(1f)
                                                .fillMaxHeight()
                                        )
                                    } else {
                                        Spacer(modifier = Modifier.weight(1f))
                                    }
                                }
                            }
                        }
                    }
                }
            }

            item(key = "attribution_footer", contentType = "attribution_footer") {
                val forecastSource = remember(location.forecastSource) {
                    sourceManager.getWeatherSource(location.forecastSource)
                }
                val attribution = forecastSource
                    ?.supportedFeatures
                    ?.get(SourceFeature.FORECAST)
                    ?: forecastSource?.name
                    ?: ""
                if (attribution.isNotBlank()) {
                    Text(
                        text = attribution,
                        style = typography.captionTabular,
                        color = colors.onGlassMuted,
                        textAlign = TextAlign.Center,
                        modifier = adaptiveCardWidthModifier
                            .padding(horizontal = 24.dp, vertical = 12.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun RenderFullWidthCard(
    card: CardDisplay,
    location: Location,
    resourceProvider: ResourceProvider,
    temperatureUnit: org.breezyweather.unit.temperature.TemperatureUnit,
    onOpenDetail: (DetailScreen, Int?) -> Unit,
    onLifestyleClick: (LifestyleIndex) -> Unit,
) {
    when (card) {
        CardDisplay.CARD_HIGHLIGHTS -> OriginHighlightsCard(
            location = location,
            temperatureUnit = temperatureUnit,
            onClick = { onOpenDetail(DetailScreen.TAG_CONDITIONS, null) }
        )
        CardDisplay.CARD_NOWCAST -> OriginNowcastCard(
            location = location,
            onClick = { onOpenDetail(DetailScreen.TAG_PRECIPITATION, null) }
        )
        CardDisplay.CARD_HOURLY_FORECAST -> OriginHourlySection(
            location = location,
            resourceProvider = resourceProvider,
            temperatureUnit = temperatureUnit,
            onOpenDetail = { screen -> onOpenDetail(screen, null) }
        )
        CardDisplay.CARD_DAILY_FORECAST -> OriginDailySection(
            location = location,
            resourceProvider = resourceProvider,
            temperatureUnit = temperatureUnit,
            onDayClick = { dayIdx -> onOpenDetail(DetailScreen.TAG_CONDITIONS, dayIdx) }
        )
        CardDisplay.CARD_AIR_QUALITY -> OriginAirQualityCard(
            location = location,
            onClick = { onOpenDetail(DetailScreen.TAG_AIR_QUALITY, null) }
        )
        CardDisplay.CARD_SUN -> OriginSunCard(
            location = location,
            onClick = { onOpenDetail(DetailScreen.TAG_SUN_MOON, null) }
        )
        CardDisplay.CARD_LIFESTYLE -> OriginLifestyleSection(
            location = location,
            onIndexClick = onLifestyleClick
        )
        else -> Unit
    }
}

@Composable
private fun RenderBentoHalfCard(
    card: CardDisplay,
    location: Location,
    temperatureUnit: org.breezyweather.unit.temperature.TemperatureUnit,
    onOpenDetail: (DetailScreen) -> Unit,
    modifier: Modifier = Modifier,
) {
    when (card) {
        CardDisplay.CARD_UV -> OriginUvCard(
            location = location,
            onClick = { onOpenDetail(DetailScreen.TAG_UV_INDEX) },
            modifier = modifier
        )
        CardDisplay.CARD_FEELS_LIKE -> OriginFeelsLikeCard(
            location = location,
            temperatureUnit = temperatureUnit,
            onClick = { onOpenDetail(DetailScreen.TAG_FEELS_LIKE) },
            modifier = modifier
        )
        CardDisplay.CARD_PRECIPITATION -> OriginPrecipitationCard(
            location = location,
            onClick = { onOpenDetail(DetailScreen.TAG_PRECIPITATION) },
            modifier = modifier
        )
        CardDisplay.CARD_HUMIDITY -> OriginHumidityCard(
            location = location,
            temperatureUnit = temperatureUnit,
            onClick = { onOpenDetail(DetailScreen.TAG_HUMIDITY) },
            modifier = modifier
        )
        CardDisplay.CARD_PRESSURE -> OriginPressureCard(
            location = location,
            onClick = { onOpenDetail(DetailScreen.TAG_PRESSURE) },
            modifier = modifier
        )
        CardDisplay.CARD_VISIBILITY -> OriginVisibilityCard(
            location = location,
            onClick = { onOpenDetail(DetailScreen.TAG_VISIBILITY) },
            modifier = modifier
        )
        CardDisplay.CARD_WIND -> OriginWindCard(
            location = location,
            onClick = { onOpenDetail(DetailScreen.TAG_WIND) },
            modifier = modifier
        )
        CardDisplay.CARD_MOON -> OriginMoonCard(
            location = location,
            onClick = { onOpenDetail(DetailScreen.TAG_SUN_MOON) },
            modifier = modifier
        )
        CardDisplay.CARD_AVERAGES -> OriginAveragesCard(
            location = location,
            temperatureUnit = temperatureUnit,
            onClick = { onOpenDetail(DetailScreen.TAG_CONDITIONS) },
            modifier = modifier
        )
        CardDisplay.CARD_POLLEN -> OriginPollenCard(
            location = location,
            onClick = { onOpenDetail(DetailScreen.TAG_POLLEN) },
            modifier = modifier
        )
        CardDisplay.CARD_CLOCK -> OriginClockCard(
            location = location,
            onClick = { onOpenDetail(DetailScreen.TAG_SUN_MOON) },
            modifier = modifier
        )
        else -> Unit
    }
}

private fun isFullWidthOriginCard(card: CardDisplay): Boolean = when (card) {
    CardDisplay.CARD_HIGHLIGHTS,
    CardDisplay.CARD_NOWCAST,
    CardDisplay.CARD_HOURLY_FORECAST,
    CardDisplay.CARD_DAILY_FORECAST,
    CardDisplay.CARD_AIR_QUALITY,
    CardDisplay.CARD_SUN,
    CardDisplay.CARD_LIFESTYLE,
    -> true
    else -> false
}

private fun filterVisibleCards(
    cards: List<CardDisplay>,
    location: Location?,
): List<CardDisplay> {
    val weather = location?.weather ?: return emptyList()
    return cards.filter { c ->
        when (c) {
            CardDisplay.CARD_NOWCAST -> weather.hasMinutelyPrecipitation && weather.minutelyForecast.size >= 3
            CardDisplay.CARD_DAILY_FORECAST -> weather.dailyForecast.isNotEmpty()
            CardDisplay.CARD_HOURLY_FORECAST -> weather.nextHourlyForecast.isNotEmpty()
            CardDisplay.CARD_PRECIPITATION -> {
                val cal = Date().toCalendarWithTimeZone(location.timeZone)
                val currentHour = cal[Calendar.HOUR_OF_DAY]
                val precipitation = if (currentHour < 5) {
                    weather.todayIndex?.let { idx ->
                        weather.dailyForecast.getOrElse(idx - 1) { null }?.night?.precipitation
                    }
                } else if (currentHour < 17) {
                    weather.today?.day?.precipitation
                } else {
                    weather.today?.night?.precipitation
                }
                precipitation?.total != null
            }
            CardDisplay.CARD_WIND -> weather.current?.wind?.isValid == true
            CardDisplay.CARD_AIR_QUALITY -> weather.validAirQuality != null
            CardDisplay.CARD_POLLEN -> weather.dailyForecast.isNotEmpty() && weather.today?.pollen?.isIndexValid == true
            CardDisplay.CARD_HUMIDITY -> weather.current?.relativeHumidity != null
            CardDisplay.CARD_UV -> (weather.current?.uV?.index ?: weather.today?.uV?.index) != null
            CardDisplay.CARD_VISIBILITY -> weather.current?.visibility != null
            CardDisplay.CARD_PRESSURE -> weather.current?.pressure != null
            CardDisplay.CARD_SUN -> weather.dailyForecast.isNotEmpty() && weather.today?.sun?.isValid == true
            CardDisplay.CARD_MOON -> weather.dailyForecast.isNotEmpty() &&
                (weather.today?.moon?.isValid == true || weather.today?.moonPhase?.isValid == true)
            CardDisplay.CARD_FEELS_LIKE -> weather.current?.temperature?.feelsLikeTemperature != null
            CardDisplay.CARD_AVERAGES -> weather.today?.day?.temperature?.temperature != null &&
                (weather.normals.isNotEmpty() || (weather.todayIndex ?: 0) > 0)
            CardDisplay.CARD_HIGHLIGHTS,
            CardDisplay.CARD_LIFESTYLE,
            CardDisplay.CARD_CLOCK,
            -> true
        }
    }
}

internal fun groupCardsIntoBentoBlocks(
    cards: List<CardDisplay>,
    columns: Int = 2,
): List<OriginHomeBlock> {
    val maxColumns = columns.coerceAtLeast(1)
    val result = mutableListOf<OriginHomeBlock>()
    val pending = mutableListOf<CardDisplay>()
    fun flushPending() {
        if (pending.isNotEmpty()) {
            result.add(OriginHomeBlock.BentoRow(pending.toList()))
            pending.clear()
        }
    }
    for (card in cards) {
        if (isFullWidthOriginCard(card)) {
            flushPending()
            result.add(OriginHomeBlock.FullWidth(card))
        } else {
            pending.add(card)
            if (pending.size == maxColumns) {
                flushPending()
            }
        }
    }
    flushPending()
    return result
}

@Composable
private fun OriginPullRefreshIndicatorPill(
    isRefreshing: Boolean,
    progressProvider: () -> Float,
) {
    val colors = OriginTheme.colors
    val typography = OriginTheme.typography
    val isReady by remember(progressProvider) {
        derivedStateOf { progressProvider() >= 1f }
    }
    val label = when {
        isRefreshing -> stringResource(R.string.origin_refreshing_now)
        isReady -> stringResource(R.string.origin_release_to_refresh)
        else -> stringResource(R.string.origin_pull_to_refresh_more)
    }

    Row(
        modifier = Modifier
            .originGlassSurface(
                shape = RoundedCornerShape(percent = 50),
                role = OriginGlassSurfaceRole.PILL,
                tintOverride = if (colors.isLightSky) null else colors.skyMid.copy(alpha = 0.62f),
                useOverlayBackdrop = true
            )
            .padding(horizontal = 14.dp, vertical = 7.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        if (isRefreshing) {
            CircularProgressIndicator(
                modifier = Modifier.size(14.dp),
                strokeWidth = 1.8.dp,
                color = colors.accentPrimary,
                trackColor = colors.glassDivider
            )
        } else {
            val arcColor = if (isReady) colors.accentPrimary else colors.onGlassSecondary
            val trackColor = colors.glassDivider
            Box(
                modifier = Modifier
                    .size(14.dp)
                    .drawWithCache {
                        val stroke = Stroke(width = 1.8.dp.toPx(), cap = StrokeCap.Round)
                        onDrawBehind {
                            val progress = progressProvider().coerceIn(0f, 1f)
                            drawArc(
                                color = trackColor,
                                startAngle = 0f,
                                sweepAngle = 360f,
                                useCenter = false,
                                style = stroke
                            )
                            drawArc(
                                color = arcColor,
                                startAngle = -90f,
                                sweepAngle = 360f * progress,
                                useCenter = false,
                                style = stroke
                            )
                        }
                    }
            )
        }
        Text(
            text = label,
            style = typography.bodyCompact.copy(
                fontSize = 12.sp,
                lineHeight = 16.sp,
                fontWeight = if (isReady || isRefreshing) FontWeight.Medium else FontWeight.Normal
            ),
            color = if (isReady || isRefreshing) colors.onGlassPrimary else colors.onGlassSecondary,
            maxLines = 1
        )
    }
}
