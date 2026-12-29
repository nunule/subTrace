package com.example.util

import okhttp3.Call
import okhttp3.Dns
import okhttp3.HttpUrl
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import okhttp3.Interceptor
import okhttp3.MediaType
import okhttp3.Response
import okhttp3.ResponseBody
import okio.Buffer
import okio.BufferedSource
import okio.ForwardingSource
import okio.buffer
import java.io.IOException
import java.net.InetAddress
import java.net.URI
import java.net.UnknownHostException
import java.util.Collections
import java.util.Locale
import java.util.WeakHashMap

/**
 * Validates untrusted remote URLs and IP addresses to ensure only public HTTPS endpoints
 * on the standard HTTPS port (443) can be contacted.
 *
 * All URL validation methods are purely synchronous and never perform DNS lookups,
 * making them safe to call on UI threads. DNS-level enforcement is handled on background
 * threads by [PublicOnlyDns].
 */
object PublicUrlValidator {

    const val DEFAULT_MAX_URL_LENGTH = 2048
    const val MAX_ICON_URL_LENGTH = 512

    fun validatePublicHttpsUrl(
        rawUrl: String?,
        maxLength: Int = DEFAULT_MAX_URL_LENGTH
    ): String? {
        val trimmed = rawUrl?.trim().orEmpty()
        if (trimmed.isEmpty() || trimmed.length > maxLength) return null
        if (trimmed.any { it.isWhitespace() || it.isISOControl() }) return null

        val uri = runCatching { URI(trimmed) }.getOrNull() ?: return null
        if (!uri.scheme.equals("https", ignoreCase = true)) return null
        if (uri.rawUserInfo != null || uri.userInfo != null) return null
        if (uri.rawAuthority?.contains('@') == true) return null
        if (uri.port != -1 && uri.port != 443) return null

        val httpUrl = trimmed.toHttpUrlOrNull() ?: return null
        if (!isValidPublicHttpsUrl(httpUrl)) return null

        return trimmed
    }

    fun requirePublicHttpsUrl(
        rawUrl: String,
        maxLength: Int = DEFAULT_MAX_URL_LENGTH
    ): String {
        val trimmed = rawUrl.trim()
        require(trimmed.isNotEmpty() && trimmed.length <= maxLength) { "Invalid URL" }
        require(trimmed.none { it.isWhitespace() || it.isISOControl() }) { "Invalid URL" }

        val uri = runCatching { URI(trimmed) }.getOrNull()
            ?: error("Invalid URL")
        require(uri.scheme.equals("https", ignoreCase = true)) {
            "Only HTTPS URLs are supported"
        }
        require(uri.rawUserInfo == null && uri.userInfo == null && uri.rawAuthority?.contains('@') != true) {
            "URLs with embedded credentials are not allowed"
        }
        require(uri.port == -1 || uri.port == 443) {
            "Only standard HTTPS port (443) is allowed"
        }

        val httpUrl = trimmed.toHttpUrlOrNull() ?: error("Invalid URL")
        require(isValidPublicHttpsUrl(httpUrl)) {
            "Private, loopback, or non-public network URLs are not allowed"
        }
        return trimmed
    }

    fun isValidPublicHttpsUrl(url: HttpUrl): Boolean {
        if (!url.isHttps) return false
        if (url.port != 443) return false
        if (url.username.isNotEmpty() || url.password.isNotEmpty()) return false

        val host = url.host
        if (host.isBlank()) return false
        if (isBlockedHostname(host)) return false

        // Reject IPv6 zone identifiers (e.g. fe80::1%eth0)
        if (host.contains('%')) return false

        // If the host is an IP literal, validate it synchronously without DNS.
        val ipLiteral = parseIpLiteral(host)
        if (ipLiteral != null) {
            return isPublicAddress(ipLiteral)
        }

        // Reject malformed or non-canonical IPv4-like numeric hostnames (e.g. 2130706433, 0x7f.1)
        if (looksLikeNumericHost(host)) return false

        return true
    }

    fun isBlockedHostname(host: String): Boolean {
        val normalized = host.trim().trimEnd('.').lowercase(Locale.US)
        if (normalized.isEmpty()) return true
        return normalized == "localhost" ||
            normalized.endsWith(".localhost") ||
            normalized.endsWith(".local") ||
            normalized.endsWith(".internal")
    }

    fun isPublicAddress(address: InetAddress): Boolean {
        if (address.isAnyLocalAddress ||
            address.isLoopbackAddress ||
            address.isLinkLocalAddress ||
            address.isSiteLocalAddress ||
            address.isMulticastAddress
        ) {
            return false
        }

        val bytes = address.address
        return when (bytes.size) {
            4 -> isPublicIpv4(bytes)
            16 -> isPublicIpv6(bytes)
            else -> false
        }
    }

    private fun isPublicIpv4(bytes: ByteArray): Boolean {
        val b0 = bytes[0].toInt() and 0xFF
        val b1 = bytes[1].toInt() and 0xFF
        val b2 = bytes[2].toInt() and 0xFF

        return when {
            b0 == 0 -> false // 0.0.0.0/8 ("this network")
            b0 == 10 -> false // 10.0.0.0/8 (RFC 1918)
            b0 == 100 && (b1 and 0xC0) == 64 -> false // 100.64.0.0/10 (CGNAT RFC 6598)
            b0 == 127 -> false // 127.0.0.0/8 (loopback)
            b0 == 169 && b1 == 254 -> false // 169.254.0.0/16 (link-local / cloud metadata)
            b0 == 172 && (b1 and 0xF0) == 16 -> false // 172.16.0.0/12 (RFC 1918)
            b0 == 192 && b1 == 0 && b2 == 0 -> false // 192.0.0.0/24 (IETF protocol assignments)
            b0 == 192 && b1 == 0 && b2 == 2 -> false // 192.0.2.0/24 (TEST-NET-1)
            b0 == 192 && b1 == 168 -> false // 192.168.0.0/16 (RFC 1918)
            b0 == 198 && (b1 and 0xFE) == 18 -> false // 198.18.0.0/15 (benchmarking)
            b0 == 198 && b1 == 51 && b2 == 100 -> false // 198.51.100.0/24 (TEST-NET-2)
            b0 == 203 && b1 == 0 && b2 == 113 -> false // 203.0.113.0/24 (TEST-NET-3)
            (b0 and 0xF0) == 224 -> false // 224.0.0.0/4 (multicast)
            (b0 and 0xF0) == 240 -> false // 240.0.0.0/4 (reserved & broadcast 255.255.255.255)
            else -> true
        }
    }

    private fun isPublicIpv6(bytes: ByteArray): Boolean {
        val b0 = bytes[0].toInt() and 0xFF
        val b1 = bytes[1].toInt() and 0xFF

        // Unspecified (::) and loopback (::1)
        val first15Zero = (0 until 15).all { bytes[it].toInt() == 0 }
        if (first15Zero && (bytes[15].toInt() == 0 || bytes[15].toInt() == 1)) {
            return false
        }

        // IPv4-mapped IPv6 (::ffff:0:0/96)
        val isIpv4Mapped = (0 until 10).all { bytes[it].toInt() == 0 } &&
            (bytes[10].toInt() and 0xFF) == 0xFF &&
            (bytes[11].toInt() and 0xFF) == 0xFF
        if (isIpv4Mapped) {
            return isPublicIpv4(bytes.copyOfRange(12, 16))
        }

        // IPv4-compatible IPv6 (::/96)
        val isIpv4Compatible = (0 until 12).all { bytes[it].toInt() == 0 }
        if (isIpv4Compatible) {
            return isPublicIpv4(bytes.copyOfRange(12, 16))
        }

        // NAT64 well-known prefix (64:ff9b::/96)
        val isNat64 = b0 == 0x00 && b1 == 0x64 &&
            (bytes[2].toInt() and 0xFF) == 0xFF &&
            (bytes[3].toInt() and 0xFF) == 0x9B &&
            (4 until 12).all { bytes[it].toInt() == 0 }
        if (isNat64) {
            return isPublicIpv4(bytes.copyOfRange(12, 16))
        }

        // Unique local address (fc00::/7)
        if ((b0 and 0xFE) == 0xFC) return false

        // Link-local (fe80::/10) and deprecated site-local (fec0::/10)
        if (b0 == 0xFE && (b1 and 0xC0) == 0x80) return false
        if (b0 == 0xFE && (b1 and 0xC0) == 0xC0) return false

        // Multicast (ff00::/8)
        if (b0 == 0xFF) return false

        // Discard-only (100::/64)
        if (b0 == 0x01 && b1 == 0x00 && (2 until 8).all { bytes[it].toInt() == 0 }) return false

        // Documentation (2001:db8::/32)
        if (b0 == 0x20 && b1 == 0x01 &&
            (bytes[2].toInt() and 0xFF) == 0x0D &&
            (bytes[3].toInt() and 0xFF) == 0xB8
        ) {
            return false
        }

        return true
    }

    /**
     * Parses a literal IPv4 or IPv6 string into an [InetAddress] without performing DNS lookups.
     * Returns null if [host] is not a literal IP address.
     */
    internal fun parseIpLiteral(host: String): InetAddress? {
        val unwrapped = if (host.startsWith("[") && host.endsWith("]")) {
            host.substring(1, host.length - 1)
        } else {
            host
        }
        if (unwrapped.isEmpty() || unwrapped.contains('%')) return null

        if (unwrapped.contains(':')) {
            val bytes = parseIpv6Bytes(unwrapped) ?: return null
            return runCatching { InetAddress.getByAddress(bytes) }.getOrNull()
        }

        val ipv4Bytes = parseIpv4Bytes(unwrapped) ?: return null
        return runCatching { InetAddress.getByAddress(ipv4Bytes) }.getOrNull()
    }

    private fun parseIpv4Bytes(host: String): ByteArray? {
        val parts = host.split('.')
        if (parts.size != 4) return null
        val bytes = ByteArray(4)
        for (i in 0 until 4) {
            val part = parts[i]
            if (part.isEmpty() || part.length > 3 || !part.all { it.isDigit() }) return null
            val value = part.toIntOrNull() ?: return null
            if (value !in 0..255) return null
            bytes[i] = value.toByte()
        }
        return bytes
    }

    private fun parseIpv6Bytes(host: String): ByteArray? {
        val doubleColonIndex = host.indexOf("::")
        if (doubleColonIndex != -1 && host.indexOf("::", doubleColonIndex + 2) != -1) {
            return null // More than one "::"
        }

        val leftStr: String
        val rightStr: String
        if (doubleColonIndex != -1) {
            leftStr = host.substring(0, doubleColonIndex)
            rightStr = host.substring(doubleColonIndex + 2)
        } else {
            leftStr = host
            rightStr = ""
        }

        val leftGroups = if (leftStr.isEmpty()) emptyList() else parseIpv6Groups(leftStr) ?: return null
        val rightGroups = if (rightStr.isEmpty()) emptyList() else parseIpv6Groups(rightStr) ?: return null

        val totalGroups = leftGroups.size + rightGroups.size
        if (doubleColonIndex == -1) {
            if (totalGroups != 8) return null
        } else {
            if (totalGroups >= 8) return null
        }

        val bytes = ByteArray(16)
        var offset = 0
        for (group in leftGroups) {
            bytes[offset++] = ((group ushr 8) and 0xFF).toByte()
            bytes[offset++] = (group and 0xFF).toByte()
        }
        val missingGroups = 8 - totalGroups
        offset += missingGroups * 2
        for (group in rightGroups) {
            bytes[offset++] = ((group ushr 8) and 0xFF).toByte()
            bytes[offset++] = (group and 0xFF).toByte()
        }
        return bytes
    }

    private fun parseIpv6Groups(segment: String): List<Int>? {
        val tokens = segment.split(':')
        val groups = ArrayList<Int>(tokens.size + 1)
        for (i in tokens.indices) {
            val token = tokens[i]
            if (token.isEmpty()) return null
            if (token.contains('.')) {
                // Embedded IPv4 must be the final token
                if (i != tokens.lastIndex) return null
                val ipv4 = parseIpv4Bytes(token) ?: return null
                val hi = ((ipv4[0].toInt() and 0xFF) shl 8) or (ipv4[1].toInt() and 0xFF)
                val lo = ((ipv4[2].toInt() and 0xFF) shl 8) or (ipv4[3].toInt() and 0xFF)
                groups.add(hi)
                groups.add(lo)
            } else {
                if (token.length > 4) return null
                val value = token.toIntOrNull(16) ?: return null
                if (value !in 0..0xFFFF) return null
                groups.add(value)
            }
        }
        return groups
    }

    private fun looksLikeNumericHost(host: String): Boolean {
        val parts = host.split('.')
        if (parts.isEmpty()) return true
        return parts.all { part ->
            part.isNotEmpty() && (
                part.all { it.isDigit() } ||
                    part.startsWith("0x", ignoreCase = true)
                )
        }
    }
}

/**
 * OkHttp [Dns] implementation that resolves hostnames through [delegate] and rejects
 * any hostname that resolves to a non-public IP address (loopback, RFC 1918, link-local,
 * CGNAT, ULA, unspecified, multicast, or IPv4-mapped IPv6 wrapping a non-public address).
 */
class PublicOnlyDns(
    private val delegate: Dns = Dns.SYSTEM
) : Dns {
    override fun lookup(hostname: String): List<InetAddress> {
        if (PublicUrlValidator.isBlockedHostname(hostname)) {
            throw UnknownHostException("Blocked non-public hostname: $hostname")
        }
        val addresses = delegate.lookup(hostname)
        if (addresses.isEmpty()) {
            throw UnknownHostException("No addresses resolved for $hostname")
        }
        for (address in addresses) {
            if (!PublicUrlValidator.isPublicAddress(address)) {
                throw UnknownHostException("Blocked non-public IP address for $hostname")
            }
        }
        return addresses
    }
}

/**
 * Network interceptor that validates every HTTPS 3xx redirect target against [urlValidator]
 * and enforces a maximum hop count of [maxRedirects].
 *
 * Non-HTTPS redirect responses (e.g. HTTPS -> HTTP) are returned unmodified so OkHttp's
 * `followSslRedirects(false)` setting rejects the downgrade cleanly with the 3xx response
 * without contacting the plaintext target.
 */
class ValidatedRedirectInterceptor(
    private val maxRedirects: Int = DEFAULT_MAX_REDIRECTS,
    private val urlValidator: (HttpUrl) -> Boolean = PublicUrlValidator::isValidPublicHttpsUrl
) : Interceptor {

    private val redirectCounts = Collections.synchronizedMap(WeakHashMap<Call, Int>())

    override fun intercept(chain: Interceptor.Chain): Response {
        val request = chain.request()
        val response = chain.proceed(request)

        if (!response.isRedirect) {
            return response
        }

        val location = response.header("Location") ?: return response
        val targetUrl = request.url.resolve(location)
        if (targetUrl == null) {
            response.close()
            throw IOException("Invalid redirect location")
        }

        // Let OkHttp's followSslRedirects(false) handle cross-protocol downgrades (e.g. HTTPS -> HTTP)
        // by returning the 3xx response without following it.
        if (!targetUrl.isHttps) {
            return response
        }

        val call = chain.call()
        val nextCount = synchronized(redirectCounts) {
            val current = redirectCounts[call] ?: 0
            val updated = current + 1
            redirectCounts[call] = updated
            updated
        }
        if (nextCount > maxRedirects) {
            response.close()
            throw IOException("Too many redirects (max $maxRedirects)")
        }

        if (!urlValidator(targetUrl)) {
            response.close()
            throw IOException("Blocked redirect to non-public or disallowed URL: ${targetUrl.host}")
        }

        return response
    }

    companion object {
        const val DEFAULT_MAX_REDIRECTS = 3
    }
}

/**
 * Interceptor that enforces an upper bound of [maxBytes] on HTTP response bodies,
 * rejecting both oversized `Content-Length` headers and chunked streams exceeding the limit.
 */
class MaxResponseSizeInterceptor(
    private val maxBytes: Long
) : Interceptor {

    override fun intercept(chain: Interceptor.Chain): Response {
        val response = chain.proceed(chain.request())
        val contentLengthHeader = response.header("Content-Length")?.toLongOrNull()
        if (contentLengthHeader != null && contentLengthHeader > maxBytes) {
            response.close()
            throw IOException("Response exceeds maximum allowed size of $maxBytes bytes")
        }

        val body = response.body ?: return response
        if (body.contentLength() > maxBytes) {
            response.close()
            throw IOException("Response exceeds maximum allowed size of $maxBytes bytes")
        }

        val boundedBody = BoundedResponseBody(body, maxBytes)
        return response.newBuilder().body(boundedBody).build()
    }

    private class BoundedResponseBody(
        private val delegate: ResponseBody,
        private val maxBytes: Long
    ) : ResponseBody() {
        private val boundedSource: BufferedSource = object : ForwardingSource(delegate.source()) {
            private var totalBytesRead = 0L

            override fun read(sink: Buffer, byteCount: Long): Long {
                val bytesRead = super.read(sink, byteCount)
                if (bytesRead != -1L) {
                    totalBytesRead += bytesRead
                    if (totalBytesRead > maxBytes) {
                        throw IOException("Response exceeds maximum allowed size of $maxBytes bytes")
                    }
                }
                return bytesRead
            }
        }.buffer()

        override fun contentType(): MediaType? = delegate.contentType()

        override fun contentLength(): Long = delegate.contentLength()

        override fun source(): BufferedSource = boundedSource

        override fun close() {
            delegate.close()
        }
    }
}
