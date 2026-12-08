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

package org.breezyweather.wallpaper

import io.kotest.matchers.shouldBe
import org.breezyweather.ui.theme.weatherView.WeatherView
import org.breezyweather.ui.theme.weatherView.materialWeatherView.MaterialWeatherView.WeatherAnimationImplementor
import org.junit.jupiter.api.Test

class LiveWallpaperPolicyTest {

    @Test
    fun `wallpaper frame rates are capped at 60 and 30 Hz`() {
        WeatherAnimationImplementor.FRAME_RATE_HIGH shouldBe 60
        WeatherAnimationImplementor.FRAME_RATE_LOW shouldBe 30
    }

    @Test
    fun `shouldUpdateOriginSkyPaints refreshes on day-night or weather transition even when backgroundId matches`() {
        val cloudyDay = LiveWallpaperRenderer.Scene(
            weatherKind = WeatherView.WEATHER_KIND_CLOUDY,
            daytime = true,
            darkMode = false,
            animate = true,
            gravitySensorEnabled = true,
            maxFrameRate = WeatherAnimationImplementor.FRAME_RATE_HIGH
        )
        val cloudyNight = cloudyDay.copy(daytime = false)
        val rainyNight = cloudyNight.copy(weatherKind = WeatherView.WEATHER_KIND_RAINY)
        val cloudyDayLowRate = cloudyDay.copy(
            animate = false,
            gravitySensorEnabled = false,
            maxFrameRate = WeatherAnimationImplementor.FRAME_RATE_LOW
        )

        LiveWallpaperRenderer.shouldUpdateOriginSkyPaints(null, cloudyDay) shouldBe true
        // backgroundId is identical for CLOUDY day and CLOUDY night, yet sky gradient must update
        cloudyDay.backgroundId shouldBe cloudyNight.backgroundId
        LiveWallpaperRenderer.shouldUpdateOriginSkyPaints(cloudyDay, cloudyNight) shouldBe true
        LiveWallpaperRenderer.shouldUpdateOriginSkyPaints(cloudyNight, rainyNight) shouldBe true
        LiveWallpaperRenderer.shouldUpdateOriginSkyPaints(cloudyDay, cloudyDayLowRate) shouldBe false
    }

    @Test
    fun `fast rotation threshold ignores tiny resting-hand micro-jitter`() {
        // Resting hand micro-jitter (~1-3 deg/s = 0.001-0.003 deg/ms) must not boost 30fps scenes to 60fps
        (LiveWallpaperRenderer.FAST_ROTATION_SPEED > 0.003) shouldBe true
        // Intentional phone tilt (>= 10 deg/s = 0.01 deg/ms) should still boost to 60fps
        (LiveWallpaperRenderer.FAST_ROTATION_SPEED < 0.01) shouldBe true
    }
}
