package com.tvflyshare.app.caradapt

import com.tvflyshare.app.settings.CarAdaptConfig
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

class CarAdaptCodecTest {

    private val sample = CarAdaptCodec.Snapshot(
        model = "TANK 400|测试",
        widthPx = 2880,
        heightPx = 1080,
        densityDpi = 320,
        orientation = "L",
        systemLeft = 0,
        systemTop = 0,
        systemRight = 0,
        systemBottom = 0,
        config = CarAdaptConfig(
            enabled = true,
            leftPercent = 8.5f,
            topPercent = 16f,
            rightPercent = 0f,
            bottomPercent = 0.1f
        ),
        fontScale = 1.0f,
        versionName = "2.6.23",
        date = "20261227"
    )

    @Test
    fun buildAndParseRoundTrip() {
        val code = CarAdaptCodec.buildCode(sample)
        val parsed = CarAdaptCodec.parseCode(code)
        assertNotNull(parsed)
        requireNotNull(parsed)
        assertEquals("TANK_400_测试", parsed.model)
        assertEquals(2880, parsed.widthPx)
        assertEquals(1080, parsed.heightPx)
        assertEquals(320, parsed.densityDpi)
        assertEquals("L", parsed.orientation)
        assertEquals(8.5f, parsed.config.leftPercent)
        assertEquals(16f, parsed.config.topPercent)
        assertEquals(0.1f, parsed.config.bottomPercent)
        assertEquals("2.6.23", parsed.versionName)
        assertEquals("20261227", parsed.date)
    }

    @Test
    fun parseRejectsTamperedChecksum() {
        val code = CarAdaptCodec.buildCode(sample)
        val tampered = code.replace("|8.5,16,0,0.1|", "|9.5,16,0,0.1|")
        assertNull(CarAdaptCodec.parseCode(tampered))
        assertNull(CarAdaptCodec.parseCode("NOT_A_CODE"))
        assertNull(CarAdaptCodec.parseCode(""))
    }

    @Test
    fun sanitizeModelRemovesSeparatorAndSpaces() {
        assertEquals("A_B_C", CarAdaptCodec.sanitizeModel("A B|C"))
        assertEquals("UNKNOWN", CarAdaptCodec.sanitizeModel("   "))
    }
}
