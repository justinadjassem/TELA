package com.tela.app.data

import com.tela.app.data.repository.FinanceMigration
import com.tela.app.data.repository.OrderRepository
import com.tela.app.data.store.Collections
import com.tela.app.data.store.InMemoryDocumentStore
import com.tela.app.data.store.Write
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull

class FinancesTest {
    private val store = InMemoryDocumentStore()
    private val orders = OrderRepository(store)

    @AfterTest
    fun reset() {
        Session.access = Access.Unknown
    }

    private fun asStaff(finances: Boolean) {
        val staff = Access.Staff("local", "m1", "Edem", Permissions(orders = true, finances = finances))
        store.accessState.value = staff
        Session.access = staff
    }

    @Test
    fun legacyAmountsMoveOutOfOrders() = runTest {
        // Commande enregistrée avant la séparation : montants dans le document de la commande.
        val legacy = mapOf("clientId" to "c", "clientName" to "Ayélé", "title" to "Kaftan", "price" to 85_000L, "advance" to 40_000L, "createdAt" to 1L)
        store.write(listOf(Write.Set(Collections.ORDERS, "o", legacy)))
        FinanceMigration(store).run()

        val doc = store.observeDocument(Collections.ORDERS, "o").first()!!
        assertFalse(Mappers.hasLegacyFinance(doc.data))
        assertNotNull(store.observeDocument(Collections.FINANCES, "o").first())
        assertEquals(45_000, orders.observeOrder("o").first()!!.remainingToPay)
    }

    @Test
    fun staffWithoutFinancesNeitherSeesNorErasesAmounts() = runTest {
        Session.access = Access.Owner("local")
        val order = Order(id = "o", clientId = "c", clientName = "Ayélé", title = "Kaftan", price = 85_000, advance = 40_000, createdAt = 1)
        orders.saveOrder(order)

        asStaff(finances = false)
        val seen = orders.observeOrder("o").first()!!
        assertEquals(0, seen.price)
        // Passer la commande à « Prêt » ne touche pas aux montants.
        orders.saveOrder(seen.copy(status = OrderStatus.Ready))

        asStaff(finances = true)
        val back = orders.observeOrder("o").first()!!
        assertEquals(OrderStatus.Ready, back.status)
        assertEquals(85_000, back.price)
        assertEquals(40_000, back.advance)
    }
}
