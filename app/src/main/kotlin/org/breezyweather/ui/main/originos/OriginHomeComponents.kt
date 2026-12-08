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

import android.text.format.DateUtils
import android.util.LruCache
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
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
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.PlaylistAdd
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.EditLocationAlt
import androidx.compose.material.icons.outlined.FormatListBulleted
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Map
import androidx.compose.material.icons.outlined.MoreHoriz
import androidx.compose.material.icons.outlined.MoreVert
import androidx.compose.material.icons.outlined.MyLocation
import androidx.compose.material.icons.outlined.OpenInNew
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.ShowChart
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material.icons.outlined.WaterDrop
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import breezyweather.domain.location.model.Location
import breezyweather.domain.weather.model.Alert
import breezyweather.domain.weather.reference.WeatherCode
import org.breezyweather.R
import org.breezyweather.common.extensions.currentLocale
import org.breezyweather.common.extensions.formatMeasure
import org.breezyweather.common.extensions.formatValue
import org.breezyweather.common.extensions.getFormattedTime
import org.breezyweather.common.extensions.is12Hour
import org.breezyweather.common.extensions.isMotionReduced
import org.breezyweather.common.extensions.toBitmap
import org.breezyweather.domain.location.model.getPlace
import org.breezyweather.domain.settings.SettingsManager
import org.breezyweather.domain.weather.model.getColor
import org.breezyweather.domain.weather.model.getIndex
import org.breezyweather.domain.weather.model.getLevel
import org.breezyweather.domain.weather.model.getMinutelyDescription
import org.breezyweather.domain.weather.model.getMinutelyTitle
import org.breezyweather.domain.weather.model.getName
import org.breezyweather.domain.weather.model.getUVColor
import org.breezyweather.domain.weather.model.validAirQuality
import org.breezyweather.domain.weather.originos.HighlightsGenerator
import org.breezyweather.domain.weather.originos.YesterdayComparisonHelper
import org.breezyweather.ui.theme.originos.OriginGlassSpecs
import org.breezyweather.ui.theme.originos.OriginGlassSurfaceRole
import org.breezyweather.ui.theme.originos.OriginTheme
import org.breezyweather.ui.theme.originos.originGlassSurface
import org.breezyweather.ui.theme.originos.components.OriginGlassCard
import org.breezyweather.ui.theme.originos.components.OriginGlassPill
import org.breezyweather.ui.theme.originos.components.OriginSectionHeader
import org.breezyweather.ui.theme.resource.ResourceHelper
import org.breezyweather.ui.theme.resource.providers.ResourceProvider
import org.breezyweather.unit.formatting.UnitWidth
import org.breezyweather.unit.precipitation.PrecipitationUnit
import org.breezyweather.unit.precipitation.toPrecipitation
import org.breezyweather.unit.temperature.TemperatureUnit
import java.util.Locale
import kotlin.math.ceil
import kotlin.math.max
import kotlin.math.roundToInt

private val StaticZeroFloatState: State<Float> = mutableFloatStateOf(0f)
private val HeaderMenuShape = RoundedCornerShape(22.dp)

private data class OriginWeatherIconCacheKey(
    val providerPackage: String,
    val weatherCode: WeatherCode,
    val isDaylight: Boolean,
    val sizePx: Int,
)

/**
 * Shared bounded [LruCache] of rasterized weather icon [ImageBitmap]s so the 24 hourly
 * and 15 daily forecast slots reuse identical icons instead of rasterizing duplicates.
 */
private object OriginWeatherIconBitmapCache {
    private const val MAX_CACHE_KB = 3 * 1024 // 3 MB

    private val cache = object : LruCache<OriginWeatherIconCacheKey, ImageBitmap>(MAX_CACHE_KB) {
        override fun sizeOf(key: OriginWeatherIconCacheKey, value: ImageBitmap): Int =
            ((value.width * value.height * 4) / 1024).coerceAtLeast(1)
    }

    fun getOrCreate(
        provider: ResourceProvider,
        weatherCode: WeatherCode,
        isDaylight: Boolean,
        sizePx: Int,
    ): ImageBitmap {
        val key = OriginWeatherIconCacheKey(
            providerPackage = provider.packageName,
            weatherCode = weatherCode,
            isDaylight = isDaylight,
            sizePx = sizePx
        )
        cache.get(key)?.let { return it }
        val rendered = ResourceHelper.getWeatherIcon(provider, weatherCode, isDaylight)
            .toBitmap(sizePx, sizePx)
            .asImageBitmap()
        cache.put(key, rendered)
        return rendered
    }
}

@Composable
fun OriginWeatherIcon(
    provider: ResourceProvider,
    weatherCode: WeatherCode?,
    isDaylight: Boolean,
    size: Dp = 26.dp,
    modifier: Modifier = Modifier,
) {
    val px = with(LocalDensity.current) { size.roundToPx().coerceAtLeast(24) }
    val bitmap: ImageBitmap? = remember(provider.packageName, weatherCode, isDaylight, px) {
        weatherCode?.let {
            OriginWeatherIconBitmapCache.getOrCreate(
                provider = provider,
                weatherCode = it,
                isDaylight = isDaylight,
                sizePx = px
            )
        }
    }
    if (bitmap != null) {
        Image(
            bitmap = bitmap,
            contentDescription = null,
            modifier = modifier.size(size)
        )
    } else {
        Spacer(modifier = modifier.size(size))
    }
}

@Composable
fun OriginTopHeaderBar(
    location: Location?,
    onManageLocationsClick: () -> Unit,
    onAddClick: () -> Unit,
    onShareClick: () -> Unit,
    onEditLocationClick: () -> Unit,
    onSettingsClick: () -> Unit,
    onCardDisplayClick: () -> Unit,
    onOpenInOtherAppClick: () -> Unit,
    modifier: Modifier = Modifier,
    hasCurrentLocation: Boolean = true,
    onAddCurrentLocationClick: () -> Unit = {},
    onForceRefreshClick: () -> Unit = {},
    temperatureUnit: TemperatureUnit? = null,
    collapseProgressState: State<Float> = StaticZeroFloatState,
) {
    val context = LocalContext.current
    val density = LocalDensity.current
    val locale = currentLocale()
    val is12Hour = is12Hour()
    val colors = OriginTheme.colors
    val typography = OriginTheme.typography
    val statusTop = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    var menuExpanded by remember { mutableStateOf(false) }

    val effectiveTemperatureUnit = temperatureUnit ?: remember(context, location) {
        SettingsManager.getInstance(context).getTemperatureUnit(context)
    }
    val weather = location?.weather
    val compactTelemetry = remember(weather, effectiveTemperatureUnit, context) {
        val currentTempText = weather?.current?.temperature?.temperature?.formatMeasure(
            context = context,
            unit = effectiveTemperatureUnit,
            valueWidth = UnitWidth.NARROW,
            unitWidth = UnitWidth.NARROW
        )
        val conditionText = weather?.current?.weatherText?.takeIf { it.isNotBlank() }
            ?: weather?.today?.day?.weatherText?.takeIf { it.isNotBlank() }
        listOfNotNull(currentTempText, conditionText).joinToString(" · ")
    }
    val titleCenterShiftPx = remember(density) { with(density) { 7.dp.toPx() } }
    val titleShadow = remember {
        Shadow(
            color = Color(0x220F172A),
            offset = Offset(0f, 1.5f),
            blurRadius = 6f
        )
    }

    Row(
        modifier = modifier
            .fillMaxWidth()
            .windowInsetsPadding(WindowInsets.displayCutout.only(WindowInsetsSides.Horizontal))
            .padding(top = statusTop + 10.dp, start = 18.dp, end = 18.dp, bottom = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        OriginHeaderActionIcon(
            icon = Icons.AutoMirrored.Outlined.PlaylistAdd,
            contentDescription = stringResource(R.string.action_location_list),
            onClick = onManageLocationsClick
        )

        Column(
            modifier = Modifier
                .weight(1f)
                .heightIn(min = 48.dp)
                .padding(horizontal = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Row(
                modifier = if (compactTelemetry.isNotEmpty()) {
                    Modifier.graphicsLayer {
                        val p = collapseProgressState.value
                        val t = ((p - 0.35f) / 0.65f).coerceIn(0f, 1f)
                        translationY = (1f - t) * titleCenterShiftPx
                    }
                } else {
                    Modifier
                },
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (location?.isCurrentPosition == true) {
                    Icon(
                        imageVector = Icons.Outlined.MyLocation,
                        contentDescription = stringResource(R.string.location_current),
                        tint = colors.onGlassPrimary,
                        modifier = Modifier.size(14.dp)
                    )
                    Spacer(modifier = Modifier.width(5.dp))
                }
                Text(
                    text = location?.getPlace(context) ?: stringResource(R.string.app_name),
                    style = typography.cityTitle.copy(
                        fontSize = 18.sp,
                        lineHeight = 22.sp,
                        fontWeight = FontWeight.Medium,
                        shadow = titleShadow
                    ),
                    color = colors.onGlassPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            if (compactTelemetry.isNotEmpty()) {
                Text(
                    text = compactTelemetry,
                    style = typography.captionTabular.copy(
                        fontSize = 11.5.sp,
                        lineHeight = 14.sp,
                        fontWeight = FontWeight.Medium
                    ),
                    color = colors.onGlassSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.graphicsLayer {
                        val p = collapseProgressState.value
                        val t = ((p - 0.35f) / 0.65f).coerceIn(0f, 1f)
                        alpha = t
                        translationY = (1f - t) * 10f
                    }
                )
            }
        }

        Box {
            OriginHeaderActionIcon(
                icon = Icons.Outlined.MoreVert,
                contentDescription = stringResource(R.string.action_more),
                onClick = { menuExpanded = true }
            )
            val glassStyle = OriginTheme.glassStyle
            val menuSpec = remember(glassStyle, colors) {
                OriginGlassSpecs.resolve(
                    style = glassStyle,
                    colors = colors,
                    role = OriginGlassSurfaceRole.MENU
                )
            }
            DropdownMenu(
                expanded = menuExpanded,
                onDismissRequest = { menuExpanded = false },
                containerColor = menuSpec.modalContainerColor,
                shape = HeaderMenuShape,
                tonalElevation = 0.dp,
                shadowElevation = 14.dp
            ) {
                val itemStyle = typography.bodyCompact.copy(
                    fontSize = 14.5.sp,
                    fontWeight = FontWeight.Medium
                )
                val itemTint = colors.onGlassPrimary.copy(alpha = 0.90f)
                if (!hasCurrentLocation) {
                    DropdownMenuItem(
                        text = {
                            Text(
                                text = stringResource(R.string.action_add_current_location),
                                style = itemStyle,
                                color = colors.accentPrimary
                            )
                        },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Outlined.MyLocation,
                                contentDescription = null,
                                tint = colors.accentPrimary,
                                modifier = Modifier.size(20.dp)
                            )
                        },
                        onClick = {
                            menuExpanded = false
                            onAddCurrentLocationClick()
                        }
                    )
                }
                DropdownMenuItem(
                    text = {
                        Text(
                            text = stringResource(R.string.action_add_new_location),
                            style = itemStyle,
                            color = colors.onGlassPrimary
                        )
                    },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Outlined.Add,
                            contentDescription = null,
                            tint = itemTint,
                            modifier = Modifier.size(20.dp)
                        )
                    },
                    onClick = {
                        menuExpanded = false
                        onAddClick()
                    }
                )
                if (location != null) {
                    DropdownMenuItem(
                        text = {
                            Text(
                                text = stringResource(R.string.origin_action_refresh_now),
                                style = itemStyle,
                                color = colors.accentPrimary
                            )
                        },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Outlined.Refresh,
                                contentDescription = null,
                                tint = colors.accentPrimary,
                                modifier = Modifier.size(20.dp)
                            )
                        },
                        onClick = {
                            menuExpanded = false
                            onForceRefreshClick()
                        }
                    )
                    DropdownMenuItem(
                        text = {
                            Text(
                                text = stringResource(R.string.origin_share_weather),
                                style = itemStyle,
                                color = colors.onGlassPrimary
                            )
                        },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Outlined.Share,
                                contentDescription = null,
                                tint = itemTint,
                                modifier = Modifier.size(20.dp)
                            )
                        },
                        onClick = {
                            menuExpanded = false
                            onShareClick()
                        }
                    )
                    DropdownMenuItem(
                        text = {
                            Text(
                                text = stringResource(R.string.action_edit_location),
                                style = itemStyle,
                                color = colors.onGlassPrimary
                            )
                        },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Outlined.EditLocationAlt,
                                contentDescription = null,
                                tint = itemTint,
                                modifier = Modifier.size(20.dp)
                            )
                        },
                        onClick = {
                            menuExpanded = false
                            onEditLocationClick()
                        }
                    )
                    DropdownMenuItem(
                        text = {
                            Text(
                                text = stringResource(R.string.action_open_in_other_app),
                                style = itemStyle,
                                color = colors.onGlassPrimary
                            )
                        },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Outlined.OpenInNew,
                                contentDescription = null,
                                tint = itemTint,
                                modifier = Modifier.size(20.dp)
                            )
                        },
                        onClick = {
                            menuExpanded = false
                            onOpenInOtherAppClick()
                        }
                    )
                }
                DropdownMenuItem(
                    text = {
                        Text(
                            text = stringResource(R.string.settings_main_cards_title),
                            style = itemStyle,
                            color = colors.onGlassPrimary
                        )
                    },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Outlined.Tune,
                            contentDescription = null,
                            tint = itemTint,
                            modifier = Modifier.size(20.dp)
                        )
                    },
                    onClick = {
                        menuExpanded = false
                        onCardDisplayClick()
                    }
                )
                DropdownMenuItem(
                    text = {
                        Text(
                            text = stringResource(R.string.action_settings),
                            style = itemStyle,
                            color = colors.onGlassPrimary
                        )
                    },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Outlined.Settings,
                            contentDescription = null,
                            tint = itemTint,
                            modifier = Modifier.size(20.dp)
                        )
                    },
                    onClick = {
                        menuExpanded = false
                        onSettingsClick()
                    }
                )
            }
        }
    }
}

@Composable
private fun OriginHeaderActionIcon(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
) {
    val colors = OriginTheme.colors
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    Box(
        modifier = Modifier
            .size(48.dp)
            .clip(CircleShape)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = onClick
            ),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .size(40.dp)
                .originGlassSurface(
                    shape = CircleShape,
                    role = OriginGlassSurfaceRole.CIRCLE_BUTTON,
                    isPressed = isPressed,
                    useOverlayBackdrop = true
                ),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = contentDescription,
                tint = colors.onGlassPrimary,
                modifier = Modifier.size(20.dp)
            )
        }
    }
}

@Composable
fun OriginHeroSection(
    location: Location,
    temperatureUnit: TemperatureUnit,
    onAqiClick: () -> Unit,
    onHeroTempClick: () -> Unit,
    modifier: Modifier = Modifier,
    collapseProgressState: State<Float> = StaticZeroFloatState,
    isMotionReduced: Boolean? = null,
) {
    val context = LocalContext.current
    val reducedMotion = isMotionReduced ?: context.isMotionReduced
    val colors = OriginTheme.colors
    val typography = OriginTheme.typography
    val weather = location.weather ?: return
    val current = weather.current

    val heroShadow = remember {
        Shadow(
            color = Color(0x260F172A),
            offset = Offset(0f, 3f),
            blurRadius = 10f
        )
    }

    val tempNumberStr = current?.temperature?.temperature?.formatValue(
        context,
        temperatureUnit,
        UnitWidth.NARROW
    ) ?: "--"
    val unitStr = current?.temperature?.temperature?.formatMeasure(
        context,
        temperatureUnit,
        UnitWidth.NARROW,
        UnitWidth.SHORT
    )?.removePrefix(tempNumberStr)?.trim()?.ifEmpty { null } ?: "°"
    val feelsLikeText = current?.temperature?.feelsLikeTemperature?.formatMeasure(
        context,
        temperatureUnit,
        UnitWidth.NARROW,
        UnitWidth.SHORT
    )

    val todayLow = weather.today?.night?.temperature?.temperature
        ?.formatValue(context, temperatureUnit, UnitWidth.NARROW)
    val todayHigh = weather.today?.day?.temperature?.temperature
        ?.formatMeasure(context, temperatureUnit, UnitWidth.NARROW, UnitWidth.SHORT)
    val rangeText = if (todayLow != null && todayHigh != null) "$todayLow ~ $todayHigh" else null

    val uvObj = current?.uV ?: weather.today?.uV
    val uvLevel = uvObj?.getLevel(context)
    val uvColor = uvObj?.let { Color(it.getUVColor(context)) } ?: colors.accentPrimary

    val validAqi = weather.validAirQuality
    val aqiIndex = validAqi?.getIndex()
    val aqiName = validAqi?.getName(context)
    val aqiColor = validAqi?.let { Color(it.getColor(context)) }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .graphicsLayer {
                val p = collapseProgressState.value
                alpha = (1f - p * 1.15f).coerceIn(0f, 1f)
                val s = 1f - 0.14f * p
                scaleX = s
                scaleY = s
                translationY = -p * 24f
            }
            .padding(top = 6.dp, bottom = 12.dp, start = 18.dp, end = 18.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // Top-left OriginOS compact status badge (UV / AQI) under header icon
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.Start
        ) {
            if (!uvLevel.isNullOrBlank()) {
                OriginHeroBadgeChip(
                    tag = "UV",
                    label = uvLevel,
                    underlineColor = uvColor,
                    onClick = onHeroTempClick
                )
            } else if (aqiIndex != null && !aqiName.isNullOrBlank()) {
                val aqiLabel = stringResource(R.string.air_quality_index_short)
                OriginHeroBadgeChip(
                    tag = "$aqiLabel $aqiIndex",
                    label = aqiName,
                    underlineColor = aqiColor ?: colors.accentPrimary,
                    onClick = onAqiClick
                )
            }
        }

        Spacer(modifier = Modifier.height(22.dp))

        val conditionText = current?.weatherText ?: weather.today?.day?.weatherText
        val headlineMeta = listOfNotNull(conditionText?.ifBlank { null }, rangeText).joinToString("  ")
        if (headlineMeta.isNotEmpty()) {
            Text(
                text = headlineMeta,
                style = typography.bodyCompact.copy(
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Medium,
                    shadow = heroShadow
                ),
                color = colors.onGlassPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }

        Spacer(modifier = Modifier.height(2.dp))

        // Main vivo OriginOS hero readout: giant clean number + right-hand °C & Feels-like stack
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
            modifier = Modifier.clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onHeroTempClick
            )
        ) {
            val heroTempStyle = remember(typography.heroTemperature, heroShadow) {
                typography.heroTemperature.copy(
                    fontSize = 86.sp,
                    lineHeight = 90.sp,
                    fontWeight = FontWeight.Light,
                    letterSpacing = (-2).sp,
                    shadow = heroShadow
                )
            }
            AnimatedContent(
                targetState = location.formattedId to tempNumberStr,
                transitionSpec = {
                    if (reducedMotion) {
                        EnterTransition.None togetherWith ExitTransition.None
                    } else {
                        (fadeIn(animationSpec = tween(durationMillis = 220)) +
                            slideInVertically(animationSpec = tween(durationMillis = 240)) { it / 4 })
                            .togetherWith(
                                fadeOut(animationSpec = tween(durationMillis = 160)) +
                                    slideOutVertically(animationSpec = tween(durationMillis = 200)) { -it / 4 }
                            )
                    }.using(SizeTransform(clip = false))
                },
                label = "heroTemperatureTransition"
            ) { (_, displayTemp) ->
                Text(
                    text = displayTemp,
                    style = heroTempStyle,
                    color = colors.onGlassPrimary
                )
            }
            Spacer(modifier = Modifier.width(6.dp))
            Column(
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = unitStr,
                    style = typography.bodyCompact.copy(
                        fontSize = 24.sp,
                        fontWeight = FontWeight.Light
                    ),
                    color = colors.onGlassMuted
                )
                if (feelsLikeText != null) {
                    Column {
                        Text(
                            text = stringResource(R.string.origin_feels_like_title),
                            style = typography.captionTabular.copy(fontSize = 11.sp),
                            color = colors.onGlassMuted
                        )
                        Text(
                            text = feelsLikeText,
                            style = typography.captionTabular.copy(
                                fontSize = 12.5.sp,
                                fontWeight = FontWeight.Medium
                            ),
                            color = colors.onGlassSecondary
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        if (aqiIndex != null && !aqiName.isNullOrBlank() && !uvLevel.isNullOrBlank()) {
            Spacer(modifier = Modifier.height(6.dp))
            OriginGlassPill(
                text = "${stringResource(R.string.air_quality)} $aqiIndex · $aqiName",
                onClick = onAqiClick,
                containerColor = Color(0x1CFFFFFF),
                trailingContent = {
                    if (aqiColor != null) {
                        Box(
                            modifier = Modifier
                                .size(7.dp)
                                .clip(CircleShape)
                                .background(aqiColor)
                        )
                    }
                }
            )
        }
    }
}

@Composable
private fun OriginHeroBadgeChip(
    tag: String,
    label: String,
    underlineColor: Color,
    onClick: () -> Unit,
) {
    val colors = OriginTheme.colors
    val typography = OriginTheme.typography
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    Row(
        modifier = Modifier
            .originGlassSurface(
                shape = RoundedCornerShape(percent = 50),
                role = OriginGlassSurfaceRole.PILL,
                isPressed = isPressed
            )
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = onClick
            )
            .padding(horizontal = 12.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = tag,
                style = typography.captionTabular.copy(fontSize = 11.sp, fontWeight = FontWeight.SemiBold),
                color = colors.onGlassPrimary
            )
            Box(
                modifier = Modifier
                    .width(16.dp)
                    .height(2.dp)
                    .clip(RoundedCornerShape(1.dp))
                    .background(underlineColor)
            )
        }
        Spacer(modifier = Modifier.width(8.dp))
        Text(
            text = label,
            style = typography.captionTabular.copy(fontSize = 12.5.sp, fontWeight = FontWeight.Medium),
            color = colors.onGlassSecondary
        )
    }
}

@Composable
fun OriginAlertBannerCard(
    alerts: List<Alert>,
    location: Location,
    onAlertClick: (Alert) -> Unit,
    modifier: Modifier = Modifier,
) {
    if (alerts.isEmpty()) return
    val locale = currentLocale()
    val is12Hour = is12Hour()
    val colors = OriginTheme.colors
    val typography = OriginTheme.typography
    val topAlert = alerts.first()
    val alertColor = Color(topAlert.color)

    val activeAlertsText = if (alerts.size > 1) {
        stringResource(R.string.origin_active_alerts_count, alerts.size)
    } else {
        ""
    }
    val endDateText = if (topAlert.endDate != null) {
        topAlert.endDate!!.getFormattedTime(location, locale, is12Hour)
    } else {
        ""
    }

    OriginGlassCard(
        modifier = modifier,
        elevated = true,
        contentPadding = PaddingValues(horizontal = 18.dp, vertical = 14.dp),
        onClick = { onAlertClick(topAlert) }
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(CircleShape)
                    .background(alertColor.copy(alpha = 0.24f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Outlined.WarningAmber,
                    contentDescription = null,
                    tint = alertColor,
                    modifier = Modifier.size(20.dp)
                )
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = topAlert.headline ?: topAlert.description ?: "",
                    style = typography.bodyCompact.copy(fontWeight = FontWeight.SemiBold),
                    color = colors.onGlassPrimary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                val timeMeta = buildString {
                    if (alerts.size > 1) {
                        append(activeAlertsText)
                    } else if (topAlert.endDate != null) {
                        append(endDateText)
                    } else if (!topAlert.source.isNullOrBlank()) {
                        append(topAlert.source)
                    }
                }
                if (timeMeta.isNotBlank()) {
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = timeMeta,
                        style = typography.captionTabular,
                        color = colors.onGlassSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

@Composable
fun OriginHighlightsCard(
    location: Location,
    temperatureUnit: TemperatureUnit,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val colors = OriginTheme.colors
    val typography = OriginTheme.typography
    val summary = remember(location, temperatureUnit) {
        HighlightsGenerator.generate(context, location, temperatureUnit)
    } ?: return

    OriginGlassCard(
        modifier = modifier,
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 16.dp),
        onClick = onClick
    ) {
        OriginSectionHeader(
            title = stringResource(R.string.origin_highlights_title),
            imageVector = Icons.Outlined.AutoAwesome,
            iconTint = colors.accentSecondary
        )
        Spacer(modifier = Modifier.height(10.dp))
        Text(
            text = summary,
            style = typography.bodyCompact.copy(fontSize = 15.sp, lineHeight = 22.sp),
            color = colors.onGlassPrimary
        )
    }
}

@Composable
fun OriginNowcastCard(
    location: Location,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val locale = currentLocale()
    val is12Hour = is12Hour()
    val weather = location.weather ?: return
    val minutely = weather.minutelyForecast
    if (minutely.size < 3) return
    val colors = OriginTheme.colors
    val typography = OriginTheme.typography
    val settings = remember(context) { SettingsManager.getInstance(context) }
    val precipitationUnit = settings.getPrecipitationUnit(context)

    val intensitiesInUnit = remember(minutely, precipitationUnit) {
        minutely.map { (it.precipitationIntensity?.toDouble(precipitationUnit) ?: 0.0).coerceAtLeast(0.0) }
    }
    val peakEntry = remember(minutely) {
        minutely.maxByOrNull { it.precipitationIntensity?.inMillimeters ?: 0.0 }
    }
    val peakMm = remember(peakEntry) { peakEntry?.precipitationIntensity?.inMillimeters ?: 0.0 }
    val peakInUnit = remember(intensitiesInUnit) { intensitiesInUnit.maxOrNull() ?: 0.0 }
    val scaleMaxInUnit = remember(peakInUnit, precipitationUnit) {
        computeNowcastScaleMax(peakInUnit, precipitationUnit)
    }
    val peakSummary = remember(peakEntry, peakMm, peakInUnit, precipitationUnit, locale) {
        if (peakMm <= 0.05 || peakEntry == null) {
            null
        } else {
            val formattedPeak = precipitationUnit.formatIntensity(
                context = context,
                value = peakInUnit,
                valueWidth = UnitWidth.SHORT,
                unitWidth = UnitWidth.SHORT,
                locale = locale,
                useNumberFormatter = settings.useNumberFormatter,
                useMeasureFormat = settings.useMeasureFormat
            )
            val level = peakEntry.getLevel(context)
            if (level.isNotBlank()) "$level · $formattedPeak" else formattedPeak
        }
    }
    val scaleMaxLabel = remember(scaleMaxInUnit, precipitationUnit, locale) {
        precipitationUnit.formatIntensity(
            context = context,
            value = scaleMaxInUnit,
            valueWidth = UnitWidth.NARROW,
            unitWidth = UnitWidth.SHORT,
            locale = locale,
            useNumberFormatter = settings.useNumberFormatter,
            useMeasureFormat = settings.useMeasureFormat
        )
    }
    val scaleMidLabel = remember(scaleMaxInUnit, precipitationUnit, locale) {
        (scaleMaxInUnit / 2.0)
            .toPrecipitation(precipitationUnit)
            .formatValue(
                context = context,
                unit = precipitationUnit,
                width = UnitWidth.NARROW
            )
    }

    val startLabel = remember(minutely, location, locale, is12Hour) {
        minutely.first().date.getFormattedTime(location, locale, is12Hour)
    }
    val midLabel = remember(minutely, location, locale, is12Hour) {
        minutely[minutely.size / 2].date.getFormattedTime(location, locale, is12Hour)
    }
    val endLabel = remember(minutely, location, locale, is12Hour) {
        minutely.last().endingDate.getFormattedTime(location, locale, is12Hour)
    }

    val minutelyTitle = remember(weather, context) { weather.getMinutelyTitle(context) }
    val minutelyDescription = remember(weather, location, context) {
        weather.getMinutelyDescription(context, location)
    }

    OriginGlassCard(
        modifier = modifier,
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 14.dp),
        onClick = onClick
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.weight(1f)
            ) {
                Icon(
                    imageVector = Icons.Outlined.WaterDrop,
                    contentDescription = null,
                    tint = colors.accentPrimary,
                    modifier = Modifier.size(13.dp)
                )
                Text(
                    text = minutelyTitle,
                    style = typography.bodyCompact.copy(
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.Medium
                    ),
                    color = colors.onGlassMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            if (peakSummary != null) {
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = peakSummary,
                    style = typography.bodyCompact.copy(
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.Normal
                    ),
                    color = colors.accentPrimary,
                    maxLines = 1
                )
            }
        }

        Spacer(modifier = Modifier.height(4.dp))

        Text(
            text = minutelyDescription,
            style = typography.bodyCompact.copy(
                fontSize = 13.5.sp,
                lineHeight = 18.sp,
                fontWeight = FontWeight.Normal
            ),
            color = colors.onGlassPrimary,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )

        HorizontalDivider(
            modifier = Modifier.padding(vertical = 10.dp),
            thickness = 0.5.dp,
            color = colors.glassDivider
        )

        val chartHeight = 68.dp
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.Top
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(chartHeight)
                        .drawWithCache {
                            val topPad = 4.dp.toPx()
                            val bottomPad = 2.dp.toPx()
                            val baseY = size.height - bottomPad
                            val usableH = (baseY - topPad).coerceAtLeast(8f)
                            val midY = topPad + usableH * 0.5f

                            val dashEffect = PathEffect.dashPathEffect(
                                floatArrayOf(4.dp.toPx(), 4.dp.toPx()),
                                0f
                            )
                            val gridColor = colors.glassDivider.copy(alpha = 0.72f)
                            val guideColor = gridColor.copy(alpha = 0.45f)
                            val baseLineColor = colors.glassDivider
                            val hGridStroke = 0.7.dp.toPx()
                            val vGuideStroke = 0.6.dp.toPx()
                            val baseStroke = 0.9.dp.toPx()

                            val count = intensitiesInUnit.size
                            var linePath: Path? = null
                            var fillPath: Path? = null
                            var fillBrush: Brush? = null
                            var maxPoint: Offset? = null
                            val hasPeakHighlight = peakMm > 0.05

                            if (count >= 2) {
                                val points = ArrayList<Offset>(count)
                                var maxVal = 0.0
                                for (i in 0 until count) {
                                    val v = intensitiesInUnit[i]
                                    val x = size.width * (i.toFloat() / (count - 1).toFloat())
                                    val frac = (v / scaleMaxInUnit).toFloat().coerceIn(0f, 1f)
                                    val y = baseY - usableH * frac
                                    val pt = Offset(x, y)
                                    points.add(pt)
                                    if (v > maxVal) {
                                        maxVal = v
                                        maxPoint = pt
                                    }
                                }

                                // Monotone-clamped cubic spline so zero segments stay strictly flat (no undershoot)
                                val slopes = FloatArray(count)
                                val secants = FloatArray(count - 1) { i ->
                                    val dx = (points[i + 1].x - points[i].x).coerceAtLeast(1e-3f)
                                    (points[i + 1].y - points[i].y) / dx
                                }
                                slopes[0] = secants[0]
                                slopes[count - 1] = secants[count - 2]
                                for (i in 1 until count - 1) {
                                    val s0 = secants[i - 1]
                                    val s1 = secants[i]
                                    slopes[i] = if (s0 * s1 <= 0f) 0f else (s0 + s1) * 0.5f
                                }
                                for (i in 0 until count - 1) {
                                    if (secants[i] == 0f) {
                                        slopes[i] = 0f
                                        slopes[i + 1] = 0f
                                    }
                                }

                                val builtLine = Path().apply {
                                    moveTo(points.first().x, points.first().y)
                                    for (i in 0 until count - 1) {
                                        val p0 = points[i]
                                        val p1 = points[i + 1]
                                        val dx = (p1.x - p0.x) / 3f
                                        val c1y = (p0.y + slopes[i] * dx).coerceIn(topPad, baseY)
                                        val c2y = (p1.y - slopes[i + 1] * dx).coerceIn(topPad, baseY)
                                        cubicTo(p0.x + dx, c1y, p1.x - dx, c2y, p1.x, p1.y)
                                    }
                                }
                                linePath = builtLine
                                fillPath = Path().apply {
                                    addPath(builtLine)
                                    lineTo(points.last().x, baseY)
                                    lineTo(points.first().x, baseY)
                                    close()
                                }
                                fillBrush = Brush.verticalGradient(
                                    colors = listOf(
                                        colors.accentPrimary.copy(alpha = 0.34f),
                                        colors.accentPrimary.copy(alpha = 0.03f)
                                    ),
                                    startY = topPad,
                                    endY = baseY
                                )
                            }

                            val lineStroke = Stroke(
                                width = 1.9.dp.toPx(),
                                cap = StrokeCap.Round,
                                join = StrokeJoin.Round
                            )
                            val lineColor = colors.accentPrimary
                            val haloColor = colors.accentPrimary.copy(alpha = 0.28f)
                            val dotColor = colors.onGlassPrimary
                            val haloRadius = 5.dp.toPx()
                            val dotRadius = 2.4.dp.toPx()

                            onDrawBehind {
                                drawLine(
                                    color = gridColor,
                                    start = Offset(0f, topPad),
                                    end = Offset(size.width, topPad),
                                    strokeWidth = hGridStroke,
                                    pathEffect = dashEffect
                                )
                                drawLine(
                                    color = gridColor,
                                    start = Offset(0f, midY),
                                    end = Offset(size.width, midY),
                                    strokeWidth = hGridStroke,
                                    pathEffect = dashEffect
                                )
                                drawLine(
                                    color = guideColor,
                                    start = Offset(size.width * 0.5f, topPad),
                                    end = Offset(size.width * 0.5f, baseY),
                                    strokeWidth = vGuideStroke,
                                    pathEffect = dashEffect
                                )
                                drawLine(
                                    color = baseLineColor,
                                    start = Offset(0f, baseY),
                                    end = Offset(size.width, baseY),
                                    strokeWidth = baseStroke
                                )

                                val cachedLine = linePath
                                val cachedFill = fillPath
                                val cachedBrush = fillBrush
                                if (cachedLine != null && cachedFill != null && cachedBrush != null) {
                                    drawPath(path = cachedFill, brush = cachedBrush)
                                    drawPath(path = cachedLine, color = lineColor, style = lineStroke)
                                    if (maxPoint != null && hasPeakHighlight) {
                                        drawCircle(color = haloColor, radius = haloRadius, center = maxPoint)
                                        drawCircle(color = dotColor, radius = dotRadius, center = maxPoint)
                                    }
                                }
                            }
                        }
                )

                Spacer(modifier = Modifier.height(6.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = startLabel,
                        style = typography.bodyCompact.copy(fontSize = 11.sp, fontWeight = FontWeight.Normal),
                        color = colors.onGlassMuted
                    )
                    Text(
                        text = midLabel,
                        style = typography.bodyCompact.copy(fontSize = 11.sp, fontWeight = FontWeight.Normal),
                        color = colors.onGlassMuted
                    )
                    Text(
                        text = endLabel,
                        style = typography.bodyCompact.copy(fontSize = 11.sp, fontWeight = FontWeight.Normal),
                        color = colors.onGlassMuted
                    )
                }
            }

            Spacer(modifier = Modifier.width(8.dp))

            Column(
                modifier = Modifier
                    .height(chartHeight)
                    .widthIn(min = 38.dp),
                verticalArrangement = Arrangement.SpaceBetween,
                horizontalAlignment = Alignment.End
            ) {
                Text(
                    text = scaleMaxLabel,
                    style = typography.bodyCompact.copy(
                        fontSize = 10.sp,
                        lineHeight = 12.sp,
                        fontWeight = FontWeight.Normal
                    ),
                    color = colors.onGlassMuted,
                    maxLines = 1
                )
                Text(
                    text = scaleMidLabel,
                    style = typography.bodyCompact.copy(
                        fontSize = 10.sp,
                        lineHeight = 12.sp,
                        fontWeight = FontWeight.Normal
                    ),
                    color = colors.onGlassMuted,
                    maxLines = 1
                )
                Text(
                    text = "0",
                    style = typography.bodyCompact.copy(
                        fontSize = 10.sp,
                        lineHeight = 12.sp,
                        fontWeight = FontWeight.Normal
                    ),
                    color = colors.onGlassMuted,
                    maxLines = 1
                )
            }
        }
    }
}

@Composable
fun OriginFloatingBottomBar(
    indicatorIndex: Int,
    indicatorTotal: Int,
    isCurrentPosition: Boolean,
    onMapClick: () -> Unit,
    onPreviousLocation: () -> Unit,
    onNextLocation: () -> Unit,
    onManageLocationsClick: () -> Unit,
    modifier: Modifier = Modifier,
    isMotionReduced: Boolean? = null,
) {
    val context = LocalContext.current
    val reducedMotion = isMotionReduced ?: context.isMotionReduced
    val colors = OriginTheme.colors
    val navBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val switchCityDescription = stringResource(R.string.origin_switch_city)

    Row(
        modifier = modifier
            .fillMaxWidth()
            .windowInsetsPadding(WindowInsets.displayCutout.only(WindowInsetsSides.Horizontal))
            .padding(bottom = navBottom + 12.dp, start = 20.dp, end = 20.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        OriginFloatingCircleButton(
            icon = Icons.Outlined.ShowChart,
            contentDescription = stringResource(R.string.origin_map_button),
            onClick = onMapClick
        )

        if (indicatorTotal > 1) {
            Box(
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .widthIn(min = 48.dp)
                    .clip(RoundedCornerShape(percent = 50))
                    .semantics(mergeDescendants = true) {
                        role = Role.Button
                        contentDescription = switchCityDescription
                    }
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = onNextLocation
                    ),
                contentAlignment = Alignment.Center
            ) {
                Row(
                    modifier = Modifier
                        .originGlassSurface(
                            shape = CircleShape,
                            role = OriginGlassSurfaceRole.PILL,
                            useOverlayBackdrop = true
                        )
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    if (isCurrentPosition) {
                        Icon(
                            imageVector = Icons.Outlined.MyLocation,
                            contentDescription = null,
                            tint = colors.onGlassPrimary,
                            modifier = Modifier.size(12.dp)
                        )
                    }
                    val visibleDots = indicatorTotal.coerceAtMost(8)
                    val activeDot = indicatorIndex.coerceIn(0, visibleDots - 1)
                    val dotSizeSpec = remember {
                        spring<Dp>(
                            dampingRatio = Spring.DampingRatioMediumBouncy,
                            stiffness = Spring.StiffnessMediumLow
                        )
                    }
                    val dotColorSpec = remember { tween<Color>(durationMillis = 220) }
                    for (i in 0 until visibleDots) {
                        val isActive = i == activeDot
                        val dotWidth by animateDpAsState(
                            targetValue = if (isActive) 14.dp else 5.dp,
                            animationSpec = if (reducedMotion) snap() else dotSizeSpec,
                            label = "bottomBarDotWidth_$i"
                        )
                        val dotHeight by animateDpAsState(
                            targetValue = if (isActive) 6.dp else 5.dp,
                            animationSpec = if (reducedMotion) snap() else dotSizeSpec,
                            label = "bottomBarDotHeight_$i"
                        )
                        val dotColorState = animateColorAsState(
                            targetValue = if (isActive) colors.onGlassPrimary else colors.onGlassMuted.copy(alpha = 0.45f),
                            animationSpec = if (reducedMotion) snap() else dotColorSpec,
                            label = "bottomBarDotColor_$i"
                        )
                        Box(
                            modifier = Modifier
                                .size(width = dotWidth, height = dotHeight)
                                .clip(CircleShape)
                                .drawBehind { drawRect(dotColorState.value) }
                        )
                    }
                }
            }
        } else {
            Spacer(modifier = Modifier.width(1.dp))
        }

        OriginFloatingCircleButton(
            icon = Icons.Outlined.Home,
            contentDescription = stringResource(R.string.action_location_list),
            onClick = onManageLocationsClick
        )
    }
}

@Composable
private fun OriginFloatingCircleButton(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
) {
    val colors = OriginTheme.colors
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scaleState = animateFloatAsState(
        targetValue = if (isPressed) 0.92f else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "floatingButtonScale"
    )

    Box(
        modifier = Modifier
            .size(48.dp)
            .graphicsLayer {
                val s = scaleState.value
                scaleX = s
                scaleY = s
            }
            .clip(CircleShape)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = onClick
            ),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .size(46.dp)
                .originGlassSurface(
                    shape = CircleShape,
                    role = OriginGlassSurfaceRole.CIRCLE_BUTTON,
                    isPressed = isPressed,
                    useOverlayBackdrop = true
                ),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = contentDescription,
                tint = colors.onGlassPrimary,
                modifier = Modifier.size(21.dp)
            )
        }
    }
}

internal fun computeNowcastScaleMax(
    peakValue: Double,
    unit: PrecipitationUnit,
): Double = when (unit) {
    PrecipitationUnit.INCH -> when {
        peakValue <= 0.08 -> 0.1
        peakValue <= 0.16 -> 0.2
        peakValue <= 0.40 -> 0.5
        peakValue <= 0.80 -> 1.0
        else -> ceil(peakValue)
    }
    PrecipitationUnit.CENTIMETER -> when {
        peakValue <= 0.15 -> 0.2
        peakValue <= 0.40 -> 0.5
        peakValue <= 0.80 -> 1.0
        peakValue <= 1.60 -> 2.0
        else -> ceil(peakValue)
    }
    else -> when {
        peakValue <= 1.2 -> 2.0
        peakValue <= 3.0 -> 4.0
        peakValue <= 6.5 -> 8.0
        peakValue <= 10.5 -> 12.0
        peakValue <= 16.0 -> 20.0
        else -> ceil(peakValue / 10.0) * 10.0
    }
}
