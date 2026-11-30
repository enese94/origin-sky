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

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.toArgb
import breezyweather.domain.weather.reference.WeatherCode
import io.kotest.matchers.comparables.shouldBeGreaterThan
import io.kotest.matchers.shouldBe
import io.kotest.matchers.shouldNotBe
import org.breezyweather.ui.theme.WeatherViewController
import org.breezyweather.ui.theme.weatherView.materialWeatherView.OriginAtmosphericPalette
import org.junit.jupiter.api.Test

class OriginColorTokensTest {

    @Test
    fun daytimeSkyIsBrighterThanNighttimeSkyForEveryCondition() {
        for (code in WeatherCode.entries) {
            val day = OriginColorTokens.fromWeather(code, isDaylight = true, isDarkMode = false)
            val night = OriginColorTokens.fromWeather(code, isDaylight = false, isDarkMode = false)

            day.skyMid.luminance() shouldBeGreaterThan night.skyMid.luminance()
            day.skyBottom.luminance() shouldBeGreaterThan night.skyBottom.luminance()
        }
    }

    @Test
    fun palettesNeverEmitPurpleOrIndigoVioletAccents() {
        val forbiddenArgb = setOf(
            0xFFA78BFA.toInt(),
            0xFF6366F1.toInt(),
            0xFF5E6AD2.toInt(),
            0xFF4C4BD4.toInt(),
            0xFF7170FF.toInt()
        )
        for (code in WeatherCode.entries) {
            for (daylight in listOf(true, false)) {
                val scheme = OriginColorTokens.fromWeather(code, isDaylight = daylight, isDarkMode = true)
                (scheme.accentPrimary.toArgb() in forbiddenArgb) shouldNotBe true
                (scheme.accentSecondary.toArgb() in forbiddenArgb) shouldNotBe true
            }
        }
    }

    @Test
    fun colorTokensShareSkySpecsFromOriginAtmosphericPalette() {
        for (code in WeatherCode.entries) {
            for (daylight in listOf(true, false)) {
                val kind = WeatherViewController.getWeatherKind(code)
                val spec = OriginAtmosphericPalette.getSpec(kind, daylight)
                val scheme = OriginColorTokens.fromWeather(code, isDaylight = daylight)

                scheme.skyTop shouldBe Color(spec.skyTop)
                scheme.skyMid shouldBe Color(spec.skyMid)
                scheme.skyBottom shouldBe Color(spec.skyBottom)
                scheme.skyHorizonGlow shouldBe Color(spec.horizonGlow)
                scheme.accentPrimary shouldBe Color(spec.accentPrimary)
                scheme.accentSecondary shouldBe Color(spec.accentSecondary)
            }
        }
    }
}
