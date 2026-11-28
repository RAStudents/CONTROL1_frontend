package studio.acmenra.control.feature.events.presentation.components

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEvent
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.type

internal class EventViewerShortcutBridge(
    val controller: EventMediaPlayerController,
    val hasValidVideo: Boolean,
    val hasFullscreenMedia: Boolean,
    val isFullscreen: () -> Boolean,
    val toggleFullscreen: () -> Unit,
    val exitFullscreen: () -> Unit,
)

internal class ShortcutBridgeHolder {
    val activeBridge: MutableState<EventViewerShortcutBridge?> = mutableStateOf(null)
    var isTextInputFocused: Boolean = false

    fun register(bridge: EventViewerShortcutBridge) {
        activeBridge.value = bridge
    }

    fun unregister(bridge: EventViewerShortcutBridge) {
        // Identity guard: an outgoing viewer must not unregister a bridge installed by a newer viewer
        if (activeBridge.value === bridge) {
            activeBridge.value = null
        }
    }

    fun handleKey(
        key: Key,
        isKeyDown: Boolean,
        isTextInputFocused: Boolean = this.isTextInputFocused,
        isModalOpen: Boolean = false,
    ): Boolean {
        if (isTextInputFocused || isModalOpen || !isKeyDown) return false
        val bridge = activeBridge.value ?: return false

        return when (key) {
            Key.Spacebar -> {
                if (bridge.hasValidVideo) {
                    bridge.controller.togglePlayPause()
                    true
                } else {
                    false
                }
            }
            Key.DirectionLeft -> {
                if (bridge.hasValidVideo) {
                    bridge.controller.seekBy(-5_000L)
                    true
                } else {
                    false
                }
            }
            Key.DirectionRight -> {
                if (bridge.hasValidVideo) {
                    bridge.controller.seekBy(5_000L)
                    true
                } else {
                    false
                }
            }
            Key.F -> {
                if (bridge.hasFullscreenMedia) {
                    bridge.toggleFullscreen()
                    true
                } else {
                    false
                }
            }
            Key.Escape -> {
                if (bridge.isFullscreen()) {
                    bridge.exitFullscreen()
                    true
                } else {
                    false
                }
            }
            // Do NOT consume Up/Down arrows needed by EventsList
            else -> false
        }
    }

    fun handleKeyEvent(
        event: KeyEvent,
        isTextInputFocused: Boolean = this.isTextInputFocused,
        isModalOpen: Boolean = false,
    ): Boolean =
        handleKey(
            key = event.key,
            isKeyDown = event.type == KeyEventType.KeyDown,
            isTextInputFocused = isTextInputFocused,
            isModalOpen = isModalOpen,
        )
}

internal val LocalShortcutBridgeHolder = compositionLocalOf<ShortcutBridgeHolder?> { null }

@Composable
internal fun RegisterEventViewerShortcutBridge(bridge: EventViewerShortcutBridge) {
    val holder = LocalShortcutBridgeHolder.current ?: return
    DisposableEffect(bridge, holder) {
        holder.register(bridge)
        onDispose {
            holder.unregister(bridge)
        }
    }
}
