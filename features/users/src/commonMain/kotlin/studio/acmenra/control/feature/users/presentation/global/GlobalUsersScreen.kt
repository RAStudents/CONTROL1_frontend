package studio.acmenra.control.feature.users.presentation.global

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Switch
import androidx.compose.material3.Tab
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
import androidx.compose.ui.text.style.TextOverflow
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
import studio.acmenra.control.core.ui.components.AmberOutlinedButton
import studio.acmenra.control.core.ui.components.PlatformBackHandler
import studio.acmenra.control.core.ui.components.ProvideTopBar
import studio.acmenra.control.core.ui.generated.resources.Res
import studio.acmenra.control.core.ui.generated.resources.ic_add
import studio.acmenra.control.core.ui.generated.resources.ic_arrow_back
import studio.acmenra.control.core.ui.generated.resources.ic_close
import studio.acmenra.control.core.ui.generated.resources.ic_search
import studio.acmenra.control.core.ui.generated.resources.users_action_add_membership
import studio.acmenra.control.core.ui.generated.resources.users_action_back
import studio.acmenra.control.core.ui.generated.resources.users_action_cancel
import studio.acmenra.control.core.ui.generated.resources.users_action_create_account
import studio.acmenra.control.core.ui.generated.resources.users_action_edit
import studio.acmenra.control.core.ui.generated.resources.users_action_edit_grant
import studio.acmenra.control.core.ui.generated.resources.users_action_freeze
import studio.acmenra.control.core.ui.generated.resources.users_action_issue_grant
import studio.acmenra.control.core.ui.generated.resources.users_action_load_more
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
import studio.acmenra.control.core.ui.generated.resources.users_badge_companies_count
import studio.acmenra.control.core.ui.generated.resources.users_badge_frozen
import studio.acmenra.control.core.ui.generated.resources.users_badge_pending_login
import studio.acmenra.control.core.ui.generated.resources.users_badge_permanent
import studio.acmenra.control.core.ui.generated.resources.users_badge_until
import studio.acmenra.control.core.ui.generated.resources.users_companies_degraded_hint
import studio.acmenra.control.core.ui.generated.resources.users_companies_empty
import studio.acmenra.control.core.ui.generated.resources.users_companies_error
import studio.acmenra.control.core.ui.generated.resources.users_companies_loading
import studio.acmenra.control.core.ui.generated.resources.users_confirm_remove_title
import studio.acmenra.control.core.ui.generated.resources.users_confirm_revoke_grant_title
import studio.acmenra.control.core.ui.generated.resources.users_confirm_transfer_title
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
import studio.acmenra.control.core.ui.generated.resources.users_filter_login_all
import studio.acmenra.control.core.ui.generated.resources.users_filter_login_logged_in
import studio.acmenra.control.core.ui.generated.resources.users_filter_login_pending
import studio.acmenra.control.core.ui.generated.resources.users_filter_scope_all
import studio.acmenra.control.core.ui.generated.resources.users_filter_scope_global_admin
import studio.acmenra.control.core.ui.generated.resources.users_filter_scope_has_grant
import studio.acmenra.control.core.ui.generated.resources.users_filter_scope_no_companies
import studio.acmenra.control.core.ui.generated.resources.users_global_title
import studio.acmenra.control.core.ui.generated.resources.users_hint_billing_override_requires_companies_manage
import studio.acmenra.control.core.ui.generated.resources.users_label_global_permissions
import studio.acmenra.control.core.ui.generated.resources.users_label_last_login
import studio.acmenra.control.core.ui.generated.resources.users_label_never_logged_in
import studio.acmenra.control.core.ui.generated.resources.users_label_permissions
import studio.acmenra.control.core.ui.generated.resources.users_label_support_permissions
import studio.acmenra.control.core.ui.generated.resources.users_label_timezone
import studio.acmenra.control.core.ui.generated.resources.users_search_global_placeholder
import studio.acmenra.control.core.ui.generated.resources.users_select_member_hint
import studio.acmenra.control.core.ui.generated.resources.users_sort_created
import studio.acmenra.control.core.ui.generated.resources.users_sort_email
import studio.acmenra.control.core.ui.generated.resources.users_sort_last_login
import studio.acmenra.control.core.ui.generated.resources.users_tab_account_companies
import studio.acmenra.control.core.ui.generated.resources.users_tab_history
import studio.acmenra.control.core.ui.generated.resources.users_tab_support_grants
import studio.acmenra.control.core.ui.notice.ConsumeNotices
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
import studio.acmenra.control.feature.users.presentation.components.AdaptiveMembershipDialogContainer
import studio.acmenra.control.feature.users.presentation.components.GlobalPermissionCheckboxGroup
import studio.acmenra.control.feature.users.presentation.components.MembershipFormFields
import studio.acmenra.control.feature.users.presentation.components.MembershipStateBadge
import studio.acmenra.control.feature.users.presentation.components.PermissionTagChip
import studio.acmenra.control.feature.users.presentation.components.StatusPillBadge
import studio.acmenra.control.feature.users.presentation.components.TenantPermissionMatrixEditor
import studio.acmenra.control.feature.users.presentation.components.UserHistoryEventCard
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
        val isWide = maxWidth >= AmberDimens.TabletBreakpoint
        if (isWide) {
            Row(modifier = Modifier.fillMaxSize()) {
                GlobalUsersListPane(
                    state = state,
                    onRetryInitialLoad = onRetryInitialLoad,
                    onSearchQueryChanged = onSearchQueryChanged,
                    onAccountStatusFilterChanged = onAccountStatusFilterChanged,
                    onFirstLoginFilterChanged = onFirstLoginFilterChanged,
                    onScopeFilterChanged = onScopeFilterChanged,
                    onSortChanged = onSortChanged,
                    onLoadNextPage = onLoadNextPage,
                    onRetryNextPage = onRetryNextPage,
                    onSelectUser = { onSelectUser(it) },
                    modifier =
                        Modifier
                            .width(AmberDimens.UsersListPaneWidth)
                            .fillMaxHeight(),
                )
                HorizontalDivider(
                    modifier = Modifier.fillMaxHeight().width(AmberDimens.OutlinedBorderWidth),
                )
                Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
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
                        )
                    } else {
                        Box(
                            modifier = Modifier.fillMaxSize(),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = stringResource(Res.string.users_select_member_hint),
                                style = MaterialTheme.typography.bodyLarge,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }
        } else {
            if (state.selectedUserId != null) {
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
                    modifier = Modifier.fillMaxSize(),
                )
            } else {
                GlobalUsersListPane(
                    state = state,
                    onRetryInitialLoad = onRetryInitialLoad,
                    onSearchQueryChanged = onSearchQueryChanged,
                    onAccountStatusFilterChanged = onAccountStatusFilterChanged,
                    onFirstLoginFilterChanged = onFirstLoginFilterChanged,
                    onScopeFilterChanged = onScopeFilterChanged,
                    onSortChanged = onSortChanged,
                    onLoadNextPage = onLoadNextPage,
                    onRetryNextPage = onRetryNextPage,
                    onSelectUser = { onSelectUser(it) },
                    modifier = Modifier.fillMaxSize(),
                )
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
private fun GlobalUsersListPane(
    state: GlobalUsersState,
    onRetryInitialLoad: () -> Unit,
    onSearchQueryChanged: (String) -> Unit,
    onAccountStatusFilterChanged: (GlobalAccountStatusFilter) -> Unit,
    onFirstLoginFilterChanged: (FirstLoginFilter) -> Unit,
    onScopeFilterChanged: (GlobalScopeFilter) -> Unit,
    onSortChanged: (GlobalUsersSort) -> Unit,
    onLoadNextPage: () -> Unit,
    onRetryNextPage: () -> Unit,
    onSelectUser: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier.padding(AmberDimens.ScreenMargin),
        verticalArrangement = Arrangement.spacedBy(AmberDimens.GapSmall),
    ) {
        OutlinedTextField(
            value = state.searchQuery,
            onValueChange = onSearchQueryChanged,
            placeholder = { Text(stringResource(Res.string.users_search_global_placeholder)) },
            leadingIcon = {
                Icon(
                    painter = painterResource(Res.drawable.ic_search),
                    contentDescription = null,
                    modifier = Modifier.size(AmberDimens.ListIcon),
                )
            },
            trailingIcon =
                if (state.searchQuery.isNotEmpty()) {
                    {
                        IconButton(onClick = { onSearchQueryChanged("") }) {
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
            singleLine = true,
            shape = RoundedCornerShape(AmberCorners.Medium),
            modifier = Modifier.fillMaxWidth(),
        )

        Row(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(AmberDimens.GapSmall),
        ) {
            GlobalAccountStatusFilter.entries.forEach { entry ->
                val label =
                    when (entry) {
                        GlobalAccountStatusFilter.ALL -> stringResource(Res.string.users_filter_account_all)
                        GlobalAccountStatusFilter.ACTIVE -> stringResource(Res.string.users_filter_account_active)
                        GlobalAccountStatusFilter.FROZEN -> stringResource(Res.string.users_filter_account_frozen)
                    }
                FilterChip(
                    selected = state.accountStatusFilter == entry,
                    onClick = { onAccountStatusFilterChanged(entry) },
                    label = { Text(label) },
                )
            }
            FirstLoginFilter.entries.forEach { entry ->
                val label =
                    when (entry) {
                        FirstLoginFilter.ALL -> stringResource(Res.string.users_filter_login_all)
                        FirstLoginFilter.PENDING -> stringResource(Res.string.users_filter_login_pending)
                        FirstLoginFilter.LOGGED_IN -> stringResource(Res.string.users_filter_login_logged_in)
                    }
                FilterChip(
                    selected = state.firstLoginFilter == entry,
                    onClick = { onFirstLoginFilterChanged(entry) },
                    label = { Text(label) },
                )
            }
        }

        Row(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(AmberDimens.GapSmall),
        ) {
            GlobalScopeFilter.entries.forEach { entry ->
                val label =
                    when (entry) {
                        GlobalScopeFilter.ALL -> stringResource(Res.string.users_filter_scope_all)
                        GlobalScopeFilter.GLOBAL_ADMIN -> stringResource(Res.string.users_filter_scope_global_admin)
                        GlobalScopeFilter.NO_COMPANIES -> stringResource(Res.string.users_filter_scope_no_companies)
                        GlobalScopeFilter.HAS_SUPPORT_GRANT -> stringResource(Res.string.users_filter_scope_has_grant)
                    }
                FilterChip(
                    selected = state.scopeFilter == entry,
                    onClick = { onScopeFilterChanged(entry) },
                    label = { Text(label) },
                )
            }
        }

        Row(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(AmberDimens.GapSmall),
        ) {
            GlobalUsersSort.entries.forEach { entry ->
                val label =
                    when (entry) {
                        GlobalUsersSort.EMAIL_ASC -> stringResource(Res.string.users_sort_email)
                        GlobalUsersSort.CREATED_DESC -> stringResource(Res.string.users_sort_created)
                        GlobalUsersSort.LAST_LOGIN_DESC -> stringResource(Res.string.users_sort_last_login)
                    }
                FilterChip(
                    selected = state.sort == entry,
                    onClick = { onSortChanged(entry) },
                    label = { Text(label) },
                )
            }
        }

        when {
            state.isInitialLoading -> {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator()
                }
            }

            state.initialLoadError && state.items.isEmpty() -> {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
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

            state.items.isEmpty() -> {
                val hasActiveFilters =
                    state.searchQuery.isNotBlank() ||
                        state.accountStatusFilter != GlobalAccountStatusFilter.ALL ||
                        state.firstLoginFilter != FirstLoginFilter.ALL ||
                        state.scopeFilter != GlobalScopeFilter.ALL
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text(
                        text =
                            if (hasActiveFilters) {
                                stringResource(Res.string.users_empty_filtered)
                            } else {
                                stringResource(Res.string.users_empty_global)
                            },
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
                    items(items = state.items, key = { it.userId }) { user ->
                        GlobalUserSummaryCard(
                            user = user,
                            selected = user.userId == state.selectedUserId,
                            onClick = { onSelectUser(user.userId) },
                        )
                    }
                    if (state.isLoadingNextPage) {
                        item(key = "pagination_loading") {
                            Box(
                                modifier = Modifier.fillMaxWidth().padding(AmberDimens.GapMedium),
                                contentAlignment = Alignment.Center,
                            ) {
                                CircularProgressIndicator(modifier = Modifier.size(AmberDimens.ListIcon))
                            }
                        }
                    } else if (state.paginationError) {
                        item(key = "pagination_error") {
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
                    } else if (state.hasMore) {
                        item(key = "pagination_load_more") {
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
            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
        } else {
            MaterialTheme.colorScheme.surfaceContainerLow
        }
    Column(
        modifier =
            Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(AmberCorners.Medium))
                .background(containerColor)
                .clickable(onClick = onClick)
                .padding(AmberDimens.UsersCardPadding),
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
            horizontalArrangement = Arrangement.spacedBy(AmberDimens.GapSmall),
            verticalArrangement = Arrangement.spacedBy(AmberDimens.UsersGapTiny),
        ) {
            if (user.isFrozen) {
                StatusPillBadge(
                    text = stringResource(Res.string.users_badge_frozen),
                    containerColor = MaterialTheme.colorScheme.errorContainer,
                    contentColor = MaterialTheme.colorScheme.onErrorContainer,
                )
            }
            if (user.isPendingFirstLogin) {
                StatusPillBadge(
                    text = stringResource(Res.string.users_badge_pending_login),
                    containerColor = MaterialTheme.colorScheme.secondaryContainer,
                    contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                )
            }
            user.globalPermissions.forEach { perm ->
                StatusPillBadge(
                    text = stringResource(perm.labelRes()),
                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                    contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                )
            }
            StatusPillBadge(
                text = stringResource(Res.string.users_badge_companies_count, user.membershipCount),
                containerColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            if (user.hasActiveSupportGrant) {
                StatusPillBadge(
                    text = stringResource(Res.string.users_tab_support_grants),
                    containerColor = MaterialTheme.colorScheme.tertiaryContainer,
                    contentColor = MaterialTheme.colorScheme.onTertiaryContainer,
                )
            }
        }
        if (user.companyNamesSummary.isNotEmpty()) {
            Text(
                text = user.companyNamesSummary.joinToString(", "),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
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
    Column(modifier = modifier.fillMaxSize()) {
        if (showBack) {
            Row(
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .padding(horizontal = AmberDimens.ScreenMargin, vertical = AmberDimens.GapSmall),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                TextButton(onClick = onBack) {
                    Icon(
                        painter = painterResource(Res.drawable.ic_arrow_back),
                        contentDescription = null,
                        modifier = Modifier.size(AmberDimens.ListIcon),
                    )
                    Spacer(modifier = Modifier.width(AmberDimens.GapSmall))
                    Text(stringResource(Res.string.users_action_back))
                }
            }
        }

        when {
            state.isDetailLoading -> {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator()
                }
            }

            state.detailError && state.selectedAccount == null -> {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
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

                Column(
                    modifier =
                        Modifier
                            .fillMaxWidth()
                            .padding(horizontal = AmberDimens.ScreenMargin, vertical = AmberDimens.GapSmall),
                    verticalArrangement = Arrangement.spacedBy(AmberDimens.GapSmall),
                ) {
                    Text(
                        text = account.email,
                        style = MaterialTheme.typography.headlineSmall,
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(AmberDimens.GapSmall),
                        verticalArrangement = Arrangement.spacedBy(AmberDimens.UsersGapTiny),
                    ) {
                        if (account.isFrozen) {
                            StatusPillBadge(
                                text = stringResource(Res.string.users_badge_frozen),
                                containerColor = MaterialTheme.colorScheme.errorContainer,
                                contentColor = MaterialTheme.colorScheme.onErrorContainer,
                            )
                        }
                        if (account.isPendingFirstLogin) {
                            StatusPillBadge(
                                text = stringResource(Res.string.users_badge_pending_login),
                                containerColor = MaterialTheme.colorScheme.secondaryContainer,
                                contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                            )
                        }
                        account.globalPermissions.forEach { perm ->
                            StatusPillBadge(
                                text = stringResource(perm.labelRes()),
                                containerColor = MaterialTheme.colorScheme.primaryContainer,
                                contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                            )
                        }
                    }

                    Text(
                        text =
                            account.lastLoginAt?.let {
                                stringResource(Res.string.users_label_last_login, it.toString())
                            } ?: stringResource(Res.string.users_label_never_logged_in),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )

                    if (state.canManageGlobalUsers) {
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(AmberDimens.GapSmall),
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

                PrimaryTabRow(selectedTabIndex = state.detailTab.ordinal) {
                    Tab(
                        selected = state.detailTab == GlobalDetailTab.ACCOUNT_COMPANIES,
                        onClick = { onDetailTabSelected(GlobalDetailTab.ACCOUNT_COMPANIES) },
                        text = { Text(stringResource(Res.string.users_tab_account_companies)) },
                    )
                    Tab(
                        selected = state.detailTab == GlobalDetailTab.SUPPORT_GRANTS,
                        onClick = { onDetailTabSelected(GlobalDetailTab.SUPPORT_GRANTS) },
                        text = { Text(stringResource(Res.string.users_tab_support_grants)) },
                    )
                    Tab(
                        selected = state.detailTab == GlobalDetailTab.HISTORY,
                        onClick = { onDetailTabSelected(GlobalDetailTab.HISTORY) },
                        text = { Text(stringResource(Res.string.users_tab_history)) },
                    )
                }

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
        modifier = Modifier.fillMaxSize().padding(AmberDimens.ScreenMargin),
        verticalArrangement = Arrangement.spacedBy(AmberDimens.GapMedium),
    ) {
        if (!account.adminNote.isNullOrBlank()) {
            item(key = "admin_note") {
                Column(verticalArrangement = Arrangement.spacedBy(AmberDimens.UsersGapTiny)) {
                    Text(
                        text = stringResource(Res.string.users_field_admin_note),
                        style = MaterialTheme.typography.titleSmall,
                    )
                    Text(
                        text = account.adminNote,
                        style = MaterialTheme.typography.bodyMedium,
                    )
                }
            }
        }

        account.restriction?.let { restriction ->
            item(key = "restriction_info") {
                Column(
                    modifier =
                        Modifier
                            .fillMaxWidth()
                            .background(
                                MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.35f),
                                RoundedCornerShape(AmberCorners.Medium),
                            ).padding(AmberDimens.UsersCardPadding),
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
                            text = stringResource(Res.string.users_badge_until, it.toString()),
                            style = MaterialTheme.typography.bodySmall,
                        )
                    }
                    restriction.supportContact?.let {
                        Text(text = it, style = MaterialTheme.typography.bodySmall)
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
                Column(
                    modifier =
                        Modifier
                            .fillMaxWidth()
                            .background(
                                MaterialTheme.colorScheme.surfaceContainerLow,
                                RoundedCornerShape(AmberCorners.Medium),
                            ).padding(AmberDimens.UsersCardPadding),
                    verticalArrangement = Arrangement.spacedBy(AmberDimens.GapSmall),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = membership.companyName,
                            style = MaterialTheme.typography.titleSmall,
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
                                        MembershipDateCodec.format(membership.expiresAt),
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
                                    enabled = !isMutating,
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
        modifier = Modifier.fillMaxSize().padding(AmberDimens.ScreenMargin),
        verticalArrangement = Arrangement.spacedBy(AmberDimens.GapMedium),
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
                Column(
                    modifier =
                        Modifier
                            .fillMaxWidth()
                            .background(
                                MaterialTheme.colorScheme.surfaceContainerLow,
                                RoundedCornerShape(AmberCorners.Medium),
                            ).padding(AmberDimens.UsersCardPadding),
                    verticalArrangement = Arrangement.spacedBy(AmberDimens.UsersGapTiny),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = grant.companyName,
                            style = MaterialTheme.typography.titleSmall,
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
                                    stringResource(Res.string.users_badge_until, grant.expiresAt.toString())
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
                modifier = Modifier.fillMaxSize().padding(AmberDimens.ScreenMargin),
                verticalArrangement = Arrangement.spacedBy(AmberDimens.GapSmall),
            ) {
                items(items = state.historyEvents, key = { it.eventId }) { event ->
                    UserHistoryEventCard(event = event)
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CompanyPickerSection(
    companies: List<CompanyPickerItem>,
    companiesLoadState: CompaniesLoadState,
    selectedCompanyId: String?,
    enabled: Boolean,
    onSelect: (String) -> Unit,
    onRetry: () -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(AmberDimens.UsersGapTiny)) {
        Text(
            text = stringResource(Res.string.users_field_company),
            style = MaterialTheme.typography.labelLarge,
        )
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
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(AmberDimens.GapSmall),
                        verticalArrangement = Arrangement.spacedBy(AmberDimens.UsersGapTiny),
                    ) {
                        companies.forEach { company ->
                            FilterChip(
                                selected = company.id == selectedCompanyId,
                                onClick = { onSelect(company.id) },
                                enabled = enabled,
                                label = { Text(company.name) },
                            )
                        }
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
    val canSubmit =
        !form.isSubmitting &&
            (
                !form.includeInitialMembership ||
                    (companiesLoadState is CompaniesLoadState.Loaded && companies.isNotEmpty())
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
                    businessTimezone = null,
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
                OutlinedTextField(
                    value = dialog.untilAtInput,
                    onValueChange = { until -> onUpdateDialog { it.copy(untilAtInput = until) } },
                    label = { Text(stringResource(Res.string.users_field_freeze_until)) },
                    enabled = !dialog.isSubmitting,
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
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
    val canSubmit =
        !form.isSubmitting &&
            (form.isEdit || (companiesLoadState is CompaniesLoadState.Loaded && companies.isNotEmpty()))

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
                termEnabled = true,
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
                                        Res.string.users_hint_billing_override_requires_companies_manage,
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
                    OutlinedTextField(
                        value = form.expiresAtInput,
                        onValueChange = { exp -> onUpdateForm { it.copy(expiresAtInput = exp) } },
                        label = { Text(stringResource(Res.string.users_field_grant_expires_iso)) },
                        enabled = !form.isSubmitting,
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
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
