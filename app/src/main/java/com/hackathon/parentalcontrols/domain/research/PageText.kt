package com.hackathon.parentalcontrols.domain.research

/** Pure text helpers shared by fetching and quote verification so both sides normalize identically. */
object PageText {
    fun normalize(s: String): String = s
        .replace('’', '\'').replace('‘', '\'').replace('“', '"').replace('”', '"')
        .replace('–', '-').replace('—', '-').replace(' ', ' ')
        .lowercase().replace(Regex("\\s+"), " ").trim()

    fun htmlToText(html: String): String {
        var t = html.replace(Regex("(?is)<(script|style|noscript|svg|template)[^>]*>.*?</\\1>"), " ")
        t = t.replace(Regex("(?s)<!--.*?-->"), " ").replace(Regex("(?s)<[^>]+>"), " ")
        return decodeEntities(t).replace(Regex("\\s+"), " ").trim()
    }

    fun title(html: String): String? =
        Regex("(?is)<title[^>]*>(.*?)</title>").find(html)?.groupValues?.get(1)?.let { decodeEntities(it).replace(Regex("\\s+"), " ").trim() }?.takeIf { it.isNotEmpty() }

    private val named = mapOf("amp" to "&", "lt" to "<", "gt" to ">", "quot" to "\"", "apos" to "'", "nbsp" to " ", "rsquo" to "’", "lsquo" to "‘", "ldquo" to "“", "rdquo" to "”", "ndash" to "–", "mdash" to "—")

    fun decodeEntities(s: String): String = Regex("&(#x?[0-9a-fA-F]+|[a-zA-Z]+);").replace(s) { m ->
        val e = m.groupValues[1]
        when {
            e.startsWith("#x") || e.startsWith("#X") -> e.substring(2).toIntOrNull(16)?.let { String(Character.toChars(it)) } ?: m.value
            e.startsWith("#") -> e.substring(1).toIntOrNull()?.let { String(Character.toChars(it)) } ?: m.value
            else -> named[e] ?: m.value
        }
    }

    /** A quote counts only if it appears contiguously in the (normalized) page text. */
    fun containsQuote(pageText: String, quote: String): Boolean {
        val q = normalize(quote)
        return q.length >= MIN_QUOTE && normalize(pageText).contains(q)
    }

    const val MIN_QUOTE = 25
}
