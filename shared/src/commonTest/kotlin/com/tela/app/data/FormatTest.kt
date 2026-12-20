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
    fun formatsAndParsesInches() {
        val inch = MeasureUnit.Inch
        // Affichage au huitième de pouce près, avec une espace insécable avant la fraction.
        assertEquals("16\u00A0¼", Format.measurement(16.25 * 2.54, inch))
        assertEquals("16", Format.measurement(40.6, inch))
        assertEquals("16\u00A0⅛", Format.measurement(41.0, inch))
        assertEquals("¾", Format.measurement(0.75 * 2.54, inch))
        assertEquals("16\u00A0¼ po", Format.measurementWithUnit(16.25 * 2.54, inch))
        assertEquals("¼", Format.unitValue(0.25, inch))
        // Toutes les façons de saisir 16 ¼ donnent la même mesure en cm.
        listOf("16 ¼", "16¼", "16\u00A0¼", "16 1/4", "16,25", "16.25").forEach {
            assertEquals(16.25 * 2.54, Format.parseMeasurement(it, inch)!!, 1e-9, it)
        }
        assertEquals(0.5 * 2.54, Format.parseMeasurement("½", inch)!!, 1e-9)
        assertNull(Format.parseMeasurement("16 1/0", inch))
        assertNull(Format.parseMeasurement("abc", inch))
        // 250 cm ≈ 98,4 po : 99 po est refusé.
        assertNull(Format.parseMeasurement("99", inch))
        // Aller-retour sans perte : la valeur affichée se relit à l'identique.
        val cm = Format.parseMeasurement("38 ⅜", inch)!!
        assertEquals("38\u00A0⅜", Format.measurement(cm, inch))
    }

    @Test
    fun untouchedInputKeepsExactValue() {
        val inch = MeasureUnit.Inch
        // 41 cm s'affiche « 16 ⅛ » : laissé tel quel, il reste 41 cm, pas 40,96.
        assertEquals(41.0, Format.resolveMeasurement(Format.measurement(41.0, inch), 41.0, inch))
        assertEquals(16.25 * 2.54, Format.resolveMeasurement("16 ¼", 41.0, inch)!!, 1e-9)
        // Mesure prise en pouces (41,275 cm) affichée « 41,3 » en cm : inchangée aussi.
        assertEquals(41.275, Format.resolveMeasurement("41,3", 41.275, MeasureUnit.Centimeter))
        assertEquals(41.3, Format.resolveMeasurement("41,3", null, MeasureUnit.Centimeter))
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
