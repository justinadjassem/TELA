package com.tela.app.feature.home

import com.tela.app.data.Apprenticeship
import com.tela.app.data.Client
import com.tela.app.data.Order
import com.tela.app.data.OrderGroup
import com.tela.app.data.OrderStatus
import com.tela.app.data.SalaryPayment
import com.tela.app.data.Task
import com.tela.app.data.TeamMember
import com.tela.app.reminders.Reminder
import com.tela.app.reminders.Reminders
import kotlinx.datetime.DatePeriod
import kotlinx.datetime.LocalDate
import kotlinx.datetime.daysUntil
import kotlinx.datetime.plus

/** Ce qui se passe un jour donné (frise « Cette semaine »). */
data class DayLoad(val date: LocalDate, val deliveries: Int, val fittings: Int)

/** Rendez-vous du jour : livraison ou essayage d'une commande. */
data class TodayItem(val order: Order, val isDelivery: Boolean)

/**
 * Ce qu'on doit au tailleur : qui ([debtor]), pour quoi ([subject]), combien il reste, et où en
 * est la commande. Une commande simple ([orderId]) ou une commande de groupe ([groupId]).
 */
data class Debt(
    val debtor: String,
    val subject: String,
    val remaining: Long,
    val delivered: Boolean,
    val deliveryDate: LocalDate?,
    val orderId: String? = null,
    val groupId: String? = null,
)

/** Point « À surveiller » de l'accueil, avec ce qu'il ouvre. */
sealed interface HomeAlert {
    data class LateOrder(val order: Order, val daysLate: Int) : HomeAlert
    data class UnpaidDelivered(val order: Order) : HomeAlert
    data class LateTask(val task: Task, val assignee: String?) : HomeAlert
    data class Team(val reminder: Reminder) : HomeAlert
}

data class HomeSummary(
    val today: LocalDate,
    val firstName: String,
    val deliveriesToday: Int,
    val fittingsToday: Int,
    val tasksDueToday: List<Task>,
    val week: List<DayLoad>,
    val alerts: List<HomeAlert>,
    val todayItems: List<TodayItem>,
    /** Détail du reste à encaisser : livrées d'abord (l'argent est dû), puis par date de livraison. */
    val debts: List<Debt>,
) {
    val toCollect: Long get() = debts.sumOf { it.remaining }

    companion object {
        /**
         * Résumé de l'accueil. Les commandes livrées ne comptent ni dans les rendez-vous ni dans
         * les retards ; leur reste à payer, lui, reste à encaisser.
         */
        fun compute(
            today: LocalDate,
            ownerName: String,
            orders: List<Order>,
            groups: List<OrderGroup>,
            tasks: List<Task>,
            members: List<TeamMember>,
            apprenticeships: List<Apprenticeship>,
            salaries: List<SalaryPayment>,
            /** Tous les clients : le responsable d'un groupe n'a pas forcément de commande à son nom. */
            clients: List<Client> = emptyList(),
        ): HomeSummary {
            val open = orders.filter { it.status != OrderStatus.Delivered }
            // Les 7 prochains jours à partir d'aujourd'hui : une semaine calendaire montrerait
            // surtout du passé en fin de semaine.
            val week = (0 until 7).map { i ->
                val day = today.plus(DatePeriod(days = i))
                DayLoad(day, open.count { it.deliveryDate == day }, open.count { it.fittingDate == day })
            }
            val openTasks = tasks.filter { !it.archived && !it.status.closed }
            val names = members.associate { it.id to it.name }

            val alerts = buildList {
                open.filter { it.deliveryDate != null && it.deliveryDate < today }
                    .sortedBy { it.deliveryDate }
                    .forEach { add(HomeAlert.LateOrder(it, it.deliveryDate!!.daysUntil(today))) }
                openTasks.filter { it.dueDate != null && it.dueDate < today }
                    .forEach { add(HomeAlert.LateTask(it, it.assigneeId?.let(names::get))) }
                Reminders.compute(today, members, apprenticeships, salaries).forEach { add(HomeAlert.Team(it)) }
                orders.filter { it.status == OrderStatus.Delivered && it.groupId == null && it.remainingToPay > 0 }
                    .forEach { add(HomeAlert.UnpaidDelivered(it)) }
            }

            val todayItems = (open.filter { it.deliveryDate == today }.map { TodayItem(it, isDelivery = true) } +
                open.filter { it.fittingDate == today }.map { TodayItem(it, isDelivery = false) })

            // Membres de groupe : pas de prix à part, c'est le groupe (payé par son responsable)
            // qui porte le reste à payer.
            val clientNames = orders.associate { it.clientId to it.clientName } + clients.associate { it.id to it.name }
            val debts = (
                orders.filter { it.groupId == null && it.remainingToPay > 0 }.map {
                    Debt(it.clientName, it.title, it.remainingToPay, it.status == OrderStatus.Delivered, it.deliveryDate, orderId = it.id)
                } + groups.filter { it.remainingToPay > 0 }.map { g ->
                    val members = orders.filter { it.groupId == g.id }
                    Debt(
                        debtor = g.payerClientId?.let(clientNames::get) ?: g.name,
                        subject = g.name,
                        remaining = g.remainingToPay,
                        delivered = members.isNotEmpty() && members.all { it.status == OrderStatus.Delivered },
                        deliveryDate = g.deliveryDate,
                        groupId = g.id,
                    )
                }
                ).sortedWith(compareBy<Debt>({ !it.delivered }, { it.deliveryDate == null }, { it.deliveryDate }))

            return HomeSummary(
                today = today,
                firstName = ownerName.trim().substringBefore(' '),
                deliveriesToday = open.count { it.deliveryDate == today },
                fittingsToday = open.count { it.fittingDate == today },
                tasksDueToday = openTasks.filter { it.dueDate == today },
                week = week,
                alerts = alerts,
                todayItems = todayItems,
                debts = debts,
            )
        }
    }
}
