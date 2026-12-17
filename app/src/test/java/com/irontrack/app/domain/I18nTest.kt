package com.irontrack.app.domain

import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import java.time.LocalDate

/**
 * Checks the translations by reading the source code: every `tr("…")` must have an English
 * entry, and screen texts must not bypass `tr`.
 */
class I18nTest {

    private val sourceDir = File("src/main/java")
    // I18n.kt holds the table itself (and a tr("…") example in its documentation).
    private val sources = sourceDir.walkTopDown().filter { it.extension == "kt" && it.name != "I18n.kt" }.toList()

    @After
    fun reset() {
        I18n.language = Language.ES
    }

    /** String literal right after `tr(`, joining "a" + "b" concatenations. */
    private val trCall = Regex("""\btr\(\s*((?:"(?:[^"\\]|\\.)*"\s*\+?\s*)+)""")
    private val literal = Regex(""""((?:[^"\\]|\\.)*)"""")

    @Test
    fun everyTranslatedTextHasAnEnglishVersion() {
        val keys = sources.flatMap { file ->
            trCall.findAll(file.readText()).map { m ->
                literal.findAll(m.groupValues[1]).joinToString("") { it.groupValues[1] }.replace("\\\"", "\"")
            }.toList()
        }.toSet()
        assertTrue("no tr() calls found", keys.size > 100)
        val missing = keys.filterNot { it in I18n.EN }
        assertEquals("Missing English translations", emptyList<String>(), missing.sorted())
    }

    @Test
    fun screenTextsGoThroughTranslation() {
        // Text("...") / contentDescription = "..." with letters and no translation.
        val raw = Regex("""(?:\bText\(|contentDescription\s*=\s*|\bStat\(|\btitle\s*=\s*)"([^"$]*[A-Za-zÁÉÍÓÚáéíóúñÑ][^"$]*)"""")
        // Same in both languages.
        val allowed = setOf("REPS", "MIN", "TOTAL", "IRON", "TRACK")
        val offenders = sources.flatMap { file ->
            raw.findAll(file.readText()).map { it.groupValues[1] }.filterNot { it in allowed }
                .map { "${file.name}: $it" }.toList()
        }
        assertEquals("Untranslated screen texts", emptyList<String>(), offenders)
    }

    @Test
    fun englishChangesTextsNumbersAndDates() {
        val day = LocalDate.of(2026, 11, 16)
        assertEquals("62,5", Fmt.num(62.5))
        assertEquals("Día 2", RoutineDays.name(2))
        assertEquals("día 2", RoutineDays.nameInSentence(2))
        assertEquals("D1 · D3", RoutineDays.label(0b101))

        I18n.language = Language.EN
        assertEquals("62.5", Fmt.num(62.5))
        assertEquals("1,250", Fmt.num(1250.0))
        assertEquals("Day 2", RoutineDays.name(2))
        assertEquals("Day 2", RoutineDays.nameInSentence(2))

        assertEquals("Today", Fmt.day(day, today = day))
        assertEquals("Monday 9 November", Fmt.day(day.minusDays(7), today = day))
        assertEquals("Version 1.9 ready to install.", tr("Versión %s lista para instalar.", "1.9"))
        assertEquals("Body weight", ExerciseType.BODYWEIGHT.label)
        assertEquals("Front leg", tr("Pierna anterior"))
        assertEquals("Mi grupo", tr("Mi grupo")) // custom groups are shown as typed
        assertEquals("Best time", Metric.BEST_SET.label(ExerciseType.TIME))
    }

    @Test
    fun releaseNotesAreShownInTheAppLanguage() {
        val notes = "- Smoother animations\n\n<!-- es -->\n- Animaciones más fluidas"
        assertEquals("- Smoother animations", WhatsNew.section(notes, Language.EN))
        assertEquals("- Animaciones más fluidas", WhatsNew.section(notes, Language.ES))
        // Older releases have no Spanish part: both languages show the same notes.
        assertEquals("- Old note", WhatsNew.section("- Old note", Language.ES))
        assertEquals("- Only English", WhatsNew.section("- Only English\n<!-- es -->\n", Language.ES))
    }
}
