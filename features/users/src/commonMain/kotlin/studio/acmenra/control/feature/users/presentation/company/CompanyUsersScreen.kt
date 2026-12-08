package studio.acmenra.control.feature.users.presentation.company

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuAnchorType
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedIconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf
import studio.acmenra.control.core.access.domain.model.TenantPermission
import studio.acmenra.control.core.ui.components.AmberButton
import studio.acmenra.control.core.ui.components.PlatformBackHandler
import studio.acmenra.control.core.ui.components.ProvideTopBar
import studio.acmenra.control.core.ui.generated.resources.Res
import studio.acmenra.control.core.ui.generated.resources.ic_add
import studio.acmenra.control.core.ui.generated.resources.ic_arrow_back
import studio.acmenra.control.core.ui.generated.resources.ic_check_circle
import studio.acmenra.control.core.ui.generated.resources.ic_close
import studio.acmenra.control.core.ui.generated.resources.ic_delete
import studio.acmenra.control.core.ui.generated.resources.ic_expand_more
import studio.acmenra.control.core.ui.generated.resources.ic_mail
import studio.acmenra.control.core.ui.generated.resources.ic_more_vert
import studio.acmenra.control.core.ui.generated.resources.ic_pause
import studio.acmenra.control.core.ui.generated.resources.ic_play
import studio.acmenra.control.core.ui.generated.resources.ic_search
import studio.acmenra.control.core.ui.generated.resources.users_action_add_member
import studio.acmenra.control.core.ui.generated.resources.users_action_back
import studio.acmenra.control.core.ui.generated.resources.users_action_cancel
import studio.acmenra.control.core.ui.generated.resources.users_action_discard_and_transfer
import studio.acmenra.control.core.ui.generated.resources.users_action_edit
import studio.acmenra.control.core.ui.generated.resources.users_action_remove
import studio.acmenra.control.core.ui.generated.resources.users_action_resume
import studio.acmenra.control.core.ui.generated.resources.users_action_retry
import studio.acmenra.control.core.ui.generated.resources.users_action_save
import studio.acmenra.control.core.ui.generated.resources.users_action_suspend
import studio.acmenra.control.core.ui.generated.resources.users_action_transfer_email
import studio.acmenra.control.core.ui.generated.resources.users_action_transfer_email_short
import studio.acmenra.control.core.ui.generated.resources.users_badge_billing_override
import studio.acmenra.control.core.ui.generated.resources.users_badge_extra_origins
import studio.acmenra.control.core.ui.generated.resources.users_badge_more_count
import studio.acmenra.control.core.ui.generated.resources.users_badge_permanent
import studio.acmenra.control.core.ui.generated.resources.users_badge_until
import studio.acmenra.control.core.ui.generated.resources.users_company_title
import studio.acmenra.control.core.ui.generated.resources.users_confirm_discard_for_transfer_body
import studio.acmenra.control.core.ui.generated.resources.users_confirm_discard_for_transfer_title
import studio.acmenra.control.core.ui.generated.resources.users_confirm_remove_title
import studio.acmenra.control.core.ui.generated.resources.users_confirm_suspend_title
import studio.acmenra.control.core.ui.generated.resources.users_confirm_transfer_title
import studio.acmenra.control.core.ui.generated.resources.users_empty_company
import studio.acmenra.control.core.ui.generated.resources.users_empty_filtered
import studio.acmenra.control.core.ui.generated.resources.users_empty_grants
import studio.acmenra.control.core.ui.generated.resources.users_empty_history
import studio.acmenra.control.core.ui.generated.resources.users_error_load
import studio.acmenra.control.core.ui.generated.resources.users_field_target_email
import studio.acmenra.control.core.ui.generated.resources.users_filter_extra_all
import studio.acmenra.control.core.ui.generated.resources.users_filter_extra_selected
import studio.acmenra.control.core.ui.generated.resources.users_filter_first_login_title
import studio.acmenra.control.core.ui.generated.resources.users_filter_login_all
import studio.acmenra.control.core.ui.generated.resources.users_filter_login_logged_in
import studio.acmenra.control.core.ui.generated.resources.users_filter_login_pending
import studio.acmenra.control.core.ui.generated.resources.users_filter_more
import studio.acmenra.control.core.ui.generated.resources.users_filter_permissions_short
import studio.acmenra.control.core.ui.generated.resources.users_filter_reset
import studio.acmenra.control.core.ui.generated.resources.users_filter_role_admin
import studio.acmenra.control.core.ui.generated.resources.users_filter_role_all
import studio.acmenra.control.core.ui.generated.resources.users_filter_role_custom
import studio.acmenra.control.core.ui.generated.resources.users_filter_role_observer
import studio.acmenra.control.core.ui.generated.resources.users_filter_role_operator
import studio.acmenra.control.core.ui.generated.resources.users_filter_state_active
import studio.acmenra.control.core.ui.generated.resources.users_filter_state_all
import studio.acmenra.control.core.ui.generated.resources.users_filter_state_expired
import studio.acmenra.control.core.ui.generated.resources.users_filter_state_suspended
import studio.acmenra.control.core.ui.generated.resources.users_filter_status_short
import studio.acmenra.control.core.ui.generated.resources.users_filter_term_all
import studio.acmenra.control.core.ui.generated.resources.users_filter_term_permanent
import studio.acmenra.control.core.ui.generated.resources.users_filter_term_temporary
import studio.acmenra.control.core.ui.generated.resources.users_filter_term_title
import studio.acmenra.control.core.ui.generated.resources.users_form_add_title
import studio.acmenra.control.core.ui.generated.resources.users_form_edit_title
import studio.acmenra.control.core.ui.generated.resources.users_label_active_until_tz
import studio.acmenra.control.core.ui.generated.resources.users_label_effective_origins
import studio.acmenra.control.core.ui.generated.resources.users_label_granted_by
import studio.acmenra.control.core.ui.generated.resources.users_label_last_login
import studio.acmenra.control.core.ui.generated.resources.users_label_more_actions
import studio.acmenra.control.core.ui.generated.resources.users_label_never_logged_in
import studio.acmenra.control.core.ui.generated.resources.users_label_no_permissions
import studio.acmenra.control.core.ui.generated.resources.users_label_permissions
import studio.acmenra.control.core.ui.generated.resources.users_label_self_card_notice
import studio.acmenra.control.core.ui.generated.resources.users_label_support_permissions
import studio.acmenra.control.core.ui.generated.resources.users_mode_grants
import studio.acmenra.control.core.ui.generated.resources.users_mode_label
import studio.acmenra.control.core.ui.generated.resources.users_mode_members
import studio.acmenra.control.core.ui.generated.resources.users_search_company_placeholder
import studio.acmenra.control.core.ui.generated.resources.users_search_grants_placeholder
import studio.acmenra.control.core.ui.generated.resources.users_search_label
import studio.acmenra.control.core.ui.generated.resources.users_select_member_hint
import studio.acmenra.control.core.ui.generated.resources.users_tab_history
import studio.acmenra.control.core.ui.generated.resources.users_tab_profile
import studio.acmenra.control.core.ui.generated.resources.users_table_col_expires_at
import studio.acmenra.control.core.ui.generated.resources.users_table_col_name_email
import studio.acmenra.control.core.ui.generated.resources.users_table_col_permissions
import studio.acmenra.control.core.ui.generated.resources.users_table_col_position
import studio.acmenra.control.core.ui.generated.resources.users_table_col_status
import studio.acmenra.control.core.ui.generated.resources.users_warning_other_origins_preserved
import studio.acmenra.control.core.ui.notice.ConsumeNotices
import studio.acmenra.control.core.ui.theme.AmberBreakpoints
import studio.acmenra.control.core.ui.theme.AmberCorners
import studio.acmenra.control.core.ui.theme.AmberDimens
import studio.acmenra.control.feature.users.domain.model.CompanyMemberItem
import studio.acmenra.control.feature.users.domain.model.CompanyRoleFilter
import studio.acmenra.control.feature.users.domain.model.CompanyStateFilter
import studio.acmenra.control.feature.users.domain.model.CompanySupportGrantItem
import studio.acmenra.control.feature.users.domain.model.FirstLoginFilter
import studio.acmenra.control.feature.users.domain.model.GrantTermFilter
import studio.acmenra.control.feature.users.domain.model.MembershipDateCodec
import studio.acmenra.control.feature.users.domain.model.MembershipManualState
import studio.acmenra.control.feature.users.domain.model.MembershipTermFilter
import studio.acmenra.control.feature.users.domain.model.TenantPermissionCatalog
import studio.acmenra.control.feature.users.domain.model.TenantRolePreset
import studio.acmenra.control.feature.users.presentation.components.AdaptiveMembershipDialogContainer
import studio.acmenra.control.feature.users.presentation.components.MemberStatusBadges
import studio.acmenra.control.feature.users.presentation.components.MembershipFormFields
import studio.acmenra.control.feature.users.presentation.components.PermissionTagChip
import studio.acmenra.control.feature.users.presentation.components.StatusPillBadge
import studio.acmenra.control.feature.users.presentation.components.TenantPermissionMatrixEditor
import studio.acmenra.control.feature.users.presentation.components.UserHistoryEventCard
import studio.acmenra.control.feature.users.presentation.components.labelRes

@Composable
fun CompanyUsersRouteContent(
    companyId: String,
    initialUserId: String? = null,
    onSelectedUserChanged: (String?) -> Unit = {},
    modifier: Modifier = Modifier,
) {
    val viewModel: CompanyUsersViewModel =
        koinViewModel(
            key = "company_users_$companyId",
            parameters = { parametersOf(companyId, initialUserId) },
        )

    LaunchedEffect(companyId, initialUserId) {
        viewModel.onCompanyChanged(companyId, initialUserId)
    }

    val state by viewModel.state.collectAsState()

    LaunchedEffect(state.selectedUserId) {
        onSelectedUserChanged(state.selectedUserId)
    }

    ConsumeNotices(
        notices = state.notices,
        onConsumed = viewModel::onNoticeConsumed,
    )

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val isCompact = maxWidth < AmberDimens.TabletBreakpoint
        val showAddAction =
            state.canManageUsers &&
                state.activeTab == CompanyUsersTab.MEMBERS &&
                !(isCompact && state.selectedMember != null)

        PlatformBackHandler(
            enabled = isCompact && state.activeTab == CompanyUsersTab.MEMBERS && state.selectedMember != null,
        ) {
            viewModel.onSelectMember(null)
        }

        ProvideTopBar(
            title = stringResource(Res.string.users_company_title),
            actions = {
                if (showAddAction) {
                    IconButton(onClick = viewModel::onOpenAddMemberForm) {
                        Icon(
                            painter = painterResource(Res.drawable.ic_add),
                            contentDescription = stringResource(Res.string.users_action_add_member),
                            modifier = Modifier.size(AmberDimens.ListIcon),
                        )
                    }
                }
            },
        )

        CompanyUsersScreen(
            state = state,
            isCompact = isCompact,
            onTabSelected = viewModel::onTabSelected,
            onDetailTabSelected = viewModel::onDetailTabSelected,
            onSelectMember = viewModel::onSelectMember,
            onSearchQueryChanged = viewModel::onSearchQueryChanged,
            onStateFilterChanged = viewModel::onStateFilterChanged,
            onFirstLoginFilterChanged = viewModel::onFirstLoginFilterChanged,
            onRoleFilterChanged = viewModel::onRoleFilterChanged,
            onTermFilterChanged = viewModel::onTermFilterChanged,
            onResetFilters = viewModel::onResetFilters,
            onGrantsSearchChanged = viewModel::onGrantsSearchChanged,
            onGrantsTermFilterChanged = viewModel::onGrantsTermFilterChanged,
            onRetryLoad = viewModel::onRetryLoad,
            onOpenEditMember = viewModel::onOpenEditMemberForm,
            onOpenTransfer = viewModel::onOpenTransferDialog,
            onRequestSuspend = viewModel::onRequestSuspend,
            onResumeMember = viewModel::onResumeMember,
            onRequestRemove = viewModel::onRequestRemove,
            onFormEmailChanged = viewModel::onMemberFormEmailChanged,
            onFormFullNameChanged = viewModel::onMemberFormFullNameChanged,
            onFormPositionChanged = viewModel::onMemberFormPositionChanged,
            onFormPermanentChanged = viewModel::onMemberFormPermanentChanged,
            onFormExpiresChanged = viewModel::onMemberFormExpiresAtChanged,
            onFormFieldBlur = viewModel::onMemberFormFieldBlur,
            onFormApplyPreset = viewModel::onMemberFormApplyPreset,
            onFormTogglePermission = viewModel::onMemberFormTogglePermission,
            onDismissMemberForm = viewModel::onDismissMemberForm,
            onSubmitMemberForm = viewModel::onSubmitMemberForm,
            onRequestTransferFromForm = viewModel::onRequestTransferFromForm,
            onDismissDiscardForTransfer = viewModel::onDismissDiscardForTransferConfirm,
            onConfirmDiscardForTransfer = viewModel::onConfirmDiscardForTransfer,
            onTransferEmailChanged = viewModel::onTransferEmailChanged,
            onDismissTransfer = viewModel::onDismissTransferDialog,
            onSubmitTransfer = viewModel::onSubmitTransfer,
            onDismissConfirm = viewModel::onDismissConfirmDialog,
            onConfirmAction = viewModel::onConfirmAction,
            modifier = Modifier.fillMaxSize(),
        )
    }
}

@Composable
internal fun CompanyUsersScreen(
    state: CompanyUsersState,
    isCompact: Boolean,
    onTabSelected: (CompanyUsersTab) -> Unit,
    onDetailTabSelected: (CompanyDetailTab) -> Unit,
    onSelectMember: (String?) -> Unit,
    onSearchQueryChanged: (String) -> Unit,
    onStateFilterChanged: (CompanyStateFilter) -> Unit,
    onFirstLoginFilterChanged: (FirstLoginFilter) -> Unit,
    onRoleFilterChanged: (CompanyRoleFilter) -> Unit,
    onTermFilterChanged: (MembershipTermFilter) -> Unit,
    onResetFilters: () -> Unit,
    onGrantsSearchChanged: (String) -> Unit,
    onGrantsTermFilterChanged: (GrantTermFilter) -> Unit,
    onRetryLoad: () -> Unit,
    onOpenEditMember: (CompanyMemberItem) -> Unit,
    onOpenTransfer: (CompanyMemberItem) -> Unit,
    onRequestSuspend: (CompanyMemberItem) -> Unit,
    onResumeMember: (CompanyMemberItem) -> Unit,
    onRequestRemove: (CompanyMemberItem) -> Unit,
    onFormEmailChanged: (String) -> Unit,
    onFormFullNameChanged: (String) -> Unit,
    onFormPositionChanged: (String) -> Unit,
    onFormPermanentChanged: (Boolean) -> Unit,
    onFormExpiresChanged: (String) -> Unit,
    onFormFieldBlur: (MembershipFormField) -> Unit,
    onFormApplyPreset: (TenantRolePreset) -> Unit,
    onFormTogglePermission: (TenantPermission, Boolean) -> Unit,
    onDismissMemberForm: () -> Unit,
    onSubmitMemberForm: () -> Unit,
    onRequestTransferFromForm: () -> Unit,
    onDismissDiscardForTransfer: () -> Unit,
    onConfirmDiscardForTransfer: () -> Unit,
    onTransferEmailChanged: (String) -> Unit,
    onDismissTransfer: () -> Unit,
    onSubmitTransfer: () -> Unit,
    onDismissConfirm: () -> Unit,
    onConfirmAction: () -> Unit,
    modifier: Modifier = Modifier,
) {
    when {
        state.isLoading -> {
            Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator()
            }
        }

        state.initialLoadError -> {
            Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(AmberDimens.GapMedium),
                ) {
                    Text(
                        text = stringResource(Res.string.users_error_load),
                        style = MaterialTheme.typography.titleMedium,
                    )
                    AmberButton(
                        text = stringResource(Res.string.users_action_retry),
                        onClick = onRetryLoad,
                    )
                }
            }
        }

        else -> {
            val selected = state.selectedMember
            if (isCompact && state.activeTab == CompanyUsersTab.MEMBERS && selected != null) {
                CompanyMemberDetailPane(
                    member = selected,
                    state = state,
                    showBack = true,
                    onBack = { onSelectMember(null) },
                    onDetailTabSelected = onDetailTabSelected,
                    onOpenEdit = { onOpenEditMember(selected) },
                    onOpenTransfer = { onOpenTransfer(selected) },
                    onSuspend = { onRequestSuspend(selected) },
                    onResume = { onResumeMember(selected) },
                    onRemove = { onRequestRemove(selected) },
                    modifier = modifier.fillMaxSize().padding(AmberDimens.ScreenMargin),
                )
            } else {
                Column(
                    modifier = modifier.fillMaxSize().padding(AmberDimens.ScreenMargin),
                    verticalArrangement = Arrangement.spacedBy(AmberDimens.GapMedium),
                ) {
                    CompanyUsersFilterBar(
                        state = state,
                        isCompact = isCompact,
                        onTabSelected = onTabSelected,
                        onSearchQueryChanged = onSearchQueryChanged,
                        onRoleFilterChanged = onRoleFilterChanged,
                        onStateFilterChanged = onStateFilterChanged,
                        onFirstLoginFilterChanged = onFirstLoginFilterChanged,
                        onTermFilterChanged = onTermFilterChanged,
                        onResetFilters = onResetFilters,
                        onGrantsSearchChanged = onGrantsSearchChanged,
                        onGrantsTermFilterChanged = onGrantsTermFilterChanged,
                    )

                    if (state.activeTab == CompanyUsersTab.SUPPORT_GRANTS) {
                        CompanySupportGrantsSection(
                            state = state,
                            modifier = Modifier.weight(1f).fillMaxWidth(),
                        )
                    } else if (!isCompact) {
                        Row(
                            modifier = Modifier.weight(1f).fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(AmberDimens.GapMedium),
                        ) {
                            CompanyMembersTablePane(
                                state = state,
                                onSelectMember = { onSelectMember(it) },
                                modifier = Modifier.weight(1f).fillMaxHeight(),
                            )
                            Surface(
                                modifier = Modifier.width(AmberDimens.UsersDetailPaneWidth).fillMaxHeight(),
                                shape = RoundedCornerShape(AmberCorners.ExtraLarge),
                                color = MaterialTheme.colorScheme.surfaceContainerLow,
                            ) {
                                if (selected != null) {
                                    CompanyMemberDetailPane(
                                        member = selected,
                                        state = state,
                                        showBack = false,
                                        onBack = {},
                                        onDetailTabSelected = onDetailTabSelected,
                                        onOpenEdit = { onOpenEditMember(selected) },
                                        onOpenTransfer = { onOpenTransfer(selected) },
                                        onSuspend = { onRequestSuspend(selected) },
                                        onResume = { onResumeMember(selected) },
                                        onRemove = { onRequestRemove(selected) },
                                        modifier = Modifier.fillMaxSize().padding(AmberDimens.CardPadding),
                                    )
                                } else {
                                    Box(
                                        modifier = Modifier.fillMaxSize().padding(AmberDimens.CardPadding),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Text(
                                            text = stringResource(Res.string.users_select_member_hint),
                                            style = MaterialTheme.typography.bodyLarge,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            textAlign = TextAlign.Center,
                                        )
                                    }
                                }
                            }
                        }
                    } else {
                        CompanyMembersCompactListPane(
                            state = state,
                            onSelectMember = { onSelectMember(it) },
                            modifier = Modifier.weight(1f).fillMaxWidth(),
                        )
                    }
                }
            }
        }
    }

    state.memberForm?.let { form ->
        CompanyMemberFormDialog(
            form = form,
            canManageUsers = state.canManageUsers,
            grantablePermissions = state.grantablePermissions,
            onEmailChanged = onFormEmailChanged,
            onFullNameChanged = onFormFullNameChanged,
            onPositionChanged = onFormPositionChanged,
            onPermanentChanged = onFormPermanentChanged,
            onExpiresChanged = onFormExpiresChanged,
            onFieldBlur = onFormFieldBlur,
            onApplyPreset = onFormApplyPreset,
            onTogglePermission = onFormTogglePermission,
            onRequestTransferFromForm = onRequestTransferFromForm,
            onDismissDiscardForTransfer = onDismissDiscardForTransfer,
            onConfirmDiscardForTransfer = onConfirmDiscardForTransfer,
            onDismiss = onDismissMemberForm,
            onSubmit = onSubmitMemberForm,
        )
    }

    state.transferDialog?.let { dialog ->
        TransferMembershipDialog(
            dialog = dialog,
            onEmailChanged = onTransferEmailChanged,
            onDismiss = onDismissTransfer,
            onSubmit = onSubmitTransfer,
        )
    }

    state.confirmDialog?.let { confirm ->
        CompanyConfirmActionDialog(
            confirm = confirm,
            isSubmitting = state.isMutating,
            onDismiss = onDismissConfirm,
            onConfirm = onConfirmAction,
        )
    }
}

@Composable
private fun CompanyUsersFilterBar(
    state: CompanyUsersState,
    isCompact: Boolean,
    onTabSelected: (CompanyUsersTab) -> Unit,
    onSearchQueryChanged: (String) -> Unit,
    onRoleFilterChanged: (CompanyRoleFilter) -> Unit,
    onStateFilterChanged: (CompanyStateFilter) -> Unit,
    onFirstLoginFilterChanged: (FirstLoginFilter) -> Unit,
    onTermFilterChanged: (MembershipTermFilter) -> Unit,
    onResetFilters: () -> Unit,
    onGrantsSearchChanged: (String) -> Unit,
    onGrantsTermFilterChanged: (GrantTermFilter) -> Unit,
) {
    val isMembersMode = state.activeTab == CompanyUsersTab.MEMBERS
    val searchQuery = if (isMembersMode) state.filter.searchQuery else state.grantsFilter.searchQuery
    val onSearchChanged = if (isMembersMode) onSearchQueryChanged else onGrantsSearchChanged
    val searchPlaceholder =
        if (isMembersMode) {
            stringResource(Res.string.users_search_company_placeholder)
        } else {
            stringResource(Res.string.users_search_grants_placeholder)
        }
    val hasAnyMemberFilter =
        state.filter.role != CompanyRoleFilter.ALL ||
            state.filter.state != CompanyStateFilter.ALL ||
            state.filter.firstLogin != FirstLoginFilter.ALL ||
            state.filter.term != MembershipTermFilter.ALL

    BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
        val isSingleRowWide = maxWidth >= AmberBreakpoints.EventsWide
        val isNarrowCompact = isCompact && maxWidth < AmberBreakpoints.UsersFilterCompact

        when {
            isSingleRowWide -> {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(AmberDimens.GapSmall),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    SearchFilterField(
                        value = searchQuery,
                        onValueChange = onSearchChanged,
                        placeholder = searchPlaceholder,
                        modifier = Modifier.weight(1f),
                    )
                    if (isMembersMode) {
                        RoleFilterDropdown(
                            selected = state.filter.role,
                            onSelected = onRoleFilterChanged,
                            modifier = Modifier.width(AmberDimens.UsersFilterRoleWidth),
                        )
                        StateFilterDropdown(
                            selected = state.filter.state,
                            onSelected = onStateFilterChanged,
                            modifier = Modifier.width(AmberDimens.UsersFilterStatusWidth),
                        )
                        ExtraFiltersDropdown(
                            firstLogin = state.filter.firstLogin,
                            term = state.filter.term,
                            hasAnyFilter = hasAnyMemberFilter,
                            onFirstLoginChanged = onFirstLoginFilterChanged,
                            onTermChanged = onTermFilterChanged,
                            onResetFilters = onResetFilters,
                            modifier = Modifier.width(AmberDimens.UsersFilterMoreWidth),
                        )
                        ModeDropdown(
                            activeTab = state.activeTab,
                            onTabSelected = onTabSelected,
                            modifier = Modifier.width(AmberDimens.UsersFilterModeWidth),
                        )
                    } else {
                        GrantTermDropdown(
                            selected = state.grantsFilter.term,
                            onSelected = onGrantsTermFilterChanged,
                            modifier = Modifier.width(AmberDimens.UsersFilterTermWidth),
                        )
                        ModeDropdown(
                            activeTab = state.activeTab,
                            onTabSelected = onTabSelected,
                            modifier = Modifier.width(AmberDimens.UsersFilterModeWidth),
                        )
                    }
                }
            }

            !isNarrowCompact -> {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(AmberDimens.GapSmall),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(AmberDimens.GapSmall),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        SearchFilterField(
                            value = searchQuery,
                            onValueChange = onSearchChanged,
                            placeholder = searchPlaceholder,
                            modifier = Modifier.weight(1f),
                        )
                        if (!isMembersMode) {
                            GrantTermDropdown(
                                selected = state.grantsFilter.term,
                                onSelected = onGrantsTermFilterChanged,
                                modifier = Modifier.width(AmberDimens.UsersFilterTermWidth),
                            )
                        }
                        ModeDropdown(
                            activeTab = state.activeTab,
                            onTabSelected = onTabSelected,
                            modifier = Modifier.width(AmberDimens.UsersFilterModeWidth),
                        )
                    }
                    if (isMembersMode) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(AmberDimens.GapSmall),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            RoleFilterDropdown(
                                selected = state.filter.role,
                                onSelected = onRoleFilterChanged,
                                modifier = Modifier.weight(1f),
                            )
                            StateFilterDropdown(
                                selected = state.filter.state,
                                onSelected = onStateFilterChanged,
                                modifier = Modifier.weight(1f),
                            )
                            ExtraFiltersDropdown(
                                firstLogin = state.filter.firstLogin,
                                term = state.filter.term,
                                hasAnyFilter = hasAnyMemberFilter,
                                onFirstLoginChanged = onFirstLoginFilterChanged,
                                onTermChanged = onTermFilterChanged,
                                onResetFilters = onResetFilters,
                                modifier = Modifier.weight(1f),
                            )
                        }
                    }
                }
            }

            else -> {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(AmberDimens.GapSmall),
                ) {
                    SearchFilterField(
                        value = searchQuery,
                        onValueChange = onSearchChanged,
                        placeholder = searchPlaceholder,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    if (isMembersMode) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(AmberDimens.GapSmall),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            RoleFilterDropdown(
                                selected = state.filter.role,
                                onSelected = onRoleFilterChanged,
                                modifier = Modifier.weight(1f),
                            )
                            StateFilterDropdown(
                                selected = state.filter.state,
                                onSelected = onStateFilterChanged,
                                modifier = Modifier.weight(1f),
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(AmberDimens.GapSmall),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            ExtraFiltersDropdown(
                                firstLogin = state.filter.firstLogin,
                                term = state.filter.term,
                                hasAnyFilter = hasAnyMemberFilter,
                                onFirstLoginChanged = onFirstLoginFilterChanged,
                                onTermChanged = onTermFilterChanged,
                                onResetFilters = onResetFilters,
                                modifier = Modifier.weight(1f),
                            )
                            ModeDropdown(
                                activeTab = state.activeTab,
                                onTabSelected = onTabSelected,
                                modifier = Modifier.weight(1f),
                            )
                        }
                    } else {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(AmberDimens.GapSmall),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            GrantTermDropdown(
                                selected = state.grantsFilter.term,
                                onSelected = onGrantsTermFilterChanged,
                                modifier = Modifier.weight(1f),
                            )
                            ModeDropdown(
                                activeTab = state.activeTab,
                                onTabSelected = onTabSelected,
                                modifier = Modifier.weight(1f),
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SearchFilterField(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    modifier: Modifier = Modifier,
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isFocused by interactionSource.collectIsFocusedAsState()
    val leadingTint by animateColorAsState(
        targetValue =
            if (isFocused || value.isNotEmpty()) {
                MaterialTheme.colorScheme.primary
            } else {
                MaterialTheme.colorScheme.onSurfaceVariant
            },
        animationSpec = tween(durationMillis = 180),
        label = "users-search-leading-tint",
    )

    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        interactionSource = interactionSource,
        textStyle = MaterialTheme.typography.bodyMedium,
        label = {
            Text(
                text = stringResource(Res.string.users_search_label),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        },
        placeholder = {
            Text(
                text = placeholder,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        },
        leadingIcon = {
            Icon(
                painter = painterResource(Res.drawable.ic_search),
                contentDescription = null,
                tint = leadingTint,
                modifier = Modifier.size(AmberDimens.ListIcon),
            )
        },
        trailingIcon = {
            Box(
                modifier = Modifier.size(AmberDimens.EventsFieldActionSlot),
                contentAlignment = Alignment.Center,
            ) {
                if (value.isNotEmpty()) {
                    IconButton(
                        onClick = { onValueChange("") },
                        modifier = Modifier.size(AmberDimens.EventsFieldActionSlot),
                    ) {
                        Icon(
                            painter = painterResource(Res.drawable.ic_close),
                            contentDescription = null,
                            modifier = Modifier.size(AmberDimens.ListIcon),
                        )
                    }
                }
            }
        },
        singleLine = true,
        shape = RoundedCornerShape(AmberCorners.Medium),
        colors =
            OutlinedTextFieldDefaults.colors(
                focusedBorderColor = MaterialTheme.colorScheme.primary,
                unfocusedBorderColor = MaterialTheme.colorScheme.outline,
                focusedLabelColor = MaterialTheme.colorScheme.primary,
                unfocusedLabelColor = MaterialTheme.colorScheme.onSurfaceVariant,
                cursorColor = MaterialTheme.colorScheme.primary,
            ),
        modifier = modifier.height(AmberDimens.EventsFilterFieldHeight),
    )
}

@Composable
private fun RoleFilterDropdown(
    selected: CompanyRoleFilter,
    onSelected: (CompanyRoleFilter) -> Unit,
    modifier: Modifier = Modifier,
) {
    val selectedText =
        when (selected) {
            CompanyRoleFilter.ALL -> stringResource(Res.string.users_filter_role_all)
            CompanyRoleFilter.ADMINISTRATOR -> stringResource(Res.string.users_filter_role_admin)
            CompanyRoleFilter.OPERATOR -> stringResource(Res.string.users_filter_role_operator)
            CompanyRoleFilter.OBSERVER -> stringResource(Res.string.users_filter_role_observer)
            CompanyRoleFilter.CUSTOM -> stringResource(Res.string.users_filter_role_custom)
        }
    EventsStyleFilterDropdown(
        label = stringResource(Res.string.users_filter_permissions_short),
        valueText = selectedText,
        isActive = selected != CompanyRoleFilter.ALL,
        options = CompanyRoleFilter.entries,
        selected = selected,
        optionLabel = { entry ->
            when (entry) {
                CompanyRoleFilter.ALL -> stringResource(Res.string.users_filter_role_all)
                CompanyRoleFilter.ADMINISTRATOR -> stringResource(Res.string.users_filter_role_admin)
                CompanyRoleFilter.OPERATOR -> stringResource(Res.string.users_filter_role_operator)
                CompanyRoleFilter.OBSERVER -> stringResource(Res.string.users_filter_role_observer)
                CompanyRoleFilter.CUSTOM -> stringResource(Res.string.users_filter_role_custom)
            }
        },
        onSelect = onSelected,
        modifier = modifier,
    )
}

@Composable
private fun StateFilterDropdown(
    selected: CompanyStateFilter,
    onSelected: (CompanyStateFilter) -> Unit,
    modifier: Modifier = Modifier,
) {
    val selectedText =
        when (selected) {
            CompanyStateFilter.ALL -> stringResource(Res.string.users_filter_state_all)
            CompanyStateFilter.ACTIVE -> stringResource(Res.string.users_filter_state_active)
            CompanyStateFilter.SUSPENDED -> stringResource(Res.string.users_filter_state_suspended)
            CompanyStateFilter.EXPIRED -> stringResource(Res.string.users_filter_state_expired)
        }
    EventsStyleFilterDropdown(
        label = stringResource(Res.string.users_filter_status_short),
        valueText = selectedText,
        isActive = selected != CompanyStateFilter.ALL,
        options = CompanyStateFilter.entries,
        selected = selected,
        optionLabel = { entry ->
            when (entry) {
                CompanyStateFilter.ALL -> stringResource(Res.string.users_filter_state_all)
                CompanyStateFilter.ACTIVE -> stringResource(Res.string.users_filter_state_active)
                CompanyStateFilter.SUSPENDED -> stringResource(Res.string.users_filter_state_suspended)
                CompanyStateFilter.EXPIRED -> stringResource(Res.string.users_filter_state_expired)
            }
        },
        onSelect = onSelected,
        modifier = modifier,
    )
}

@Composable
private fun GrantTermDropdown(
    selected: GrantTermFilter,
    onSelected: (GrantTermFilter) -> Unit,
    modifier: Modifier = Modifier,
) {
    val valueText =
        when (selected) {
            GrantTermFilter.ALL -> stringResource(Res.string.users_filter_term_all)
            GrantTermFilter.PERMANENT -> stringResource(Res.string.users_filter_term_permanent)
            GrantTermFilter.TEMPORARY -> stringResource(Res.string.users_filter_term_temporary)
        }
    EventsStyleFilterDropdown(
        label = stringResource(Res.string.users_filter_term_title),
        valueText = valueText,
        isActive = selected != GrantTermFilter.ALL,
        options = GrantTermFilter.entries,
        selected = selected,
        optionLabel = { entry ->
            when (entry) {
                GrantTermFilter.ALL -> stringResource(Res.string.users_filter_term_all)
                GrantTermFilter.PERMANENT -> stringResource(Res.string.users_filter_term_permanent)
                GrantTermFilter.TEMPORARY -> stringResource(Res.string.users_filter_term_temporary)
            }
        },
        onSelect = onSelected,
        modifier = modifier,
    )
}

@Composable
private fun ModeDropdown(
    activeTab: CompanyUsersTab,
    onTabSelected: (CompanyUsersTab) -> Unit,
    modifier: Modifier = Modifier,
) {
    val valueText =
        when (activeTab) {
            CompanyUsersTab.MEMBERS -> stringResource(Res.string.users_mode_members)
            CompanyUsersTab.SUPPORT_GRANTS -> stringResource(Res.string.users_mode_grants)
        }
    EventsStyleFilterDropdown(
        label = stringResource(Res.string.users_mode_label),
        valueText = valueText,
        isActive = activeTab != CompanyUsersTab.MEMBERS,
        options = CompanyUsersTab.entries,
        selected = activeTab,
        optionLabel = { entry ->
            when (entry) {
                CompanyUsersTab.MEMBERS -> stringResource(Res.string.users_mode_members)
                CompanyUsersTab.SUPPORT_GRANTS -> stringResource(Res.string.users_mode_grants)
            }
        },
        onSelect = onTabSelected,
        modifier = modifier,
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun <T> EventsStyleFilterDropdown(
    label: String,
    valueText: String,
    isActive: Boolean,
    options: List<T>,
    selected: T,
    optionLabel: @Composable (T) -> String,
    onSelect: (T) -> Unit,
    modifier: Modifier = Modifier,
) {
    var expanded by remember { mutableStateOf(false) }
    val arrowRotation by animateFloatAsState(
        targetValue = if (expanded) 180f else 0f,
        animationSpec = tween(durationMillis = 180),
        label = "users-dropdown-arrow-rotation",
    )
    val arrowTint by animateColorAsState(
        targetValue =
            if (expanded || isActive) {
                MaterialTheme.colorScheme.primary
            } else {
                MaterialTheme.colorScheme.onSurfaceVariant
            },
        animationSpec = tween(durationMillis = 180),
        label = "users-dropdown-arrow-tint",
    )

    ExposedDropdownMenuBox(
        expanded = expanded,
        onExpandedChange = { expanded = it },
        modifier = modifier,
    ) {
        OutlinedTextField(
            value = valueText,
            onValueChange = {},
            readOnly = true,
            singleLine = true,
            textStyle = MaterialTheme.typography.bodyMedium,
            label = { Text(text = label, maxLines = 1, overflow = TextOverflow.Ellipsis) },
            trailingIcon = {
                Icon(
                    painter = painterResource(Res.drawable.ic_expand_more),
                    contentDescription = null,
                    tint = arrowTint,
                    modifier = Modifier.size(AmberDimens.ListIcon).rotate(arrowRotation),
                )
            },
            shape = RoundedCornerShape(AmberCorners.Medium),
            colors =
                OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = MaterialTheme.colorScheme.primary,
                    unfocusedBorderColor =
                        if (isActive) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline,
                    focusedLabelColor = MaterialTheme.colorScheme.primary,
                    unfocusedLabelColor =
                        if (isActive) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                    cursorColor = MaterialTheme.colorScheme.primary,
                ),
            modifier =
                Modifier
                    .fillMaxWidth()
                    .height(AmberDimens.EventsFilterFieldHeight)
                    .menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable),
        )
        ExposedDropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false },
        ) {
            options.forEach { option ->
                val isSelected = option == selected
                DropdownMenuItem(
                    text = {
                        Text(
                            text = optionLabel(option),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    },
                    leadingIcon =
                        if (isSelected) {
                            {
                                Icon(
                                    painter = painterResource(Res.drawable.ic_check_circle),
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(18.dp),
                                )
                            }
                        } else {
                            null
                        },
                    onClick = {
                        expanded = false
                        onSelect(option)
                    },
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ExtraFiltersDropdown(
    firstLogin: FirstLoginFilter,
    term: MembershipTermFilter,
    hasAnyFilter: Boolean,
    onFirstLoginChanged: (FirstLoginFilter) -> Unit,
    onTermChanged: (MembershipTermFilter) -> Unit,
    onResetFilters: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var expanded by remember { mutableStateOf(false) }
    val activeCount =
        (if (firstLogin != FirstLoginFilter.ALL) 1 else 0) +
            (if (term != MembershipTermFilter.ALL) 1 else 0)
    val valueText =
        if (activeCount > 0) {
            stringResource(Res.string.users_filter_extra_selected, activeCount)
        } else {
            stringResource(Res.string.users_filter_extra_all)
        }
    val isActive = activeCount > 0
    val arrowRotation by animateFloatAsState(
        targetValue = if (expanded) 180f else 0f,
        animationSpec = tween(durationMillis = 180),
        label = "users-extra-arrow-rotation",
    )
    val arrowTint by animateColorAsState(
        targetValue =
            if (expanded || isActive) {
                MaterialTheme.colorScheme.primary
            } else {
                MaterialTheme.colorScheme.onSurfaceVariant
            },
        animationSpec = tween(durationMillis = 180),
        label = "users-extra-arrow-tint",
    )

    ExposedDropdownMenuBox(
        expanded = expanded,
        onExpandedChange = { expanded = it },
        modifier = modifier,
    ) {
        OutlinedTextField(
            value = valueText,
            onValueChange = {},
            readOnly = true,
            singleLine = true,
            textStyle = MaterialTheme.typography.bodyMedium,
            label = {
                Text(
                    text = stringResource(Res.string.users_filter_more),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            },
            trailingIcon = {
                Icon(
                    painter = painterResource(Res.drawable.ic_expand_more),
                    contentDescription = null,
                    tint = arrowTint,
                    modifier = Modifier.size(AmberDimens.ListIcon).rotate(arrowRotation),
                )
            },
            shape = RoundedCornerShape(AmberCorners.Medium),
            colors =
                OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = MaterialTheme.colorScheme.primary,
                    unfocusedBorderColor =
                        if (isActive) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline,
                    focusedLabelColor = MaterialTheme.colorScheme.primary,
                    unfocusedLabelColor =
                        if (isActive) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                    cursorColor = MaterialTheme.colorScheme.primary,
                ),
            modifier =
                Modifier
                    .fillMaxWidth()
                    .height(AmberDimens.EventsFilterFieldHeight)
                    .menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable),
        )
        DropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false },
        ) {
            Text(
                text = stringResource(Res.string.users_filter_first_login_title),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = AmberDimens.GapMedium, vertical = AmberDimens.UsersGapTiny),
            )
            FirstLoginFilter.entries.forEach { entry ->
                val text =
                    when (entry) {
                        FirstLoginFilter.ALL -> stringResource(Res.string.users_filter_login_all)
                        FirstLoginFilter.PENDING -> stringResource(Res.string.users_filter_login_pending)
                        FirstLoginFilter.LOGGED_IN -> stringResource(Res.string.users_filter_login_logged_in)
                    }
                DropdownMenuItem(
                    text = { Text(text) },
                    leadingIcon =
                        if (entry == firstLogin) {
                            {
                                Icon(
                                    painter = painterResource(Res.drawable.ic_check_circle),
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(18.dp),
                                )
                            }
                        } else {
                            null
                        },
                    onClick = { onFirstLoginChanged(entry) },
                )
            }
            HorizontalDivider()
            Text(
                text = stringResource(Res.string.users_filter_term_title),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = AmberDimens.GapMedium, vertical = AmberDimens.UsersGapTiny),
            )
            MembershipTermFilter.entries.forEach { entry ->
                val text =
                    when (entry) {
                        MembershipTermFilter.ALL -> stringResource(Res.string.users_filter_term_all)
                        MembershipTermFilter.PERMANENT -> stringResource(Res.string.users_filter_term_permanent)
                        MembershipTermFilter.TEMPORARY -> stringResource(Res.string.users_filter_term_temporary)
                    }
                DropdownMenuItem(
                    text = { Text(text) },
                    leadingIcon =
                        if (entry == term) {
                            {
                                Icon(
                                    painter = painterResource(Res.drawable.ic_check_circle),
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(18.dp),
                                )
                            }
                        } else {
                            null
                        },
                    onClick = { onTermChanged(entry) },
                )
            }
            if (hasAnyFilter) {
                HorizontalDivider()
                DropdownMenuItem(
                    text = {
                        Text(
                            text = stringResource(Res.string.users_filter_reset),
                            color = MaterialTheme.colorScheme.primary,
                        )
                    },
                    onClick = {
                        expanded = false
                        onResetFilters()
                    },
                )
            }
        }
    }
}

@Composable
private fun CompanyMembersTablePane(
    state: CompanyUsersState,
    onSelectMember: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val visible = state.visibleMembers
    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(AmberDimens.GapSmall),
    ) {
        // Table header pill
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(AmberCorners.ExtraLarge),
            color = MaterialTheme.colorScheme.surfaceContainer,
        ) {
            Row(
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .padding(horizontal = AmberDimens.CardPadding, vertical = AmberDimens.UsersCardPadding),
                horizontalArrangement = Arrangement.spacedBy(AmberDimens.GapSmall),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = stringResource(Res.string.users_table_col_name_email),
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.weight(1.25f),
                )
                Text(
                    text = stringResource(Res.string.users_table_col_position),
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.weight(0.8f),
                )
                Text(
                    text = stringResource(Res.string.users_table_col_status),
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.weight(0.95f),
                )
                Text(
                    text = stringResource(Res.string.users_table_col_permissions),
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.weight(1.35f),
                )
                Text(
                    text = stringResource(Res.string.users_table_col_expires_at),
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.weight(0.65f),
                )
            }
        }

        when {
            state.members.isEmpty() -> {
                EmptyPlaceholder(text = stringResource(Res.string.users_empty_company))
            }

            visible.isEmpty() -> {
                EmptyPlaceholder(text = stringResource(Res.string.users_empty_filtered))
            }

            else -> {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.spacedBy(AmberDimens.GapSmall),
                ) {
                    items(visible, key = { it.userId }) { member ->
                        CompanyMemberTableRow(
                            member = member,
                            isSelected = member.userId == state.selectedUserId,
                            onClick = { onSelectMember(member.userId) },
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CompanyMemberTableRow(
    member: CompanyMemberItem,
    isSelected: Boolean,
    onClick: () -> Unit,
) {
    val bgColor =
        if (isSelected) {
            MaterialTheme.colorScheme.secondaryContainer
        } else {
            MaterialTheme.colorScheme.surfaceContainerLow
        }
    val border =
        if (isSelected) {
            BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary)
        } else {
            null
        }

    Surface(
        modifier =
            Modifier
                .fillMaxWidth()
                .heightIn(min = AmberDimens.UsersTableRowMinHeight)
                .clip(RoundedCornerShape(AmberCorners.Large))
                .clickable(onClick = onClick),
        shape = RoundedCornerShape(AmberCorners.Large),
        color = bgColor,
        border = border,
    ) {
        Row(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .padding(horizontal = AmberDimens.CardPadding, vertical = AmberDimens.UsersCardPadding),
            horizontalArrangement = Arrangement.spacedBy(AmberDimens.GapSmall),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            // Col 1: Name, Email (+ extra access origins badge if applicable)
            Column(
                modifier = Modifier.weight(1.25f),
                verticalArrangement = Arrangement.spacedBy(AmberDimens.UsersGapTiny),
            ) {
                Text(
                    text = member.fullName,
                    style = MaterialTheme.typography.titleSmall,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = member.email,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                if (member.hasAdditionalAccessOrigins) {
                    StatusPillBadge(
                        text = stringResource(Res.string.users_badge_extra_origins),
                        containerColor = MaterialTheme.colorScheme.tertiaryContainer,
                        contentColor = MaterialTheme.colorScheme.onTertiaryContainer,
                    )
                }
            }

            // Col 2: Position
            Text(
                text = member.position?.takeIf { it.isNotBlank() } ?: "—",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(0.8f),
            )

            // Col 3: Status dot pills
            Box(modifier = Modifier.weight(0.95f)) {
                MemberStatusBadges(
                    effectiveState = member.effectiveState,
                    isAccountFrozen = member.isAccountFrozen,
                    isPendingFirstLogin = member.isPendingFirstLogin,
                )
            }

            // Col 4: Permissions (outlined pills: up to 2 permissions + +N)
            Box(modifier = Modifier.weight(1.35f)) {
                val sortedPerms = member.tenantPermissions.sortedBy { it.ordinal }
                if (sortedPerms.isEmpty()) {
                    Text(
                        text = stringResource(Res.string.users_label_no_permissions),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                } else {
                    val displayed = sortedPerms.take(2)
                    val remaining = sortedPerms.size - displayed.size
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(AmberDimens.UsersGapTiny),
                        verticalArrangement = Arrangement.spacedBy(AmberDimens.UsersGapTiny),
                    ) {
                        displayed.forEach { perm ->
                            PermissionTagChip(text = stringResource(perm.labelRes()))
                        }
                        if (remaining > 0) {
                            PermissionTagChip(
                                text = stringResource(Res.string.users_badge_more_count, remaining),
                            )
                        }
                    }
                }
            }

            // Col 5: Active until
            Text(
                text =
                    member.expiresAt?.let(MembershipDateCodec::formatDisplay)
                        ?: stringResource(Res.string.users_badge_permanent),
                style = MaterialTheme.typography.bodyMedium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(0.65f),
            )
        }
    }
}

@Composable
private fun CompanyMembersCompactListPane(
    state: CompanyUsersState,
    onSelectMember: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val visible = state.visibleMembers
    when {
        state.members.isEmpty() -> EmptyPlaceholder(text = stringResource(Res.string.users_empty_company))
        visible.isEmpty() -> EmptyPlaceholder(text = stringResource(Res.string.users_empty_filtered))
        else -> {
            LazyColumn(
                modifier = modifier,
                verticalArrangement = Arrangement.spacedBy(AmberDimens.GapSmall),
            ) {
                items(visible, key = { it.userId }) { member ->
                    CompanyMemberCard(
                        member = member,
                        isSelected = member.userId == state.selectedUserId,
                        onClick = { onSelectMember(member.userId) },
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CompanyMemberCard(
    member: CompanyMemberItem,
    isSelected: Boolean,
    onClick: () -> Unit,
) {
    val bgColor =
        if (isSelected) {
            MaterialTheme.colorScheme.secondaryContainer
        } else {
            MaterialTheme.colorScheme.surfaceContainerLow
        }
    val preset = TenantPermissionCatalog.resolveCanonicalRolePreset(member.tenantPermissions)
    Surface(
        modifier =
            Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(AmberCorners.Large))
                .clickable(onClick = onClick),
        color = bgColor,
        shape = RoundedCornerShape(AmberCorners.Large),
    ) {
        Column(
            modifier = Modifier.padding(AmberDimens.UsersCardPadding),
            verticalArrangement = Arrangement.spacedBy(AmberDimens.UsersGapTiny),
        ) {
            Text(
                text = member.fullName,
                style = MaterialTheme.typography.titleSmall,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = member.email,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (!member.position.isNullOrBlank()) {
                Text(
                    text = member.position,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(AmberDimens.UsersGapTiny),
                verticalArrangement = Arrangement.spacedBy(AmberDimens.UsersGapTiny),
            ) {
                MemberStatusBadges(
                    effectiveState = member.effectiveState,
                    isAccountFrozen = member.isAccountFrozen,
                    isPendingFirstLogin = member.isPendingFirstLogin,
                )
                PermissionTagChip(text = stringResource(preset.labelRes()))
                StatusPillBadge(
                    text =
                        member.expiresAt?.let {
                            stringResource(Res.string.users_badge_until, MembershipDateCodec.formatDisplay(it))
                        } ?: stringResource(Res.string.users_badge_permanent),
                    containerColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                    contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                if (member.hasAdditionalAccessOrigins) {
                    StatusPillBadge(
                        text = stringResource(Res.string.users_badge_extra_origins),
                        containerColor = MaterialTheme.colorScheme.tertiaryContainer,
                        contentColor = MaterialTheme.colorScheme.onTertiaryContainer,
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CompanyMemberDetailPane(
    member: CompanyMemberItem,
    state: CompanyUsersState,
    showBack: Boolean,
    onBack: () -> Unit,
    onDetailTabSelected: (CompanyDetailTab) -> Unit,
    onOpenEdit: () -> Unit,
    onOpenTransfer: () -> Unit,
    onSuspend: () -> Unit,
    onResume: () -> Unit,
    onRemove: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val isSelf = state.currentUserId != null && state.currentUserId == member.userId
    val canonicalPreset = TenantPermissionCatalog.resolveCanonicalRolePreset(member.tenantPermissions)
    var menuExpanded by remember(member.userId) { mutableStateOf(false) }

    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(AmberDimens.GapMedium),
    ) {
        // Header with optional visual Back button on narrow screens
        Box(modifier = Modifier.fillMaxWidth()) {
            if (showBack) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier.align(Alignment.TopStart),
                ) {
                    Icon(
                        painter = painterResource(Res.drawable.ic_arrow_back),
                        contentDescription = stringResource(Res.string.users_action_back),
                        modifier = Modifier.size(AmberDimens.ListIcon),
                    )
                }
            }
            Column(
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .padding(horizontal = if (showBack) 48.dp else 0.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(AmberDimens.UsersGapTiny),
            ) {
                Text(
                    text = member.fullName,
                    style = MaterialTheme.typography.headlineSmall,
                    textAlign = TextAlign.Center,
                )
                Text(
                    text = member.email,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                )
                if (!member.position.isNullOrBlank()) {
                    Text(
                        text = member.position,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                    )
                }
                Spacer(modifier = Modifier.height(AmberDimens.UsersGapTiny))
                FlowRow(
                    horizontalArrangement =
                        Arrangement.spacedBy(
                            AmberDimens.UsersGapTiny,
                            Alignment.CenterHorizontally,
                        ),
                    verticalArrangement = Arrangement.spacedBy(AmberDimens.UsersGapTiny),
                ) {
                    MemberStatusBadges(
                        effectiveState = member.effectiveState,
                        isAccountFrozen = member.isAccountFrozen,
                        isPendingFirstLogin = member.isPendingFirstLogin,
                        horizontalAlignment = Alignment.CenterHorizontally,
                    )
                    PermissionTagChip(text = stringResource(canonicalPreset.labelRes()))
                }
            }
        }

        if (state.canReadAudit) {
            DetailPillSegmentedSwitch(
                selectedTab = state.detailTab,
                onTabSelected = onDetailTabSelected,
            )
        }

        if (state.detailTab == CompanyDetailTab.HISTORY && state.canReadAudit) {
            Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                when {
                    state.isHistoryLoading -> {
                        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            CircularProgressIndicator()
                        }
                    }

                    state.historyError -> {
                        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            AmberButton(
                                text = stringResource(Res.string.users_action_retry),
                                onClick = { onDetailTabSelected(CompanyDetailTab.HISTORY) },
                            )
                        }
                    }

                    state.historyEvents.isEmpty() -> {
                        EmptyPlaceholder(text = stringResource(Res.string.users_empty_history))
                    }

                    else -> {
                        LazyColumn(
                            modifier = Modifier.fillMaxSize(),
                            verticalArrangement = Arrangement.spacedBy(AmberDimens.GapSmall),
                        ) {
                            items(state.historyEvents, key = { it.eventId }) { event ->
                                UserHistoryEventCard(event = event)
                            }
                        }
                    }
                }
            }
        } else {
            Column(
                modifier =
                    Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(AmberDimens.GapSmall),
            ) {
                Text(
                    text =
                        member.lastLoginAt?.let {
                            stringResource(Res.string.users_label_last_login, it.toString())
                        } ?: stringResource(Res.string.users_label_never_logged_in),
                    style = MaterialTheme.typography.bodyMedium,
                )

                val termDisplay =
                    member.expiresAt?.let(MembershipDateCodec::formatDisplay)
                        ?: stringResource(Res.string.users_badge_permanent)
                Text(
                    text = stringResource(Res.string.users_label_active_until_tz, termDisplay, state.businessTimezone),
                    style = MaterialTheme.typography.bodyMedium,
                )

                if (isSelf) {
                    Surface(
                        shape = RoundedCornerShape(AmberCorners.Medium),
                        color = MaterialTheme.colorScheme.secondaryContainer,
                    ) {
                        Text(
                            text = stringResource(Res.string.users_label_self_card_notice),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                            modifier = Modifier.padding(AmberDimens.UsersCardPadding),
                        )
                    }
                }

                Spacer(modifier = Modifier.height(AmberDimens.UsersGapTiny))
                Text(
                    text = stringResource(Res.string.users_label_effective_origins),
                    style = MaterialTheme.typography.titleSmall,
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(AmberDimens.UsersGapTiny),
                    verticalArrangement = Arrangement.spacedBy(AmberDimens.UsersGapTiny),
                ) {
                    member.activeOrigins.forEach { origin ->
                        StatusPillBadge(
                            text = stringResource(origin.labelRes()),
                            containerColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                            contentColor = MaterialTheme.colorScheme.onSurface,
                        )
                    }
                }

                Spacer(modifier = Modifier.height(AmberDimens.UsersGapTiny))
                Text(
                    text = stringResource(Res.string.users_label_permissions),
                    style = MaterialTheme.typography.titleMedium,
                )
                if (member.tenantPermissions.isEmpty()) {
                    Text(
                        text = stringResource(Res.string.users_label_no_permissions),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                } else {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(AmberDimens.GapSmall),
                        verticalArrangement = Arrangement.spacedBy(AmberDimens.GapSmall),
                    ) {
                        member.tenantPermissions.sortedBy { it.ordinal }.forEach { permission ->
                            PermissionTagChip(
                                text = stringResource(permission.labelRes()),
                                isLarge = true,
                            )
                        }
                    }
                }
            }
        }

        if (state.canManageUsers) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (!isSelf) {
                    Box {
                        OutlinedIconButton(
                            onClick = { menuExpanded = true },
                            enabled = !state.isMutating,
                            shape = CircleShape,
                        ) {
                            Icon(
                                painter = painterResource(Res.drawable.ic_more_vert),
                                contentDescription = stringResource(Res.string.users_label_more_actions),
                                modifier = Modifier.size(AmberDimens.ListIcon),
                            )
                        }
                        DropdownMenu(
                            expanded = menuExpanded,
                            onDismissRequest = { menuExpanded = false },
                        ) {
                            if (member.manualState == MembershipManualState.SUSPENDED) {
                                DropdownMenuItem(
                                    text = { Text(stringResource(Res.string.users_action_resume)) },
                                    leadingIcon = {
                                        Icon(
                                            painter = painterResource(Res.drawable.ic_play),
                                            contentDescription = null,
                                            modifier = Modifier.size(18.dp),
                                        )
                                    },
                                    onClick = {
                                        menuExpanded = false
                                        onResume()
                                    },
                                )
                            } else {
                                DropdownMenuItem(
                                    text = { Text(stringResource(Res.string.users_action_suspend)) },
                                    leadingIcon = {
                                        Icon(
                                            painter = painterResource(Res.drawable.ic_pause),
                                            contentDescription = null,
                                            modifier = Modifier.size(18.dp),
                                        )
                                    },
                                    onClick = {
                                        menuExpanded = false
                                        onSuspend()
                                    },
                                )
                                DropdownMenuItem(
                                    text = { Text(stringResource(Res.string.users_action_transfer_email_short)) },
                                    leadingIcon = {
                                        Icon(
                                            painter = painterResource(Res.drawable.ic_mail),
                                            contentDescription = null,
                                            modifier = Modifier.size(18.dp),
                                        )
                                    },
                                    onClick = {
                                        menuExpanded = false
                                        onOpenTransfer()
                                    },
                                )
                            }
                            HorizontalDivider()
                            DropdownMenuItem(
                                text = {
                                    Text(
                                        text = stringResource(Res.string.users_action_remove),
                                        color = MaterialTheme.colorScheme.error,
                                    )
                                },
                                leadingIcon = {
                                    Icon(
                                        painter = painterResource(Res.drawable.ic_delete),
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.error,
                                        modifier = Modifier.size(18.dp),
                                    )
                                },
                                onClick = {
                                    menuExpanded = false
                                    onRemove()
                                },
                            )
                        }
                    }
                } else {
                    Spacer(modifier = Modifier.width(1.dp))
                }

                AmberButton(
                    text = stringResource(Res.string.users_action_edit),
                    onClick = onOpenEdit,
                    enabled = !state.isMutating,
                )
            }
        }
    }
}

@Composable
private fun DetailPillSegmentedSwitch(
    selectedTab: CompanyDetailTab,
    onTabSelected: (CompanyDetailTab) -> Unit,
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(50),
        color = MaterialTheme.colorScheme.surfaceContainer,
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(AmberDimens.UsersGapTiny),
            horizontalArrangement = Arrangement.spacedBy(AmberDimens.UsersGapTiny),
        ) {
            listOf(
                CompanyDetailTab.PROFILE to Res.string.users_tab_profile,
                CompanyDetailTab.HISTORY to Res.string.users_tab_history,
            ).forEach { (tab, labelRes) ->
                val selected = tab == selectedTab
                Surface(
                    modifier =
                        Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(50))
                            .clickable { onTabSelected(tab) },
                    shape = RoundedCornerShape(50),
                    color =
                        if (selected) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.surfaceContainer
                        },
                ) {
                    Text(
                        text = stringResource(labelRes),
                        style = MaterialTheme.typography.labelLarge,
                        color =
                            if (selected) {
                                MaterialTheme.colorScheme.onPrimary
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            },
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(vertical = AmberDimens.GapSmall),
                    )
                }
            }
        }
    }
}

@Composable
private fun CompanySupportGrantsSection(
    state: CompanyUsersState,
    modifier: Modifier = Modifier,
) {
    val visible = state.visibleGrants
    if (visible.isEmpty()) {
        Box(modifier = modifier, contentAlignment = Alignment.Center) {
            Text(
                text = stringResource(Res.string.users_empty_grants),
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    } else {
        LazyColumn(
            modifier = modifier,
            verticalArrangement = Arrangement.spacedBy(AmberDimens.GapSmall),
        ) {
            items(visible, key = { it.grantId }) { grant ->
                CompanySupportGrantCard(grant = grant)
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CompanySupportGrantCard(grant: CompanySupportGrantItem) {
    Column(
        modifier =
            Modifier
                .fillMaxWidth()
                .background(
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    shape = RoundedCornerShape(AmberCorners.Large),
                ).padding(AmberDimens.CardPadding),
        verticalArrangement = Arrangement.spacedBy(AmberDimens.GapSmall),
    ) {
        Text(text = grant.email, style = MaterialTheme.typography.titleMedium)
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(AmberDimens.GapSmall),
            verticalArrangement = Arrangement.spacedBy(AmberDimens.UsersGapTiny),
        ) {
            StatusPillBadge(
                text =
                    grant.expiresAt?.toString()
                        ?: stringResource(Res.string.users_badge_permanent),
                containerColor = MaterialTheme.colorScheme.tertiaryContainer,
                contentColor = MaterialTheme.colorScheme.onTertiaryContainer,
            )
            if (grant.allowBillingOverride) {
                StatusPillBadge(
                    text = stringResource(Res.string.users_badge_billing_override),
                    containerColor = MaterialTheme.colorScheme.secondaryContainer,
                    contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                )
            }
            grant.ticketReference?.let { ticket ->
                StatusPillBadge(
                    text = ticket,
                    containerColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                    contentColor = MaterialTheme.colorScheme.onSurface,
                )
            }
        }
        grant.grantedByEmail?.let { grantor ->
            Text(
                text = stringResource(Res.string.users_label_granted_by, grantor),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Text(
            text = stringResource(Res.string.users_label_support_permissions),
            style = MaterialTheme.typography.labelMedium,
        )
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(AmberDimens.UsersGapTiny),
            verticalArrangement = Arrangement.spacedBy(AmberDimens.UsersGapTiny),
        ) {
            grant.supportPermissions.forEach { perm ->
                StatusPillBadge(
                    text = stringResource(perm.labelRes()),
                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                    contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                )
            }
        }
    }
}

@Composable
private fun CompanyMemberFormDialog(
    form: CompanyMemberFormState,
    canManageUsers: Boolean,
    grantablePermissions: Set<TenantPermission>,
    onEmailChanged: (String) -> Unit,
    onFullNameChanged: (String) -> Unit,
    onPositionChanged: (String) -> Unit,
    onPermanentChanged: (Boolean) -> Unit,
    onExpiresChanged: (String) -> Unit,
    onFieldBlur: (MembershipFormField) -> Unit,
    onApplyPreset: (TenantRolePreset) -> Unit,
    onTogglePermission: (TenantPermission, Boolean) -> Unit,
    onRequestTransferFromForm: () -> Unit,
    onDismissDiscardForTransfer: () -> Unit,
    onConfirmDiscardForTransfer: () -> Unit,
    onDismiss: () -> Unit,
    onSubmit: () -> Unit,
) {
    val title =
        stringResource(
            if (form.isEdit) Res.string.users_form_edit_title else Res.string.users_form_add_title,
        )
    AdaptiveMembershipDialogContainer(
        title = title,
        subtitle = if (form.isEdit) form.email else null,
        onDismiss = onDismiss,
        dismissEnabled = !form.isSubmitting,
        footerStart = {
            if (canManageUsers && form.canTransferFromForm) {
                TextButton(
                    onClick = onRequestTransferFromForm,
                    enabled = !form.isSubmitting,
                ) {
                    Icon(
                        painter = painterResource(Res.drawable.ic_mail),
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.width(AmberDimens.GapSmall))
                    Text(stringResource(Res.string.users_action_transfer_email_short))
                }
            }
        },
        footerEnd = {
            TextButton(
                onClick = onDismiss,
                enabled = !form.isSubmitting,
            ) {
                Text(stringResource(Res.string.users_action_cancel))
            }
            AmberButton(
                text = stringResource(Res.string.users_action_save),
                onClick = onSubmit,
                enabled = !form.isSubmitting,
                isLoading = form.isSubmitting,
            )
        },
        leftColumn = {
            MembershipFormFields(
                email = if (!form.isEdit) form.email else null,
                emailEnabled = !form.isEdit,
                emailErrorRes = form.emailErrorRes,
                onEmailChanged = if (!form.isEdit) onEmailChanged else null,
                fullName = form.fullName,
                fullNameErrorRes = form.fullNameErrorRes,
                onFullNameChanged = onFullNameChanged,
                position = form.position,
                onPositionChanged = onPositionChanged,
                isPermanent = form.isPermanent,
                expiresAtInput = form.expiresAtInput,
                expiresAtErrorRes = form.expiresAtErrorRes,
                termEnabled = !form.isSelf,
                businessTimezone = form.businessTimezone,
                onPermanentChanged = onPermanentChanged,
                onExpiresAtChanged = onExpiresChanged,
                onFieldBlur = onFieldBlur,
                enabled = !form.isSubmitting,
            )
        },
        rightColumn = {
            TenantPermissionMatrixEditor(
                selectedPermissions = form.permissions,
                grantablePermissions = grantablePermissions,
                enabled = !form.isSubmitting,
                isSelf = form.isSelf,
                lockedExistingPermissions = form.lockedExistingPermissions,
                onApplyPreset = onApplyPreset,
                onTogglePermission = onTogglePermission,
            )
            form.errorRes?.let { errRes ->
                Text(
                    text = stringResource(errRes),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error,
                )
            }
        },
    )

    if (form.showDiscardForTransferConfirm) {
        AlertDialog(
            onDismissRequest = onDismissDiscardForTransfer,
            title = { Text(stringResource(Res.string.users_confirm_discard_for_transfer_title)) },
            text = { Text(stringResource(Res.string.users_confirm_discard_for_transfer_body)) },
            confirmButton = {
                AmberButton(
                    text = stringResource(Res.string.users_action_discard_and_transfer),
                    onClick = onConfirmDiscardForTransfer,
                )
            },
            dismissButton = {
                TextButton(onClick = onDismissDiscardForTransfer) {
                    Text(stringResource(Res.string.users_action_cancel))
                }
            },
        )
    }
}

@Composable
private fun TransferMembershipDialog(
    dialog: TransferMembershipDialogState,
    onEmailChanged: (String) -> Unit,
    onDismiss: () -> Unit,
    onSubmit: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(Res.string.users_confirm_transfer_title)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(AmberDimens.GapSmall)) {
                Text(
                    text = dialog.sourceEmail,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                OutlinedTextField(
                    value = dialog.targetEmail,
                    onValueChange = onEmailChanged,
                    label = { Text(stringResource(Res.string.users_field_target_email)) },
                    isError = dialog.targetEmailErrorRes != null,
                    supportingText =
                        dialog.targetEmailErrorRes?.let { err ->
                            { Text(text = stringResource(err)) }
                        },
                    enabled = !dialog.isSubmitting,
                    singleLine = true,
                    shape = RoundedCornerShape(AmberCorners.Medium),
                    modifier = Modifier.fillMaxWidth(),
                )
                dialog.errorRes?.let { errRes ->
                    Text(
                        text = stringResource(errRes),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error,
                    )
                }
            }
        },
        confirmButton = {
            AmberButton(
                text = stringResource(Res.string.users_action_transfer_email),
                onClick = onSubmit,
                enabled = !dialog.isSubmitting,
                isLoading = dialog.isSubmitting,
            )
        },
        dismissButton = {
            TextButton(onClick = onDismiss, enabled = !dialog.isSubmitting) {
                Text(stringResource(Res.string.users_action_cancel))
            }
        },
    )
}

@Composable
private fun CompanyConfirmActionDialog(
    confirm: CompanyConfirmDialogState,
    isSubmitting: Boolean,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit,
) {
    val titleRes =
        when (confirm) {
            is CompanyConfirmDialogState.Suspend -> Res.string.users_confirm_suspend_title
            is CompanyConfirmDialogState.Remove -> Res.string.users_confirm_remove_title
        }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(titleRes)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(AmberDimens.GapSmall)) {
                Text(text = "${confirm.member.fullName} (${confirm.member.email})")
                if (confirm.hasOtherAccessOrigins) {
                    Text(
                        text = stringResource(Res.string.users_warning_other_origins_preserved),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error,
                    )
                }
            }
        },
        confirmButton = {
            val actionRes =
                when (confirm) {
                    is CompanyConfirmDialogState.Suspend -> Res.string.users_action_suspend
                    is CompanyConfirmDialogState.Remove -> Res.string.users_action_remove
                }
            OutlinedButton(onClick = onConfirm, enabled = !isSubmitting) {
                Text(stringResource(actionRes))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, enabled = !isSubmitting) {
                Text(stringResource(Res.string.users_action_cancel))
            }
        },
    )
}

@Composable
private fun EmptyPlaceholder(
    text: String,
    modifier: Modifier = Modifier,
) {
    Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Text(
            text = text,
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
    }
}
