package com.tela.app.data

import kotlinx.datetime.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals

class PaymentsTest {
    @Test
    fun paymentsReduceTheRemainingAndAreSaved() {
        val order = Order(
            id = "o", clientId = "c", clientName = "Ayélé", title = "Kaftan", price = 85_000, advance = 40_000,
            payments = listOf(Payment("p1", 25_000, LocalDate(2026, 12, 20), "Deuxième versement")),
            createdAt = 1,
        )
        assertEquals(65_000, order.paid)
        assertEquals(20_000, order.remainingToPay)

        val finance = Mappers.financeFromMap(Mappers.financeToMap("order", order.price, order.advance, order.payments))
        val back = Mappers.orderFromMap("o", Mappers.orderToMap(order)).withFinance(finance)
        assertEquals(order.payments, back.payments)
        assertEquals(20_000, back.remainingToPay)

        // Un versement de trop ne rend pas le reste négatif.
        assertEquals(0, order.copy(payments = order.payments + Payment("p2", 50_000, LocalDate(2026, 12, 21))).remainingToPay)
    }

    @Test
    fun groupPaymentsAreSaved() {
        val group = OrderGroup(
            id = "g", name = "Mariage", price = 150_000, advance = 70_000,
            payments = listOf(Payment("p", 30_000, LocalDate(2026, 12, 20))), createdAt = 1,
        )
        val finance = Mappers.financeFromMap(Mappers.financeToMap("group", group.price, group.advance, group.payments))
        val back = Mappers.groupFromMap("g", Mappers.groupToMap(group)).withFinance(finance)
        assertEquals(50_000, back.remainingToPay)
    }
}
