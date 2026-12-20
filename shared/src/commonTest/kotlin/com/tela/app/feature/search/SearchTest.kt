package com.tela.app.feature.search

import com.tela.app.data.Client
import com.tela.app.data.Order
import com.tela.app.data.OrderGroup
import com.tela.app.data.OrderStatus
import com.tela.app.feature.orders.OrderItem
import kotlinx.datetime.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

class SearchTest {
    private val kossi = Client(id = "k", name = "Kossi Agbeko", phoneNumber = "+22890000011", createdAt = 1)
    private val kossiwa = Client(id = "w", name = "Kossiwa Dogbe", phoneNumber = "+22890000021", createdAt = 1)
    private val ayele = Client(id = "a", name = "Ayélé Kodjo", phoneNumber = "+22890000012", createdAt = 1)
    private val clients = listOf(ayele, kossiwa, kossi)

    private fun order(id: String, client: Client, title: String, status: OrderStatus, day: Int?, groupId: String? = null) = Order(
        id = id, clientId = client.id, clientName = client.name, title = title, status = status,
        deliveryDate = day?.let { LocalDate(2026, 12, it) }, groupId = groupId, createdAt = 1,
    )

    private val kaftan = order("o1", kossi, "Kaftan en lainage", OrderStatus.Fitting, 24)
    private val costume = order("o2", kossi, "Costume 3 pièces", OrderStatus.Delivered, 2)
    private val robe = order("o3", ayele, "Robe de soirée", OrderStatus.Todo, 22)
    private val member = order("o4", ayele, "Veste", OrderStatus.InProgress, null, groupId = "g")
    private val wedding = OrderGroup(id = "g", name = "Mariage Valérie et Thomas", payerClientId = "w", createdAt = 1)
    private val orders = listOf(kaftan, costume, robe, member)

    private fun run(query: String) = search(query, clients, orders, listOf(wedding))
    private fun SearchResults.orderKeys() = orders.map { it.key }

    @Test
    fun findsClientsAndTheirOrdersByName() {
        val results = run("Kos")
        assertEquals(listOf("Kossi Agbeko", "Kossiwa Dogbe"), results.clients.map { it.name })
        // En cours d'abord, puis livrées ; le groupe remonte par son responsable (Kossiwa).
        assertEquals(listOf("o1", "g", "o2"), results.orderKeys())
    }

    @Test
    fun ignoresAccentsAndCase() {
        assertEquals(listOf("Ayélé Kodjo"), run("ayele").clients.map { it.name })
        assertEquals(listOf("g"), run("valerie").orderKeys())
        assertEquals(listOf("o2"), run("PIECES").orderKeys())
    }

    @Test
    fun findsByModelAndGroupMember() {
        assertEquals(listOf("o3"), run("robe").orderKeys())
        // Une commande d'un groupe apparaît sous la forme du groupe.
        val veste = run("veste").orders.single()
        assertTrue(veste is OrderItem.Group && veste.members == listOf(member))
    }

    @Test
    fun findsByPhoneDigits() {
        assertEquals(listOf("Ayélé Kodjo"), run("00 00 12").clients.map { it.name })
        assertEquals(listOf("o3", "g"), run("90000012").orderKeys())
        assertNull(SearchText.phoneDigits("Kossi 2"))
        assertNull(SearchText.phoneDigits("9"))
    }

    @Test
    fun matchesWordStartsOnly() {
        // « ko » trouve Kodjo, Kossi et Kossiwa, pas la fin de « Agbeko ».
        assertEquals(listOf(0..1), SearchText.ranges("Kossi Agbeko", "ko"))
        assertEquals(listOf("o1"), run("lain").orderKeys())
        assertTrue(run("ssi").isEmpty)
    }

    @Test
    fun emptyQueryFindsNothing() {
        assertTrue(run("  ").isEmpty)
    }

    @Test
    fun highlightRangesFollowDisplayedText() {
        assertEquals(listOf(0..2), SearchText.ranges("Ayélé Kodjo", "aye"))
        assertEquals(listOf(0..2, 6..8), SearchText.ranges("Kossi Kossiwa", "kos"))
    }
}
