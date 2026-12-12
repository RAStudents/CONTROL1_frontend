package studio.acmenra.control.feature.events.presentation.components

import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.rememberDateRangePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.TimeZone
import kotlinx.datetime.atStartOfDayIn
import kotlinx.datetime.minus
import kotlinx.datetime.toLocalDateTime
import org.jetbrains.compose.resources.stringResource
import studio.acmenra.control.core.ui.components.AmberDatePreset
import studio.acmenra.control.core.ui.components.AmberDateRangeDialog
import studio.acmenra.control.core.ui.generated.resources.Res
import studio.acmenra.control.core.ui.generated.resources.events_filter_date_last_7_days
import studio.acmenra.control.core.ui.generated.resources.events_filter_date_today
import studio.acmenra.control.core.ui.generated.resources.events_filter_date_yesterday
import studio.acmenra.control.core.ui.generated.resources.events_timezone_msk_prefix
import studio.acmenra.control.feature.events.domain.model.DateSelection
import studio.acmenra.control.feature.events.presentation.util.EventDateDisplayFormatter
import kotlin.time.Clock
import kotlin.time.Instant

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EventsDatePickerDialog(
    initialSelection: DateSelection,
    onDismissRequest: () -> Unit,
    onApply: (DateSelection) -> Unit,
    onReset: () -> Unit,
    modifier: Modifier = Modifier,
    isCustomInterval: Boolean = false,
    timeZone: TimeZone? = null,
) {
    val initialStartMillis =
        remember(initialSelection) {
            when (initialSelection) {
                is DateSelection.Single ->
                    initialSelection.date
                        .atStartOfDayIn(TimeZone.UTC)
                        .toEpochMilliseconds()
                is DateSelection.Range ->
                    initialSelection.startDate
                        .atStartOfDayIn(TimeZone.UTC)
                        .toEpochMilliseconds()
                is DateSelection.From ->
                    initialSelection.startDate
                        .atStartOfDayIn(TimeZone.UTC)
                        .toEpochMilliseconds()
                is DateSelection.Until -> null
                is DateSelection.All -> null
            }
        }

    val initialEndMillis =
        remember(initialSelection) {
            when (initialSelection) {
                is DateSelection.Single ->
                    initialSelection.date
                        .atStartOfDayIn(TimeZone.UTC)
                        .toEpochMilliseconds()
                is DateSelection.Range ->
                    initialSelection.endDateInclusive
                        .atStartOfDayIn(TimeZone.UTC)
                        .toEpochMilliseconds()
                is DateSelection.Until ->
                    initialSelection.endDateInclusive
                        .atStartOfDayIn(TimeZone.UTC)
                        .toEpochMilliseconds()
                is DateSelection.From -> null
                is DateSelection.All -> null
            }
        }

    val dateRangePickerState =
        rememberDateRangePickerState(
            initialSelectedStartDateMillis = initialStartMillis,
            initialSelectedEndDateMillis = initialEndMillis,
        )

    val tz = timeZone ?: TimeZone.UTC
    val now = remember { Clock.System.now() }
    val mskPrefix = stringResource(Res.string.events_timezone_msk_prefix)
    val mskLabel =
        remember(timeZone, now, mskPrefix) {
            timeZone?.let {
                EventDateDisplayFormatter.formatMskOffset(
                    at = now,
                    businessTimeZone = it,
                    mskPrefix = mskPrefix,
                )
            }
        }

    val today = remember(tz, now) { now.toLocalDateTime(tz).date }
    val todayMillis = today.atStartOfDayIn(TimeZone.UTC).toEpochMilliseconds()
    val yesterday = today.minus(1, DateTimeUnit.DAY).atStartOfDayIn(TimeZone.UTC).toEpochMilliseconds()
    val weekStart = today.minus(6, DateTimeUnit.DAY).atStartOfDayIn(TimeZone.UTC).toEpochMilliseconds()
    AmberDateRangeDialog(
        dateRangePickerState = dateRangePickerState,
        presets =
            listOf(
                AmberDatePreset(stringResource(Res.string.events_filter_date_today), todayMillis, todayMillis),
                AmberDatePreset(stringResource(Res.string.events_filter_date_yesterday), yesterday, yesterday),
                AmberDatePreset(stringResource(Res.string.events_filter_date_last_7_days), weekStart, todayMillis),
            ),
        onDismissRequest = onDismissRequest,
        onReset = onReset,
        onApply = { startMillis, endMillis ->
            val start = startMillis?.let { Instant.fromEpochMilliseconds(it).toLocalDateTime(TimeZone.UTC).date }
            val end = endMillis?.let { Instant.fromEpochMilliseconds(it).toLocalDateTime(TimeZone.UTC).date }
            onApply(
                when {
                    start != null && end != null && start != end -> DateSelection.Range(start, end)
                    start != null &&
                        end == null &&
                        initialSelection is DateSelection.From &&
                        startMillis == initialStartMillis -> DateSelection.From(start)
                    start != null -> DateSelection.Single(start)
                    end != null -> DateSelection.Until(end)
                    else -> DateSelection.All
                },
            )
        },
        modifier = modifier,
        zoneLabel = mskLabel,
        customInterval = isCustomInterval,
        presetsEnabled = timeZone != null,
    )
}
