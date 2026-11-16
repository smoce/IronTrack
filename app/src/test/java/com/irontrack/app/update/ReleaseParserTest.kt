package com.irontrack.app.update

import org.json.JSONArray
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ReleaseParserTest {

    private val repo = "smoce/IronTrack"
    private val sha = "a".repeat(64)

    private fun asset(
        name: String = "irontrack.apk",
        url: String = "https://github.com/$repo/releases/download/v1.7/irontrack.apk",
        digest: String? = "sha256:$sha",
        size: Long = 1_500_000,
    ) = JSONObject().put("name", name).put("browser_download_url", url).put("size", size)
        .apply { if (digest != null) put("digest", digest) }

    private fun release(
        tag: String = "v1.7",
        body: String = "- Add records\n- Fix notes",
        vararg assets: JSONObject = arrayOf(asset()),
    ) = JSONObject().put("tag_name", tag).put("body", body).put("assets", JSONArray(assets.toList())).toString()

    @Test
    fun parsesAValidRelease() {
        val info = ReleaseParser.parse(release(), repo)!!
        assertEquals(7L, info.versionCode)
        assertEquals("1.7", info.versionName)
        assertEquals("https://github.com/$repo/releases/download/v1.7/irontrack.apk", info.apkUrl)
        assertEquals(sha, info.sha256)
        assertEquals(1_500_000L, info.size)
        assertEquals("- Add records\n- Fix notes", info.notes)
    }

    @Test
    fun findsTheApkAmongOtherAssets() {
        val json = release(assets = arrayOf(asset(name = "notes.txt"), asset()))
        assertNotNull(ReleaseParser.parse(json, repo))
    }

    @Test
    fun acceptsUppercaseDigest() {
        val info = ReleaseParser.parse(release(assets = arrayOf(asset(digest = "sha256:" + "A".repeat(64)))), repo)
        assertEquals(sha, info!!.sha256)
    }

    @Test
    fun rejectsUnexpectedTags() {
        listOf("1.7", "v2.7", "v1.7-beta", "v1.", "latest").forEach { tag ->
            assertNull(tag, ReleaseParser.parse(release(tag = tag), repo))
        }
    }

    @Test
    fun rejectsDownloadsFromAnywhereElse() {
        listOf(
            "http://github.com/$repo/releases/download/v1.7/irontrack.apk",
            "https://github.com/someone/IronTrack/releases/download/v1.7/irontrack.apk",
            "https://evil.example/smoce/IronTrack/releases/download/v1.7/irontrack.apk",
            "https://github.com/$repo/releases/download/v1.6/irontrack.apk",
        ).forEach { url ->
            assertNull(url, ReleaseParser.parse(release(assets = arrayOf(asset(url = url))), repo))
        }
    }

    @Test
    fun requiresAValidSha256Digest() {
        listOf(null, "", "md5:abc", "sha256:", "sha256:" + "z".repeat(64), "sha256:" + "a".repeat(63)).forEach { d ->
            assertNull("$d", ReleaseParser.parse(release(assets = arrayOf(asset(digest = d))), repo))
        }
    }

    @Test
    fun rejectsEmptyOrHugeApks() {
        assertNull(ReleaseParser.parse(release(assets = arrayOf(asset(size = 0))), repo))
        assertNull(ReleaseParser.parse(release(assets = arrayOf(asset(size = ReleaseParser.MAX_APK_BYTES + 1))), repo))
    }

    @Test
    fun rejectsMissingApkDraftsAndGarbage() {
        assertNull(ReleaseParser.parse(release(assets = arrayOf(asset(name = "other.apk"))), repo))
        val draft = JSONObject(release()).put("draft", true).toString()
        assertNull(ReleaseParser.parse(draft, repo))
        assertNull(ReleaseParser.parse("not json", repo))
        assertNull(ReleaseParser.parse("{}", repo))
    }

    @Test
    fun sanitizesAndCapsNotes() {
        assertEquals("- a\n- b", ReleaseParser.sanitizeNotes("  - a\r\n- b\u0000\u001b  "))
        val long = ReleaseParser.sanitizeNotes("x".repeat(5_000))
        assertEquals(ReleaseParser.MAX_NOTES_LENGTH + 1, long.length)
        assertTrue(long.endsWith("…"))
    }

    @Test
    fun hexEncodesDigests() {
        assertEquals("00ff10", ReleaseParser.hex(byteArrayOf(0, -1, 16)))
    }
}
