package com.tela.app.data

import kotlinx.datetime.LocalDate

/** Messages WhatsApp prêts à envoyer (« Relancer », « Prévenir »), et leur lien d'ouverture. */
object Messages {
    /** Lien qui ouvre WhatsApp sur la conversation avec [phone], message pré-rempli. */
    fun whatsappUrl(phone: String, text: String): String = "https://wa.me/${phone.filter(Char::isDigit)}?text=${urlEncode(text)}"

    /** Frais d'apprentissage en retard ou bientôt dus. */
    fun feeReminder(name: String, feeLabel: String, amount: Long, due: LocalDate, today: LocalDate, workshop: String): String {
        val first = name.trim().substringBefore(' ')
        val when_ = if (due < today) "attendus depuis le ${Format.dayDateWithYear(due, today)}" else "à régler le ${Format.dayDateWithYear(due, today)}"
        return "Bonjour $first, petit rappel pour vos $feeLabel : ${Format.amount(amount)} $when_. Merci !" + signature(workshop)
    }

    /** Commande en retard : on prévient le client avant qu'il ne se déplace. */
    fun lateOrder(clientName: String, orderTitle: String, workshop: String): String {
        val first = clientName.trim().substringBefore(' ')
        return "Bonjour $first, votre ${orderTitle.replaceFirstChar { it.lowercase() }} prend un peu de retard. " +
            "Je vous préviens dès qu'elle est prête. Merci de votre patience." + signature(workshop)
    }

    private fun signature(workshop: String) = if (workshop.isBlank()) "" else " — $workshop"

    fun urlEncode(text: String): String = buildString {
        text.encodeToByteArray().forEach { b ->
            val c = b.toInt() and 0xFF
            val ch = c.toChar()
            if (ch.isLetterOrDigit() && c < 128 || ch in "-_.~") append(ch) else append('%').append(c.toString(16).uppercase().padStart(2, '0'))
        }
    }
}
