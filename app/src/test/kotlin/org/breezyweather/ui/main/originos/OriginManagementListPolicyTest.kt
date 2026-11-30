package org.breezyweather.ui.main.originos

import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class OriginManagementListPolicyTest {

    @Test
    fun `shouldAnimateCityCards returns true only when animations enabled and not reduced or power saving`() {
        assertTrue(
            shouldAnimateCityCards(
                isElementsAnimationEnabled = true,
                isMotionReduced = false,
                isPowerSaveMode = false
            )
        )
    }

    @Test
    fun `shouldAnimateCityCards returns false when elements animation disabled`() {
        assertFalse(
            shouldAnimateCityCards(
                isElementsAnimationEnabled = false,
                isMotionReduced = false,
                isPowerSaveMode = false
            )
        )
    }

    @Test
    fun `shouldAnimateCityCards returns false when motion is reduced`() {
        assertFalse(
            shouldAnimateCityCards(
                isElementsAnimationEnabled = true,
                isMotionReduced = true,
                isPowerSaveMode = false
            )
        )
    }

    @Test
    fun `shouldAnimateCityCards returns false in power save mode`() {
        assertFalse(
            shouldAnimateCityCards(
                isElementsAnimationEnabled = true,
                isMotionReduced = false,
                isPowerSaveMode = true
            )
        )
    }
}
