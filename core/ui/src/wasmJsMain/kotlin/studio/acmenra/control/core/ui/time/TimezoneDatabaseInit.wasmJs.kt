@file:OptIn(kotlin.js.ExperimentalWasmJsInterop::class)

package studio.acmenra.control.core.ui.time

@JsModule("@js-joda/timezone")
external object JsJodaTimeZoneModule

actual fun ensureTimezoneDatabaseInitialized() {
    JsJodaTimeZoneModule
}
