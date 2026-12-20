package com.tela.app.reminders

import com.tela.app.data.Apprenticeship
import com.tela.app.data.FeePayment
import com.tela.app.data.MemberKind
import com.tela.app.data.SalaryPayment
import com.tela.app.data.TeamMember
import kotlinx.datetime.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class RemindersTest {
    private val edem = TeamMember(id = "m1", name = "Edem", kind = MemberKind.Apprentice, createdAt = 1)
    private val contract = Apprenticeship(
        memberId = "m1",
        startDate = LocalDate(2025, 1, 6),
        durationMonths = 24,
        thanksMonths = 6,
        registrationFee = 20_000,
        registrationDue = LocalDate(2026, 12, 28),
        trainingFee = 100_000,
        trainingDue = LocalDate(2027, 3, 1),
        payments = listOf(FeePayment("p1", 15_000, LocalDate(2026, 12, 1))),
    )

    private fun keys(today: LocalDate, a: Apprenticeship = contract, members: List<TeamMember> = listOf(edem), salaries: List<SalaryPayment> = emptyList()) =
        Reminders.compute(today, members, listOf(a), salaries).map { it.key }

    @Test
    fun feesAreDetailedAndPaymentsGoToRegistrationFirst() {
        val statuses = contract.feeStatuses
        assertEquals(5_000, statuses[0].remaining) // inscription : 20 000 - 15 000
        assertEquals(100_000, statuses[1].remaining)
        assertEquals(105_000, contract.remaining)
        assertEquals(LocalDate(2027, 1, 6), contract.endDate)
        assertEquals(LocalDate(2027, 7, 6), contract.thanksEndDate)
    }

    @Test
    fun feeReminderStartsOneWeekBeforeDueDate() {
        assertTrue(keys(LocalDate(2026, 12, 20)).none { it.startsWith("fee-") }) // 8 jours avant
        assertTrue("fee-m1-Registration-2026-12-28-soon" in keys(LocalDate(2026, 12, 21))) // 7 jours avant
        assertTrue("fee-m1-Registration-2026-12-28-late" in keys(LocalDate(2026, 12, 29)))
        // Tout payé : plus de rappel.
        val paid = contract.copy(payments = listOf(FeePayment("p1", 120_000, LocalDate(2026, 12, 1))))
        assertTrue(keys(LocalDate(2026, 12, 21), paid).none { it.startsWith("fee-") })
    }

    @Test
    fun endOfApprenticeshipAndThanksPeriod() {
        assertTrue("end-m1-2027-01-06" in keys(LocalDate(2026, 12, 10)))
        assertTrue("thanks-m1-2027-07-06" in keys(LocalDate(2027, 6, 10)))
    }

    @Test
    fun salaryReminderAtMonthEndUntilPaid() {
        val koffi = TeamMember(id = "m2", name = "Koffi", kind = MemberKind.Collaborator, monthlySalary = 60_000, createdAt = 1)
        assertTrue(keys(LocalDate(2026, 12, 20), members = listOf(koffi)).isEmpty())
        assertEquals(listOf("salary-m2-2026-12"), keys(LocalDate(2026, 12, 29), members = listOf(koffi)))
        val paid = listOf(SalaryPayment("s1", "m2", "2026-12", 60_000, LocalDate(2026, 12, 29)))
        assertTrue(keys(LocalDate(2026, 12, 31), members = listOf(koffi), salaries = paid).isEmpty())
    }

    @Test
    fun retiredMembersGetNoReminder() {
        assertTrue(keys(LocalDate(2026, 12, 21), members = listOf(edem.copy(active = false))).isEmpty())
    }
}
