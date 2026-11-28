package studio.acmenra.control.feature.events.presentation.components

import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class MediaUrlValidatorTest {
    @Test
    fun testValidHttpsUrlWithDefaultAllowlist() {
        assertTrue(MediaUrlValidator.isValidMediaUrl("https://cdn.control.studio/events/123/video.mp4"))
        assertTrue(MediaUrlValidator.isValidMediaUrl("https://media.control.studio/preview/thumb.jpg"))
        assertTrue(MediaUrlValidator.isValidMediaUrl("https://sub.media.control.studio/img.png"))
        assertTrue(MediaUrlValidator.isValidMediaUrl("https://24ai.tech/video.mp4"))
        assertTrue(MediaUrlValidator.isValidMediaUrl("https://storage.yandexcloud.net/bucket/obj.mp4"))
        assertTrue(MediaUrlValidator.isValidMediaUrl("https://sub.storage.yandexcloud.net/file"))
    }

    @Test
    fun testRejectNonHttpsSchemes() {
        assertFalse(MediaUrlValidator.isValidMediaUrl("http://cdn.control.studio/video.mp4"))
        assertFalse(MediaUrlValidator.isValidMediaUrl("ftp://cdn.control.studio/video.mp4"))
        assertFalse(MediaUrlValidator.isValidMediaUrl("javascript:alert(1)"))
        assertFalse(MediaUrlValidator.isValidMediaUrl("data:text/html,test"))
        assertFalse(MediaUrlValidator.isValidMediaUrl("file:///etc/passwd"))
    }

    @Test
    fun testRejectUserInfo() {
        assertFalse(MediaUrlValidator.isValidMediaUrl("https://user:pass@cdn.control.studio/video.mp4"))
        assertFalse(MediaUrlValidator.isValidMediaUrl("https://admin@cdn.control.studio/video.mp4"))
    }

    @Test
    fun testRejectInvalidPorts() {
        assertTrue(MediaUrlValidator.isValidMediaUrl("https://cdn.control.studio:443/video.mp4"))
        assertTrue(MediaUrlValidator.isValidMediaUrl("https://cdn.control.studio:8443/video.mp4"))
        assertFalse(MediaUrlValidator.isValidMediaUrl("https://cdn.control.studio:0/video.mp4"))
        assertFalse(MediaUrlValidator.isValidMediaUrl("https://cdn.control.studio:65536/video.mp4"))
        assertFalse(MediaUrlValidator.isValidMediaUrl("https://cdn.control.studio:-1/video.mp4"))
        assertFalse(MediaUrlValidator.isValidMediaUrl("https://cdn.control.studio:abc/video.mp4"))
    }

    @Test
    fun testRejectWhitespaceAndControlCharacters() {
        assertFalse(MediaUrlValidator.isValidMediaUrl("https://cdn.control.studio/video .mp4"))
        assertFalse(MediaUrlValidator.isValidMediaUrl("https://cdn.control.studio/video\n.mp4"))
        assertFalse(MediaUrlValidator.isValidMediaUrl("https://cdn.control.studio/video\t.mp4"))
        assertFalse(MediaUrlValidator.isValidMediaUrl(" https://cdn.control.studio/video.mp4"))
        assertFalse(MediaUrlValidator.isValidMediaUrl("https://cdn.control.studio/video.mp4 "))
    }

    @Test
    fun testRejectOverLengthUrl() {
        val longPath = "a".repeat(2048)
        assertFalse(MediaUrlValidator.isValidMediaUrl("https://cdn.control.studio/$longPath"))
    }

    @Test
    fun testHostLookalikeRejection() {
        val exactAllowlist = setOf("cdn.control.studio", "example.com")
        // Exact allowlist lookalikes
        assertFalse(MediaUrlValidator.isValidMediaUrl("https://notcdn.control.studio/video.mp4", exactAllowlist))
        assertFalse(MediaUrlValidator.isValidMediaUrl("https://cdn.control.studio.evil.com/video.mp4", exactAllowlist))
        assertFalse(MediaUrlValidator.isValidMediaUrl("https://evil-control.studio/video.mp4", exactAllowlist))
        assertFalse(MediaUrlValidator.isValidMediaUrl("https://control.studio.attacker.org/video.mp4", exactAllowlist))
        assertFalse(MediaUrlValidator.isValidMediaUrl("https://evilexample.com/video.mp4", exactAllowlist))
        assertFalse(MediaUrlValidator.isValidMediaUrl("https://example.com.attacker.test/video.mp4", exactAllowlist))

        // Wildcard allowlist lookalikes
        val wildcardAllowlist = setOf("*.control.studio")
        assertFalse(MediaUrlValidator.isValidMediaUrl("https://fakecontrol.studio/video.mp4", wildcardAllowlist))
        assertFalse(
            MediaUrlValidator.isValidMediaUrl("https://control.studio.attacker.com/video.mp4", wildcardAllowlist),
        )
        assertFalse(
            MediaUrlValidator.isValidMediaUrl("https://sub.control.studio.attacker.com/video.mp4", wildcardAllowlist),
        )
    }

    @Test
    fun testCustomAllowlistExactAndWildcard() {
        val allowlist = setOf("exact.domain.com", "*.wildcard.org")

        assertTrue(MediaUrlValidator.isValidMediaUrl("https://exact.domain.com/path", allowlist))
        assertFalse(MediaUrlValidator.isValidMediaUrl("https://sub.exact.domain.com/path", allowlist))

        assertTrue(MediaUrlValidator.isValidMediaUrl("https://sub.wildcard.org/path", allowlist))
        assertTrue(MediaUrlValidator.isValidMediaUrl("https://deep.sub.wildcard.org/path", allowlist))
        assertTrue(MediaUrlValidator.isValidMediaUrl("https://wildcard.org/path", allowlist))
        assertFalse(MediaUrlValidator.isValidMediaUrl("https://notwildcard.org/path", allowlist))
        assertFalse(MediaUrlValidator.isValidMediaUrl("https://wildcard.org.fake/path", allowlist))
    }

    @Test
    fun testEmptyAllowlistFailsClosed() {
        assertFalse(MediaUrlValidator.isValidMediaUrl("https://cdn.control.studio/video.mp4", emptySet()))
    }

    @Test
    fun testRejectMalformedDnsLabels() {
        assertFalse(MediaUrlValidator.isValidMediaUrl("https://-badhost.control.studio/video.mp4"))
        assertFalse(MediaUrlValidator.isValidMediaUrl("https://badhost-.control.studio/video.mp4"))
        assertFalse(MediaUrlValidator.isValidMediaUrl("https://bad..host.control.studio/video.mp4"))
    }

    @Test
    fun testAllowLoopbackHttpForLocalMockAndDevelopment() {
        assertTrue(MediaUrlValidator.isValidMediaUrl("http://localhost:9091/Big_Buck_Bunny_720_10s_1MB%20%281%29.mp4"))
        assertTrue(MediaUrlValidator.isValidMediaUrl("http://127.0.0.1:8080/preview.jpg"))
        assertTrue(MediaUrlValidator.isValidMediaUrl("https://localhost/video.mp4"))
        assertFalse(MediaUrlValidator.isValidMediaUrl("http://localhost:-1/video.mp4"))
        assertFalse(MediaUrlValidator.isValidMediaUrl("http://localhost:99999/video.mp4"))
    }
}
