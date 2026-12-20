package com.tela.app.data

import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import kotlin.time.Instant

/** Place d'un apprenti dans sa promotion : [rank] 1 = le senior (le premier inscrit), les autres sont juniors. */
data class Seniority(val year: Int, val rank: Int) {
    val isSenior: Boolean get() = rank == 1
}

/**
 * Ancienneté des apprentis. La promotion est l'année d'inscription (signature du contrat, à
 * défaut début de l'apprentissage, à défaut ajout dans l'équipe). Dans chaque promotion, le
 * premier inscrit encore présent est le senior, les autres sont juniors ; c'est un titre, il ne
 * donne aucun droit. Quand le senior part, le titre passe au suivant ; les partis n'ont plus de titre.
 */
object Promotions {
    fun registeredOn(member: TeamMember, contract: Apprenticeship?): LocalDate =
        contract?.signedOn ?: contract?.startDate
            ?: Instant.fromEpochMilliseconds(member.createdAt).toLocalDateTime(TimeZone.currentSystemDefault()).date

    fun compute(members: List<TeamMember>, contracts: List<Apprenticeship>): Map<String, Seniority> {
        val byMember = contracts.associateBy { it.memberId }
        return members
            .filter { it.kind == MemberKind.Apprentice && it.active }
            .map { it to registeredOn(it, byMember[it.id]) }
            .groupBy { (_, date) -> date.year }
            .flatMap { (year, list) ->
                list.sortedWith(compareBy({ it.second }, { it.first.createdAt }))
                    .mapIndexed { index, (member, _) -> member.id to Seniority(year, index + 1) }
            }
            .toMap()
    }
}
