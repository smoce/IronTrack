package com.irontrack.app.domain

import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

object Fmt {
    val locale: Locale = Locale.forLanguageTag("es-ES")
    private val symbols = DecimalFormatSymbols(locale)

    /** "1 ejercicio", "3 ejercicios". */
    fun count(n: Int, singular: String, plural: String): String = "$n ${if (n == 1) singular else plural}"

    /** 62,5 · 1.250 */
    fun num(value: Double): String = DecimalFormat("#,##0.##", symbols).format(value)

    /** "45 s", "1:30 min". */
    fun duration(seconds: Int): String =
        if (seconds < 60) "$seconds s" else "${seconds / 60}:${(seconds % 60).toString().padStart(2, '0')} min"

    /** A value with its unit; "s" is shown as a duration. */
    fun value(value: Double, unit: String): String =
        if (unit == "s") duration(value.toInt()) else "${num(value)} $unit"

    /** Value for editable fields (no thousands separator). */
    fun input(value: Double): String = DecimalFormat("0.##", symbols).format(value)

    fun parse(text: String): Double? = text.trim().replace(',', '.').toDoubleOrNull()

    fun signed(value: Double): String = (if (value > 0) "+" else if (value < 0) "−" else "±") + num(kotlin.math.abs(value))

    private val dayFormat = DateTimeFormatter.ofPattern("EEEE d 'de' MMMM", locale)
    private val shortFormat = DateTimeFormatter.ofPattern("d MMM", locale)

    fun day(date: LocalDate, today: LocalDate = LocalDate.now()): String = when (date) {
        today -> "Hoy"
        today.minusDays(1) -> "Ayer"
        else -> dayFormat.format(date).replaceFirstChar { it.uppercase(locale) }
    }

    fun short(date: LocalDate): String = shortFormat.format(date)

    fun week(weekStart: LocalDate, today: LocalDate = LocalDate.now()): String {
        val current = Progress.weekStart(today)
        return when (weekStart) {
            current -> "Esta semana"
            current.minusWeeks(1) -> "Semana pasada"
            else -> "Sem. del ${short(weekStart)}"
        }
    }
}
