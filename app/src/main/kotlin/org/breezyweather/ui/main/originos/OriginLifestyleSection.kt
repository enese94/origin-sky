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

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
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
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.GridView
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import breezyweather.domain.location.model.Location
import org.breezyweather.R
import org.breezyweather.domain.weather.originos.LifestyleIndex
import org.breezyweather.domain.weather.originos.LifestyleIndexCalculator
import org.breezyweather.ui.theme.originos.DisableSheetNavigationBarContrast
import org.breezyweather.ui.theme.originos.OriginTheme
import org.breezyweather.ui.theme.originos.components.OriginGlassCard
import org.breezyweather.ui.theme.originos.components.OriginSectionHeader
import org.breezyweather.ui.theme.originos.components.originNestedCornerRadius
import org.breezyweather.ui.theme.originos.originBottomGestureEdgeFade

private val LifestyleSheetTopShape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
private val LifestyleDragHandleShape = RoundedCornerShape(999.dp)

@Composable
fun OriginLifestyleSection(
    location: Location,
    onIndexClick: (LifestyleIndex) -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val indices = remember(location) {
        LifestyleIndexCalculator.calculate(context, location)
    }
    if (indices.isEmpty()) return
    val animationsEnabled = rememberOriginAnimationsEnabled()
    val innerRadius = originNestedCornerRadius(outerRadius = 26.dp, padding = 10.dp)

    OriginGlassCard(
        modifier = modifier,
        contentPadding = PaddingValues(20.dp)
    ) {
        OriginSectionHeader(
            title = stringResource(R.string.origin_lifestyle_title),
            imageVector = Icons.Outlined.GridView
        )
        Spacer(modifier = Modifier.height(14.dp))

        val rows = remember(indices) { indices.chunked(2) }
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            rows.forEach { pair ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    pair.forEach { item ->
                        OriginLifestyleTile(
                            item = item,
                            innerRadius = innerRadius,
                            animationsEnabled = animationsEnabled,
                            onIndexClick = onIndexClick,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    if (pair.size == 1) {
                        Spacer(modifier = Modifier.weight(1f))
                    }
                }
            }
        }
    }
}

@Composable
private fun OriginLifestyleTile(
    item: LifestyleIndex,
    innerRadius: Dp,
    animationsEnabled: Boolean,
    onIndexClick: (LifestyleIndex) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = OriginTheme.colors
    val typography = OriginTheme.typography
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scaleState = animateFloatAsState(
        targetValue = if (animationsEnabled && isPressed) 0.97f else 1f,
        animationSpec = if (animationsEnabled) {
            spring(
                dampingRatio = Spring.DampingRatioMediumBouncy,
                stiffness = Spring.StiffnessMediumLow
            )
        } else {
            snap()
        },
        label = "lifestyleTileScale"
    )
    val tileShape = remember(innerRadius) { RoundedCornerShape(innerRadius) }
    val onTileClick = remember(onIndexClick, item) { { onIndexClick(item) } }

    Column(
        modifier = modifier
            .graphicsLayer {
                val s = scaleState.value
                scaleX = s
                scaleY = s
            }
            .clip(tileShape)
            .background(colors.glassSurfaceElevated.copy(alpha = if (isPressed) 0.62f else 0.45f))
            .border(0.6.dp, colors.glassBorderBrush, tileShape)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                role = Role.Button,
                onClick = onTileClick
            )
            .padding(14.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f)
            ) {
                Icon(
                    painter = painterResource(item.iconRes),
                    contentDescription = null,
                    tint = item.accentColor,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = item.title,
                    style = typography.captionTabular,
                    color = colors.onGlassSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Box(
                modifier = Modifier
                    .size(7.dp)
                    .clip(CircleShape)
                    .background(item.accentColor)
            )
        }
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = item.level,
            style = typography.bodyCompact.copy(fontSize = 15.sp, fontWeight = FontWeight.SemiBold),
            color = colors.onGlassPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = item.advice,
            style = typography.captionTabular.copy(fontSize = 11.sp),
            color = colors.onGlassMuted,
            maxLines = 3,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
fun OriginLifestyleDetailSheet(
    index: LifestyleIndex,
    onDismiss: () -> Unit,
) {
    val colors = OriginTheme.colors
    val typography = OriginTheme.typography
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val sheetBottom = if (colors.isLightSky) {
        lerp(colors.skyMid, Color(0xFF0F1E36), 0.34f)
    } else {
        colors.skyBottom
    }

    val sheetBackgroundBrush = remember(colors.skyTop, sheetBottom) {
        Brush.verticalGradient(colors = listOf(colors.skyTop, sheetBottom))
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = sheetBottom,
        scrimColor = Color(0xA60F172A),
        contentColor = colors.onGlassPrimary,
        contentWindowInsets = { WindowInsets(0) },
        shape = LifestyleSheetTopShape,
        dragHandle = null
    ) {
        DisableSheetNavigationBarContrast()
        val navBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(sheetBackgroundBrush)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .originBottomGestureEdgeFade(fadeHeight = navBottom)
                    .verticalScroll(rememberScrollState())
                    .navigationBarsPadding()
                    .padding(horizontal = 24.dp, vertical = 12.dp)
            ) {
                Box(
                    modifier = Modifier
                        .align(Alignment.CenterHorizontally)
                        .padding(bottom = 12.dp)
                        .size(width = 34.dp, height = 4.dp)
                        .clip(LifestyleDragHandleShape)
                        .background(Color(0x45FFFFFF))
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(CircleShape)
                        .background(index.accentColor.copy(alpha = 0.22f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        painter = painterResource(index.iconRes),
                        contentDescription = null,
                        tint = index.accentColor,
                        modifier = Modifier.size(22.dp)
                    )
                }
                Spacer(modifier = Modifier.width(14.dp))
                Column {
                    Text(
                        text = index.title,
                        style = typography.cardHeader,
                        color = colors.onGlassSecondary
                    )
                    Text(
                        text = index.level,
                        style = typography.metricValue.copy(fontSize = 24.sp, fontWeight = FontWeight.SemiBold),
                        color = colors.onGlassPrimary
                    )
                }
            }
            Spacer(modifier = Modifier.height(16.dp))
            Text(
                text = index.advice,
                style = typography.bodyCompact.copy(fontSize = 16.sp, lineHeight = 24.sp),
                color = colors.onGlassPrimary
            )
            Spacer(modifier = Modifier.height(24.dp))
        }
        }
    }
}
