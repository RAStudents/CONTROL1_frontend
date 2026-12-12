package studio.acmenra.control.feature.events.presentation.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.PlainTooltip
import androidx.compose.material3.Text
import androidx.compose.material3.TooltipBox
import androidx.compose.material3.TooltipDefaults
import androidx.compose.material3.rememberTooltipState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import org.jetbrains.compose.resources.painterResource
import studio.acmenra.control.core.ui.generated.resources.Res
import studio.acmenra.control.core.ui.generated.resources.ic_close
import studio.acmenra.control.core.ui.generated.resources.ic_search
import studio.acmenra.control.core.ui.theme.AmberCorners
import studio.acmenra.control.core.ui.theme.AmberDimens

/**
 * Controlled Material 3 ID field.
 *
 * Keep debounce outside this composable (normally in the ViewModel). The field only emits raw
 * edits and explicit commits. `onClear` must synchronously cancel/flush any pending debounce and
 * commit an empty query, so an older delayed value cannot re-apply after clearing.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun EventIdOutlinedField(
    value: String,
    label: String,
    placeholder: String,
    clearTooltip: String,
    onValueChange: (String) -> Unit,
    onCommit: (String) -> Unit,
    onClear: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val shortcutHolder = LocalShortcutBridgeHolder.current
    val interactionSource = remember { MutableInteractionSource() }
    val isFocused by interactionSource.collectIsFocusedAsState()
    LaunchedEffect(isFocused, shortcutHolder) {
        shortcutHolder?.isTextInputFocused = isFocused
    }
    DisposableEffect(shortcutHolder) {
        onDispose {
            shortcutHolder?.isTextInputFocused = false
        }
    }
    val focusManager = LocalFocusManager.current
    val leadingTint by animateColorAsState(
        targetValue = if (isFocused) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
        animationSpec = tween(durationMillis = 180),
        label = "events-id-leading-icon-tint",
    )

    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        modifier = modifier.fillMaxWidth().height(AmberDimens.EventsFilterFieldHeight),
        interactionSource = interactionSource,
        textStyle = MaterialTheme.typography.bodyMedium,
        label = { Text(text = label, maxLines = 1, overflow = TextOverflow.Ellipsis) },
        placeholder = { Text(text = placeholder, maxLines = 1, overflow = TextOverflow.Ellipsis) },
        leadingIcon = {
            Icon(
                painter = painterResource(Res.drawable.ic_search),
                contentDescription = null,
                tint = leadingTint,
            )
        },
        trailingIcon = {
            // Keep a constant 48dp action slot. AnimatedContent changes only its contents, not
            // the field's measure result, so the text/cursor and neighbouring fields do not jump.
            Box(
                modifier = Modifier.size(AmberDimens.EventsFieldActionSlot),
                contentAlignment = Alignment.Center,
            ) {
                AnimatedContent(
                    targetState = value.isNotEmpty(),
                    transitionSpec = {
                        (fadeIn(tween(140)) + scaleIn(initialScale = 0.92f, animationSpec = tween(140))) togetherWith
                            (fadeOut(tween(100)) + scaleOut(targetScale = 0.92f, animationSpec = tween(100)))
                    },
                    label = "events-id-clear-action",
                ) { visible ->
                    if (visible) {
                        TooltipBox(
                            positionProvider = TooltipDefaults.rememberPlainTooltipPositionProvider(),
                            tooltip = { PlainTooltip { Text(clearTooltip) } },
                            state = rememberTooltipState(),
                        ) {
                            IconButton(
                                onClick = {
                                    onValueChange("")
                                    onClear()
                                    focusManager.clearFocus(force = true)
                                },
                                modifier = Modifier.size(AmberDimens.EventsFieldActionSlot),
                            ) {
                                Icon(
                                    painter = painterResource(Res.drawable.ic_close),
                                    contentDescription = clearTooltip,
                                )
                            }
                        }
                    } else {
                        Spacer(Modifier.fillMaxSize())
                    }
                }
            }
        },
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Text, imeAction = ImeAction.Done),
        keyboardActions =
            KeyboardActions(
                onDone = {
                    onCommit(value.trim())
                    focusManager.clearFocus()
                },
            ),
        shape = RoundedCornerShape(AmberCorners.Medium),
        colors =
            OutlinedTextFieldDefaults.colors(
                focusedBorderColor = MaterialTheme.colorScheme.primary,
                unfocusedBorderColor = MaterialTheme.colorScheme.outline,
                focusedLabelColor = MaterialTheme.colorScheme.primary,
                unfocusedLabelColor = MaterialTheme.colorScheme.onSurfaceVariant,
                cursorColor = MaterialTheme.colorScheme.primary,
            ),
    )
}
