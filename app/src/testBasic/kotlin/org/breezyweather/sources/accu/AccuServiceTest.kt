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

package org.breezyweather.sources.accu

import android.content.Context
import android.content.SharedPreferences
import breezyweather.domain.location.model.Location
import breezyweather.domain.source.SourceFeature
import io.kotest.matchers.collections.shouldContainExactlyInAnyOrder
import io.kotest.matchers.maps.shouldBeEmpty
import io.kotest.matchers.shouldBe
import io.mockk.every
import io.mockk.mockk
import io.mockk.mockkObject
import io.mockk.mockkStatic
import io.mockk.unmockkAll
import kotlinx.serialization.json.Json
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Protocol
import okhttp3.Response
import okhttp3.ResponseBody.Companion.toResponseBody
import org.breezyweather.common.extensions.currentLocale
import org.breezyweather.common.preference.EditTextPreference
import org.breezyweather.common.preference.ListPreference
import org.breezyweather.domain.settings.SettingsManager
import org.breezyweather.sources.accu.preferences.AccuPortalPreference
import org.breezyweather.unit.precipitation.PrecipitationUnit
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Test
import retrofit2.Retrofit
import retrofit2.adapter.rxjava3.RxJava3CallAdapterFactory
import retrofit2.converter.kotlinx.serialization.asConverterFactory
import java.util.Locale
import java.util.TimeZone

class AccuServiceTest {

    @AfterEach
    fun tearDown() {
        unmockkAll()
    }

    private fun createInMemoryPrefs(initial: Map<String, String?> = emptyMap()): SharedPreferences {
        val values = initial.toMutableMap()
        val prefs = mockk<SharedPreferences>()
        val editor = mockk<SharedPreferences.Editor>(relaxed = true)

        every { prefs.getString(any(), any()) } answers {
            val key = firstArg<String>()
            val def = secondArg<String?>()
            values[key] ?: def
        }
        every { prefs.edit() } returns editor
        every { editor.putString(any(), any()) } answers {
            val key = firstArg<String>()
            val value = secondArg<String?>()
            if (value == null) values.remove(key) else values[key] = value
            editor
        }
        return prefs
    }

    private data class CapturedRequest(
        val host: String,
        val authorizationHeader: String?,
        val queryApiKey: String?,
    )

    private fun createService(
        initialPrefs: Map<String, String?>,
        capturedRequests: MutableList<CapturedRequest> = mutableListOf(),
    ): Pair<Context, AccuService> {
        val prefs = createInMemoryPrefs(initialPrefs)
        val context = mockk<Context>(relaxed = true)
        every { context.getSharedPreferences(any(), any()) } returns prefs

        mockkStatic("org.breezyweather.common.extensions.LanguageExtensionsKt")
        every { context.currentLocale } returns Locale.US

        val settingsManager = mockk<SettingsManager>(relaxed = true)
        every { settingsManager.getPrecipitationUnit(any()) } returns PrecipitationUnit.MILLIMETER
        mockkObject(SettingsManager)
        every { SettingsManager.getInstance(any()) } returns settingsManager

        val json = Json {
            ignoreUnknownKeys = true
            explicitNulls = false
            isLenient = true
        }
        val okHttp = OkHttpClient.Builder()
            .addInterceptor { chain ->
                val req = chain.request()
                capturedRequests.add(
                    CapturedRequest(
                        host = req.url.host,
                        authorizationHeader = req.header("Authorization"),
                        queryApiKey = req.url.queryParameter("apikey")
                    )
                )
                val body = when {
                    req.url.encodedPath.contains("/forecasts/v1/daily/") -> """{"DailyForecasts":[]}"""
                    else -> "[]"
                }
                Response.Builder()
                    .request(req)
                    .protocol(Protocol.HTTP_1_1)
                    .code(200)
                    .message("OK")
                    .body(body.toResponseBody("application/json".toMediaType()))
                    .build()
            }
            .build()

        val retrofitBuilder = Retrofit.Builder()
            .client(okHttp)
            .addConverterFactory(json.asConverterFactory("application/json".toMediaType()))
            .addCallAdapterFactory(RxJava3CallAdapterFactory.create())

        return context to AccuService(context, retrofitBuilder)
    }

    @Test
    fun zpkaKeyForcesDeveloperPortalAndAlignsSupportedFeatures() {
        val (context, service) = createService(
            mapOf(
                "apikey" to "zpka_test_developer_key_12345",
                "portal" to "enterprise"
            )
        )

        val lisbon = Location(
            latitude = 38.71667,
            longitude = -9.13333,
            timeZone = TimeZone.getTimeZone("Europe/Lisbon"),
            countryCode = "PT"
        )

        val portalPref = service.getPreferences(context).first() as ListPreference
        portalPref.selectedKey shouldBe AccuPortalPreference.DEVELOPER.id
        service.supportedFeatures.keys shouldContainExactlyInAnyOrder listOf(
            SourceFeature.FORECAST,
            SourceFeature.CURRENT,
            SourceFeature.POLLEN,
            SourceFeature.ALERT,
            SourceFeature.REVERSE_GEOCODING
        )

        service.isFeatureSupportedForLocation(lisbon, SourceFeature.FORECAST) shouldBe true
        service.isFeatureSupportedForLocation(lisbon, SourceFeature.CURRENT) shouldBe true
        service.isFeatureSupportedForLocation(lisbon, SourceFeature.POLLEN) shouldBe true
        service.isFeatureSupportedForLocation(lisbon, SourceFeature.ALERT) shouldBe true
        service.isFeatureSupportedForLocation(lisbon, SourceFeature.REVERSE_GEOCODING) shouldBe true
        service.isFeatureSupportedForLocation(lisbon, SourceFeature.AIR_QUALITY) shouldBe false
        service.isFeatureSupportedForLocation(lisbon, SourceFeature.MINUTELY) shouldBe false
        service.isFeatureSupportedForLocation(lisbon, SourceFeature.NORMALS) shouldBe false
    }

    @Test
    fun enterpriseKeyExposesEnterpriseFeatures() {
        val (context, service) = createService(
            mapOf(
                "apikey" to "classic_enterprise_key_12345",
                "portal" to "enterprise"
            )
        )

        val lisbon = Location(
            latitude = 38.71667,
            longitude = -9.13333,
            timeZone = TimeZone.getTimeZone("Europe/Lisbon"),
            countryCode = "PT"
        )

        val portalPref = service.getPreferences(context).first() as ListPreference
        portalPref.selectedKey shouldBe AccuPortalPreference.ENTERPRISE.id
        service.supportedFeatures.keys shouldContainExactlyInAnyOrder SourceFeature.entries
        service.isFeatureSupportedForLocation(lisbon, SourceFeature.AIR_QUALITY) shouldBe true
        service.isFeatureSupportedForLocation(lisbon, SourceFeature.MINUTELY) shouldBe true
        service.isFeatureSupportedForLocation(lisbon, SourceFeature.NORMALS) shouldBe true
    }

    @Test
    fun requestWeatherWithZpkaKeyIgnoresUnsupportedEnterpriseFeaturesWithoutError() {
        val capturedRequests = mutableListOf<CapturedRequest>()
        val (context, service) = createService(
            initialPrefs = mapOf("apikey" to "  zpka_test_developer_key_12345 \n"),
            capturedRequests = capturedRequests
        )

        val lisbonWithAccuKey = Location(
            latitude = 38.71667,
            longitude = -9.13333,
            timeZone = TimeZone.getTimeZone("Europe/Lisbon"),
            countryCode = "PT",
            parameters = mapOf("accu" to mapOf("locationKey" to "274087"))
        )

        val wrapper = service.requestWeather(
            context = context,
            location = lisbonWithAccuKey,
            requestedFeatures = listOf(
                SourceFeature.FORECAST,
                SourceFeature.CURRENT,
                SourceFeature.AIR_QUALITY,
                SourceFeature.MINUTELY,
                SourceFeature.ALERT,
                SourceFeature.NORMALS
            )
        ).blockingFirst()

        wrapper.failedFeatures.orEmpty().shouldBeEmpty()
        wrapper.airQuality shouldBe null
        wrapper.minutelyForecast shouldBe null
        wrapper.normals shouldBe null
        capturedRequests.map { it.host }.distinct() shouldBe listOf("dataservice.accuweather.com")
        capturedRequests.all { it.authorizationHeader == "Bearer zpka_test_developer_key_12345" } shouldBe true
        capturedRequests.all { it.queryApiKey == null } shouldBe true
    }

    @Test
    fun apiKeySetterTrimsWhitespaceAndAutoSelectsDeveloperPortalForZpka() {
        val capturedRequests = mutableListOf<CapturedRequest>()
        val (context, service) = createService(
            initialPrefs = mapOf(
                "apikey" to "classic_enterprise_key",
                "portal" to "enterprise"
            ),
            capturedRequests = capturedRequests
        )

        val apiKeyPref = service.getPreferences(context)[1] as EditTextPreference
        apiKeyPref.onValueChanged(" \t zpka_trimmed_dev_key_999 \n ")

        val updatedPortalPref = service.getPreferences(context).first() as ListPreference
        val updatedApiKeyPref = service.getPreferences(context)[1] as EditTextPreference
        updatedPortalPref.selectedKey shouldBe AccuPortalPreference.DEVELOPER.id
        updatedApiKeyPref.content shouldBe "zpka_trimmed_dev_key_999"

        service.requestLocationSearch(context, "Lisbon").blockingFirst()
        capturedRequests.single().host shouldBe "dataservice.accuweather.com"
        capturedRequests.single().authorizationHeader shouldBe "Bearer zpka_trimmed_dev_key_999"
        capturedRequests.single().queryApiKey shouldBe null
    }

    @Test
    fun enterprisePortalSendsApiKeyAsQueryParameterWithoutBearerHeader() {
        val capturedRequests = mutableListOf<CapturedRequest>()
        val (context, service) = createService(
            initialPrefs = mapOf(
                "apikey" to "  classic_enterprise_key_123  ",
                "portal" to "enterprise"
            ),
            capturedRequests = capturedRequests
        )

        service.requestLocationSearch(context, "Lisbon").blockingFirst()
        capturedRequests.single().host shouldBe "api.accuweather.com"
        capturedRequests.single().authorizationHeader shouldBe null
        capturedRequests.single().queryApiKey shouldBe "classic_enterprise_key_123"
    }
}
