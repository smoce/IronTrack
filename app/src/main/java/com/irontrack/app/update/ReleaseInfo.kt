package com.irontrack.app.update

import com.irontrack.app.domain.JsonGuard
import org.json.JSONException
import org.json.JSONObject

/** A release published by .github/workflows/release.yml, as announced by the GitHub API. */
data class ReleaseInfo(
    val versionCode: Long,
    /** "1.<versionCode>", from the tag "v1.<versionCode>". */
    val versionName: String,
    val apkUrl: String,
    /** Lowercase hex SHA-256 of the APK. */
    val sha256: String,
    val size: Long,
    /** What changed, in English and Spanish (see WhatsNew.section), sanitized and capped. */
    val notes: String,
)

/**
 * Parses the GitHub "latest release" API response. Pure (no Android or network), so it is unit
 * tested. Returns null for anything that is not a well-formed IronTrack release from [repo]:
 * the app must never download from elsewhere or without a checksum.
 */
object ReleaseParser {
    const val APK_ASSET_NAME = "irontrack.apk"
    const val MAX_APK_BYTES = 100L * 1024 * 1024
    const val MAX_NOTES_LENGTH = 4_000

    private val TAG_PATTERN = Regex("""v1\.(\d{1,9})""")
    private val SHA256_PATTERN = Regex("[0-9a-f]{64}")

    fun parse(json: String, repo: String): ReleaseInfo? {
        if (!JsonGuard.isSafe(json)) return null // see JsonGuard: hostile nesting would crash the app
        return try {
            parseOrThrow(JSONObject(json), repo)
        } catch (e: JSONException) {
            null
        } catch (e: StackOverflowError) {
            null
        }
    }

    private fun parseOrThrow(release: JSONObject, repo: String): ReleaseInfo? {
        if (release.optBoolean("draft") || release.optBoolean("prerelease")) return null
        val tag = release.getString("tag_name")
        val versionCode = TAG_PATTERN.matchEntire(tag)?.groupValues?.get(1)?.toLongOrNull() ?: return null

        val assets = release.getJSONArray("assets")
        val asset = (0 until assets.length())
            .map(assets::getJSONObject)
            .firstOrNull { it.optString("name") == APK_ASSET_NAME }
            ?: return null

        val url = asset.getString("browser_download_url")
        if (url != "https://github.com/$repo/releases/download/$tag/$APK_ASSET_NAME") return null

        val digest = asset.optString("digest")
        if (!digest.startsWith("sha256:")) return null
        val sha256 = digest.removePrefix("sha256:").lowercase()
        if (!SHA256_PATTERN.matches(sha256)) return null

        val size = asset.optLong("size", -1)
        if (size !in 1..MAX_APK_BYTES) return null

        return ReleaseInfo(
            versionCode = versionCode,
            versionName = tag.removePrefix("v"),
            apkUrl = url,
            sha256 = sha256,
            size = size,
            notes = sanitizeNotes(release.optString("body")),
        )
    }

    /** Keeps line breaks, drops other control characters, trims and caps the length. */
    fun sanitizeNotes(raw: String): String {
        val clean = raw.replace("\r\n", "\n").filter { it == '\n' || !it.isISOControl() }.trim()
        return if (clean.length <= MAX_NOTES_LENGTH) clean else clean.take(MAX_NOTES_LENGTH).trimEnd() + "…"
    }

    /** Lowercase hex of a digest, to compare with [ReleaseInfo.sha256]. */
    fun hex(bytes: ByteArray): String = bytes.joinToString("") { "%02x".format(it) }
}
