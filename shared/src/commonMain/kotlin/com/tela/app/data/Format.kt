package com.tela.app.data

import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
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

    /** 10:00 ; « 9:30 » s'écrit « 09:30 » comme sur un téléphone. */
    fun time(time: LocalTime): String = "${time.hour.toString().padStart(2, '0')}:${time.minute.toString().padStart(2, '0')}"

    /** « sam. 17 oct. à 10:00 », ou la date seule sans heure. */
    fun dayDateTime(date: LocalDate, time: LocalTime?): String =
        if (time == null) shortDayDate(date) else "${shortDayDate(date)} à ${time(time)}"

    /** « 6 oct. » */
    fun shortDate(date: LocalDate): String = "${date.day} ${shortMonths[date.month.ordinal]}"

    /** 45000 → « 45 000 F » (espace fine insécable entre les milliers). */
    fun amount(francs: Long): String {
        val digits = abs(francs).toString().reversed().chunked(3).joinToString(" ").reversed()
        return (if (francs < 0) "-" else "") + digits + " F"
    }

    // ------------------------------------------------------------ Mesures

    /**
     * Unité d'affichage et de saisie des mesures, celle de l'atelier connecté (tenue à jour par
     * l'app). Les mesures sont toujours enregistrées en centimètres. État Compose : les écrans
     * affichés se redessinent d'eux-mêmes quand l'unité change.
     */
    var unit: MeasureUnit by mutableStateOf(MeasureUnit.Centimeter)

    const val CM_PER_INCH = 2.54

    /** Mesure la plus grande acceptée, en cm (même limite pour la roue et les formulaires). */
    const val MAX_MEASURE = 250.0

    private val fractions = mapOf(1 to "⅛", 2 to "¼", 3 to "⅜", 4 to "½", 5 to "⅝", 6 to "¾", 7 to "⅞")
    private val fractionValues = mapOf('⅛' to 0.125, '¼' to 0.25, '⅜' to 0.375, '½' to 0.5, '⅝' to 0.625, '¾' to 0.75, '⅞' to 0.875)

    /** Centimètres → valeur dans [unit]. */
    fun toUnit(cm: Double, unit: MeasureUnit = this.unit): Double =
        if (unit == MeasureUnit.Inch) cm / CM_PER_INCH else cm

    /** Valeur dans [unit] → centimètres. */
    fun fromUnit(value: Double, unit: MeasureUnit = this.unit): Double =
        if (unit == MeasureUnit.Inch) value * CM_PER_INCH else value

    /** « cm » ou « po » (pouces). */
    fun unitSymbol(unit: MeasureUnit = this.unit): String = if (unit == MeasureUnit.Inch) "po" else "cm"

    /**
     * Une mesure enregistrée en cm, dans l'unité de l'atelier. En cm : 41.0 → « 41 » ;
     * 41.5 → « 41,5 ». En pouces, au huitième près : 41.275 cm → « 16 ¼ ».
     */
    fun measurement(cm: Double, unit: MeasureUnit = this.unit): String {
        if (unit == MeasureUnit.Inch) {
            val eighths = (cm / CM_PER_INCH * 8).roundToLong()
            val whole = eighths / 8
            val fraction = fractions[(eighths % 8).toInt()]
            return when {
                fraction == null -> whole.toString()
                whole == 0L -> fraction
                else -> "$whole\u00A0$fraction"
            }
        }
        val tenths = (cm * 10).roundToLong()
        return if (tenths % 10 == 0L) (tenths / 10).toString() else "${tenths / 10},${abs(tenths % 10)}"
    }

    /** « 41 cm », « 16 ¼ po ». */
    fun measurementWithUnit(cm: Double, unit: MeasureUnit = this.unit): String = "${measurement(cm, unit)} ${unitSymbol(unit)}"

    /** Une valeur déjà exprimée dans [unit] (incrément, par exemple) : 0.25 po → « ¼ ». */
    fun unitValue(value: Double, unit: MeasureUnit = this.unit): String = measurement(fromUnit(value, unit), unit)

    /** Pas de la roue des mesures, en cm : 0,5 cm, ou ¼ de pouce. */
    fun wheelStepCm(unit: MeasureUnit = this.unit): Double = if (unit == MeasureUnit.Inch) CM_PER_INCH / 4 else 0.5

    /**
     * Saisie d'une mesure dans [unit] → centimètres ; null si ce n'est pas une mesure entre 0 et
     * 250 cm. En cm : « 41,5 » ou « 41.5 ». En pouces : « 16 », « 16,25 », « 16 ¼ », « 16¼ »,
     * « 16 1/4 » ou « ¾ ».
     */
    fun parseMeasurement(text: String, unit: MeasureUnit = this.unit): Double? {
        val value = if (unit == MeasureUnit.Inch) parseInches(text) else text.trim().replace(',', '.').toDoubleOrNull()
        return value?.let { fromUnit(it, unit) }?.takeIf { it > 0 && it <= MAX_MEASURE + 0.001 }
    }

    /**
     * Comme [parseMeasurement], mais une saisie restée telle qu'affichée garde la valeur exacte
     * [original] : 41 cm s'affiche « 16 ⅛ » en pouces (soit 40,96 cm) et ne doit pas devenir une
     * nouvelle mesure si on n'y touche pas.
     */
    fun resolveMeasurement(text: String, original: Double?, unit: MeasureUnit = this.unit): Double? =
        if (original != null && text.trim() == measurement(original, unit)) original else parseMeasurement(text, unit)

    private fun parseInches(text: String): Double? {
        val t = text.trim().replace(',', '.').replace(Regex("[\\s\u00A0\u202F]+"), " ")
        if (t.isEmpty()) return null
        t.toDoubleOrNull()?.let { return it }
        // « 16 ¼ », « 16¼ », « ¼ »
        val last = t.last()
        fractionValues[last]?.let { fraction ->
            val whole = t.dropLast(1).trim()
            return if (whole.isEmpty()) fraction else whole.toIntOrNull()?.let { it + fraction }
        }
        // « 16 1/4 », « 1/4 »
        val match = Regex("^(?:(\\d+) )?(\\d+) ?/ ?(\\d+)$").find(t) ?: return null
        val (whole, numerator, denominator) = match.destructured
        val d = denominator.toInt().takeIf { it > 0 } ?: return null
        return (whole.toIntOrNull() ?: 0) + numerator.toInt().toDouble() / d
    }
}
