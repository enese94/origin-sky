package org.breezyweather.ui.main.originos

import org.breezyweather.common.options.appearance.CardDisplay
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Test

class OriginAdaptiveLayoutTest {

    @Test
    fun `computeOriginHomeLayoutSpec uses 2 columns without max width cap on compact phones`() {
        val spec = computeOriginHomeLayoutSpec(screenWidthDp = 412)
        assertEquals(2, spec.bentoColumns)
        assertNull(spec.contentMaxWidthDp)
    }

    @Test
    fun `computeOriginHomeLayoutSpec uses 3 columns and 760dp cap on medium tablets and foldables`() {
        val spec = computeOriginHomeLayoutSpec(screenWidthDp = 600)
        assertEquals(3, spec.bentoColumns)
        assertEquals(760, spec.contentMaxWidthDp)
    }

    @Test
    fun `computeOriginHomeLayoutSpec uses 4 columns and 960dp cap on expanded screens`() {
        val spec = computeOriginHomeLayoutSpec(screenWidthDp = 840)
        assertEquals(4, spec.bentoColumns)
        assertEquals(960, spec.contentMaxWidthDp)
    }

    @Test
    fun `groupCardsIntoBentoBlocks groups half-width cards according to column count and flushes before full-width cards`() {
        val cards = listOf(
            CardDisplay.CARD_UV,
            CardDisplay.CARD_FEELS_LIKE,
            CardDisplay.CARD_HUMIDITY,
            CardDisplay.CARD_WIND,
            CardDisplay.CARD_HOURLY_FORECAST,
            CardDisplay.CARD_PRESSURE,
            CardDisplay.CARD_VISIBILITY
        )

        val phoneBlocks = groupCardsIntoBentoBlocks(cards, columns = 2)
        assertEquals(
            listOf(
                OriginHomeBlock.BentoRow(listOf(CardDisplay.CARD_UV, CardDisplay.CARD_FEELS_LIKE)),
                OriginHomeBlock.BentoRow(listOf(CardDisplay.CARD_HUMIDITY, CardDisplay.CARD_WIND)),
                OriginHomeBlock.FullWidth(CardDisplay.CARD_HOURLY_FORECAST),
                OriginHomeBlock.BentoRow(listOf(CardDisplay.CARD_PRESSURE, CardDisplay.CARD_VISIBILITY))
            ),
            phoneBlocks
        )

        val tabletBlocks = groupCardsIntoBentoBlocks(cards, columns = 3)
        assertEquals(
            listOf(
                OriginHomeBlock.BentoRow(
                    listOf(CardDisplay.CARD_UV, CardDisplay.CARD_FEELS_LIKE, CardDisplay.CARD_HUMIDITY)
                ),
                OriginHomeBlock.BentoRow(listOf(CardDisplay.CARD_WIND)),
                OriginHomeBlock.FullWidth(CardDisplay.CARD_HOURLY_FORECAST),
                OriginHomeBlock.BentoRow(listOf(CardDisplay.CARD_PRESSURE, CardDisplay.CARD_VISIBILITY))
            ),
            tabletBlocks
        )
    }
}
