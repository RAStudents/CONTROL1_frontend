package studio.acmenra.control.core.ui.components

import androidx.compose.runtime.Composable

@Composable
expect fun ObserveScreenVisibility(onVisibilityChanged: (Boolean) -> Unit)
