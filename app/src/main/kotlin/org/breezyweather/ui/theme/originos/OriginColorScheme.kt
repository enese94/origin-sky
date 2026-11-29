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
import org.breezyweather.ui.theme.weatherView.WeatherView
import org.breezyweather.ui.theme.weatherView.WeatherViewController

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
    val glassBorderBrush: Brush
        get() = Brush.verticalGradient(
            colors = listOf(glassBorderSpecular, glassBorderSpecularBottom)
        )

    val skyBackdropBrush: Brush
        get() = Brush.verticalGradient(
            colors = listOf(skyTop, skyMid, skyBottom)
        )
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
    ): OriginColorScheme {
        val (skyTop, skyMid, skyBottom, horizonGlow, accentPrimary, accentSecondary, daytimeSurface) =
            when (weatherCode) {
                WeatherCode.CLEAR, null -> if (isDaylight) {
                    AtmosphereSeed(
                        skyTop = Color(0xFF1263D4),
                        skyMid = Color(0xFF3895F2),
                        skyBottom = Color(0xFF84C8FF),
                        horizonGlow = Color(0x59FFF4CC),
                        accentPrimary = Color(0xFF7DD3FC),
                        accentSecondary = Color(0xFFFDE68A),
                        daytimeGlass = Color(0x380E2F5E)
                    )
                } else {
                    AtmosphereSeed(
                        skyTop = Color(0xFF060B1D),
                        skyMid = Color(0xFF0F1C3D),
                        skyBottom = Color(0xFF1E3361),
                        horizonGlow = Color(0x3660A5FA),
                        accentPrimary = Color(0xFF60A5FA),
                        accentSecondary = Color(0xFFBAE6FD),
                        daytimeGlass = Color(0x470C1528)
                    )
                }

                WeatherCode.PARTLY_CLOUDY -> if (isDaylight) {
                    AtmosphereSeed(
                        skyTop = Color(0xFF1F6BC2),
                        skyMid = Color(0xFF4D96DE),
                        skyBottom = Color(0xFF96C8F2),
                        horizonGlow = Color(0x52F8FAFC),
                        accentPrimary = Color(0xFF7DD3FC),
                        accentSecondary = Color(0xFFFDE68A),
                        daytimeGlass = Color(0x3D123154)
                    )
                } else {
                    AtmosphereSeed(
                        skyTop = Color(0xFF091124),
                        skyMid = Color(0xFF152342),
                        skyBottom = Color(0xFF263B63),
                        horizonGlow = Color(0x3093C5FD),
                        accentPrimary = Color(0xFF7DD3FC),
                        accentSecondary = Color(0xFFCBD5E1),
                        daytimeGlass = Color(0x470D172B)
                    )
                }

                WeatherCode.CLOUDY, WeatherCode.WIND -> if (isDaylight) {
                    AtmosphereSeed(
                        skyTop = Color(0xFF4C6B8A),
                        skyMid = Color(0xFF6D8CA9),
                        skyBottom = Color(0xFF9CB5CE),
                        horizonGlow = Color(0x4AE2E8F0),
                        accentPrimary = Color(0xFF93C5FD),
                        accentSecondary = Color(0xFFE2E8F0),
                        daytimeGlass = Color(0x421A2D42)
                    )
                } else {
                    AtmosphereSeed(
                        skyTop = Color(0xFF0B1220),
                        skyMid = Color(0xFF162236),
                        skyBottom = Color(0xFF273852),
                        horizonGlow = Color(0x2964748B),
                        accentPrimary = Color(0xFF93C5FD),
                        accentSecondary = Color(0xFF94A3B8),
                        daytimeGlass = Color(0x4A0E1726)
                    )
                }

                WeatherCode.RAIN, WeatherCode.SLEET, WeatherCode.HAIL -> if (isDaylight) {
                    AtmosphereSeed(
                        skyTop = Color(0xFF325273),
                        skyMid = Color(0xFF4E7194),
                        skyBottom = Color(0xFF789AB8),
                        horizonGlow = Color(0x42BAE6FD),
                        accentPrimary = Color(0xFF38BDF8),
                        accentSecondary = Color(0xFFBAE6FD),
                        daytimeGlass = Color(0x4213253B)
                    )
                } else {
                    AtmosphereSeed(
                        skyTop = Color(0xFF080F1D),
                        skyMid = Color(0xFF111E33),
                        skyBottom = Color(0xFF1F334F),
                        horizonGlow = Color(0x3338BDF8),
                        accentPrimary = Color(0xFF38BDF8),
                        accentSecondary = Color(0xFF7DD3FC),
                        daytimeGlass = Color(0x4D0A1424)
                    )
                }

                WeatherCode.THUNDER, WeatherCode.THUNDERSTORM -> if (isDaylight) {
                    AtmosphereSeed(
                        skyTop = Color(0xFF243B55),
                        skyMid = Color(0xFF3D5775),
                        skyBottom = Color(0xFF627D9C),
                        horizonGlow = Color(0x3D38BDF8),
                        accentPrimary = Color(0xFF38BDF8),
                        accentSecondary = Color(0xFFFDE047),
                        daytimeGlass = Color(0x47142338)
                    )
                } else {
                    AtmosphereSeed(
                        skyTop = Color(0xFF070D1C),
                        skyMid = Color(0xFF111D36),
                        skyBottom = Color(0xFF203252),
                        horizonGlow = Color(0x3838BDF8),
                        accentPrimary = Color(0xFF38BDF8),
                        accentSecondary = Color(0xFFFDE047),
                        daytimeGlass = Color(0x4D0B1426)
                    )
                }

                WeatherCode.SNOW -> if (isDaylight) {
                    AtmosphereSeed(
                        skyTop = Color(0xFF4B75A1),
                        skyMid = Color(0xFF739BC4),
                        skyBottom = Color(0xFFAAC8E4),
                        horizonGlow = Color(0x5CE0F2FE),
                        accentPrimary = Color(0xFFBAE6FD),
                        accentSecondary = Color(0xFFF8FAFC),
                        daytimeGlass = Color(0x4218314D)
                    )
                } else {
                    AtmosphereSeed(
                        skyTop = Color(0xFF0B1528),
                        skyMid = Color(0xFF172847),
                        skyBottom = Color(0xFF2A4269),
                        horizonGlow = Color(0x3693C5FD),
                        accentPrimary = Color(0xFF93C5FD),
                        accentSecondary = Color(0xFFE0F2FE),
                        daytimeGlass = Color(0x4A0E1A30)
                    )
                }

                WeatherCode.FOG, WeatherCode.HAZE -> if (isDaylight) {
                    AtmosphereSeed(
                        skyTop = Color(0xFF5A7085),
                        skyMid = Color(0xFF7C93A8),
                        skyBottom = Color(0xFFACC0CF),
                        horizonGlow = Color(0x52F1F5F9),
                        accentPrimary = Color(0xFFCBD5E1),
                        accentSecondary = Color(0xFFF1F5F9),
                        daytimeGlass = Color(0x451D2E40)
                    )
                } else {
                    AtmosphereSeed(
                        skyTop = Color(0xFF0D1522),
                        skyMid = Color(0xFF1A2536),
                        skyBottom = Color(0xFF2B3B50),
                        horizonGlow = Color(0x2E64748B),
                        accentPrimary = Color(0xFF94A3B8),
                        accentSecondary = Color(0xFFCBD5E1),
                        daytimeGlass = Color(0x4A101926)
                    )
                }
            }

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

    fun fromWeatherKind(
        @WeatherView.WeatherKindRule weatherKind: Int,
        isDaylight: Boolean,
        isDarkMode: Boolean = false,
    ): OriginColorScheme = fromWeather(
        weatherCode = WeatherViewController.getWeatherCode(weatherKind),
        isDaylight = isDaylight,
        isDarkMode = isDarkMode
    )

    private data class AtmosphereSeed(
        val skyTop: Color,
        val skyMid: Color,
        val skyBottom: Color,
        val horizonGlow: Color,
        val accentPrimary: Color,
        val accentSecondary: Color,
        val daytimeGlass: Color,
    )
}
