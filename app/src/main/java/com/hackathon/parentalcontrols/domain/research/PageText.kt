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

    private val KEYWORDS = listOf(
        "child", "minor", "teen", "under 13", "under 16", "under 18", "age ", "parent", "guardian", "family",
        "safety", "block", "report", "message", "contact", "stranger", "public", "private", "privacy", "personal data", "personal information",
        "collect", "share", "sell", "advertis", "purchase", "payment", "subscription", "gift", "virtual", "currency", "in-app",
        "notification", "time limit", "screen time", "streak", "autoplay", "recommend", "moderat", "content", "harass", "explicit", "mature", "sensitive",
        "security", "breach", "vulnerab", "encrypt", "two-factor", "2fa", "password", "location", "retention", "delete",
    )

    /**
     * Long legal pages put the relevant passages anywhere, so showing the model only the first N characters misses them.
     * This keeps the highest-scoring chunks (by child-safety keywords) in their original order, joined with a gap marker.
     * It only chooses what the AI SEES; every quote is still verified against the full page text.
     */
    fun relevantExcerpt(text: String, maxChars: Int, chunkSize: Int = 700): String {
        if (text.length <= maxChars) return text
        val chunks = text.chunked(chunkSize)
        val scored = chunks.mapIndexed { i, c -> val l = c.lowercase(); i to KEYWORDS.sumOf { k -> Regex.escape(k).toRegex().findAll(l).count() } }
        val budget = (maxChars / chunkSize).coerceAtLeast(1)
        val picked = scored.sortedWith(compareByDescending<Pair<Int, Int>> { it.second }.thenBy { it.first }).take(budget).map { it.first }.sorted()
        val sb = StringBuilder(); var prev = -2
        for (i in picked) { if (prev != -2 && i != prev + 1) sb.append(" [...] "); sb.append(chunks[i]); prev = i }
        return sb.toString()
    }
}
