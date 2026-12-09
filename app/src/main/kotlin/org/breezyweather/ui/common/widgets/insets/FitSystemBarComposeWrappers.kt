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

package org.breezyweather.ui.common.widgets.insets

import android.os.Build
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LargeTopAppBar
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.TopAppBarScrollBehavior
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kyant.backdrop.BackdropEffectScope
import com.kyant.backdrop.drawPlainBackdrop
import com.kyant.backdrop.effects.blur
import org.breezyweather.R
import org.breezyweather.ui.common.widgets.LocalOriginHeaderCollapseState
import org.breezyweather.ui.theme.originos.LocalIsOriginAtmosphericSurface
import org.breezyweather.ui.theme.originos.LocalOriginOverlayBackdrop
import org.breezyweather.ui.theme.originos.OriginGlassSurfaceRole
import org.breezyweather.ui.theme.originos.OriginTheme
import org.breezyweather.ui.theme.originos.originGlassSurface
import kotlin.math.ln

private val topAppBarElevation = 6.dp

internal fun ColorScheme.applyTonalElevation(backgroundColor: Color, elevation: Dp): Color {
    return if (backgroundColor == surface) {
        surfaceColorAtElevation(elevation)
    } else {
        backgroundColor
    }
}
internal fun ColorScheme.surfaceColorAtElevation(elevation: Dp): Color {
    if (elevation == 0.dp) return surface
    val alpha = ((4.5f * ln(elevation.value + 1)) + 2f) / 100f
    return surfaceTint.copy(alpha = alpha).compositeOver(surface)
}

@Composable
fun FitStatusBarTopAppBar(
    title: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    navigationIcon: @Composable (() -> Unit) = {},
    actions: @Composable RowScope.() -> Unit = {},
    scrollBehavior: TopAppBarScrollBehavior? = null,
) {
    val isOriginAtmospheric = LocalIsOriginAtmosphericSurface.current
    if (isOriginAtmospheric) {
        androidx.compose.runtime.SideEffect {
            scrollBehavior?.state?.heightOffsetLimit = 0f
        }
        OriginGlassTopHeaderBar(
            title = title,
            navigationIcon = navigationIcon,
            actions = actions,
            scrollBehavior = scrollBehavior,
            modifier = modifier
        )
        return
    }

    LargeTopAppBar(
        title = title,
        modifier = modifier,
        navigationIcon = navigationIcon,
        actions = actions,
        colors = TopAppBarDefaults.topAppBarColors(
            containerColor = Color.Transparent,
            scrolledContainerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.94f),
            navigationIconContentColor = MaterialTheme.colorScheme.onSurface,
            titleContentColor = MaterialTheme.colorScheme.onSurface,
            actionIconContentColor = MaterialTheme.colorScheme.onSurface
        ),
        scrollBehavior = scrollBehavior,
        windowInsets = WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal + WindowInsetsSides.Top)
    )
}

@Composable
fun FitStatusBarTopAppBar(
    title: String,
    onBackPressed: () -> Unit,
    modifier: Modifier = Modifier,
    actions: @Composable RowScope.() -> Unit = {},
    scrollBehavior: TopAppBarScrollBehavior? = null,
) {
    val isOriginAtmospheric = LocalIsOriginAtmosphericSurface.current
    if (isOriginAtmospheric) {
        androidx.compose.runtime.SideEffect {
            scrollBehavior?.state?.heightOffsetLimit = 0f
        }
        val colors = OriginTheme.colors
        val typography = OriginTheme.typography
        val titleStyle = remember(typography) {
            typography.bodyCompact.copy(
                fontSize = 18.sp,
                lineHeight = 22.sp,
                fontWeight = FontWeight.Medium
            )
        }
        OriginGlassTopHeaderBar(
            title = {
                Text(
                    text = title,
                    style = titleStyle,
                    color = colors.onGlassPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            },
            navigationIcon = {
                OriginCircularBackButton(onBackPressed = onBackPressed)
            },
            actions = actions,
            scrollBehavior = scrollBehavior,
            modifier = modifier
        )
        return
    }

    FitStatusBarTopAppBar(
        title = { Text(text = title) },
        modifier = modifier,
        navigationIcon = {
            IconButton(onClick = onBackPressed) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = stringResource(R.string.action_back),
                    tint = MaterialTheme.colorScheme.onSurface
                )
            }
        },
        actions = actions,
        scrollBehavior = scrollBehavior
    )
}

@Composable
fun BWCenterAlignedTopAppBar(
    title: String,
    modifier: Modifier = Modifier,
    onBackPressed: (() -> Unit)? = null,
    actions: @Composable RowScope.() -> Unit = {},
    windowInsets: WindowInsets = WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal + WindowInsetsSides.Top),
) {
    val isOriginAtmospheric = LocalIsOriginAtmosphericSurface.current
    if (isOriginAtmospheric) {
        val colors = OriginTheme.colors
        val typography = OriginTheme.typography
        val titleStyle = remember(typography) {
            typography.bodyCompact.copy(
                fontSize = 18.sp,
                lineHeight = 22.sp,
                fontWeight = FontWeight.Medium
            )
        }
        OriginGlassTopHeaderBar(
            title = {
                Text(
                    text = title,
                    style = titleStyle,
                    color = colors.onGlassPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            },
            navigationIcon = {
                if (onBackPressed != null) {
                    OriginCircularBackButton(onBackPressed = onBackPressed)
                }
            },
            actions = actions,
            modifier = modifier
        )
        return
    }

    CenterAlignedTopAppBar(
        title = { Text(text = title) },
        modifier = modifier,
        colors = TopAppBarDefaults.centerAlignedTopAppBarColors(
            containerColor = Color.Transparent,
            navigationIconContentColor = MaterialTheme.colorScheme.onSurface,
            titleContentColor = MaterialTheme.colorScheme.onSurface,
            actionIconContentColor = MaterialTheme.colorScheme.onSurface
        ),
        navigationIcon = onBackPressed?.let {
            {
                IconButton(onClick = onBackPressed) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = stringResource(R.string.action_back),
                        tint = MaterialTheme.colorScheme.onSurface
                    )
                }
            }
        } ?: {},
        actions = actions,
        windowInsets = windowInsets
    )
}

@Composable
private fun OriginCircularBackButton(
    onBackPressed: () -> Unit,
) {
    val colors = OriginTheme.colors
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scaleState = animateFloatAsState(
        targetValue = if (isPressed) 0.94f else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "originCircularBackScale"
    )
    Box(
        modifier = Modifier
            .size(40.dp)
            .graphicsLayer {
                val s = scaleState.value
                scaleX = s
                scaleY = s
            }
            .originGlassSurface(
                shape = CircleShape,
                role = OriginGlassSurfaceRole.CIRCLE_BUTTON,
                isPressed = isPressed,
                useOverlayBackdrop = true
            )
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = onBackPressed
            ),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
            contentDescription = stringResource(R.string.action_back),
            tint = colors.onGlassPrimary,
            modifier = Modifier.size(20.dp)
        )
    }
}

@Composable
private fun OriginGlassTopHeaderBar(
    title: @Composable () -> Unit,
    navigationIcon: @Composable () -> Unit,
    actions: @Composable RowScope.() -> Unit,
    modifier: Modifier = Modifier,
    scrollBehavior: TopAppBarScrollBehavior? = null,
) {
    val colors = OriginTheme.colors
    val typography = OriginTheme.typography
    val density = LocalDensity.current
    val statusTop = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val supportsRenderEffect = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
    val overlayBackdrop = if (supportsRenderEffect) LocalOriginOverlayBackdrop.current else null
    val collapseState = LocalOriginHeaderCollapseState.current

    val backdropSpanPx = remember(density) { with(density) { 52.dp.toPx() } }
    val titleSlidePx = remember(density) { with(density) { 6.dp.toPx() } }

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

    val backdropAlphaProvider = remember(collapseState, scrollBehavior, backdropSpanPx) {
        {
            val scrollFallback = scrollBehavior?.let {
                ((-it.state.contentOffset) / backdropSpanPx).coerceIn(0f, 1f)
            } ?: 0f
            if (collapseState != null) {
                maxOf(collapseState.progress, scrollFallback)
            } else {
                scrollFallback
            }
        }
    }
    val titleAlphaProvider = remember(collapseState) {
        {
            if (collapseState?.hasEditorialTitle == true) {
                ((collapseState.progress - 0.45f) / 0.55f).coerceIn(0f, 1f)
            } else {
                1f
            }
        }
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .clipToBounds()
    ) {
        Box(
            modifier = Modifier
                .matchParentSize()
                .graphicsLayer {
                    alpha = backdropAlphaProvider()
                }
                .then(
                    if (supportsRenderEffect && overlayBackdrop != null) {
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

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .windowInsetsPadding(WindowInsets.displayCutout.only(WindowInsetsSides.Horizontal))
                .padding(top = statusTop + 10.dp, start = 16.dp, end = 16.dp, bottom = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Box(
                modifier = Modifier.widthIn(min = 40.dp),
                contentAlignment = Alignment.CenterStart
            ) {
                navigationIcon()
            }

            val headerTitleStyle = remember(typography) {
                typography.bodyCompact.copy(
                    fontSize = 18.sp,
                    lineHeight = 22.sp,
                    fontWeight = FontWeight.Medium
                )
            }
            Box(
                modifier = Modifier
                    .weight(1f)
                    .padding(horizontal = 12.dp)
                    .graphicsLayer {
                        val t = titleAlphaProvider()
                        alpha = t
                        translationY = (1f - t) * titleSlidePx
                    },
                contentAlignment = Alignment.Center
            ) {
                CompositionLocalProvider(
                    LocalContentColor provides colors.onGlassPrimary,
                    LocalTextStyle provides headerTitleStyle
                ) {
                    title()
                }
            }

            Row(
                modifier = Modifier.widthIn(min = 40.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.End,
                content = actions
            )
        }

        Box(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .height(0.5.dp)
                .graphicsLayer {
                    alpha = backdropAlphaProvider()
                }
                .drawBehind {
                    drawRect(headerHairlineColor)
                }
        )
    }
}

enum class BottomInsetKey { INSTANCE }
fun LazyListScope.bottomInsetItem(
    extraHeight: Dp = 0.dp,
) = item(
    key = BottomInsetKey.INSTANCE,
    contentType = BottomInsetKey.INSTANCE
) {
    Column {
        Spacer(modifier = Modifier.height(extraHeight))
    }
}
