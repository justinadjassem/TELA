package com.tela.app.data

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class RoleNamesTest {
    private val roles = listOf(
        DefaultApprenticeRole,
        Role(id = "b", name = "Brodeur", kind = MemberKind.Collaborator, createdAt = 1),
    )

    @Test
    fun spellingVariantsAreDuplicates() {
        assertTrue(RoleNames.similar("apprenti", "Apprenti"))
        assertTrue(RoleNames.similar("  Aprenti ", "Apprenti"))
        assertTrue(RoleNames.similar("Apprentit", "Apprenti"))
        assertTrue(RoleNames.similar("Brodéur", "Brodeur"))
        assertEquals("apprenti", RoleNames.findSimilar("APPRENTI", roles)?.id)
    }

    @Test
    fun differentRolesAreAccepted() {
        assertFalse(RoleNames.similar("Couturier", "Coupeur"))
        assertFalse(RoleNames.similar("Chef", "Clef")) // mots courts : seuls les identiques sont refusés
        assertNull(RoleNames.findSimilar("Repasseur", roles))
        // Renommer un rôle en lui-même n'est pas un doublon.
        assertNull(RoleNames.findSimilar("Brodeur", roles, exceptId = "b"))
    }
}
