package com.tela.app.feature.order

/** Avance proposée : aucune, ~25 % ou ~50 % du prix, ou un montant saisi. */
enum class AdvanceChoice { None, Low, High, Other }

/** Saisie du prix et de l'avance (écran 12), partagée par la commande simple et le groupe. */
data class PaymentDraft(
    val priceInput: String = "",
    val advanceChoice: AdvanceChoice = AdvanceChoice.None,
    val customAdvanceInput: String = "",
) {
    val price: Long get() = priceInput.toLongOrNull() ?: 0

    /** Avances proposées : environ un quart et la moitié du prix, arrondis vers le bas. */
    val advanceSuggestions: Pair<Long, Long>
        get() {
            val step = if (price >= 40_000) 10_000L else 1_000L
            fun round(v: Long) = (v / step) * step
            return round(price / 4) to round(price / 2)
        }

    val advance: Long
        get() = when (advanceChoice) {
            AdvanceChoice.None -> 0
            AdvanceChoice.Low -> advanceSuggestions.first
            AdvanceChoice.High -> advanceSuggestions.second
            AdvanceChoice.Other -> customAdvanceInput.toLongOrNull() ?: 0
        }.coerceAtMost(price)

    val remaining: Long get() = (price - advance).coerceAtLeast(0)

    /** Touche du pavé : le prix, ou l'avance quand « Autre » est choisi. « < » efface. */
    fun key(key: String): PaymentDraft {
        val editingAdvance = advanceChoice == AdvanceChoice.Other
        val current = if (editingAdvance) customAdvanceInput else priceInput
        val next = if (key == "<") current.dropLast(1) else (current + key).trimStart('0').take(9)
        return if (editingAdvance) copy(customAdvanceInput = next) else copy(priceInput = next)
    }

    /** Prix tapé au clavier (iPhone) : chiffres seulement. */
    fun withPrice(text: String): PaymentDraft = copy(priceInput = text.filter(Char::isDigit).trimStart('0').take(9))

    /** Avance « Autre » tapée au clavier (iPhone). */
    fun withCustomAdvance(text: String): PaymentDraft = copy(customAdvanceInput = text.filter(Char::isDigit).trimStart('0').take(9))

    companion object {
        /** Reprend un prix et une avance déjà enregistrés. */
        fun of(price: Long, advance: Long): PaymentDraft =
            if (price <= 0) PaymentDraft()
            else PaymentDraft(
                priceInput = price.toString(),
                advanceChoice = if (advance > 0) AdvanceChoice.Other else AdvanceChoice.None,
                customAdvanceInput = if (advance > 0) advance.toString() else "",
            )
    }
}
