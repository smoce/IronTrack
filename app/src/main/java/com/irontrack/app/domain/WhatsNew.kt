package com.irontrack.app.domain

/**
 * Decides whether to show the "what's new" pop-up. The release workflow bakes that version's
 * notes into the APK (assets/whatsnew.txt); local builds have none and never show it.
 */
object WhatsNew {

    /**
     * @param lastSeen version code whose notes were already seen (0 = never stored).
     * @param current installed version code.
     * @param freshInstall true when the app was installed, not updated, to this version.
     */
    fun shouldShow(lastSeen: Long, current: Long, freshInstall: Boolean, hasNotes: Boolean): Boolean =
        hasNotes && current > lastSeen && !freshInstall

    /** Release notes from the bundled asset: control characters removed, empty lines dropped. */
    fun clean(raw: String?): String? =
        raw?.lineSequence()
            ?.map { line -> line.filterNot(Char::isISOControl).trimEnd() }
            ?.filter { it.isNotBlank() }
            ?.joinToString("\n")
            ?.take(4_000)
            ?.ifBlank { null }
}
