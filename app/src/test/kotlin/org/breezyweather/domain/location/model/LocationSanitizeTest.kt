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

package org.breezyweather.domain.location.model

import breezyweather.domain.location.model.Location
import breezyweather.domain.source.SourceFeature
import io.kotest.matchers.shouldBe
import io.kotest.matchers.types.shouldBeSameInstanceAs
import io.mockk.every
import io.mockk.mockk
import org.breezyweather.common.source.WeatherSource
import org.breezyweather.sources.SourceManager
import org.junit.jupiter.api.Test
import java.util.TimeZone

class LocationSanitizeTest {

    @Test
    fun sanitizeUnsupportedSecondarySourcesReplacesOrClearsAccuDeveloperUnsupportedFeatures() {
        val accuSource = mockk<WeatherSource>()
        every { accuSource.id } returns "accu"
        every { accuSource.supportedFeatures } returns mapOf(
            SourceFeature.FORECAST to "AccuWeather",
            SourceFeature.CURRENT to "AccuWeather",
            SourceFeature.POLLEN to "AccuWeather",
            SourceFeature.ALERT to "AccuWeather"
        )
        every { accuSource.isFeatureSupportedForLocation(any(), any()) } answers {
            val feature = secondArg<SourceFeature>()
            feature in accuSource.supportedFeatures
        }

        val openMeteoSource = mockk<WeatherSource>()
        every { openMeteoSource.id } returns "openmeteo"
        every { openMeteoSource.supportedFeatures } returns mapOf(
            SourceFeature.FORECAST to "Open-Meteo",
            SourceFeature.CURRENT to "Open-Meteo",
            SourceFeature.AIR_QUALITY to "Open-Meteo",
            SourceFeature.POLLEN to "Open-Meteo",
            SourceFeature.MINUTELY to "Open-Meteo"
        )
        every { openMeteoSource.isFeatureSupportedForLocation(any(), any()) } returns true

        val sourceManager = mockk<SourceManager>()
        every { sourceManager.getWeatherSource("accu") } returns accuSource
        every { sourceManager.getWeatherSource("openmeteo") } returns openMeteoSource
        every {
            sourceManager.getBestSourceForFeatureOrDefault(any(), SourceFeature.AIR_QUALITY)
        } returns openMeteoSource
        every {
            sourceManager.getBestSourceForFeatureOrDefault(any(), SourceFeature.MINUTELY)
        } returns openMeteoSource
        every {
            sourceManager.getBestSourceForFeatureOrDefault(any(), SourceFeature.NORMALS)
        } returns null

        val lisbonWithLegacyAccu = Location(
            latitude = 38.71667,
            longitude = -9.13333,
            timeZone = TimeZone.getTimeZone("Europe/Lisbon"),
            countryCode = "PT",
            forecastSource = "accu",
            currentSource = "accu",
            airQualitySource = "accu",
            pollenSource = "accu",
            minutelySource = "accu",
            alertSource = "accu",
            normalsSource = "accu"
        )

        val sanitized = lisbonWithLegacyAccu.sanitizeUnsupportedSecondarySources(sourceManager)

        sanitized.forecastSource shouldBe "accu"
        sanitized.currentSource shouldBe "accu"
        sanitized.pollenSource shouldBe "accu"
        sanitized.alertSource shouldBe "accu"
        sanitized.airQualitySource shouldBe "openmeteo"
        sanitized.minutelySource shouldBe "openmeteo"
        sanitized.normalsSource shouldBe null
    }

    @Test
    fun sanitizeUnsupportedSecondarySourcesReturnsSameInstanceWhenAllSupported() {
        val openMeteoSource = mockk<WeatherSource>()
        every { openMeteoSource.id } returns "openmeteo"
        every { openMeteoSource.supportedFeatures } returns mapOf(
            SourceFeature.FORECAST to "Open-Meteo",
            SourceFeature.AIR_QUALITY to "Open-Meteo",
            SourceFeature.MINUTELY to "Open-Meteo"
        )
        every { openMeteoSource.isFeatureSupportedForLocation(any(), any()) } returns true

        val sourceManager = mockk<SourceManager>()
        every { sourceManager.getWeatherSource("openmeteo") } returns openMeteoSource

        val location = Location(
            latitude = 38.71667,
            longitude = -9.13333,
            timeZone = TimeZone.getTimeZone("Europe/Lisbon"),
            countryCode = "PT",
            forecastSource = "openmeteo",
            airQualitySource = "openmeteo",
            minutelySource = "openmeteo"
        )

        location.sanitizeUnsupportedSecondarySources(sourceManager) shouldBeSameInstanceAs location
    }
}
