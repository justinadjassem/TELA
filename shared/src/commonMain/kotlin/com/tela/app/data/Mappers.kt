package com.tela.app.data

import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime

/**
 * Conversion entre le modèle et les documents enregistrés.
 *
 * Les documents ne contiennent que des types simples (texte, nombres, booléens, listes, tables) :
 * les dates sont des textes ISO (« 2026-10-17 ») et les horodatages des millisecondes.
 * La lecture tolère les champs absents, pour que d'anciens documents restent lisibles.
 */
internal object Mappers {
    fun workshopToMap(w: Workshop): Map<String, Any?> = mapOf(
        "ownerName" to w.ownerName,
        "phoneNumber" to w.phoneNumber,
        "createdAt" to w.createdAt,
        "measureEntryMode" to w.measureEntryMode.key,
        "unit" to w.unit.key,
        "padIncrements" to w.padIncrements.key,
    )

    fun workshopFromMap(data: Map<String, Any?>): Workshop {
        val unit = MeasureUnit.fromKey(data["unit"] as? String)
        return Workshop(
            ownerName = data.string("ownerName"),
            phoneNumber = data.string("phoneNumber"),
            createdAt = data.long("createdAt"),
            measureEntryMode = MeasureEntryMode.fromKey(data["measureEntryMode"] as? String),
            unit = unit,
            padIncrements = PadIncrements.fromKey(data["padIncrements"] as? String, unit),
        )
    }

    fun measurementToMap(m: MeasurementDefinition): Map<String, Any?> = mapOf(
        "name" to m.name,
        "shortName" to m.shortName,
        "zone" to m.zone.key,
        "position" to m.position.toLong(),
        "code" to m.code,
    )

    fun measurementFromMap(id: String, data: Map<String, Any?>) = MeasurementDefinition(
        id = id,
        name = data.string("name"),
        shortName = data.string("shortName").ifEmpty { data.string("name") },
        zone = BodyZone.fromKey(data["zone"] as? String),
        position = data.long("position").toInt(),
        // Ateliers créés avant l'ajout des codes : code proposé par défaut.
        code = data.string("code").ifEmpty { DefaultCatalog.suggestedCode(id, data.string("name")) },
    )

    fun templateToMap(t: Template): Map<String, Any?> = mapOf(
        "name" to t.name,
        "measurementIds" to t.measurementIds,
        "position" to t.position.toLong(),
    )

    fun templateFromMap(id: String, data: Map<String, Any?>) = Template(
        id = id,
        name = data.string("name"),
        measurementIds = data.stringList("measurementIds"),
        position = data.long("position").toInt(),
    )

    fun clientToMap(c: Client): Map<String, Any?> = mapOf(
        "name" to c.name,
        "phoneNumber" to c.phoneNumber,
        "note" to c.note,
        "measurements" to c.measurements,
        "measurementsUpdatedOn" to c.measurementsUpdatedOn?.toString(),
        "currentVersionId" to c.currentVersionId,
        "createdAt" to c.createdAt,
    )

    fun clientFromMap(id: String, data: Map<String, Any?>) = Client(
        id = id,
        name = data.string("name"),
        phoneNumber = data.string("phoneNumber"),
        note = data.string("note"),
        measurements = data.doubleMap("measurements"),
        measurementsUpdatedOn = data.date("measurementsUpdatedOn"),
        currentVersionId = data["currentVersionId"] as? String,
        createdAt = data.long("createdAt"),
    )

    fun versionToMap(v: MeasurementVersion): Map<String, Any?> = mapOf(
        "clientId" to v.clientId,
        "values" to v.values,
        "takenOn" to v.takenOn.toString(),
        "createdAt" to v.createdAt,
        "orderId" to v.orderId,
    )

    fun versionFromMap(id: String, data: Map<String, Any?>) = MeasurementVersion(
        id = id,
        clientId = data.string("clientId"),
        values = data.doubleMap("values"),
        takenOn = data.date("takenOn") ?: LocalDate(1970, 1, 1),
        createdAt = data.long("createdAt"),
        orderId = data["orderId"] as? String,
    )

    fun orderToMap(o: Order): Map<String, Any?> = mapOf(
        "clientId" to o.clientId,
        "clientName" to o.clientName,
        "title" to o.title,
        "templateId" to o.templateId,
        "fabric" to o.fabric?.let {
            mapOf("name" to it.name, "photo" to it.photo, "providedByClient" to it.providedByClient)
        },
        "measurements" to o.measurements,
        "adjustedMeasurementIds" to o.adjustedMeasurementIds.toList(),
        "status" to o.status.key,
        "fittings" to o.fittings.map { mapOf("date" to it.date.toString(), "time" to it.time?.toString()) },
        // Encore écrit pour les versions de l'app d'avant les essayages multiples.
        "fittingDate" to o.fittingDate?.toString(),
        "deliveryDate" to o.deliveryDate?.toString(),
        "deliveryTime" to o.deliveryTime?.toString(),
        // Prix, avance et versements : à part, dans « finances » (voir financeToMap).
        "groupId" to o.groupId,
        "groupRole" to o.groupRole,
        "measurementsValidated" to o.measurementsValidated,
        "note" to o.note,
        "createdAt" to o.createdAt,
    )

    fun orderFromMap(id: String, data: Map<String, Any?>) = Order(
        id = id,
        clientId = data.string("clientId"),
        clientName = data.string("clientName"),
        title = data.string("title"),
        templateId = data["templateId"] as? String,
        fabric = (data["fabric"] as? Map<*, *>)?.let { f ->
            Fabric(
                name = f["name"] as? String ?: "",
                photo = f["photo"] as? String,
                providedByClient = f["providedByClient"] as? Boolean ?: false,
            )
        },
        measurements = data.doubleMap("measurements"),
        adjustedMeasurementIds = data.stringList("adjustedMeasurementIds").toSet(),
        status = OrderStatus.fromKey(data["status"] as? String),
        fittings = fittingsFromMap(data),
        deliveryDate = data.date("deliveryDate"),
        deliveryTime = data.time("deliveryTime"),
        // Commandes enregistrées avant la séparation des finances : montants encore ici.
        price = data.long("price"),
        advance = data.long("advance"),
        payments = paymentsFromList(data["payments"]),
        groupId = data["groupId"] as? String,
        groupRole = data["groupRole"] as? String,
        measurementsValidated = data["measurementsValidated"] as? Boolean ?: false,
        note = data.string("note"),
        createdAt = data.long("createdAt"),
    )

    fun groupToMap(g: OrderGroup): Map<String, Any?> = mapOf(
        "name" to g.name,
        "payerClientId" to g.payerClientId,
        "deliveryDate" to g.deliveryDate?.toString(),
        "confirmed" to g.confirmed,
        "createdAt" to g.createdAt,
    )

    fun groupFromMap(id: String, data: Map<String, Any?>) = OrderGroup(
        id = id,
        name = data.string("name"),
        payerClientId = data["payerClientId"] as? String,
        deliveryDate = data.date("deliveryDate"),
        price = data.long("price"),
        advance = data.long("advance"),
        payments = paymentsFromList(data["payments"]),
        confirmed = data["confirmed"] as? Boolean ?: false,
        createdAt = data.long("createdAt"),
    )

    /** Montants d'une commande ou d'un groupe ([kind] : « order » ou « group »). */
    fun financeToMap(kind: String, price: Long, advance: Long, payments: List<Payment>): Map<String, Any?> = mapOf(
        "kind" to kind,
        "price" to price,
        "advance" to advance,
        "payments" to paymentsToList(payments),
    )

    fun financeFromMap(data: Map<String, Any?>) = Finance(
        price = data.long("price"),
        advance = data.long("advance"),
        payments = paymentsFromList(data["payments"]),
    )

    /** Vrai si le document porte encore des montants (enregistré avant la séparation). */
    fun hasLegacyFinance(data: Map<String, Any?>): Boolean =
        data.containsKey("price") || data.containsKey("advance") || data.containsKey("payments")

    fun staffToMap(memberId: String, name: String, permissions: Permissions): Map<String, Any?> = mapOf(
        "memberId" to memberId,
        "name" to name,
        "active" to true,
        "permissions" to mapOf(
            "clients" to permissions.clients,
            "measure" to permissions.measure,
            "orders" to permissions.orders,
            "tasks" to permissions.tasks,
            "finances" to permissions.finances,
        ),
    )

    fun permissionsFromMap(data: Map<String, Any?>): Permissions = Permissions.fromMap(data)

    fun memberToMap(m: TeamMember): Map<String, Any?> = mapOf(
        "name" to m.name,
        "phoneNumber" to m.phoneNumber,
        "roleId" to m.roleId,
        "role" to m.role,
        "active" to m.active,
        "leftOn" to m.leftOn?.toString(),
        "leftReason" to m.leftReason,
        "kind" to m.kind.key,
        "monthlySalary" to m.monthlySalary,
        "hiredOn" to m.hiredOn?.toString(),
        "createdAt" to m.createdAt,
    )

    fun memberFromMap(id: String, data: Map<String, Any?>) = TeamMember(
        id = id,
        name = data.string("name"),
        phoneNumber = data.string("phoneNumber"),
        roleId = data["roleId"] as? String,
        role = data.string("role"),
        active = data["active"] as? Boolean ?: true,
        leftOn = data.date("leftOn"),
        leftReason = data.string("leftReason"),
        kind = MemberKind.fromKey(data["kind"] as? String),
        monthlySalary = data.long("monthlySalary"),
        hiredOn = data.date("hiredOn"),
        createdAt = data.long("createdAt"),
    )

    fun taskToMap(t: Task): Map<String, Any?> = mapOf(
        "orderId" to t.orderId,
        "orderTitle" to t.orderTitle,
        "clientName" to t.clientName,
        "title" to t.title,
        "assigneeId" to t.assigneeId,
        "dueDate" to t.dueDate?.toString(),
        "dueTime" to t.dueTime?.toString(),
        "status" to t.status.key,
        "note" to t.note,
        "cancelReason" to t.cancelReason,
        "archived" to t.archived,
        "createdAt" to t.createdAt,
    )

    fun taskFromMap(id: String, data: Map<String, Any?>) = Task(
        id = id,
        orderId = data.string("orderId"),
        orderTitle = data.string("orderTitle"),
        clientName = data.string("clientName"),
        title = data.string("title"),
        assigneeId = data["assigneeId"] as? String,
        dueDate = data.date("dueDate"),
        dueTime = data.time("dueTime"),
        status = TaskStatus.fromKey(data["status"] as? String),
        note = data.string("note"),
        cancelReason = data.string("cancelReason"),
        archived = data["archived"] as? Boolean ?: false,
        createdAt = data.long("createdAt"),
    )

    fun apprenticeshipToMap(a: Apprenticeship): Map<String, Any?> = mapOf(
        "signedOn" to a.signedOn?.toString(),
        "startDate" to a.startDate?.toString(),
        "durationMonths" to a.durationMonths.toLong(),
        "extendedEndDate" to a.extendedEndDate?.toString(),
        "conditions" to a.conditions,
        "guardianName" to a.guardianName,
        "guardianPhone" to a.guardianPhone,
        "guardianRelation" to a.guardianRelation,
        "thanksMonths" to a.thanksMonths.toLong(),
        "examDate" to a.examDate?.toString(),
        "examResult" to a.examResult.key,
        "documents" to a.documents.map {
            mapOf("id" to it.id, "name" to it.name, "received" to it.received, "receivedOn" to it.receivedOn?.toString(), "photo" to it.photo)
        },
        "registrationFee" to a.registrationFee,
        "registrationDue" to a.registrationDue?.toString(),
        "trainingFee" to a.trainingFee,
        "trainingDue" to a.trainingDue?.toString(),
        "payments" to paymentsToList(a.payments),
    )

    @Suppress("UNCHECKED_CAST")
    fun apprenticeshipFromMap(memberId: String, data: Map<String, Any?>) = Apprenticeship(
        memberId = memberId,
        signedOn = data.date("signedOn"),
        startDate = data.date("startDate"),
        durationMonths = data.long("durationMonths").toInt(),
        extendedEndDate = data.date("extendedEndDate"),
        conditions = data.string("conditions"),
        guardianName = data.string("guardianName"),
        guardianPhone = data.string("guardianPhone"),
        guardianRelation = data.string("guardianRelation"),
        thanksMonths = data.long("thanksMonths").toInt(),
        examDate = data.date("examDate"),
        examResult = ExamResult.fromKey(data["examResult"] as? String),
        documents = (data["documents"] as? List<*>).orEmpty().mapNotNull { it as? Map<String, Any?> }.map {
            ApprenticeDocument(
                id = it.string("id"),
                name = it.string("name"),
                received = it["received"] as? Boolean ?: false,
                receivedOn = it.date("receivedOn"),
                photo = it["photo"] as? String,
            )
        },
        registrationFee = data.long("registrationFee"),
        registrationDue = data.date("registrationDue"),
        trainingFee = data.long("trainingFee"),
        trainingDue = data.date("trainingDue"),
        payments = paymentsFromList(data["payments"]),
    )

    fun salaryToMap(p: SalaryPayment): Map<String, Any?> = mapOf(
        "memberId" to p.memberId,
        "month" to p.month,
        "amount" to p.amount,
        "paidOn" to p.paidOn.toString(),
    )

    fun salaryFromMap(id: String, data: Map<String, Any?>) = SalaryPayment(
        id = id,
        memberId = data.string("memberId"),
        month = data.string("month"),
        amount = data.long("amount"),
        paidOn = data.date("paidOn") ?: LocalDate(1970, 1, 1),
    )

    fun roleToMap(r: Role): Map<String, Any?> = mapOf(
        "name" to r.name,
        "kind" to r.kind.key,
        "active" to r.active,
        "createdAt" to r.createdAt,
    )

    fun roleFromMap(id: String, data: Map<String, Any?>) = Role(
        id = id,
        name = data.string("name"),
        kind = MemberKind.fromKey(data["kind"] as? String),
        active = data["active"] as? Boolean ?: true,
        createdAt = data.long("createdAt"),
    )

    private fun paymentsToList(payments: List<Payment>): List<Map<String, Any?>> = payments.map {
        mapOf("id" to it.id, "amount" to it.amount, "paidOn" to it.paidOn.toString(), "note" to it.note)
    }

    @Suppress("UNCHECKED_CAST")
    private fun paymentsFromList(value: Any?): List<Payment> =
        (value as? List<*>).orEmpty().mapNotNull { it as? Map<String, Any?> }.mapNotNull {
            val paidOn = it.date("paidOn") ?: return@mapNotNull null
            Payment(id = it.string("id"), amount = it.long("amount"), paidOn = paidOn, note = it.string("note"))
        }

    private fun Map<String, Any?>.string(key: String): String = this[key] as? String ?: ""

    private fun Map<String, Any?>.long(key: String): Long = (this[key] as? Number)?.toLong() ?: 0L

    /** Essayages ; une commande d'avant les essayages multiples n'a qu'une « fittingDate ». */
    private fun fittingsFromMap(data: Map<String, Any?>): List<Fitting> {
        val list = (data["fittings"] as? List<*>)?.mapNotNull { item ->
            val m = item as? Map<*, *> ?: return@mapNotNull null
            val date = (m["date"] as? String)?.let { runCatching { LocalDate.parse(it) }.getOrNull() } ?: return@mapNotNull null
            Fitting(date, (m["time"] as? String)?.let { runCatching { LocalTime.parse(it) }.getOrNull() })
        }
        return (list ?: listOfNotNull(data.date("fittingDate")?.let { Fitting(it) })).sortedBy { it.date }
    }

    private fun Map<String, Any?>.time(key: String): LocalTime? =
        (this[key] as? String)?.let { runCatching { LocalTime.parse(it) }.getOrNull() }

    private fun Map<String, Any?>.date(key: String): LocalDate? =
        (this[key] as? String)?.let { runCatching { LocalDate.parse(it) }.getOrNull() }

    private fun Map<String, Any?>.stringList(key: String): List<String> =
        (this[key] as? List<*>)?.filterIsInstance<String>() ?: emptyList()

    private fun Map<String, Any?>.doubleMap(key: String): Map<String, Double> =
        (this[key] as? Map<*, *>)
            ?.mapNotNull { (k, v) -> if (k is String && v is Number) k to v.toDouble() else null }
            ?.toMap()
            ?: emptyMap()
}
