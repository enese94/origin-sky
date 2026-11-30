package breezyweather.domain.weather.model

import breezyweather.domain.weather.reference.AlertSeverity
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class AlertTest {

    @Test
    fun `colorFromSeverity returns pure opaque ARGB ints matching severity palette`() {
        assertEquals(0xFFD42D41.toInt(), Alert.colorFromSeverity(AlertSeverity.EXTREME))
        assertEquals(0xFFF08C11.toInt(), Alert.colorFromSeverity(AlertSeverity.SEVERE))
        assertEquals(0xFFF4CF00.toInt(), Alert.colorFromSeverity(AlertSeverity.MODERATE))
        assertEquals(0xFF399CC7.toInt(), Alert.colorFromSeverity(AlertSeverity.MINOR))
        assertEquals(0xFF82A8DF.toInt(), Alert.colorFromSeverity(AlertSeverity.UNKNOWN))

        AlertSeverity.entries.forEach { severity ->
            val argb = Alert.colorFromSeverity(severity)
            assertTrue((argb ushr 24) == 0xFF)
        }
    }
}
