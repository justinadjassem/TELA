package com.tela.app.data

import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalDate
import kotlin.math.abs
import kotlin.math.roundToLong

/** Mise en forme à la française des dates, montants et mesures. */
object Format {
    private val months = listOf(
        "janvier", "février", "mars", "avril", "mai", "juin",
        "juillet", "août", "septembre", "octobre", "novembre", "décembre",
    )
    private val shortMonths = listOf(
        "janv.", "févr.", "mars", "avr.", "mai", "juin", "juil.", "août", "sept.", "oct.", "nov.", "déc.",
    )

    private fun dayName(d: DayOfWeek) = when (d) {
        DayOfWeek.MONDAY -> "lundi"
        DayOfWeek.TUESDAY -> "mardi"
        DayOfWeek.WEDNESDAY -> "mercredi"
        DayOfWeek.THURSDAY -> "jeudi"
        DayOfWeek.FRIDAY -> "vendredi"
        DayOfWeek.SATURDAY -> "samedi"
        DayOfWeek.SUNDAY -> "dimanche"
    }

    private fun shortDayName(d: DayOfWeek) = when (d) {
        DayOfWeek.MONDAY -> "lun."
        DayOfWeek.TUESDAY -> "mar."
        DayOfWeek.WEDNESDAY -> "mer."
        DayOfWeek.THURSDAY -> "jeu."
        DayOfWeek.FRIDAY -> "ven."
        DayOfWeek.SATURDAY -> "sam."
        DayOfWeek.SUNDAY -> "dim."
    }

    /** « vendredi, 24 octobre » */
    fun longDate(date: LocalDate): String =
        "${dayName(date.dayOfWeek)}, ${date.day} ${months[date.month.ordinal]}"

    /** « sam. 17 oct. » */
    fun shortDayDate(date: LocalDate): String =
        "${shortDayName(date.dayOfWeek)} ${date.day} ${shortMonths[date.month.ordinal]}"

    /** « sam. 17 » */
    fun shortDay(date: LocalDate): String = "${shortDayName(date.dayOfWeek)} ${date.day}"

    /** « octobre » */
    fun monthName(date: LocalDate): String = months[date.month.ordinal]

    /** « jeu. 8 oct. » (alias lisible de [shortDayDate]). */
    fun dayMonth(date: LocalDate): String = shortDayDate(date)

    /** 85000 → « 85 000 » (sans la devise). */
    fun thousands(value: Long): String = value.toString().reversed().chunked(3).joinToString("\u202F").reversed()

    /** « dim. 20 déc. », avec l'année si elle n'est pas celle de [today] : « mer. 20 déc. 2028 ». */
    fun dayDateWithYear(date: LocalDate, today: LocalDate): String =
        if (date.year == today.year) shortDayDate(date) else "${shortDayDate(date)} ${date.year}"

    /** « 20 déc. », avec l'année si elle n'est pas celle de [today] : « 20 déc. 2028 ». */
    fun dateWithYear(date: LocalDate, today: LocalDate): String =
        if (date.year == today.year) shortDate(date) else "${shortDate(date)} ${date.year}"

    /** « 6 oct. » */
    fun shortDate(date: LocalDate): String = "${date.day} ${shortMonths[date.month.ordinal]}"

    /** 45000 → « 45 000 F » (espace fine insécable entre les milliers). */
    fun amount(francs: Long): String {
        val digits = abs(francs).toString().reversed().chunked(3).joinToString(" ").reversed()
        return (if (francs < 0) "-" else "") + digits + " F"
    }

    /** 41.0 → « 41 » ; 41.5 → « 41,5 ». */
    fun measurement(cm: Double): String {
        val tenths = (cm * 10).roundToLong()
        return if (tenths % 10 == 0L) (tenths / 10).toString() else "${tenths / 10},${abs(tenths % 10)}"
    }

    /** Mesure la plus grande acceptée, en cm (même limite pour la roue et les formulaires). */
    const val MAX_MEASURE = 250.0

    /** « 41,5 » ou « 41.5 » → 41.5 ; null si ce n'est pas un nombre entre 0 et 250 cm. */
    fun parseMeasurement(text: String): Double? =
        text.trim().replace(',', '.').toDoubleOrNull()?.takeIf { it > 0 && it <= MAX_MEASURE }
}
