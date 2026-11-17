package com.irontrack.app.data

import com.irontrack.app.domain.JsonGuard
import com.irontrack.app.domain.Validation
import com.irontrack.app.update.ReleaseParser
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Test

/**
 * Hostile input must be rejected cleanly, never crash the app. On a phone, Android's org.json
 * overflows the stack on deeply nested JSON (a 400 kB file was enough to crash IronTrack 1.9),
 * so the depth is checked before parsing, whatever parser the device has.
 */
class BackupHostileInputTest {

    private fun nested(depth: Int) = "[".repeat(depth) + "]".repeat(depth)

    @Test
    fun depthIgnoresBracketsInsideStrings() {
        assertEquals(2, JsonGuard.depth("""{"a":[1,2]}"""))
        assertEquals(1, JsonGuard.depth("""{"name":"[[[[{{{{ \" ]]]"}"""))
        assertEquals(0, JsonGuard.depth("42"))
    }

    @Test
    fun deeplyNestedBackupIsRejected() {
        // Shallow enough for the desktop org.json used in tests, too deep for IronTrack: only the
        // guard rejects it, which is what protects the phone.
        // The nesting sits in a field the importer ignores, so nothing but the guard can reject it.
        val shallowButSuspicious =
            """{"format":"irontrack-backup","version":1,"exercises":[],"extra":${nested(JsonGuard.MAX_DEPTH + 8)}}"""
        assertThrows(BackupException::class.java) { Backup.fromJson(shallowButSuspicious) }

        val huge = """{"format":"irontrack-backup","version":1,"exercises":${nested(200_000)}}"""
        assertThrows(BackupException::class.java) { Backup.fromJson(huge) }
    }

    @Test
    fun deeplyNestedReleaseIsIgnored() {
        assertNull(ReleaseParser.parse("""{"tag_name":"v1.9","assets":${nested(100_000)}}""", "smoce/IronTrack"))
    }

    @Test
    fun hiddenTextControlsAreRemoved() {
        // "Press‮abnab" would display reversed; the override is stripped.
        assertEquals("Pressabnab", Validation.name("Press‮abnab"))
        assertEquals("ok\nok", Validation.note("⁦ok⁩\nok﻿"))
        // Emoji sequences keep their zero-width joiner.
        assertEquals("💪‍🔥", Validation.name("💪‍🔥"))
    }
}
