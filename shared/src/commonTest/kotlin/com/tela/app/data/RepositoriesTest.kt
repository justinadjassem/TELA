package com.tela.app.data

import com.tela.app.data.repository.CatalogRepository
import com.tela.app.data.repository.ClientRepository
import com.tela.app.data.repository.Ids
import com.tela.app.data.repository.OrderRepository
import com.tela.app.data.repository.WorkshopRepository
import com.tela.app.data.store.InMemoryDocumentStore
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals

class RepositoriesTest {
    private val store = InMemoryDocumentStore()

    @Test
    fun firstSignInCreatesWorkshopAndCatalogOnce() = runTest {
        val workshops = WorkshopRepository(store)
        val catalog = CatalogRepository(store)
        workshops.ensureWorkshop("Mawuli Adjovi", "+22890000000")

        // Un gabarit modifié par le couturier ne doit pas être écrasé à la connexion suivante.
        val kaftan = catalog.observeTemplates().first().first { it.id == "kaftan" }
        catalog.saveTemplate(kaftan.copy(measurementIds = listOf("tour_cou")))
        workshops.ensureWorkshop("Autre nom", "+22890000000")

        assertEquals("Mawuli Adjovi", workshops.observeWorkshop().first()?.ownerName)
        assertEquals(15, catalog.observeMeasurements().first().size)
        assertEquals(listOf("kaftan", "robe", "veste", "pantalon", "jupe"), catalog.observeTemplates().first().map { it.id })
        assertEquals(listOf("tour_cou"), catalog.observeTemplates().first().first { it.id == "kaftan" }.measurementIds)
    }

    @Test
    fun ordersAreSortedByDeliveryDateAndFilteredByClient() = runTest {
        val orders = OrderRepository(store)
        fun order(id: String, client: String, delivery: LocalDate?) = Order(
            id = id, clientId = client, clientName = client, title = id, deliveryDate = delivery, createdAt = Ids.now(),
        )
        orders.saveOrder(order("sans-date", "c1", null))
        orders.saveOrder(order("tard", "c2", LocalDate(2026, 10, 27)))
        orders.saveOrder(order("tot", "c1", LocalDate(2026, 10, 8)))

        assertEquals(listOf("tot", "tard", "sans-date"), orders.observeOrders().first().map { it.id })
        assertEquals(listOf("tot", "sans-date"), orders.observeOrdersForClient("c1").first().map { it.id })
    }

    @Test
    fun adjustedMeasurementCanUpdateClientCard() = runTest {
        val clients = ClientRepository(store)
        val orders = OrderRepository(store)
        val client = Client(id = "c1", name = "Kossi", measurements = mapOf("tour_poitrine" to 101.0), createdAt = 1)
        clients.saveClient(client)

        val order = Order(
            id = "o1", clientId = "c1", clientName = "Kossi", title = "Kaftan",
            measurements = mapOf("tour_poitrine" to 102.0), adjustedMeasurementIds = setOf("tour_poitrine"),
            createdAt = 2,
        )
        orders.saveOrderUpdatingClient(order, client.copy(measurements = order.measurements))

        assertEquals(102.0, clients.observeClient("c1").first()?.measurements?.get("tour_poitrine"))
        assertEquals("Kaftan", orders.observeOrder("o1").first()?.title)
    }

    @Test
    fun measurementsAreVersionedNeverOverwritten() = runTest {
        val clients = ClientRepository(store)
        // Fiche antérieure au versionnage : 101 cm, sans version.
        val legacy = Client(id = "c2", name = "Ayélé", measurements = mapOf("tour_poitrine" to 101.0), createdAt = 1)
        clients.saveClient(legacy)

        val updated = clients.recordMeasurements(
            legacy, mapOf("tour_poitrine" to 102.0, "tour_cou" to 41.0), LocalDate(2026, 12, 15), orderId = "o9",
        )

        val versions = clients.observeVersions("c2").first()
        assertEquals(2, versions.size)
        assertEquals(mapOf("tour_poitrine" to 102.0, "tour_cou" to 41.0), versions[0].values)
        assertEquals("o9", versions[0].orderId)
        assertEquals(mapOf("tour_poitrine" to 101.0), versions[1].values)
        assertEquals(versions[0].id, clients.observeClient("c2").first()?.currentVersionId)
        assertEquals(102.0, updated.measurements["tour_poitrine"])

        // Rien de nouveau : pas de version supplémentaire.
        clients.recordMeasurements(updated, mapOf("tour_poitrine" to 102.0), LocalDate(2026, 12, 16))
        assertEquals(2, clients.observeVersions("c2").first().size)
    }
}
