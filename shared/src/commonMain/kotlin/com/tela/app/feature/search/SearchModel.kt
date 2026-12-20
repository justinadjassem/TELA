package com.tela.app.feature.search

import com.tela.app.data.Client
import com.tela.app.data.Order
import com.tela.app.data.OrderGroup
import com.tela.app.data.OrderStatus
import com.tela.app.feature.orders.OrderItem

/** Filtres de l'écran 06. */
enum class SearchFilter { All, Clients, Orders }

data class SearchResults(val clients: List<Client>, val orders: List<OrderItem>) {
    val isEmpty: Boolean get() = clients.isEmpty() && orders.isEmpty()
}

/**
 * Texte de recherche : minuscules et sans accents, caractère par caractère, pour que les
 * positions trouvées dans le texte normalisé soient aussi celles du texte affiché (mise en gras).
 */
object SearchText {
    private val accents = mapOf(
        'à' to 'a', 'á' to 'a', 'â' to 'a', 'ä' to 'a', 'ã' to 'a', 'ç' to 'c',
        'é' to 'e', 'è' to 'e', 'ê' to 'e', 'ë' to 'e', 'ẽ' to 'e', 'ɛ' to 'e',
        'í' to 'i', 'ì' to 'i', 'î' to 'i', 'ï' to 'i',
        'ó' to 'o', 'ò' to 'o', 'ô' to 'o', 'ö' to 'o', 'õ' to 'o', 'ɔ' to 'o',
        'ú' to 'u', 'ù' to 'u', 'û' to 'u', 'ü' to 'u', 'ÿ' to 'y', 'ñ' to 'n', 'ŋ' to 'n',
        '’' to '\'',
    )

    fun normalize(text: String): String = buildString(text.length) {
        text.forEach { c -> val lower = c.lowercaseChar(); append(accents[lower] ?: lower) }
    }

    /** Requête nettoyée : espaces superflus retirés, normalisée. */
    fun query(raw: String): String = normalize(raw.trim().replace(Regex("\\s+"), " "))

    fun contains(text: String, query: String): Boolean = ranges(text, query).isNotEmpty()

    /**
     * Passages de [text] qui commencent comme [query], en début de mot seulement : « kos »
     * trouve « Kossi » mais pas « Agbeko ». Positions dans [text], sans chevauchement.
     */
    fun ranges(text: String, query: String): List<IntRange> {
        if (query.isEmpty()) return emptyList()
        val normalized = normalize(text)
        val found = mutableListOf<IntRange>()
        var from = 0
        while (true) {
            val at = normalized.indexOf(query, from)
            if (at < 0) break
            if (at == 0 || !normalized[at - 1].isLetterOrDigit()) {
                found += at until at + query.length
                from = at + query.length
            } else {
                from = at + 1
            }
        }
        return found
    }

    /**
     * Chiffres à chercher dans les numéros, ou null si la requête contient des lettres
     * (on cherche alors un nom). Il faut au moins deux chiffres.
     */
    fun phoneDigits(raw: String): String? {
        if (raw.any(Char::isLetter)) return null
        val digits = raw.filter(Char::isDigit)
        return digits.takeIf { it.length >= 2 }
    }

    fun phoneMatches(phoneNumber: String, digits: String?): Boolean =
        digits != null && phoneNumber.filter(Char::isDigit).contains(digits)
}

/**
 * Recherche dans les clients et les commandes : nom ou numéro du client, modèle (titre de la
 * commande), nom du groupe. Les commandes d'un groupe remontent sous la forme du groupe.
 * Commandes en cours d'abord (par date de livraison), puis les livrées (plus récentes d'abord).
 */
fun search(
    raw: String,
    clients: List<Client>,
    orders: List<Order>,
    groups: List<OrderGroup>,
): SearchResults {
    val query = SearchText.query(raw)
    if (query.isEmpty()) return SearchResults(emptyList(), emptyList())
    val digits = SearchText.phoneDigits(raw)
    val byId = clients.associateBy { it.id }

    fun clientMatches(client: Client?) =
        client != null && (SearchText.contains(client.name, query) || SearchText.phoneMatches(client.phoneNumber, digits))

    fun orderMatches(order: Order) =
        SearchText.contains(order.title, query) || SearchText.contains(order.clientName, query) ||
            clientMatches(byId[order.clientId])

    val matchingClients = clients.filter(::clientMatches).sortedBy { SearchText.normalize(it.name) }

    val singles = orders.filter { it.groupId == null && orderMatches(it) }.map { OrderItem.Single(it) }
    val membersByGroup = orders.filter { it.groupId != null }.groupBy { it.groupId }
    val groupItems = groups.mapNotNull { group ->
        val members = membersByGroup[group.id].orEmpty()
        val matches = SearchText.contains(group.name, query) || clientMatches(byId[group.payerClientId]) ||
            members.any(::orderMatches)
        if (matches) OrderItem.Group(group, members) else null
    }
    val (delivered, active) = (singles + groupItems).partition { it.status() == OrderStatus.Delivered }
    val sorted = active.sortedWith(compareBy<OrderItem>({ it.deliveryDate == null }, { it.deliveryDate })) +
        delivered.sortedWith(compareBy<OrderItem>({ it.deliveryDate == null }).thenByDescending { it.deliveryDate })
    return SearchResults(matchingClients, sorted)
}

internal fun OrderItem.status(): OrderStatus = when (this) {
    is OrderItem.Single -> order.status
    is OrderItem.Group -> status
}
