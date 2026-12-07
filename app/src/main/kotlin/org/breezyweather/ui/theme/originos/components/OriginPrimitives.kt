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

package org.breezyweather.ui.theme.originos.components

import android.os.Build
import androidx.annotation.DrawableRes
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.ui.unit.IntOffset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.TextUnitType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kyant.backdrop.BackdropEffectScope
import com.kyant.backdrop.drawPlainBackdrop
import com.kyant.backdrop.effects.blur
import org.breezyweather.common.extensions.isDarkMode
import org.breezyweather.ui.theme.originos.LocalIsOriginAtmosphericSurface
import org.breezyweather.ui.theme.originos.LocalOriginBackdrop
import org.breezyweather.ui.theme.originos.OriginGlassSurfaceRole
import org.breezyweather.ui.theme.originos.OriginTheme
import org.breezyweather.ui.theme.originos.originGlassSurface

/**
 * Translucent capsule pill for status indicators (AQI, severe alerts, mode selectors)
 * in OriginOS 7 / iOS Liquid Glass style.
 */
@Composable
fun OriginGlassPill(
    text: String,
    modifier: Modifier = Modifier,
    leadingPainter: Painter? = null,
    leadingVector: ImageVector? = null,
    accentColor: Color? = null,
    containerColor: Color = OriginTheme.colors.glassSurfaceElevated,
    contentPadding: PaddingValues = PaddingValues(horizontal = 14.dp, vertical = 7.dp),
    onClick: (() -> Unit)? = null,
    trailingContent: (@Composable RowScope.() -> Unit)? = null,
) {
    val colors = OriginTheme.colors
    val typography = OriginTheme.typography
    val shape = RoundedCornerShape(percent = 50)
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (onClick != null && isPressed) 0.96f else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "originGlassPillScale"
    )

    val clickModifier = if (onClick != null) {
        Modifier.clickable(
            interactionSource = interactionSource,
            indication = null,
            onClick = onClick
        )
    } else {
        Modifier
    }

    Row(
        modifier = modifier
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .originGlassSurface(
                shape = shape,
                role = OriginGlassSurfaceRole.PILL,
                isPressed = onClick != null && isPressed,
                tintOverride = containerColor.takeIf { it != colors.glassSurfaceElevated }
            )
            .then(clickModifier)
            .padding(contentPadding),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center
    ) {
        val iconTint = accentColor ?: colors.onGlassPrimary
        if (leadingVector != null) {
            Icon(
                imageVector = leadingVector,
                contentDescription = null,
                tint = iconTint,
                modifier = Modifier.size(16.dp)
            )
            Spacer(modifier = Modifier.width(6.dp))
        } else if (leadingPainter != null) {
            Icon(
                painter = leadingPainter,
                contentDescription = null,
                tint = iconTint,
                modifier = Modifier.size(16.dp)
            )
            Spacer(modifier = Modifier.width(6.dp))
        }

        Text(
            text = text,
            style = typography.captionTabular,
            color = colors.onGlassPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )

        if (trailingContent != null) {
            Spacer(modifier = Modifier.width(6.dp))
            trailingContent()
        }
    }
}

/**
 * Standardized uppercase modular section header with aligned vector icon
 * and subtle hairline divider.
 */
@Composable
fun OriginSectionHeader(
    title: String,
    modifier: Modifier = Modifier,
    painter: Painter? = null,
    imageVector: ImageVector? = null,
    iconTint: Color = OriginTheme.colors.onGlassSecondary,
    showDivider: Boolean = false,
    trailingContent: (@Composable RowScope.() -> Unit)? = null,
) {
    val colors = OriginTheme.colors
    val typography = OriginTheme.typography

    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = title,
                style = typography.bodyCompact.copy(
                    fontSize = TextUnit(13.5f, TextUnitType.Sp),
                    fontWeight = androidx.compose.ui.text.font.FontWeight.Medium
                ),
                color = colors.onGlassSecondary,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )

            Row(verticalAlignment = Alignment.CenterVertically) {
                if (trailingContent != null) {
                    trailingContent()
                }
                if (imageVector != null) {
                    Spacer(modifier = Modifier.width(6.dp))
                    Icon(
                        imageVector = imageVector,
                        contentDescription = null,
                        tint = iconTint,
                        modifier = Modifier.size(18.dp)
                    )
                } else if (painter != null) {
                    Spacer(modifier = Modifier.width(6.dp))
                    Icon(
                        painter = painter,
                        contentDescription = null,
                        tint = iconTint,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }

        if (showDivider) {
            HorizontalDivider(
                modifier = Modifier.padding(top = 8.dp),
                thickness = 0.5.dp,
                color = colors.glassDivider
            )
        }
    }
}

/**
 * vivo OriginOS 7 sleek pill switch replacing generic Material 3 toggle.
 */
@Composable
fun OriginPillSwitch(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    val isOriginAtmospheric = org.breezyweather.ui.theme.originos.LocalIsOriginAtmosphericSurface.current
    val isDark = isOriginAtmospheric || LocalContext.current.isDarkMode
    val trackColor by animateColorAsState(
        targetValue = when {
            checked -> if (isOriginAtmospheric) OriginTheme.colors.accentPrimary else MaterialTheme.colorScheme.primary
            isDark -> Color(0x38FFFFFF)
            else -> Color(0xFFCBD5E1)
        },
        label = "originSwitchTrack"
    )
    val thumbOffset by animateDpAsState(
        targetValue = if (checked) 23.dp else 3.dp,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMediumLow
        ),
        label = "originSwitchThumb"
    )

    Box(
        modifier = modifier
            .width(48.dp)
            .height(28.dp)
            .alpha(if (enabled) 1f else 0.45f)
            .clip(RoundedCornerShape(percent = 50))
            .background(trackColor)
            .border(
                width = 0.6.dp,
                color = if (checked) Color(0x4DFFFFFF) else Color(0x28FFFFFF),
                shape = RoundedCornerShape(percent = 50)
            )
            .clickable(
                enabled = enabled,
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = { onCheckedChange(!checked) }
            ),
        contentAlignment = Alignment.CenterStart
    ) {
        Box(
            modifier = Modifier
                .offset { IntOffset(thumbOffset.roundToPx(), 0) }
                .size(22.dp)
                .clip(CircleShape)
                .background(Color(0xFFF8FAFC))
        )
    }
}

/**
 * Calm OriginOS 7 glass container for grouped settings rows and detail tables.
 * Uses subtle Gaussian backdrop blur with a hairline 0.55dp rim and zero aggressive
 * liquid refraction rings, keeping grouped rows visually quiet over live weather skies.
 */
@Composable
fun OriginSettingsGroupCard(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(24.dp),
    tintOverride: Color? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    val isOriginAtmospheric = LocalIsOriginAtmosphericSurface.current
    if (!isOriginAtmospheric) {
        val fallbackFill = tintOverride ?: if (isSystemInDarkTheme()) {
            Color(0x9916233F)
        } else {
            Color(0xE8FFFFFF)
        }
        Column(
            modifier = modifier
                .fillMaxWidth()
                .clip(shape)
                .background(fallbackFill, shape),
            content = content
        )
        return
    }

    val colors = OriginTheme.colors
    val supportsRenderEffect = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
    val backdrop = if (supportsRenderEffect) LocalOriginBackdrop.current else null
    val groupTint = remember(tintOverride, colors.isLightSky, colors.glassSurfacePrimary) {
        tintOverride ?: if (colors.isLightSky) {
            Color(0xFF0F1E36).copy(alpha = 0.48f)
        } else {
            colors.glassSurfacePrimary.copy(alpha = 0.48f)
        }
    }
    val fallbackBrush = remember(tintOverride, colors.isLightSky, colors.glassSurfacePrimary) {
        if (tintOverride != null) {
            Brush.verticalGradient(listOf(tintOverride, tintOverride))
        } else if (colors.isLightSky) {
            Brush.verticalGradient(
                listOf(
                    Color(0xFF0F1E36).copy(alpha = 0.56f),
                    Color(0xFF0F1E36).copy(alpha = 0.64f)
                )
            )
        } else {
            Brush.verticalGradient(
                listOf(
                    colors.glassSurfacePrimary.copy(alpha = 0.60f),
                    colors.glassSurfacePrimary.copy(alpha = 0.68f)
                )
            )
        }
    }
    val borderBrush = remember {
        Brush.verticalGradient(
            listOf(
                Color(0x36FFFFFF),
                Color(0x1CFFFFFF),
                Color(0x12FFFFFF)
            )
        )
    }

    val surfaceModifier = if (backdrop != null) {
        val shapeProvider = remember(shape) { { shape } }
        val blurEffects: BackdropEffectScope.() -> Unit = remember {
            {
                blur(radius = 20.dp.toPx())
            }
        }
        val drawSurface: DrawScope.() -> Unit = remember(groupTint) {
            { drawRect(groupTint) }
        }
        Modifier
            .drawPlainBackdrop(
                backdrop = backdrop,
                shape = shapeProvider,
                effects = blurEffects,
                onDrawSurface = drawSurface
            )
            .border(width = 0.55.dp, brush = borderBrush, shape = shape)
            .clip(shape)
    } else {
        Modifier
            .clip(shape)
            .background(fallbackBrush, shape)
            .border(width = 0.55.dp, brush = borderBrush, shape = shape)
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .then(surfaceModifier),
        content = content
    )
}

/**
 * Hairline 0.5dp internal divider between rows inside an [OriginSettingsGroupCard].
 */
@Composable
fun OriginSettingsDivider(
    modifier: Modifier = Modifier,
    hasLeadingIcon: Boolean = false,
) {
    val startPadding = if (hasLeadingIcon) 52.dp else 18.dp
    HorizontalDivider(
        modifier = modifier.padding(start = startPadding, end = 18.dp),
        thickness = 0.5.dp,
        color = if (LocalIsOriginAtmosphericSurface.current) {
            OriginTheme.colors.glassDivider
        } else {
            MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
        }
    )
}

/**
 * Clean OriginOS 7 settings row with optional leading tinted vector icon (no nested icon box),
 * full-width title + clamped summary, optional right-aligned current value, and 0.98f spring press.
 */
@Composable
fun OriginSettingsRow(
    title: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    summary: String? = null,
    @DrawableRes iconId: Int? = null,
    iconTint: Color = OriginTheme.colors.accentPrimary,
    enabled: Boolean = true,
    trailingValue: String? = null,
    showChevron: Boolean = true,
    trailingContent: (@Composable RowScope.() -> Unit)? = null,
) {
    val colors = OriginTheme.colors
    val typography = OriginTheme.typography
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val pressScale by animateFloatAsState(
        targetValue = if (enabled && isPressed) 0.98f else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "originSettingsRowScale"
    )

    Row(
        modifier = modifier
            .fillMaxWidth()
            .alpha(if (enabled) 1f else 0.48f)
            .background(if (enabled && isPressed) Color.White.copy(alpha = 0.06f) else Color.Transparent)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                enabled = enabled,
                onClick = onClick
            )
            .graphicsLayer {
                scaleX = pressScale
                scaleY = pressScale
            }
            .padding(horizontal = 18.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (iconId != null) {
            Icon(
                painter = painterResource(iconId),
                contentDescription = null,
                tint = iconTint,
                modifier = Modifier.size(20.dp)
            )
            Spacer(modifier = Modifier.width(14.dp))
        }

        Column(
            modifier = Modifier.weight(1f)
        ) {
            Text(
                text = title,
                color = colors.onGlassPrimary,
                style = typography.bodyCompact.copy(
                    fontSize = 15.sp,
                    lineHeight = 20.sp,
                    fontWeight = FontWeight.Medium
                ),
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            if (!summary.isNullOrBlank()) {
                Spacer(modifier = Modifier.height(3.dp))
                Text(
                    text = summary,
                    color = colors.onGlassMuted,
                    style = typography.bodyCompact.copy(
                        fontSize = 12.5.sp,
                        lineHeight = 17.sp,
                        fontWeight = FontWeight.Normal
                    ),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        if (trailingContent != null) {
            Spacer(modifier = Modifier.width(12.dp))
            trailingContent()
        } else if (!trailingValue.isNullOrBlank() || showChevron) {
            Spacer(modifier = Modifier.width(12.dp))
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                if (!trailingValue.isNullOrBlank()) {
                    Text(
                        text = trailingValue,
                        color = colors.onGlassSecondary,
                        style = typography.bodyCompact.copy(
                            fontSize = 13.sp,
                            lineHeight = 18.sp,
                            fontWeight = FontWeight.Normal
                        ),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        textAlign = TextAlign.End,
                        modifier = Modifier.widthIn(max = 128.dp)
                    )
                }
                if (showChevron) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Outlined.KeyboardArrowRight,
                        contentDescription = null,
                        tint = colors.onGlassMuted.copy(alpha = 0.65f),
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
    }
}
