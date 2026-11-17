package com.hackathon.parentalcontrols.domain.research

/** Pure text helpers shared by fetching and quote verification so both sides normalize identically. */
object PageText {
    fun normalize(s: String): String = s
        .replace('’', '\'').replace('‘', '\'').replace('“', '"').replace('”', '"')
        .replace('–', '-').replace('—', '-').replace(' ', ' ')
        .lowercase().replace(Regex("\\s+"), " ").trim()

    private val SKIP_TAGS = setOf("script", "style", "noscript", "svg", "template")
    const val MAX_HTML_CHARS = 1_500_000

    /**
     * Linear-time tag stripper (no backtracking regexes), safe on hostile input: every position is visited a bounded
     * number of times, unclosed script/style blocks end the scan, and the input is capped.
     */
    fun htmlToText(html: String): String {
        val src = if (html.length > MAX_HTML_CHARS) html.substring(0, MAX_HTML_CHARS) else html
        val n = src.length
        val sb = StringBuilder(n / 2)
        var i = 0
        while (i < n) {
            val c = src[i]
            if (c != '<') { sb.append(c); i++; continue }
            if (src.startsWith("<!--", i)) { val e = src.indexOf("-->", i + 4); sb.append(' '); i = if (e < 0) n else e + 3; continue }
            var j = i + 1
            val closing = j < n && src[j] == '/'
            if (closing) j++
            val nameStart = j
            while (j < n && (src[j].isLetterOrDigit() || src[j] == '-')) j++
            if (j == nameStart) { sb.append('<'); i++; continue }          // a literal "<" in text, not a tag
            val name = src.substring(nameStart, j).lowercase()
            val gt = src.indexOf('>', j)
            val tagEnd = if (gt < 0) n else gt + 1
            if (!closing && name in SKIP_TAGS) {
                val close = src.indexOf("</$name", tagEnd, ignoreCase = true)
                val after = if (close < 0) -1 else src.indexOf('>', close)
                sb.append(' ')
                i = if (after < 0) n else after + 1
                continue
            }
            sb.append(' '); i = tagEnd
        }
        return decodeEntities(sb.toString()).replace(Regex("\\s+"), " ").trim()
    }

    fun title(html: String): String? {
        val head = if (html.length > MAX_HTML_CHARS) html.substring(0, MAX_HTML_CHARS) else html
        val open = head.indexOf("<title", 0, ignoreCase = true).takeIf { it >= 0 } ?: return null
        val start = head.indexOf('>', open).takeIf { it >= 0 }?.plus(1) ?: return null
        val end = head.indexOf("</title", start, ignoreCase = true).takeIf { it >= 0 } ?: return null
        return decodeEntities(head.substring(start, end)).replace(Regex("\\s+"), " ").trim().takeIf { it.isNotEmpty() }
    }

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
