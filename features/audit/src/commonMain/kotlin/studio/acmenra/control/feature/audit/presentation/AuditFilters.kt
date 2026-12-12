package studio.acmenra.control.feature.audit.presentation

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDateRangePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import kotlinx.datetime.TimeZone
import kotlinx.datetime.atStartOfDayIn
import kotlinx.datetime.offsetAt
import kotlinx.datetime.toLocalDateTime
import org.jetbrains.compose.resources.stringResource
import studio.acmenra.control.core.ui.components.AmberDatePreset
import studio.acmenra.control.core.ui.components.AmberDateRangeDialog
import studio.acmenra.control.core.ui.components.AnimatedExposedFilterField
import studio.acmenra.control.core.ui.components.CompactFilterBar
import studio.acmenra.control.core.ui.components.EventDateOutlinedField
import studio.acmenra.control.core.ui.theme.AmberDimens
import studio.acmenra.control.feature.audit.domain.AuditCalendar
import studio.acmenra.control.feature.audit.domain.AuditOption
import studio.acmenra.control.feature.audit.domain.AuditOptionKind
import studio.acmenra.control.feature.audit.domain.AuditPeriod
import studio.acmenra.control.feature.audit.domain.AuditPeriodPreset
import studio.acmenra.control.feature.audit.resources.Res
import studio.acmenra.control.feature.audit.resources.audit_actions
import studio.acmenra.control.feature.audit.resources.audit_apply
import studio.acmenra.control.feature.audit.resources.audit_decommissioned
import studio.acmenra.control.feature.audit.resources.audit_deleted
import studio.acmenra.control.feature.audit.resources.audit_devices
import studio.acmenra.control.feature.audit.resources.audit_employees
import studio.acmenra.control.feature.audit.resources.audit_historical
import studio.acmenra.control.feature.audit.resources.audit_loading
import studio.acmenra.control.feature.audit.resources.audit_more
import studio.acmenra.control.feature.audit.resources.audit_no_matches
import studio.acmenra.control.feature.audit.resources.audit_period
import studio.acmenra.control.feature.audit.resources.audit_reset
import studio.acmenra.control.feature.audit.resources.audit_retry
import studio.acmenra.control.feature.audit.resources.audit_search
import studio.acmenra.control.feature.audit.resources.audit_today
import studio.acmenra.control.feature.audit.resources.audit_week
import studio.acmenra.control.feature.audit.resources.audit_yesterday
import kotlin.time.Instant

@Composable
internal fun AuditFilters(
    state: AuditState,
    viewModel: AuditViewModel,
    compact: Boolean,
) {
    var expanded by rememberSaveable { mutableStateOf(false) }
    var calendarOpen by rememberSaveable { mutableStateOf(false) }
    val start =
        state.query.period.start
            .formatAudit()
    val end =
        state.query.period.endInclusive
            .formatAudit()

    val periodField: @Composable (Modifier) -> Unit = { modifier ->
        EventDateOutlinedField(
            value = if (start == end) start else "$start – $end",
            label = stringResource(Res.string.audit_period),
            allDatesPlaceholder = "",
            resetTooltip = stringResource(Res.string.audit_reset),
            enabled = true,
            onOpen = { calendarOpen = true },
            onReset = { viewModel.setPeriod(viewModel.calendar.period()) },
            modifier = modifier,
        )
    }

    Column(verticalArrangement = Arrangement.spacedBy(AmberDimens.GapSmall)) {
        if (compact) {
            val filterCount =
                listOf(
                    state.query.employeeIds.isNotEmpty(),
                    state.query.deviceIds.isNotEmpty(),
                    state.query.actionCodes.isNotEmpty(),
                    state.query.period != viewModel.calendar.period(),
                ).count { it }
            CompactFilterBar(expanded, filterCount, onToggle = { expanded = !expanded }, Modifier.fillMaxWidth())
        }
        AnimatedVisibility(!compact || expanded) {
            val gap = if (compact) AmberDimens.GapSmall else AmberDimens.GapMedium
            Column(verticalArrangement = Arrangement.spacedBy(gap)) {
                if (compact) {
                    periodField(Modifier.fillMaxWidth())
                    AuditOptionField(AuditOptionKind.EMPLOYEES, state, viewModel, Modifier.fillMaxWidth())
                    AuditOptionField(AuditOptionKind.ACTIONS, state, viewModel, Modifier.fillMaxWidth())
                    AuditOptionField(AuditOptionKind.DEVICES, state, viewModel, Modifier.fillMaxWidth())
                } else {
                    Row(horizontalArrangement = Arrangement.spacedBy(gap)) {
                        AuditOptionField(AuditOptionKind.EMPLOYEES, state, viewModel, Modifier.weight(1f))
                        AuditOptionField(AuditOptionKind.ACTIONS, state, viewModel, Modifier.weight(1f))
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(gap)) {
                        periodField(Modifier.weight(1f))
                        AuditOptionField(AuditOptionKind.DEVICES, state, viewModel, Modifier.weight(1f))
                    }
                }
            }
        }
    }

    if (calendarOpen) {
        AuditCalendarDialog(
            initialPeriod = state.query.period,
            calendar = viewModel.calendar,
            onDismiss = { calendarOpen = false },
            onApply = viewModel::setPeriod,
        )
    }
}

@Composable
private fun AuditOptionField(
    kind: AuditOptionKind,
    state: AuditState,
    viewModel: AuditViewModel,
    modifier: Modifier,
) {
    val ids =
        when (kind) {
            AuditOptionKind.EMPLOYEES -> state.query.employeeIds
            AuditOptionKind.DEVICES -> state.query.deviceIds
            AuditOptionKind.ACTIONS -> state.query.actionCodes
        }
    val label =
        when (kind) {
            AuditOptionKind.EMPLOYEES -> stringResource(Res.string.audit_employees)
            AuditOptionKind.DEVICES -> stringResource(Res.string.audit_devices)
            AuditOptionKind.ACTIONS -> stringResource(Res.string.audit_actions)
        }
    val selected = state.selectedOptions[kind].orEmpty()
    val first = selected.firstOrNull()?.label
    val summary =
        when {
            ids.isEmpty() -> ""
            first == null -> ids.size.toString()
            ids.size == 1 -> first
            else -> "$first (+${ids.size - 1})"
        }
    val search = state.searches[kind]
    AnimatedExposedFilterField(
        label = label,
        summaryText = summary,
        emptyPlaceholder = label,
        searchPlaceholder = stringResource(Res.string.audit_search),
        applyLabel = stringResource(Res.string.audit_apply),
        clearSearchTooltip = stringResource(Res.string.audit_reset),
        resetTooltip = stringResource(Res.string.audit_reset),
        appliedIds = ids,
        enabled = true,
        isLoading = search?.loading == true,
        loadingDescription = stringResource(Res.string.audit_loading),
        onApply = { viewModel.applyOptions(kind, it) },
        onResetApplied = { viewModel.applyOptions(kind, emptySet()) },
        modifier = modifier,
        onSearch = { term ->
            if (kind != AuditOptionKind.ACTIONS || search == null) viewModel.search(kind, term)
        },
    ) { term, draft, changeDraft ->
        val options =
            search?.items.orEmpty().filter {
                kind != AuditOptionKind.ACTIONS || it.label.contains(term.trim(), ignoreCase = true)
            }
        options.groupBy(AuditOption::group).forEach { (group, entries) ->
            group?.let { Text(it, style = MaterialTheme.typography.labelLarge) }
            entries.forEach { option ->
                DropdownMenuItem(
                    text = {
                        Column {
                            Text(option.label, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            optionCaption(option)?.let { Text(it, style = MaterialTheme.typography.bodySmall) }
                        }
                    },
                    leadingIcon = { Checkbox(checked = option.id in draft, onCheckedChange = null) },
                    onClick = {
                        val updated = if (option.id in draft) draft - option.id else draft + option.id
                        changeDraft(updated)
                    },
                )
            }
        }
        when {
            search?.failure != null ->
                TextButton(
                    onClick = {
                        if (search.nextCursor !=
                            null
                        ) {
                            viewModel.moreOptions(kind)
                        } else {
                            viewModel.search(kind, search.term)
                        }
                    },
                ) { Text(stringResource(Res.string.audit_retry)) }
            search?.nextCursor != null ->
                TextButton(onClick = { viewModel.moreOptions(kind) }) {
                    Text(stringResource(Res.string.audit_more))
                }
            options.isEmpty() -> Text(stringResource(Res.string.audit_no_matches))
        }
    }
}

@Composable
private fun optionCaption(option: AuditOption): String? {
    val status =
        when (option.status?.uppercase()) {
            "DELETED", "REMOVED" -> stringResource(Res.string.audit_deleted)
            "RETIRED", "DECOMMISSIONED" -> stringResource(Res.string.audit_decommissioned)
            "HISTORICAL", "ARCHIVED" -> stringResource(Res.string.audit_historical)
            else -> null
        }
    return listOfNotNull(option.secondaryLabel, status)
        .takeIf(List<String>::isNotEmpty)
        ?.joinToString(" · ")
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AuditCalendarDialog(
    initialPeriod: AuditPeriod,
    calendar: AuditCalendar,
    onDismiss: () -> Unit,
    onApply: (AuditPeriod) -> Unit,
) {
    val selection = initialPeriod.utcBounds(TimeZone.UTC)
    val today = calendar.period(AuditPeriodPreset.TODAY)
    val offset = calendar.zone.offsetAt(today.start.atStartOfDayIn(calendar.zone)).toString()
    val state =
        rememberDateRangePickerState(
            initialSelectedStartDateMillis = selection.from.toEpochMilliseconds(),
            initialSelectedEndDateMillis =
                initialPeriod.endInclusive
                    .atStartOfDayIn(
                        TimeZone.UTC,
                    ).toEpochMilliseconds(),
        )
    val presets =
        listOf(
            stringResource(Res.string.audit_today) to today,
            stringResource(Res.string.audit_yesterday) to calendar.period(AuditPeriodPreset.YESTERDAY),
            stringResource(Res.string.audit_week) to calendar.period(),
        ).map { (label, period) ->
            AmberDatePreset(
                label,
                period.start.atStartOfDayIn(TimeZone.UTC).toEpochMilliseconds(),
                period.endInclusive.atStartOfDayIn(TimeZone.UTC).toEpochMilliseconds(),
            )
        }
    AmberDateRangeDialog(
        dateRangePickerState = state,
        presets = presets,
        onDismissRequest = onDismiss,
        onReset = { onApply(calendar.period()) },
        onApply = { start, end ->
            val startDate =
                (start ?: end)?.let {
                    Instant.fromEpochMilliseconds(it).toLocalDateTime(TimeZone.UTC).date
                }
            if (startDate != null) {
                val endDate = end?.let { Instant.fromEpochMilliseconds(it).toLocalDateTime(TimeZone.UTC).date }
                onApply(AuditPeriod(startDate, endDate ?: startDate))
            }
        },
        zoneLabel = if (offset == "Z") "UTC+00:00" else "UTC$offset",
        requireDate = true,
    )
}
