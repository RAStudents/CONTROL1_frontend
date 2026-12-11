package studio.acmenra.control.feature.companies.presentation

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuAnchorType
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import org.jetbrains.compose.resources.DrawableResource
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel
import studio.acmenra.control.core.ui.components.AmberButton
import studio.acmenra.control.core.ui.components.ObserveScreenVisibility
import studio.acmenra.control.core.ui.components.ProvideTopBar
import studio.acmenra.control.core.ui.generated.resources.Res
import studio.acmenra.control.core.ui.generated.resources.companies_action_close
import studio.acmenra.control.core.ui.generated.resources.companies_action_create
import studio.acmenra.control.core.ui.generated.resources.companies_action_create_cd
import studio.acmenra.control.core.ui.generated.resources.companies_action_edit
import studio.acmenra.control.core.ui.generated.resources.companies_action_freeze
import studio.acmenra.control.core.ui.generated.resources.companies_action_refresh
import studio.acmenra.control.core.ui.generated.resources.companies_action_retry
import studio.acmenra.control.core.ui.generated.resources.companies_action_unfreeze
import studio.acmenra.control.core.ui.generated.resources.companies_badge_frozen
import studio.acmenra.control.core.ui.generated.resources.companies_billing_attention
import studio.acmenra.control.core.ui.generated.resources.companies_cd_error_devices
import studio.acmenra.control.core.ui.generated.resources.companies_cd_online_devices
import studio.acmenra.control.core.ui.generated.resources.companies_cd_unknown_devices
import studio.acmenra.control.core.ui.generated.resources.companies_cd_warning_devices
import studio.acmenra.control.core.ui.generated.resources.companies_devices_total
import studio.acmenra.control.core.ui.generated.resources.companies_employees_usage
import studio.acmenra.control.core.ui.generated.resources.companies_empty_filtered
import studio.acmenra.control.core.ui.generated.resources.companies_empty_subtitle
import studio.acmenra.control.core.ui.generated.resources.companies_empty_title
import studio.acmenra.control.core.ui.generated.resources.companies_error_load
import studio.acmenra.control.core.ui.generated.resources.companies_filter_all
import studio.acmenra.control.core.ui.generated.resources.companies_filter_critical
import studio.acmenra.control.core.ui.generated.resources.companies_filter_expired
import studio.acmenra.control.core.ui.generated.resources.companies_filter_expiring
import studio.acmenra.control.core.ui.generated.resources.companies_filter_inactive
import studio.acmenra.control.core.ui.generated.resources.companies_filter_status_label
import studio.acmenra.control.core.ui.generated.resources.companies_filter_warning
import studio.acmenra.control.core.ui.generated.resources.companies_search_placeholder
import studio.acmenra.control.core.ui.generated.resources.companies_term_expired
import studio.acmenra.control.core.ui.generated.resources.companies_term_permanent
import studio.acmenra.control.core.ui.generated.resources.companies_term_until
import studio.acmenra.control.core.ui.generated.resources.ic_ac_unit
import studio.acmenra.control.core.ui.generated.resources.ic_add
import studio.acmenra.control.core.ui.generated.resources.ic_check
import studio.acmenra.control.core.ui.generated.resources.ic_close
import studio.acmenra.control.core.ui.generated.resources.ic_edit
import studio.acmenra.control.core.ui.generated.resources.ic_question_mark
import studio.acmenra.control.core.ui.generated.resources.ic_refresh
import studio.acmenra.control.core.ui.generated.resources.ic_search
import studio.acmenra.control.core.ui.generated.resources.ic_warning
import studio.acmenra.control.core.ui.generated.resources.ic_wb_sunny
import studio.acmenra.control.core.ui.generated.resources.nav_item_companies_dashboard
import studio.acmenra.control.core.ui.generated.resources.users_filter_reset
import studio.acmenra.control.core.ui.notice.ConsumeNotices
import studio.acmenra.control.core.ui.theme.AmberBreakpoints
import studio.acmenra.control.core.ui.theme.AmberCorners
import studio.acmenra.control.core.ui.theme.AmberDimens
import studio.acmenra.control.core.ui.time.CalendarDateCodec
import studio.acmenra.control.feature.companies.domain.model.CompanyCardDisplayState
import studio.acmenra.control.feature.companies.domain.model.CompanyDashboardStatusFilter
import studio.acmenra.control.feature.companies.domain.model.CompanyPriorityLevel

@Composable
fun CompaniesDashboardRouteContent(
    onCompanyClick: (String) -> Unit,
    modifier: Modifier = Modifier,
    viewModel: CompaniesDashboardViewModel = koinViewModel(),
) {
    val state by viewModel.state.collectAsState()

    ObserveScreenVisibility(onVisibilityChanged = viewModel::onScreenVisibilityChanged)
    ConsumeNotices(notices = state.notices, onConsumed = viewModel::onNoticeConsumed)

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val isCompactTopAction = maxWidth < AmberBreakpoints.CompaniesTopActionCompact
        val columns =
            when {
                maxWidth >= AmberBreakpoints.CompaniesThreeColumnMinWidth -> 3
                maxWidth >= AmberBreakpoints.CompaniesTwoColumnMinWidth -> 2
                else -> 1
            }

        ProvideTopBar(
            title = stringResource(Res.string.nav_item_companies_dashboard),
            actions = {
                IconButton(
                    onClick = viewModel::onManualRefresh,
                    enabled = state.canViewDashboard && !state.isRefreshing,
                ) {
                    Icon(
                        painter = painterResource(Res.drawable.ic_refresh),
                        contentDescription = stringResource(Res.string.companies_action_refresh),
                        modifier = Modifier.size(AmberDimens.ListIcon),
                    )
                }
                if (state.canCreateCompanies) {
                    if (isCompactTopAction) {
                        IconButton(onClick = viewModel::onOpenCreateDialog) {
                            Icon(
                                painter = painterResource(Res.drawable.ic_add),
                                contentDescription = stringResource(Res.string.companies_action_create_cd),
                                modifier = Modifier.size(AmberDimens.ListIcon),
                            )
                        }
                    } else {
                        Button(
                            onClick = viewModel::onOpenCreateDialog,
                            shape = CircleShape,
                            modifier = Modifier.height(AmberDimens.EventsCompactButtonHeight),
                            contentPadding =
                                PaddingValues(
                                    horizontal = AmberDimens.GapMedium,
                                    vertical = AmberDimens.UsersGapTiny,
                                ),
                        ) {
                            Icon(
                                painter = painterResource(Res.drawable.ic_add),
                                contentDescription = null,
                                modifier = Modifier.size(ButtonDefaults.IconSize),
                            )
                            Spacer(modifier = Modifier.width(AmberDimens.UsersGapTiny))
                            Text(
                                text = stringResource(Res.string.companies_action_create),
                                style = MaterialTheme.typography.labelLarge,
                            )
                        }
                    }
                }
            },
        )

        CompaniesDashboardContent(
            state = state,
            columns = columns,
            isCompactFilters = isCompactTopAction,
            onSearchQueryChanged = viewModel::onSearchQueryChanged,
            onStatusFilterSelected = viewModel::onStatusFilterSelected,
            onRetryLoad = viewModel::onRetryLoad,
            onCompanyClick = onCompanyClick,
            onEditCompany = viewModel::onOpenEditDialog,
            onFreezeCompany = viewModel::onOpenFreezeDialog,
            onUnfreezeCompany = viewModel::onOpenUnfreezeDialog,
            modifier = Modifier.fillMaxSize(),
        )
    }

    state.createDialog?.let { dlg ->
        CreateCompanyDialog(
            state = dlg,
            onUpdate = viewModel::onUpdateCreateDialog,
            onFieldBlur = viewModel::onCreateFieldBlur,
            onDismiss = viewModel::onDismissCreateDialog,
            onSubmit = viewModel::onSubmitCreateDialog,
        )
    }

    state.editDialog?.let { dlg ->
        EditCompanyDialog(
            state = dlg,
            onUpdate = viewModel::onUpdateEditDialog,
            onFieldBlur = viewModel::onEditFieldBlur,
            onDismiss = viewModel::onDismissEditDialog,
            onSubmit = viewModel::onSubmitEditDialog,
        )
    }

    state.freezeDialog?.let { dlg ->
        FreezeCompanyDialog(
            state = dlg,
            onUpdate = viewModel::onUpdateFreezeDialog,
            onFieldBlur = viewModel::onFreezeFieldBlur,
            onDismiss = viewModel::onDismissFreezeDialog,
            onSubmit = viewModel::onSubmitFreezeDialog,
        )
    }

    state.unfreezeDialog?.let { dlg ->
        UnfreezeConfirmDialog(
            state = dlg,
            onDismiss = viewModel::onDismissUnfreezeDialog,
            onConfirm = viewModel::onConfirmUnfreezeDialog,
        )
    }
}

@Composable
internal fun CompaniesDashboardContent(
    state: CompaniesDashboardUiState,
    columns: Int,
    isCompactFilters: Boolean,
    onSearchQueryChanged: (String) -> Unit,
    onStatusFilterSelected: (CompanyDashboardStatusFilter) -> Unit,
    onRetryLoad: () -> Unit,
    onCompanyClick: (String) -> Unit,
    onEditCompany: (CompanyCardDisplayState) -> Unit,
    onFreezeCompany: (CompanyCardDisplayState) -> Unit,
    onUnfreezeCompany: (CompanyCardDisplayState) -> Unit,
    modifier: Modifier = Modifier,
) {
    when {
        state.isInitialLoading && state.snapshot == null -> {
            Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator()
            }
        }

        state.initialLoadError != null && state.snapshot == null -> {
            Box(
                modifier = modifier.fillMaxSize().padding(AmberDimens.ScreenMargin),
                contentAlignment = Alignment.Center,
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(AmberDimens.GapMedium),
                ) {
                    Text(
                        text = stringResource(Res.string.companies_error_load),
                        style = MaterialTheme.typography.titleMedium,
                        textAlign = TextAlign.Center,
                    )
                    AmberButton(
                        text = stringResource(Res.string.companies_action_retry),
                        onClick = onRetryLoad,
                    )
                }
            }
        }

        else -> {
            Column(
                modifier = modifier.fillMaxSize().padding(AmberDimens.ScreenMargin),
                verticalArrangement = Arrangement.spacedBy(AmberDimens.GapMedium),
            ) {
                CompaniesFilterRow(
                    searchQuery = state.searchQuery,
                    statusFilter = state.statusFilter,
                    isCompact = isCompactFilters,
                    onSearchQueryChanged = onSearchQueryChanged,
                    onStatusFilterSelected = onStatusFilterSelected,
                )

                val visibleCards = state.visibleCards
                when {
                    !state.hasAnyCompanies -> {
                        Box(modifier = Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(AmberDimens.GapSmall),
                            ) {
                                Text(
                                    text = stringResource(Res.string.companies_empty_title),
                                    style = MaterialTheme.typography.titleMedium,
                                    textAlign = TextAlign.Center,
                                )
                                Text(
                                    text = stringResource(Res.string.companies_empty_subtitle),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    textAlign = TextAlign.Center,
                                )
                            }
                        }
                    }

                    visibleCards.isEmpty() -> {
                        Box(modifier = Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(
                                    text = stringResource(Res.string.companies_empty_filtered),
                                    style = MaterialTheme.typography.bodyLarge,
                                    textAlign = TextAlign.Center,
                                )
                                TextButton(onClick = {
                                    onSearchQueryChanged("")
                                    onStatusFilterSelected(CompanyDashboardStatusFilter.ALL)
                                }) {
                                    Text(stringResource(Res.string.users_filter_reset))
                                }
                            }
                        }
                    }

                    else -> {
                        LazyVerticalGrid(
                            columns = GridCells.Fixed(columns),
                            modifier = Modifier.weight(1f).fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(AmberDimens.GapMedium),
                            verticalArrangement = Arrangement.spacedBy(AmberDimens.GapMedium),
                        ) {
                            items(visibleCards, key = { it.item.id }) { card ->
                                CompanyDashboardCard(
                                    card = card,
                                    canUpdate = state.canUpdateCompanies,
                                    canFreeze = state.canFreezeCompanies,
                                    onClick = { onCompanyClick(card.item.id) },
                                    onEdit = { onEditCompany(card) },
                                    onFreeze = { onFreezeCompany(card) },
                                    onUnfreeze = { onUnfreezeCompany(card) },
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CompaniesFilterRow(
    searchQuery: String,
    statusFilter: CompanyDashboardStatusFilter,
    isCompact: Boolean,
    onSearchQueryChanged: (String) -> Unit,
    onStatusFilterSelected: (CompanyDashboardStatusFilter) -> Unit,
) {
    val searchField: @Composable (Modifier) -> Unit = { mod ->
        OutlinedTextField(
            value = searchQuery,
            onValueChange = onSearchQueryChanged,
            singleLine = true,
            placeholder = {
                Text(
                    text = stringResource(Res.string.companies_search_placeholder),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            },
            leadingIcon = {
                Icon(
                    painter = painterResource(Res.drawable.ic_search),
                    contentDescription = null,
                    modifier = Modifier.size(AmberDimens.ListIcon),
                )
            },
            trailingIcon =
                if (searchQuery.isNotEmpty()) {
                    {
                        IconButton(onClick = { onSearchQueryChanged("") }) {
                            Icon(
                                painter = painterResource(Res.drawable.ic_close),
                                contentDescription = stringResource(Res.string.companies_action_close),
                                modifier = Modifier.size(AmberDimens.ListIcon),
                            )
                        }
                    }
                } else {
                    null
                },
            shape = CircleShape,
            colors =
                OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                    unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                    focusedBorderColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.4f),
                    unfocusedBorderColor = Color.Transparent,
                ),
            modifier = mod.height(AmberDimens.TextFieldHeight),
        )
    }

    var filterExpanded by remember { mutableStateOf(false) }
    val statusDropdown: @Composable (Modifier) -> Unit = { mod ->
        ExposedDropdownMenuBox(
            expanded = filterExpanded,
            onExpandedChange = { filterExpanded = it },
            modifier = mod,
        ) {
            OutlinedTextField(
                value = stringResource(statusFilter.labelRes()),
                onValueChange = {},
                readOnly = true,
                singleLine = true,
                label = { Text(stringResource(Res.string.companies_filter_status_label)) },
                trailingIcon = {
                    ExposedDropdownMenuDefaults.TrailingIcon(expanded = filterExpanded)
                },
                shape = RoundedCornerShape(AmberCorners.Medium),
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable),
            )
            ExposedDropdownMenu(
                expanded = filterExpanded,
                onDismissRequest = { filterExpanded = false },
            ) {
                CompanyDashboardStatusFilter.entries.forEach { option ->
                    DropdownMenuItem(
                        text = { Text(stringResource(option.labelRes())) },
                        onClick = {
                            onStatusFilterSelected(option)
                            filterExpanded = false
                        },
                    )
                }
            }
        }
    }

    if (isCompact) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(AmberDimens.GapSmall),
        ) {
            searchField(Modifier.fillMaxWidth())
            statusDropdown(Modifier.fillMaxWidth())
        }
    } else {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(AmberDimens.GapMedium),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            searchField(Modifier.weight(1f))
            statusDropdown(Modifier.width(AmberDimens.CompaniesFilterStatusWidth))
        }
    }
}

@Composable
private fun CompanyDashboardCard(
    card: CompanyCardDisplayState,
    canUpdate: Boolean,
    canFreeze: Boolean,
    onClick: () -> Unit,
    onEdit: () -> Unit,
    onFreeze: () -> Unit,
    onUnfreeze: () -> Unit,
) {
    val item = card.item
    val (containerColor, contentColor, border) = cardContainerColors(card.priority)
    val shape = RoundedCornerShape(AmberCorners.ExtraLarge)
    val summary = item.devicesSummary
    val totalDevices = summary.totalCount

    Surface(
        modifier =
            Modifier
                .fillMaxWidth()
                .defaultMinSize(minHeight = AmberDimens.CompaniesCardMinHeight)
                .clip(shape)
                .clickable(onClick = onClick),
        shape = shape,
        color = containerColor,
        contentColor = contentColor,
        border = border,
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(AmberDimens.CardPadding),
            verticalArrangement = Arrangement.spacedBy(AmberDimens.GapMedium),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(AmberDimens.GapSmall),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = item.name,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                if (item.isRestricted) {
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.errorContainer,
                        contentColor = MaterialTheme.colorScheme.onErrorContainer,
                        border =
                            BorderStroke(
                                AmberDimens.OutlinedBorderWidth,
                                LocalContentColor.current.copy(alpha = 0.25f),
                            ),
                    ) {
                        Text(
                            text = stringResource(Res.string.companies_badge_frozen),
                            style = MaterialTheme.typography.labelSmall,
                            modifier =
                                Modifier.padding(
                                    horizontal = AmberDimens.StatusBadgePaddingHorizontal,
                                    vertical = AmberDimens.StatusBadgePaddingVertical,
                                ),
                        )
                    }
                }
                when {
                    canUpdate -> {
                        IconButton(onClick = onEdit) {
                            Icon(
                                painter = painterResource(Res.drawable.ic_edit),
                                contentDescription = stringResource(Res.string.companies_action_edit),
                                modifier = Modifier.size(AmberDimens.ListIcon),
                            )
                        }
                    }

                    canFreeze && item.isRestricted -> {
                        IconButton(onClick = onUnfreeze) {
                            Icon(
                                painter = painterResource(Res.drawable.ic_wb_sunny),
                                contentDescription = stringResource(Res.string.companies_action_unfreeze),
                                modifier = Modifier.size(AmberDimens.ListIcon),
                            )
                        }
                    }

                    canFreeze && !item.isRestricted -> {
                        IconButton(onClick = onFreeze) {
                            Icon(
                                painter = painterResource(Res.drawable.ic_ac_unit),
                                contentDescription = stringResource(Res.string.companies_action_freeze),
                                modifier = Modifier.size(AmberDimens.ListIcon),
                            )
                        }
                    }
                }
            }

            val priorityLabel =
                when (card.priority) {
                    CompanyPriorityLevel.CRITICAL -> Res.string.companies_cd_error_devices
                    CompanyPriorityLevel.WARNING -> Res.string.companies_cd_warning_devices
                    CompanyPriorityLevel.UNKNOWN -> Res.string.companies_cd_unknown_devices
                    CompanyPriorityLevel.EXPIRED -> Res.string.companies_billing_attention
                    CompanyPriorityLevel.EXPIRING_SOON -> Res.string.companies_filter_expiring
                    CompanyPriorityLevel.INACTIVE, CompanyPriorityLevel.NORMAL -> null
                }
            priorityLabel?.let { Text(stringResource(it), style = MaterialTheme.typography.labelLarge) }
            Text(stringResource(Res.string.companies_devices_total, totalDevices))
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(AmberDimens.GapMedium),
                verticalArrangement = Arrangement.spacedBy(AmberDimens.GapSmall),
            ) {
                DeviceMetricIndicator(
                    iconRes = Res.drawable.ic_close,
                    contentDescription = stringResource(Res.string.companies_cd_error_devices),
                    count = summary.errorCount,
                )
                DeviceMetricIndicator(
                    iconRes = Res.drawable.ic_warning,
                    contentDescription = stringResource(Res.string.companies_cd_warning_devices),
                    count = summary.warningCount,
                )
                DeviceMetricIndicator(
                    iconRes = Res.drawable.ic_question_mark,
                    contentDescription = stringResource(Res.string.companies_cd_unknown_devices),
                    count = summary.unknownCount,
                )
                DeviceMetricIndicator(
                    iconRes = Res.drawable.ic_check,
                    contentDescription = stringResource(Res.string.companies_cd_online_devices),
                    count = summary.onlineOkCount,
                )
            }
            Text(stringResource(Res.string.companies_employees_usage, item.activeEmployeesCount, item.maxEmployees))
            val expiryText =
                when {
                    card.isDateExpired && item.expiresAt != null ->
                        stringResource(
                            Res.string.companies_term_expired,
                            CalendarDateCodec.formatDisplay(item.expiresAt),
                        )

                    item.expiresAt != null ->
                        stringResource(
                            Res.string.companies_term_until,
                            CalendarDateCodec.formatDisplay(item.expiresAt),
                        )

                    else -> stringResource(Res.string.companies_term_permanent)
                }
            Text(
                text = expiryText,
                style = MaterialTheme.typography.bodySmall,
                fontWeight = if (card.isDateExpired) FontWeight.Bold else FontWeight.Normal,
            )
        }
    }
}

@Composable
private fun DeviceMetricIndicator(
    iconRes: DrawableResource,
    contentDescription: String,
    count: Int,
) {
    val tint =
        if (count == 0) {
            LocalContentColor.current.copy(alpha = AmberDimens.CompaniesZeroCountAlpha)
        } else {
            LocalContentColor.current
        }
    Row(
        horizontalArrangement = Arrangement.spacedBy(AmberDimens.UsersGapTiny),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            painter = painterResource(iconRes),
            contentDescription = contentDescription,
            tint = tint,
            modifier = Modifier.size(AmberDimens.EventsSmallIcon),
        )
        Text(
            text = count.toString(),
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = if (count > 0) FontWeight.Medium else FontWeight.Normal,
            color = tint,
        )
    }
}

@Composable
private fun cardContainerColors(priority: CompanyPriorityLevel): Triple<Color, Color, BorderStroke?> =
    when (priority) {
        CompanyPriorityLevel.CRITICAL,
        CompanyPriorityLevel.EXPIRED,
        ->
            Triple(
                MaterialTheme.colorScheme.errorContainer,
                MaterialTheme.colorScheme.onErrorContainer,
                null,
            )

        CompanyPriorityLevel.WARNING,
        CompanyPriorityLevel.UNKNOWN,
        CompanyPriorityLevel.EXPIRING_SOON,
        ->
            Triple(
                MaterialTheme.colorScheme.primaryContainer,
                MaterialTheme.colorScheme.onPrimaryContainer,
                null,
            )

        CompanyPriorityLevel.NORMAL ->
            Triple(
                MaterialTheme.colorScheme.surfaceContainerHigh,
                MaterialTheme.colorScheme.onSurface,
                null,
            )

        CompanyPriorityLevel.INACTIVE ->
            Triple(
                MaterialTheme.colorScheme.surfaceContainerLow,
                MaterialTheme.colorScheme.onSurfaceVariant,
                BorderStroke(AmberDimens.OutlinedBorderWidth, MaterialTheme.colorScheme.outlineVariant),
            )
    }

private fun CompanyDashboardStatusFilter.labelRes(): StringResource =
    when (this) {
        CompanyDashboardStatusFilter.ALL -> Res.string.companies_filter_all
        CompanyDashboardStatusFilter.CRITICAL -> Res.string.companies_filter_critical
        CompanyDashboardStatusFilter.WARNING -> Res.string.companies_filter_warning
        CompanyDashboardStatusFilter.EXPIRING_SOON -> Res.string.companies_filter_expiring
        CompanyDashboardStatusFilter.EXPIRED -> Res.string.companies_filter_expired
        CompanyDashboardStatusFilter.INACTIVE -> Res.string.companies_filter_inactive
    }
