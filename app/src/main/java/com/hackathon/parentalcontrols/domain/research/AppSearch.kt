package com.hackathon.parentalcontrols.domain.research

import com.hackathon.parentalcontrols.domain.requests.PackageInput

/** One app found by a store search. [packageName] is validated; [name] and [developer] are display text only. */
data class AppSearchResult(val packageName: String, val name: String, val developer: String?)

/** Searches a public app store by name. Returns null when the search itself failed (offline, blocked, changed page). */
fun interface AppSearch {
    suspend fun search(query: String): List<AppSearchResult>?
}

/**
 * Reads app cards out of the HTML of a Google Play search results page. Google Play has no public search API,
 * so this is best-effort: if the page layout changes the parser returns nothing and the app falls back to
 * pasting a link. Only a validated package name is ever used from the page; names are shown as plain text.
 */
object PlayStoreSearchParser {
    private val card = Regex("""<a class="Si6A0c[^"]*" href="/store/apps/details\?id=([A-Za-z0-9_.]+)"[^>]*>(.*?)</a>""", RegexOption.DOT_MATCHES_ALL)
    private val textNode = Regex(""">([^<>]{2,100})<""")
    private val numeric = Regex("""^[0-9]+([.,][0-9]+)?$""")

    fun parse(html: String, max: Int = 8): List<AppSearchResult> {
        val out = LinkedHashMap<String, AppSearchResult>()
        for (m in card.findAll(html)) {
            val pkg = m.groupValues[1]
            if (!PackageInput.isPackageName(pkg) || pkg in out) continue
            val texts = textNode.findAll(m.groupValues[2])
                .map { unescape(it.groupValues[1].trim()) }
                .filter { it.isNotEmpty() && !numeric.matches(it) && it != "star" }
                .toList()
            val name = texts.firstOrNull() ?: continue
            out[pkg] = AppSearchResult(pkg, name.take(80), texts.getOrNull(1)?.take(60))
            if (out.size >= max) break
        }
        return out.values.toList()
    }

    private fun unescape(s: String): String = s
        .replace(Regex("&#(\\d{1,6});")) { r -> r.groupValues[1].toIntOrNull()?.let { String(Character.toChars(it)) } ?: r.value }
        .replace("&quot;", "\"").replace("&lt;", "<").replace("&gt;", ">").replace("&amp;", "&")
}
