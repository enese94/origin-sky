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

package org.breezyweather.ui.map

import io.kotest.matchers.shouldBe
import io.kotest.matchers.string.shouldNotContain
import io.kotest.matchers.string.shouldStartWith
import io.mockk.every
import io.mockk.mockk
import io.mockk.slot
import io.mockk.verify
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.runBlocking
import okhttp3.Call
import okhttp3.Callback
import okhttp3.OkHttpClient
import okhttp3.Request
import org.junit.jupiter.api.Test
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit

class RadarTileRepositoryTest {

    @Test
    fun `RadarTileLruTracker evicts least recently used tiles past capacity`() {
        val tracker = RadarTileLruTracker(maxEntries = 3)

        tracker.recordInsert("tile-1") shouldBe emptyList()
        tracker.recordInsert("tile-2") shouldBe emptyList()
        tracker.recordInsert("tile-3") shouldBe emptyList()
        tracker.size shouldBe 3

        // Touch tile-1 so tile-2 becomes least recently used
        tracker.touch("tile-1")

        val evicted = tracker.recordInsert("tile-4")
        evicted shouldBe listOf("tile-2")
        tracker.size shouldBe 3

        tracker.clear()
        tracker.size shouldBe 0
    }

    @Test
    fun `resolveUserAgent uses OriginSky fork identifier`() {
        val ua = RadarTileRepository.resolveUserAgent()
        ua shouldStartWith "OriginSky/"
        ua.lowercase() shouldNotContain "breezy"
    }

    @Test
    fun `fetchTile cancels OkHttp call and propagates CancellationException`(): Unit = runBlocking {
        val client = mockk<OkHttpClient>()
        val call = mockk<Call>(relaxed = true)
        val requestSlot = slot<Request>()
        val callbackSlot = slot<Callback>()
        val enqueueLatch = CountDownLatch(1)

        every { client.newCall(capture(requestSlot)) } returns call
        every { call.enqueue(capture(callbackSlot)) } answers {
            enqueueLatch.countDown()
        }

        val repository = RadarTileRepository(client)
        val deferred = async(Dispatchers.Default) {
            repository.fetchTile("https://tile.openstreetmap.org/6/30/24.png")
        }
        enqueueLatch.await(2, TimeUnit.SECONDS) shouldBe true

        deferred.cancel()
        var caughtCancellation = false
        try {
            deferred.await()
        } catch (_: CancellationException) {
            caughtCancellation = true
        }

        caughtCancellation shouldBe true
        verify(exactly = 1) { call.cancel() }
        requestSlot.captured.header("User-Agent").orEmpty() shouldStartWith "OriginSky/"
    }

    @Test
    fun `fetchRadarFrames cancels OkHttp call and propagates CancellationException`(): Unit = runBlocking {
        val client = mockk<OkHttpClient>()
        val call = mockk<Call>(relaxed = true)
        val enqueueLatch = CountDownLatch(1)

        every { client.newCall(any()) } returns call
        every { call.enqueue(any()) } answers {
            enqueueLatch.countDown()
        }

        val repository = RadarTileRepository(client)
        val deferred = async(Dispatchers.Default) {
            repository.fetchRadarFrames()
        }
        enqueueLatch.await(2, TimeUnit.SECONDS) shouldBe true

        deferred.cancel()
        var caughtCancellation = false
        try {
            deferred.await()
        } catch (_: CancellationException) {
            caughtCancellation = true
        }

        caughtCancellation shouldBe true
        verify(exactly = 1) { call.cancel() }
    }
}
