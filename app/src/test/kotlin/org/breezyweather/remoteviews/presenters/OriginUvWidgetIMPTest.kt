package org.breezyweather.remoteviews.presenters

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class OriginUvWidgetIMPTest {

    @Test
    fun `resolveOriginUvSpfText returns dashes when index is null and expected SPF brackets otherwise`() {
        assertEquals("--", OriginUvWidgetIMP.resolveOriginUvSpfText(null))
        assertEquals("8-12", OriginUvWidgetIMP.resolveOriginUvSpfText(0.0))
        assertEquals("8-12", OriginUvWidgetIMP.resolveOriginUvSpfText(2.9))
        assertEquals("15+", OriginUvWidgetIMP.resolveOriginUvSpfText(3.0))
        assertEquals("30+", OriginUvWidgetIMP.resolveOriginUvSpfText(6.0))
        assertEquals("50+", OriginUvWidgetIMP.resolveOriginUvSpfText(8.5))
    }
}
