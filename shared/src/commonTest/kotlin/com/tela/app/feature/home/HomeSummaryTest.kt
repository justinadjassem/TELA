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
        Order(id = id, clientId = "c", clientName = id, title = "Kaftan", deliveryDate = delivery, fittingDate = fitting, status = status, price = price, advance = advance, groupId = group, createdAt = 1)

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
}
