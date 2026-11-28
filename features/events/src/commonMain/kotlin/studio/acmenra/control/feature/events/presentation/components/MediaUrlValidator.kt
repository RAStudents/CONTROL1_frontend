package studio.acmenra.control.feature.events.presentation.components

import io.ktor.http.URLProtocol
import io.ktor.http.Url

internal object MediaUrlValidator {
    const val MAX_URL_LENGTH = 2048

    val DEFAULT_ALLOWED_CDN_HOSTS: Set<String> =
        setOf(
            "cdn.control.studio",
            "*.control.studio",
            "control.acmenra.studio",
            "*.control.acmenra.studio",
            "test-videos.co.uk",
            "*.test-videos.co.uk",
            "24ai.tech",
            "*.24ai.tech",
            "example.com",
            "*.example.com",
            "storage.yandexcloud.net",
            "*.storage.yandexcloud.net",
            "localhost",
            "127.0.0.1",
        )

    fun isValidMediaUrl(
        url: String?,
        allowedCdnHosts: Set<String> = DEFAULT_ALLOWED_CDN_HOSTS,
    ): Boolean {
        if (url.isNullOrBlank()) return false
        if (url.length > MAX_URL_LENGTH) return false
        if (allowedCdnHosts.isEmpty()) return false

        // Reject whitespace or control characters anywhere in the URL string
        for (i in 0 until url.length) {
            val c = url[i]
            if (c <= ' ' || c.code == 0x7F || c.code < 0x20) {
                return false
            }
        }

        val isHttps = url.startsWith("https://", ignoreCase = true)
        val isHttp = url.startsWith("http://", ignoreCase = true)
        if (!isHttps && !isHttp) {
            return false
        }

        // Scheme and authority inspection
        val afterScheme = if (isHttps) url.substring(8) else url.substring(7)
        val slashIndex = afterScheme.indexOf('/')
        val questionIndex = afterScheme.indexOf('?')
        val hashIndex = afterScheme.indexOf('#')

        var authorityEnd = afterScheme.length
        if (slashIndex in 0 until authorityEnd) authorityEnd = slashIndex
        if (questionIndex in 0 until authorityEnd) authorityEnd = questionIndex
        if (hashIndex in 0 until authorityEnd) authorityEnd = hashIndex

        val authority = afterScheme.substring(0, authorityEnd)
        if (authority.isBlank()) return false

        // User info check: reject any '@'
        if (authority.contains('@')) return false

        // Port check on authority string: if ':' present, port must be valid decimal in 1..65535
        val colonIndex = authority.lastIndexOf(':')
        if (colonIndex != -1) {
            val portStr = authority.substring(colonIndex + 1)
            val parsedPort = portStr.toIntOrNull() ?: return false
            if (parsedPort <= 0 || parsedPort > 65535) return false
        }

        // Parse with Ktor Url
        val parsedUrl =
            try {
                Url(url)
            } catch (_: Throwable) {
                return false
            }

        val host = parsedUrl.host.trim().lowercase()
        if (host.isEmpty()) return false

        val isLoopback = host == "localhost" || host == "127.0.0.1" || host == "::1" || host == "[::1]"
        if (isHttp && !isLoopback) return false
        if (parsedUrl.protocol != URLProtocol.HTTPS && !(parsedUrl.protocol == URLProtocol.HTTP && isLoopback)) {
            return false
        }
        if (!parsedUrl.user.isNullOrEmpty() || !parsedUrl.password.isNullOrEmpty()) return false

        // Port check: must be either default (-1 / 443 / 80) or in 1..65535
        val port = parsedUrl.port
        if (port != -1 && port != 443 && port != 80) {
            if (port <= 0 || port > 65535) return false
        }

        // Host DNS / IP syntax validation
        if (!isValidHost(host)) return false

        // CDN allowlist matching
        return matchesAllowlist(host, allowedCdnHosts)
    }

    private fun isValidHost(host: String): Boolean {
        // Loopback host support for local development / testing
        if (host == "localhost" || host == "127.0.0.1") return true
        // Reject leading or trailing dots, consecutive dots
        if (host.startsWith('.') || host.endsWith('.') || host.contains("..")) return false

        // Check for IPv6: enclosed in brackets or valid hex/colons
        if (host.startsWith('[') && host.endsWith(']')) {
            val ipv6 = host.substring(1, host.length - 1)
            return ipv6.split(':').all { segment ->
                segment.isEmpty() ||
                    (segment.length <= 4 && segment.all { it.isDigit() || it in 'a'..'f' || it in 'A'..'F' })
            }
        }

        val labels = host.split('.')
        if (labels.size < 2) return false // Require at least domain.tld

        for (label in labels) {
            if (label.isEmpty() || label.length > 63) return false
            if (label.startsWith('-') || label.endsWith('-')) return false
            for (i in 0 until label.length) {
                val c = label[i]
                if (!c.isLetterOrDigit() && c != '-') return false
            }
        }

        return true
    }

    private fun matchesAllowlist(
        host: String,
        allowedCdnHosts: Set<String>,
    ): Boolean {
        for (pattern in allowedCdnHosts) {
            val cleanPattern = pattern.trim().lowercase()
            if (cleanPattern.startsWith("*.")) {
                val suffix = cleanPattern.substring(1) // e.g. ".wildcard.org"
                val apex = cleanPattern.substring(2) // e.g. "wildcard.org"
                if (host == apex) return true
                if (host.endsWith(suffix) && host.length > suffix.length) {
                    val prefix = host.substring(0, host.length - suffix.length)
                    // Prefix must not end with a dot (avoid double dot like "..example.com")
                    if (!prefix.endsWith('.')) {
                        return true
                    }
                }
            } else {
                if (host == cleanPattern) {
                    return true
                }
            }
        }
        return false
    }
}
