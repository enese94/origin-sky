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
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.shape.CornerBasedShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.unit.dp
import com.kyant.backdrop.BackdropEffectScope
import com.kyant.backdrop.drawBackdrop
import com.kyant.backdrop.drawPlainBackdrop
import com.kyant.backdrop.effects.blur
import com.kyant.backdrop.effects.colorControls
import com.kyant.backdrop.effects.lens
import com.kyant.backdrop.effects.vibrancy
import com.kyant.backdrop.highlight.Highlight
import com.kyant.backdrop.highlight.HighlightStyle
import com.kyant.backdrop.shadow.InnerShadow
import com.kyant.backdrop.shadow.Shadow
import org.breezyweather.common.options.appearance.OriginGlassStyle
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.sin

private val LiquidHighlightColor = Color.White.copy(alpha = 0.48f)
private val FrostedHighlightColor = Color.White.copy(alpha = 0.36f)
private val FloatingGlassShadow = Shadow(
    radius = 14.dp,
    color = Color(0x28071122)
)
private val FloatingGlassShadowProvider: () -> Shadow = { FloatingGlassShadow }
private val PressedGlassInnerShadow = InnerShadow(
    radius = 10.dp,
    color = Color(0x24FFFFFF)
)
private val PressedGlassInnerShadowProvider: () -> InnerShadow = { PressedGlassInnerShadow }

enum class OriginGlassSurfaceRole {
    CARD,
    ELEVATED_CARD,
    PILL,
    CIRCLE_BUTTON,
    CHART_PLATE,
    DIALOG,
    MENU,
}

@Immutable
data class OriginGlassSpec(
    val style: OriginGlassStyle,
    val blurRadiusDp: Float,
    val refractionHeightDp: Float,
    val refractionAmountDp: Float,
    val chromaticAberration: Boolean,
    val vibrancyEnabled: Boolean,
    val frostBrightness: Float,
    val frostContrast: Float,
    val frostSaturation: Float,
    val highlightWidthDp: Float,
    val highlightAlpha: Float,
    val usesDynamicAngleHighlight: Boolean,
    val hasFrostedVeil: Boolean,
    val surfaceTintColor: Color,
    val fallbackFillTop: Color,
    val fallbackFillBottom: Color,
    val borderWidthDp: Float,
    val borderTopColor: Color,
    val borderMidColor: Color,
    val borderBottomColor: Color,
    val modalContainerColor: Color,
) {
    val hasSpecularSheen: Boolean
        get() = style == OriginGlassStyle.LIQUID_GLASS

    val hasDynamicSheenAnimation: Boolean
        get() = usesDynamicAngleHighlight

    val blurRadiusPx: Float
        get() = blurRadiusDp

    val topFillColor: Color
        get() = fallbackFillTop

    val bottomFillColor: Color
        get() = fallbackFillBottom

    val fillBrush: Brush by lazy(LazyThreadSafetyMode.PUBLICATION) {
        Brush.verticalGradient(listOf(fallbackFillTop, fallbackFillBottom))
    }

    val borderBrush: Brush by lazy(LazyThreadSafetyMode.PUBLICATION) {
        Brush.verticalGradient(listOf(borderTopColor, borderMidColor, borderBottomColor))
    }
}

object OriginGlassSpecs {

    private val LIGHT_SKY_SCRIM = Color(0xFF0F1E36)

    private fun adaptiveGlassSurface(
        colors: OriginColorScheme,
        darkSkyTint: Color,
        lightSkyAlpha: Float,
    ): Color = if (colors.isLightSky) {
        LIGHT_SKY_SCRIM.copy(alpha = lightSkyAlpha.coerceIn(0f, 0.85f))
    } else {
        darkSkyTint
    }

    fun resolve(
        style: OriginGlassStyle,
        colors: OriginColorScheme,
        role: OriginGlassSurfaceRole = OriginGlassSurfaceRole.CARD,
        isPressed: Boolean = false,
    ): OriginGlassSpec {
        val pressBoost = if (isPressed) 0.08f else 0f
        return when (style) {
            OriginGlassStyle.LIQUID_GLASS -> resolveLiquidGlass(colors, role, pressBoost)
            OriginGlassStyle.FROSTED_GLASS -> resolveFrostedGlass(colors, role, pressBoost)
            OriginGlassStyle.SIMPLE_BLUR -> resolveSimpleBlur(colors, role, pressBoost)
        }
    }

    private fun resolveLiquidGlass(
        colors: OriginColorScheme,
        role: OriginGlassSurfaceRole,
        pressBoost: Float,
    ): OriginGlassSpec {
        val accentTint = colors.accentPrimary
        return when (role) {
            OriginGlassSurfaceRole.CARD, OriginGlassSurfaceRole.CHART_PLATE -> {
                val clearGlassTint = adaptiveGlassSurface(
                    colors = colors,
                    darkSkyTint = colors.glassSurfacePrimary.copy(
                        alpha = (0.30f + pressBoost).coerceIn(0f, 0.52f)
                    ),
                    lightSkyAlpha = 0.50f + pressBoost
                )
                OriginGlassSpec(
                    style = OriginGlassStyle.LIQUID_GLASS,
                    blurRadiusDp = 9f,
                    refractionHeightDp = 10f,
                    refractionAmountDp = 22f,
                    chromaticAberration = true,
                    vibrancyEnabled = true,
                    frostBrightness = 0.02f,
                    frostContrast = 1.04f,
                    frostSaturation = 1.35f,
                    highlightWidthDp = 0.65f,
                    highlightAlpha = (0.36f + pressBoost * 1.25f).coerceIn(0f, 1f),
                    usesDynamicAngleHighlight = true,
                    hasFrostedVeil = false,
                    surfaceTintColor = clearGlassTint,
                    fallbackFillTop = if (colors.isLightSky) {
                        LIGHT_SKY_SCRIM.copy(alpha = (0.56f + pressBoost).coerceIn(0f, 0.72f))
                    } else {
                        lerp(colors.glassSurfacePrimary, Color(0x36FFFFFF), 0.14f + pressBoost)
                    },
                    fallbackFillBottom = if (colors.isLightSky) {
                        LIGHT_SKY_SCRIM.copy(alpha = (0.64f + pressBoost).coerceIn(0f, 0.78f))
                    } else {
                        colors.glassSurfacePrimary.copy(alpha = 0.72f)
                    },
                    borderWidthDp = 0.65f,
                    borderTopColor = Color(0x46FFFFFF),
                    borderMidColor = accentTint.copy(alpha = 0.24f),
                    borderBottomColor = Color(0x16FFFFFF),
                    modalContainerColor = lerp(colors.skyTop, Color(0xFF0E1B34), 0.35f).copy(alpha = 0.92f)
                )
            }

            OriginGlassSurfaceRole.ELEVATED_CARD -> {
                OriginGlassSpec(
                    style = OriginGlassStyle.LIQUID_GLASS,
                    blurRadiusDp = 10f,
                    refractionHeightDp = 12f,
                    refractionAmountDp = 26f,
                    chromaticAberration = true,
                    vibrancyEnabled = true,
                    frostBrightness = 0.04f,
                    frostContrast = 1.05f,
                    frostSaturation = 1.40f,
                    highlightWidthDp = 0.70f,
                    highlightAlpha = (0.40f + pressBoost * 1.25f).coerceIn(0f, 1f),
                    usesDynamicAngleHighlight = true,
                    hasFrostedVeil = false,
                    surfaceTintColor = adaptiveGlassSurface(
                        colors = colors,
                        darkSkyTint = Color(0x22FFFFFF),
                        lightSkyAlpha = 0.54f + pressBoost
                    ),
                    fallbackFillTop = if (colors.isLightSky) {
                        LIGHT_SKY_SCRIM.copy(alpha = (0.60f + pressBoost).coerceIn(0f, 0.75f))
                    } else {
                        Color(0x2CFFFFFF)
                    },
                    fallbackFillBottom = if (colors.isLightSky) {
                        LIGHT_SKY_SCRIM.copy(alpha = (0.68f + pressBoost).coerceIn(0f, 0.80f))
                    } else {
                        Color(0x16FFFFFF)
                    },
                    borderWidthDp = 0.70f,
                    borderTopColor = Color(0x50FFFFFF),
                    borderMidColor = accentTint.copy(alpha = 0.28f),
                    borderBottomColor = Color(0x18FFFFFF),
                    modalContainerColor = lerp(colors.skyTop, Color(0xFF10203E), 0.35f).copy(alpha = 0.93f)
                )
            }

            OriginGlassSurfaceRole.PILL -> {
                OriginGlassSpec(
                    style = OriginGlassStyle.LIQUID_GLASS,
                    blurRadiusDp = 6f,
                    refractionHeightDp = 5f,
                    refractionAmountDp = 12f,
                    chromaticAberration = true,
                    vibrancyEnabled = true,
                    frostBrightness = 0.03f,
                    frostContrast = 1.05f,
                    frostSaturation = 1.38f,
                    highlightWidthDp = 0.55f,
                    highlightAlpha = if (pressBoost > 0f) 0.42f else 0.28f,
                    usesDynamicAngleHighlight = true,
                    hasFrostedVeil = false,
                    surfaceTintColor = adaptiveGlassSurface(
                        colors = colors,
                        darkSkyTint = Color(0x1AFFFFFF),
                        lightSkyAlpha = 0.55f + pressBoost
                    ),
                    fallbackFillTop = if (colors.isLightSky) {
                        LIGHT_SKY_SCRIM.copy(alpha = (0.62f + pressBoost).coerceIn(0f, 0.76f))
                    } else {
                        Color(0x28FFFFFF)
                    },
                    fallbackFillBottom = if (colors.isLightSky) {
                        LIGHT_SKY_SCRIM.copy(alpha = (0.70f + pressBoost).coerceIn(0f, 0.82f))
                    } else {
                        Color(0x12FFFFFF)
                    },
                    borderWidthDp = 0.6f,
                    borderTopColor = Color(0x36FFFFFF),
                    borderMidColor = accentTint.copy(alpha = 0.22f),
                    borderBottomColor = Color(0x16FFFFFF),
                    modalContainerColor = colors.skyMid.copy(alpha = 0.90f)
                )
            }

            OriginGlassSurfaceRole.CIRCLE_BUTTON -> {
                OriginGlassSpec(
                    style = OriginGlassStyle.LIQUID_GLASS,
                    blurRadiusDp = 5f,
                    refractionHeightDp = 7f,
                    refractionAmountDp = 16f,
                    chromaticAberration = true,
                    vibrancyEnabled = true,
                    frostBrightness = 0.04f,
                    frostContrast = 1.06f,
                    frostSaturation = 1.42f,
                    highlightWidthDp = 0.6f,
                    highlightAlpha = if (pressBoost > 0f) 0.46f else 0.34f,
                    usesDynamicAngleHighlight = true,
                    hasFrostedVeil = false,
                    surfaceTintColor = adaptiveGlassSurface(
                        colors = colors,
                        darkSkyTint = Color(0x1EFFFFFF),
                        lightSkyAlpha = 0.55f + pressBoost
                    ),
                    fallbackFillTop = if (colors.isLightSky) {
                        LIGHT_SKY_SCRIM.copy(alpha = (0.62f + pressBoost).coerceIn(0f, 0.76f))
                    } else {
                        Color(0x30FFFFFF)
                    },
                    fallbackFillBottom = if (colors.isLightSky) {
                        LIGHT_SKY_SCRIM.copy(alpha = (0.70f + pressBoost).coerceIn(0f, 0.82f))
                    } else {
                        Color(0x16FFFFFF)
                    },
                    borderWidthDp = 0.65f,
                    borderTopColor = Color(0x42FFFFFF),
                    borderMidColor = accentTint.copy(alpha = 0.22f),
                    borderBottomColor = Color(0x16FFFFFF),
                    modalContainerColor = colors.skyMid.copy(alpha = 0.90f)
                )
            }

            OriginGlassSurfaceRole.DIALOG, OriginGlassSurfaceRole.MENU -> {
                val base = lerp(colors.skyTop, Color(0xFF0E1B36), 0.45f)
                OriginGlassSpec(
                    style = OriginGlassStyle.LIQUID_GLASS,
                    blurRadiusDp = 16f,
                    refractionHeightDp = 12f,
                    refractionAmountDp = 24f,
                    chromaticAberration = true,
                    vibrancyEnabled = true,
                    frostBrightness = 0.02f,
                    frostContrast = 1.04f,
                    frostSaturation = 1.3f,
                    highlightWidthDp = 0.70f,
                    highlightAlpha = 0.40f,
                    usesDynamicAngleHighlight = false,
                    hasFrostedVeil = false,
                    surfaceTintColor = base.copy(alpha = 0.78f),
                    fallbackFillTop = lerp(base, Color(0xFF284372), 0.22f).copy(alpha = 0.93f),
                    fallbackFillBottom = base.copy(alpha = 0.95f),
                    borderWidthDp = 0.70f,
                    borderTopColor = Color(0x4CFFFFFF),
                    borderMidColor = accentTint.copy(alpha = 0.22f),
                    borderBottomColor = Color(0x16FFFFFF),
                    modalContainerColor = base.copy(alpha = 0.97f)
                )
            }
        }
    }

    private fun resolveFrostedGlass(
        colors: OriginColorScheme,
        role: OriginGlassSurfaceRole,
        pressBoost: Float,
    ): OriginGlassSpec {
        val isLightSky = colors.isLightSky
        val frostBrightness = if (isLightSky) -0.14f else 0.02f
        val frostContrast = if (isLightSky) 1.00f else 0.94f
        val frostSaturation = if (isLightSky) 1.12f else 1.18f
        return when (role) {
            OriginGlassSurfaceRole.CARD, OriginGlassSurfaceRole.CHART_PLATE -> {
                val frostTint = if (isLightSky) {
                    LIGHT_SKY_SCRIM.copy(alpha = (0.52f + pressBoost * 0.6f).coerceIn(0f, 0.68f))
                } else {
                    lerp(colors.skyMid, Color(0xFF94A3B8), 0.22f).copy(
                        alpha = (0.36f + pressBoost * 0.6f).coerceIn(0f, 0.56f)
                    )
                }
                OriginGlassSpec(
                    style = OriginGlassStyle.FROSTED_GLASS,
                    blurRadiusDp = 28f,
                    refractionHeightDp = 0f,
                    refractionAmountDp = 0f,
                    chromaticAberration = false,
                    vibrancyEnabled = false,
                    frostBrightness = frostBrightness,
                    frostContrast = frostContrast,
                    frostSaturation = frostSaturation,
                    highlightWidthDp = 0.65f,
                    highlightAlpha = 0.34f,
                    usesDynamicAngleHighlight = false,
                    hasFrostedVeil = true,
                    surfaceTintColor = frostTint,
                    fallbackFillTop = if (isLightSky) {
                        lerp(colors.skyMid, LIGHT_SKY_SCRIM, 0.74f).copy(alpha = 0.64f)
                    } else {
                        lerp(colors.skyMid, Color(0xFF64748B), 0.22f).copy(alpha = 0.56f)
                    },
                    fallbackFillBottom = if (isLightSky) {
                        lerp(colors.skyTop, LIGHT_SKY_SCRIM, 0.82f).copy(alpha = 0.70f)
                    } else {
                        lerp(colors.skyTop, Color(0xFF475569), 0.18f).copy(alpha = 0.50f)
                    },
                    borderWidthDp = 0.65f,
                    borderTopColor = Color(0x38FFFFFF),
                    borderMidColor = Color(0x28FFFFFF),
                    borderBottomColor = Color(0x1CFFFFFF),
                    modalContainerColor = lerp(colors.skyMid, Color(0xFF273957), 0.45f).copy(alpha = 0.95f)
                )
            }

            OriginGlassSurfaceRole.ELEVATED_CARD -> {
                val frostTint = if (isLightSky) {
                    LIGHT_SKY_SCRIM.copy(alpha = (0.56f + pressBoost * 0.6f).coerceIn(0f, 0.72f))
                } else {
                    lerp(colors.skyMid, Color(0xFF94A3B8), 0.26f).copy(alpha = 0.42f)
                }
                OriginGlassSpec(
                    style = OriginGlassStyle.FROSTED_GLASS,
                    blurRadiusDp = 30f,
                    refractionHeightDp = 0f,
                    refractionAmountDp = 0f,
                    chromaticAberration = false,
                    vibrancyEnabled = false,
                    frostBrightness = frostBrightness,
                    frostContrast = frostContrast,
                    frostSaturation = frostSaturation,
                    highlightWidthDp = 0.85f,
                    highlightAlpha = 0.54f,
                    usesDynamicAngleHighlight = false,
                    hasFrostedVeil = true,
                    surfaceTintColor = frostTint,
                    fallbackFillTop = if (isLightSky) {
                        lerp(colors.skyMid, LIGHT_SKY_SCRIM, 0.78f).copy(alpha = 0.68f)
                    } else {
                        lerp(colors.skyMid, Color(0xFF64748B), 0.26f).copy(alpha = 0.62f)
                    },
                    fallbackFillBottom = if (isLightSky) {
                        lerp(colors.skyTop, LIGHT_SKY_SCRIM, 0.85f).copy(alpha = 0.74f)
                    } else {
                        lerp(colors.skyTop, Color(0xFF475569), 0.22f).copy(alpha = 0.56f)
                    },
                    borderWidthDp = 0.9f,
                    borderTopColor = Color(0x52FFFFFF),
                    borderMidColor = Color(0x46FFFFFF),
                    borderBottomColor = Color(0x3EFFFFFF),
                    modalContainerColor = lerp(colors.skyMid, Color(0xFF2B3E5E), 0.45f).copy(alpha = 0.96f)
                )
            }

            OriginGlassSurfaceRole.PILL -> {
                val frostTint = if (isLightSky) {
                    LIGHT_SKY_SCRIM.copy(alpha = (0.56f + pressBoost * 0.6f).coerceIn(0f, 0.72f))
                } else {
                    lerp(colors.skyMid, LIGHT_SKY_SCRIM, 0.55f).copy(alpha = 0.44f)
                }
                OriginGlassSpec(
                    style = OriginGlassStyle.FROSTED_GLASS,
                    blurRadiusDp = 24f,
                    refractionHeightDp = 0f,
                    refractionAmountDp = 0f,
                    chromaticAberration = false,
                    vibrancyEnabled = false,
                    frostBrightness = frostBrightness,
                    frostContrast = frostContrast,
                    frostSaturation = frostSaturation,
                    highlightWidthDp = 0.55f,
                    highlightAlpha = 0.30f,
                    usesDynamicAngleHighlight = false,
                    hasFrostedVeil = true,
                    surfaceTintColor = frostTint,
                    fallbackFillTop = if (isLightSky) LIGHT_SKY_SCRIM.copy(alpha = 0.64f) else frostTint.copy(alpha = 0.56f),
                    fallbackFillBottom = if (isLightSky) LIGHT_SKY_SCRIM.copy(alpha = 0.72f) else frostTint.copy(alpha = 0.64f),
                    borderWidthDp = 0.60f,
                    borderTopColor = Color(0x34FFFFFF),
                    borderMidColor = Color(0x26FFFFFF),
                    borderBottomColor = Color(0x1AFFFFFF),
                    modalContainerColor = lerp(colors.skyMid, Color(0xFF2B3E5E), 0.45f).copy(alpha = 0.94f)
                )
            }

            OriginGlassSurfaceRole.CIRCLE_BUTTON -> {
                val frostTint = if (isLightSky) {
                    LIGHT_SKY_SCRIM.copy(alpha = (0.56f + pressBoost * 0.6f).coerceIn(0f, 0.72f))
                } else {
                    lerp(colors.skyMid, LIGHT_SKY_SCRIM, 0.55f).copy(alpha = 0.46f)
                }
                OriginGlassSpec(
                    style = OriginGlassStyle.FROSTED_GLASS,
                    blurRadiusDp = 24f,
                    refractionHeightDp = 0f,
                    refractionAmountDp = 0f,
                    chromaticAberration = false,
                    vibrancyEnabled = false,
                    frostBrightness = frostBrightness,
                    frostContrast = frostContrast,
                    frostSaturation = frostSaturation,
                    highlightWidthDp = 0.60f,
                    highlightAlpha = 0.34f,
                    usesDynamicAngleHighlight = false,
                    hasFrostedVeil = true,
                    surfaceTintColor = frostTint,
                    fallbackFillTop = if (isLightSky) LIGHT_SKY_SCRIM.copy(alpha = 0.64f) else frostTint.copy(alpha = 0.58f),
                    fallbackFillBottom = if (isLightSky) LIGHT_SKY_SCRIM.copy(alpha = 0.72f) else frostTint.copy(alpha = 0.66f),
                    borderWidthDp = 0.65f,
                    borderTopColor = Color(0x38FFFFFF),
                    borderMidColor = Color(0x2AFFFFFF),
                    borderBottomColor = Color(0x1EFFFFFF),
                    modalContainerColor = lerp(colors.skyMid, Color(0xFF2B3E5E), 0.45f).copy(alpha = 0.94f)
                )
            }

            OriginGlassSurfaceRole.DIALOG, OriginGlassSurfaceRole.MENU -> {
                val base = lerp(colors.skyMid, Color(0xFF243552), 0.50f)
                OriginGlassSpec(
                    style = OriginGlassStyle.FROSTED_GLASS,
                    blurRadiusDp = 28f,
                    refractionHeightDp = 0f,
                    refractionAmountDp = 0f,
                    chromaticAberration = false,
                    vibrancyEnabled = false,
                    frostBrightness = 0.05f,
                    frostContrast = 0.90f,
                    frostSaturation = 1.15f,
                    highlightWidthDp = 0.85f,
                    highlightAlpha = 0.46f,
                    usesDynamicAngleHighlight = false,
                    hasFrostedVeil = true,
                    surfaceTintColor = base.copy(alpha = 0.84f),
                    fallbackFillTop = base.copy(alpha = 0.94f),
                    fallbackFillBottom = base.copy(alpha = 0.96f),
                    borderWidthDp = 0.9f,
                    borderTopColor = Color(0x46FFFFFF),
                    borderMidColor = Color(0x3EFFFFFF),
                    borderBottomColor = Color(0x38FFFFFF),
                    modalContainerColor = base.copy(alpha = 0.95f)
                )
            }
        }
    }

    private fun resolveSimpleBlur(
        colors: OriginColorScheme,
        role: OriginGlassSurfaceRole,
        pressBoost: Float,
    ): OriginGlassSpec {
        return when (role) {
            OriginGlassSurfaceRole.CARD, OriginGlassSurfaceRole.CHART_PLATE -> {
                val flat = adaptiveGlassSurface(
                    colors = colors,
                    darkSkyTint = colors.glassSurfacePrimary.copy(
                        alpha = (0.34f + pressBoost * 0.4f).coerceIn(0.18f, 0.56f)
                    ),
                    lightSkyAlpha = (0.52f + pressBoost * 0.4f).coerceIn(0.48f, 0.66f)
                )
                OriginGlassSpec(
                    style = OriginGlassStyle.SIMPLE_BLUR,
                    blurRadiusDp = 14f,
                    refractionHeightDp = 0f,
                    refractionAmountDp = 0f,
                    chromaticAberration = false,
                    vibrancyEnabled = false,
                    frostBrightness = 0f,
                    frostContrast = 1f,
                    frostSaturation = 1f,
                    highlightWidthDp = 0f,
                    highlightAlpha = 0f,
                    usesDynamicAngleHighlight = false,
                    hasFrostedVeil = false,
                    surfaceTintColor = flat,
                    fallbackFillTop = flat,
                    fallbackFillBottom = flat,
                    borderWidthDp = 0f,
                    borderTopColor = Color.Transparent,
                    borderMidColor = Color.Transparent,
                    borderBottomColor = Color.Transparent,
                    modalContainerColor = colors.skyTop.copy(alpha = 0.92f)
                )
            }

            OriginGlassSurfaceRole.ELEVATED_CARD -> {
                val flat = adaptiveGlassSurface(
                    colors = colors,
                    darkSkyTint = Color(0x20FFFFFF),
                    lightSkyAlpha = (0.56f + pressBoost * 0.4f).coerceIn(0.50f, 0.70f)
                )
                OriginGlassSpec(
                    style = OriginGlassStyle.SIMPLE_BLUR,
                    blurRadiusDp = 16f,
                    refractionHeightDp = 0f,
                    refractionAmountDp = 0f,
                    chromaticAberration = false,
                    vibrancyEnabled = false,
                    frostBrightness = 0f,
                    frostContrast = 1f,
                    frostSaturation = 1f,
                    highlightWidthDp = 0f,
                    highlightAlpha = 0f,
                    usesDynamicAngleHighlight = false,
                    hasFrostedVeil = false,
                    surfaceTintColor = flat,
                    fallbackFillTop = flat,
                    fallbackFillBottom = flat,
                    borderWidthDp = 0f,
                    borderTopColor = Color.Transparent,
                    borderMidColor = Color.Transparent,
                    borderBottomColor = Color.Transparent,
                    modalContainerColor = colors.skyTop.copy(alpha = 0.93f)
                )
            }

            OriginGlassSurfaceRole.PILL -> {
                val flat = adaptiveGlassSurface(
                    colors = colors,
                    darkSkyTint = Color(0x1EFFFFFF),
                    lightSkyAlpha = (0.56f + pressBoost * 0.4f).coerceIn(0.50f, 0.70f)
                )
                OriginGlassSpec(
                    style = OriginGlassStyle.SIMPLE_BLUR,
                    blurRadiusDp = 12f,
                    refractionHeightDp = 0f,
                    refractionAmountDp = 0f,
                    chromaticAberration = false,
                    vibrancyEnabled = false,
                    frostBrightness = 0f,
                    frostContrast = 1f,
                    frostSaturation = 1f,
                    highlightWidthDp = 0f,
                    highlightAlpha = 0f,
                    usesDynamicAngleHighlight = false,
                    hasFrostedVeil = false,
                    surfaceTintColor = flat,
                    fallbackFillTop = flat,
                    fallbackFillBottom = flat,
                    borderWidthDp = 0f,
                    borderTopColor = Color.Transparent,
                    borderMidColor = Color.Transparent,
                    borderBottomColor = Color.Transparent,
                    modalContainerColor = colors.skyTop.copy(alpha = 0.92f)
                )
            }

            OriginGlassSurfaceRole.CIRCLE_BUTTON -> {
                val flat = adaptiveGlassSurface(
                    colors = colors,
                    darkSkyTint = Color(0x22FFFFFF),
                    lightSkyAlpha = (0.56f + pressBoost * 0.4f).coerceIn(0.50f, 0.70f)
                )
                OriginGlassSpec(
                    style = OriginGlassStyle.SIMPLE_BLUR,
                    blurRadiusDp = 12f,
                    refractionHeightDp = 0f,
                    refractionAmountDp = 0f,
                    chromaticAberration = false,
                    vibrancyEnabled = false,
                    frostBrightness = 0f,
                    frostContrast = 1f,
                    frostSaturation = 1f,
                    highlightWidthDp = 0f,
                    highlightAlpha = 0f,
                    usesDynamicAngleHighlight = false,
                    hasFrostedVeil = false,
                    surfaceTintColor = flat,
                    fallbackFillTop = flat,
                    fallbackFillBottom = flat,
                    borderWidthDp = 0f,
                    borderTopColor = Color.Transparent,
                    borderMidColor = Color.Transparent,
                    borderBottomColor = Color.Transparent,
                    modalContainerColor = colors.skyTop.copy(alpha = 0.92f)
                )
            }

            OriginGlassSurfaceRole.DIALOG, OriginGlassSurfaceRole.MENU -> {
                val base = lerp(colors.skyTop, Color(0xFF10192B), 0.50f)
                OriginGlassSpec(
                    style = OriginGlassStyle.SIMPLE_BLUR,
                    blurRadiusDp = 14f,
                    refractionHeightDp = 0f,
                    refractionAmountDp = 0f,
                    chromaticAberration = false,
                    vibrancyEnabled = false,
                    frostBrightness = 0f,
                    frostContrast = 1f,
                    frostSaturation = 1f,
                    highlightWidthDp = 0f,
                    highlightAlpha = 0f,
                    usesDynamicAngleHighlight = false,
                    hasFrostedVeil = false,
                    surfaceTintColor = base.copy(alpha = 0.86f),
                    fallbackFillTop = base.copy(alpha = 0.92f),
                    fallbackFillBottom = base.copy(alpha = 0.92f),
                    borderWidthDp = 0f,
                    borderTopColor = Color.Transparent,
                    borderMidColor = Color.Transparent,
                    borderBottomColor = Color.Transparent,
                    modalContainerColor = base.copy(alpha = 0.92f)
                )
            }
        }
    }
}

/**
 * Real hardware-accelerated glass surface powered by Kyant0/AndroidLiquidGlass (`com.kyant.backdrop`):
 * - [OriginGlassStyle.LIQUID_GLASS]: live backdrop capture + GPU vibrancy + optical blur +
 *   AGSL [lens] refraction with depth & chromatic dispersion + animated angle AGSL [Highlight].
 * - [OriginGlassStyle.FROSTED_GLASS]: live backdrop capture + heavy GPU Gaussian blur +
 *   frosted acrylic color controls + calm matte satin rim + milky frost veil.
 * - [OriginGlassStyle.SIMPLE_BLUR]: live backdrop capture + clean borderless GPU Gaussian blur.
 */
@Composable
fun Modifier.originGlassSurface(
    shape: Shape,
    role: OriginGlassSurfaceRole = OriginGlassSurfaceRole.CARD,
    isPressed: Boolean = false,
    tintOverride: Color? = null,
    useOverlayBackdrop: Boolean = false,
    enableBlurEffect: Boolean = true,
): Modifier {
    val style = OriginTheme.glassStyle
    val colors = OriginTheme.colors
    val phaseState = LocalOriginLiquidPhase.current
    val tiltState = LocalOriginTiltOffset.current
    val supportsRenderEffect = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
    val backdrop = if (enableBlurEffect && supportsRenderEffect) {
        if (useOverlayBackdrop) {
            LocalOriginOverlayBackdrop.current ?: LocalOriginBackdrop.current
        } else {
            LocalOriginBackdrop.current
        }
    } else {
        null
    }
    val spec = remember(style, colors, role, isPressed) {
        OriginGlassSpecs.resolve(
            style = style,
            colors = colors,
            role = role,
            isPressed = isPressed
        )
    }

    val effectiveTint = remember(tintOverride, style, spec, colors.isLightSky) {
        tintOverride?.let { override ->
            when (style) {
                OriginGlassStyle.LIQUID_GLASS -> {
                    val base = override.copy(alpha = (override.alpha * 0.72f).coerceIn(0.08f, 0.72f))
                    if (colors.isLightSky && override.alpha < 0.6f) {
                        lerp(Color(0x8C0F1E36), base.copy(alpha = 0.78f), 0.35f)
                    } else {
                        base
                    }
                }
                OriginGlassStyle.FROSTED_GLASS -> {
                    if (colors.isLightSky) {
                        lerp(override, Color(0x940F1E36), 0.62f)
                    } else {
                        lerp(override, Color(0x5C16243D), 0.36f)
                    }
                }
                OriginGlassStyle.SIMPLE_BLUR -> {
                    val base = override.copy(alpha = (override.alpha * 0.85f).coerceIn(0.10f, 0.82f))
                    if (colors.isLightSky && override.alpha < 0.6f) {
                        lerp(Color(0x900F1E36), base.copy(alpha = 0.80f), 0.35f)
                    } else {
                        base
                    }
                }
            }
        } ?: spec.surfaceTintColor
    }

    if (backdrop != null && supportsRenderEffect) {
        val shapeProvider = remember(shape) { { shape } }
        val drawSurface: DrawScope.() -> Unit = remember(effectiveTint) {
            { drawRect(effectiveTint) }
        }
        return when (style) {
            OriginGlassStyle.LIQUID_GLASS -> {
                val isFloating = role == OriginGlassSurfaceRole.CIRCLE_BUTTON || role == OriginGlassSurfaceRole.PILL
                val isCornerBased = shape is CornerBasedShape
                // Blur and vibrancy require API 31+ (RenderEffect); AGSL lens and
                // HighlightStyle.Default shader require API 33+ (RuntimeShader).
                val liquidEffects: BackdropEffectScope.() -> Unit = remember(spec, isCornerBased) {
                    {
                        if (spec.vibrancyEnabled) {
                            vibrancy()
                        }
                        blur(radius = spec.blurRadiusDp.dp.toPx())
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                            isCornerBased &&
                            spec.refractionHeightDp > 0f &&
                            spec.refractionAmountDp > 0f
                        ) {
                            lens(
                                refractionHeight = spec.refractionHeightDp.dp.toPx(),
                                refractionAmount = spec.refractionAmountDp.dp.toPx(),
                                depthEffect = true,
                                chromaticAberration = spec.chromaticAberration
                            )
                        }
                    }
                }
                // Read phaseState.value and tiltState.value strictly inside the draw-phase highlight
                // lambda so animated liquid sheen & tilt never trigger recomposition or RenderEffect rebuilds.
                // Cache the Highlight instance when angle is static or unchanged across multi-pass draws.
                val usesDynamicAngle = spec.usesDynamicAngleHighlight &&
                    Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU
                val liquidHighlight: () -> Highlight = if (usesDynamicAngle) {
                    remember(spec, phaseState, tiltState) {
                        var cachedAngle = Float.NaN
                        var cachedHighlight: Highlight? = null
                        {
                            val dynamicAngle = 45f +
                                22f * sin(phaseState.value * 2.0 * PI).toFloat() +
                                tiltState.value
                            val existing = cachedHighlight
                            if (existing != null && abs(dynamicAngle - cachedAngle) < 0.01f) {
                                existing
                            } else {
                                cachedAngle = dynamicAngle
                                Highlight(
                                    width = spec.highlightWidthDp.dp,
                                    alpha = spec.highlightAlpha,
                                    style = HighlightStyle.Default(
                                        color = LiquidHighlightColor,
                                        angle = dynamicAngle,
                                        falloff = 2.4f
                                    )
                                ).also { cachedHighlight = it }
                            }
                        }
                    }
                } else {
                    remember(spec) {
                        val staticHighlight = Highlight(
                            width = spec.highlightWidthDp.dp,
                            alpha = spec.highlightAlpha,
                            style = HighlightStyle.Default(
                                color = LiquidHighlightColor,
                                angle = 45f,
                                falloff = 2.4f
                            )
                        )
                        val provider: () -> Highlight = { staticHighlight }
                        provider
                    }
                }
                val floatingShadow: (() -> Shadow)? = if (isFloating) {
                    FloatingGlassShadowProvider
                } else {
                    null
                }
                val pressedInnerShadow: (() -> InnerShadow)? = if (isPressed) {
                    PressedGlassInnerShadowProvider
                } else {
                    null
                }
                this.drawBackdrop(
                    backdrop = backdrop,
                    shape = shapeProvider,
                    effects = liquidEffects,
                    highlight = liquidHighlight,
                    shadow = floatingShadow,
                    innerShadow = pressedInnerShadow,
                    onDrawSurface = drawSurface
                )
            }

            OriginGlassStyle.FROSTED_GLASS -> {
                val frostedEffects: BackdropEffectScope.() -> Unit = remember(spec) {
                    {
                        colorControls(
                            brightness = spec.frostBrightness,
                            contrast = spec.frostContrast,
                            saturation = spec.frostSaturation
                        )
                        blur(radius = spec.blurRadiusDp.dp.toPx())
                    }
                }
                val frostedHighlight: () -> Highlight = remember(spec) {
                    val cached = Highlight(
                        width = spec.highlightWidthDp.dp,
                        alpha = spec.highlightAlpha,
                        style = HighlightStyle.Plain(
                            color = FrostedHighlightColor
                        )
                    )
                    val provider: () -> Highlight = { cached }
                    provider
                }
                this.drawBackdrop(
                    backdrop = backdrop,
                    shape = shapeProvider,
                    effects = frostedEffects,
                    highlight = frostedHighlight,
                    shadow = null,
                    onDrawSurface = drawSurface
                )
            }

            OriginGlassStyle.SIMPLE_BLUR -> {
                val simpleBlurEffects: BackdropEffectScope.() -> Unit = remember(spec) {
                    {
                        blur(radius = spec.blurRadiusDp.dp.toPx())
                    }
                }
                this.drawPlainBackdrop(
                    backdrop = backdrop,
                    shape = shapeProvider,
                    effects = simpleBlurEffects,
                    onDrawSurface = drawSurface
                )
            }
        }
    }

    // Fallback when rendered outside a LayerBackdrop hierarchy (e.g., separate Dialog Window)
    // or on Android 7-11 (API < 31) where RenderEffect is unsupported.
    val fallbackFill = remember(tintOverride, effectiveTint, colors.isLightSky, shape, spec) {
        tintOverride?.let {
            Modifier.background(if (colors.isLightSky) effectiveTint else it, shape)
        } ?: Modifier.background(spec.fillBrush, shape)
    }
    val fallbackBorder = remember(spec, shape) {
        if (spec.borderWidthDp > 0f) {
            Modifier.border(
                width = spec.borderWidthDp.dp,
                brush = spec.borderBrush,
                shape = shape
            )
        } else {
            Modifier
        }
    }
    return this
        .clip(shape)
        .then(fallbackFill)
        .then(fallbackBorder)
}
