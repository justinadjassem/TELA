package com.tela.app.feature.orders

import com.tela.app.data.MemberStatus
import com.tela.app.data.Order
import com.tela.app.data.OrderGroup
import com.tela.app.data.OrderStatus
import com.tela.app.data.memberStatus
import kotlin.test.Test
import kotlin.test.assertEquals

class GroupStatusTest {
    private fun member(status: OrderStatus, measured: Boolean = false, validated: Boolean = false) = Order(
        id = status.key, clientId = "c", clientName = "c", title = "Veste", groupId = "g",
        measurements = if (measured) mapOf("tour_cou" to 40.0) else emptyMap(),
        measurementsValidated = validated, status = status, createdAt = 1,
    )

    @Test
    fun memberStatusFollowsMeasurements() {
        assertEquals(MemberStatus.Waiting, member(OrderStatus.Todo).memberStatus)
        assertEquals(MemberStatus.Measured, member(OrderStatus.Todo, measured = true).memberStatus)
        assertEquals(MemberStatus.Validated, member(OrderStatus.Todo, measured = true, validated = true).memberStatus)
    }

    @Test
    fun groupMovesAtSlowestMemberPace() {
        val group = OrderGroup(id = "g", name = "Mariage", createdAt = 1)
        val item = OrderItem.Group(group, listOf(member(OrderStatus.Ready), member(OrderStatus.InProgress)))
        assertEquals(OrderStatus.InProgress, item.status)
        assertEquals(OrderStatus.Todo, OrderItem.Group(group, emptyList()).status)
    }
}
