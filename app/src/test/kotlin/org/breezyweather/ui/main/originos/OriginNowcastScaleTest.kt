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

package org.breezyweather.ui.main.originos

import io.kotest.matchers.shouldBe
import org.breezyweather.unit.precipitation.PrecipitationUnit
import org.junit.jupiter.api.Test

class OriginNowcastScaleTest {

    @Test
    fun `computeNowcastScaleMax adapts cleanly across precipitation units`() {
        computeNowcastScaleMax(0.5, PrecipitationUnit.MILLIMETER) shouldBe 2.0
        computeNowcastScaleMax(5.2, PrecipitationUnit.MILLIMETER) shouldBe 8.0
        computeNowcastScaleMax(18.0, PrecipitationUnit.MILLIMETER) shouldBe 20.0

        computeNowcastScaleMax(0.5, PrecipitationUnit.LITER_PER_SQUARE_METER) shouldBe 2.0
        computeNowcastScaleMax(5.2, PrecipitationUnit.LITER_PER_SQUARE_METER) shouldBe 8.0

        computeNowcastScaleMax(0.05, PrecipitationUnit.INCH) shouldBe 0.1
        computeNowcastScaleMax(0.14, PrecipitationUnit.INCH) shouldBe 0.2
        computeNowcastScaleMax(0.35, PrecipitationUnit.INCH) shouldBe 0.5
        computeNowcastScaleMax(0.75, PrecipitationUnit.INCH) shouldBe 1.0
        computeNowcastScaleMax(1.40, PrecipitationUnit.INCH) shouldBe 2.0

        computeNowcastScaleMax(0.10, PrecipitationUnit.CENTIMETER) shouldBe 0.2
        computeNowcastScaleMax(0.30, PrecipitationUnit.CENTIMETER) shouldBe 0.5
        computeNowcastScaleMax(1.20, PrecipitationUnit.CENTIMETER) shouldBe 2.0
    }
}
