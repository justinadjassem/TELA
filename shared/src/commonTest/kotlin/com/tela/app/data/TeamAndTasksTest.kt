package com.tela.app.data

import com.tela.app.data.repository.TaskRepository
import com.tela.app.data.repository.TeamRepository
import com.tela.app.data.store.InMemoryDocumentStore
import com.tela.app.feature.orders.urlEncode
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class TeamAndTasksTest {
    private val store = InMemoryDocumentStore()
    private val team = TeamRepository(store)
    private val tasks = TaskRepository(store)

    private fun task(id: String, status: TaskStatus) = Task(
        id = id, orderId = "o1", orderTitle = "Kaftan", clientName = "Ayélé", title = "Couture",
        assigneeId = "m1", status = status, createdAt = 1,
    )

    @Test
    fun retiredMemberIsKeptAndCanComeBack() = runTest {
        val edem = TeamMember(id = "m1", name = "Edem", role = "Apprenti", createdAt = 1)
        team.saveMember(edem)
        team.retire(edem, LocalDate(2026, 12, 20), " Fin de contrat ")

        val retired = team.observeMembers().first().single()
        assertFalse(retired.active)
        assertEquals("Fin de contrat", retired.leftReason)
        assertEquals(LocalDate(2026, 12, 20), retired.leftOn)

        team.reinstate(retired)
        val back = team.observeMember("m1").first()!!
        assertTrue(back.active)
        assertNull(back.leftOn)
    }

    @Test
    fun startedTaskCannotBeDeletedOnlyArchived() = runTest {
        tasks.saveTask(task("t1", TaskStatus.InProgress))
        tasks.saveTask(task("t2", TaskStatus.Todo))
        assertFailsWith<IllegalArgumentException> { tasks.deleteTask(task("t1", TaskStatus.InProgress)) }

        tasks.deleteTask(task("t2", TaskStatus.Todo))
        tasks.write(tasks.archiveWrites(tasks.observeTasksForOrder("o1").first()))
        val left = tasks.observeTasksForMember("m1").first()
        assertEquals(listOf("t1"), left.map { it.id })
        assertTrue(left.single().archived)
    }

    @Test
    fun taskStatusAdvancesThenStops() {
        assertEquals(TaskStatus.InProgress, TaskStatus.Todo.next)
        assertEquals(TaskStatus.Done, TaskStatus.InProgress.next)
        assertNull(TaskStatus.Done.next)
        assertNull(TaskStatus.Cancelled.next)
    }

    @Test
    fun whatsappTextIsUrlEncoded() {
        assertEquals("Couture%20%E2%80%94%20d%C3%A9c.%0Aok", urlEncode("Couture — déc.\nok"))
    }
}
