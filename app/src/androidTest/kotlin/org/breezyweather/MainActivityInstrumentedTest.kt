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

package org.breezyweather

import android.content.Context
import androidx.compose.ui.test.isRoot
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.breezyweather.ui.main.MainActivity
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Instrumented test for MainActivity using Compose testing.
 * Runs on device/emulator (androidTest).
 */
@RunWith(AndroidJUnit4::class)
class MainActivityInstrumentedTest {

    private val context: Context = ApplicationProvider.getApplicationContext()

    @get:Rule
    val composeRule = createAndroidComposeRule<MainActivity>()

    @Test
    fun mainActivity_launchesSuccessfully() {
        assertNotNull(composeRule.activity)
        assertFalse(composeRule.activity.isFinishing)

        // Home/Management legitimately run continuous ambient animations (liquid glass sheen,
        // sky particles, city card shimmer), so autoAdvance = true pumps frames indefinitely in waitForIdle().
        composeRule.mainClock.autoAdvance = false
        try {
            composeRule.waitUntil(timeoutMillis = 10_000L) {
                composeRule.mainClock.advanceTimeByFrame()
                composeRule.onAllNodes(isRoot())
                    .fetchSemanticsNodes(atLeastOneRootRequired = false)
                    .isNotEmpty()
            }
            assertTrue(
                composeRule.onAllNodes(isRoot())
                    .fetchSemanticsNodes(atLeastOneRootRequired = false)
                    .isNotEmpty()
            )
        } finally {
            composeRule.mainClock.autoAdvance = true
        }
    }

    @Test
    fun mainActivity_hasCorrectPackageName() {
        assertEquals(BuildConfig.APPLICATION_ID, context.packageName)
    }
}
