package studio.acmenra.control.feature.devices.presentation.platform

import androidx.compose.runtime.Composable

@Composable
expect fun rememberClipboardCopier(): suspend (String) -> Boolean

@Composable
expect fun ObserveScreenVisibility(onVisibilityChanged: (Boolean) -> Unit)
