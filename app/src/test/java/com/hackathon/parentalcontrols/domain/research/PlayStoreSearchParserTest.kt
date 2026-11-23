package com.hackathon.parentalcontrols.domain.research

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class PlayStoreSearchParserTest {
    private fun card(pkg: String, name: String, dev: String? = null, cls: String = "Si6A0c Gy4nib") =
        """<div><a class="$cls" href="/store/apps/details?id=$pkg" jslog="38003; 1:575|abc=="><div class="x"><img src="https://play-lh.googleusercontent.com/a"><span>$name</span>${dev?.let { "<span>$it</span>" } ?: ""}<span>4.4</span><span>star</span></div></a></div>"""

    @Test fun `extracts package, name and developer and decodes entities`() {
        val html = card("com.duolingo", "Duolingo: Language Lessons", "Duolingo") +
            card("com.busuu.android.enc", "Busuu: Learn &amp; Speak Languages", "Busuu")
        val r = PlayStoreSearchParser.parse(html)
        assertEquals(listOf("com.duolingo", "com.busuu.android.enc"), r.map { it.packageName })
        assertEquals("Duolingo: Language Lessons", r[0].name)
        assertEquals("Duolingo", r[0].developer)
        assertEquals("Busuu: Learn & Speak Languages", r[1].name)
    }

    @Test fun `duplicates keep the first card and ratings are not used as names`() {
        val html = card("com.lingodeer", "LingoDeer - Learn Languages", "LingoDeer") + card("com.lingodeer", "LingoDeer - Learn Languages")
        val r = PlayStoreSearchParser.parse(html)
        assertEquals(1, r.size)
        assertEquals("LingoDeer", r[0].developer)
    }

    @Test fun `invalid package ids and unrelated links are ignored`() {
        val html = card("not a package", "Bad") + """<a class="other" href="/store/apps/details?id=com.fake.app">Fake</a>"""
        assertTrue(PlayStoreSearchParser.parse(html).isEmpty())
    }

    @Test fun `caps the number of results and returns empty for an unrecognised page`() {
        val many = (1..20).joinToString("") { card("com.example.app$it", "App $it", "Dev") }
        assertEquals(8, PlayStoreSearchParser.parse(many).size)
        assertTrue(PlayStoreSearchParser.parse("<html>consent wall</html>").isEmpty())
    }
}
