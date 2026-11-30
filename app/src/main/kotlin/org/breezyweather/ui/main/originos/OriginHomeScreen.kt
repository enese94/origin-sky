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
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.graphicsLayer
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
import com.kyant.backdrop.backdrops.layerBackdrop
import com.kyant.backdrop.backdrops.rememberCombinedBackdrop
import com.kyant.backdrop.backdrops.rememberLayerBackdrop
import kotlinx.coroutines.awaitCancellation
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
import org.breezyweather.ui.theme.originos.OriginGlassSurfaceRole
import org.breezyweather.ui.theme.originos.OriginTheme
import org.breezyweather.ui.theme.originos.OriginWeatherTheme
import org.breezyweather.ui.theme.originos.originGlassSurface
import org.breezyweather.ui.theme.resource.providers.ResourceProvider
import org.breezyweather.ui.theme.weatherView.WeatherView
import org.breezyweather.ui.theme.weatherView.WeatherViewController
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
    val listState = rememberLazyListState()
    val nestedScrollInterop = rememberNestedScrollInteropConnection()

    val currentOnForceRefresh by rememberUpdatedState(onForceRefresh)
    val currentIsRefreshing by rememberUpdatedState(isRefreshing)

    // Deliberate long downward pull only when gesture starts at the very top of the screen
    val pullTriggerPx = with(density) { 155.dp.toPx() }
    val maxPullPx = with(density) { 215.dp.toPx() }
    val dragMultiplier = 0.48f
    var gestureStartedAtTop by remember { mutableStateOf(false) }
    var isDraggingPull by remember { mutableStateOf(false) }
    var rawPullPx by remember { mutableFloatStateOf(0f) }
    var crossedHapticThreshold by remember { mutableStateOf(false) }
    var consumeNextPullFling by remember { mutableStateOf(false) }

    val displayPullPxState = animateFloatAsState(
        targetValue = if (isDraggingPull) rawPullPx else 0f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioNoBouncy,
            stiffness = Spring.StiffnessMediumLow
        ),
        label = "originPullRefreshOffset"
    )
    val contentShiftPxState = animateFloatAsState(
        targetValue = when {
            isRefreshing -> with(density) { 42.dp.toPx() }
            isDraggingPull -> (rawPullPx * 0.30f).coerceAtLeast(0f)
            else -> 0f
        },
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioNoBouncy,
            stiffness = Spring.StiffnessMediumLow
        ),
        label = "originPullContentShift"
    )

    val longPullNestedScroll = remember(pullTriggerPx, maxPullPx) {
        object : NestedScrollConnection {
            override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
                if (source != NestedScrollSource.UserInput || currentIsRefreshing) return Offset.Zero
                val atTop = listState.firstVisibleItemIndex == 0 && listState.firstVisibleItemScrollOffset == 0
                val isVerticalDown = available.y > 0f && (isDraggingPull || available.y > kotlin.math.abs(available.x) * 1.15f)
                if (isVerticalDown && gestureStartedAtTop && atTop) {
                    isDraggingPull = true
                    val next = (rawPullPx + available.y * dragMultiplier).coerceAtMost(maxPullPx)
                    if (!crossedHapticThreshold && next >= pullTriggerPx) {
                        crossedHapticThreshold = true
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    } else if (crossedHapticThreshold && next < pullTriggerPx * 0.92f) {
                        crossedHapticThreshold = false
                    }
                    rawPullPx = next
                    return Offset(x = 0f, y = available.y)
                }
                if (available.y < 0f && rawPullPx > 0f) {
                    val deltaPull = minOf(rawPullPx, -available.y * dragMultiplier)
                    rawPullPx = (rawPullPx - deltaPull).coerceAtLeast(0f)
                    if (rawPullPx <= 0.5f) {
                        rawPullPx = 0f
                        isDraggingPull = false
                        crossedHapticThreshold = false
                    }
                    return Offset(x = 0f, y = -(deltaPull / dragMultiplier))
                }
                return Offset.Zero
            }

            override suspend fun onPreFling(available: Velocity): Velocity {
                if (consumeNextPullFling || (isDraggingPull && rawPullPx > 0f)) {
                    consumeNextPullFling = false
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

    LaunchedEffect(listState) {
        snapshotFlow {
            listState.firstVisibleItemIndex > 0 || listState.firstVisibleItemScrollOffset > 0
        }.collect { canScrollUp ->
            onCanScrollUpChanged(canScrollUp)
        }
    }

    LaunchedEffect(location?.formattedId) {
        listState.scrollToItem(0)
    }

    val pollenIndexSource: PollenIndexSource? = remember(location) {
        location?.let {
            sourceManager.getPollenIndexSource(
                if (!it.pollenSource.isNullOrEmpty()) it.pollenSource!! else it.forecastSource
            )
        }
    }

    val weather = location?.weather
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

    val navBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val statusTop = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val isScrolled by remember {
        derivedStateOf {
            listState.firstVisibleItemIndex > 0 || listState.firstVisibleItemScrollOffset > 36
        }
    }
    val statusScrimAlphaState = animateFloatAsState(
        targetValue = if (isScrolled) 1f else 0f,
        label = "statusScrimAlpha"
    )

    OriginWeatherTheme(
        location = location,
        darkTheme = isDarkTheme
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

        val scrollFadeSpanPx = with(density) { statusTop.toPx() } + 500f
        val scrollRateState = remember(scrollFadeSpanPx) {
            derivedStateOf {
                val approxScrollY = listState.firstVisibleItemIndex * 280 + listState.firstVisibleItemScrollOffset
                (approxScrollY / scrollFadeSpanPx).coerceIn(0f, 1f)
            }
        }
        val isSkyVisible by remember(scrollRateState) {
            derivedStateOf { scrollRateState.value < 1f }
        }

        val skyState = remember(context) { OriginSkyCanvasState(context) }
        var canvasWidthPx by remember { mutableIntStateOf(0) }
        var canvasHeightPx by remember { mutableIntStateOf(0) }

        LaunchedEffect(skyState, weatherKind, daylight, shouldAnimateSky, canvasWidthPx, canvasHeightPx) {
            skyState.configure(weatherKind, daylight, shouldAnimateSky, canvasWidthPx, canvasHeightPx)
        }

        // Lifecycle-aware ~30fps sky animation loop; halts when animations are off,
        // battery saver is active, or the user has scrolled past the hero sky.
        LaunchedEffect(skyState, shouldAnimateSky, isSkyVisible, lifecycleOwner) {
            if (!shouldAnimateSky || !isSkyVisible) return@LaunchedEffect
            lifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                skyState.resetFrameClock()
                var lastTickNs = 0L
                while (true) {
                    withFrameNanos { frameTimeNs ->
                        if (lastTickNs == 0L || frameTimeNs - lastTickNs >= 33_000_000L) {
                            lastTickNs = frameTimeNs
                            skyState.step(frameTimeNs)
                        }
                    }
                }
            }
        }

        // Register gravity sensor only while sky animations are active and visible
        LaunchedEffect(skyState, context, gravitySensorEnabled, shouldAnimateSky, isSkyVisible, lifecycleOwner) {
            if (!gravitySensorEnabled || !shouldAnimateSky || !isSkyVisible) {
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
            LocalOriginOverlayBackdrop provides if (supportsRenderEffect) overlayBackdrop else null
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .pointerInput(listState) {
                        awaitEachGesture {
                            awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
                            gestureStartedAtTop = listState.firstVisibleItemIndex == 0 &&
                                listState.firstVisibleItemScrollOffset == 0
                            crossedHapticThreshold = false
                            consumeNextPullFling = false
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
                                val hadActivePull = isDraggingPull && rawPullPx > 0f
                                val shouldTrigger = releasedNormally &&
                                    hadActivePull &&
                                    rawPullPx >= pullTriggerPx &&
                                    !currentIsRefreshing
                                consumeNextPullFling = releasedNormally && hadActivePull
                                isDraggingPull = false
                                rawPullPx = 0f
                                crossedHapticThreshold = false
                                gestureStartedAtTop = false
                                if (shouldTrigger) {
                                    currentOnForceRefresh()
                                }
                            }
                        }
                    }
            ) {
                val topHeaderHeight = statusTop + 60.dp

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
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .then(if (supportsRenderEffect) Modifier.layerBackdrop(cardsBackdrop) else Modifier)
                ) {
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
                                translationY = contentShiftPxState.value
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
                    item(key = "empty_state") {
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
                    item(key = "hero") {
                        Box(modifier = adaptiveCardWidthModifier) {
                            OriginHeroSection(
                                location = location,
                                temperatureUnit = temperatureUnit,
                                onAqiClick = {
                                    activeDetailRequest = DetailScreen.TAG_AIR_QUALITY to (weather.todayIndex ?: 0)
                                },
                                onHeroTempClick = {
                                    activeDetailRequest = DetailScreen.TAG_CONDITIONS to (weather.todayIndex ?: 0)
                                }
                            )
                        }
                    }

                    val activeAlerts = weather.currentAlertList
                    if (activeAlerts.isNotEmpty()) {
                        item(key = "alert_banner") {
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
                                item(key = "full_${block.card.id}_$index") {
                                    Box(modifier = adaptiveCardWidthModifier.padding(horizontal = 16.dp)) {
                                        RenderFullWidthCard(
                                            card = block.card,
                                            location = location,
                                            resourceProvider = resourceProvider,
                                            temperatureUnit = temperatureUnit,
                                            onOpenDetail = { screen, dayIdx ->
                                                activeDetailRequest = screen to (dayIdx ?: (weather.todayIndex ?: 0))
                                            },
                                            onLifestyleClick = { activeLifestyleType = it.type.name }
                                        )
                                    }
                                }
                            }
                            is OriginHomeBlock.BentoRow -> {
                                val rowKey = block.cards.joinToString("_") { it.id }
                                item(key = "row_${rowKey}_$index") {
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
                                                        activeDetailRequest = screen to (weather.todayIndex ?: 0)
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

                    item(key = "attribution_footer") {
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
            } // end contentBackdrop Box

                val adaptiveChromeModifier = layoutSpec.contentMaxWidthDp?.let { maxDp ->
                    Modifier.widthIn(max = maxDp.dp)
                } ?: Modifier
                val topScrimBrush = remember(colors.skyTop) {
                    Brush.verticalGradient(
                        colorStops = arrayOf(
                            0f to colors.skyTop.copy(alpha = 0.98f),
                            0.80f to colors.skyTop.copy(alpha = 0.92f),
                            1f to Color.Transparent
                        )
                    )
                }
                Box(
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .fillMaxWidth()
                        .drawBehind {
                            val alpha = statusScrimAlphaState.value.coerceIn(0f, 1f)
                            if (alpha > 0.001f) {
                                drawRect(brush = topScrimBrush, alpha = alpha)
                            }
                        },
                    contentAlignment = Alignment.TopCenter
                ) {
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
                    modifier = adaptiveChromeModifier
                )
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
            Canvas(modifier = Modifier.size(14.dp)) {
                val progress = progressProvider().coerceIn(0f, 1f)
                val stroke = Stroke(width = 1.8.dp.toPx(), cap = StrokeCap.Round)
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
