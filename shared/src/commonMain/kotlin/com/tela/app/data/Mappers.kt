package com.tela.app.data

import kotlinx.datetime.LocalDate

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
    )

    fun workshopFromMap(data: Map<String, Any?>) = Workshop(
        ownerName = data.string("ownerName"),
        phoneNumber = data.string("phoneNumber"),
        createdAt = data.long("createdAt"),
        measureEntryMode = MeasureEntryMode.fromKey(data["measureEntryMode"] as? String),
    )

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
        "fittingDate" to o.fittingDate?.toString(),
        "deliveryDate" to o.deliveryDate?.toString(),
        "price" to o.price,
        "advance" to o.advance,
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
        fittingDate = data.date("fittingDate"),
        deliveryDate = data.date("deliveryDate"),
        price = data.long("price"),
        advance = data.long("advance"),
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
        "price" to g.price,
        "advance" to g.advance,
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
        confirmed = data["confirmed"] as? Boolean ?: false,
        createdAt = data.long("createdAt"),
    )

    fun memberToMap(m: TeamMember): Map<String, Any?> = mapOf(
        "name" to m.name,
        "phoneNumber" to m.phoneNumber,
        "role" to m.role,
        "active" to m.active,
        "leftOn" to m.leftOn?.toString(),
        "leftReason" to m.leftReason,
        "createdAt" to m.createdAt,
    )

    fun memberFromMap(id: String, data: Map<String, Any?>) = TeamMember(
        id = id,
        name = data.string("name"),
        phoneNumber = data.string("phoneNumber"),
        role = data.string("role"),
        active = data["active"] as? Boolean ?: true,
        leftOn = data.date("leftOn"),
        leftReason = data.string("leftReason"),
        createdAt = data.long("createdAt"),
    )

    fun taskToMap(t: Task): Map<String, Any?> = mapOf(
        "orderId" to t.orderId,
        "orderTitle" to t.orderTitle,
        "clientName" to t.clientName,
        "title" to t.title,
        "assigneeId" to t.assigneeId,
        "dueDate" to t.dueDate?.toString(),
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
        status = TaskStatus.fromKey(data["status"] as? String),
        note = data.string("note"),
        cancelReason = data.string("cancelReason"),
        archived = data["archived"] as? Boolean ?: false,
        createdAt = data.long("createdAt"),
    )

    private fun Map<String, Any?>.string(key: String): String = this[key] as? String ?: ""

    private fun Map<String, Any?>.long(key: String): Long = (this[key] as? Number)?.toLong() ?: 0L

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
