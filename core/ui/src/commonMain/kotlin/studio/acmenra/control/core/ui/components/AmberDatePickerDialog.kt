package studio.acmenra.control.core.ui.components

import androidx.compose.foundation.layout.padding
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import kotlinx.datetime.LocalDate
import studio.acmenra.control.core.ui.theme.AmberDimens
import studio.acmenra.control.core.ui.time.CalendarDateCodec

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AmberDatePickerDialog(
    initialDate: LocalDate?,
    businessTimezone: String,
    title: String,
    confirmLabel: String,
    cancelLabel: String,
    onDismiss: () -> Unit,
    onDateSelected: (LocalDate) -> Unit,
) {
    val defaultDate = initialDate ?: CalendarDateCodec.todayIn(businessTimezone)
    val pickerState =
        rememberDatePickerState(
            initialSelectedDateMillis = CalendarDateCodec.toUtcEpochMillis(defaultDate),
        )
    DatePickerDialog(
        onDismissRequest = onDismiss,
        confirmButton = {
            AmberButton(
                text = confirmLabel,
                onClick = {
                    val picked = pickerState.selectedDateMillis?.let(CalendarDateCodec::fromUtcEpochMillis)
                    if (picked != null) {
                        onDateSelected(picked)
                    } else {
                        onDismiss()
                    }
                },
            )
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(cancelLabel)
            }
        },
    ) {
        DatePicker(
            state = pickerState,
            showModeToggle = false,
            title = {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.padding(start = AmberDimens.CardPadding, top = AmberDimens.GapMedium),
                )
            },
        )
    }
}
