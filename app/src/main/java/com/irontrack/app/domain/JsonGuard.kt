package com.irontrack.app.domain

/**
 * Pre-check for untrusted JSON. Android's built-in org.json parses recursively and has no
 * nesting limit, so a small file like `[[[[…]]]]` overflows the stack and crashes the app
 * (StackOverflowError is an Error, not an Exception, so normal error handling misses it).
 * This scan runs in a loop, without recursion, before handing the text to the parser.
 */
object JsonGuard {
    /** IronTrack's own JSON (backups, GitHub releases) never nests deeper than this. */
    const val MAX_DEPTH = 32

    /** Deepest nesting of objects and arrays in [text], ignoring brackets inside strings. */
    fun depth(text: String): Int {
        var depth = 0
        var max = 0
        var inString = false
        var escaped = false
        for (c in text) {
            when {
                inString -> when {
                    escaped -> escaped = false
                    c == '\\' -> escaped = true
                    c == '"' -> inString = false
                }
                c == '"' -> inString = true
                c == '[' || c == '{' -> if (++depth > max) max = depth
                c == ']' || c == '}' -> depth--
            }
        }
        return max
    }

    fun isSafe(text: String): Boolean = depth(text) <= MAX_DEPTH
}
