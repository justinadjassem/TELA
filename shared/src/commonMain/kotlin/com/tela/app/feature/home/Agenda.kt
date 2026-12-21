package com.tela.app.feature.home

import com.tela.app.data.Format
import com.tela.app.data.Order
import com.tela.app.data.OrderStatus
import com.tela.app.data.Task
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime

enum class AppointmentKind { Fitting, Delivery, Task }

/**
 * Un rendez-vous de l'agenda : essayage ou livraison d'une commande, ou tâche à rendre. [time] :
 * l'heure du rendez-vous, ou l'heure limite d'une tâche (« Avant 18:00 ») ; null : dans la journée.
 */
data class Appointment(
    val date: LocalDate,
    val time: LocalTime?,
    val kind: AppointmentKind,
    val orderId: String,
    val clientName: String,
    /** Modèle de la commande (« Kaftan en lainage »), ou intitulé de la tâche (« Ourlet »). */
    val title: String,
    /** N° de l'essayage quand la commande en a plusieurs (« 2ᵉ essayage »). */
    val fittingNumber: Int? = null,
    /** Reste à encaisser à la livraison (0 sans le droit « finances » ou si tout est payé). */
    val toCollect: Long = 0,
    /** Tâche : la commande concernée et sa livraison (« livrée demain »). */
    val orderTitle: String? = null,
    val orderDelivery: LocalDate? = null,
) {
    val isTask: Boolean get() = kind == AppointmentKind.Task
}

/** Une journée de l'agenda. */
data class AgendaDay(val date: LocalDate, val appointments: List<Appointment>)

object Agenda {
    /**
     * Rendez-vous des commandes en cours et tâches ouvertes entre [from] et [to] inclus. Dans
     * une journée : d'abord à l'heure, par heure (une tâche « Avant 18:00 » se range à 18:00),
     * puis ceux sans heure.
     */
    fun appointments(orders: List<Order>, tasks: List<Task>, from: LocalDate, to: LocalDate): List<Appointment> {
        val open = orders.filter { it.status != OrderStatus.Delivered }
        val byOrder = orders.associateBy { it.id }
        val items = buildList {
            open.forEach { order ->
                order.fittings.forEachIndexed { index, fitting ->
                    if (fitting.date in from..to) add(
                        Appointment(
                            fitting.date, fitting.time, AppointmentKind.Fitting, order.id, order.clientName, order.title,
                            fittingNumber = (index + 1).takeIf { order.fittings.size > 1 },
                        )
                    )
                }
                val delivery = order.deliveryDate
                if (delivery != null && delivery in from..to) add(
                    Appointment(delivery, order.deliveryTime, AppointmentKind.Delivery, order.id, order.clientName, order.title, toCollect = order.remainingToPay)
                )
            }
            tasks.filter { !it.archived && !it.status.closed }.forEach { task ->
                val due = task.dueDate ?: return@forEach
                if (due in from..to) {
                    val order = byOrder[task.orderId]
                    add(
                        Appointment(
                            due, task.dueTime, AppointmentKind.Task, task.orderId, task.clientName, task.title,
                            orderTitle = task.orderTitle, orderDelivery = order?.deliveryDate,
                        )
                    )
                }
            }
        }
        return items.sortedWith(compareBy<Appointment>({ it.date }, { it.time == null }, { it.time }, { it.kind.ordinal }))
    }

    /** Journées de [from] à [to] qui ont au moins un rendez-vous, plus [keep] même s'il est vide. */
    fun days(appointments: List<Appointment>, keep: LocalDate? = null): List<AgendaDay> {
        val byDay = appointments.groupBy { it.date }
        val dates = (byDay.keys + listOfNotNull(keep)).distinct().sorted()
        return dates.map { AgendaDay(it, byDay[it].orEmpty()) }
    }

    /** « 10:00 », « Avant 18:00 », ou « Dans la journée ». */
    fun timeLabel(a: Appointment): String = when {
        a.time == null -> "Dans la journée"
        a.isTask -> "Avant ${Format.time(a.time)}"
        else -> Format.time(a.time)
    }
}
