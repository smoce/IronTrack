package com.irontrack.app.domain

import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

object Fmt {
    /** Number and date format of the app language: "62,5" and "lunes" in Spanish, "62.5" and "Monday" in English. */
    val locale: Locale get() = I18n.locale
    private val symbols: DecimalFormatSymbols get() = DecimalFormatSymbols(locale)

    /** "1 ejercicio", "3 ejercicios". */
    fun count(n: Int, singular: String, plural: String): String = "$n ${if (n == 1) singular else plural}"

    /** 62,5 · 1.250 */
    fun num(value: Double): String = DecimalFormat("#,##0.##", symbols).format(value)

    /** "45 s", "1:30 min", "1 h 05 min". */
    fun duration(seconds: Int): String = when {
        seconds < 60 -> "$seconds s"
        seconds < 3600 -> "${seconds / 60}:${(seconds % 60).toString().padStart(2, '0')} min"
        else -> "${seconds / 3600} h ${((seconds % 3600) / 60).toString().padStart(2, '0')} min"
    }

    /** A weight stored in kg, shown in the unit chosen in Settings: "62,5 kg" or "137,79 lb". */
    fun weight(kg: Double): String = "${num(Units.toDisplay(kg))} ${Units.symbol}"

    /** Total volume (reps × weight) rounded to whole units: "4.230 kg" / "9.326 lb". */
    fun volume(kg: Double): String = "${DecimalFormat("#,##0", symbols).format(Units.toDisplay(kg))} ${Units.symbol}"

    /** Body weight with one decimal at most: "70,4 kg" / "155,2 lb". */
    fun bodyWeight(kg: Double): String = "${DecimalFormat("#,##0.#", symbols).format(Units.toDisplay(kg))} ${Units.symbol}"

    /** A value with its unit: "kg" follows the chosen weight unit and "s" is shown as a duration. */
    fun value(value: Double, unit: String): String = when (unit) {
        "s" -> duration(value.toInt())
        "kg" -> weight(value)
        else -> "${num(value)} $unit"
    }

    /** A difference with sign and unit: "+2,5 kg", "−5 lb", "+1:30 min". */
    fun signedValue(diff: Double, unit: String): String =
        (if (diff > 0) "+" else if (diff < 0) "−" else "±") + value(kotlin.math.abs(diff), unit)

    /** Value for editable fields (no thousands separator). */
    fun input(value: Double): String = DecimalFormat("0.##", symbols).format(value)

    fun parse(text: String): Double? = text.trim().replace(',', '.').toDoubleOrNull()

    fun signed(value: Double): String = (if (value > 0) "+" else if (value < 0) "−" else "±") + num(kotlin.math.abs(value))

    private val dayFormat: DateTimeFormatter
        get() = if (I18n.language == Language.EN) {
            DateTimeFormatter.ofPattern("EEEE d MMMM", locale)
        } else {
            DateTimeFormatter.ofPattern("EEEE d 'de' MMMM", locale)
        }
    private val shortFormat: DateTimeFormatter get() = DateTimeFormatter.ofPattern("d MMM", locale)

    fun day(date: LocalDate, today: LocalDate = LocalDate.now()): String = when (date) {
        today -> tr("Hoy")
        today.minusDays(1) -> tr("Ayer")
        else -> dayFormat.format(date).replaceFirstChar { it.uppercase(locale) }
    }

    fun short(date: LocalDate): String = shortFormat.format(date)

    fun week(weekStart: LocalDate, today: LocalDate = LocalDate.now()): String {
        val current = Progress.weekStart(today)
        return when (weekStart) {
            current -> tr("Esta semana")
            current.minusWeeks(1) -> tr("Semana pasada")
            else -> tr("Sem. del %s", short(weekStart))
        }
    }
}
