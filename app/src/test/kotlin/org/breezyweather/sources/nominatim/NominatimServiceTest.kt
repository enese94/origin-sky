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

package org.breezyweather.sources.nominatim

import io.kotest.matchers.collections.shouldBeEmpty
import io.kotest.matchers.collections.shouldContainExactly
import io.kotest.matchers.shouldBe
import io.kotest.matchers.string.shouldNotContain
import io.kotest.matchers.string.shouldStartWith
import io.reactivex.rxjava3.core.Observable
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Test

class NominatimServiceTest {

    @Test
    fun `NominatimRateLimiter enforces minimum 1000ms spacing with injectable clock`() = runTest {
        var virtualTimeMs = 10_000L
        val recordedDelays = mutableListOf<Long>()
        val limiter = NominatimRateLimiter(
            minIntervalMs = 1_000L,
            nowMs = { virtualTimeMs },
            delayFn = { ms ->
                recordedDelays.add(ms)
                virtualTimeMs += ms
            }
        )

        // First call fires immediately
        limiter.acquire()
        recordedDelays.shouldBeEmpty()

        // Second call 300ms later waits 700ms
        virtualTimeMs += 300L
        limiter.acquire()
        recordedDelays.shouldContainExactly(700L)
        virtualTimeMs shouldBe 11_000L

        // Third call after 1200ms fires immediately with no delay
        virtualTimeMs += 1_200L
        limiter.acquire()
        recordedDelays.shouldContainExactly(700L)
    }

    @Test
    fun `NominatimRateLimiter serializes concurrent callers without overlapping`() = runTest {
        var virtualTimeMs = 5_000L
        val completionTimes = mutableListOf<Long>()
        val limiter = NominatimRateLimiter(
            minIntervalMs = 1_000L,
            nowMs = { virtualTimeMs },
            delayFn = { ms -> virtualTimeMs += ms }
        )

        val jobs = (1..3).map {
            async(Dispatchers.Default) {
                limiter.acquire()
                synchronized(completionTimes) {
                    completionTimes.add(virtualTimeMs)
                }
            }
        }
        jobs.awaitAll()

        completionTimes.sorted() shouldContainExactly listOf(5_000L, 6_000L, 7_000L)
    }

    @Test
    fun `isPublicNominatimHost detects official host and skips custom instances`() {
        NominatimService.isPublicNominatimHost("https://nominatim.openstreetmap.org/") shouldBe true
        NominatimService.isPublicNominatimHost("https://NOMINATIM.OPENSTREETMAP.ORG/search") shouldBe true
        NominatimService.isPublicNominatimHost("https://nominatim.internal.lan/") shouldBe false
    }

    @Test
    fun `throttleIfPublicHost applies limiter only on public host`() {
        var virtualTimeMs = 0L
        val delays = mutableListOf<Long>()
        val limiter = NominatimRateLimiter(
            minIntervalMs = 1_000L,
            nowMs = { virtualTimeMs },
            delayFn = { ms ->
                delays.add(ms)
                virtualTimeMs += ms
            }
        )

        // Two calls to public host -> second call delayed by 1000ms
        NominatimService.throttleIfPublicHost(
            "https://nominatim.openstreetmap.org/",
            limiter
        ) { Observable.just("r1") }.blockingSingle() shouldBe "r1"

        NominatimService.throttleIfPublicHost(
            "https://nominatim.openstreetmap.org/",
            limiter
        ) { Observable.just("r2") }.blockingSingle() shouldBe "r2"

        delays.shouldContainExactly(1_000L)

        // Custom host -> no additional delay
        NominatimService.throttleIfPublicHost(
            "https://custom-nominatim.example.org/",
            limiter
        ) { Observable.just("r3") }.blockingSingle() shouldBe "r3"

        delays.shouldContainExactly(1_000L)
    }

    @Test
    fun `resolveUserAgent uses spaceless OriginSky product token`() {
        val ua = NominatimService.resolveUserAgent()
        ua shouldStartWith "OriginSky/"
        val productToken = ua.substringBefore(" ")
        productToken shouldNotContain " "
        productToken shouldStartWith "OriginSky/"
    }
}
