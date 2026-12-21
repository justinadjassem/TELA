package com.tela.app.feature.home

import com.tela.app.data.Fitting
import com.tela.app.data.Order
import com.tela.app.data.OrderStatus
import com.tela.app.data.Task
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime
import kotlin.test.Test
import kotlin.test.assertEquals

class AgendaTest {
    private val today = LocalDate(2026, 12, 21)

    @Test
    fun dayIsOrderedByTimeThenUntimed() {
        val kaftan = Order(
            id = "k", clientId = "c1", clientName = "Kossi", title = "Kaftan", createdAt = 1,
            fittings = listOf(Fitting(LocalDate(2026, 12, 10), LocalTime(9, 0)), Fitting(today, LocalTime(10, 0))),
        )
        val veste = Order(id = "v", clientId = "c2", clientName = "Yao", title = "Veste", createdAt = 1, deliveryDate = today, deliveryTime = LocalTime(14, 30), price = 50_000, advance = 35_000)
        val robe = Order(id = "r", clientId = "c3", clientName = "Afi", title = "Robe", createdAt = 1, deliveryDate = today)
        val delivered = Order(id = "d", clientId = "c4", clientName = "Ama", title = "Boubou", createdAt = 1, deliveryDate = today, status = OrderStatus.Delivered)
        val ourlet = Task(id = "t", orderId = "r", orderTitle = "Robe", clientName = "Afi", title = "Ourlet", dueDate = today, dueTime = LocalTime(18, 0), createdAt = 1)

        val day = Agenda.appointments(listOf(kaftan, veste, robe, delivered), listOf(ourlet), today, today)
        assertEquals(listOf("10:00", "14:30", "Avant 18:00", "Dans la journée"), day.map(Agenda::timeLabel))
        assertEquals(2, day[0].fittingNumber, "2ᵉ essayage du kaftan")
        assertEquals(15_000, day[1].toCollect)
        assertEquals(AppointmentKind.Task, day[2].kind)
        // Une commande livrée n'a plus de rendez-vous.
        assertEquals(false, day.any { it.orderId == "d" })
    }

    @Test
    fun daysKeepTheAskedDayEvenWhenEmpty() {
        val days = Agenda.days(emptyList(), keep = today)
        assertEquals(listOf(AgendaDay(today, emptyList())), days)
    }
}
