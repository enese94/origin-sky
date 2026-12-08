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

import android.os.Build
import android.view.View
import android.view.Window
import androidx.compose.foundation.gestures.ScrollableState
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.DialogWindowProvider
import kotlin.math.floor

// RGB is unused by BlendMode.DstIn; avoid #000000 while keeping full 1f->0.10f alpha mask.
private val FadeOpaqueMask = Color(0xFF0F1E36)
private val FadeColorStops = arrayOf(
    0f to FadeOpaqueMask,
    0.45f to FadeOpaqueMask.copy(alpha = 0.72f),
    0.80f to FadeOpaqueMask.copy(alpha = 0.24f),
    1f to FadeOpaqueMask.copy(alpha = 0.10f)
)

/**
 * Progressive bottom edge fade for scrollable containers whose content flows
 * edge-to-edge behind the system navigation gesture pill.
 *
 * Uses [CompositingStrategy.Offscreen] + [BlendMode.DstIn] only when
 * [fadeHeight] > 0.dp (and, if [scrollableState] is supplied, while it can still scroll forward)
 * and shades only the bottom fade strip instead of the full viewport.
 */
@Composable
fun Modifier.originBottomGestureEdgeFade(
    fadeHeight: Dp = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding(),
    scrollableState: ScrollableState? = null,
): Modifier {
    if (fadeHeight <= 0.dp) return this

    val fadePx = with(LocalDensity.current) { (fadeHeight + 14.dp).toPx() }
    if (fadePx <= 0f) return this

    val fadePxState = rememberUpdatedState(fadePx)
    val shouldApplyFadeState = scrollableState?.let { state ->
        remember(state) {
            derivedStateOf { state.canScrollForward }
        }
    }
    return this
        .graphicsLayer {
            val active = shouldApplyFadeState?.value ?: true
            compositingStrategy = if (active) {
                CompositingStrategy.Offscreen
            } else {
                CompositingStrategy.Auto
            }
        }
        .drawWithCache {
            val totalFadePx = fadePxState.value
            val endY = size.height
            val startY = (endY - totalFadePx).coerceAtLeast(0f)
            val rectTop = floor(startY)
            val rectHeight = (endY - rectTop).coerceAtLeast(0f)
            val rectTopLeft = Offset(0f, rectTop)
            val rectSize = Size(size.width, rectHeight)
            val fadeBrush = if (totalFadePx > 0f && endY > startY) {
                Brush.verticalGradient(
                    colorStops = FadeColorStops,
                    startY = startY,
                    endY = endY
                )
            } else {
                null
            }
            onDrawWithContent {
                drawContent()
                if (fadeBrush != null && (shouldApplyFadeState?.value != false)) {
                    // Only blend the bottom fade strip; above startY the clamped alpha is 1.0 (no-op).
                    drawRect(
                        brush = fadeBrush,
                        topLeft = rectTopLeft,
                        size = rectSize,
                        blendMode = BlendMode.DstIn
                    )
                }
            }
        }
}

/**
 * Disables Android 10+ forced navigation bar contrast scrims on ModalBottomSheet dialog
 * windows so edge-to-edge sheet backdrops render cleanly behind the transparent gesture pill.
 */
@Composable
fun DisableSheetNavigationBarContrast() {
    val view = LocalView.current
    SideEffect {
        var current: Any? = view
        var dialogWindow: Window? = null
        while (current != null) {
            if (current is DialogWindowProvider) {
                dialogWindow = current.window
                break
            }
            current = (current as? View)?.parent
        }
        dialogWindow?.let { window ->
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                window.isNavigationBarContrastEnforced = false
            }
        }
    }
}
