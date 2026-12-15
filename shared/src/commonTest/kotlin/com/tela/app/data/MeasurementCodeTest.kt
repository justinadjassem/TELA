package com.tela.app.data

import kotlin.test.Test
import kotlin.test.assertEquals

class MeasurementCodeTest {
    @Test
    fun suggestsInitialsWithoutSmallWords() {
        assertEquals("LP", DefaultCatalog.initials("Longueur de poitrine"))
        assertEquals("TE", DefaultCatalog.initials("Tour d’emmanchure"))
        assertEquals("LCG", DefaultCatalog.initials("Largeur col gauche droite"))
    }

    @Test
    fun defaultCatalogCodesAreUnique() {
        val codes = DefaultCatalog.measurements.map { it.code }
        assertEquals(codes.size, codes.toSet().size)
        assertEquals("TP", DefaultCatalog.measurements.first { it.id == "tour_poitrine" }.code)
    }

    @Test
    fun oldWorkshopsGetSuggestedCodes() {
        val known = Mappers.measurementFromMap("tour_cou", mapOf("name" to "Tour de cou", "zone" to "upper"))
        assertEquals("TC", known.code)
        val custom = Mappers.measurementFromMap("abc", mapOf("name" to "Longueur de poitrine", "zone" to "upper"))
        assertEquals("LP", custom.code)
        val kept = Mappers.measurementFromMap("abc", mapOf("name" to "Tour de cou", "code" to "XC"))
        assertEquals("XC", kept.code)
    }
}
