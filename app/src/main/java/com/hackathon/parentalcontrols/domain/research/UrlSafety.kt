package com.hackathon.parentalcontrols.domain.research

import java.net.InetAddress
import java.net.URI
import java.net.UnknownHostException

/**
 * URLs come from an AI model, i.e. untrusted. Only plain https to a public host is allowed, so a
 * poisoned or hallucinated URL cannot make the phone probe its own network (SSRF) or leak data.
 * [publicAddresses] is also used as the DNS step of the real connection, so the addresses that were
 * checked are exactly the addresses that get connected to (no DNS-rebinding window).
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
        return try { publicAddresses(host, resolver); Result.success(uri) } catch (e: UnknownHostException) { Result.failure(IllegalArgumentException(e.message ?: "Unsafe host")) }
    }

    /** Resolves [host] and returns its addresses only if EVERY one is public; otherwise throws. */
    fun publicAddresses(host: String, resolver: Resolver = systemResolver): List<InetAddress> {
        val addrs = try { resolver.resolve(host) } catch (e: Exception) { throw UnknownHostException("Host does not resolve") }
        if (addrs.isEmpty()) throw UnknownHostException("Host does not resolve")
        if (addrs.any { !isPublic(it) }) throw UnknownHostException("Resolves to a private or reserved address")
        return addrs
    }

    /** False for loopback, private, link-local, CGNAT, documentation, benchmarking, reserved, multicast and tunnelled-private ranges. */
    fun isPublic(a: InetAddress): Boolean {
        if (a.isAnyLocalAddress || a.isLoopbackAddress || a.isLinkLocalAddress || a.isSiteLocalAddress || a.isMulticastAddress) return false
        val b = a.address.map { it.toInt() and 0xff }
        return if (b.size == 4) isPublicV4(b) else isPublicV6(b)
    }

    private fun isPublicV4(o: List<Int>): Boolean = when {
        o[0] == 0 -> false                                       // "this network"
        o[0] == 10 || (o[0] == 172 && o[1] in 16..31) || (o[0] == 192 && o[1] == 168) -> false
        o[0] == 100 && o[1] in 64..127 -> false                  // carrier-grade NAT
        o[0] == 127 || (o[0] == 169 && o[1] == 254) -> false
        o[0] == 192 && o[1] == 0 && o[2] == 0 -> false           // IETF protocol assignments
        o[0] == 192 && o[1] == 0 && o[2] == 2 -> false           // TEST-NET-1
        o[0] == 192 && o[1] == 88 && o[2] == 99 -> false         // 6to4 relay
        o[0] == 198 && o[1] in 18..19 -> false                   // benchmarking
        o[0] == 198 && o[1] == 51 && o[2] == 100 -> false        // TEST-NET-2
        o[0] == 203 && o[1] == 0 && o[2] == 113 -> false         // TEST-NET-3
        o[0] >= 224 -> false                                     // multicast and reserved (incl. 240/4, broadcast)
        else -> true
    }

    private fun isPublicV6(o: List<Int>): Boolean {
        fun v4(i: Int) = listOf(o[i], o[i + 1], o[i + 2], o[i + 3])
        return when {
            (o[0] and 0xfe) == 0xfc -> false                                           // fc00::/7 unique local
            o[0] == 0xfe && (o[1] and 0xc0) == 0x80 -> false                           // fe80::/10 link-local
            o[0] == 0x20 && o[1] == 0x02 -> isPublicV4(v4(2))                          // 2002::/16 6to4: check embedded IPv4
            o[0] == 0x00 && o[1] == 0x64 && o[2] == 0xff && o[3] == 0x9b && o.subList(4, 12).all { it == 0 } -> isPublicV4(v4(12)) // 64:ff9b::/96 NAT64
            o[0] == 0x20 && o[1] == 0x01 && o[2] == 0x0d && o[3] == 0xb8 -> false      // 2001:db8::/32 documentation
            o[0] == 0x20 && o[1] == 0x01 && o[2] == 0x00 && o[3] == 0x00 -> false      // 2001::/32 Teredo
            o[0] == 0x01 && o[1] == 0x00 && o.subList(2, 8).all { it == 0 } -> false   // 100::/64 discard
            else -> true
        }
    }
}
