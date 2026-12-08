@file:OptIn(kotlin.js.ExperimentalWasmJsInterop::class)

package studio.acmenra.control.feature.users.domain.model

@JsModule("@js-joda/timezone")
external object JsJodaTimeZoneModule

actual fun ensureUsersTimezoneDatabaseInitialized() {
    JsJodaTimeZoneModule
}
