package com.tela.app.data

/**
 * Comparaison des noms de rôles pour repérer les doublons : « Apprenti », « apprenti »,
 * « Aprenti » ou « Apprentit » désignent le même rôle.
 */
object RoleNames {
    private val accents = mapOf(
        'à' to 'a', 'â' to 'a', 'ä' to 'a', 'ç' to 'c', 'é' to 'e', 'è' to 'e', 'ê' to 'e', 'ë' to 'e',
        'î' to 'i', 'ï' to 'i', 'ô' to 'o', 'ö' to 'o', 'ù' to 'u', 'û' to 'u', 'ü' to 'u', 'ÿ' to 'y',
    )

    /** Minuscules, sans accents ni espaces superflus. */
    fun normalize(name: String): String =
        name.trim().lowercase().map { accents[it] ?: it }.joinToString("").replace(Regex("\\s+"), " ")

    /** Nombre minimal de lettres à ajouter, retirer ou changer pour passer de [a] à [b]. */
    private fun distance(a: String, b: String): Int {
        var previous = IntArray(b.length + 1) { it }
        for (i in 1..a.length) {
            val current = IntArray(b.length + 1)
            current[0] = i
            for (j in 1..b.length) {
                val cost = if (a[i - 1] == b[j - 1]) 0 else 1
                current[j] = minOf(previous[j] + 1, current[j - 1] + 1, previous[j - 1] + cost)
            }
            previous = current
        }
        return previous[b.length]
    }

    /** Vrai si [name] est trop proche d'un nom existant (même nom, ou une lettre d'écart). */
    fun similar(name: String, existing: String): Boolean {
        val a = normalize(name)
        val b = normalize(existing)
        if (a == b) return true
        return a.length >= 5 && b.length >= 5 && distance(a, b) <= 1
    }

    /** Le rôle existant trop proche de [name], s'il y en a un ([exceptId] : le rôle qu'on renomme). */
    fun findSimilar(name: String, roles: List<Role>, exceptId: String? = null): Role? =
        roles.firstOrNull { it.id != exceptId && similar(name, it.name) }
}
