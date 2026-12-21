package com.tela.app.feature.home

import com.tela.app.data.Order
import com.tela.app.data.OrderGroup
import com.tela.app.data.OrderStatus
import com.tela.app.data.Task
import com.tela.app.data.TaskStatus
import kotlinx.datetime.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class HomeSummaryTest {
    private val today = LocalDate(2026, 12, 20) // un dimanche

    private fun order(id: String, delivery: LocalDate?, fitting: LocalDate? = null, status: OrderStatus = OrderStatus.InProgress, price: Long = 0, advance: Long = 0, group: String? = null) =
        Order(id = id, clientId = "client-$id", clientName = id, title = "Kaftan", deliveryDate = delivery, fittings = listOfNotNull(fitting?.let { com.tela.app.data.Fitting(it) }), status = status, price = price, advance = advance, groupId = group, createdAt = 1)

    private fun summary(orders: List<Order>, tasks: List<Task> = emptyList(), groups: List<OrderGroup> = emptyList()) =
        HomeSummary.compute(today, "Mawuli Adjovi", orders, groups, tasks, emptyList(), emptyList(), emptyList())

    @Test
    fun countsTodayAndWeek() {
        val s = summary(
            listOf(
                order("livre-aujourdhui", today),
                order("essai-aujourdhui", LocalDate(2026, 12, 30), fitting = today),
                order("en-retard", LocalDate(2026, 12, 14)),
                order("mardi", LocalDate(2026, 12, 22)),
                order("deja-livree", today, status = OrderStatus.Delivered),
            )
        )
        assertEquals("Mawuli", s.firstName)
        assertEquals(1, s.deliveriesToday)
        assertEquals(1, s.fittingsToday)
        assertEquals(today, s.week.first().date) // les 7 prochains jours, à partir d'aujourd'hui
        assertEquals(LocalDate(2026, 12, 26), s.week.last().date)
        assertEquals(1, s.week[2].deliveries) // mardi 22
        assertEquals(listOf("livre-aujourdhui", "essai-aujourdhui"), s.todayItems.map { it.order.id })
    }

    @Test
    fun alertsListLateAndUnpaid() {
        val s = summary(
            listOf(
                order("en-retard", LocalDate(2026, 12, 17)),
                order("livree-impayee", LocalDate(2026, 12, 10), status = OrderStatus.Delivered, price = 50_000, advance = 20_000),
            ),
            tasks = listOf(
                Task(id = "t", orderId = "o", orderTitle = "Kaftan", clientName = "A", title = "Couture", dueDate = LocalDate(2026, 12, 18), createdAt = 1),
                Task(id = "f", orderId = "o", orderTitle = "Kaftan", clientName = "A", title = "Coupe", dueDate = LocalDate(2026, 12, 18), status = TaskStatus.Done, createdAt = 1),
            ),
        )
        val late = s.alerts.filterIsInstance<HomeAlert.LateOrder>().single()
        assertEquals(3, late.daysLate)
        assertEquals("t", s.alerts.filterIsInstance<HomeAlert.LateTask>().single().task.id)
        assertTrue(s.alerts.any { it is HomeAlert.UnpaidDelivered })
    }

    @Test
    fun toCollectCountsGroupsOnceAndSkipsMembers() {
        val s = summary(
            listOf(
                order("seule", today, price = 85_000, advance = 40_000),
                order("membre", today, group = "g", price = 999_999),
            ),
            groups = listOf(OrderGroup(id = "g", name = "Mariage", price = 150_000, advance = 70_000, createdAt = 1)),
        )
        assertEquals(45_000 + 80_000, s.toCollect)
    }

    @Test
    fun debtsSayWhoOwesWhatDeliveredFirst() {
        val s = summary(
            listOf(
                order("Ayélé", LocalDate(2027, 1, 1), price = 85_000, advance = 40_000),
                order("Kossi", LocalDate(2026, 12, 10), status = OrderStatus.Delivered, price = 30_000, advance = 10_000),
                order("Soldée", today, price = 20_000, advance = 20_000),
                order("Thomas", LocalDate(2027, 1, 5), group = "g"),
            ),
            groups = listOf(
                OrderGroup(id = "g", name = "Mariage", payerClientId = "client-Thomas", price = 150_000, advance = 70_000, deliveryDate = LocalDate(2027, 1, 5), createdAt = 1),
            ),
        )
        // Livrée d'abord (l'argent est dû), puis par date de livraison ; une commande soldée n'apparaît pas.
        assertEquals(listOf("Kossi", "Ayélé", "Thomas"), s.debts.map { it.debtor })
        assertEquals(listOf(20_000L, 45_000L, 80_000L), s.debts.map { it.remaining })
        assertEquals(listOf(true, false, false), s.debts.map { it.delivered })
        // Pour un groupe : le responsable qui paie, et le nom du groupe comme sujet.
        val payerWithoutOrder = HomeSummary.compute(
            today, "", emptyList(),
            listOf(OrderGroup(id = "g2", name = "Uniformes", payerClientId = "k", price = 10_000, createdAt = 1)),
            emptyList(), emptyList(), emptyList(), emptyList(),
            clients = listOf(com.tela.app.data.Client(id = "k", name = "Kossi Agbeko", createdAt = 1)),
        )
        assertEquals("Kossi Agbeko", payerWithoutOrder.debts.single().debtor)
        assertEquals("Mariage", s.debts.last().subject)
        assertEquals("g", s.debts.last().groupId)
        assertEquals(145_000, s.toCollect)
    }
}
