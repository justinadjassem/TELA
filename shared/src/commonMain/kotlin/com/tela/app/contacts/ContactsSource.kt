package com.tela.app.contacts

/** Un contact du carnet du téléphone ; [phoneNumber] au format international si possible. */
data class PhoneContact(val name: String, val phoneNumber: String)

/** Accès au carnet de contacts du téléphone (écran 21). */
interface ContactsSource {
    /** Faux si la plateforme ne sait pas (encore) lire les contacts : l'import est alors masqué. */
    val available: Boolean

    /** Demande l'autorisation si besoin ; vrai si l'app peut lire les contacts. */
    suspend fun requestAccess(): Boolean

    /** Contacts ayant au moins un numéro, triés par nom ; un contact à plusieurs numéros apparaît une fois par numéro. */
    suspend fun loadContacts(): List<PhoneContact>
}

/** Pas d'accès aux contacts (iOS en attendant l'étape 11, tests). */
class NoContactsSource : ContactsSource {
    override val available: Boolean = false
    override suspend fun requestAccess(): Boolean = false
    override suspend fun loadContacts(): List<PhoneContact> = emptyList()
}
