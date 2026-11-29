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
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Basic application-level instrumented tests.
 * Verifies application context, package, and basic configuration.
 */
@RunWith(AndroidJUnit4::class)
class BreezyWeatherApplicationTest {

    private val context: Context = ApplicationProvider.getApplicationContext()

    @Test
    fun applicationContext_notNull() {
        assertNotNull(context)
    }

    @Test
    fun applicationPackage_correct() {
        assertEquals(BuildConfig.APPLICATION_ID, context.packageName)
    }

    @Test
    fun applicationName_matchesBrand() {
        val appInfo = context.applicationInfo
        val label = context.packageManager.getApplicationLabel(appInfo).toString()
        val expected = context.getString(R.string.app_name)
        assertEquals(expected, label)
    }
}
