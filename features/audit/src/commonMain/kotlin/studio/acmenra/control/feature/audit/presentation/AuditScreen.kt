package studio.acmenra.control.feature.audit.presentation

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.flow.first
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.offsetAt
import kotlinx.datetime.toLocalDateTime
import org.jetbrains.compose.resources.DrawableResource
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf
import studio.acmenra.control.core.ui.components.AmberEventDayHeader
import studio.acmenra.control.core.ui.components.AmberEventRow
import studio.acmenra.control.core.ui.components.PlatformBackHandler
import studio.acmenra.control.core.ui.components.ProvideTopBar
import studio.acmenra.control.core.ui.generated.resources.ic_arrow_back
import studio.acmenra.control.core.ui.generated.resources.ic_chevron_right
import studio.acmenra.control.core.ui.generated.resources.ic_event_alert
import studio.acmenra.control.core.ui.generated.resources.ic_lock
import studio.acmenra.control.core.ui.generated.resources.ic_nav_devices
import studio.acmenra.control.core.ui.generated.resources.ic_nav_users
import studio.acmenra.control.core.ui.generated.resources.ic_refresh
import studio.acmenra.control.core.ui.theme.AmberCorners
import studio.acmenra.control.core.ui.theme.AmberDimens
import studio.acmenra.control.feature.audit.domain.AuditChange
import studio.acmenra.control.feature.audit.domain.AuditDetails
import studio.acmenra.control.feature.audit.domain.AuditEvent
import studio.acmenra.control.feature.audit.domain.AuditParticipant
import studio.acmenra.control.feature.audit.domain.AuditResult
import studio.acmenra.control.feature.audit.domain.AuditValue
import studio.acmenra.control.feature.audit.domain.ParticipantKind
import studio.acmenra.control.feature.audit.resources.Res
import studio.acmenra.control.feature.audit.resources.audit_actor
import studio.acmenra.control.feature.audit.resources.audit_after
import studio.acmenra.control.feature.audit.resources.audit_back
import studio.acmenra.control.feature.audit.resources.audit_before
import studio.acmenra.control.feature.audit.resources.audit_changed
import studio.acmenra.control.feature.audit.resources.audit_choose_event
import studio.acmenra.control.feature.audit.resources.audit_device
import studio.acmenra.control.feature.audit.resources.audit_empty
import studio.acmenra.control.feature.audit.resources.audit_incident
import studio.acmenra.control.feature.audit.resources.audit_no_data
import studio.acmenra.control.feature.audit.resources.audit_no_matches
import studio.acmenra.control.feature.audit.resources.audit_person
import studio.acmenra.control.feature.audit.resources.audit_refresh
import studio.acmenra.control.feature.audit.resources.audit_reset
import studio.acmenra.control.feature.audit.resources.audit_restricted
import studio.acmenra.control.feature.audit.resources.audit_retry
import studio.acmenra.control.feature.audit.resources.audit_system
import studio.acmenra.control.feature.audit.resources.audit_target
import studio.acmenra.control.feature.audit.resources.audit_text
import studio.acmenra.control.feature.audit.resources.audit_title
import studio.acmenra.control.feature.audit.resources.audit_unavailable
import studio.acmenra.control.feature.audit.resources.audit_unknown_action
import studio.acmenra.control.feature.audit.resources.audit_unknown_actor
import studio.acmenra.control.feature.audit.resources.audit_unset
import kotlin.time.Instant
import studio.acmenra.control.core.ui.generated.resources.Res as UiRes

@Composable
fun AuditRouteContent(
    companyId: String,
    modifier: Modifier = Modifier,
    viewModel: AuditViewModel = koinViewModel(key = companyId, parameters = { parametersOf(companyId) }),
) {
    val state by viewModel.state.collectAsState()
    val listState = rememberLazyListState()
    var showCompactDetails by rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(state.query) {
        if (listState.firstVisibleItemIndex != 0 || listState.firstVisibleItemScrollOffset != 0) {
            listState.scrollToItem(0)
        }
    }
    BoxWithConstraints(modifier.fillMaxSize()) {
        val compact = maxWidth < AmberDimens.TabletBreakpoint
        val journalWidth = (maxWidth * 0.30f).coerceIn(280.dp, 360.dp)
        val showDetails = compact && state.selectedId != null && showCompactDetails
        val onBack: () -> Unit = {
            showCompactDetails = false
            viewModel.closeDetails()
        }
        PlatformBackHandler(enabled = showDetails, onBack = onBack)
        ProvideTopBar(
            title = stringResource(Res.string.audit_title),
            leadingAction =
                if (showDetails) {
                    {
                        IconButton(onClick = onBack) {
                            Icon(painterResource(UiRes.drawable.ic_arrow_back), stringResource(Res.string.audit_back))
                        }
                    }
                } else {
                    null
                },
            actions = {
                if (!showDetails && !state.forbidden) {
                    IconButton(onClick = viewModel::reload, enabled = !state.loading) {
                        Icon(painterResource(UiRes.drawable.ic_refresh), stringResource(Res.string.audit_refresh))
                    }
                }
            },
        )

        Column(
            modifier = Modifier.fillMaxSize().padding(AmberDimens.ScreenMargin),
            verticalArrangement = Arrangement.spacedBy(AmberDimens.GapMedium),
        ) {
            when {
                state.forbidden -> Text(stringResource(Res.string.audit_restricted))
                showDetails -> AuditDetailsPane(state, viewModel, compact = true)
                else -> {
                    AuditFilters(state, viewModel, compact)
                    Row(horizontalArrangement = Arrangement.spacedBy(AmberDimens.GapMedium)) {
                        AuditJournal(
                            state = state,
                            viewModel = viewModel,
                            listState = listState,
                            modifier =
                                if (compact) {
                                    Modifier.fillMaxWidth()
                                } else {
                                    Modifier.width(journalWidth)
                                },
                            onSelect = { id ->
                                showCompactDetails = true
                                viewModel.select(id)
                            },
                        )
                        if (!compact) {
                            AuditDetailsPane(state, viewModel, compact = false, modifier = Modifier.weight(1.5f))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AuditJournal(
    state: AuditState,
    viewModel: AuditViewModel,
    listState: LazyListState,
    modifier: Modifier,
    onSelect: (String) -> Unit,
) {
    val zone = viewModel.calendar.zone
    val groups = remember(state.items, zone) { state.items.groupBy { it.occurredAt.toLocalDateTime(zone).date } }
    LaunchedEffect(state.nextCursor, state.loading, state.pageFailure, groups.size) {
        if (state.nextCursor != null && !state.loading && state.pageFailure == null) {
            snapshotFlow {
                val layout = listState.layoutInfo
                layout.totalItemsCount > 0 &&
                    (layout.visibleItemsInfo.lastOrNull()?.index ?: -1) >= layout.totalItemsCount - 4
            }.first { it }
            viewModel.more()
        }
    }
    LazyColumn(
        modifier = modifier.fillMaxHeight(),
        state = listState,
        verticalArrangement = Arrangement.spacedBy(AmberDimens.ListGap),
    ) {
        groups.forEach { (date, events) ->
            stickyHeader(key = "audit-day-$date") {
                AmberEventDayHeader(date.formatAudit())
            }
            itemsIndexed(events, key = { _, event -> "event-${event.id}" }) { index, event ->
                AuditEventCard(
                    event = event,
                    zone = zone,
                    selected = state.selectedId == event.id,
                    first = index == 0,
                    last = index == events.lastIndex,
                    onClick = { onSelect(event.id) },
                )
            }
        }

        when {
            state.loadingMore || state.loading -> item { CenteredProgress() }
            state.failure != null -> item { AuditRetry(viewModel::reload) }
            state.pageFailure == AuditResult.Failure.INVALID_CURSOR ->
                item {
                    TextButton(onClick = viewModel::reload) { Text(stringResource(Res.string.audit_refresh)) }
                }
            state.pageFailure != null -> item { AuditRetry(viewModel::more) }
            state.items.isEmpty() ->
                item {
                    val empty =
                        if (state.hasAnyEvents == false) Res.string.audit_empty else Res.string.audit_no_matches
                    Column(Modifier.fillMaxWidth().padding(AmberDimens.CardPadding)) {
                        Text(stringResource(empty))
                        if (state.hasAnyEvents == true) {
                            TextButton(
                                onClick = viewModel::resetFilters,
                            ) { Text(stringResource(Res.string.audit_reset)) }
                        }
                    }
                }
        }
    }
}

@Composable
private fun AuditEventCard(
    event: AuditEvent,
    zone: TimeZone,
    selected: Boolean,
    first: Boolean,
    last: Boolean,
    onClick: () -> Unit,
) {
    val small = AmberCorners.Small
    val large = AmberCorners.ExtraLarge
    val shape =
        if (selected) {
            RoundedCornerShape(large)
        } else {
            RoundedCornerShape(
                topStart = if (first) large else small,
                topEnd = if (first) large else small,
                bottomStart = if (last) large else small,
                bottomEnd = if (last) large else small,
            )
        }
    val colors = MaterialTheme.colorScheme
    Card(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth().semantics { this.selected = selected },
        shape = shape,
        colors = CardDefaults.cardColors(containerColor = colors.secondaryContainer),
        border = if (selected) BorderStroke(AmberDimens.EventsSelectedBorderWidth, colors.primary) else null,
    ) {
        AmberEventRow(
            title = event.title?.takeIf(String::isNotBlank) ?: stringResource(Res.string.audit_unknown_action),
            supportingText = "${event.occurredAt.auditTime(zone)} · ${participantName(event.actor)}",
            icon = painterResource(event.actor?.kind.auditIcon()),
            circleColor = colors.surface,
            iconTint = colors.onSurface,
            titleColor = colors.onSecondaryContainer,
            supportingColor = colors.onSurfaceVariant,
        ) {
            Icon(painterResource(UiRes.drawable.ic_chevron_right), contentDescription = null)
        }
    }
}

@Composable
private fun AuditDetailsPane(
    state: AuditState,
    viewModel: AuditViewModel,
    compact: Boolean,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier.fillMaxHeight(),
        shape = RoundedCornerShape(AmberCorners.ExtraLarge),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
    ) {
        val details = state.details
        when {
            state.selectedId == null ->
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text(stringResource(Res.string.audit_choose_event))
                }
            details != null || state.detailFailure ->
                Column(
                    Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(AmberDimens.CardPadding),
                    verticalArrangement = Arrangement.spacedBy(AmberDimens.GapSmall),
                ) {
                    if (state.detailFailure) AuditRetry { viewModel.select(state.selectedId) }
                    if (details != null) AuditDetailsContent(details, viewModel.calendar.zone, compact)
                }
            else -> CenteredProgress()
        }
    }
}

@Composable
private fun AuditDetailsContent(
    details: AuditDetails,
    zone: TimeZone,
    compact: Boolean,
) {
    val event = details.event
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(AmberCorners.ExtraLarge),
        color = MaterialTheme.colorScheme.primaryContainer,
    ) {
        Column(Modifier.padding(AmberDimens.CardPadding), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            event.group?.let { Text(it, style = MaterialTheme.typography.labelLarge) }
            Text(
                event.title ?: stringResource(Res.string.audit_unknown_action),
                style = MaterialTheme.typography.headlineMedium,
            )
            val stamp = event.occurredAt
            val offset = zone.offsetAt(stamp).toString().takeUnless { it == "Z" } ?: "+00:00"
            val date = stamp.toLocalDateTime(zone).date.formatAudit()
            Text("$date · ${stamp.auditTime(zone, true)} · UTC$offset")
        }
    }
    val actor = stringResource(Res.string.audit_actor)
    val target = details.target
    if (target == null || compact) {
        ParticipantCard(actor, event.actor, Modifier.fillMaxWidth())
        if (target != null) ParticipantCard(stringResource(Res.string.audit_target), target, Modifier.fillMaxWidth())
    } else {
        Row(horizontalArrangement = Arrangement.spacedBy(AmberDimens.GapSmall)) {
            ParticipantCard(actor, event.actor, Modifier.weight(1f))
            ParticipantCard(stringResource(Res.string.audit_target), target, Modifier.weight(1f))
        }
    }
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(AmberCorners.Large),
    ) {
        Column(Modifier.padding(AmberDimens.CardPadding), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(stringResource(Res.string.audit_text), style = MaterialTheme.typography.titleMedium)
            details.text?.let { Text(it) }
            details.changes.forEach { AuditDiff(it) }
        }
    }
}

@Composable
private fun ParticipantCard(
    label: String,
    participant: AuditParticipant?,
    modifier: Modifier,
) {
    Surface(modifier, shape = RoundedCornerShape(AmberCorners.Large)) {
        Column(Modifier.padding(AmberDimens.GapMedium)) {
            val kind =
                when (participant?.kind) {
                    ParticipantKind.DEVICE -> Res.string.audit_device
                    ParticipantKind.EMPLOYEE -> Res.string.audit_person
                    ParticipantKind.INCIDENT -> Res.string.audit_incident
                    else -> null
                }
            val qualifier = kind?.let { " · ${stringResource(it)}" }.orEmpty()
            Text(label + qualifier, style = MaterialTheme.typography.labelMedium)
            Text(participantName(participant), style = MaterialTheme.typography.titleMedium)
        }
    }
}

@Composable
private fun participantName(participant: AuditParticipant?): String =
    if (participant?.kind == ParticipantKind.SYSTEM) {
        stringResource(Res.string.audit_system)
    } else {
        participant?.name?.takeIf(String::isNotBlank)
            ?: participant?.id?.takeIf(String::isNotBlank)
            ?: stringResource(Res.string.audit_unknown_actor)
    }

private fun ParticipantKind?.auditIcon(): DrawableResource =
    when (this) {
        ParticipantKind.DEVICE -> UiRes.drawable.ic_nav_devices
        ParticipantKind.EMPLOYEE -> UiRes.drawable.ic_nav_users
        ParticipantKind.INCIDENT -> UiRes.drawable.ic_event_alert
        else -> UiRes.drawable.ic_lock
    }

@Composable
private fun AuditDiff(change: AuditChange) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceContainer,
        shape = RoundedCornerShape(AmberCorners.Medium),
    ) {
        Column(Modifier.fillMaxWidth().padding(AmberDimens.GapSmall)) {
            Text(change.label, style = MaterialTheme.typography.titleSmall)
            if (change.before == AuditValue.Unknown && change.after == AuditValue.Unknown) {
                Text(stringResource(Res.string.audit_changed))
            } else {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Column(Modifier.weight(1f)) {
                        Text(stringResource(Res.string.audit_before), style = MaterialTheme.typography.labelMedium)
                        Text(auditValue(change.before))
                    }
                    Column(Modifier.weight(1f)) {
                        Text(stringResource(Res.string.audit_after), style = MaterialTheme.typography.labelMedium)
                        Text(auditValue(change.after))
                    }
                }
            }
        }
    }
}

@Composable
private fun auditValue(value: AuditValue): String =
    when (value) {
        AuditValue.Unknown -> stringResource(Res.string.audit_no_data)
        AuditValue.Empty -> stringResource(Res.string.audit_unset)
        is AuditValue.Text -> value.value
    }

@Composable
private fun CenteredProgress() {
    Box(Modifier.fillMaxWidth().padding(AmberDimens.CardPadding), contentAlignment = Alignment.Center) {
        CircularProgressIndicator()
    }
}

@Composable
private fun AuditRetry(onRetry: () -> Unit) {
    Column(Modifier.fillMaxWidth().padding(AmberDimens.GapMedium)) {
        Text(stringResource(Res.string.audit_unavailable))
        TextButton(onClick = onRetry) { Text(stringResource(Res.string.audit_retry)) }
    }
}

internal fun LocalDate.formatAudit() = "${day.padded()}.${month.ordinal.plus(1).padded()}.$year"

private fun Instant.auditTime(
    zone: TimeZone,
    seconds: Boolean = false,
): String {
    val time = toLocalDateTime(zone).time
    return "${time.hour.padded()}:${time.minute.padded()}" + if (seconds) ":${time.second.padded()}" else ""
}

private fun Int.padded() = toString().padStart(2, '0')
