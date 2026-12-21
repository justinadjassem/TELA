package com.tela.app.data

import kotlinx.datetime.DatePeriod
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime
import kotlinx.datetime.plus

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
    /** Unité des mesures (réglage « Unité »). */
    val unit: MeasureUnit = MeasureUnit.Centimeter,
    /** Boutons « − / + » de la prise de mesures (réglage « Incréments du pavé »). */
    val padIncrements: PadIncrements = PadIncrements.HalfAndOne,
)

/** Unité d'affichage et de saisie des mesures. Les mesures restent enregistrées en centimètres. */
enum class MeasureUnit(val key: String) {
    Centimeter("cm"),
    Inch("in");

    companion object {
        fun fromKey(key: String?): MeasureUnit = entries.firstOrNull { it.key == key } ?: Centimeter
    }
}

/**
 * Pas des boutons d'incrément de la prise de mesures, dans l'unité de l'atelier : petit pas
 * et grand pas.
 */
enum class PadIncrements(val key: String, val unit: MeasureUnit, val small: Double, val large: Double) {
    HalfAndOne("0.5-1", MeasureUnit.Centimeter, 0.5, 1.0),
    OneAndTwo("1-2", MeasureUnit.Centimeter, 1.0, 2.0),
    TenthAndHalf("0.1-0.5", MeasureUnit.Centimeter, 0.1, 0.5),
    QuarterAndHalfInch("in-0.25-0.5", MeasureUnit.Inch, 0.25, 0.5),
    EighthAndQuarterInch("in-0.125-0.25", MeasureUnit.Inch, 0.125, 0.25),
    HalfAndOneInch("in-0.5-1", MeasureUnit.Inch, 0.5, 1.0);

    companion object {
        fun defaultFor(unit: MeasureUnit): PadIncrements =
            if (unit == MeasureUnit.Inch) QuarterAndHalfInch else HalfAndOne

        /** Le réglage enregistré, ou celui par défaut s'il ne correspond pas à l'unité. */
        fun fromKey(key: String?, unit: MeasureUnit = MeasureUnit.Centimeter): PadIncrements =
            entries.firstOrNull { it.key == key && it.unit == unit } ?: defaultFor(unit)
    }
}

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
) {
    /** Partie du corps, sous un nom lisible depuis Swift (« zone » y est réservé). */
    val bodyZone: BodyZone get() = zone
}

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
    /** Essayages prévus, par date (le 2ᵉ essayage est le deuxième de la liste). */
    val fittings: List<Fitting> = emptyList(),
    val deliveryDate: LocalDate? = null,
    /** Heure de la livraison, facultative (« Dans la journée » sans heure). */
    val deliveryTime: LocalTime? = null,
    val price: Long = 0,
    val advance: Long = 0,
    val groupId: String? = null,
    /** Rôle dans le groupe, par exemple « Témoin ». */
    val groupRole: String? = null,
    /** Mesures vérifiées par le tailleur (« Validé » dans une commande de groupe). */
    val measurementsValidated: Boolean = false,
    /** Versements encaissés après l'avance (le reste à payer, en une ou plusieurs fois). */
    val payments: List<Payment> = emptyList(),
    val note: String = "",
    val createdAt: Long,
) {
    val paid: Long get() = advance + payments.sumOf { it.amount }
    val remainingToPay: Long get() = (price - paid).coerceAtLeast(0)

    /** Dernier essayage prévu, pour les écrans qui n'en montrent qu'un. */
    val fittingDate: LocalDate? get() = fittings.lastOrNull()?.date
}

/** Un essayage : sa date et, si on la connaît, son heure. */
data class Fitting(val date: LocalDate, val time: LocalTime? = null)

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
    /** Versements du responsable après l'avance. */
    val payments: List<Payment> = emptyList(),
    val createdAt: Long,
) {
    val paid: Long get() = advance + payments.sumOf { it.amount }
    val remainingToPay: Long get() = (price - paid).coerceAtLeast(0)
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
    /** Rôle choisi dans la liste de l'atelier (voir [Role]) ; son nom et son type sont recopiés ici. */
    val roleId: String? = null,
    /** Nom du rôle (« Apprenti », « Brodeur »…), recopié pour l'affichage. */
    val role: String = "",
    val active: Boolean = true,
    val leftOn: LocalDate? = null,
    val leftReason: String = "",
    /** Type du rôle : apprenti (fiche d'apprentissage), collaborateur salarié, ou autre. */
    val kind: MemberKind = MemberKind.Other,
    /** Collaborateur : salaire versé chaque fin de mois, en francs CFA. */
    val monthlySalary: Long = 0,
    /** Date de recrutement comme collaborateur. */
    val hiredOn: LocalDate? = null,
    val createdAt: Long,
)

/**
 * Rôle de l'équipe, choisi dans une liste gérée par le tailleur (pas de saisie libre, pour éviter
 * « Apprenti » / « Aprenti » / « Apprentit »). Son type décide de ce que la fiche affiche.
 * Jamais effacé : un rôle retiré ne se propose plus, mais reste sur les fiches qui l'ont.
 */
data class Role(
    val id: String,
    val name: String,
    val kind: MemberKind,
    val active: Boolean = true,
    val createdAt: Long,
)

/** Rôle créé d'office pour chaque atelier. */
val DefaultApprenticeRole = Role(id = "apprenti", name = "Apprenti", kind = MemberKind.Apprentice, createdAt = 0)

/** Type d'un rôle. */
enum class MemberKind(val key: String) {
    Apprentice("apprentice"),
    Collaborator("collaborator"),
    Other("other");

    companion object {
        fun fromKey(key: String?): MemberKind = entries.firstOrNull { it.key == key } ?: Other
    }
}

enum class ExamResult(val key: String) {
    Pending("pending"),
    Passed("passed"),
    Failed("failed");

    companion object {
        fun fromKey(key: String?): ExamResult = entries.firstOrNull { it.key == key } ?: Pending
    }
}

/** Document demandé à l'apprenti ; la photo reste sur le téléphone (voir PhotoStore). */
data class ApprenticeDocument(
    val id: String,
    val name: String,
    val received: Boolean = false,
    val receivedOn: LocalDate? = null,
    val photo: String? = null,
)

/** Montants d'une commande ou d'un groupe, rangés à part pour être cachés à l'équipe. */
data class Finance(val price: Long = 0, val advance: Long = 0, val payments: List<Payment> = emptyList())

fun Order.withFinance(f: Finance?): Order = if (f == null) this else copy(price = f.price, advance = f.advance, payments = f.payments)

fun OrderGroup.withFinance(f: Finance?): OrderGroup = if (f == null) this else copy(price = f.price, advance = f.advance, payments = f.payments)

/** Versement : reste d'une commande encaissé, frais d'un apprenti (acompte puis suivants)… */
data class Payment(val id: String, val amount: Long, val paidOn: LocalDate, val note: String = "")

/** Versement de l'apprenti : même forme qu'un versement de commande. */
typealias FeePayment = Payment

/** Un poste de frais : inscription ou frais d'apprentissage, avec son échéance. */
enum class FeeItem { Registration, Training }

data class FeeStatus(val item: FeeItem, val amount: Long, val paid: Long, val dueDate: LocalDate?) {
    val remaining: Long get() = (amount - paid).coerceAtLeast(0)
}

/**
 * Contrat d'apprentissage d'un membre de l'équipe (identifiant = celui du membre). Durées en
 * mois, convenues entre les parties à la signature.
 */
data class Apprenticeship(
    val memberId: String,
    val signedOn: LocalDate? = null,
    val startDate: LocalDate? = null,
    val durationMonths: Int = 0,
    /** Fin repoussée si les parties prolongent ; sinon la fin découle de la durée. */
    val extendedEndDate: LocalDate? = null,
    val conditions: String = "",
    val guardianName: String = "",
    val guardianPhone: String = "",
    val guardianRelation: String = "",
    /** Période de remerciement due au formateur après l'apprentissage, fixée au contrat. */
    val thanksMonths: Int = 0,
    val examDate: LocalDate? = null,
    val examResult: ExamResult = ExamResult.Pending,
    val documents: List<ApprenticeDocument> = emptyList(),
    val registrationFee: Long = 0,
    val registrationDue: LocalDate? = null,
    val trainingFee: Long = 0,
    val trainingDue: LocalDate? = null,
    val payments: List<FeePayment> = emptyList(),
) {
    val endDate: LocalDate?
        get() = extendedEndDate ?: startDate?.plus(DatePeriod(months = durationMonths))?.takeIf { durationMonths > 0 }

    val thanksEndDate: LocalDate?
        get() = endDate?.takeIf { thanksMonths > 0 }?.plus(DatePeriod(months = thanksMonths))

    val totalFees: Long get() = registrationFee + trainingFee
    val totalPaid: Long get() = payments.sumOf { it.amount }
    val remaining: Long get() = (totalFees - totalPaid).coerceAtLeast(0)
    val fullyPaid: Boolean get() = totalFees > 0 && remaining == 0L

    /** Versements affectés à l'inscription d'abord, puis aux frais d'apprentissage. */
    val feeStatuses: List<FeeStatus>
        get() {
            val toRegistration = totalPaid.coerceAtMost(registrationFee)
            val toTraining = (totalPaid - toRegistration).coerceAtMost(trainingFee)
            return listOf(
                FeeStatus(FeeItem.Registration, registrationFee, toRegistration, registrationDue),
                FeeStatus(FeeItem.Training, trainingFee, toTraining, trainingDue),
            ).filter { it.amount > 0 }
        }
}

/** Salaire mensuel versé à un collaborateur ; [month] au format « 2026-12 ». */
data class SalaryPayment(val id: String, val memberId: String, val month: String, val amount: Long, val paidOn: LocalDate)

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
    /** Heure limite, facultative (« Avant 18:00 »). */
    val dueTime: LocalTime? = null,
    val status: TaskStatus = TaskStatus.Todo,
    val note: String = "",
    val cancelReason: String = "",
    val archived: Boolean = false,
    val createdAt: Long,
)
