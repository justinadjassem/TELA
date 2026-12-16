package com.tela.app.data

import com.tela.app.auth.PhoneRules
import kotlinx.datetime.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class FormatTest {
    @Test
    fun normalizesTogoleseNumbers() {
        assertEquals("+22890000011", PhoneRules.normalize("90 00 00 11"))
        assertEquals("+22890000011", PhoneRules.normalize("+228 90-00-00-11"))
        assertEquals("+22890000011", PhoneRules.normalize("00228 90 00 00 11"))
        assertEquals("+22890000011", PhoneRules.normalize("22890000011"))
        assertNull(PhoneRules.normalize("+33 6 12 34 56 78"))
        assertNull(PhoneRules.normalize("1234"))
    }

    @Test
    fun displaysNumbers() {
        assertEquals("+228 90 00 00 11", PhoneRules.display("+22890000011"))
        assertEquals("+33612345678", PhoneRules.display("+33612345678"))
        assertEquals("90000011", PhoneRules.nationalDigits("+22890000011"))
    }

    @Test
    fun formatsMeasurements() {
        assertEquals("41", Format.measurement(41.0))
        assertEquals("41,5", Format.measurement(41.5))
        assertEquals(41.5, Format.parseMeasurement("41,5"))
        assertEquals(41.5, Format.parseMeasurement(" 41.5 "))
        assertNull(Format.parseMeasurement("abc"))
        assertNull(Format.parseMeasurement("0"))
        assertNull(Format.parseMeasurement("437"))
    }

    @Test
    fun formatsDatesAndAmounts() {
        val date = LocalDate(2026, 10, 17)
        assertEquals("samedi, 17 octobre", Format.longDate(date))
        assertEquals("sam. 17 oct.", Format.shortDayDate(date))
        assertEquals("17 oct.", Format.shortDate(date))
        assertEquals("45\u202F000\u00A0F", Format.amount(45_000))
        assertEquals("500\u00A0F", Format.amount(500))
    }
}
