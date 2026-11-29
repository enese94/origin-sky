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

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.breezyweather.common.options.appearance.OriginGlassStyle
import org.breezyweather.ui.theme.originos.components.OriginGlassCard
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Instrumented test for OriginOS glass components (Liquid Glass, Frosted Glass, Simple Blur).
 * Verifies Compose rendering on device/emulator.
 */
@RunWith(AndroidJUnit4::class)
class OriginGlassInstrumentedTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun originGlassSurface_rendersWithoutCrash() {
        composeRule.setContent {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(16.dp)
                    .originGlassSurface(
                        shape = RoundedCornerShape(16.dp),
                        role = OriginGlassSurfaceRole.CARD
                    )
            ) {
                Text(text = "Test", modifier = Modifier.padding(16.dp))
            }
        }
        composeRule.onNode(hasText("Test")).assertExists()
    }

    @Test
    fun originGlassCard_rendersWithoutCrash() {
        composeRule.setContent {
            OriginGlassCard(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(16.dp),
                shape = RoundedCornerShape(16.dp),
                elevated = false
            ) {
                Text(text = "Test Card", modifier = Modifier.padding(16.dp))
            }
        }
        composeRule.onNode(hasText("Test Card")).assertExists()
    }

    @Test
    fun originGlassSurface_liquidGlass_renders() {
        verifyGlassStyleRenders(OriginGlassStyle.LIQUID_GLASS)
    }

    @Test
    fun originGlassSurface_frostedGlass_renders() {
        verifyGlassStyleRenders(OriginGlassStyle.FROSTED_GLASS)
    }

    @Test
    fun originGlassSurface_simpleBlur_renders() {
        verifyGlassStyleRenders(OriginGlassStyle.SIMPLE_BLUR)
    }

    private fun verifyGlassStyleRenders(style: OriginGlassStyle) {
        composeRule.setContent {
            CompositionLocalProvider(LocalOriginGlassStyle provides style) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(16.dp)
                        .originGlassSurface(
                            shape = RoundedCornerShape(16.dp),
                            role = OriginGlassSurfaceRole.CARD
                        )
                ) {
                    Text(text = style.name, modifier = Modifier.padding(16.dp))
                }
            }
        }
        composeRule.onNode(hasText(style.name)).assertExists()
    }
}
