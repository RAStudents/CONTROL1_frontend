package studio.acmenra.control.core.network.auth

import org.koin.core.scope.Scope

internal expect fun Scope.platformTokenStorage(): TokenStorage
