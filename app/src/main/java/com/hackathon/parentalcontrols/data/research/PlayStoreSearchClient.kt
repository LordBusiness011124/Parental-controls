package com.hackathon.parentalcontrols.data.research

import com.hackathon.parentalcontrols.domain.research.AppSearch
import com.hackathon.parentalcontrols.domain.research.AppSearchResult
import com.hackathon.parentalcontrols.domain.research.PlayStoreSearchParser
import com.hackathon.parentalcontrols.domain.research.UrlSafety
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.Dns
import okhttp3.HttpUrl.Companion.toHttpUrl
import okhttp3.OkHttpClient
import okhttp3.Request
import okio.Buffer
import java.net.InetAddress
import java.util.concurrent.TimeUnit

/**
 * Searches Google Play by app name so a child can type a name and tap a result, instead of pasting a link.
 * The only thing sent is the search words, to play.google.com over https (same DNS safety rules as [HttpPageFetcher]).
 * Unofficial: Google Play has no search API, so any failure returns null and the UI offers the paste-a-link fallback.
 */
class PlayStoreSearchClient(private val resolver: UrlSafety.Resolver = UrlSafety.systemResolver) : AppSearch {
    private val client = OkHttpClient.Builder()
        .followRedirects(false).followSslRedirects(false)
        .connectTimeout(8, TimeUnit.SECONDS).readTimeout(10, TimeUnit.SECONDS).callTimeout(15, TimeUnit.SECONDS)
        .dns(object : Dns {
            override fun lookup(hostname: String): List<InetAddress> = UrlSafety.publicAddresses(hostname, resolver)
        })
        .build()

    override suspend fun search(query: String): List<AppSearchResult>? = withContext(Dispatchers.IO) {
        val q = query.trim().take(60)
        if (q.length < 2) return@withContext emptyList()
        val url = "https://play.google.com/store/search".toHttpUrl().newBuilder()
            .addQueryParameter("q", q).addQueryParameter("c", "apps").addQueryParameter("hl", "en").addQueryParameter("gl", "us").build()
        val request = Request.Builder().url(url)
            .header("User-Agent", "FamilyAppCheck/0.1 (parental-controls app search; read-only)")
            .header("Accept-Language", "en").build()
        try {
            client.newCall(request).execute().use { resp ->
                if (resp.code != 200) return@withContext null
                val source = resp.body?.source() ?: return@withContext null
                val buf = Buffer()
                while (buf.size < MAX_BYTES && source.read(buf, 8192) != -1L) { /* read up to the cap */ }
                PlayStoreSearchParser.parse(buf.readUtf8())
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            null
        }
    }

    companion object { const val MAX_BYTES = 3_000_000L }
}
