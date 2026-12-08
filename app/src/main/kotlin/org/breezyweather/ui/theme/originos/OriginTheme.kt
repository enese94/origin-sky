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

package org.breezyweather.ui.theme.originos

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.Build
import android.os.PowerManager
import androidx.activity.compose.LocalActivity
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.ProvidableCompositionLocal
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.Observer
import androidx.lifecycle.compose.LocalLifecycleOwner
import breezyweather.domain.location.model.Location
import breezyweather.domain.weather.reference.WeatherCode
import com.kyant.backdrop.Backdrop
import org.breezyweather.common.bus.EventBus
import org.breezyweather.common.extensions.isMotionReduced
import org.breezyweather.common.extensions.powerManager
import org.breezyweather.common.extensions.setSystemBarStyle
import org.breezyweather.common.options.appearance.OriginGlassStyle
import org.breezyweather.domain.location.model.isDaylight
import org.breezyweather.domain.settings.SettingsChangedMessage
import org.breezyweather.domain.settings.SettingsManager
import org.breezyweather.ui.theme.compose.BreezyWeatherTheme

val LocalOriginColorScheme = staticCompositionLocalOf {
    OriginColorTokens.fromWeather(WeatherCode.CLEAR, isDaylight = true)
}

val LocalOriginTypography = staticCompositionLocalOf {
    OriginTypography
}

val LocalIsOriginAtmosphericSurface = staticCompositionLocalOf {
    false
}

val LocalOriginGlassStyle = compositionLocalOf {
    OriginGlassStyle.LIQUID_GLASS
}

private val StaticLiquidPhaseState: State<Float> = mutableFloatStateOf(0.25f)

/**
 * Stable [State] indirection whose identity never changes across [shouldAnimateLiquidPhase]
 * toggles, so [LocalOriginLiquidPhase] (a `staticCompositionLocalOf`) never forces a full-tree
 * recomposition when the user scrolls past the sky span or opens/closes sheets.
 */
private class DelegatingFloatState(
    initial: State<Float>,
) : State<Float> {
    var delegate: State<Float> by mutableStateOf(initial)
    override val value: Float
        get() = delegate.value
}

val LocalOriginLiquidPhase = staticCompositionLocalOf<State<Float>> {
    StaticLiquidPhaseState
}

val LocalOriginAnimationsEnabled = compositionLocalOf {
    true
}

private val StaticZeroTiltState: State<Float> = mutableFloatStateOf(0f)

val LocalOriginTiltOffset: ProvidableCompositionLocal<State<Float>> = staticCompositionLocalOf {
    StaticZeroTiltState
}

/**
 * Live [Backdrop] capturing the background layer (live animated weather sky,
 * atmospheric backdrop, or live radar map) for real GPU glass rendering.
 */
val LocalOriginBackdrop = compositionLocalOf<Backdrop?> {
    null
}

/**
 * Live [Backdrop] capturing BOTH the background AND scrollable content underneath
 * floating chrome (header buttons, floating bottom bar, pull-to-refresh pill) so
 * overlays refract and blur scrolling cards in real time.
 */
val LocalOriginOverlayBackdrop = compositionLocalOf<Backdrop?> {
    null
}

object OriginTheme {
    val colors: OriginColorScheme
        @Composable
        @ReadOnlyComposable
        get() = LocalOriginColorScheme.current

    val typography: OriginTypographyScheme
        @Composable
        @ReadOnlyComposable
        get() = LocalOriginTypography.current

    val glassStyle: OriginGlassStyle
        @Composable
        @ReadOnlyComposable
        get() = LocalOriginGlassStyle.current
}

@Composable
fun OriginWeatherTheme(
    location: Location?,
    darkTheme: Boolean = isSystemInDarkTheme(),
    animateLiquidPhase: Boolean = false,
    content: @Composable () -> Unit,
) {
    OriginWeatherTheme(
        weatherCode = location?.weather?.current?.weatherCode,
        isDaylight = location?.isDaylight ?: true,
        darkTheme = darkTheme,
        animateLiquidPhase = animateLiquidPhase,
        content = content
    )
}

@Composable
fun OriginWeatherTheme(
    weatherCode: WeatherCode? = WeatherCode.CLEAR,
    isDaylight: Boolean = true,
    darkTheme: Boolean = isSystemInDarkTheme(),
    animateLiquidPhase: Boolean = false,
    content: @Composable () -> Unit,
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val settings = remember(context) { SettingsManager.getInstance(context) }
    var glassStyle by remember(context) { mutableStateOf(settings.originGlassStyle) }
    var elementsAnimationEnabled by remember(context) { mutableStateOf(settings.isElementsAnimationEnabled) }
    var motionReduced by remember(context) { mutableStateOf(context.isMotionReduced) }
    var powerSaveMode by remember(context) { mutableStateOf(context.powerManager.isPowerSaveMode) }

    DisposableEffect(context, lifecycleOwner) {
        val observer = Observer<SettingsChangedMessage> {
            val nextStyle = settings.originGlassStyle
            if (glassStyle != nextStyle) glassStyle = nextStyle
            val nextAnim = settings.isElementsAnimationEnabled
            if (elementsAnimationEnabled != nextAnim) elementsAnimationEnabled = nextAnim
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

    val animationsEnabled = elementsAnimationEnabled && !motionReduced && !powerSaveMode

    // HighlightStyle.Default shader requires API 33+; skip animating phase on older APIs,
    // static screens, reduced motion, or battery saver so zero frames/CPU are wasted.
    val shouldAnimateLiquidPhase = animateLiquidPhase &&
        Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
        glassStyle == OriginGlassStyle.LIQUID_GLASS &&
        animationsEnabled

    val rawLiquidPhaseState: State<Float> = if (shouldAnimateLiquidPhase) {
        val transition = rememberInfiniteTransition(label = "originLiquidGlassPhase")
        transition.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 9000, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "originLiquidPhaseValue"
        )
    } else {
        StaticLiquidPhaseState
    }
    val liquidPhaseState = remember { DelegatingFloatState(rawLiquidPhaseState) }
    SideEffect {
        if (liquidPhaseState.delegate !== rawLiquidPhaseState) {
            liquidPhaseState.delegate = rawLiquidPhaseState
        }
    }

    val originColors = remember(weatherCode, isDaylight, darkTheme) {
        OriginColorTokens.fromWeather(
            weatherCode = weatherCode,
            isDaylight = isDaylight,
            isDarkMode = darkTheme
        )
    }

    val surfaceContainerBase = remember(originColors) {
        lerp(originColors.skyTop, Color(0xFF0F1B33), 0.35f)
    }
    val materialColorScheme = remember(originColors, surfaceContainerBase) {
        darkColorScheme(
            primary = originColors.accentPrimary,
            secondary = originColors.accentSecondary,
            primaryContainer = originColors.accentPrimary.copy(alpha = 0.24f),
            onPrimaryContainer = originColors.onGlassPrimary,
            secondaryContainer = originColors.glassSurfaceElevated,
            onSecondaryContainer = originColors.onGlassPrimary,
            background = originColors.skyMid,
            surface = originColors.glassSurfacePrimary,
            surfaceVariant = originColors.glassSurfaceElevated,
            surfaceContainerLowest = originColors.skyTop,
            surfaceContainerLow = surfaceContainerBase.copy(alpha = 0.94f),
            surfaceContainer = surfaceContainerBase.copy(alpha = 0.96f),
            surfaceContainerHigh = lerp(surfaceContainerBase, Color(0xFF1E325A), 0.35f),
            surfaceContainerHighest = lerp(surfaceContainerBase, Color(0xFF263E6E), 0.50f),
            onPrimary = originColors.skyTop,
            onSecondary = originColors.skyTop,
            onBackground = originColors.onGlassPrimary,
            onSurface = originColors.onGlassPrimary,
            onSurfaceVariant = originColors.onGlassSecondary,
            outline = originColors.glassDivider,
            outlineVariant = originColors.glassDivider
        )
    }

    val materialTypography = remember { OriginTypography.toMaterial3Typography() }

    CompositionLocalProvider(
        LocalOriginColorScheme provides originColors,
        LocalOriginTypography provides OriginTypography,
        LocalIsOriginAtmosphericSurface provides true,
        LocalOriginGlassStyle provides glassStyle,
        LocalOriginLiquidPhase provides liquidPhaseState,
        LocalOriginAnimationsEnabled provides animationsEnabled,
        LocalContentColor provides originColors.onGlassPrimary
    ) {
        MaterialTheme(
            colorScheme = materialColorScheme,
            typography = materialTypography
        ) {
            CompositionLocalProvider(
                LocalContentColor provides originColors.onGlassPrimary,
                content = content
            )
        }
    }
}

/**
 * Shared atmospheric OriginOS theme wrapper for Settings, About, and auxiliary activities.
 * Defaults to a calm overcast-night palette when no live location is supplied, and accepts
 * live city weather + daylight state so Settings shares the active atmospheric sky palette.
 */
@Composable
fun OriginSettingsTheme(
    weatherCode: WeatherCode? = WeatherCode.PARTLY_CLOUDY,
    isDaylight: Boolean = false,
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    val activity = LocalActivity.current
    LaunchedEffect(activity) {
        activity?.window?.setSystemBarStyle(false)
    }
    OriginWeatherTheme(
        weatherCode = weatherCode,
        isDaylight = isDaylight,
        darkTheme = darkTheme,
        content = content
    )
}
