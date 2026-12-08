package studio.acmenra.control.feature.users.presentation.components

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
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuAnchorType
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource
import studio.acmenra.control.core.access.domain.model.AccessOrigin
import studio.acmenra.control.core.access.domain.model.GlobalPermission
import studio.acmenra.control.core.access.domain.model.RestrictionType
import studio.acmenra.control.core.access.domain.model.SupportPermission
import studio.acmenra.control.core.access.domain.model.TenantPermission
import studio.acmenra.control.core.ui.components.AmberButton
import studio.acmenra.control.core.ui.generated.resources.Res
import studio.acmenra.control.core.ui.generated.resources.ic_calendar
import studio.acmenra.control.core.ui.generated.resources.ic_check_circle
import studio.acmenra.control.core.ui.generated.resources.ic_close
import studio.acmenra.control.core.ui.generated.resources.ic_expand_more
import studio.acmenra.control.core.ui.generated.resources.ic_search
import studio.acmenra.control.core.ui.generated.resources.perm_audit_read
import studio.acmenra.control.core.ui.generated.resources.perm_devices_create
import studio.acmenra.control.core.ui.generated.resources.perm_devices_delete
import studio.acmenra.control.core.ui.generated.resources.perm_devices_read
import studio.acmenra.control.core.ui.generated.resources.perm_devices_update
import studio.acmenra.control.core.ui.generated.resources.perm_dictionaries_manage
import studio.acmenra.control.core.ui.generated.resources.perm_dictionaries_read
import studio.acmenra.control.core.ui.generated.resources.perm_events_read
import studio.acmenra.control.core.ui.generated.resources.perm_events_review
import studio.acmenra.control.core.ui.generated.resources.perm_global_companies_manage
import studio.acmenra.control.core.ui.generated.resources.perm_global_companies_monitor
import studio.acmenra.control.core.ui.generated.resources.perm_global_users_manage
import studio.acmenra.control.core.ui.generated.resources.perm_reports_export
import studio.acmenra.control.core.ui.generated.resources.perm_reports_read
import studio.acmenra.control.core.ui.generated.resources.perm_support_diagnostics
import studio.acmenra.control.core.ui.generated.resources.perm_support_restart
import studio.acmenra.control.core.ui.generated.resources.perm_support_token_rotate
import studio.acmenra.control.core.ui.generated.resources.perm_users_manage
import studio.acmenra.control.core.ui.generated.resources.perm_users_read
import studio.acmenra.control.core.ui.generated.resources.restriction_admin_blocked
import studio.acmenra.control.core.ui.generated.resources.restriction_billing_debt
import studio.acmenra.control.core.ui.generated.resources.restriction_maintenance
import studio.acmenra.control.core.ui.generated.resources.restriction_other
import studio.acmenra.control.core.ui.generated.resources.restriction_security_compromise
import studio.acmenra.control.core.ui.generated.resources.restriction_terms_violation
import studio.acmenra.control.core.ui.generated.resources.restriction_unknown
import studio.acmenra.control.core.ui.generated.resources.users_action_apply_date
import studio.acmenra.control.core.ui.generated.resources.users_action_cancel
import studio.acmenra.control.core.ui.generated.resources.users_action_pick_date
import studio.acmenra.control.core.ui.generated.resources.users_badge_frozen
import studio.acmenra.control.core.ui.generated.resources.users_badge_pending_short
import studio.acmenra.control.core.ui.generated.resources.users_badge_status_active
import studio.acmenra.control.core.ui.generated.resources.users_badge_status_expired
import studio.acmenra.control.core.ui.generated.resources.users_badge_status_suspended
import studio.acmenra.control.core.ui.generated.resources.users_date_picker_title
import studio.acmenra.control.core.ui.generated.resources.users_error_account_frozen
import studio.acmenra.control.core.ui.generated.resources.users_error_already_in_company
import studio.acmenra.control.core.ui.generated.resources.users_error_generic
import studio.acmenra.control.core.ui.generated.resources.users_error_grant_exists
import studio.acmenra.control.core.ui.generated.resources.users_error_permission_denied
import studio.acmenra.control.core.ui.generated.resources.users_error_privilege_escalation
import studio.acmenra.control.core.ui.generated.resources.users_error_rate_limited
import studio.acmenra.control.core.ui.generated.resources.users_error_self_modification
import studio.acmenra.control.core.ui.generated.resources.users_error_state_conflict
import studio.acmenra.control.core.ui.generated.resources.users_error_validation
import studio.acmenra.control.core.ui.generated.resources.users_field_email
import studio.acmenra.control.core.ui.generated.resources.users_field_expires_display
import studio.acmenra.control.core.ui.generated.resources.users_field_expires_hint
import studio.acmenra.control.core.ui.generated.resources.users_field_full_name
import studio.acmenra.control.core.ui.generated.resources.users_field_permanent_short
import studio.acmenra.control.core.ui.generated.resources.users_field_position
import studio.acmenra.control.core.ui.generated.resources.users_filter_role_admin
import studio.acmenra.control.core.ui.generated.resources.users_filter_role_custom
import studio.acmenra.control.core.ui.generated.resources.users_filter_role_observer
import studio.acmenra.control.core.ui.generated.resources.users_filter_role_operator
import studio.acmenra.control.core.ui.generated.resources.users_hint_global_perm_locked
import studio.acmenra.control.core.ui.generated.resources.users_hint_perm_locked_dependent
import studio.acmenra.control.core.ui.generated.resources.users_hint_perm_locked_grantable
import studio.acmenra.control.core.ui.generated.resources.users_hint_perm_locked_prereq
import studio.acmenra.control.core.ui.generated.resources.users_hint_perm_locked_self
import studio.acmenra.control.core.ui.generated.resources.users_hint_preset_collapsed
import studio.acmenra.control.core.ui.generated.resources.users_label_custom_preset
import studio.acmenra.control.core.ui.generated.resources.users_label_permissions
import studio.acmenra.control.core.ui.generated.resources.users_label_term_section
import studio.acmenra.control.core.ui.generated.resources.users_label_timezone
import studio.acmenra.control.core.ui.generated.resources.users_label_timezone_selected_company
import studio.acmenra.control.core.ui.generated.resources.users_origin_direct
import studio.acmenra.control.core.ui.generated.resources.users_origin_support_grant
import studio.acmenra.control.core.ui.generated.resources.users_origin_unknown
import studio.acmenra.control.core.ui.generated.resources.users_origin_vendor_global
import studio.acmenra.control.core.ui.generated.resources.users_search_label
import studio.acmenra.control.core.ui.theme.AmberCorners
import studio.acmenra.control.core.ui.theme.AmberDimens
import studio.acmenra.control.feature.users.domain.model.DerivedMembershipState
import studio.acmenra.control.feature.users.domain.model.MembershipDateCodec
import studio.acmenra.control.feature.users.domain.model.PermissionLockReason
import studio.acmenra.control.feature.users.domain.model.TenantPermissionCatalog
import studio.acmenra.control.feature.users.domain.model.TenantRolePreset
import studio.acmenra.control.feature.users.domain.model.UserHistoryEvent
import studio.acmenra.control.feature.users.domain.model.UsersErrorCode
import studio.acmenra.control.feature.users.domain.model.UsersParsedError
import studio.acmenra.control.feature.users.presentation.company.MembershipFormField
import kotlin.uuid.ExperimentalUuidApi
import kotlin.uuid.Uuid

@OptIn(ExperimentalUuidApi::class)
internal fun generateUsersIdempotencyKey(): String = Uuid.random().toString()

internal fun UsersParsedError.toStringResource(): StringResource =
    when (code) {
        UsersErrorCode.ALREADY_IN_COMPANY -> Res.string.users_error_already_in_company
        UsersErrorCode.ACCOUNT_FROZEN -> Res.string.users_error_account_frozen
        UsersErrorCode.STATE_CONFLICT -> Res.string.users_error_state_conflict
        UsersErrorCode.SUPPORT_GRANT_ALREADY_EXISTS -> Res.string.users_error_grant_exists
        UsersErrorCode.SELF_MODIFICATION_FORBIDDEN -> Res.string.users_error_self_modification
        UsersErrorCode.PRIVILEGE_ESCALATION -> Res.string.users_error_privilege_escalation
        UsersErrorCode.PERMISSION_DENIED -> Res.string.users_error_permission_denied
        UsersErrorCode.RATE_LIMITED -> Res.string.users_error_rate_limited
        UsersErrorCode.VALIDATION_ERROR,
        UsersErrorCode.IDEMPOTENCY_KEY_PAYLOAD_MISMATCH,
        UsersErrorCode.FILTER_INVALID,
        -> Res.string.users_error_validation

        else -> Res.string.users_error_generic
    }

internal fun TenantPermission.labelRes(): StringResource =
    when (this) {
        TenantPermission.EVENTS_READ -> Res.string.perm_events_read
        TenantPermission.EVENTS_REVIEW -> Res.string.perm_events_review
        TenantPermission.DEVICES_READ -> Res.string.perm_devices_read
        TenantPermission.DEVICES_CREATE -> Res.string.perm_devices_create
        TenantPermission.DEVICES_UPDATE -> Res.string.perm_devices_update
        TenantPermission.DEVICES_DELETE -> Res.string.perm_devices_delete
        TenantPermission.REPORTS_READ -> Res.string.perm_reports_read
        TenantPermission.REPORTS_EXPORT -> Res.string.perm_reports_export
        TenantPermission.DICTIONARIES_READ -> Res.string.perm_dictionaries_read
        TenantPermission.DICTIONARIES_MANAGE -> Res.string.perm_dictionaries_manage
        TenantPermission.AUDIT_READ -> Res.string.perm_audit_read
        TenantPermission.USERS_READ -> Res.string.perm_users_read
        TenantPermission.USERS_MANAGE -> Res.string.perm_users_manage
    }

internal fun GlobalPermission.labelRes(): StringResource =
    when (this) {
        GlobalPermission.COMPANIES_MONITOR -> Res.string.perm_global_companies_monitor
        GlobalPermission.COMPANIES_MANAGE -> Res.string.perm_global_companies_manage
        GlobalPermission.GLOBAL_USERS_MANAGE -> Res.string.perm_global_users_manage
    }

internal fun SupportPermission.labelRes(): StringResource =
    when (this) {
        SupportPermission.DEVICE_DIAGNOSTICS -> Res.string.perm_support_diagnostics
        SupportPermission.DEVICE_RESTART -> Res.string.perm_support_restart
        SupportPermission.TOKEN_ROTATE -> Res.string.perm_support_token_rotate
    }

internal fun AccessOrigin.labelRes(): StringResource =
    when (this) {
        AccessOrigin.DIRECT_MEMBERSHIP -> Res.string.users_origin_direct
        AccessOrigin.VENDOR_GLOBAL -> Res.string.users_origin_vendor_global
        AccessOrigin.SUPPORT_GRANT -> Res.string.users_origin_support_grant
        AccessOrigin.UNKNOWN -> Res.string.users_origin_unknown
    }

internal fun RestrictionType.labelRes(): StringResource =
    when (this) {
        RestrictionType.BILLING_DEBT -> Res.string.restriction_billing_debt
        RestrictionType.MAINTENANCE -> Res.string.restriction_maintenance
        RestrictionType.ADMIN_BLOCKED -> Res.string.restriction_admin_blocked
        RestrictionType.TERMS_VIOLATION -> Res.string.restriction_terms_violation
        RestrictionType.SECURITY_COMPROMISE -> Res.string.restriction_security_compromise
        RestrictionType.OTHER -> Res.string.restriction_other
        RestrictionType.UNKNOWN -> Res.string.restriction_unknown
    }

internal fun TenantRolePreset.labelRes(): StringResource =
    when (this) {
        TenantRolePreset.ADMINISTRATOR -> Res.string.users_filter_role_admin
        TenantRolePreset.OPERATOR -> Res.string.users_filter_role_operator
        TenantRolePreset.OBSERVER -> Res.string.users_filter_role_observer
        TenantRolePreset.CUSTOM -> Res.string.users_filter_role_custom
    }

internal fun DerivedMembershipState.labelRes(): StringResource =
    when (this) {
        DerivedMembershipState.ACTIVE -> Res.string.users_badge_status_active
        DerivedMembershipState.SUSPENDED -> Res.string.users_badge_status_suspended
        DerivedMembershipState.EXPIRED -> Res.string.users_badge_status_expired
        DerivedMembershipState.UNKNOWN -> Res.string.restriction_unknown
    }

@Composable
internal fun StatusPillBadge(
    text: String,
    containerColor: Color,
    contentColor: Color,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier =
            modifier
                .background(
                    color = containerColor,
                    shape = RoundedCornerShape(AmberCorners.ExtraSmall),
                ).padding(
                    horizontal = AmberDimens.StatusBadgePaddingHorizontal,
                    vertical = AmberDimens.StatusBadgePaddingVertical,
                ),
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall,
            color = contentColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

private data class StatusDotColors(
    val container: Color,
    val dot: Color,
    val content: Color,
)

@Composable
private fun rememberStatusColors(
    isError: Boolean = false,
    isWarning: Boolean = false,
    isSuccess: Boolean = false,
): StatusDotColors {
    val isDark = MaterialTheme.colorScheme.surface.luminance() < 0.5f
    return when {
        isError ->
            if (isDark) {
                StatusDotColors(
                    container = Color(0xFF3F2021),
                    dot = Color(0xFFF87171),
                    content = Color(0xFFFECACA),
                )
            } else {
                StatusDotColors(
                    container = Color(0xFFFCE8E6),
                    dot = Color(0xFFDC2626),
                    content = Color(0xFF7F1D1D),
                )
            }

        isWarning ->
            if (isDark) {
                StatusDotColors(
                    container = Color(0xFF3D2E18),
                    dot = Color(0xFFF59E0B),
                    content = Color(0xFFFDE68A),
                )
            } else {
                StatusDotColors(
                    container = Color(0xFFFEF3C7),
                    dot = Color(0xFFD97706),
                    content = Color(0xFF78350F),
                )
            }

        isSuccess ->
            if (isDark) {
                StatusDotColors(
                    container = Color(0xFF1E3A2A),
                    dot = Color(0xFF4ADE80),
                    content = Color(0xFFA7F3D0),
                )
            } else {
                StatusDotColors(
                    container = Color(0xFFDFF4E6),
                    dot = Color(0xFF16A34A),
                    content = Color(0xFF14532D),
                )
            }

        else ->
            StatusDotColors(
                container = MaterialTheme.colorScheme.surfaceContainerHighest,
                dot = MaterialTheme.colorScheme.onSurfaceVariant,
                content = MaterialTheme.colorScheme.onSurfaceVariant,
            )
    }
}

@Composable
internal fun StatusDotPillBadge(
    text: String,
    dotColor: Color,
    containerColor: Color,
    contentColor: Color,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier =
            modifier
                .background(
                    color = containerColor,
                    shape = RoundedCornerShape(50),
                ).padding(horizontal = 10.dp, vertical = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier =
                Modifier
                    .size(6.dp)
                    .background(color = dotColor, shape = CircleShape),
        )
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall,
            color = contentColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun MemberStatusBadges(
    effectiveState: DerivedMembershipState,
    isAccountFrozen: Boolean,
    isPendingFirstLogin: Boolean,
    modifier: Modifier = Modifier,
    horizontalAlignment: Alignment.Horizontal = Alignment.Start,
) {
    FlowRow(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(6.dp, horizontalAlignment),
        verticalArrangement = Arrangement.spacedBy(AmberDimens.UsersGapTiny),
    ) {
        when {
            isAccountFrozen -> {
                val frozenColors = rememberStatusColors(isError = true)
                StatusDotPillBadge(
                    text = stringResource(Res.string.users_badge_frozen),
                    dotColor = frozenColors.dot,
                    containerColor = frozenColors.container,
                    contentColor = frozenColors.content,
                )
                if (effectiveState != DerivedMembershipState.ACTIVE) {
                    Box(
                        modifier =
                            Modifier
                                .background(
                                    color = MaterialTheme.colorScheme.surfaceContainerHighest,
                                    shape = RoundedCornerShape(50),
                                ).padding(horizontal = 10.dp, vertical = 4.dp),
                    ) {
                        Text(
                            text = stringResource(effectiveState.labelRes()),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                } else if (isPendingFirstLogin) {
                    Box(
                        modifier =
                            Modifier
                                .background(
                                    color = MaterialTheme.colorScheme.surfaceContainerHighest,
                                    shape = RoundedCornerShape(50),
                                ).padding(horizontal = 10.dp, vertical = 4.dp),
                    ) {
                        Text(
                            text = stringResource(Res.string.users_badge_pending_short),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }

            effectiveState == DerivedMembershipState.SUSPENDED -> {
                val suspendedColors = rememberStatusColors(isError = true)
                StatusDotPillBadge(
                    text = stringResource(DerivedMembershipState.SUSPENDED.labelRes()),
                    dotColor = suspendedColors.dot,
                    containerColor = suspendedColors.container,
                    contentColor = suspendedColors.content,
                )
            }

            effectiveState == DerivedMembershipState.EXPIRED -> {
                val expiredColors = rememberStatusColors()
                StatusDotPillBadge(
                    text = stringResource(DerivedMembershipState.EXPIRED.labelRes()),
                    dotColor = expiredColors.dot,
                    containerColor = expiredColors.container,
                    contentColor = expiredColors.content,
                )
            }

            isPendingFirstLogin -> {
                val pendingColors = rememberStatusColors(isWarning = true)
                StatusDotPillBadge(
                    text = stringResource(Res.string.users_badge_pending_short),
                    dotColor = pendingColors.dot,
                    containerColor = pendingColors.container,
                    contentColor = pendingColors.content,
                )
            }

            else -> {
                val activeColors = rememberStatusColors(isSuccess = true)
                StatusDotPillBadge(
                    text = stringResource(DerivedMembershipState.ACTIVE.labelRes()),
                    dotColor = activeColors.dot,
                    containerColor = activeColors.container,
                    contentColor = activeColors.content,
                )
            }
        }
    }
}

@Composable
internal fun MembershipStateBadge(
    state: DerivedMembershipState,
    modifier: Modifier = Modifier,
) {
    val colors =
        when (state) {
            DerivedMembershipState.ACTIVE -> rememberStatusColors(isSuccess = true)
            DerivedMembershipState.SUSPENDED -> rememberStatusColors(isError = true)
            DerivedMembershipState.EXPIRED -> rememberStatusColors(isWarning = true)
            DerivedMembershipState.UNKNOWN -> rememberStatusColors()
        }
    StatusDotPillBadge(
        text = stringResource(state.labelRes()),
        dotColor = colors.dot,
        containerColor = colors.container,
        contentColor = colors.content,
        modifier = modifier,
    )
}

@Composable
internal fun PermissionTagChip(
    text: String,
    isLarge: Boolean = false,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(AmberCorners.Small),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(AmberDimens.OutlinedBorderWidth, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Text(
            text = text,
            style = if (isLarge) MaterialTheme.typography.bodyMedium else MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier =
                Modifier.padding(
                    horizontal = if (isLarge) 12.dp else 8.dp,
                    vertical = if (isLarge) 6.dp else 4.dp,
                ),
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun AccountStatusBadges(
    isFrozen: Boolean,
    isPendingFirstLogin: Boolean,
    modifier: Modifier = Modifier,
    horizontalAlignment: Alignment.Horizontal = Alignment.Start,
) {
    FlowRow(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(6.dp, horizontalAlignment),
        verticalArrangement = Arrangement.spacedBy(AmberDimens.UsersGapTiny),
    ) {
        when {
            isFrozen -> {
                val frozenColors = rememberStatusColors(isError = true)
                StatusDotPillBadge(
                    text = stringResource(Res.string.users_badge_frozen),
                    dotColor = frozenColors.dot,
                    containerColor = frozenColors.container,
                    contentColor = frozenColors.content,
                )
            }

            isPendingFirstLogin -> {
                val pendingColors = rememberStatusColors(isWarning = true)
                StatusDotPillBadge(
                    text = stringResource(Res.string.users_badge_pending_short),
                    dotColor = pendingColors.dot,
                    containerColor = pendingColors.container,
                    contentColor = pendingColors.content,
                )
            }

            else -> {
                val activeColors = rememberStatusColors(isSuccess = true)
                StatusDotPillBadge(
                    text = stringResource(DerivedMembershipState.ACTIVE.labelRes()),
                    dotColor = activeColors.dot,
                    containerColor = activeColors.container,
                    contentColor = activeColors.content,
                )
            }
        }
    }
}

@Composable
internal fun UsersSearchFilterField(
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

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun <T> EventsStyleFilterDropdown(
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

@Composable
internal fun UsersTableHeaderShell(
    modifier: Modifier = Modifier,
    content: @Composable RowScope.() -> Unit,
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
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
            content = content,
        )
    }
}

@Composable
internal fun UsersTableRowShell(
    isSelected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable RowScope.() -> Unit,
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
            modifier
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
            content = content,
        )
    }
}

@Composable
internal fun <T> DetailSegmentedPillBar(
    items: List<Pair<T, StringResource>>,
    selected: T,
    onSelect: (T) -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(50),
        color = MaterialTheme.colorScheme.surfaceContainer,
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(AmberDimens.UsersGapTiny),
            horizontalArrangement = Arrangement.spacedBy(AmberDimens.UsersGapTiny),
        ) {
            items.forEach { (tab, labelRes) ->
                val isSelected = tab == selected
                Surface(
                    modifier =
                        Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(50))
                            .clickable { onSelect(tab) },
                    shape = RoundedCornerShape(50),
                    color =
                        if (isSelected) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.surfaceContainer
                        },
                ) {
                    Text(
                        text = stringResource(labelRes),
                        style = MaterialTheme.typography.labelLarge,
                        color =
                            if (isSelected) {
                                MaterialTheme.colorScheme.onPrimary
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            },
                        textAlign = TextAlign.Center,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier =
                            Modifier.padding(
                                vertical = AmberDimens.GapSmall,
                                horizontal = AmberDimens.UsersGapTiny,
                            ),
                    )
                }
            }
        }
    }
}

internal fun formatShortInstantDate(instant: kotlin.time.Instant): String =
    MembershipDateCodec.formatDisplay(instant.toLocalDateTime(TimeZone.UTC).date)

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun TenantPermissionMatrixEditor(
    selectedPermissions: Set<TenantPermission>,
    grantablePermissions: Set<TenantPermission>,
    enabled: Boolean,
    isSelf: Boolean = false,
    lockedExistingPermissions: Set<TenantPermission> = selectedPermissions - grantablePermissions,
    onApplyPreset: (TenantRolePreset) -> Unit,
    onTogglePermission: (TenantPermission, Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    val currentPreset =
        TenantPermissionCatalog.resolveEditorPreset(
            permissions = selectedPermissions,
            grantablePermissions = grantablePermissions,
            lockedExistingPermissions = lockedExistingPermissions,
        )
    val availablePresets = TenantPermissionCatalog.availablePresets(grantablePermissions)
    val hasLockedOutsideGrantable =
        lockedExistingPermissions.isNotEmpty() ||
            grantablePermissions.size < TenantPermission.entries.size

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(AmberDimens.GapSmall),
    ) {
        Text(
            text = stringResource(Res.string.users_label_permissions),
            style = MaterialTheme.typography.titleMedium,
        )

        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(AmberDimens.GapSmall),
            verticalArrangement = Arrangement.spacedBy(AmberDimens.UsersGapTiny),
        ) {
            listOf(
                TenantRolePreset.ADMINISTRATOR,
                TenantRolePreset.OPERATOR,
                TenantRolePreset.OBSERVER,
            ).forEach { preset ->
                val isSelected = currentPreset == preset
                val chipEnabled = enabled && !isSelf && preset in availablePresets
                FilterChip(
                    selected = isSelected,
                    onClick = { onApplyPreset(preset) },
                    enabled = chipEnabled,
                    leadingIcon =
                        if (isSelected) {
                            {
                                Icon(
                                    painter = painterResource(Res.drawable.ic_check_circle),
                                    contentDescription = null,
                                    modifier = Modifier.size(FilterChipDefaults.IconSize),
                                )
                            }
                        } else {
                            null
                        },
                    label = { Text(text = stringResource(preset.labelRes())) },
                )
            }
            if (currentPreset == TenantRolePreset.CUSTOM) {
                StatusPillBadge(
                    text = stringResource(Res.string.users_label_custom_preset),
                    containerColor = MaterialTheme.colorScheme.secondaryContainer,
                    contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                    modifier = Modifier.align(Alignment.CenterVertically),
                )
            }
        }

        when {
            isSelf -> {
                Text(
                    text = stringResource(Res.string.users_hint_perm_locked_self),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.primary,
                )
            }

            !isSelf && availablePresets.size < 3 -> {
                Text(
                    text = stringResource(Res.string.users_hint_preset_collapsed),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }

        if (!isSelf && hasLockedOutsideGrantable) {
            Text(
                text = stringResource(Res.string.users_hint_perm_locked_grantable),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }

        BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
            val allPermissions = TenantPermission.entries
            val isTwoColumns = maxWidth >= AmberDimens.UsersPermissionTwoColMinWidth
            if (isTwoColumns) {
                val leftColumn = allPermissions.take(7)
                val rightColumn = allPermissions.drop(7)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(AmberDimens.GapMedium),
                    verticalAlignment = Alignment.Top,
                ) {
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(AmberDimens.UsersGapTiny),
                    ) {
                        leftColumn.forEach { permission ->
                            PermissionSwitchRow(
                                permission = permission,
                                selectedPermissions = selectedPermissions,
                                grantablePermissions = grantablePermissions,
                                enabled = enabled,
                                isSelf = isSelf,
                                onTogglePermission = onTogglePermission,
                            )
                        }
                    }
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(AmberDimens.UsersGapTiny),
                    ) {
                        rightColumn.forEach { permission ->
                            PermissionSwitchRow(
                                permission = permission,
                                selectedPermissions = selectedPermissions,
                                grantablePermissions = grantablePermissions,
                                enabled = enabled,
                                isSelf = isSelf,
                                onTogglePermission = onTogglePermission,
                            )
                        }
                    }
                }
            } else {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(AmberDimens.UsersGapTiny),
                ) {
                    allPermissions.forEach { permission ->
                        PermissionSwitchRow(
                            permission = permission,
                            selectedPermissions = selectedPermissions,
                            grantablePermissions = grantablePermissions,
                            enabled = enabled,
                            isSelf = isSelf,
                            onTogglePermission = onTogglePermission,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun PermissionSwitchRow(
    permission: TenantPermission,
    selectedPermissions: Set<TenantPermission>,
    grantablePermissions: Set<TenantPermission>,
    enabled: Boolean,
    isSelf: Boolean,
    onTogglePermission: (TenantPermission, Boolean) -> Unit,
) {
    val checked = permission in selectedPermissions
    val lockReason =
        TenantPermissionCatalog.lockReason(
            permission = permission,
            current = selectedPermissions,
            grantablePermissions = grantablePermissions,
            isSelf = isSelf,
        )
    val canToggle = enabled && lockReason == PermissionLockReason.NONE
    val rowHintRes =
        when (lockReason) {
            PermissionLockReason.MISSING_PREREQUISITE -> Res.string.users_hint_perm_locked_prereq
            PermissionLockReason.REQUIRED_BY_LOCKED_PERMISSION -> Res.string.users_hint_perm_locked_dependent
            PermissionLockReason.NONE,
            PermissionLockReason.SELF_EDIT,
            PermissionLockReason.OUTSIDE_GRANTABLE,
            -> null
        }

    Row(
        modifier =
            Modifier
                .fillMaxWidth()
                .clickable(enabled = canToggle) { onTogglePermission(permission, !checked) }
                .padding(vertical = AmberDimens.UsersGapTiny),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(AmberDimens.GapSmall),
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = stringResource(permission.labelRes()),
                style = MaterialTheme.typography.bodyMedium,
                color =
                    if (canToggle || checked) {
                        MaterialTheme.colorScheme.onSurface
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    },
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            if (rowHintRes != null) {
                Text(
                    text = stringResource(rowHintRes),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        Switch(
            checked = checked,
            onCheckedChange = { newValue -> onTogglePermission(permission, newValue) },
            enabled = canToggle,
            thumbContent =
                if (checked) {
                    {
                        Icon(
                            painter = painterResource(Res.drawable.ic_check_circle),
                            contentDescription = null,
                            modifier = Modifier.size(SwitchDefaults.IconSize),
                        )
                    }
                } else {
                    null
                },
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun MembershipDatePickerDialog(
    initialDate: LocalDate?,
    businessTimezone: String,
    onDismiss: () -> Unit,
    onDateSelected: (LocalDate) -> Unit,
) {
    val defaultDate = initialDate ?: MembershipDateCodec.todayIn(businessTimezone)
    val pickerState =
        rememberDatePickerState(
            initialSelectedDateMillis = MembershipDateCodec.toUtcEpochMillis(defaultDate),
        )
    DatePickerDialog(
        onDismissRequest = onDismiss,
        confirmButton = {
            AmberButton(
                text = stringResource(Res.string.users_action_apply_date),
                onClick = {
                    val picked = pickerState.selectedDateMillis?.let(MembershipDateCodec::fromUtcEpochMillis)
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
                Text(stringResource(Res.string.users_action_cancel))
            }
        },
    ) {
        DatePicker(
            state = pickerState,
            showModeToggle = false,
            title = {
                Text(
                    text = stringResource(Res.string.users_date_picker_title),
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.padding(start = AmberDimens.CardPadding, top = AmberDimens.GapMedium),
                )
            },
        )
    }
}

@Composable
internal fun MembershipFormFields(
    email: String?,
    emailEnabled: Boolean,
    emailErrorRes: StringResource?,
    onEmailChanged: ((String) -> Unit)?,
    fullName: String,
    fullNameErrorRes: StringResource?,
    onFullNameChanged: (String) -> Unit,
    position: String,
    onPositionChanged: (String) -> Unit,
    isPermanent: Boolean,
    expiresAtInput: String,
    expiresAtErrorRes: StringResource?,
    termEnabled: Boolean,
    businessTimezone: String?,
    onPermanentChanged: (Boolean) -> Unit,
    onExpiresAtChanged: (String) -> Unit,
    onFieldBlur: (MembershipFormField) -> Unit,
    enabled: Boolean,
    modifier: Modifier = Modifier,
) {
    var showDatePicker by remember { mutableStateOf(false) }
    var emailFocused by remember { mutableStateOf(false) }
    var fullNameFocused by remember { mutableStateOf(false) }
    var expiresFocused by remember { mutableStateOf(false) }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(AmberDimens.GapSmall),
    ) {
        if (email != null && onEmailChanged != null) {
            OutlinedTextField(
                value = email,
                onValueChange = onEmailChanged,
                label = { Text(stringResource(Res.string.users_field_email)) },
                enabled = enabled && emailEnabled,
                isError = emailErrorRes != null,
                supportingText =
                    emailErrorRes?.let { err ->
                        { Text(text = stringResource(err)) }
                    },
                singleLine = true,
                shape = RoundedCornerShape(AmberCorners.Medium),
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .onFocusChanged { focusState ->
                            if (emailFocused && !focusState.isFocused) {
                                onFieldBlur(MembershipFormField.EMAIL)
                            }
                            emailFocused = focusState.isFocused
                        },
            )
        }

        OutlinedTextField(
            value = fullName,
            onValueChange = onFullNameChanged,
            label = { Text(stringResource(Res.string.users_field_full_name)) },
            enabled = enabled,
            isError = fullNameErrorRes != null,
            supportingText =
                fullNameErrorRes?.let { err ->
                    { Text(text = stringResource(err)) }
                },
            singleLine = true,
            shape = RoundedCornerShape(AmberCorners.Medium),
            modifier =
                Modifier
                    .fillMaxWidth()
                    .onFocusChanged { focusState ->
                        if (fullNameFocused && !focusState.isFocused) {
                            onFieldBlur(MembershipFormField.FULL_NAME)
                        }
                        fullNameFocused = focusState.isFocused
                    },
        )

        OutlinedTextField(
            value = position,
            onValueChange = onPositionChanged,
            label = { Text(stringResource(Res.string.users_field_position)) },
            enabled = enabled,
            singleLine = true,
            shape = RoundedCornerShape(AmberCorners.Medium),
            modifier = Modifier.fillMaxWidth(),
        )

        Column(verticalArrangement = Arrangement.spacedBy(AmberDimens.UsersGapTiny)) {
            Text(
                text = stringResource(Res.string.users_label_term_section),
                style = MaterialTheme.typography.titleSmall,
            )
            Text(
                text =
                    if (!businessTimezone.isNullOrBlank()) {
                        stringResource(Res.string.users_label_timezone, businessTimezone)
                    } else {
                        stringResource(Res.string.users_label_timezone_selected_company)
                    },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Row(
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .clickable(enabled = enabled && termEnabled) { onPermanentChanged(!isPermanent) },
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = stringResource(Res.string.users_field_permanent_short),
                    style = MaterialTheme.typography.bodyMedium,
                )
                Switch(
                    checked = isPermanent,
                    onCheckedChange = onPermanentChanged,
                    enabled = enabled && termEnabled,
                    thumbContent =
                        if (isPermanent) {
                            {
                                Icon(
                                    painter = painterResource(Res.drawable.ic_check_circle),
                                    contentDescription = null,
                                    modifier = Modifier.size(SwitchDefaults.IconSize),
                                )
                            }
                        } else {
                            null
                        },
                )
            }

            if (!isPermanent) {
                OutlinedTextField(
                    value = expiresAtInput,
                    onValueChange = onExpiresAtChanged,
                    label = { Text(stringResource(Res.string.users_field_expires_display)) },
                    placeholder = { Text(stringResource(Res.string.users_field_expires_hint)) },
                    enabled = enabled && termEnabled,
                    isError = expiresAtErrorRes != null,
                    supportingText =
                        expiresAtErrorRes?.let { err ->
                            { Text(text = stringResource(err)) }
                        },
                    trailingIcon = {
                        IconButton(
                            onClick = { showDatePicker = true },
                            enabled = enabled && termEnabled,
                        ) {
                            Icon(
                                painter = painterResource(Res.drawable.ic_calendar),
                                contentDescription = stringResource(Res.string.users_action_pick_date),
                                modifier = Modifier.size(AmberDimens.ListIcon),
                            )
                        }
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(AmberCorners.Medium),
                    modifier =
                        Modifier
                            .fillMaxWidth()
                            .onFocusChanged { focusState ->
                                if (expiresFocused && !focusState.isFocused) {
                                    onFieldBlur(MembershipFormField.EXPIRES_AT)
                                }
                                expiresFocused = focusState.isFocused
                            },
                )
            }
        }
    }

    if (showDatePicker) {
        MembershipDatePickerDialog(
            initialDate = MembershipDateCodec.parseOrNull(expiresAtInput),
            businessTimezone = businessTimezone?.takeIf { it.isNotBlank() } ?: "UTC",
            onDismiss = { showDatePicker = false },
            onDateSelected = { pickedDate ->
                showDatePicker = false
                onExpiresAtChanged(MembershipDateCodec.formatDisplay(pickedDate))
            },
        )
    }
}

@Composable
internal fun AdaptiveMembershipDialogContainer(
    title: String,
    subtitle: String?,
    onDismiss: () -> Unit,
    dismissEnabled: Boolean,
    footerStart: (@Composable RowScope.() -> Unit)? = null,
    footerEnd: @Composable RowScope.() -> Unit,
    leftColumn: @Composable ColumnScope.() -> Unit,
    rightColumn: @Composable ColumnScope.() -> Unit,
) {
    Dialog(
        onDismissRequest = { if (dismissEnabled) onDismiss() },
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        BoxWithConstraints(
            modifier = Modifier.fillMaxSize().padding(AmberDimens.ScreenMargin),
            contentAlignment = Alignment.Center,
        ) {
            val isWide = maxWidth >= AmberDimens.TabletBreakpoint
            val surfaceModifier =
                if (isWide) {
                    Modifier
                        .widthIn(
                            min = AmberDimens.UsersEditorDialogMinWidth,
                            max = AmberDimens.UsersEditorDialogMaxWidth,
                        ).heightIn(max = maxHeight * 0.92f)
                } else {
                    Modifier
                        .fillMaxWidth(0.96f)
                        .heightIn(max = maxHeight * 0.94f)
                }

            Surface(
                modifier = surfaceModifier,
                shape = RoundedCornerShape(AmberCorners.ExtraLarge),
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                contentColor = MaterialTheme.colorScheme.onSurface,
                tonalElevation = 6.dp,
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    // Header
                    Box(
                        modifier =
                            Modifier
                                .fillMaxWidth()
                                .padding(
                                    start = AmberDimens.CardPadding,
                                    end = AmberDimens.GapSmall,
                                    top = AmberDimens.GapMedium,
                                    bottom = AmberDimens.GapSmall,
                                ),
                    ) {
                        Column(
                            modifier = Modifier.align(Alignment.Center).padding(horizontal = 40.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            Text(
                                text = title,
                                style = MaterialTheme.typography.headlineSmall,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            if (!subtitle.isNullOrBlank()) {
                                Text(
                                    text = subtitle,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                        IconButton(
                            onClick = onDismiss,
                            enabled = dismissEnabled,
                            modifier = Modifier.align(Alignment.CenterEnd),
                        ) {
                            Icon(
                                painter = painterResource(Res.drawable.ic_close),
                                contentDescription = stringResource(Res.string.users_action_cancel),
                                modifier = Modifier.size(AmberDimens.ListIcon),
                            )
                        }
                    }

                    // Body
                    if (isWide) {
                        Row(
                            modifier =
                                Modifier
                                    .weight(1f, fill = false)
                                    .fillMaxWidth()
                                    .padding(horizontal = AmberDimens.CardPadding),
                            horizontalArrangement = Arrangement.spacedBy(AmberDimens.CardPadding),
                            verticalAlignment = Alignment.Top,
                        ) {
                            Column(
                                modifier =
                                    Modifier
                                        .width(AmberDimens.UsersEditorLeftColumnWidth)
                                        .verticalScroll(rememberScrollState())
                                        .padding(vertical = AmberDimens.GapSmall),
                                verticalArrangement = Arrangement.spacedBy(AmberDimens.GapSmall),
                                content = leftColumn,
                            )
                            Column(
                                modifier =
                                    Modifier
                                        .weight(1f)
                                        .verticalScroll(rememberScrollState())
                                        .padding(vertical = AmberDimens.GapSmall),
                                verticalArrangement = Arrangement.spacedBy(AmberDimens.GapSmall),
                                content = rightColumn,
                            )
                        }
                    } else {
                        Column(
                            modifier =
                                Modifier
                                    .weight(1f, fill = false)
                                    .fillMaxWidth()
                                    .verticalScroll(rememberScrollState())
                                    .padding(horizontal = AmberDimens.CardPadding, vertical = AmberDimens.GapSmall),
                            verticalArrangement = Arrangement.spacedBy(AmberDimens.GapMedium),
                        ) {
                            leftColumn()
                            HorizontalDivider()
                            rightColumn()
                        }
                    }

                    HorizontalDivider(modifier = Modifier.padding(top = AmberDimens.GapSmall))

                    // Footer
                    Row(
                        modifier =
                            Modifier
                                .fillMaxWidth()
                                .padding(horizontal = AmberDimens.CardPadding, vertical = AmberDimens.GapMedium),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(AmberDimens.GapSmall),
                        ) {
                            footerStart?.invoke(this)
                        }
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(AmberDimens.GapSmall),
                            content = footerEnd,
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun GlobalPermissionCheckboxGroup(
    selectedPermissions: Set<GlobalPermission>,
    enabled: Boolean,
    isSelf: Boolean,
    actorGlobalPermissions: Set<GlobalPermission> = GlobalPermission.entries.toSet(),
    onToggle: (GlobalPermission, Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(AmberDimens.UsersGapTiny),
    ) {
        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(AmberDimens.GapSmall),
            verticalArrangement = Arrangement.spacedBy(AmberDimens.UsersGapTiny),
        ) {
            GlobalPermission.entries.forEach { permission ->
                val checked = permission in selectedPermissions
                val blockSelfDemote = isSelf && permission == GlobalPermission.GLOBAL_USERS_MANAGE && checked
                val outsideActor = permission !in actorGlobalPermissions
                val itemEnabled = enabled && !blockSelfDemote && !outsideActor
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier =
                        Modifier.clickable(enabled = itemEnabled) {
                            onToggle(permission, !checked)
                        },
                ) {
                    Checkbox(
                        checked = checked,
                        onCheckedChange = { newVal -> onToggle(permission, newVal) },
                        enabled = itemEnabled,
                    )
                    Text(
                        text = stringResource(permission.labelRes()),
                        style = MaterialTheme.typography.bodyMedium,
                        color =
                            if (itemEnabled || checked) {
                                MaterialTheme.colorScheme.onSurface
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            },
                    )
                }
            }
        }
        if (!isSelf && actorGlobalPermissions.size < GlobalPermission.entries.size) {
            Text(
                text = stringResource(Res.string.users_hint_global_perm_locked),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
internal fun UserHistoryEventCard(
    event: UserHistoryEvent,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier =
            modifier
                .fillMaxWidth()
                .background(
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    shape = RoundedCornerShape(AmberCorners.Medium),
                ).padding(AmberDimens.UsersCardPadding),
        verticalArrangement = Arrangement.spacedBy(AmberDimens.UsersGapTiny),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = event.action,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.primary,
            )
            Text(
                text = event.occurredAt?.toString().orEmpty(),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Text(
            text = event.summary,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurface,
        )
        if (!event.actorEmail.isNullOrBlank()) {
            Text(
                text = event.actorEmail,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}
