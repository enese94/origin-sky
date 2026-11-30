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

package org.breezyweather.common.extensions

import androidx.work.WorkInfo
import androidx.work.WorkManager
import com.google.common.util.concurrent.ListenableFuture
import io.kotest.matchers.shouldBe
import io.kotest.matchers.shouldNotBe
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.DelicateCoroutinesApi
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.newSingleThreadContext
import kotlinx.coroutines.runBlocking
import org.junit.jupiter.api.Test

class WorkManagerExtensionsTest {

    @OptIn(DelicateCoroutinesApi::class, ExperimentalCoroutinesApi::class)
    @Test
    fun `isRunning executes ListenableFuture get off the caller thread`() {
        val fakeMainDispatcher = newSingleThreadContext("FakeMainThread")
        try {
            val runningInfo = mockk<WorkInfo> {
                every { state } returns WorkInfo.State.RUNNING
            }
            var executionThreadName: String? = null
            val future = mockk<ListenableFuture<List<WorkInfo>>> {
                every { get() } answers {
                    executionThreadName = Thread.currentThread().name
                    listOf(runningInfo)
                }
            }
            val workManager = mockk<WorkManager> {
                every { getWorkInfosByTag("WeatherUpdate") } returns future
            }

            val result = runBlocking(fakeMainDispatcher) {
                workManager.isRunning("WeatherUpdate")
            }

            result shouldBe true
            executionThreadName shouldNotBe null
            executionThreadName!!.startsWith("FakeMainThread") shouldBe false
        } finally {
            fakeMainDispatcher.close()
        }
    }

    @Test
    fun `isRunning returns false when no work is in RUNNING state`() = runBlocking {
        val enqueuedInfo = mockk<WorkInfo> {
            every { state } returns WorkInfo.State.ENQUEUED
        }
        val future = mockk<ListenableFuture<List<WorkInfo>>> {
            every { get() } returns listOf(enqueuedInfo)
        }
        val workManager = mockk<WorkManager> {
            every { getWorkInfosByTag("WeatherUpdate") } returns future
        }

        workManager.isRunning("WeatherUpdate") shouldBe false
    }
}
