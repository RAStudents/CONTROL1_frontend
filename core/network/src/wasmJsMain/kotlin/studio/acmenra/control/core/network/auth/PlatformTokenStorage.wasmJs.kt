package studio.acmenra.control.core.network.auth

import org.koin.core.scope.Scope
import studio.acmenra.control.core.network.model.TokenPair

internal actual fun Scope.platformTokenStorage(): TokenStorage = BrowserTokenStorage()

internal class BrowserTokenStorage : TokenStorage {
    private var tokens: TokenPair? = null

    init {
        SettingsTokenStorage().clear()
    }

    override fun getTokens(): TokenPair? = tokens

    override fun saveTokens(tokens: TokenPair) {
        require(tokens.isValid())
        this.tokens = tokens
    }

    override fun clear() {
        tokens = null
    }
}
