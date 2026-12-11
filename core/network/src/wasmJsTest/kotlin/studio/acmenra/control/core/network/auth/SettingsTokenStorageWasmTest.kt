package studio.acmenra.control.core.network.auth

import studio.acmenra.control.core.network.model.TokenPair
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class SettingsTokenStorageWasmTest {
    @Test
    fun memorySessionClearsLegacyTokensAndExpiresOnReload() {
        val legacy = SettingsTokenStorage()
        val pair = TokenPair(accessToken = "access", refreshToken = "refresh")
        legacy.saveTokens(pair)
        val session = BrowserTokenStorage()
        assertNull(legacy.getTokens())
        session.saveTokens(pair)
        assertEquals(pair, session.getTokens())
        assertNull(legacy.getTokens())
        assertNull(BrowserTokenStorage().getTokens())
        session.clear()
        assertNull(session.getTokens())
    }
}
