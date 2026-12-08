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

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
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
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ArrowDownward
import androidx.compose.material.icons.outlined.ArrowUpward
import androidx.compose.material.icons.outlined.BugReport
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.MyLocation
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.Observer
import breezyweather.domain.location.model.Location
import org.breezyweather.R
import org.breezyweather.common.bus.EventBus
import org.breezyweather.common.extensions.currentLocale
import org.breezyweather.common.extensions.formatMeasure
import org.breezyweather.common.extensions.formatValue
import org.breezyweather.common.extensions.getFormattedTime
import org.breezyweather.common.extensions.is12Hour
import org.breezyweather.common.extensions.isDarkMode
import org.breezyweather.common.extensions.isMotionReduced
import org.breezyweather.common.extensions.powerManager
import org.breezyweather.domain.location.model.getPlace
import org.breezyweather.domain.location.model.isDaylight
import org.breezyweather.domain.settings.SettingsChangedMessage
import org.breezyweather.domain.settings.SettingsManager
import org.breezyweather.ui.theme.originos.OriginColorTokens
import org.breezyweather.ui.theme.originos.OriginTypography
import org.breezyweather.ui.theme.originos.originBottomGestureEdgeFade
import org.breezyweather.unit.formatting.UnitWidth
import java.util.Date

private val ManagementSearchBarShape = RoundedCornerShape(18.dp)
private val ManagementGpsCardShape = RoundedCornerShape(22.dp)
private val ManagementGpsIconShape = RoundedCornerShape(12.dp)
private val ManagementCityCardShape = RoundedCornerShape(24.dp)

@Composable
fun OriginManagementLocationList(
    locations: List<Location>,
    selectedLocationId: String?,
    onLocationClick: (Location) -> Unit,
    onSearchClick: () -> Unit,
    onSwapLocations: (from: Int, to: Int) -> Unit,
    onEditSourcesClick: (Location) -> Unit,
    onDeleteLocationClick: (Location) -> Unit,
    modifier: Modifier = Modifier,
    onAddCurrentLocationClick: () -> Unit = {},
    onDebugLocationClick: (() -> Unit)? = null,
    contentBottomPadding: Dp = 0.dp,
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val settings = remember(context) { SettingsManager.getInstance(context) }
    val temperatureUnit = remember(settings, context) {
        settings.getTemperatureUnit(context)
    }
    var elementsAnimationEnabled by remember(settings) {
        mutableStateOf(settings.isElementsAnimationEnabled)
    }
    var motionReduced by remember(context) {
        mutableStateOf(context.isMotionReduced)
    }
    var powerSaveMode by remember(context) {
        mutableStateOf(context.powerManager.isPowerSaveMode)
    }

    DisposableEffect(context, lifecycleOwner) {
        val observer = Observer<SettingsChangedMessage> {
            val nextAnim = settings.isElementsAnimationEnabled
            if (elementsAnimationEnabled != nextAnim) {
                elementsAnimationEnabled = nextAnim
            }
        }
        val bus = EventBus.instance.with(SettingsChangedMessage::class.java)
        bus.observeForever(observer)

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
            lifecycleOwner.lifecycle.removeObserver(lifecycleObserver)
        }
    }

    var isEditMode by rememberSaveable { mutableStateOf(false) }

    // Static atmospheric glow position so idle city cards never redraw every VSync
    val driftPhaseProvider = remember { { 0.5f } }

    Column(modifier = modifier.fillMaxSize()) {
        // Inline borderless OriginOS Search Bar + Edit / Debug toggles
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier
                    .weight(1f)
                    .clip(ManagementSearchBarShape)
                    .background(Color(0x1F64748B))
                    .clickable(onClick = onSearchClick)
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Outlined.Search,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = stringResource(R.string.location_search_placeholder),
                    style = OriginTypography.bodyCompact,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            if (onDebugLocationClick != null) {
                Box(
                    modifier = Modifier
                        .clip(ManagementSearchBarShape)
                        .background(Color(0x1F64748B))
                        .clickable(onClick = onDebugLocationClick)
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Outlined.BugReport,
                        contentDescription = stringResource(R.string.action_add_debug_location),
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            if (locations.size > 1) {
                Box(
                    modifier = Modifier
                        .clip(ManagementSearchBarShape)
                        .background(if (isEditMode) Color(0x3338BDF8) else Color(0x1F64748B))
                        .clickable { isEditMode = !isEditMode }
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (isEditMode) Icons.Outlined.Tune else Icons.Outlined.Edit,
                        contentDescription = stringResource(R.string.action_edit),
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }

        val navBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
        val effectiveBottomPadding = if (contentBottomPadding > 0.dp) contentBottomPadding else navBottom
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .originBottomGestureEdgeFade(fadeHeight = effectiveBottomPadding),
            contentPadding = PaddingValues(bottom = effectiveBottomPadding + 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (locations.none { it.isCurrentPosition }) {
                item(
                    key = "enable_current_location_card",
                    contentType = "enable_current_location"
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(ManagementGpsCardShape)
                            .background(Color(0x2438BDF8))
                            .clickable(onClick = onAddCurrentLocationClick)
                            .padding(horizontal = 18.dp, vertical = 15.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(ManagementGpsIconShape)
                                .background(Color(0x3338BDF8)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.MyLocation,
                                contentDescription = stringResource(R.string.action_add_current_location),
                                tint = Color(0xFF7DD3FC),
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = stringResource(R.string.action_add_current_location),
                                style = OriginTypography.bodyCompact.copy(
                                    fontSize = 15.5.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = stringResource(R.string.origin_location_enable_gps_subtitle),
                                style = OriginTypography.captionTabular
                            )
                        }
                    }
                }
            }

            itemsIndexed(
                items = locations,
                key = { _, item -> item.formattedId },
                contentType = { _, _ -> "city_card" }
            ) { index, location ->
                OriginLiveCityCard(
                    location = location,
                    index = index,
                    isSelected = location.formattedId == selectedLocationId,
                    isEditMode = isEditMode,
                    canMoveUp = index > 0,
                    canMoveDown = index < locations.lastIndex,
                    canDelete = locations.size > 1,
                    driftPhaseProvider = driftPhaseProvider,
                    temperatureUnit = temperatureUnit,
                    onLocationClick = onLocationClick,
                    onSwapLocations = onSwapLocations,
                    onEditSourcesClick = onEditSourcesClick,
                    onDeleteLocationClick = onDeleteLocationClick,
                    modifier = if (motionReduced) Modifier else Modifier.animateItem()
                )
            }
        }
    }
}

@Composable
private fun OriginLiveCityCard(
    location: Location,
    index: Int,
    isSelected: Boolean,
    isEditMode: Boolean,
    canMoveUp: Boolean,
    canMoveDown: Boolean,
    canDelete: Boolean,
    driftPhaseProvider: () -> Float,
    temperatureUnit: org.breezyweather.unit.temperature.TemperatureUnit,
    onLocationClick: (Location) -> Unit,
    onSwapLocations: (from: Int, to: Int) -> Unit,
    onEditSourcesClick: (Location) -> Unit,
    onDeleteLocationClick: (Location) -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val locale = currentLocale()
    val is12Hour = is12Hour()
    val weather = location.weather
    val scheme = remember(weather?.current?.weatherCode, location.isDaylight, context.isDarkMode) {
        OriginColorTokens.fromWeather(
            weatherCode = weather?.current?.weatherCode,
            isDaylight = location.isDaylight,
            isDarkMode = context.isDarkMode
        )
    }

    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scaleState = animateFloatAsState(
        targetValue = if (isPressed) 0.975f else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMediumLow
        ),
        label = "cityCardScale"
    )

    val placeName = remember(location, locale, context) { location.getPlace(context) }
    val currentTemp = weather?.current?.temperature?.temperature
    val todayHigh = weather?.today?.day?.temperature?.temperature
    val todayLow = weather?.today?.night?.temperature?.temperature
    val tempText = remember(currentTemp, temperatureUnit, locale, context) {
        currentTemp?.let { "${it.formatValue(context, temperatureUnit, UnitWidth.NARROW)}°" } ?: "--°"
    }
    val high = remember(todayHigh, temperatureUnit, locale, context) {
        todayHigh?.formatMeasure(context, temperatureUnit, UnitWidth.NARROW, UnitWidth.NARROW)
    }
    val low = remember(todayLow, temperatureUnit, locale, context) {
        todayLow?.formatMeasure(context, temperatureUnit, UnitWidth.NARROW, UnitWidth.NARROW)
    }
    val localTime = remember(location.formattedId, location.timeZone, weather?.base?.refreshTime, locale, is12Hour) {
        Date().getFormattedTime(location, locale, is12Hour)
    }
    val activeAlerts = weather?.currentAlertList?.size ?: 0

    val selectedBorderBrush = remember(scheme.accentPrimary, scheme.accentSecondary) {
        Brush.horizontalGradient(listOf(scheme.accentPrimary, scheme.accentSecondary))
    }
    val onCardClick = remember(onLocationClick, location) { { onLocationClick(location) } }
    val onMoveUp = remember(onSwapLocations, index) { { onSwapLocations(index, index - 1) } }
    val onMoveDown = remember(onSwapLocations, index) { { onSwapLocations(index, index + 1) } }
    val onEditSources = remember(onEditSourcesClick, location) { { onEditSourcesClick(location) } }
    val onDelete = remember(onDeleteLocationClick, location) { { onDeleteLocationClick(location) } }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .graphicsLayer {
                val s = scaleState.value
                scaleX = s
                scaleY = s
            }
            .clip(ManagementCityCardShape)
            .then(
                if (isSelected) {
                    Modifier.border(
                        width = 1.2.dp,
                        brush = selectedBorderBrush,
                        shape = ManagementCityCardShape
                    )
                } else {
                    Modifier
                }
            )
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = onCardClick
            )
    ) {
        // Live mini-sky atmospheric canvas (gradient brushes cached, phase read only in draw pass)
        Box(
            modifier = Modifier
                .matchParentSize()
                .drawWithCache {
                    val skyBrush = Brush.linearGradient(
                        colors = listOf(scheme.skyTop, scheme.skyMid, scheme.skyBottom),
                        start = Offset.Zero,
                        end = Offset(size.width, size.height)
                    )
                    val glowRadius = (size.width * 0.45f).coerceAtLeast(1f)
                    val glowBrush = Brush.radialGradient(
                        colors = listOf(
                            scheme.skyHorizonGlow,
                            Color.Transparent
                        ),
                        center = Offset.Zero,
                        radius = glowRadius
                    )
                    val glowY = size.height * 0.28f

                    onDrawBehind {
                        drawRect(brush = skyBrush)
                        val glowX = size.width * (0.68f + 0.14f * driftPhaseProvider())
                        translate(left = glowX, top = glowY) {
                            drawCircle(
                                brush = glowBrush,
                                radius = glowRadius,
                                center = Offset.Zero
                            )
                        }
                    }
                }
        )

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp, vertical = 16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        if (location.isCurrentPosition) {
                            Icon(
                                imageVector = Icons.Outlined.MyLocation,
                                contentDescription = stringResource(R.string.location_current),
                                tint = scheme.onGlassPrimary,
                                modifier = Modifier.size(15.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                        }
                        Text(
                            text = placeName,
                            style = OriginTypography.cityTitle.copy(
                                fontSize = 21.sp,
                                lineHeight = 25.sp
                            ),
                            color = scheme.onGlassPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = if (location.isCurrentPosition) {
                            "${stringResource(R.string.origin_my_location)} • $localTime"
                        } else {
                            localTime
                        },
                        style = OriginTypography.captionTabular,
                        color = scheme.onGlassSecondary,
                        maxLines = 1
                    )
                }

                Text(
                    text = tempText,
                    style = OriginTypography.heroTemperature.copy(
                        fontSize = 44.sp,
                        lineHeight = 46.sp,
                        fontWeight = FontWeight.Light
                    ),
                    color = scheme.onGlassPrimary
                )
            }

            Spacer(modifier = Modifier.height(14.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (activeAlerts > 0) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Outlined.WarningAmber,
                            contentDescription = null,
                            tint = Color(0xFFFDE047),
                            modifier = Modifier.size(15.dp)
                        )
                        Spacer(modifier = Modifier.width(5.dp))
                        Text(
                            text = stringResource(R.string.origin_active_alerts_count, activeAlerts),
                            style = OriginTypography.captionTabular.copy(fontWeight = FontWeight.SemiBold),
                            color = Color(0xFFFEF08A),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                } else {
                    Text(
                        text = weather?.current?.weatherText
                            ?: location.administrationLevels(),
                        style = OriginTypography.bodyCompact.copy(fontSize = 13.sp),
                        color = scheme.onGlassSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                }

                if (high != null && low != null) {
                    Text(
                        text = stringResource(R.string.origin_high_low_format, high, low),
                        style = OriginTypography.captionTabular.copy(fontWeight = FontWeight.Medium),
                        color = scheme.onGlassSecondary
                    )
                }
            }

            AnimatedVisibility(visible = isEditMode) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 10.dp),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = onMoveUp, enabled = canMoveUp) {
                        Icon(
                            imageVector = Icons.Outlined.ArrowUpward,
                            contentDescription = stringResource(R.string.origin_action_move_up),
                            tint = if (canMoveUp) scheme.onGlassPrimary else scheme.onGlassMuted.copy(alpha = 0.35f),
                            modifier = Modifier.size(19.dp)
                        )
                    }
                    IconButton(onClick = onMoveDown, enabled = canMoveDown) {
                        Icon(
                            imageVector = Icons.Outlined.ArrowDownward,
                            contentDescription = stringResource(R.string.origin_action_move_down),
                            tint = if (canMoveDown) scheme.onGlassPrimary else scheme.onGlassMuted.copy(alpha = 0.35f),
                            modifier = Modifier.size(19.dp)
                        )
                    }
                    IconButton(onClick = onEditSources) {
                        Icon(
                            imageVector = Icons.Outlined.Settings,
                            contentDescription = stringResource(R.string.action_edit),
                            tint = scheme.onGlassPrimary,
                            modifier = Modifier.size(19.dp)
                        )
                    }
                    if (canDelete) {
                        IconButton(onClick = onDelete) {
                            Icon(
                                imageVector = Icons.Outlined.DeleteOutline,
                                contentDescription = stringResource(R.string.action_delete),
                                tint = Color(0xFFFCA5A5),
                                modifier = Modifier.size(19.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

internal fun shouldAnimateCityCards(
    isElementsAnimationEnabled: Boolean,
    isMotionReduced: Boolean,
    isPowerSaveMode: Boolean = false,
): Boolean = isElementsAnimationEnabled && !isMotionReduced && !isPowerSaveMode
