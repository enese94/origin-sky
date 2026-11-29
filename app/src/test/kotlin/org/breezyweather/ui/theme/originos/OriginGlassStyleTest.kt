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

import androidx.compose.ui.graphics.luminance
import breezyweather.domain.weather.reference.WeatherCode
import io.kotest.matchers.floats.shouldBeGreaterThan
import io.kotest.matchers.floats.shouldBeGreaterThanOrEqual
import io.kotest.matchers.floats.shouldBeLessThan
import io.kotest.matchers.floats.shouldBeLessThanOrEqual
import io.kotest.matchers.shouldBe
import io.kotest.matchers.shouldNotBe
import org.breezyweather.common.options.appearance.OriginGlassStyle
import org.junit.jupiter.api.Test

class OriginGlassStyleTest {

    @Test
    fun `parses persisted glass style ids and defaults to liquid glass`() {
        OriginGlassStyle.getInstance("liquid_glass") shouldBe OriginGlassStyle.LIQUID_GLASS
        OriginGlassStyle.getInstance("frosted_glass") shouldBe OriginGlassStyle.FROSTED_GLASS
        OriginGlassStyle.getInstance("simple_blur") shouldBe OriginGlassStyle.SIMPLE_BLUR
        OriginGlassStyle.getInstance("unknown_value") shouldBe OriginGlassStyle.LIQUID_GLASS
        OriginGlassStyle.getInstance(null) shouldBe OriginGlassStyle.LIQUID_GLASS
    }

    @Test
    fun `card glass specs configure distinct real GPU shader effects for all three modes`() {
        val scheme = OriginColorTokens.fromWeather(WeatherCode.PARTLY_CLOUDY, isDaylight = false, isDarkMode = true)

        val liquid = OriginGlassSpecs.resolve(OriginGlassStyle.LIQUID_GLASS, scheme, OriginGlassSurfaceRole.CARD)
        val frosted = OriginGlassSpecs.resolve(OriginGlassStyle.FROSTED_GLASS, scheme, OriginGlassSurfaceRole.CARD)
        val simple = OriginGlassSpecs.resolve(OriginGlassStyle.SIMPLE_BLUR, scheme, OriginGlassSurfaceRole.CARD)

        // Dynamic Liquid Glass: real AGSL lens refraction + chromatic dispersion + vibrancy + dynamic angle highlight
        liquid.refractionHeightDp shouldBeGreaterThan 0f
        liquid.refractionAmountDp shouldBeGreaterThan 0f
        liquid.chromaticAberration shouldBe true
        liquid.vibrancyEnabled shouldBe true
        liquid.usesDynamicAngleHighlight shouldBe true
        liquid.hasFrostedVeil shouldBe false
        liquid.highlightWidthDp shouldBeGreaterThan 0f

        // Frosted Glass: heaviest Gaussian backdrop blur + zero lens refraction + frosted matte rim
        frosted.refractionHeightDp shouldBe 0f
        frosted.refractionAmountDp shouldBe 0f
        frosted.chromaticAberration shouldBe false
        frosted.hasFrostedVeil shouldBe true
        frosted.usesDynamicAngleHighlight shouldBe false
        frosted.blurRadiusDp shouldBeGreaterThan liquid.blurRadiusDp
        frosted.blurRadiusDp shouldBeGreaterThan simple.blurRadiusDp
        frosted.highlightWidthDp shouldBeGreaterThan 0f

        // Simple Blur: clean GPU backdrop blur only — zero refraction, zero highlight, zero border
        simple.refractionHeightDp shouldBe 0f
        simple.refractionAmountDp shouldBe 0f
        simple.chromaticAberration shouldBe false
        simple.hasFrostedVeil shouldBe false
        simple.highlightWidthDp shouldBe 0f
        simple.borderWidthDp shouldBe 0f
        simple.blurRadiusDp shouldBeGreaterThan 0f
        simple.topFillColor shouldBe simple.bottomFillColor
        liquid.borderTopColor shouldNotBe liquid.borderBottomColor
    }

    @Test
    fun `overlay pills and buttons preserve refraction in liquid mode and clean blur in simple mode`() {
        val scheme = OriginColorTokens.fromWeather(WeatherCode.CLEAR, isDaylight = true, isDarkMode = false)

        for (role in listOf(
            OriginGlassSurfaceRole.PILL,
            OriginGlassSurfaceRole.CIRCLE_BUTTON,
            OriginGlassSurfaceRole.DIALOG,
            OriginGlassSurfaceRole.MENU
        )) {
            val liquid = OriginGlassSpecs.resolve(OriginGlassStyle.LIQUID_GLASS, scheme, role)
            val frosted = OriginGlassSpecs.resolve(OriginGlassStyle.FROSTED_GLASS, scheme, role)
            val simple = OriginGlassSpecs.resolve(OriginGlassStyle.SIMPLE_BLUR, scheme, role)

            liquid.refractionHeightDp shouldBeGreaterThan 0f
            liquid.chromaticAberration shouldBe true
            liquid.highlightWidthDp shouldBeGreaterThan 0f

            frosted.refractionHeightDp shouldBe 0f
            frosted.hasFrostedVeil shouldBe true
            frosted.blurRadiusDp shouldBeGreaterThan liquid.blurRadiusDp

            simple.refractionHeightDp shouldBe 0f
            simple.hasFrostedVeil shouldBe false
            simple.highlightWidthDp shouldBe 0f
            simple.borderWidthDp shouldBe 0f
        }
    }

    @Test
    fun `bright daytime skies compute isLightSky and apply dark adaptive scrims with accessible muted text`() {
        val brightDayCodes = listOf(
            WeatherCode.CLEAR,
            WeatherCode.PARTLY_CLOUDY,
            WeatherCode.CLOUDY,
            WeatherCode.SNOW,
            WeatherCode.FOG
        )
        for (code in brightDayCodes) {
            val dayScheme = OriginColorTokens.fromWeather(code, isDaylight = true, isDarkMode = false)
            dayScheme.isLightSky shouldBe true
            dayScheme.onGlassMuted.alpha shouldBeGreaterThanOrEqual 0.82f

            val nightScheme = OriginColorTokens.fromWeather(code, isDaylight = false, isDarkMode = true)
            nightScheme.isLightSky shouldBe false
            nightScheme.onGlassMuted.alpha shouldBeGreaterThanOrEqual 0.82f

            for (role in listOf(
                OriginGlassSurfaceRole.CARD,
                OriginGlassSurfaceRole.ELEVATED_CARD,
                OriginGlassSurfaceRole.PILL,
                OriginGlassSurfaceRole.CIRCLE_BUTTON
            )) {
                for (style in OriginGlassStyle.entries) {
                    val spec = OriginGlassSpecs.resolve(style, dayScheme, role)
                    spec.surfaceTintColor.alpha shouldBeGreaterThanOrEqual 0.48f
                    spec.surfaceTintColor.luminance() shouldBeLessThan 0.05f
                    if (style == OriginGlassStyle.FROSTED_GLASS) {
                        spec.frostBrightness shouldBeLessThanOrEqual 0f
                        spec.frostContrast shouldBeGreaterThanOrEqual 1f
                    }
                }
            }
        }
    }
}
