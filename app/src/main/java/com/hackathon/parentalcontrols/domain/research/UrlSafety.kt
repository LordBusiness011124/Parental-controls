package com.hackathon.parentalcontrols.domain.research

import java.net.InetAddress
import java.net.URI

/**
 * URLs come from an AI model, i.e. untrusted. Only plain https to a public host is allowed, so a
 * poisoned or hallucinated URL cannot make the phone probe its own network (SSRF) or leak data.
 */
object UrlSafety {
    fun interface Resolver { fun resolve(host: String): List<InetAddress> }

    val systemResolver = Resolver { InetAddress.getAllByName(it).toList() }

    fun check(raw: String, resolver: Resolver = systemResolver): Result<URI> {
        if (raw.length > 500) return Result.failure(IllegalArgumentException("URL too long"))
        val uri = try { URI(raw.trim()) } catch (e: Exception) { return Result.failure(IllegalArgumentException("Malformed URL")) }
        if (uri.scheme != "https") return Result.failure(IllegalArgumentException("Only https is allowed"))
        if (uri.userInfo != null) return Result.failure(IllegalArgumentException("Credentials in URL"))
        val host = uri.host?.lowercase() ?: return Result.failure(IllegalArgumentException("No host"))
        if (uri.port != -1 && uri.port != 443) return Result.failure(IllegalArgumentException("Non-standard port"))
        if (host == "localhost" || host.endsWith(".local") || host.endsWith(".internal") || !host.contains('.')) return Result.failure(IllegalArgumentException("Not a public host"))
        if (Regex("^[0-9.]+$").matches(host) || host.contains(':')) return Result.failure(IllegalArgumentException("IP literal"))
        val addrs = try { resolver.resolve(host) } catch (e: Exception) { return Result.failure(IllegalArgumentException("Host does not resolve")) }
        if (addrs.isEmpty() || addrs.any { it.isAnyLocalAddress || it.isLoopbackAddress || it.isLinkLocalAddress || it.isSiteLocalAddress || it.isMulticastAddress || isUniqueLocalV6(it) }) {
            return Result.failure(IllegalArgumentException("Resolves to a private address"))
        }
        return Result.success(uri)
    }

    private fun isUniqueLocalV6(a: InetAddress) = a.address.size == 16 && (a.address[0].toInt() and 0xfe) == 0xfc
}
