package com.tela.app.reminders

import com.tela.app.data.Apprenticeship
import com.tela.app.data.ExamResult
import com.tela.app.data.FeeItem
import com.tela.app.data.Format
import com.tela.app.data.MemberKind
import com.tela.app.data.SalaryPayment
import com.tela.app.data.TeamMember
import kotlinx.datetime.DatePeriod
import kotlinx.datetime.LocalDate
import kotlinx.datetime.daysUntil
import kotlinx.datetime.plus

/**
 * Rappel à montrer au tailleur. [key] identifie le rappel de façon stable : une notification
 * n'est envoyée qu'une fois par clé, même si la vérification quotidienne le retrouve.
 */
data class Reminder(
    val key: String,
    val memberId: String,
    val title: String,
    val text: String,
    /** Frais d'apprentissage : « frais d'inscription », montant restant et échéance (« Relancer »). */
    val feeLabel: String? = null,
    val amount: Long = 0,
    val dueDate: LocalDate? = null,
)

/** « 2026-12 » */
fun monthKey(date: LocalDate): String = "${date.year}-${(date.month.ordinal + 1).toString().padStart(2, '0')}"

private fun lastDayOfMonth(date: LocalDate): LocalDate =
    LocalDate(date.year, date.month, 1).plus(DatePeriod(months = 1)).plus(DatePeriod(days = -1))

/**
 * Rappels du jour pour l'équipe :
 * - frais d'apprentissage : une semaine avant l'échéance (et jusqu'à elle), puis en retard ;
 * - examen : un mois puis une semaine avant ;
 * - fin d'apprentissage et fin de la période de remerciement : un mois avant ;
 * - salaire d'un collaborateur : dans les 3 derniers jours du mois, s'il n'est pas encore versé.
 */
object Reminders {
    fun compute(
        today: LocalDate,
        members: List<TeamMember>,
        apprenticeships: List<Apprenticeship>,
        salaries: List<SalaryPayment>,
    ): List<Reminder> {
        val byId = apprenticeships.associateBy { it.memberId }
        return members.filter { it.active }.flatMap { m ->
            when (m.kind) {
                MemberKind.Apprentice -> byId[m.id]?.let { apprenticeReminders(today, m, it) }.orEmpty()
                MemberKind.Collaborator -> salaryReminders(today, m, salaries)
                MemberKind.Other -> emptyList()
            }
        }
    }

    private fun apprenticeReminders(today: LocalDate, m: TeamMember, a: Apprenticeship): List<Reminder> = buildList {
        val name = m.name
        a.feeStatuses.filter { it.remaining > 0 && it.dueDate != null }.forEach { fee ->
            val due = fee.dueDate!!
            val days = today.daysUntil(due)
            val label = if (fee.item == FeeItem.Registration) "Frais d'inscription" else "Frais d'apprentissage"
            when {
                days in 0..7 -> add(
                    Reminder(
                        "fee-${m.id}-${fee.item.name}-$due-soon", m.id,
                        "$label de $name",
                        "${Format.amount(fee.remaining)} à payer le ${Format.dayDateWithYear(due, today)}",
                        feeLabel = label.lowercase(), amount = fee.remaining, dueDate = due,
                    )
                )
                days < 0 -> add(
                    Reminder(
                        "fee-${m.id}-${fee.item.name}-$due-late", m.id,
                        "$label de $name en retard",
                        "${Format.amount(fee.remaining)} attendus depuis le ${Format.dayDateWithYear(due, today)}",
                        feeLabel = label.lowercase(), amount = fee.remaining, dueDate = due,
                    )
                )
            }
        }
        a.examDate?.takeIf { a.examResult == ExamResult.Pending }?.let { exam ->
            val days = today.daysUntil(exam)
            val window = when (days) {
                in 0..7 -> "week"
                in 8..30 -> "month"
                else -> null
            }
            if (window != null) add(Reminder("exam-${m.id}-$exam-$window", m.id, "Examen de $name", "Examen national le ${Format.dayDateWithYear(exam, today)}"))
        }
        a.endDate?.let { end ->
            if (today.daysUntil(end) in 0..30) {
                add(Reminder("end-${m.id}-$end", m.id, "Fin d'apprentissage de $name", "L'apprentissage se termine le ${Format.dayDateWithYear(end, today)}"))
            }
        }
        a.thanksEndDate?.let { end ->
            if (today.daysUntil(end) in 0..30) {
                add(
                    Reminder(
                        "thanks-${m.id}-$end", m.id, "Fin de la période de remerciement de $name",
                        "Elle se termine le ${Format.dayDateWithYear(end, today)} : recruter $name comme collaborateur ?",
                    )
                )
            }
        }
    }

    private fun salaryReminders(today: LocalDate, m: TeamMember, salaries: List<SalaryPayment>): List<Reminder> {
        if (m.monthlySalary <= 0) return emptyList()
        if (today.daysUntil(lastDayOfMonth(today)) > 2) return emptyList()
        val month = monthKey(today)
        if (salaries.any { it.memberId == m.id && it.month == month }) return emptyList()
        return listOf(
            Reminder("salary-${m.id}-$month", m.id, "Salaire de ${m.name}", "${Format.amount(m.monthlySalary)} à verser pour ce mois.")
        )
    }
}

/** Envoi des vraies notifications du téléphone (Android) ; sans effet ailleurs. */
interface ReminderNotifier {
    /** Demande l'autorisation d'afficher des notifications (Android 13 et plus). */
    suspend fun requestPermission(): Boolean
}

class NoReminderNotifier : ReminderNotifier {
    override suspend fun requestPermission(): Boolean = false
}
