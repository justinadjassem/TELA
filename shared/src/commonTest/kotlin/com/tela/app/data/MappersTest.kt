package com.tela.app.data

import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class MappersTest {
    @Test
    fun legacySingleFittingIsRead() {
        val data = mapOf("clientId" to "c", "title" to "Kaftan", "fittingDate" to "2026-10-08", "createdAt" to 1L)
        assertEquals(listOf(Fitting(LocalDate(2026, 10, 8))), Mappers.orderFromMap("o", data).fittings)
    }

    @Test
    fun workshopKeepsPadIncrements() {
        val workshop = Workshop(ownerName = "Mawuli Adjovi", phoneNumber = "+22890000000", createdAt = 1, padIncrements = PadIncrements.TenthAndHalf)
        assertEquals(workshop, Mappers.workshopFromMap(Mappers.workshopToMap(workshop)))
        // Atelier créé avant ce réglage : 0,5 et 1 cm.
        assertEquals(PadIncrements.HalfAndOne, Mappers.workshopFromMap(mapOf("ownerName" to "A")).padIncrements)
        // Pouces : les incréments suivent l'unité ; un incrément en cm restant est remplacé.
        val inches = workshop.copy(unit = MeasureUnit.Inch, padIncrements = PadIncrements.EighthAndQuarterInch)
        assertEquals(inches, Mappers.workshopFromMap(Mappers.workshopToMap(inches)))
        val mixed = Mappers.workshopFromMap(mapOf("unit" to "in", "padIncrements" to "1-2"))
        assertEquals(PadIncrements.QuarterAndHalfInch, mixed.padIncrements)
    }

    @Test
    fun orderSurvivesRoundTrip() {
        val order = Order(
            id = "o1",
            clientId = "c1",
            clientName = "Kossi Agbeko",
            title = "Kaftan en lainage",
            templateId = "kaftan",
            fabric = Fabric("Lainage vert", photo = null, providedByClient = true),
            measurements = mapOf("tour_poitrine" to 102.0, "tour_cou" to 41.5),
            adjustedMeasurementIds = setOf("tour_poitrine"),
            status = OrderStatus.Fitting,
            fittings = listOf(Fitting(LocalDate(2026, 10, 8), LocalTime(10, 0)), Fitting(LocalDate(2026, 10, 12))),
            deliveryDate = LocalDate(2026, 10, 17),
            deliveryTime = LocalTime(14, 30),
            price = 85_000,
            advance = 40_000,
            groupId = "g1",
            groupRole = "Témoin",
            note = "Coupe près du corps",
            createdAt = 1_700_000_000_000,
        )
        // Les montants sont rangés à part : le document de la commande n'en contient aucun.
        val doc = Mappers.orderToMap(order)
        assertEquals(false, Mappers.hasLegacyFinance(doc))
        val finance = Mappers.financeFromMap(Mappers.financeToMap("order", order.price, order.advance, order.payments))
        assertEquals(order, Mappers.orderFromMap("o1", doc).withFinance(finance))
        assertEquals(45_000, order.remainingToPay)
    }

    @Test
    fun clientSurvivesRoundTrip() {
        val client = Client(
            id = "c1",
            name = "Kossi Agbeko",
            phoneNumber = "+22890000000",
            measurements = mapOf("tour_poitrine" to 101.0),
            measurementsUpdatedOn = LocalDate(2026, 10, 6),
            createdAt = 1L,
        )
        assertEquals(client, Mappers.clientFromMap("c1", Mappers.clientToMap(client)))
    }

    @Test
    fun readingToleratesStoredIntegersAndMissingFields() {
        // Firestore peut renvoyer un nombre entier (Long) là où l'app a écrit un décimal.
        val client = Mappers.clientFromMap("c1", mapOf("name" to "Afi", "measurements" to mapOf("tour_cou" to 38L)))
        assertEquals(38.0, client.measurements["tour_cou"])
        assertEquals("", client.phoneNumber)
        assertNull(client.measurementsUpdatedOn)

        val order = Mappers.orderFromMap("o1", mapOf("status" to "inconnu", "deliveryDate" to "pas une date"))
        assertEquals(OrderStatus.Todo, order.status)
        assertNull(order.deliveryDate)
    }

    @Test
    fun defaultTemplatesOnlyUseCatalogMeasurements() {
        val ids = DefaultCatalog.measurements.map { it.id }.toSet()
        assertEquals(15, ids.size)
        DefaultCatalog.templates.forEach { template ->
            assertEquals(emptySet(), template.measurementIds.toSet() - ids, "Gabarit ${template.name}")
        }
        assertEquals(7, DefaultCatalog.templates.first { it.id == "kaftan" }.measurementIds.size)
    }
}
