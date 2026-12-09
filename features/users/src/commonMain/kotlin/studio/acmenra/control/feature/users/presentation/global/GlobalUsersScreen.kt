package studio.acmenra.control.feature.users.presentation.global

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuAnchorType
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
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
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf
import studio.acmenra.control.core.access.domain.model.GlobalPermission
import studio.acmenra.control.core.access.domain.model.SupportGrantStatus
import studio.acmenra.control.core.access.domain.model.SupportMode
import studio.acmenra.control.core.access.domain.model.SupportPermission
import studio.acmenra.control.core.access.domain.model.TenantPermission
import studio.acmenra.control.core.ui.components.AmberButton
import studio.acmenra.control.core.ui.components.AmberDatePickerDialog
import studio.acmenra.control.core.ui.components.AmberOutlinedButton
import studio.acmenra.control.core.ui.components.PlatformBackHandler
import studio.acmenra.control.core.ui.components.ProvideTopBar
import studio.acmenra.control.core.ui.generated.resources.Res
import studio.acmenra.control.core.ui.generated.resources.ic_add
import studio.acmenra.control.core.ui.generated.resources.ic_arrow_back
import studio.acmenra.control.core.ui.generated.resources.ic_calendar
import studio.acmenra.control.core.ui.generated.resources.ic_check_circle
import studio.acmenra.control.core.ui.generated.resources.ic_close
import studio.acmenra.control.core.ui.generated.resources.ic_search
import studio.acmenra.control.core.ui.generated.resources.users_action_add_membership
import studio.acmenra.control.core.ui.generated.resources.users_action_apply_date
import studio.acmenra.control.core.ui.generated.resources.users_action_back
import studio.acmenra.control.core.ui.generated.resources.users_action_cancel
import studio.acmenra.control.core.ui.generated.resources.users_action_create_account
import studio.acmenra.control.core.ui.generated.resources.users_action_edit
import studio.acmenra.control.core.ui.generated.resources.users_action_edit_grant
import studio.acmenra.control.core.ui.generated.resources.users_action_freeze
import studio.acmenra.control.core.ui.generated.resources.users_action_issue_grant
import studio.acmenra.control.core.ui.generated.resources.users_action_load_more
import studio.acmenra.control.core.ui.generated.resources.users_action_pick_date
import studio.acmenra.control.core.ui.generated.resources.users_action_remove
import studio.acmenra.control.core.ui.generated.resources.users_action_resend_credentials
import studio.acmenra.control.core.ui.generated.resources.users_action_resume
import studio.acmenra.control.core.ui.generated.resources.users_action_retry
import studio.acmenra.control.core.ui.generated.resources.users_action_revoke_grant
import studio.acmenra.control.core.ui.generated.resources.users_action_save
import studio.acmenra.control.core.ui.generated.resources.users_action_suspend
import studio.acmenra.control.core.ui.generated.resources.users_action_transfer_email
import studio.acmenra.control.core.ui.generated.resources.users_action_unfreeze
import studio.acmenra.control.core.ui.generated.resources.users_badge_billing_override
import studio.acmenra.control.core.ui.generated.resources.users_badge_more_count
import studio.acmenra.control.core.ui.generated.resources.users_badge_permanent
import studio.acmenra.control.core.ui.generated.resources.users_badge_until
import studio.acmenra.control.core.ui.generated.resources.users_banner_employee_limit_reached
import studio.acmenra.control.core.ui.generated.resources.users_companies_degraded_hint
import studio.acmenra.control.core.ui.generated.resources.users_companies_empty
import studio.acmenra.control.core.ui.generated.resources.users_companies_error
import studio.acmenra.control.core.ui.generated.resources.users_companies_loading
import studio.acmenra.control.core.ui.generated.resources.users_companies_search_empty
import studio.acmenra.control.core.ui.generated.resources.users_companies_search_placeholder
import studio.acmenra.control.core.ui.generated.resources.users_confirm_remove_title
import studio.acmenra.control.core.ui.generated.resources.users_confirm_revoke_grant_title
import studio.acmenra.control.core.ui.generated.resources.users_confirm_transfer_title
import studio.acmenra.control.core.ui.generated.resources.users_date_picker_title
import studio.acmenra.control.core.ui.generated.resources.users_empty_company
import studio.acmenra.control.core.ui.generated.resources.users_empty_filtered
import studio.acmenra.control.core.ui.generated.resources.users_empty_global
import studio.acmenra.control.core.ui.generated.resources.users_empty_grants
import studio.acmenra.control.core.ui.generated.resources.users_empty_history
import studio.acmenra.control.core.ui.generated.resources.users_error_load
import studio.acmenra.control.core.ui.generated.resources.users_field_admin_note
import studio.acmenra.control.core.ui.generated.resources.users_field_billing_override
import studio.acmenra.control.core.ui.generated.resources.users_field_company
import studio.acmenra.control.core.ui.generated.resources.users_field_email
import studio.acmenra.control.core.ui.generated.resources.users_field_expires_hint
import studio.acmenra.control.core.ui.generated.resources.users_field_freeze_cause
import studio.acmenra.control.core.ui.generated.resources.users_field_freeze_contact
import studio.acmenra.control.core.ui.generated.resources.users_field_freeze_reason
import studio.acmenra.control.core.ui.generated.resources.users_field_freeze_until
import studio.acmenra.control.core.ui.generated.resources.users_field_grant_expires_iso
import studio.acmenra.control.core.ui.generated.resources.users_field_grant_permanent
import studio.acmenra.control.core.ui.generated.resources.users_field_initial_membership
import studio.acmenra.control.core.ui.generated.resources.users_field_target_email
import studio.acmenra.control.core.ui.generated.resources.users_field_ticket_ref
import studio.acmenra.control.core.ui.generated.resources.users_filter_account_active
import studio.acmenra.control.core.ui.generated.resources.users_filter_account_all
import studio.acmenra.control.core.ui.generated.resources.users_filter_account_frozen
import studio.acmenra.control.core.ui.generated.resources.users_filter_first_login_title
import studio.acmenra.control.core.ui.generated.resources.users_filter_login_all
import studio.acmenra.control.core.ui.generated.resources.users_filter_login_logged_in
import studio.acmenra.control.core.ui.generated.resources.users_filter_login_pending
import studio.acmenra.control.core.ui.generated.resources.users_filter_scope_all
import studio.acmenra.control.core.ui.generated.resources.users_filter_scope_global_admin
import studio.acmenra.control.core.ui.generated.resources.users_filter_scope_has_grant
import studio.acmenra.control.core.ui.generated.resources.users_filter_scope_no_companies
import studio.acmenra.control.core.ui.generated.resources.users_filter_scope_short
import studio.acmenra.control.core.ui.generated.resources.users_filter_status_short
import studio.acmenra.control.core.ui.generated.resources.users_global_title
import studio.acmenra.control.core.ui.generated.resources.users_hint_billing_override_requires_companies_freeze
import studio.acmenra.control.core.ui.generated.resources.users_hint_limit_blocks_action
import studio.acmenra.control.core.ui.generated.resources.users_label_global_permissions
import studio.acmenra.control.core.ui.generated.resources.users_label_last_login
import studio.acmenra.control.core.ui.generated.resources.users_label_never_logged_in
import studio.acmenra.control.core.ui.generated.resources.users_label_no_companies
import studio.acmenra.control.core.ui.generated.resources.users_label_no_global_permissions
import studio.acmenra.control.core.ui.generated.resources.users_label_permissions
import studio.acmenra.control.core.ui.generated.resources.users_label_support_permissions
import studio.acmenra.control.core.ui.generated.resources.users_label_timezone
import studio.acmenra.control.core.ui.generated.resources.users_occupancy_counter
import studio.acmenra.control.core.ui.generated.resources.users_occupancy_label
import studio.acmenra.control.core.ui.generated.resources.users_search_global_placeholder
import studio.acmenra.control.core.ui.generated.resources.users_select_member_hint
import studio.acmenra.control.core.ui.generated.resources.users_sort_created
import studio.acmenra.control.core.ui.generated.resources.users_sort_email
import studio.acmenra.control.core.ui.generated.resources.users_sort_last_login
import studio.acmenra.control.core.ui.generated.resources.users_sort_short
import studio.acmenra.control.core.ui.generated.resources.users_tab_companies_short
import studio.acmenra.control.core.ui.generated.resources.users_tab_grants_short
import studio.acmenra.control.core.ui.generated.resources.users_tab_history
import studio.acmenra.control.core.ui.generated.resources.users_tab_support_grants
import studio.acmenra.control.core.ui.generated.resources.users_table_col_account
import studio.acmenra.control.core.ui.generated.resources.users_table_col_companies
import studio.acmenra.control.core.ui.generated.resources.users_table_col_global_perms
import studio.acmenra.control.core.ui.generated.resources.users_table_col_last_login
import studio.acmenra.control.core.ui.generated.resources.users_table_col_status
import studio.acmenra.control.core.ui.notice.ConsumeNotices
import studio.acmenra.control.core.ui.theme.AmberBreakpoints
import studio.acmenra.control.core.ui.theme.AmberCorners
import studio.acmenra.control.core.ui.theme.AmberDimens
import studio.acmenra.control.feature.users.domain.model.AccountFreezeCatalog
import studio.acmenra.control.feature.users.domain.model.CompanyPickerItem
import studio.acmenra.control.feature.users.domain.model.FirstLoginFilter
import studio.acmenra.control.feature.users.domain.model.GlobalAccountStatusFilter
import studio.acmenra.control.feature.users.domain.model.GlobalMembershipItem
import studio.acmenra.control.feature.users.domain.model.GlobalScopeFilter
import studio.acmenra.control.feature.users.domain.model.GlobalSupportGrantItem
import studio.acmenra.control.feature.users.domain.model.GlobalUserSummary
import studio.acmenra.control.feature.users.domain.model.GlobalUsersSort
import studio.acmenra.control.feature.users.domain.model.MembershipDateCodec
import studio.acmenra.control.feature.users.domain.model.MembershipManualState
import studio.acmenra.control.feature.users.domain.model.TenantRolePreset
import studio.acmenra.control.feature.users.domain.model.UserAccount
import studio.acmenra.control.feature.users.presentation.company.MembershipFormField
import studio.acmenra.control.feature.users.presentation.components.AccountStatusBadges
import studio.acmenra.control.feature.users.presentation.components.AdaptiveMembershipDialogContainer
import studio.acmenra.control.feature.users.presentation.components.DetailSegmentedPillBar
import studio.acmenra.control.feature.users.presentation.components.EventsStyleFilterDropdown
import studio.acmenra.control.feature.users.presentation.components.GlobalPermissionCheckboxGroup
import studio.acmenra.control.feature.users.presentation.components.MembershipFormFields
import studio.acmenra.control.feature.users.presentation.components.MembershipStateBadge
import studio.acmenra.control.feature.users.presentation.components.PermissionTagChip
import studio.acmenra.control.feature.users.presentation.components.StatusPillBadge
import studio.acmenra.control.feature.users.presentation.components.TenantPermissionMatrixEditor
import studio.acmenra.control.feature.users.presentation.components.UserHistoryEventCard
import studio.acmenra.control.feature.users.presentation.components.UsersSearchFilterField
import studio.acmenra.control.feature.users.presentation.components.UsersTableHeaderShell
import studio.acmenra.control.feature.users.presentation.components.UsersTableRowShell
import studio.acmenra.control.feature.users.presentation.components.formatShortInstantDate
import studio.acmenra.control.feature.users.presentation.components.labelRes

@Composable
fun GlobalUsersRouteContent(
    initialUserId: String? = null,
    onSelectedUserChanged: (String?) -> Unit = {},
    modifier: Modifier = Modifier,
) {
    val viewModel: GlobalUsersViewModel =
        koinViewModel(
            parameters = { parametersOf(initialUserId) },
        )

    LaunchedEffect(initialUserId) {
        viewModel.onDeepLinkUserId(initialUserId)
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
        val showCreateAction = state.canManageGlobalUsers && !(isCompact && state.selectedUserId != null)

        PlatformBackHandler(enabled = isCompact && state.selectedUserId != null) {
            viewModel.onSelectUser(null)
        }

        ProvideTopBar(
            title = stringResource(Res.string.users_global_title),
            actions = {
                if (showCreateAction) {
                    IconButton(onClick = viewModel::onOpenCreateAccountForm) {
                        Icon(
                            painter = painterResource(Res.drawable.ic_add),
                            contentDescription = stringResource(Res.string.users_action_create_account),
                            modifier = Modifier.size(AmberDimens.ListIcon),
                        )
                    }
                }
            },
        )

        GlobalUsersScreen(
            state = state,
            onRetryInitialLoad = viewModel::onRetryInitialLoad,
            onSearchQueryChanged = viewModel::onSearchQueryChanged,
            onAccountStatusFilterChanged = viewModel::onAccountStatusFilterChanged,
            onFirstLoginFilterChanged = viewModel::onFirstLoginFilterChanged,
            onScopeFilterChanged = viewModel::onScopeFilterChanged,
            onSortChanged = viewModel::onSortChanged,
            onLoadNextPage = viewModel::onLoadNextPage,
            onRetryNextPage = viewModel::onRetryNextPage,
            onSelectUser = viewModel::onSelectUser,
            onDetailTabSelected = viewModel::onDetailTabSelected,
            onOpenEditAccount = viewModel::onOpenEditAccountDialog,
            onResendCredentials = viewModel::onResendCredentials,
            onOpenFreezeDialog = viewModel::onOpenFreezeDialog,
            onUnfreezeAccount = viewModel::onUnfreezeAccount,
            onOpenAddMembership = viewModel::onOpenAddMembershipForm,
            onOpenEditMembership = viewModel::onOpenEditMembershipForm,
            onOpenTransferMembership = viewModel::onOpenTransferMembershipDialog,
            onSuspendMembership = viewModel::onSuspendMembership,
            onResumeMembership = viewModel::onResumeMembership,
            onRequestRemoveMembership = viewModel::onRequestRemoveMembership,
            onOpenCreateSupportGrant = viewModel::onOpenCreateSupportGrantForm,
            onOpenEditSupportGrant = viewModel::onOpenEditSupportGrantForm,
            onRequestRevokeSupportGrant = viewModel::onRequestRevokeSupportGrant,
            onRetryLoadCompanies = viewModel::onRetryLoadCompanies,
            onUpdateCreateAccountForm = viewModel::onUpdateCreateAccountForm,
            onCreateAccountFieldBlur = viewModel::onCreateAccountFieldBlur,
            onCreateAccountToggleMemberPermission = viewModel::onCreateAccountToggleMemberPermission,
            onCreateAccountApplyPreset = viewModel::onCreateAccountApplyPreset,
            onDismissCreateAccountForm = viewModel::onDismissCreateAccountForm,
            onSubmitCreateAccount = viewModel::onSubmitCreateAccount,
            onUpdateEditAccountDialog = viewModel::onUpdateEditAccountDialog,
            onDismissEditAccountDialog = viewModel::onDismissEditAccountDialog,
            onSubmitEditAccount = viewModel::onSubmitEditAccount,
            onUpdateFreezeDialog = viewModel::onUpdateFreezeDialog,
            onDismissFreezeDialog = viewModel::onDismissFreezeDialog,
            onSubmitFreeze = viewModel::onSubmitFreeze,
            onUpdateMembershipForm = viewModel::onUpdateMembershipForm,
            onMembershipFormFieldBlur = viewModel::onMembershipFormFieldBlur,
            onMembershipFormTogglePermission = viewModel::onMembershipFormTogglePermission,
            onMembershipFormApplyPreset = viewModel::onMembershipFormApplyPreset,
            onDismissMembershipForm = viewModel::onDismissMembershipForm,
            onSubmitMembershipForm = viewModel::onSubmitMembershipForm,
            onTransferEmailChanged = viewModel::onTransferEmailChanged,
            onDismissTransferDialog = viewModel::onDismissTransferDialog,
            onSubmitTransfer = viewModel::onSubmitTransfer,
            onUpdateSupportGrantForm = viewModel::onUpdateSupportGrantForm,
            onToggleSupportPermission = viewModel::onToggleSupportPermission,
            onToggleAllowBillingOverride = viewModel::onToggleAllowBillingOverride,
            onDismissSupportGrantForm = viewModel::onDismissSupportGrantForm,
            onSubmitSupportGrantForm = viewModel::onSubmitSupportGrantForm,
            onDismissConfirmDialog = viewModel::onDismissConfirmDialog,
            onConfirmAction = viewModel::onConfirmAction,
            modifier = Modifier.fillMaxSize(),
        )
    }
}

@Composable
internal fun GlobalUsersScreen(
    state: GlobalUsersState,
    onRetryInitialLoad: () -> Unit,
    onSearchQueryChanged: (String) -> Unit,
    onAccountStatusFilterChanged: (GlobalAccountStatusFilter) -> Unit,
    onFirstLoginFilterChanged: (FirstLoginFilter) -> Unit,
    onScopeFilterChanged: (GlobalScopeFilter) -> Unit,
    onSortChanged: (GlobalUsersSort) -> Unit,
    onLoadNextPage: () -> Unit,
    onRetryNextPage: () -> Unit,
    onSelectUser: (String?) -> Unit,
    onDetailTabSelected: (GlobalDetailTab) -> Unit,
    onOpenEditAccount: () -> Unit,
    onResendCredentials: (String) -> Unit,
    onOpenFreezeDialog: () -> Unit,
    onUnfreezeAccount: (String) -> Unit,
    onOpenAddMembership: () -> Unit,
    onOpenEditMembership: (GlobalMembershipItem) -> Unit,
    onOpenTransferMembership: (GlobalMembershipItem) -> Unit,
    onSuspendMembership: (GlobalMembershipItem) -> Unit,
    onResumeMembership: (GlobalMembershipItem) -> Unit,
    onRequestRemoveMembership: (GlobalMembershipItem) -> Unit,
    onOpenCreateSupportGrant: () -> Unit,
    onOpenEditSupportGrant: (GlobalSupportGrantItem) -> Unit,
    onRequestRevokeSupportGrant: (GlobalSupportGrantItem) -> Unit,
    onRetryLoadCompanies: () -> Unit,
    onUpdateCreateAccountForm: ((CreateGlobalAccountFormState) -> CreateGlobalAccountFormState) -> Unit,
    onCreateAccountFieldBlur: (MembershipFormField) -> Unit,
    onCreateAccountToggleMemberPermission: (TenantPermission, Boolean) -> Unit,
    onCreateAccountApplyPreset: (TenantRolePreset) -> Unit,
    onDismissCreateAccountForm: () -> Unit,
    onSubmitCreateAccount: () -> Unit,
    onUpdateEditAccountDialog: ((EditGlobalAccountDialogState) -> EditGlobalAccountDialogState) -> Unit,
    onDismissEditAccountDialog: () -> Unit,
    onSubmitEditAccount: () -> Unit,
    onUpdateFreezeDialog: ((FreezeAccountDialogState) -> FreezeAccountDialogState) -> Unit,
    onDismissFreezeDialog: () -> Unit,
    onSubmitFreeze: () -> Unit,
    onUpdateMembershipForm: ((GlobalMembershipFormState) -> GlobalMembershipFormState) -> Unit,
    onMembershipFormFieldBlur: (MembershipFormField) -> Unit,
    onMembershipFormTogglePermission: (TenantPermission, Boolean) -> Unit,
    onMembershipFormApplyPreset: (TenantRolePreset) -> Unit,
    onDismissMembershipForm: () -> Unit,
    onSubmitMembershipForm: () -> Unit,
    onTransferEmailChanged: (String) -> Unit,
    onDismissTransferDialog: () -> Unit,
    onSubmitTransfer: () -> Unit,
    onUpdateSupportGrantForm: ((SupportGrantFormState) -> SupportGrantFormState) -> Unit,
    onToggleSupportPermission: (SupportPermission, Boolean) -> Unit,
    onToggleAllowBillingOverride: (Boolean) -> Unit,
    onDismissSupportGrantForm: () -> Unit,
    onSubmitSupportGrantForm: () -> Unit,
    onDismissConfirmDialog: () -> Unit,
    onConfirmAction: () -> Unit,
    modifier: Modifier = Modifier,
) {
    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val isCompact = maxWidth < AmberDimens.TabletBreakpoint
        if (isCompact && state.selectedUserId != null) {
            GlobalUserDetailPane(
                state = state,
                showBack = true,
                onBack = { onSelectUser(null) },
                onRetryDetail = { onSelectUser(state.selectedUserId) },
                onDetailTabSelected = onDetailTabSelected,
                onOpenEditAccount = onOpenEditAccount,
                onResendCredentials = onResendCredentials,
                onOpenFreezeDialog = onOpenFreezeDialog,
                onUnfreezeAccount = onUnfreezeAccount,
                onOpenAddMembership = onOpenAddMembership,
                onOpenEditMembership = onOpenEditMembership,
                onOpenTransferMembership = onOpenTransferMembership,
                onSuspendMembership = onSuspendMembership,
                onResumeMembership = onResumeMembership,
                onRequestRemoveMembership = onRequestRemoveMembership,
                onOpenCreateSupportGrant = onOpenCreateSupportGrant,
                onOpenEditSupportGrant = onOpenEditSupportGrant,
                onRequestRevokeSupportGrant = onRequestRevokeSupportGrant,
                modifier = Modifier.fillMaxSize().padding(AmberDimens.ScreenMargin),
            )
        } else {
            Column(
                modifier = Modifier.fillMaxSize().padding(AmberDimens.ScreenMargin),
                verticalArrangement = Arrangement.spacedBy(AmberDimens.GapMedium),
            ) {
                GlobalUsersFilterBar(
                    state = state,
                    isCompact = isCompact,
                    onSearchQueryChanged = onSearchQueryChanged,
                    onAccountStatusFilterChanged = onAccountStatusFilterChanged,
                    onFirstLoginFilterChanged = onFirstLoginFilterChanged,
                    onScopeFilterChanged = onScopeFilterChanged,
                    onSortChanged = onSortChanged,
                )

                when {
                    state.isInitialLoading -> {
                        Box(modifier = Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                            CircularProgressIndicator()
                        }
                    }

                    state.initialLoadError && state.items.isEmpty() -> {
                        Box(modifier = Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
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
                                    onClick = onRetryInitialLoad,
                                )
                            }
                        }
                    }

                    !isCompact -> {
                        Row(
                            modifier = Modifier.weight(1f).fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(AmberDimens.GapMedium),
                        ) {
                            GlobalUsersTablePane(
                                state = state,
                                onLoadNextPage = onLoadNextPage,
                                onRetryNextPage = onRetryNextPage,
                                onSelectUser = { onSelectUser(it) },
                                modifier = Modifier.weight(1f).fillMaxHeight(),
                            )
                            Surface(
                                modifier = Modifier.width(AmberDimens.UsersDetailPaneWidth).fillMaxHeight(),
                                shape = RoundedCornerShape(AmberCorners.ExtraLarge),
                                color = MaterialTheme.colorScheme.surfaceContainerLow,
                            ) {
                                if (state.selectedUserId != null) {
                                    GlobalUserDetailPane(
                                        state = state,
                                        showBack = false,
                                        onBack = {},
                                        onRetryDetail = { onSelectUser(state.selectedUserId) },
                                        onDetailTabSelected = onDetailTabSelected,
                                        onOpenEditAccount = onOpenEditAccount,
                                        onResendCredentials = onResendCredentials,
                                        onOpenFreezeDialog = onOpenFreezeDialog,
                                        onUnfreezeAccount = onUnfreezeAccount,
                                        onOpenAddMembership = onOpenAddMembership,
                                        onOpenEditMembership = onOpenEditMembership,
                                        onOpenTransferMembership = onOpenTransferMembership,
                                        onSuspendMembership = onSuspendMembership,
                                        onResumeMembership = onResumeMembership,
                                        onRequestRemoveMembership = onRequestRemoveMembership,
                                        onOpenCreateSupportGrant = onOpenCreateSupportGrant,
                                        onOpenEditSupportGrant = onOpenEditSupportGrant,
                                        onRequestRevokeSupportGrant = onRequestRevokeSupportGrant,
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
                    }

                    else -> {
                        GlobalUsersCompactListPane(
                            state = state,
                            onLoadNextPage = onLoadNextPage,
                            onRetryNextPage = onRetryNextPage,
                            onSelectUser = { onSelectUser(it) },
                            modifier = Modifier.weight(1f).fillMaxWidth(),
                        )
                    }
                }
            }
        }
    }

    state.createAccountForm?.let { form ->
        CreateGlobalAccountDialog(
            form = form,
            companies = state.companies,
            companiesLoadState = state.companiesLoadState,
            actorGlobalPermissions = state.actorGlobalPermissions,
            onRetryCompanies = onRetryLoadCompanies,
            onUpdateForm = onUpdateCreateAccountForm,
            onFieldBlur = onCreateAccountFieldBlur,
            onToggleMemberPermission = onCreateAccountToggleMemberPermission,
            onApplyPreset = onCreateAccountApplyPreset,
            onDismiss = onDismissCreateAccountForm,
            onSubmit = onSubmitCreateAccount,
        )
    }

    state.editAccountDialog?.let { dialog ->
        EditGlobalAccountDialog(
            dialog = dialog,
            onUpdateDialog = onUpdateEditAccountDialog,
            onDismiss = onDismissEditAccountDialog,
            onSubmit = onSubmitEditAccount,
        )
    }

    state.freezeDialog?.let { dialog ->
        FreezeAccountDialog(
            dialog = dialog,
            onUpdateDialog = onUpdateFreezeDialog,
            onDismiss = onDismissFreezeDialog,
            onSubmit = onSubmitFreeze,
        )
    }

    state.membershipForm?.let { form ->
        GlobalMembershipFormDialog(
            form = form,
            accountEmail = state.selectedAccount?.email,
            companies = state.companies,
            companiesLoadState = state.companiesLoadState,
            onRetryCompanies = onRetryLoadCompanies,
            onUpdateForm = onUpdateMembershipForm,
            onFieldBlur = onMembershipFormFieldBlur,
            onTogglePermission = onMembershipFormTogglePermission,
            onApplyPreset = onMembershipFormApplyPreset,
            onDismiss = onDismissMembershipForm,
            onSubmit = onSubmitMembershipForm,
        )
    }

    state.transferDialog?.let { dialog ->
        GlobalTransferDialog(
            dialog = dialog,
            onEmailChanged = onTransferEmailChanged,
            onDismiss = onDismissTransferDialog,
            onSubmit = onSubmitTransfer,
        )
    }

    state.supportGrantForm?.let { form ->
        SupportGrantFormDialog(
            form = form,
            companies = state.companies,
            companiesLoadState = state.companiesLoadState,
            canAllowBillingOverride = state.canAllowBillingOverride,
            onRetryCompanies = onRetryLoadCompanies,
            onUpdateForm = onUpdateSupportGrantForm,
            onToggleSupportPermission = onToggleSupportPermission,
            onToggleAllowBillingOverride = onToggleAllowBillingOverride,
            onDismiss = onDismissSupportGrantForm,
            onSubmit = onSubmitSupportGrantForm,
        )
    }

    state.confirmDialog?.let { confirm ->
        GlobalConfirmActionDialog(
            confirm = confirm,
            isSubmitting = state.isMutating,
            onDismiss = onDismissConfirmDialog,
            onConfirm = onConfirmAction,
        )
    }
}

@Composable
private fun GlobalUsersFilterBar(
    state: GlobalUsersState,
    isCompact: Boolean,
    onSearchQueryChanged: (String) -> Unit,
    onAccountStatusFilterChanged: (GlobalAccountStatusFilter) -> Unit,
    onFirstLoginFilterChanged: (FirstLoginFilter) -> Unit,
    onScopeFilterChanged: (GlobalScopeFilter) -> Unit,
    onSortChanged: (GlobalUsersSort) -> Unit,
) {
    val searchPlaceholder = stringResource(Res.string.users_search_global_placeholder)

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
                    UsersSearchFilterField(
                        value = state.searchQuery,
                        onValueChange = onSearchQueryChanged,
                        placeholder = searchPlaceholder,
                        modifier = Modifier.weight(1f),
                    )
                    AccountStatusFilterDropdown(
                        selected = state.accountStatusFilter,
                        onSelected = onAccountStatusFilterChanged,
                        modifier = Modifier.width(AmberDimens.UsersFilterAccountStatusWidth),
                    )
                    GlobalFirstLoginFilterDropdown(
                        selected = state.firstLoginFilter,
                        onSelected = onFirstLoginFilterChanged,
                        modifier = Modifier.width(AmberDimens.UsersFilterFirstLoginWidth),
                    )
                    ScopeFilterDropdown(
                        selected = state.scopeFilter,
                        onSelected = onScopeFilterChanged,
                        modifier = Modifier.width(AmberDimens.UsersFilterScopeWidth),
                    )
                    SortFilterDropdown(
                        selected = state.sort,
                        onSelected = onSortChanged,
                        modifier = Modifier.width(AmberDimens.UsersFilterSortWidth),
                    )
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
                        UsersSearchFilterField(
                            value = state.searchQuery,
                            onValueChange = onSearchQueryChanged,
                            placeholder = searchPlaceholder,
                            modifier = Modifier.weight(1f),
                        )
                        SortFilterDropdown(
                            selected = state.sort,
                            onSelected = onSortChanged,
                            modifier = Modifier.width(AmberDimens.UsersFilterSortWidth),
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(AmberDimens.GapSmall),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        AccountStatusFilterDropdown(
                            selected = state.accountStatusFilter,
                            onSelected = onAccountStatusFilterChanged,
                            modifier = Modifier.weight(1f),
                        )
                        GlobalFirstLoginFilterDropdown(
                            selected = state.firstLoginFilter,
                            onSelected = onFirstLoginFilterChanged,
                            modifier = Modifier.weight(1f),
                        )
                        ScopeFilterDropdown(
                            selected = state.scopeFilter,
                            onSelected = onScopeFilterChanged,
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
            }

            else -> {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(AmberDimens.GapSmall),
                ) {
                    UsersSearchFilterField(
                        value = state.searchQuery,
                        onValueChange = onSearchQueryChanged,
                        placeholder = searchPlaceholder,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(AmberDimens.GapSmall),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        AccountStatusFilterDropdown(
                            selected = state.accountStatusFilter,
                            onSelected = onAccountStatusFilterChanged,
                            modifier = Modifier.weight(1f),
                        )
                        GlobalFirstLoginFilterDropdown(
                            selected = state.firstLoginFilter,
                            onSelected = onFirstLoginFilterChanged,
                            modifier = Modifier.weight(1f),
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(AmberDimens.GapSmall),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        ScopeFilterDropdown(
                            selected = state.scopeFilter,
                            onSelected = onScopeFilterChanged,
                            modifier = Modifier.weight(1f),
                        )
                        SortFilterDropdown(
                            selected = state.sort,
                            onSelected = onSortChanged,
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun AccountStatusFilterDropdown(
    selected: GlobalAccountStatusFilter,
    onSelected: (GlobalAccountStatusFilter) -> Unit,
    modifier: Modifier = Modifier,
) {
    val selectedText =
        when (selected) {
            GlobalAccountStatusFilter.ALL -> stringResource(Res.string.users_filter_account_all)
            GlobalAccountStatusFilter.ACTIVE -> stringResource(Res.string.users_filter_account_active)
            GlobalAccountStatusFilter.FROZEN -> stringResource(Res.string.users_filter_account_frozen)
        }
    EventsStyleFilterDropdown(
        label = stringResource(Res.string.users_filter_status_short),
        valueText = selectedText,
        isActive = selected != GlobalAccountStatusFilter.ALL,
        options = GlobalAccountStatusFilter.entries,
        selected = selected,
        optionLabel = { entry ->
            when (entry) {
                GlobalAccountStatusFilter.ALL -> stringResource(Res.string.users_filter_account_all)
                GlobalAccountStatusFilter.ACTIVE -> stringResource(Res.string.users_filter_account_active)
                GlobalAccountStatusFilter.FROZEN -> stringResource(Res.string.users_filter_account_frozen)
            }
        },
        onSelect = onSelected,
        modifier = modifier,
    )
}

@Composable
private fun GlobalFirstLoginFilterDropdown(
    selected: FirstLoginFilter,
    onSelected: (FirstLoginFilter) -> Unit,
    modifier: Modifier = Modifier,
) {
    val selectedText =
        when (selected) {
            FirstLoginFilter.ALL -> stringResource(Res.string.users_filter_login_all)
            FirstLoginFilter.PENDING -> stringResource(Res.string.users_filter_login_pending)
            FirstLoginFilter.LOGGED_IN -> stringResource(Res.string.users_filter_login_logged_in)
        }
    EventsStyleFilterDropdown(
        label = stringResource(Res.string.users_filter_first_login_title),
        valueText = selectedText,
        isActive = selected != FirstLoginFilter.ALL,
        options = FirstLoginFilter.entries,
        selected = selected,
        optionLabel = { entry ->
            when (entry) {
                FirstLoginFilter.ALL -> stringResource(Res.string.users_filter_login_all)
                FirstLoginFilter.PENDING -> stringResource(Res.string.users_filter_login_pending)
                FirstLoginFilter.LOGGED_IN -> stringResource(Res.string.users_filter_login_logged_in)
            }
        },
        onSelect = onSelected,
        modifier = modifier,
    )
}

@Composable
private fun ScopeFilterDropdown(
    selected: GlobalScopeFilter,
    onSelected: (GlobalScopeFilter) -> Unit,
    modifier: Modifier = Modifier,
) {
    val selectedText =
        when (selected) {
            GlobalScopeFilter.ALL -> stringResource(Res.string.users_filter_scope_all)
            GlobalScopeFilter.GLOBAL_ADMIN -> stringResource(Res.string.users_filter_scope_global_admin)
            GlobalScopeFilter.NO_COMPANIES -> stringResource(Res.string.users_filter_scope_no_companies)
            GlobalScopeFilter.HAS_SUPPORT_GRANT -> stringResource(Res.string.users_filter_scope_has_grant)
        }
    EventsStyleFilterDropdown(
        label = stringResource(Res.string.users_filter_scope_short),
        valueText = selectedText,
        isActive = selected != GlobalScopeFilter.ALL,
        options = GlobalScopeFilter.entries,
        selected = selected,
        optionLabel = { entry ->
            when (entry) {
                GlobalScopeFilter.ALL -> stringResource(Res.string.users_filter_scope_all)
                GlobalScopeFilter.GLOBAL_ADMIN -> stringResource(Res.string.users_filter_scope_global_admin)
                GlobalScopeFilter.NO_COMPANIES -> stringResource(Res.string.users_filter_scope_no_companies)
                GlobalScopeFilter.HAS_SUPPORT_GRANT -> stringResource(Res.string.users_filter_scope_has_grant)
            }
        },
        onSelect = onSelected,
        modifier = modifier,
    )
}

@Composable
private fun SortFilterDropdown(
    selected: GlobalUsersSort,
    onSelected: (GlobalUsersSort) -> Unit,
    modifier: Modifier = Modifier,
) {
    val selectedText =
        when (selected) {
            GlobalUsersSort.EMAIL_ASC -> stringResource(Res.string.users_sort_email)
            GlobalUsersSort.CREATED_DESC -> stringResource(Res.string.users_sort_created)
            GlobalUsersSort.LAST_LOGIN_DESC -> stringResource(Res.string.users_sort_last_login)
        }
    EventsStyleFilterDropdown(
        label = stringResource(Res.string.users_sort_short),
        valueText = selectedText,
        isActive = selected != GlobalUsersSort.EMAIL_ASC,
        options = GlobalUsersSort.entries,
        selected = selected,
        optionLabel = { entry ->
            when (entry) {
                GlobalUsersSort.EMAIL_ASC -> stringResource(Res.string.users_sort_email)
                GlobalUsersSort.CREATED_DESC -> stringResource(Res.string.users_sort_created)
                GlobalUsersSort.LAST_LOGIN_DESC -> stringResource(Res.string.users_sort_last_login)
            }
        },
        onSelect = onSelected,
        modifier = modifier,
    )
}

@Composable
private fun GlobalUsersTablePane(
    state: GlobalUsersState,
    onLoadNextPage: () -> Unit,
    onRetryNextPage: () -> Unit,
    onSelectUser: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(AmberDimens.GapSmall),
    ) {
        UsersTableHeaderShell {
            Text(
                text = stringResource(Res.string.users_table_col_account),
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.weight(1.3f),
            )
            Text(
                text = stringResource(Res.string.users_table_col_status),
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.weight(0.9f),
            )
            Text(
                text = stringResource(Res.string.users_table_col_global_perms),
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.weight(1.25f),
            )
            Text(
                text = stringResource(Res.string.users_table_col_companies),
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.weight(1.1f),
            )
            Text(
                text = stringResource(Res.string.users_table_col_last_login),
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.weight(0.7f),
            )
        }

        if (state.items.isEmpty()) {
            GlobalEmptyListPlaceholder(state = state)
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.spacedBy(AmberDimens.GapSmall),
            ) {
                items(items = state.items, key = { it.userId }) { user ->
                    GlobalUserTableRow(
                        user = user,
                        selected = user.userId == state.selectedUserId,
                        onClick = { onSelectUser(user.userId) },
                    )
                }
                item(key = "pagination_footer") {
                    GlobalPaginationFooter(
                        isLoadingNextPage = state.isLoadingNextPage,
                        paginationError = state.paginationError,
                        hasMore = state.hasMore,
                        onLoadNextPage = onLoadNextPage,
                        onRetryNextPage = onRetryNextPage,
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun GlobalUserTableRow(
    user: GlobalUserSummary,
    selected: Boolean,
    onClick: () -> Unit,
) {
    UsersTableRowShell(
        isSelected = selected,
        onClick = onClick,
    ) {
        // Col 1: Email & admin note
        Column(
            modifier = Modifier.weight(1.3f),
            verticalArrangement = Arrangement.spacedBy(AmberDimens.UsersGapTiny),
        ) {
            Text(
                text = user.email,
                style = MaterialTheme.typography.titleSmall,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (!user.adminNote.isNullOrBlank()) {
                Text(
                    text = user.adminNote,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }

        // Col 2: Status dot pills
        Box(modifier = Modifier.weight(0.9f)) {
            AccountStatusBadges(
                isFrozen = user.isFrozen,
                isPendingFirstLogin = user.isPendingFirstLogin,
            )
        }

        // Col 3: Global permissions (outlined chips + optional SupportGrant indicator)
        Box(modifier = Modifier.weight(1.25f)) {
            val sortedGlobal = user.globalPermissions.sortedBy { it.ordinal }
            if (sortedGlobal.isEmpty() && !user.hasActiveSupportGrant) {
                Text(
                    text = stringResource(Res.string.users_label_no_global_permissions),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            } else {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(AmberDimens.UsersGapTiny),
                    verticalArrangement = Arrangement.spacedBy(AmberDimens.UsersGapTiny),
                ) {
                    val displayed = sortedGlobal.take(2)
                    val remaining = sortedGlobal.size - displayed.size
                    displayed.forEach { perm ->
                        PermissionTagChip(text = stringResource(perm.labelRes()))
                    }
                    if (remaining > 0) {
                        PermissionTagChip(text = stringResource(Res.string.users_badge_more_count, remaining))
                    }
                    if (user.hasActiveSupportGrant) {
                        StatusPillBadge(
                            text = stringResource(Res.string.users_tab_support_grants),
                            containerColor = MaterialTheme.colorScheme.tertiaryContainer,
                            contentColor = MaterialTheme.colorScheme.onTertiaryContainer,
                        )
                    }
                }
            }
        }

        // Col 4: Companies summary
        Box(modifier = Modifier.weight(1.1f)) {
            if (user.companyNamesSummary.isEmpty()) {
                Text(
                    text = stringResource(Res.string.users_label_no_companies),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            } else {
                val displayed = user.companyNamesSummary.take(2)
                val remaining = user.membershipCount - displayed.size
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(AmberDimens.UsersGapTiny),
                    verticalArrangement = Arrangement.spacedBy(AmberDimens.UsersGapTiny),
                ) {
                    displayed.forEach { companyName ->
                        PermissionTagChip(text = companyName)
                    }
                    if (remaining > 0) {
                        PermissionTagChip(text = stringResource(Res.string.users_badge_more_count, remaining))
                    }
                }
            }
        }

        // Col 5: Last login
        Text(
            text =
                user.lastLoginAt?.let(::formatShortInstantDate)
                    ?: stringResource(Res.string.users_label_never_logged_in),
            style = MaterialTheme.typography.bodyMedium,
            color =
                if (user.lastLoginAt != null) {
                    MaterialTheme.colorScheme.onSurface
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                },
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(0.7f),
        )
    }
}

@Composable
private fun GlobalUsersCompactListPane(
    state: GlobalUsersState,
    onLoadNextPage: () -> Unit,
    onRetryNextPage: () -> Unit,
    onSelectUser: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    if (state.items.isEmpty()) {
        GlobalEmptyListPlaceholder(state = state, modifier = modifier)
    } else {
        LazyColumn(
            modifier = modifier,
            verticalArrangement = Arrangement.spacedBy(AmberDimens.GapSmall),
        ) {
            items(items = state.items, key = { it.userId }) { user ->
                GlobalUserSummaryCard(
                    user = user,
                    selected = user.userId == state.selectedUserId,
                    onClick = { onSelectUser(user.userId) },
                )
            }
            item(key = "pagination_footer") {
                GlobalPaginationFooter(
                    isLoadingNextPage = state.isLoadingNextPage,
                    paginationError = state.paginationError,
                    hasMore = state.hasMore,
                    onLoadNextPage = onLoadNextPage,
                    onRetryNextPage = onRetryNextPage,
                )
            }
        }
    }
}

@Composable
private fun GlobalEmptyListPlaceholder(
    state: GlobalUsersState,
    modifier: Modifier = Modifier,
) {
    val hasActiveFilters =
        state.searchQuery.isNotBlank() ||
            state.accountStatusFilter != GlobalAccountStatusFilter.ALL ||
            state.firstLoginFilter != FirstLoginFilter.ALL ||
            state.scopeFilter != GlobalScopeFilter.ALL
    Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Text(
            text =
                if (hasActiveFilters) {
                    stringResource(Res.string.users_empty_filtered)
                } else {
                    stringResource(Res.string.users_empty_global)
                },
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
    }
}

@Composable
private fun GlobalPaginationFooter(
    isLoadingNextPage: Boolean,
    paginationError: Boolean,
    hasMore: Boolean,
    onLoadNextPage: () -> Unit,
    onRetryNextPage: () -> Unit,
) {
    when {
        isLoadingNextPage -> {
            Box(
                modifier = Modifier.fillMaxWidth().padding(AmberDimens.GapMedium),
                contentAlignment = Alignment.Center,
            ) {
                CircularProgressIndicator(modifier = Modifier.size(AmberDimens.ListIcon))
            }
        }

        paginationError -> {
            Box(
                modifier = Modifier.fillMaxWidth().padding(AmberDimens.GapSmall),
                contentAlignment = Alignment.Center,
            ) {
                AmberOutlinedButton(
                    text = stringResource(Res.string.users_action_retry),
                    onClick = onRetryNextPage,
                )
            }
        }

        hasMore -> {
            Box(
                modifier = Modifier.fillMaxWidth().padding(AmberDimens.GapSmall),
                contentAlignment = Alignment.Center,
            ) {
                AmberOutlinedButton(
                    text = stringResource(Res.string.users_action_load_more),
                    onClick = onLoadNextPage,
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun GlobalUserSummaryCard(
    user: GlobalUserSummary,
    selected: Boolean,
    onClick: () -> Unit,
) {
    val containerColor =
        if (selected) {
            MaterialTheme.colorScheme.secondaryContainer
        } else {
            MaterialTheme.colorScheme.surfaceContainerLow
        }
    Surface(
        modifier =
            Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(AmberCorners.Large))
                .clickable(onClick = onClick),
        color = containerColor,
        shape = RoundedCornerShape(AmberCorners.Large),
    ) {
        Column(
            modifier = Modifier.padding(AmberDimens.UsersCardPadding),
            verticalArrangement = Arrangement.spacedBy(AmberDimens.UsersGapTiny),
        ) {
            Text(
                text = user.email,
                style = MaterialTheme.typography.titleSmall,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (!user.adminNote.isNullOrBlank()) {
                Text(
                    text = user.adminNote,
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
                AccountStatusBadges(
                    isFrozen = user.isFrozen,
                    isPendingFirstLogin = user.isPendingFirstLogin,
                )
                user.globalPermissions.sortedBy { it.ordinal }.forEach { perm ->
                    PermissionTagChip(text = stringResource(perm.labelRes()))
                }
                if (user.hasActiveSupportGrant) {
                    StatusPillBadge(
                        text = stringResource(Res.string.users_tab_support_grants),
                        containerColor = MaterialTheme.colorScheme.tertiaryContainer,
                        contentColor = MaterialTheme.colorScheme.onTertiaryContainer,
                    )
                }
            }
            if (user.companyNamesSummary.isNotEmpty()) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(AmberDimens.UsersGapTiny),
                    verticalArrangement = Arrangement.spacedBy(AmberDimens.UsersGapTiny),
                ) {
                    val displayed = user.companyNamesSummary.take(2)
                    val remaining = user.membershipCount - displayed.size
                    displayed.forEach { name ->
                        PermissionTagChip(text = name)
                    }
                    if (remaining > 0) {
                        PermissionTagChip(text = stringResource(Res.string.users_badge_more_count, remaining))
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun GlobalUserDetailPane(
    state: GlobalUsersState,
    showBack: Boolean,
    onBack: () -> Unit,
    onRetryDetail: () -> Unit,
    onDetailTabSelected: (GlobalDetailTab) -> Unit,
    onOpenEditAccount: () -> Unit,
    onResendCredentials: (String) -> Unit,
    onOpenFreezeDialog: () -> Unit,
    onUnfreezeAccount: (String) -> Unit,
    onOpenAddMembership: () -> Unit,
    onOpenEditMembership: (GlobalMembershipItem) -> Unit,
    onOpenTransferMembership: (GlobalMembershipItem) -> Unit,
    onSuspendMembership: (GlobalMembershipItem) -> Unit,
    onResumeMembership: (GlobalMembershipItem) -> Unit,
    onRequestRemoveMembership: (GlobalMembershipItem) -> Unit,
    onOpenCreateSupportGrant: () -> Unit,
    onOpenEditSupportGrant: (GlobalSupportGrantItem) -> Unit,
    onRequestRevokeSupportGrant: (GlobalSupportGrantItem) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(AmberDimens.GapMedium),
    ) {
        when {
            state.isDetailLoading -> {
                if (showBack) {
                    IconButton(onClick = onBack) {
                        Icon(
                            painter = painterResource(Res.drawable.ic_arrow_back),
                            contentDescription = stringResource(Res.string.users_action_back),
                            modifier = Modifier.size(AmberDimens.ListIcon),
                        )
                    }
                }
                Box(modifier = Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator()
                }
            }

            state.detailError && state.selectedAccount == null -> {
                if (showBack) {
                    IconButton(onClick = onBack) {
                        Icon(
                            painter = painterResource(Res.drawable.ic_arrow_back),
                            contentDescription = stringResource(Res.string.users_action_back),
                            modifier = Modifier.size(AmberDimens.ListIcon),
                        )
                    }
                }
                Box(modifier = Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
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
                            onClick = onRetryDetail,
                        )
                    }
                }
            }

            state.selectedAccount != null -> {
                val account = state.selectedAccount
                val isSelf = account.userId == state.currentUserId

                Surface(
                    shape = RoundedCornerShape(AmberCorners.Large),
                    color =
                        if (showBack) {
                            MaterialTheme.colorScheme.surfaceContainerLow
                        } else {
                            MaterialTheme.colorScheme.surfaceContainer
                        },
                ) {
                    Box(modifier = Modifier.fillMaxWidth().padding(AmberDimens.UsersCardPadding)) {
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
                                text = account.email,
                                style = MaterialTheme.typography.titleLarge,
                                textAlign = TextAlign.Center,
                            )
                            if (!account.adminNote.isNullOrBlank()) {
                                Text(
                                    text = account.adminNote,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    textAlign = TextAlign.Center,
                                )
                            }
                            Text(
                                text =
                                    account.lastLoginAt?.let {
                                        stringResource(
                                            Res.string.users_label_last_login,
                                            formatShortInstantDate(it),
                                        )
                                    } ?: stringResource(Res.string.users_label_never_logged_in),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center,
                            )
                            Spacer(modifier = Modifier.height(AmberDimens.UsersGapTiny))
                            AccountStatusBadges(
                                isFrozen = account.isFrozen,
                                isPendingFirstLogin = account.isPendingFirstLogin,
                                horizontalAlignment = Alignment.CenterHorizontally,
                            )
                            if (account.globalPermissions.isNotEmpty()) {
                                FlowRow(
                                    horizontalArrangement =
                                        Arrangement.spacedBy(
                                            AmberDimens.UsersGapTiny,
                                            Alignment.CenterHorizontally,
                                        ),
                                    verticalArrangement = Arrangement.spacedBy(AmberDimens.UsersGapTiny),
                                ) {
                                    account.globalPermissions.sortedBy { it.ordinal }.forEach { perm ->
                                        PermissionTagChip(
                                            text = stringResource(perm.labelRes()),
                                            isLarge = true,
                                        )
                                    }
                                }
                            }
                            if (state.canManageGlobalUsers) {
                                Spacer(modifier = Modifier.height(AmberDimens.UsersGapTiny))
                                FlowRow(
                                    horizontalArrangement =
                                        Arrangement.spacedBy(
                                            AmberDimens.GapSmall,
                                            Alignment.CenterHorizontally,
                                        ),
                                    verticalArrangement = Arrangement.spacedBy(AmberDimens.GapSmall),
                                ) {
                                    AmberOutlinedButton(
                                        text = stringResource(Res.string.users_action_edit),
                                        onClick = onOpenEditAccount,
                                        enabled = !state.isMutating,
                                    )
                                    if (account.isPendingFirstLogin && !account.isFrozen) {
                                        AmberOutlinedButton(
                                            text = stringResource(Res.string.users_action_resend_credentials),
                                            onClick = { onResendCredentials(account.userId) },
                                            enabled = !state.isMutating,
                                        )
                                    }
                                    if (account.isFrozen) {
                                        AmberButton(
                                            text = stringResource(Res.string.users_action_unfreeze),
                                            onClick = { onUnfreezeAccount(account.userId) },
                                            enabled = !state.isMutating,
                                        )
                                    } else if (!isSelf) {
                                        AmberOutlinedButton(
                                            text = stringResource(Res.string.users_action_freeze),
                                            onClick = onOpenFreezeDialog,
                                            enabled = !state.isMutating,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                DetailSegmentedPillBar(
                    items =
                        listOf(
                            GlobalDetailTab.ACCOUNT_COMPANIES to Res.string.users_tab_companies_short,
                            GlobalDetailTab.SUPPORT_GRANTS to Res.string.users_tab_grants_short,
                            GlobalDetailTab.HISTORY to Res.string.users_tab_history,
                        ),
                    selected = state.detailTab,
                    onSelect = onDetailTabSelected,
                )

                Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                    when (state.detailTab) {
                        GlobalDetailTab.ACCOUNT_COMPANIES -> {
                            GlobalAccountCompaniesTab(
                                account = account,
                                canManage = state.canManageGlobalUsers,
                                isMutating = state.isMutating,
                                onAddMembership = onOpenAddMembership,
                                onEditMembership = onOpenEditMembership,
                                onTransferMembership = onOpenTransferMembership,
                                onSuspendMembership = onSuspendMembership,
                                onResumeMembership = onResumeMembership,
                                onRemoveMembership = onRequestRemoveMembership,
                            )
                        }

                        GlobalDetailTab.SUPPORT_GRANTS -> {
                            GlobalSupportGrantsTab(
                                grants = account.supportGrants,
                                canManage = state.canManageGlobalUsers,
                                isMutating = state.isMutating,
                                onCreateGrant = onOpenCreateSupportGrant,
                                onEditGrant = onOpenEditSupportGrant,
                                onRevokeGrant = onRequestRevokeSupportGrant,
                            )
                        }

                        GlobalDetailTab.HISTORY -> {
                            GlobalHistoryTab(state = state)
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun GlobalAccountCompaniesTab(
    account: UserAccount,
    canManage: Boolean,
    isMutating: Boolean,
    onAddMembership: () -> Unit,
    onEditMembership: (GlobalMembershipItem) -> Unit,
    onTransferMembership: (GlobalMembershipItem) -> Unit,
    onSuspendMembership: (GlobalMembershipItem) -> Unit,
    onResumeMembership: (GlobalMembershipItem) -> Unit,
    onRemoveMembership: (GlobalMembershipItem) -> Unit,
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(AmberDimens.GapSmall),
    ) {
        account.restriction?.let { restriction ->
            item(key = "restriction_info") {
                Surface(
                    shape = RoundedCornerShape(AmberCorners.Large),
                    color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.35f),
                    border = BorderStroke(AmberDimens.OutlinedBorderWidth, MaterialTheme.colorScheme.error),
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(AmberDimens.UsersCardPadding),
                        verticalArrangement = Arrangement.spacedBy(AmberDimens.UsersGapTiny),
                    ) {
                        Text(
                            text = stringResource(restriction.type.labelRes()),
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.error,
                        )
                        restriction.reason?.let {
                            Text(text = it, style = MaterialTheme.typography.bodyMedium)
                        }
                        restriction.untilAt?.let {
                            Text(
                                text = stringResource(Res.string.users_badge_until, formatShortInstantDate(it)),
                                style = MaterialTheme.typography.bodySmall,
                            )
                        }
                        restriction.supportContact?.let {
                            Text(text = it, style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }
            }
        }

        if (canManage) {
            item(key = "add_membership_btn") {
                AmberOutlinedButton(
                    text = stringResource(Res.string.users_action_add_membership),
                    onClick = onAddMembership,
                    enabled = !isMutating,
                )
            }
        }

        if (account.memberships.isEmpty()) {
            item(key = "no_memberships") {
                Text(
                    text = stringResource(Res.string.users_empty_company),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        } else {
            items(items = account.memberships, key = { it.companyId }) { membership ->
                Surface(
                    shape = RoundedCornerShape(AmberCorners.Large),
                    color = MaterialTheme.colorScheme.surfaceContainer,
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(AmberDimens.UsersCardPadding),
                        verticalArrangement = Arrangement.spacedBy(AmberDimens.GapSmall),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = membership.companyName,
                                style = MaterialTheme.typography.titleMedium,
                                modifier = Modifier.weight(1f),
                            )
                            MembershipStateBadge(state = membership.effectiveState)
                        }
                        Text(
                            text = membership.fullName,
                            style = MaterialTheme.typography.bodyMedium,
                        )
                        if (!membership.position.isNullOrBlank()) {
                            Text(
                                text = membership.position,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(AmberDimens.GapSmall),
                            verticalArrangement = Arrangement.spacedBy(AmberDimens.UsersGapTiny),
                        ) {
                            StatusPillBadge(
                                text =
                                    if (membership.expiresAt == null) {
                                        stringResource(Res.string.users_badge_permanent)
                                    } else {
                                        stringResource(
                                            Res.string.users_badge_until,
                                            MembershipDateCodec.formatDisplay(membership.expiresAt),
                                        )
                                    },
                                containerColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                                contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Text(
                                text = stringResource(Res.string.users_label_timezone, membership.businessTimezone),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            if (membership.activeEmployeesCount != null && membership.maxEmployees != null) {
                                StatusPillBadge(
                                    text =
                                        stringResource(
                                            Res.string.users_occupancy_label,
                                            membership.activeEmployeesCount,
                                            membership.maxEmployees,
                                        ),
                                    containerColor =
                                        if (membership.isAtOrOverEmployeeLimit) {
                                            MaterialTheme.colorScheme.errorContainer
                                        } else {
                                            MaterialTheme.colorScheme.surfaceContainerHighest
                                        },
                                    contentColor =
                                        if (membership.isAtOrOverEmployeeLimit) {
                                            MaterialTheme.colorScheme.onErrorContainer
                                        } else {
                                            MaterialTheme.colorScheme.onSurfaceVariant
                                        },
                                )
                            }
                        }
                        Text(
                            text = stringResource(Res.string.users_label_permissions),
                            style = MaterialTheme.typography.titleSmall,
                        )
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(AmberDimens.GapSmall),
                            verticalArrangement = Arrangement.spacedBy(AmberDimens.GapSmall),
                        ) {
                            membership.tenantPermissions.sortedBy { it.ordinal }.forEach { perm ->
                                PermissionTagChip(
                                    text = stringResource(perm.labelRes()),
                                    isLarge = true,
                                )
                            }
                        }
                        if (canManage) {
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(AmberDimens.GapSmall),
                                verticalArrangement = Arrangement.spacedBy(AmberDimens.GapSmall),
                            ) {
                                AmberOutlinedButton(
                                    text = stringResource(Res.string.users_action_edit),
                                    onClick = { onEditMembership(membership) },
                                    enabled = !isMutating,
                                )
                                AmberOutlinedButton(
                                    text = stringResource(Res.string.users_action_transfer_email),
                                    onClick = { onTransferMembership(membership) },
                                    enabled = !isMutating,
                                )
                                if (membership.manualState == MembershipManualState.SUSPENDED) {
                                    AmberOutlinedButton(
                                        text = stringResource(Res.string.users_action_resume),
                                        onClick = { onResumeMembership(membership) },
                                        enabled = !isMutating && !membership.isAtOrOverEmployeeLimit,
                                    )
                                } else if (membership.manualState == MembershipManualState.ACTIVE) {
                                    AmberOutlinedButton(
                                        text = stringResource(Res.string.users_action_suspend),
                                        onClick = { onSuspendMembership(membership) },
                                        enabled = !isMutating,
                                    )
                                }
                                AmberOutlinedButton(
                                    text = stringResource(Res.string.users_action_remove),
                                    onClick = { onRemoveMembership(membership) },
                                    enabled = !isMutating,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun GlobalSupportGrantsTab(
    grants: List<GlobalSupportGrantItem>,
    canManage: Boolean,
    isMutating: Boolean,
    onCreateGrant: () -> Unit,
    onEditGrant: (GlobalSupportGrantItem) -> Unit,
    onRevokeGrant: (GlobalSupportGrantItem) -> Unit,
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(AmberDimens.GapSmall),
    ) {
        if (canManage) {
            item(key = "issue_grant_btn") {
                AmberOutlinedButton(
                    text = stringResource(Res.string.users_action_issue_grant),
                    onClick = onCreateGrant,
                    enabled = !isMutating,
                )
            }
        }

        if (grants.isEmpty()) {
            item(key = "empty_grants") {
                Text(
                    text = stringResource(Res.string.users_empty_grants),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        } else {
            items(items = grants, key = { it.grantId }) { grant ->
                Surface(
                    shape = RoundedCornerShape(AmberCorners.Large),
                    color = MaterialTheme.colorScheme.surfaceContainer,
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(AmberDimens.UsersCardPadding),
                        verticalArrangement = Arrangement.spacedBy(AmberDimens.UsersGapTiny),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = grant.companyName,
                                style = MaterialTheme.typography.titleMedium,
                                modifier = Modifier.weight(1f),
                            )
                            StatusPillBadge(
                                text = grant.status.name,
                                containerColor =
                                    if (grant.status == SupportGrantStatus.ACTIVE) {
                                        MaterialTheme.colorScheme.tertiaryContainer
                                    } else {
                                        MaterialTheme.colorScheme.surfaceContainerHighest
                                    },
                                contentColor =
                                    if (grant.status == SupportGrantStatus.ACTIVE) {
                                        MaterialTheme.colorScheme.onTertiaryContainer
                                    } else {
                                        MaterialTheme.colorScheme.onSurfaceVariant
                                    },
                            )
                        }
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(AmberDimens.GapSmall),
                            verticalArrangement = Arrangement.spacedBy(AmberDimens.UsersGapTiny),
                        ) {
                            StatusPillBadge(
                                text = grant.mode.name,
                                containerColor = MaterialTheme.colorScheme.secondaryContainer,
                                contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                            )
                            StatusPillBadge(
                                text =
                                    if (grant.isPermanent) {
                                        stringResource(Res.string.users_badge_permanent)
                                    } else {
                                        stringResource(
                                            Res.string.users_badge_until,
                                            grant.expiresAt?.let(::formatShortInstantDate).orEmpty(),
                                        )
                                    },
                                containerColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                                contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            if (grant.allowBillingOverride) {
                                StatusPillBadge(
                                    text = stringResource(Res.string.users_badge_billing_override),
                                    containerColor = MaterialTheme.colorScheme.errorContainer,
                                    contentColor = MaterialTheme.colorScheme.onErrorContainer,
                                )
                            }
                        }
                        if (!grant.ticketReference.isNullOrBlank()) {
                            Text(
                                text = grant.ticketReference,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(AmberDimens.GapSmall),
                            verticalArrangement = Arrangement.spacedBy(AmberDimens.GapSmall),
                        ) {
                            grant.supportPermissions.sortedBy { it.ordinal }.forEach { perm ->
                                PermissionTagChip(
                                    text = stringResource(perm.labelRes()),
                                    isLarge = true,
                                )
                            }
                        }
                        if (canManage && grant.status == SupportGrantStatus.ACTIVE) {
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(AmberDimens.GapSmall),
                                verticalArrangement = Arrangement.spacedBy(AmberDimens.GapSmall),
                            ) {
                                AmberOutlinedButton(
                                    text = stringResource(Res.string.users_action_edit_grant),
                                    onClick = { onEditGrant(grant) },
                                    enabled = !isMutating,
                                )
                                AmberOutlinedButton(
                                    text = stringResource(Res.string.users_action_revoke_grant),
                                    onClick = { onRevokeGrant(grant) },
                                    enabled = !isMutating,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun GlobalHistoryTab(state: GlobalUsersState) {
    when {
        state.isHistoryLoading -> {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator()
            }
        }

        state.historyError -> {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text(
                    text = stringResource(Res.string.users_error_load),
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.error,
                )
            }
        }

        state.historyEvents.isEmpty() -> {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text(
                    text = stringResource(Res.string.users_empty_history),
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }

        else -> {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.spacedBy(AmberDimens.GapSmall),
            ) {
                items(items = state.historyEvents, key = { it.eventId }) { event ->
                    UserHistoryEventCard(event = event)
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CompanyPickerSection(
    companies: List<CompanyPickerItem>,
    companiesLoadState: CompaniesLoadState,
    selectedCompanyId: String?,
    enabled: Boolean,
    onSelect: (String) -> Unit,
    onRetry: () -> Unit,
    showEmployeeLimitWarning: Boolean = true,
) {
    Column(verticalArrangement = Arrangement.spacedBy(AmberDimens.UsersGapTiny)) {
        val showHeaderLabel =
            companiesLoadState !is CompaniesLoadState.Loaded || companies.isEmpty()
        if (showHeaderLabel) {
            Text(
                text = stringResource(Res.string.users_field_company),
                style = MaterialTheme.typography.labelLarge,
            )
        }
        when (companiesLoadState) {
            CompaniesLoadState.Loading -> {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(AmberDimens.GapSmall),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    CircularProgressIndicator(modifier = Modifier.size(AmberDimens.ListIcon))
                    Text(
                        text = stringResource(Res.string.users_companies_loading),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            CompaniesLoadState.Error -> {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = stringResource(Res.string.users_companies_error),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error,
                        modifier = Modifier.weight(1f),
                    )
                    TextButton(onClick = onRetry, enabled = enabled) {
                        Text(stringResource(Res.string.users_action_retry))
                    }
                }
            }

            is CompaniesLoadState.Loaded -> {
                if (companiesLoadState.isDegradedToMemberCompanies) {
                    Text(
                        text = stringResource(Res.string.users_companies_degraded_hint),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                if (companies.isEmpty()) {
                    Text(
                        text = stringResource(Res.string.users_companies_empty),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                } else {
                    var dropdownExpanded by remember { mutableStateOf(false) }
                    var searchQuery by remember { mutableStateOf("") }
                    val selectedCompany =
                        remember(companies, selectedCompanyId) {
                            companies.firstOrNull { it.id == selectedCompanyId }
                        }
                    val filteredCompanies =
                        remember(companies, searchQuery) {
                            val trimmed = searchQuery.trim()
                            if (trimmed.isEmpty()) {
                                companies
                            } else {
                                companies.filter {
                                    it.name.contains(trimmed, ignoreCase = true) ||
                                        it.id.contains(trimmed, ignoreCase = true)
                                }
                            }
                        }

                    ExposedDropdownMenuBox(
                        expanded = dropdownExpanded && enabled,
                        onExpandedChange = { next ->
                            if (enabled) {
                                dropdownExpanded = next
                            }
                        },
                    ) {
                        OutlinedTextField(
                            value = selectedCompany?.name.orEmpty(),
                            onValueChange = {},
                            readOnly = true,
                            singleLine = true,
                            enabled = enabled,
                            label = { Text(stringResource(Res.string.users_field_company)) },
                            trailingIcon = {
                                ExposedDropdownMenuDefaults.TrailingIcon(expanded = dropdownExpanded && enabled)
                            },
                            shape = RoundedCornerShape(AmberCorners.Medium),
                            modifier =
                                Modifier
                                    .fillMaxWidth()
                                    .menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable),
                        )
                        ExposedDropdownMenu(
                            expanded = dropdownExpanded && enabled,
                            onDismissRequest = { dropdownExpanded = false },
                            modifier = Modifier.heightIn(max = AmberDimens.EventsDropdownMaxHeight),
                        ) {
                            OutlinedTextField(
                                value = searchQuery,
                                onValueChange = { searchQuery = it },
                                singleLine = true,
                                placeholder = {
                                    Text(stringResource(Res.string.users_companies_search_placeholder))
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
                                            IconButton(onClick = { searchQuery = "" }) {
                                                Icon(
                                                    painter = painterResource(Res.drawable.ic_close),
                                                    contentDescription = null,
                                                    modifier = Modifier.size(AmberDimens.ListIcon),
                                                )
                                            }
                                        }
                                    } else {
                                        null
                                    },
                                shape = RoundedCornerShape(AmberCorners.Medium),
                                modifier =
                                    Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = AmberDimens.GapSmall, vertical = AmberDimens.GapSmall),
                            )
                            if (filteredCompanies.isEmpty()) {
                                DropdownMenuItem(
                                    text = {
                                        Text(
                                            text = stringResource(Res.string.users_companies_search_empty),
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    },
                                    enabled = false,
                                    onClick = {},
                                )
                            } else {
                                filteredCompanies.forEach { company ->
                                    val isSelected = company.id == selectedCompanyId
                                    DropdownMenuItem(
                                        text = {
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically,
                                            ) {
                                                Text(
                                                    text = company.name,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis,
                                                    modifier = Modifier.weight(1f),
                                                )
                                                if (company.activeEmployeesCount != null &&
                                                    company.maxEmployees != null
                                                ) {
                                                    Spacer(modifier = Modifier.width(AmberDimens.GapSmall))
                                                    Text(
                                                        text =
                                                            stringResource(
                                                                Res.string.users_occupancy_counter,
                                                                company.activeEmployeesCount,
                                                                company.maxEmployees,
                                                            ),
                                                        style = MaterialTheme.typography.labelMedium,
                                                        color =
                                                            if (company.isAtOrOverEmployeeLimit) {
                                                                MaterialTheme.colorScheme.error
                                                            } else {
                                                                MaterialTheme.colorScheme.onSurfaceVariant
                                                            },
                                                    )
                                                }
                                            }
                                        },
                                        leadingIcon =
                                            if (isSelected) {
                                                {
                                                    Icon(
                                                        painter = painterResource(Res.drawable.ic_check_circle),
                                                        contentDescription = null,
                                                        tint = MaterialTheme.colorScheme.primary,
                                                        modifier = Modifier.size(AmberDimens.ListIcon),
                                                    )
                                                }
                                            } else {
                                                null
                                            },
                                        onClick = {
                                            onSelect(company.id)
                                            searchQuery = ""
                                            dropdownExpanded = false
                                        },
                                    )
                                }
                            }
                        }
                    }
                    if (showEmployeeLimitWarning &&
                        selectedCompany != null &&
                        selectedCompany.isAtOrOverEmployeeLimit &&
                        selectedCompany.activeEmployeesCount != null &&
                        selectedCompany.maxEmployees != null
                    ) {
                        Text(
                            text =
                                stringResource(
                                    Res.string.users_banner_employee_limit_reached,
                                    selectedCompany.activeEmployeesCount,
                                    selectedCompany.maxEmployees,
                                ),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun CreateGlobalAccountDialog(
    form: CreateGlobalAccountFormState,
    companies: List<CompanyPickerItem>,
    companiesLoadState: CompaniesLoadState,
    actorGlobalPermissions: Set<GlobalPermission>,
    onRetryCompanies: () -> Unit,
    onUpdateForm: ((CreateGlobalAccountFormState) -> CreateGlobalAccountFormState) -> Unit,
    onFieldBlur: (MembershipFormField) -> Unit,
    onToggleMemberPermission: (TenantPermission, Boolean) -> Unit,
    onApplyPreset: (TenantRolePreset) -> Unit,
    onDismiss: () -> Unit,
    onSubmit: () -> Unit,
) {
    val selectedCompany =
        remember(companies, form.selectedCompanyId) {
            companies.firstOrNull { it.id == form.selectedCompanyId }
        }
    val canSubmit =
        !form.isSubmitting &&
            (
                !form.includeInitialMembership ||
                    (
                        companiesLoadState is CompaniesLoadState.Loaded &&
                            companies.isNotEmpty() &&
                            selectedCompany?.isAtOrOverEmployeeLimit != true
                    )
            )
    var emailHadFocus by remember { mutableStateOf(false) }

    val globalPermissionsSection: @Composable () -> Unit = {
        Text(
            text = stringResource(Res.string.users_label_global_permissions),
            style = MaterialTheme.typography.titleSmall,
        )
        GlobalPermissionCheckboxGroup(
            selectedPermissions = form.globalPermissions,
            enabled = !form.isSubmitting,
            isSelf = false,
            actorGlobalPermissions = actorGlobalPermissions,
            onToggle = { perm, checked ->
                onUpdateForm { state ->
                    val next =
                        if (checked) {
                            state.globalPermissions + perm
                        } else {
                            state.globalPermissions - perm
                        }
                    state.copy(globalPermissions = next)
                }
            },
        )
    }

    AdaptiveMembershipDialogContainer(
        title = stringResource(Res.string.users_action_create_account),
        subtitle = null,
        onDismiss = onDismiss,
        dismissEnabled = !form.isSubmitting,
        footerEnd = {
            TextButton(onClick = onDismiss, enabled = !form.isSubmitting) {
                Text(stringResource(Res.string.users_action_cancel))
            }
            AmberButton(
                text = stringResource(Res.string.users_action_save),
                onClick = onSubmit,
                enabled = canSubmit,
            )
        },
        leftColumn = {
            OutlinedTextField(
                value = form.email,
                onValueChange = { email -> onUpdateForm { it.copy(email = email) } },
                label = { Text(stringResource(Res.string.users_field_email)) },
                enabled = !form.isSubmitting,
                singleLine = true,
                isError = form.emailErrorRes != null,
                supportingText =
                    form.emailErrorRes?.let { err ->
                        { Text(stringResource(err)) }
                    },
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .onFocusChanged { focusState ->
                            if (focusState.isFocused) {
                                emailHadFocus = true
                            } else if (emailHadFocus) {
                                emailHadFocus = false
                                onFieldBlur(MembershipFormField.EMAIL)
                            }
                        },
            )
            OutlinedTextField(
                value = form.adminNote,
                onValueChange = { note -> onUpdateForm { it.copy(adminNote = note) } },
                label = { Text(stringResource(Res.string.users_field_admin_note)) },
                enabled = !form.isSubmitting,
                modifier = Modifier.fillMaxWidth(),
            )
            if (form.includeInitialMembership) {
                globalPermissionsSection()
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = stringResource(Res.string.users_field_initial_membership),
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier.weight(1f),
                )
                Switch(
                    checked = form.includeInitialMembership,
                    onCheckedChange = { checked ->
                        onUpdateForm { it.copy(includeInitialMembership = checked) }
                    },
                    enabled = !form.isSubmitting,
                )
            }

            if (form.includeInitialMembership) {
                CompanyPickerSection(
                    companies = companies,
                    companiesLoadState = companiesLoadState,
                    selectedCompanyId = form.selectedCompanyId,
                    enabled = !form.isSubmitting,
                    onSelect = { cid -> onUpdateForm { it.copy(selectedCompanyId = cid) } },
                    onRetry = onRetryCompanies,
                )
                MembershipFormFields(
                    email = null,
                    emailEnabled = false,
                    emailErrorRes = null,
                    onEmailChanged = null,
                    fullName = form.memberFullName,
                    fullNameErrorRes = form.memberFullNameErrorRes,
                    onFullNameChanged = { name -> onUpdateForm { it.copy(memberFullName = name) } },
                    position = form.memberPosition,
                    onPositionChanged = { pos -> onUpdateForm { it.copy(memberPosition = pos) } },
                    isPermanent = form.memberPermanent,
                    expiresAtInput = form.memberExpiresAtInput,
                    expiresAtErrorRes = form.memberExpiresAtErrorRes,
                    termEnabled = true,
                    businessTimezone = form.selectedCompanyTimezone,
                    onPermanentChanged = { perm ->
                        onUpdateForm {
                            it.copy(
                                memberPermanent = perm,
                                memberExpiresAtInput = if (perm) "" else it.memberExpiresAtInput,
                            )
                        }
                    },
                    onExpiresAtChanged = { date -> onUpdateForm { it.copy(memberExpiresAtInput = date) } },
                    onFieldBlur = onFieldBlur,
                    enabled = !form.isSubmitting,
                )
            }
        },
        rightColumn = {
            if (form.includeInitialMembership) {
                TenantPermissionMatrixEditor(
                    selectedPermissions = form.memberPermissions,
                    grantablePermissions = TenantPermission.entries.toSet(),
                    enabled = !form.isSubmitting,
                    onApplyPreset = onApplyPreset,
                    onTogglePermission = onToggleMemberPermission,
                )
            } else {
                globalPermissionsSection()
            }
            form.errorRes?.let { err ->
                Text(
                    text = stringResource(err),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error,
                )
            }
        },
    )
}

@Composable
private fun EditGlobalAccountDialog(
    dialog: EditGlobalAccountDialogState,
    onUpdateDialog: ((EditGlobalAccountDialogState) -> EditGlobalAccountDialogState) -> Unit,
    onDismiss: () -> Unit,
    onSubmit: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(Res.string.users_action_edit)) },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(AmberDimens.GapSmall),
            ) {
                OutlinedTextField(
                    value = dialog.adminNote,
                    onValueChange = { note -> onUpdateDialog { it.copy(adminNote = note) } },
                    label = { Text(stringResource(Res.string.users_field_admin_note)) },
                    enabled = !dialog.isSubmitting,
                    modifier = Modifier.fillMaxWidth(),
                )
                Text(
                    text = stringResource(Res.string.users_label_global_permissions),
                    style = MaterialTheme.typography.titleSmall,
                )
                GlobalPermissionCheckboxGroup(
                    selectedPermissions = dialog.globalPermissions,
                    enabled = !dialog.isSubmitting,
                    isSelf = dialog.isSelf,
                    actorGlobalPermissions = dialog.actorGlobalPermissions,
                    onToggle = { perm, checked ->
                        onUpdateDialog { state ->
                            val next =
                                if (checked) {
                                    state.globalPermissions + perm
                                } else {
                                    if (state.isSelf && perm == GlobalPermission.GLOBAL_USERS_MANAGE) {
                                        state.globalPermissions
                                    } else {
                                        state.globalPermissions - perm
                                    }
                                }
                            state.copy(globalPermissions = next)
                        }
                    },
                )
                dialog.errorRes?.let { err ->
                    Text(
                        text = stringResource(err),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error,
                    )
                }
            }
        },
        confirmButton = {
            AmberButton(
                text = stringResource(Res.string.users_action_save),
                onClick = onSubmit,
                enabled = !dialog.isSubmitting,
            )
        },
        dismissButton = {
            TextButton(onClick = onDismiss, enabled = !dialog.isSubmitting) {
                Text(stringResource(Res.string.users_action_cancel))
            }
        },
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun FreezeAccountDialog(
    dialog: FreezeAccountDialogState,
    onUpdateDialog: ((FreezeAccountDialogState) -> FreezeAccountDialogState) -> Unit,
    onDismiss: () -> Unit,
    onSubmit: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(Res.string.users_action_freeze)) },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(AmberDimens.GapSmall),
            ) {
                Text(
                    text = stringResource(Res.string.users_field_freeze_cause),
                    style = MaterialTheme.typography.labelLarge,
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(AmberDimens.GapSmall),
                    verticalArrangement = Arrangement.spacedBy(AmberDimens.UsersGapTiny),
                ) {
                    AccountFreezeCatalog.SELECTABLE_CAUSES.forEach { cause ->
                        FilterChip(
                            selected = dialog.cause == cause,
                            onClick = { onUpdateDialog { it.copy(cause = cause) } },
                            enabled = !dialog.isSubmitting,
                            label = { Text(stringResource(cause.labelRes())) },
                        )
                    }
                }
                OutlinedTextField(
                    value = dialog.reason,
                    onValueChange = { reason -> onUpdateDialog { it.copy(reason = reason) } },
                    label = { Text(stringResource(Res.string.users_field_freeze_reason)) },
                    enabled = !dialog.isSubmitting,
                    modifier = Modifier.fillMaxWidth(),
                )
                UtcDatePickerTextField(
                    value = dialog.untilAtInput,
                    onValueChange = { until -> onUpdateDialog { it.copy(untilAtInput = until) } },
                    label = stringResource(Res.string.users_field_freeze_until),
                    errorText = dialog.untilErrorRes?.let { stringResource(it) },
                    enabled = !dialog.isSubmitting,
                )
                OutlinedTextField(
                    value = dialog.supportContact,
                    onValueChange = { contact -> onUpdateDialog { it.copy(supportContact = contact) } },
                    label = { Text(stringResource(Res.string.users_field_freeze_contact)) },
                    enabled = !dialog.isSubmitting,
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                dialog.errorRes?.let { err ->
                    Text(
                        text = stringResource(err),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error,
                    )
                }
            }
        },
        confirmButton = {
            AmberButton(
                text = stringResource(Res.string.users_action_freeze),
                onClick = onSubmit,
                enabled = dialog.isValid && !dialog.isSubmitting,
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
private fun GlobalMembershipFormDialog(
    form: GlobalMembershipFormState,
    accountEmail: String?,
    companies: List<CompanyPickerItem>,
    companiesLoadState: CompaniesLoadState,
    onRetryCompanies: () -> Unit,
    onUpdateForm: ((GlobalMembershipFormState) -> GlobalMembershipFormState) -> Unit,
    onFieldBlur: (MembershipFormField) -> Unit,
    onTogglePermission: (TenantPermission, Boolean) -> Unit,
    onApplyPreset: (TenantRolePreset) -> Unit,
    onDismiss: () -> Unit,
    onSubmit: () -> Unit,
) {
    val selectedCompany =
        remember(companies, form.selectedCompanyId) {
            companies.firstOrNull { it.id == form.selectedCompanyId }
        }
    val canSubmit =
        !form.isSubmitting &&
            (
                form.isEdit ||
                    (
                        companiesLoadState is CompaniesLoadState.Loaded &&
                            companies.isNotEmpty() &&
                            selectedCompany?.isAtOrOverEmployeeLimit != true
                    )
            )

    AdaptiveMembershipDialogContainer(
        title =
            stringResource(
                if (form.isEdit) Res.string.users_action_edit else Res.string.users_action_add_membership,
            ),
        subtitle = accountEmail,
        onDismiss = onDismiss,
        dismissEnabled = !form.isSubmitting,
        footerEnd = {
            TextButton(onClick = onDismiss, enabled = !form.isSubmitting) {
                Text(stringResource(Res.string.users_action_cancel))
            }
            AmberButton(
                text = stringResource(Res.string.users_action_save),
                onClick = onSubmit,
                enabled = canSubmit,
            )
        },
        leftColumn = {
            if (!form.isEdit) {
                CompanyPickerSection(
                    companies = companies,
                    companiesLoadState = companiesLoadState,
                    selectedCompanyId = form.selectedCompanyId,
                    enabled = !form.isSubmitting,
                    onSelect = { cid -> onUpdateForm { it.copy(selectedCompanyId = cid) } },
                    onRetry = onRetryCompanies,
                )
            }
            MembershipFormFields(
                email = null,
                emailEnabled = false,
                emailErrorRes = null,
                onEmailChanged = null,
                fullName = form.fullName,
                fullNameErrorRes = form.fullNameErrorRes,
                onFullNameChanged = { name -> onUpdateForm { it.copy(fullName = name) } },
                position = form.position,
                onPositionChanged = { pos -> onUpdateForm { it.copy(position = pos) } },
                isPermanent = form.isPermanent,
                expiresAtInput = form.expiresAtInput,
                expiresAtErrorRes = form.expiresAtErrorRes,
                termEnabled = form.termEnabled,
                businessTimezone = form.businessTimezone,
                onPermanentChanged = { perm ->
                    onUpdateForm {
                        it.copy(
                            isPermanent = perm,
                            expiresAtInput = if (perm) "" else it.expiresAtInput,
                        )
                    }
                },
                onExpiresAtChanged = { date -> onUpdateForm { it.copy(expiresAtInput = date) } },
                onFieldBlur = onFieldBlur,
                enabled = !form.isSubmitting,
                termLockedHintRes =
                    if (form.isTermLockedByEmployeeLimit) Res.string.users_hint_limit_blocks_action else null,
            )
        },
        rightColumn = {
            TenantPermissionMatrixEditor(
                selectedPermissions = form.permissions,
                grantablePermissions = TenantPermission.entries.toSet(),
                enabled = !form.isSubmitting,
                onApplyPreset = onApplyPreset,
                onTogglePermission = onTogglePermission,
            )
            form.errorRes?.let { err ->
                Text(
                    text = stringResource(err),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error,
                )
            }
        },
    )
}

@Composable
private fun GlobalTransferDialog(
    dialog: GlobalTransferDialogState,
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
                    enabled = !dialog.isSubmitting,
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                dialog.errorRes?.let { err ->
                    Text(
                        text = stringResource(err),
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
                enabled = dialog.isValid && !dialog.isSubmitting,
            )
        },
        dismissButton = {
            TextButton(onClick = onDismiss, enabled = !dialog.isSubmitting) {
                Text(stringResource(Res.string.users_action_cancel))
            }
        },
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SupportGrantFormDialog(
    form: SupportGrantFormState,
    companies: List<CompanyPickerItem>,
    companiesLoadState: CompaniesLoadState,
    canAllowBillingOverride: Boolean,
    onRetryCompanies: () -> Unit,
    onUpdateForm: ((SupportGrantFormState) -> SupportGrantFormState) -> Unit,
    onToggleSupportPermission: (SupportPermission, Boolean) -> Unit,
    onToggleAllowBillingOverride: (Boolean) -> Unit,
    onDismiss: () -> Unit,
    onSubmit: () -> Unit,
) {
    val canSubmit =
        form.isValid &&
            !form.isSubmitting &&
            (form.isEdit || (companiesLoadState is CompaniesLoadState.Loaded && companies.isNotEmpty()))
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                stringResource(
                    if (form.isEdit) Res.string.users_action_edit_grant else Res.string.users_action_issue_grant,
                ),
            )
        },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(AmberDimens.GapSmall),
            ) {
                if (!form.isEdit) {
                    CompanyPickerSection(
                        companies = companies,
                        companiesLoadState = companiesLoadState,
                        selectedCompanyId = form.selectedCompanyId,
                        enabled = !form.isSubmitting,
                        onSelect = { cid -> onUpdateForm { it.copy(selectedCompanyId = cid) } },
                        onRetry = onRetryCompanies,
                        showEmployeeLimitWarning = false,
                    )
                }
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(AmberDimens.GapSmall),
                    verticalArrangement = Arrangement.spacedBy(AmberDimens.UsersGapTiny),
                ) {
                    listOf(
                        SupportMode.READ_ONLY_SUPPORT,
                        SupportMode.ENGINEERING_SUPPORT,
                    ).forEach { mode ->
                        FilterChip(
                            selected = form.mode == mode,
                            onClick = { onUpdateForm { it.copy(mode = mode) } },
                            enabled = !form.isSubmitting,
                            label = { Text(mode.name) },
                        )
                    }
                }
                Text(
                    text = stringResource(Res.string.users_label_support_permissions),
                    style = MaterialTheme.typography.titleSmall,
                )
                SupportPermission.entries.forEach { perm ->
                    val checked = perm in form.supportPermissions
                    Row(
                        modifier =
                            Modifier
                                .fillMaxWidth()
                                .clickable(enabled = !form.isSubmitting) {
                                    onToggleSupportPermission(perm, !checked)
                                },
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Checkbox(
                            checked = checked,
                            onCheckedChange = { newVal -> onToggleSupportPermission(perm, newVal) },
                            enabled = !form.isSubmitting,
                        )
                        Text(
                            text = stringResource(perm.labelRes()),
                            style = MaterialTheme.typography.bodyMedium,
                        )
                    }
                }
                OutlinedTextField(
                    value = form.ticketReference,
                    onValueChange = { ticket -> onUpdateForm { it.copy(ticketReference = ticket) } },
                    label = { Text(stringResource(Res.string.users_field_ticket_ref)) },
                    enabled = !form.isSubmitting,
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(Res.string.users_field_billing_override),
                            style = MaterialTheme.typography.bodyMedium,
                        )
                        if (!canAllowBillingOverride) {
                            Text(
                                text =
                                    stringResource(
                                        Res.string.users_hint_billing_override_requires_companies_freeze,
                                    ),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                    Switch(
                        checked = form.allowBillingOverride,
                        onCheckedChange = onToggleAllowBillingOverride,
                        enabled = canAllowBillingOverride && !form.isSubmitting,
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = stringResource(Res.string.users_field_grant_permanent),
                        style = MaterialTheme.typography.bodyMedium,
                    )
                    Switch(
                        checked = form.isPermanent,
                        onCheckedChange = { perm ->
                            onUpdateForm {
                                it.copy(
                                    isPermanent = perm,
                                    expiresAtInput = if (perm) "" else it.expiresAtInput,
                                )
                            }
                        },
                        enabled = !form.isSubmitting,
                    )
                }
                if (!form.isPermanent) {
                    UtcDatePickerTextField(
                        value = form.expiresAtInput,
                        onValueChange = { exp -> onUpdateForm { it.copy(expiresAtInput = exp) } },
                        label = stringResource(Res.string.users_field_grant_expires_iso),
                        errorText = form.expiresAtErrorRes?.let { stringResource(it) },
                        enabled = !form.isSubmitting,
                    )
                }
                form.errorRes?.let { err ->
                    Text(
                        text = stringResource(err),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error,
                    )
                }
            }
        },
        confirmButton = {
            AmberButton(
                text = stringResource(Res.string.users_action_save),
                onClick = onSubmit,
                enabled = canSubmit,
            )
        },
        dismissButton = {
            TextButton(onClick = onDismiss, enabled = !form.isSubmitting) {
                Text(stringResource(Res.string.users_action_cancel))
            }
        },
    )
}

@Composable
private fun UtcDatePickerTextField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    errorText: String?,
    enabled: Boolean,
) {
    var showDatePicker by remember { mutableStateOf(false) }

    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        label = { Text(label) },
        placeholder = { Text(stringResource(Res.string.users_field_expires_hint)) },
        isError = errorText != null,
        supportingText = errorText?.let { err -> { Text(text = err) } },
        trailingIcon = {
            IconButton(
                onClick = { showDatePicker = true },
                enabled = enabled,
            ) {
                Icon(
                    painter = painterResource(Res.drawable.ic_calendar),
                    contentDescription = stringResource(Res.string.users_action_pick_date),
                    modifier = Modifier.size(AmberDimens.ListIcon),
                )
            }
        },
        enabled = enabled,
        singleLine = true,
        shape = RoundedCornerShape(AmberCorners.Medium),
        modifier = Modifier.fillMaxWidth(),
    )

    if (showDatePicker) {
        AmberDatePickerDialog(
            initialDate = MembershipDateCodec.parseOptionalUtcLocalDate(value),
            businessTimezone = "UTC",
            title = stringResource(Res.string.users_date_picker_title),
            confirmLabel = stringResource(Res.string.users_action_apply_date),
            cancelLabel = stringResource(Res.string.users_action_cancel),
            onDismiss = { showDatePicker = false },
            onDateSelected = { pickedDate ->
                showDatePicker = false
                onValueChange(MembershipDateCodec.formatDisplay(pickedDate))
            },
        )
    }
}

@Composable
private fun GlobalConfirmActionDialog(
    confirm: GlobalConfirmDialogState,
    isSubmitting: Boolean,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit,
) {
    val (titleRes, bodyText, actionRes) =
        when (confirm) {
            is GlobalConfirmDialogState.RemoveMembership ->
                Triple(
                    Res.string.users_confirm_remove_title,
                    confirm.membership.companyName,
                    Res.string.users_action_remove,
                )

            is GlobalConfirmDialogState.RevokeSupportGrant ->
                Triple(
                    Res.string.users_confirm_revoke_grant_title,
                    confirm.grant.companyName,
                    Res.string.users_action_revoke_grant,
                )
        }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(titleRes)) },
        text = { Text(bodyText) },
        confirmButton = {
            AmberButton(
                text = stringResource(actionRes),
                onClick = onConfirm,
                enabled = !isSubmitting,
            )
        },
        dismissButton = {
            TextButton(onClick = onDismiss, enabled = !isSubmitting) {
                Text(stringResource(Res.string.users_action_cancel))
            }
        },
    )
}
