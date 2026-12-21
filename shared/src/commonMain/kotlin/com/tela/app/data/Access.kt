package com.tela.app.data

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

/** Droits qu'un patron accorde à une personne de son équipe, un par un. */
data class Permissions(
    /** Voir les clients et leurs mesures. */
    val clients: Boolean = false,
    /** Prendre ou corriger des mesures. */
    val measure: Boolean = false,
    /** Créer des commandes (et les clients qui vont avec), faire avancer leur statut. */
    val orders: Boolean = false,
    /** Faire avancer ses propres tâches. */
    val tasks: Boolean = false,
    /** Voir les prix, avances, versements et le reste à encaisser ; encaisser. */
    val finances: Boolean = false,
) {
    val seeClients: Boolean get() = clients || measure || orders

    companion object {
        val All = Permissions(clients = true, measure = true, orders = true, tasks = true, finances = true)
        /** Droits lus dans `staff/{numéro}` (champ « permissions »). */
        fun fromMap(data: Map<String, Any?>): Permissions {
            val p = data["permissions"] as? Map<*, *> ?: emptyMap<String, Any?>()
            fun flag(key: String) = p[key] as? Boolean ?: false
            return Permissions(flag("clients"), flag("measure"), flag("orders"), flag("tasks"), flag("finances"))
        }
    }
}

/** Qui est connecté, et à quel atelier. */
sealed interface Access {
    val workshopId: String?
    val permissions: Permissions

    /** Pas encore connu (lecture du rattachement en cours) ou personne de connecté. */
    data object Unknown : Access {
        override val workshopId: String? = null
        override val permissions = Permissions()
    }

    /** Le patron, dans son propre atelier : tous les droits. */
    data class Owner(override val workshopId: String) : Access {
        override val permissions = Permissions.All
    }

    /** Une personne de l'équipe, dans l'atelier de son patron. */
    data class Staff(
        override val workshopId: String,
        val memberId: String,
        val name: String,
        override val permissions: Permissions,
    ) : Access

    /** Accès retiré par le patron : plus rien n'est lisible. */
    data class Revoked(val formerWorkshopId: String) : Access {
        override val workshopId: String? = null
        override val permissions = Permissions()
    }
}

/**
 * Accès de la personne connectée, tenu à jour par l'app. État Compose : les écrans se
 * redessinent d'eux-mêmes quand le patron change un droit.
 */
object Session {
    var access: Access by mutableStateOf(Access.Unknown)

    val isOwner: Boolean get() = access is Access.Owner
    val permissions: Permissions get() = access.permissions

    /** Montants lisibles et modifiables : le patron, ou une personne qui en a le droit. */
    val finances: Boolean get() = access !is Access.Staff || access.permissions.finances

    /** La personne de l'équipe connectée, ou null pour le patron. */
    val staffMemberId: String? get() = (access as? Access.Staff)?.memberId
}
