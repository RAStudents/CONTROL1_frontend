package studio.acmenra.control.core.ui.components

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DateRangePicker
import androidx.compose.material3.DateRangePickerState
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import org.jetbrains.compose.resources.stringResource
import studio.acmenra.control.core.ui.generated.resources.Res
import studio.acmenra.control.core.ui.generated.resources.events_date_apply
import studio.acmenra.control.core.ui.generated.resources.events_date_cancel
import studio.acmenra.control.core.ui.generated.resources.events_date_custom_interval
import studio.acmenra.control.core.ui.generated.resources.events_date_picker_title
import studio.acmenra.control.core.ui.generated.resources.events_date_reset
import studio.acmenra.control.core.ui.theme.AmberCorners
import studio.acmenra.control.core.ui.theme.AmberDimens

data class AmberDatePreset(
    val label: String,
    val startMillis: Long,
    val endMillis: Long,
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AmberDateRangeDialog(
    dateRangePickerState: DateRangePickerState,
    presets: List<AmberDatePreset>,
    onDismissRequest: () -> Unit,
    onReset: () -> Unit,
    onApply: (Long?, Long?) -> Unit,
    modifier: Modifier = Modifier,
    zoneLabel: String? = null,
    customInterval: Boolean = false,
    presetsEnabled: Boolean = true,
    requireDate: Boolean = false,
) {
    Dialog(onDismissRequest = onDismissRequest) {
        Card(
            modifier =
                modifier
                    .fillMaxWidth()
                    .heightIn(max = 680.dp),
            shape = RoundedCornerShape(AmberCorners.ExtraLarge),
            colors =
                CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                ),
        ) {
            Column(
                modifier = Modifier.padding(AmberDimens.CardPadding),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = stringResource(Res.string.events_date_picker_title),
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    if (zoneLabel != null) {
                        Surface(
                            shape = RoundedCornerShape(AmberCorners.Small),
                            color = MaterialTheme.colorScheme.secondaryContainer,
                        ) {
                            Text(
                                text = zoneLabel,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSecondaryContainer,
                                modifier =
                                    Modifier.padding(
                                        horizontal = AmberDimens.StatusBadgePaddingHorizontal,
                                        vertical = AmberDimens.StatusBadgePaddingVertical,
                                    ),
                            )
                        }
                    }
                }

                if (customInterval) {
                    Spacer(modifier = Modifier.height(AmberDimens.GapSmall))
                    Surface(
                        shape = RoundedCornerShape(AmberCorners.Small),
                        color = MaterialTheme.colorScheme.tertiaryContainer,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(
                            text = stringResource(Res.string.events_date_custom_interval),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onTertiaryContainer,
                            modifier = Modifier.padding(AmberDimens.GapSmall),
                        )
                    }
                }

                Spacer(modifier = Modifier.height(AmberDimens.GapSmall))

                // Presets row with horizontal scroll to avoid overflow
                Row(
                    modifier =
                        Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(AmberDimens.GapSmall),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    presets.forEach { preset ->
                        val end = dateRangePickerState.selectedEndDateMillis
                        FilterChip(
                            selected =
                                dateRangePickerState.selectedStartDateMillis == preset.startMillis &&
                                    (end == preset.endMillis || end == null && preset.endMillis == preset.startMillis),
                            onClick = { dateRangePickerState.setSelection(preset.startMillis, preset.endMillis) },
                            enabled = presetsEnabled,
                            label = { Text(preset.label) },
                        )
                    }
                }

                Spacer(modifier = Modifier.height(AmberDimens.GapSmall))

                // DateRangePicker from M3
                DateRangePicker(
                    state = dateRangePickerState,
                    title = null,
                    headline = null,
                    showModeToggle = false,
                    modifier =
                        Modifier
                            .fillMaxWidth()
                            .weight(1f, fill = false),
                )

                Spacer(modifier = Modifier.height(AmberDimens.GapMedium))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    TextButton(onClick = {
                        onReset()
                        onDismissRequest()
                    }) {
                        Text(stringResource(Res.string.events_date_reset))
                    }

                    Row {
                        TextButton(onClick = onDismissRequest) {
                            Text(stringResource(Res.string.events_date_cancel))
                        }
                        Spacer(modifier = Modifier.width(AmberDimens.GapSmall))

                        val startMillis = dateRangePickerState.selectedStartDateMillis
                        val endMillis = dateRangePickerState.selectedEndDateMillis
                        val canApply = !(customInterval || requireDate) || startMillis != null || endMillis != null

                        TextButton(
                            onClick = {
                                onApply(startMillis, endMillis)
                                onDismissRequest()
                            },
                            enabled = canApply,
                        ) {
                            Text(stringResource(Res.string.events_date_apply))
                        }
                    }
                }
            }
        }
    }
}
