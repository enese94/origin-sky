package org.breezyweather.common.di

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class HttpModuleTest {

    @Test
    fun `sanitizeHttpLogMessage redacts sensitive query and body parameters`() {
        val url = "--> GET https://api.example.com/v1/forecast?lat=38.7&apikey=zpka_12345&appid=app999&token=tok_abc&key=k1&lang=pt"
        val sanitized = sanitizeHttpLogMessage(url)
        assertEquals(
            "--> GET https://api.example.com/v1/forecast?lat=38.7&apikey=REDACTED&appid=REDACTED&token=REDACTED&key=REDACTED&lang=pt",
            sanitized
        )

        val standalone = "API_KEY=secret_value token=bearer123&city=Lisbon"
        assertEquals(
            "API_KEY=REDACTED token=REDACTED&city=Lisbon",
            sanitizeHttpLogMessage(standalone)
        )
    }

    @Test
    fun `sanitizeHttpLogMessage preserves unrelated query params and urls`() {
        val url = "--> GET https://api.open-meteo.com/v1/forecast?latitude=38.72&longitude=-9.14&hourly=temperature_2m"
        assertEquals(url, sanitizeHttpLogMessage(url))
    }
}
