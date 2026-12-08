package studio.acmenra.control.core.ui.components

import androidx.compose.runtime.Composable

/**
 * Платформенный перехват системного действия Back (Android).
 * На Web (WasmJS) является no-op — для возврата используется визуальная кнопка «Назад» и URL hash.
 */
@Composable
expect fun PlatformBackHandler(
    enabled: Boolean,
    onBack: () -> Unit,
)
