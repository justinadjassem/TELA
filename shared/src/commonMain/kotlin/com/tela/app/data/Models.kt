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
)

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
    val createdAt: Long,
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
    /** Photo du tissu une fois envoyée en ligne ; null si aucune photo. */
    val photoUrl: String? = null,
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
    val note: String = "",
    val createdAt: Long,
) {
    val remainingToPay: Long get() = (price - advance).coerceAtLeast(0)
}

/** Commande de groupe (mariage, cérémonie, uniformes). Les membres sont les commandes qui portent son id. */
data class OrderGroup(
    val id: String,
    val name: String,
    /** Le client responsable, qui paie pour le groupe. */
    val payerClientId: String? = null,
    val deliveryDate: LocalDate? = null,
    val createdAt: Long,
)
