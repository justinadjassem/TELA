package com.tela.app.data

import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import kotlin.time.Instant

/** Place d'un apprenti dans sa promotion : [rank] 1 = le senior (le premier inscrit). */
data class Seniority(val year: Int, val rank: Int) {
    val isSenior: Boolean get() = rank == 1
}

/**
 * Ancienneté des apprentis. La promotion est l'année d'inscription (signature du contrat, à
 * défaut début de l'apprentissage, à défaut ajout dans l'équipe). Dans chaque promotion, le
 * premier inscrit est le senior ; c'est un titre, il ne donne aucun droit. Les apprentis partis
 * comptent aussi : le rang d'arrivée ne change pas quand quelqu'un s'en va.
 */
object Promotions {
    fun registeredOn(member: TeamMember, contract: Apprenticeship?): LocalDate =
        contract?.signedOn ?: contract?.startDate
            ?: Instant.fromEpochMilliseconds(member.createdAt).toLocalDateTime(TimeZone.currentSystemDefault()).date

    fun compute(members: List<TeamMember>, contracts: List<Apprenticeship>): Map<String, Seniority> {
        val byMember = contracts.associateBy { it.memberId }
        return members
            .filter { it.kind == MemberKind.Apprentice }
            .map { it to registeredOn(it, byMember[it.id]) }
            .groupBy { (_, date) -> date.year }
            .flatMap { (year, list) ->
                list.sortedWith(compareBy({ it.second }, { it.first.createdAt }))
                    .mapIndexed { index, (member, _) -> member.id to Seniority(year, index + 1) }
            }
            .toMap()
    }
}
