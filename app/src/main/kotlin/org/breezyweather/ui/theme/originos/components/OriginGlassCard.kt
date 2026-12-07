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

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import org.breezyweather.ui.theme.originos.OriginGlassSurfaceRole
import org.breezyweather.ui.theme.originos.originGlassSurface

/**
 * Computes nested inner corner radius following $R_{inner} = R_{outer} - Padding$
 * so inner highlights and chips stay optically concentric with [OriginGlassCard].
 */
fun originNestedCornerRadius(
    outerRadius: Dp = 26.dp,
    padding: Dp = 20.dp,
): Dp = (outerRadius - padding).coerceAtLeast(8.dp)

/**
 * Modular OriginOS glass container powered by real GPU backdrop shaders (`com.kyant.backdrop`):
 * - Dynamic Liquid Glass: live backdrop vibrancy + optical blur + AGSL lens refraction & chromatic dispersion
 * - Frosted Glass: heavy GPU backdrop blur + frosted acrylic tone curve + uniform matte rim
 * - Simple Blur: clean borderless live GPU backdrop blur
 */
@Composable
fun OriginGlassCard(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(26.dp),
    elevated: Boolean = false,
    contentPadding: PaddingValues = PaddingValues(20.dp),
    enableBlurEffect: Boolean = true,
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (onClick != null && isPressed) 0.97f else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMediumLow
        ),
        label = "originGlassCardScale"
    )

    val role = if (elevated) OriginGlassSurfaceRole.ELEVATED_CARD else OriginGlassSurfaceRole.CARD
    val interactiveModifier = if (onClick != null) {
        Modifier.clickable(
            interactionSource = interactionSource,
            indication = null,
            onClick = onClick
        )
    } else {
        Modifier
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .originGlassSurface(
                shape = shape,
                role = role,
                isPressed = onClick != null && isPressed,
                enableBlurEffect = enableBlurEffect
            )
            .then(interactiveModifier)
            .padding(contentPadding),
        content = content
    )
}
