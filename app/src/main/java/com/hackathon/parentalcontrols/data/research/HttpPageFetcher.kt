package com.hackathon.parentalcontrols.data.research

import com.hackathon.parentalcontrols.domain.research.FetchResult
import com.hackathon.parentalcontrols.domain.research.PageFetcher
import com.hackathon.parentalcontrols.domain.research.PageText
import com.hackathon.parentalcontrols.domain.research.UrlSafety
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.Dns
import okhttp3.OkHttpClient
import okhttp3.Request
import okio.Buffer
import okio.buffer
import okio.source
import java.net.InetAddress
import java.util.concurrent.TimeUnit

/**
 * Reads public pages with an honest user agent. Respects refusals: a site that blocks automated
 * access simply yields no evidence. Safety properties:
 *  - the DNS step itself rejects any non-public address, so the connection can only go to addresses that were checked
 *    (no check-then-connect gap for DNS rebinding); redirects are followed manually and each hop re-validated;
 *  - https on port 443 only, no credentials, whole-call deadline, size cap on the decoded body, text content types only.
 */
class HttpPageFetcher(private val resolver: UrlSafety.Resolver = UrlSafety.systemResolver) : PageFetcher {
    private val client = OkHttpClient.Builder()
        .followRedirects(false).followSslRedirects(false)
        .connectTimeout(10, TimeUnit.SECONDS).readTimeout(15, TimeUnit.SECONDS).callTimeout(CALL_TIMEOUT_SECONDS, TimeUnit.SECONDS)
        .dns(object : Dns {
            override fun lookup(hostname: String): List<InetAddress> = UrlSafety.publicAddresses(hostname, resolver)
        })
        .build()

    override suspend fun fetch(url: String): FetchResult = withContext(Dispatchers.IO) {
        var current = url
        repeat(MAX_REDIRECTS + 1) {
            val uri = UrlSafety.check(current, resolver).getOrElse { return@withContext FetchResult.Failed(it.message ?: "Unsafe URL") }
            val request = Request.Builder().url(uri.toString())
                .header("User-Agent", "FamilyAppCheck/0.1 (parental-controls research; read-only)")
                .header("Accept", "text/html,text/plain;q=0.9").header("Accept-Language", "en").build()
            try {
                client.newCall(request).execute().use { resp ->
                    val code = resp.code
                    if (code in 300..399) {
                        val loc = resp.header("Location") ?: return@withContext FetchResult.Failed("Redirect without location")
                        current = uri.resolve(loc).toString()
                        return@repeat
                    }
                    if (code != 200) return@withContext FetchResult.Failed("HTTP $code")
                    val type = resp.header("Content-Type")?.lowercase().orEmpty()
                    if (!(type.startsWith("text/html") || type.startsWith("text/plain") || type.startsWith("application/xhtml"))) return@withContext FetchResult.Failed("Unsupported content type")
                    val raw = readCapped(resp.body!!.source(), MAX_BYTES)
                    val bytes = if (raw.size >= 2 && raw[0] == 0x1f.toByte() && raw[1] == 0x8b.toByte())   // some servers send gzip without the header
                        java.util.zip.GZIPInputStream(raw.inputStream()).use { gz -> readCapped(gz.source().buffer(), MAX_BYTES) } else raw
                    val html = String(bytes, Charsets.UTF_8)
                    val text = if (type.startsWith("text/plain")) html else PageText.htmlToText(html)
                    return@withContext FetchResult.Page(current, if (type.startsWith("text/plain")) null else PageText.title(html), text)
                }
            } catch (e: Exception) {
                return@withContext FetchResult.Failed(e.javaClass.simpleName)
            }
        }
        FetchResult.Failed("Too many redirects")
    }

    private fun readCapped(source: okio.BufferedSource, max: Int): ByteArray {
        val out = Buffer()
        while (out.size < max && source.read(out, 8192) != -1L) { /* keep reading up to the cap */ }
        return out.readByteArray(minOf(out.size, max.toLong()))
    }

    companion object { const val MAX_REDIRECTS = 3; const val MAX_BYTES = 2_000_000; const val CALL_TIMEOUT_SECONDS = 25L }
}
