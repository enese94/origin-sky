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

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import breezyweather.domain.weather.reference.WeatherCode
import org.breezyweather.ui.theme.WeatherViewController
import org.breezyweather.ui.theme.weatherView.WeatherView
import org.breezyweather.ui.theme.weatherView.materialWeatherView.OriginAtmosphericPalette

/**
 * Dynamic atmospheric color scheme for the OriginOS 7 Space System.
 * All translucent glass surfaces and foreground tokens are calibrated to maintain
 * WCAG AA readability over live animated weather backdrops without pure black.
 */
@Immutable
data class OriginColorScheme(
    val skyTop: Color,
    val skyMid: Color,
    val skyBottom: Color,
    val skyHorizonGlow: Color,
    val accentPrimary: Color,
    val accentSecondary: Color,
    val glassSurfacePrimary: Color,
    val glassSurfaceElevated: Color,
    val glassBorderSpecular: Color,
    val glassBorderSpecularBottom: Color,
    val onGlassPrimary: Color,
    val onGlassSecondary: Color,
    val onGlassMuted: Color,
    val glassDivider: Color,
    val isLightSky: Boolean,
) {
    val glassBorderBrush: Brush by lazy(LazyThreadSafetyMode.NONE) {
        Brush.verticalGradient(
            colors = listOf(glassBorderSpecular, glassBorderSpecularBottom)
        )
    }

    val skyBackdropBrush: Brush by lazy(LazyThreadSafetyMode.NONE) {
        Brush.verticalGradient(
            colors = listOf(skyTop, skyMid, skyBottom)
        )
    }
}

object OriginColorTokens {

    private val ON_GLASS_PRIMARY = Color(0xFFF8FAFC) // Slate 50
    private val ON_GLASS_SECONDARY = Color(0xE8F1F5F9) // Slate 100 @ ~91%
    private val ON_GLASS_MUTED = Color(0xD6F1F5F9) // Slate 100 @ ~84% (>= 82% WCAG AA)
    private val LIGHT_SKY_SCRIM = Color(0xFF0F1E36) // Dark slate scrim for bright daytime skies
    private val GLASS_DIVIDER = Color(0x24FFFFFF)
    private val BORDER_TOP_DEFAULT = Color(0x52FFFFFF) // 32% white
    private val BORDER_BOTTOM_DEFAULT = Color(0x0FFFFFFF) // 6% white

    fun fromWeather(
        weatherCode: WeatherCode?,
        isDaylight: Boolean,
        isDarkMode: Boolean = false,
    ): OriginColorScheme = fromWeatherKind(
        weatherKind = WeatherViewController.getWeatherKind(weatherCode),
        isDaylight = isDaylight,
        isDarkMode = isDarkMode
    )

    fun fromWeatherKind(
        @WeatherView.WeatherKindRule weatherKind: Int,
        isDaylight: Boolean,
        isDarkMode: Boolean = false,
    ): OriginColorScheme {
        val spec = OriginAtmosphericPalette.getSpec(weatherKind, isDaylight)
        val skyTop = Color(spec.skyTop)
        val skyMid = Color(spec.skyMid)
        val skyBottom = Color(spec.skyBottom)
        val horizonGlow = Color(spec.horizonGlow)
        val accentPrimary = Color(spec.accentPrimary)
        val accentSecondary = Color(spec.accentSecondary)
        val daytimeSurface = Color(spec.daytimeGlass)

        val skyLuminance = skyTop.luminance() * 0.20f +
            skyMid.luminance() * 0.45f +
            skyBottom.luminance() * 0.35f
        val isLightSky = skyLuminance >= 0.18f || skyBottom.luminance() >= 0.30f

        val primaryGlass = when {
            isLightSky -> lerp(daytimeSurface, LIGHT_SKY_SCRIM, 0.65f).copy(alpha = 0.50f)
            isDarkMode && !isDaylight -> daytimeSurface.copy(alpha = (daytimeSurface.alpha + 0.05f).coerceAtMost(0.55f))
            else -> daytimeSurface
        }
        val elevatedGlass = primaryGlass.copy(alpha = (primaryGlass.alpha + 0.11f).coerceAtMost(0.64f))

        return OriginColorScheme(
            skyTop = skyTop,
            skyMid = skyMid,
            skyBottom = skyBottom,
            skyHorizonGlow = horizonGlow,
            accentPrimary = accentPrimary,
            accentSecondary = accentSecondary,
            glassSurfacePrimary = primaryGlass,
            glassSurfaceElevated = elevatedGlass,
            glassBorderSpecular = BORDER_TOP_DEFAULT,
            glassBorderSpecularBottom = BORDER_BOTTOM_DEFAULT,
            onGlassPrimary = ON_GLASS_PRIMARY,
            onGlassSecondary = ON_GLASS_SECONDARY,
            onGlassMuted = ON_GLASS_MUTED,
            glassDivider = GLASS_DIVIDER,
            isLightSky = isLightSky
        )
    }
}
