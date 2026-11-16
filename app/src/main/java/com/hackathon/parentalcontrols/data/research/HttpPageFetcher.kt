package com.hackathon.parentalcontrols.data.research

import com.hackathon.parentalcontrols.domain.research.FetchResult
import com.hackathon.parentalcontrols.domain.research.PageFetcher
import com.hackathon.parentalcontrols.domain.research.PageText
import com.hackathon.parentalcontrols.domain.research.UrlSafety
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.net.HttpURLConnection
import java.net.URI

/**
 * Reads public pages with an honest user agent. Respects refusals: a site that blocks automated
 * access simply yields no evidence. Every hop (including redirects) is re-checked by [UrlSafety];
 * only text/html or text/plain is read, capped in size.
 */
class HttpPageFetcher(private val resolver: UrlSafety.Resolver = UrlSafety.systemResolver) : PageFetcher {
    override suspend fun fetch(url: String): FetchResult = withContext(Dispatchers.IO) {
        var current = url
        repeat(MAX_REDIRECTS + 1) {
            val uri: URI = UrlSafety.check(current, resolver).getOrElse { return@withContext FetchResult.Failed(it.message ?: "Unsafe URL") }
            val conn = uri.toURL().openConnection() as HttpURLConnection
            try {
                conn.instanceFollowRedirects = false
                conn.connectTimeout = 10_000; conn.readTimeout = 15_000
                conn.setRequestProperty("User-Agent", "FamilyAppCheck/0.1 (parental-controls research; read-only)")
                conn.setRequestProperty("Accept", "text/html,text/plain;q=0.9")
                conn.setRequestProperty("Accept-Language", "en")
                val code = conn.responseCode
                if (code in 300..399) {
                    val loc = conn.getHeaderField("Location") ?: return@withContext FetchResult.Failed("Redirect without location")
                    current = uri.resolve(loc).toString()
                    return@repeat
                }
                if (code != 200) return@withContext FetchResult.Failed("HTTP $code")
                val type = conn.contentType?.lowercase().orEmpty()
                if (!(type.startsWith("text/html") || type.startsWith("text/plain") || type.startsWith("application/xhtml"))) return@withContext FetchResult.Failed("Unsupported content type")
                val bytes = conn.inputStream.use { it.readNBytesCapped(MAX_BYTES) }.let { raw ->
                    if (raw.size >= 2 && raw[0] == 0x1f.toByte() && raw[1] == 0x8b.toByte()) {
                        java.util.zip.GZIPInputStream(raw.inputStream()).use { it.readNBytesCapped(MAX_BYTES) }
                    } else raw
                }
                val html = String(bytes, Charsets.UTF_8)
                val text = if (type.startsWith("text/plain")) html else PageText.htmlToText(html)
                return@withContext FetchResult.Page(current, if (type.startsWith("text/plain")) null else PageText.title(html), text)
            } catch (e: Exception) {
                return@withContext FetchResult.Failed(e.javaClass.simpleName)
            } finally { conn.disconnect() }
        }
        FetchResult.Failed("Too many redirects")
    }

    private fun java.io.InputStream.readNBytesCapped(max: Int): ByteArray {
        val out = java.io.ByteArrayOutputStream(); val buf = ByteArray(8192); var total = 0
        while (true) { val n = read(buf); if (n < 0) break; total += n; if (total > max) break; out.write(buf, 0, n) }
        return out.toByteArray()
    }

    companion object { const val MAX_REDIRECTS = 3; const val MAX_BYTES = 2_000_000 }
}
