package com.tela.app.data

import kotlinx.datetime.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

class PromotionsTest {
    private fun apprentice(id: String, createdAt: Long = 1, active: Boolean = true) =
        TeamMember(id = id, name = id, kind = MemberKind.Apprentice, active = active, createdAt = createdAt)

    private fun signed(id: String, date: LocalDate) = Apprenticeship(memberId = id, signedOn = date)

    @Test
    fun firstRegisteredOfEachYearIsSenior() {
        val members = listOf(apprentice("koffi"), apprentice("kodjo"), apprentice("ama"), apprentice("esi", active = false))
        val contracts = listOf(
            signed("kodjo", LocalDate(2026, 3, 1)),
            signed("koffi", LocalDate(2026, 3, 2)),
            signed("ama", LocalDate(2027, 1, 10)),
            // Partie, mais arrivée la première en 2027 : le rang des autres ne bouge pas.
            signed("esi", LocalDate(2027, 1, 5)),
        )
        val result = Promotions.compute(members, contracts)
        assertEquals(Seniority(2026, 1), result["kodjo"])
        assertEquals(Seniority(2026, 2), result["koffi"])
        assertTrue(result.getValue("esi").isSenior)
        assertEquals(Seniority(2027, 2), result["ama"])
    }

    @Test
    fun usesStartDateThenAdditionAndIgnoresOthers() {
        val collaborator = TeamMember(id = "c", name = "c", kind = MemberKind.Collaborator, createdAt = 1)
        val contracts = listOf(
            Apprenticeship(memberId = "a", startDate = LocalDate(2026, 5, 1)),
            Apprenticeship(memberId = "b", startDate = LocalDate(2026, 5, 1)),
        )
        // Même jour : le premier ajouté dans l'équipe passe devant.
        val result = Promotions.compute(listOf(apprentice("b", createdAt = 20), apprentice("a", createdAt = 10), collaborator), contracts)
        assertEquals(1, result.getValue("a").rank)
        assertEquals(2, result.getValue("b").rank)
        assertNull(result["c"])
    }
}
