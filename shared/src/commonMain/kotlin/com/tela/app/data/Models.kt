package com.tela.app.data

import kotlinx.datetime.LocalDate

/**
 * Modèle de données de TELA.
 *
 * Les mesures sont en centimètres ; les montants en francs CFA, sans décimales.
 * Toutes les données d'un atelier sont rangées sous son compte (voir [com.tela.app.data.store.DocumentStore]).
 */

/** L'atelier, c'est-à-dire le compte du couturier. */
data class Workshop(
    val ownerName: String,
    val phoneNumber: String,
    val createdAt: Long,
    /** Affichage préféré pour la prise de mesures pendant une commande. */
    val measureEntryMode: MeasureEntryMode = MeasureEntryMode.OneByOne,
)

/** Prise de mesures : une mesure à la fois (roue et pavé), ou toutes sur un écran. */
enum class MeasureEntryMode(val key: String) {
    OneByOne("one"),
    All("all");

    companion object {
        fun fromKey(key: String?): MeasureEntryMode = entries.firstOrNull { it.key == key } ?: OneByOne
    }
}

enum class BodyZone(val key: String) {
    Upper("upper"),
    Lower("lower");

    companion object {
        fun fromKey(key: String?): BodyZone = entries.firstOrNull { it.key == key } ?: Upper
    }
}

/** Une mesure du catalogue de l'atelier (« Tour de poitrine »). */
data class MeasurementDefinition(
    val id: String,
    val name: String,
    /** Libellé court des cellules de mesure (« Poitrine »). */
    val shortName: String,
    val zone: BodyZone,
    val position: Int,
    /** Code court choisi par le tailleur (« TP » pour Tour de poitrine). */
    val code: String = "",
)

/** Gabarit : la liste des mesures à prendre pour un type de vêtement (« Kaftan »). */
data class Template(
    val id: String,
    val name: String,
    val measurementIds: List<String>,
    val position: Int,
)

data class Client(
    val id: String,
    val name: String,
    /** Format international, par exemple +22890000000. Vide si inconnu. */
    val phoneNumber: String = "",
    val note: String = "",
    /** Mesures de référence, par identifiant de mesure. */
    val measurements: Map<String, Double> = emptyMap(),
    val measurementsUpdatedOn: LocalDate? = null,
    /** Version de mesures dont [measurements] est la copie ; null tant qu'aucune version n'existe. */
    val currentVersionId: String? = null,
    val createdAt: Long,
)

/**
 * Version des mesures d'un client. Les mesures ne sont jamais écrasées : chaque mise à jour
 * ajoute une version (copie complète des valeurs), et la fiche client affiche la dernière.
 */
data class MeasurementVersion(
    val id: String,
    val clientId: String,
    /** Toutes les mesures de référence du client à cette date, par identifiant de mesure. */
    val values: Map<String, Double>,
    val takenOn: LocalDate,
    val createdAt: Long,
    /** Commande au cours de laquelle les mesures ont été prises, le cas échéant. */
    val orderId: String? = null,
)

/** Les cinq étapes de statut de l'écran « Détail commande ». */
enum class OrderStatus(val key: String) {
    Todo("todo"),
    InProgress("in_progress"),
    Fitting("fitting"),
    Ready("ready"),
    Delivered("delivered");

    val next: OrderStatus? get() = entries.getOrNull(ordinal + 1)

    companion object {
        fun fromKey(key: String?): OrderStatus = entries.firstOrNull { it.key == key } ?: Todo
    }
}

data class Fabric(
    val name: String,
    /** Photo du tissu, enregistrée sur le téléphone (voir PhotoStore) ; null si aucune photo. */
    val photo: String? = null,
    /** Vrai si le client a apporté son propre tissu. */
    val providedByClient: Boolean = false,
)

data class Order(
    val id: String,
    val clientId: String,
    /** Recopié depuis la fiche client pour afficher les listes sans lecture supplémentaire. */
    val clientName: String,
    /** Intitulé affiché, par exemple « Kaftan en lainage ». */
    val title: String,
    val templateId: String? = null,
    val fabric: Fabric? = null,
    /** Mesures utilisées pour cette commande ; peuvent différer de la fiche client. */
    val measurements: Map<String, Double> = emptyMap(),
    /** Mesures ajustées pour cette commande seulement (écran 14). */
    val adjustedMeasurementIds: Set<String> = emptySet(),
    val status: OrderStatus = OrderStatus.Todo,
    val fittingDate: LocalDate? = null,
    val deliveryDate: LocalDate? = null,
    val price: Long = 0,
    val advance: Long = 0,
    val groupId: String? = null,
    /** Rôle dans le groupe, par exemple « Témoin ». */
    val groupRole: String? = null,
    /** Mesures vérifiées par le tailleur (« Validé » dans une commande de groupe). */
    val measurementsValidated: Boolean = false,
    val note: String = "",
    val createdAt: Long,
) {
    val remainingToPay: Long get() = (price - advance).coerceAtLeast(0)
}

/** Où en est un membre de groupe (écran 17). */
enum class MemberStatus { Waiting, Measured, Validated }

val Order.memberStatus: MemberStatus
    get() = when {
        measurementsValidated -> MemberStatus.Validated
        measurements.isNotEmpty() -> MemberStatus.Measured
        else -> MemberStatus.Waiting
    }

/** Commande de groupe (mariage, cérémonie, uniformes). Les membres sont les commandes qui portent son id. */
data class OrderGroup(
    val id: String,
    val name: String,
    /** Le client responsable, qui paie pour le groupe. */
    val payerClientId: String? = null,
    val deliveryDate: LocalDate? = null,
    /** Prix global du groupe et avance versée par le responsable (les membres n'ont pas de prix). */
    val price: Long = 0,
    val advance: Long = 0,
    /** Vrai une fois « Valider le groupe » fait (prix saisi). */
    val confirmed: Boolean = false,
    val createdAt: Long,
) {
    val remainingToPay: Long get() = (price - advance).coerceAtLeast(0)
}

/**
 * Membre de l'équipe (apprenti, collaborateur). Jamais effacé : retiré, il devient « ancien
 * membre » ([active] faux) et garde son historique ; il peut être réintégré.
 */
data class TeamMember(
    val id: String,
    val name: String,
    /** Format international, par exemple +22890000000. Vide si inconnu. */
    val phoneNumber: String = "",
    /** « Apprenti », « Brodeur »… */
    val role: String = "",
    val active: Boolean = true,
    val leftOn: LocalDate? = null,
    val leftReason: String = "",
    val createdAt: Long,
)

enum class TaskStatus(val key: String) {
    Todo("todo"),
    InProgress("in_progress"),
    Done("done"),
    Cancelled("cancelled");

    /** Étape suivante quand on touche le statut ; une tâche faite ou annulée n'avance plus. */
    val next: TaskStatus?
        get() = when (this) {
            Todo -> InProgress
            InProgress -> Done
            Done, Cancelled -> null
        }

    val closed: Boolean get() = this == Done || this == Cancelled

    companion object {
        fun fromKey(key: String?): TaskStatus = entries.firstOrNull { it.key == key } ?: Todo
    }
}

/**
 * Tâche d'une commande confiée à un membre de l'équipe (coupe, couture…). Jamais effacée une fois
 * commencée : on l'annule ou on l'archive. Le titre de la commande et le nom du client sont
 * recopiés pour afficher « mes tâches » sans relire les commandes.
 */
data class Task(
    val id: String,
    val orderId: String,
    val orderTitle: String,
    val clientName: String,
    val title: String,
    val assigneeId: String? = null,
    val dueDate: LocalDate? = null,
    val status: TaskStatus = TaskStatus.Todo,
    val note: String = "",
    val cancelReason: String = "",
    val archived: Boolean = false,
    val createdAt: Long,
)
