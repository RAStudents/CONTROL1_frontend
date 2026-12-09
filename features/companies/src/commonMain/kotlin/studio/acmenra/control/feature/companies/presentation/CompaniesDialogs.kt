package studio.acmenra.control.feature.companies.presentation

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuAnchorType
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource
import studio.acmenra.control.core.access.domain.model.RestrictionType
import studio.acmenra.control.core.ui.components.AmberButton
import studio.acmenra.control.core.ui.components.AmberDatePickerDialog
import studio.acmenra.control.core.ui.generated.resources.Res
import studio.acmenra.control.core.ui.generated.resources.companies_action_cancel
import studio.acmenra.control.core.ui.generated.resources.companies_action_close
import studio.acmenra.control.core.ui.generated.resources.companies_action_create
import studio.acmenra.control.core.ui.generated.resources.companies_action_freeze
import studio.acmenra.control.core.ui.generated.resources.companies_action_save
import studio.acmenra.control.core.ui.generated.resources.companies_action_unfreeze
import studio.acmenra.control.core.ui.generated.resources.companies_dialog_create_title
import studio.acmenra.control.core.ui.generated.resources.companies_dialog_edit_title
import studio.acmenra.control.core.ui.generated.resources.companies_dialog_freeze_title
import studio.acmenra.control.core.ui.generated.resources.companies_dialog_unfreeze_body
import studio.acmenra.control.core.ui.generated.resources.companies_dialog_unfreeze_title
import studio.acmenra.control.core.ui.generated.resources.companies_field_active
import studio.acmenra.control.core.ui.generated.resources.companies_field_expires_at
import studio.acmenra.control.core.ui.generated.resources.companies_field_expires_hint
import studio.acmenra.control.core.ui.generated.resources.companies_field_freeze_cause
import studio.acmenra.control.core.ui.generated.resources.companies_field_freeze_contact
import studio.acmenra.control.core.ui.generated.resources.companies_field_freeze_reason
import studio.acmenra.control.core.ui.generated.resources.companies_field_freeze_until
import studio.acmenra.control.core.ui.generated.resources.companies_field_max_employees
import studio.acmenra.control.core.ui.generated.resources.companies_field_max_employees_supporting
import studio.acmenra.control.core.ui.generated.resources.companies_field_name
import studio.acmenra.control.core.ui.generated.resources.companies_field_permanent
import studio.acmenra.control.core.ui.generated.resources.companies_field_responsible_email
import studio.acmenra.control.core.ui.generated.resources.companies_field_responsible_full_name
import studio.acmenra.control.core.ui.generated.resources.companies_field_responsible_position
import studio.acmenra.control.core.ui.generated.resources.companies_field_timezone
import studio.acmenra.control.core.ui.generated.resources.companies_field_timezone_empty
import studio.acmenra.control.core.ui.generated.resources.companies_field_timezone_search
import studio.acmenra.control.core.ui.generated.resources.companies_hint_unfreeze_requires_extend
import studio.acmenra.control.core.ui.generated.resources.ic_add
import studio.acmenra.control.core.ui.generated.resources.ic_badge
import studio.acmenra.control.core.ui.generated.resources.ic_calendar
import studio.acmenra.control.core.ui.generated.resources.ic_check
import studio.acmenra.control.core.ui.generated.resources.ic_close
import studio.acmenra.control.core.ui.generated.resources.ic_company
import studio.acmenra.control.core.ui.generated.resources.ic_event_person
import studio.acmenra.control.core.ui.generated.resources.ic_language
import studio.acmenra.control.core.ui.generated.resources.ic_mail
import studio.acmenra.control.core.ui.generated.resources.ic_search
import studio.acmenra.control.core.ui.generated.resources.restriction_admin_blocked
import studio.acmenra.control.core.ui.generated.resources.restriction_billing_debt
import studio.acmenra.control.core.ui.generated.resources.restriction_maintenance
import studio.acmenra.control.core.ui.generated.resources.restriction_other
import studio.acmenra.control.core.ui.generated.resources.restriction_security_compromise
import studio.acmenra.control.core.ui.generated.resources.restriction_terms_violation
import studio.acmenra.control.core.ui.generated.resources.restriction_unknown
import studio.acmenra.control.core.ui.generated.resources.users_action_apply_date
import studio.acmenra.control.core.ui.generated.resources.users_action_pick_date
import studio.acmenra.control.core.ui.generated.resources.users_date_picker_title
import studio.acmenra.control.core.ui.theme.AmberCorners
import studio.acmenra.control.core.ui.theme.AmberDimens
import studio.acmenra.control.core.ui.time.CalendarDateCodec
import studio.acmenra.control.core.ui.time.TimezoneCatalog
import studio.acmenra.control.core.ui.time.TimezoneOption
import kotlin.time.Instant

@Composable
internal fun CreateCompanyDialog(
    state: CreateCompanyDialogState,
    onUpdate: ((CreateCompanyDialogState) -> CreateCompanyDialogState) -> Unit,
    onFieldBlur: (CreateCompanyField) -> Unit,
    onDismiss: () -> Unit,
    onSubmit: () -> Unit,
) {
    val timezoneOptions =
        remember(state.referenceNow) {
            TimezoneCatalog.allOptions(state.referenceNow)
        }

    CompanyModalContainer(
        title = stringResource(Res.string.companies_dialog_create_title),
        subtitle = null,
        dismissEnabled = !state.isSubmitting,
        onDismiss = onDismiss,
        footer = {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Button(
                    onClick = onSubmit,
                    enabled = !state.isSubmitting,
                    shape = CircleShape,
                    modifier = Modifier.height(AmberDimens.EventsCompactButtonHeight),
                    contentPadding =
                        PaddingValues(
                            horizontal = AmberDimens.GapMedium,
                            vertical = AmberDimens.UsersGapTiny,
                        ),
                ) {
                    if (state.isSubmitting) {
                        androidx.compose.material3.CircularProgressIndicator(
                            modifier = Modifier.size(AmberDimens.ButtonLoadingIndicatorSize),
                            color = MaterialTheme.colorScheme.onPrimary,
                        )
                    } else {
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
    ) {
        FocusTrackedTextField(
            value = state.name,
            onValueChange = { value -> onUpdate { it.copy(name = value) } },
            onBlur = { onFieldBlur(CreateCompanyField.NAME) },
            label = stringResource(Res.string.companies_field_name),
            leadingIconRes = Res.drawable.ic_company,
            leadingIconTint = MaterialTheme.colorScheme.primary,
            enabled = !state.isSubmitting,
            errorRes = state.nameErrorRes,
        )

        TimezonePickerField(
            selectedTimezone = state.businessTimezone,
            options = timezoneOptions,
            referenceNow = state.referenceNow,
            enabled = !state.isSubmitting,
            errorRes = state.timezoneErrorRes,
            onSelected = { tz -> onUpdate { it.copy(businessTimezone = tz) } },
            onBlur = { onFieldBlur(CreateCompanyField.TIMEZONE) },
        )

        FocusTrackedTextField(
            value = state.responsibleEmail,
            onValueChange = { value -> onUpdate { it.copy(responsibleEmail = value) } },
            onBlur = { onFieldBlur(CreateCompanyField.EMAIL) },
            label = stringResource(Res.string.companies_field_responsible_email),
            leadingIconRes = Res.drawable.ic_mail,
            enabled = !state.isSubmitting,
            errorRes = state.emailErrorRes,
            keyboardType = KeyboardType.Email,
        )

        FocusTrackedTextField(
            value = state.responsibleFullName,
            onValueChange = { value -> onUpdate { it.copy(responsibleFullName = value) } },
            onBlur = { onFieldBlur(CreateCompanyField.FULL_NAME) },
            label = stringResource(Res.string.companies_field_responsible_full_name),
            leadingIconRes = Res.drawable.ic_event_person,
            enabled = !state.isSubmitting,
            errorRes = state.fullNameErrorRes,
        )

        FocusTrackedTextField(
            value = state.responsiblePosition,
            onValueChange = { value -> onUpdate { it.copy(responsiblePosition = value) } },
            onBlur = {},
            label = stringResource(Res.string.companies_field_responsible_position),
            leadingIconRes = Res.drawable.ic_badge,
            enabled = !state.isSubmitting,
            errorRes = null,
        )

        FocusTrackedTextField(
            value = state.maxEmployeesInput,
            onValueChange = { value -> onUpdate { it.copy(maxEmployeesInput = value) } },
            onBlur = { onFieldBlur(CreateCompanyField.MAX_EMPLOYEES) },
            label = stringResource(Res.string.companies_field_max_employees),
            leadingIconRes = Res.drawable.ic_event_person,
            enabled = !state.isSubmitting,
            errorRes = state.maxEmployeesErrorRes,
            supportingHint = stringResource(Res.string.companies_field_max_employees_supporting),
            keyboardType = KeyboardType.Number,
        )

        TermAndExpirySection(
            isPermanent = state.isPermanent,
            expiresAtInput = state.expiresAtInput,
            expiresAtErrorRes = state.expiresAtErrorRes,
            businessTimezone = state.businessTimezone,
            enabled = !state.isSubmitting,
            onPermanentChanged = { permanent ->
                onUpdate {
                    it.copy(
                        isPermanent = permanent,
                        expiresAtInput = if (permanent) "" else it.expiresAtInput,
                    )
                }
            },
            onExpiresAtChanged = { date -> onUpdate { it.copy(expiresAtInput = date) } },
            onExpiresAtBlur = { onFieldBlur(CreateCompanyField.EXPIRES_AT) },
        )

        DialogFormErrorText(errorRes = state.formErrorRes, errorRaw = state.formErrorRaw)
    }
}

@Composable
internal fun EditCompanyDialog(
    state: EditCompanyDialogState,
    onUpdate: ((EditCompanyDialogState) -> EditCompanyDialogState) -> Unit,
    onFieldBlur: (EditCompanyField) -> Unit,
    onDismiss: () -> Unit,
    onSubmit: () -> Unit,
) {
    val timezoneOptions =
        remember(state.referenceNow) {
            TimezoneCatalog.allOptions(state.referenceNow)
        }

    CompanyModalContainer(
        title = stringResource(Res.string.companies_dialog_edit_title),
        subtitle = state.initialName,
        dismissEnabled = !state.isSubmitting,
        onDismiss = onDismiss,
        footer = {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(AmberDimens.GapSmall, Alignment.End),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                TextButton(
                    onClick = onDismiss,
                    enabled = !state.isSubmitting,
                ) {
                    Text(stringResource(Res.string.companies_action_cancel))
                }
                AmberButton(
                    text = stringResource(Res.string.companies_action_save),
                    onClick = onSubmit,
                    enabled = !state.isSubmitting,
                    isLoading = state.isSubmitting,
                )
            }
        },
    ) {
        FocusTrackedTextField(
            value = state.name,
            onValueChange = { value -> onUpdate { it.copy(name = value) } },
            onBlur = { onFieldBlur(EditCompanyField.NAME) },
            label = stringResource(Res.string.companies_field_name),
            leadingIconRes = Res.drawable.ic_company,
            leadingIconTint = MaterialTheme.colorScheme.primary,
            enabled = !state.isSubmitting,
            errorRes = state.nameErrorRes,
        )

        TimezonePickerField(
            selectedTimezone = state.businessTimezone,
            options = timezoneOptions,
            referenceNow = state.referenceNow,
            enabled = !state.isSubmitting,
            errorRes = state.timezoneErrorRes,
            onSelected = { tz -> onUpdate { it.copy(businessTimezone = tz) } },
            onBlur = { onFieldBlur(EditCompanyField.TIMEZONE) },
        )

        FocusTrackedTextField(
            value = state.maxEmployeesInput,
            onValueChange = { value -> onUpdate { it.copy(maxEmployeesInput = value) } },
            onBlur = { onFieldBlur(EditCompanyField.MAX_EMPLOYEES) },
            label = stringResource(Res.string.companies_field_max_employees),
            leadingIconRes = Res.drawable.ic_event_person,
            enabled = !state.isSubmitting,
            errorRes = state.maxEmployeesErrorRes,
            supportingHint = stringResource(Res.string.companies_field_max_employees_supporting),
            keyboardType = KeyboardType.Number,
        )

        TermAndExpirySection(
            isPermanent = state.isPermanent,
            expiresAtInput = state.expiresAtInput,
            expiresAtErrorRes = state.expiresAtErrorRes,
            businessTimezone = state.businessTimezone,
            enabled = !state.isSubmitting,
            onPermanentChanged = { permanent ->
                onUpdate {
                    it.copy(
                        isPermanent = permanent,
                        expiresAtInput = if (permanent) "" else it.expiresAtInput,
                    )
                }
            },
            onExpiresAtChanged = { date -> onUpdate { it.copy(expiresAtInput = date) } },
            onExpiresAtBlur = { onFieldBlur(EditCompanyField.EXPIRES_AT) },
        )

        if (state.canToggleFreeze) {
            Row(
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .clickable(enabled = !state.isSubmitting) {
                            onUpdate { it.copy(isActive = !it.isActive) }
                        }.padding(vertical = AmberDimens.UsersGapTiny),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = stringResource(Res.string.companies_field_active),
                    style = MaterialTheme.typography.bodyMedium,
                )
                Switch(
                    checked = state.isActive,
                    onCheckedChange = { checked -> onUpdate { it.copy(isActive = checked) } },
                    enabled = !state.isSubmitting,
                    thumbContent =
                        if (state.isActive) {
                            {
                                Icon(
                                    painter = painterResource(Res.drawable.ic_check),
                                    contentDescription = null,
                                    modifier = Modifier.size(SwitchDefaults.IconSize),
                                )
                            }
                        } else {
                            null
                        },
                )
            }

            if (state.requiresFreezeDetails) {
                FreezeDetailsFieldsSection(
                    cause = state.freezeCause,
                    reason = state.freezeReason,
                    untilAtInput = state.freezeUntilAtInput,
                    supportContact = state.freezeSupportContact,
                    reasonErrorRes = state.freezeReasonErrorRes,
                    untilErrorRes = state.freezeUntilErrorRes,
                    enabled = !state.isSubmitting,
                    onCauseSelected = { cause -> onUpdate { it.copy(freezeCause = cause) } },
                    onReasonChanged = { reason -> onUpdate { it.copy(freezeReason = reason) } },
                    onReasonBlur = { onFieldBlur(EditCompanyField.FREEZE_REASON) },
                    onUntilAtChanged = { until -> onUpdate { it.copy(freezeUntilAtInput = until) } },
                    onUntilBlur = { onFieldBlur(EditCompanyField.FREEZE_UNTIL) },
                    onSupportContactChanged = { contact -> onUpdate { it.copy(freezeSupportContact = contact) } },
                )
            }
        }

        DialogFormErrorText(errorRes = state.formErrorRes, errorRaw = state.formErrorRaw)
    }
}

@Composable
internal fun FreezeCompanyDialog(
    state: FreezeCompanyDialogState,
    onUpdate: ((FreezeCompanyDialogState) -> FreezeCompanyDialogState) -> Unit,
    onFieldBlur: (FreezeCompanyField) -> Unit,
    onDismiss: () -> Unit,
    onSubmit: () -> Unit,
) {
    CompanyModalContainer(
        title = stringResource(Res.string.companies_dialog_freeze_title),
        subtitle = state.companyName,
        dismissEnabled = !state.isSubmitting,
        onDismiss = onDismiss,
        footer = {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(AmberDimens.GapSmall, Alignment.End),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                TextButton(
                    onClick = onDismiss,
                    enabled = !state.isSubmitting,
                ) {
                    Text(stringResource(Res.string.companies_action_cancel))
                }
                AmberButton(
                    text = stringResource(Res.string.companies_action_freeze),
                    onClick = onSubmit,
                    enabled = !state.isSubmitting,
                    isLoading = state.isSubmitting,
                )
            }
        },
    ) {
        FreezeDetailsFieldsSection(
            cause = state.cause,
            reason = state.reason,
            untilAtInput = state.untilAtInput,
            supportContact = state.supportContact,
            reasonErrorRes = state.reasonErrorRes,
            untilErrorRes = state.untilErrorRes,
            enabled = !state.isSubmitting,
            onCauseSelected = { cause -> onUpdate { it.copy(cause = cause) } },
            onReasonChanged = { reason -> onUpdate { it.copy(reason = reason) } },
            onReasonBlur = { onFieldBlur(FreezeCompanyField.REASON) },
            onUntilAtChanged = { until -> onUpdate { it.copy(untilAtInput = until) } },
            onUntilBlur = { onFieldBlur(FreezeCompanyField.UNTIL) },
            onSupportContactChanged = { contact -> onUpdate { it.copy(supportContact = contact) } },
        )

        DialogFormErrorText(errorRes = state.errorRes, errorRaw = state.errorRaw)
    }
}

@Composable
internal fun UnfreezeConfirmDialog(
    state: UnfreezeConfirmDialogState,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = { if (!state.isSubmitting) onDismiss() },
        title = {
            Text(text = stringResource(Res.string.companies_dialog_unfreeze_title))
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(AmberDimens.GapSmall)) {
                Text(
                    text = stringResource(Res.string.companies_dialog_unfreeze_body, state.companyName),
                    style = MaterialTheme.typography.bodyMedium,
                )
                if (state.isDateExpired) {
                    Text(
                        text = stringResource(Res.string.companies_hint_unfreeze_requires_extend),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error,
                    )
                }
                DialogFormErrorText(errorRes = state.errorRes, errorRaw = state.errorRaw)
            }
        },
        confirmButton = {
            AmberButton(
                text = stringResource(Res.string.companies_action_unfreeze),
                onClick = onConfirm,
                enabled = state.canConfirm,
                isLoading = state.isSubmitting,
            )
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                enabled = !state.isSubmitting,
            ) {
                Text(stringResource(Res.string.companies_action_cancel))
            }
        },
    )
}

@Composable
private fun CompanyModalContainer(
    title: String,
    subtitle: String?,
    dismissEnabled: Boolean,
    onDismiss: () -> Unit,
    footer: @Composable () -> Unit,
    content: @Composable () -> Unit,
) {
    Dialog(
        onDismissRequest = { if (dismissEnabled) onDismiss() },
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Surface(
            modifier =
                Modifier
                    .padding(AmberDimens.ScreenMargin)
                    .widthIn(max = AmberDimens.CompaniesDialogMaxWidth)
                    .fillMaxWidth(),
            shape = RoundedCornerShape(AmberCorners.ExtraLarge),
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
            tonalElevation = AmberDimens.NoticeElevation,
        ) {
            Column(
                modifier = Modifier.fillMaxWidth().padding(AmberDimens.CardPadding),
                verticalArrangement = Arrangement.spacedBy(AmberDimens.GapMedium),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = title,
                            style = MaterialTheme.typography.titleLarge,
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
                    ) {
                        Icon(
                            painter = painterResource(Res.drawable.ic_close),
                            contentDescription = stringResource(Res.string.companies_action_close),
                            modifier = Modifier.size(AmberDimens.ListIcon),
                        )
                    }
                }

                Column(
                    modifier =
                        Modifier
                            .fillMaxWidth()
                            .weight(1f, fill = false)
                            .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(AmberDimens.GapSmall),
                ) {
                    content()
                }

                footer()
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun TimezonePickerField(
    selectedTimezone: String,
    options: List<TimezoneOption>,
    referenceNow: Instant,
    enabled: Boolean,
    errorRes: StringResource?,
    onSelected: (String) -> Unit,
    onBlur: () -> Unit,
) {
    var expanded by remember { mutableStateOf(false) }
    var searchQuery by remember { mutableStateOf("") }
    val selectedDisplay =
        remember(selectedTimezone, options, referenceNow) {
            TimezoneCatalog.resolveOption(selectedTimezone, referenceNow)?.displayName ?: selectedTimezone
        }
    val filteredOptions =
        remember(options, searchQuery) {
            TimezoneCatalog.search(options, searchQuery)
        }

    ExposedDropdownMenuBox(
        expanded = expanded && enabled,
        onExpandedChange = { next ->
            if (enabled) {
                expanded = next
                if (!next) onBlur()
            }
        },
    ) {
        OutlinedTextField(
            value = selectedDisplay,
            onValueChange = {},
            readOnly = true,
            singleLine = true,
            enabled = enabled,
            isError = errorRes != null,
            supportingText = errorRes?.let { res -> { Text(stringResource(res)) } },
            label = { Text(stringResource(Res.string.companies_field_timezone)) },
            leadingIcon = {
                Icon(
                    painter = painterResource(Res.drawable.ic_language),
                    contentDescription = null,
                    modifier = Modifier.size(AmberDimens.ListIcon),
                )
            },
            trailingIcon = {
                ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded && enabled)
            },
            shape = RoundedCornerShape(AmberCorners.Medium),
            modifier =
                Modifier
                    .fillMaxWidth()
                    .menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable),
        )
        ExposedDropdownMenu(
            expanded = expanded && enabled,
            onDismissRequest = {
                expanded = false
                onBlur()
            },
            modifier = Modifier.heightIn(max = AmberDimens.EventsDropdownMaxHeight),
        ) {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                singleLine = true,
                placeholder = { Text(stringResource(Res.string.companies_field_timezone_search)) },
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
            if (filteredOptions.isEmpty()) {
                DropdownMenuItem(
                    text = {
                        Text(
                            text = stringResource(Res.string.companies_field_timezone_empty),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    },
                    enabled = false,
                    onClick = {},
                )
            } else {
                filteredOptions.forEach { option ->
                    DropdownMenuItem(
                        text = {
                            Text(
                                text = option.displayName,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        },
                        leadingIcon =
                            if (option.id == selectedTimezone) {
                                {
                                    Icon(
                                        painter = painterResource(Res.drawable.ic_check),
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(AmberDimens.ListIcon),
                                    )
                                }
                            } else {
                                null
                            },
                        onClick = {
                            onSelected(option.id)
                            searchQuery = ""
                            expanded = false
                        },
                    )
                }
            }
        }
    }
}

@Composable
private fun TermAndExpirySection(
    isPermanent: Boolean,
    expiresAtInput: String,
    expiresAtErrorRes: StringResource?,
    businessTimezone: String,
    enabled: Boolean,
    onPermanentChanged: (Boolean) -> Unit,
    onExpiresAtChanged: (String) -> Unit,
    onExpiresAtBlur: () -> Unit,
) {
    var showDatePicker by remember { mutableStateOf(false) }

    BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
        val sideBySide = maxWidth >= AmberDimens.DialogMaxWidth
        val switchRow: @Composable (Modifier) -> Unit = { mod ->
            Row(
                modifier =
                    mod
                        .clickable(enabled = enabled) { onPermanentChanged(!isPermanent) }
                        .padding(vertical = AmberDimens.GapSmall),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(AmberDimens.GapSmall),
            ) {
                Switch(
                    checked = isPermanent,
                    onCheckedChange = onPermanentChanged,
                    enabled = enabled,
                    thumbContent =
                        if (isPermanent) {
                            {
                                Icon(
                                    painter = painterResource(Res.drawable.ic_check),
                                    contentDescription = null,
                                    modifier = Modifier.size(SwitchDefaults.IconSize),
                                )
                            }
                        } else {
                            null
                        },
                )
                Text(
                    text = stringResource(Res.string.companies_field_permanent),
                    style = MaterialTheme.typography.bodyMedium,
                )
            }
        }

        val dateField: @Composable (Modifier) -> Unit = { mod ->
            var focusedOnce by remember { mutableStateOf(false) }
            OutlinedTextField(
                value = expiresAtInput,
                onValueChange = onExpiresAtChanged,
                label = { Text(stringResource(Res.string.companies_field_expires_at)) },
                placeholder = { Text(stringResource(Res.string.companies_field_expires_hint)) },
                enabled = enabled && !isPermanent,
                isError = expiresAtErrorRes != null,
                supportingText = expiresAtErrorRes?.let { res -> { Text(stringResource(res)) } },
                trailingIcon = {
                    IconButton(
                        onClick = { showDatePicker = true },
                        enabled = enabled && !isPermanent,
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
                    mod.onFocusChanged { focusState ->
                        if (focusedOnce && !focusState.isFocused) {
                            onExpiresAtBlur()
                        }
                        focusedOnce = focusState.isFocused
                    },
            )
        }

        if (sideBySide) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(AmberDimens.GapMedium),
                verticalAlignment = Alignment.Top,
            ) {
                switchRow(Modifier.padding(top = AmberDimens.UsersGapTiny))
                if (!isPermanent) {
                    dateField(Modifier.weight(1f))
                }
            }
        } else {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(AmberDimens.GapSmall),
            ) {
                switchRow(Modifier.fillMaxWidth())
                if (!isPermanent) {
                    dateField(Modifier.fillMaxWidth())
                }
            }
        }
    }

    if (showDatePicker) {
        AmberDatePickerDialog(
            initialDate = CalendarDateCodec.parseOrNull(expiresAtInput),
            businessTimezone = businessTimezone.ifBlank { "UTC" },
            title = stringResource(Res.string.users_date_picker_title),
            confirmLabel = stringResource(Res.string.users_action_apply_date),
            cancelLabel = stringResource(Res.string.companies_action_cancel),
            onDismiss = { showDatePicker = false },
            onDateSelected = { picked ->
                showDatePicker = false
                onExpiresAtChanged(CalendarDateCodec.formatDisplay(picked))
            },
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun FreezeDetailsFieldsSection(
    cause: RestrictionType,
    reason: String,
    untilAtInput: String,
    supportContact: String,
    reasonErrorRes: StringResource?,
    untilErrorRes: StringResource?,
    enabled: Boolean,
    onCauseSelected: (RestrictionType) -> Unit,
    onReasonChanged: (String) -> Unit,
    onReasonBlur: () -> Unit,
    onUntilAtChanged: (String) -> Unit,
    onUntilBlur: () -> Unit,
    onSupportContactChanged: (String) -> Unit,
) {
    var causeExpanded by remember { mutableStateOf(false) }
    var showUntilPicker by remember { mutableStateOf(false) }

    Column(verticalArrangement = Arrangement.spacedBy(AmberDimens.GapSmall)) {
        ExposedDropdownMenuBox(
            expanded = causeExpanded && enabled,
            onExpandedChange = { if (enabled) causeExpanded = it },
        ) {
            OutlinedTextField(
                value = stringResource(cause.companyLabelRes()),
                onValueChange = {},
                readOnly = true,
                singleLine = true,
                enabled = enabled,
                label = { Text(stringResource(Res.string.companies_field_freeze_cause)) },
                trailingIcon = {
                    ExposedDropdownMenuDefaults.TrailingIcon(expanded = causeExpanded && enabled)
                },
                shape = RoundedCornerShape(AmberCorners.Medium),
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable),
            )
            ExposedDropdownMenu(
                expanded = causeExpanded && enabled,
                onDismissRequest = { causeExpanded = false },
            ) {
                COMPANY_FREEZE_CAUSES.forEach { option ->
                    DropdownMenuItem(
                        text = { Text(stringResource(option.companyLabelRes())) },
                        onClick = {
                            onCauseSelected(option)
                            causeExpanded = false
                        },
                    )
                }
            }
        }

        FocusTrackedTextField(
            value = reason,
            onValueChange = onReasonChanged,
            onBlur = onReasonBlur,
            label = stringResource(Res.string.companies_field_freeze_reason),
            leadingIconRes = null,
            enabled = enabled,
            errorRes = reasonErrorRes,
            singleLine = false,
        )

        var untilFocused by remember { mutableStateOf(false) }
        OutlinedTextField(
            value = untilAtInput,
            onValueChange = onUntilAtChanged,
            label = { Text(stringResource(Res.string.companies_field_freeze_until)) },
            placeholder = { Text(stringResource(Res.string.companies_field_expires_hint)) },
            enabled = enabled,
            isError = untilErrorRes != null,
            supportingText = untilErrorRes?.let { res -> { Text(stringResource(res)) } },
            trailingIcon = {
                IconButton(
                    onClick = { showUntilPicker = true },
                    enabled = enabled,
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
                        if (untilFocused && !focusState.isFocused) {
                            onUntilBlur()
                        }
                        untilFocused = focusState.isFocused
                    },
        )

        OutlinedTextField(
            value = supportContact,
            onValueChange = onSupportContactChanged,
            label = { Text(stringResource(Res.string.companies_field_freeze_contact)) },
            enabled = enabled,
            singleLine = true,
            shape = RoundedCornerShape(AmberCorners.Medium),
            modifier = Modifier.fillMaxWidth(),
        )
    }

    if (showUntilPicker) {
        AmberDatePickerDialog(
            initialDate = CalendarDateCodec.parseOptionalUtcLocalDate(untilAtInput),
            businessTimezone = "UTC",
            title = stringResource(Res.string.users_date_picker_title),
            confirmLabel = stringResource(Res.string.users_action_apply_date),
            cancelLabel = stringResource(Res.string.companies_action_cancel),
            onDismiss = { showUntilPicker = false },
            onDateSelected = { picked ->
                showUntilPicker = false
                onUntilAtChanged(CalendarDateCodec.formatDisplay(picked))
            },
        )
    }
}

@Composable
private fun FocusTrackedTextField(
    value: String,
    onValueChange: (String) -> Unit,
    onBlur: () -> Unit,
    label: String,
    leadingIconRes: org.jetbrains.compose.resources.DrawableResource?,
    enabled: Boolean,
    errorRes: StringResource?,
    leadingIconTint: androidx.compose.ui.graphics.Color? = null,
    supportingHint: String? = null,
    singleLine: Boolean = true,
    keyboardType: KeyboardType = KeyboardType.Text,
) {
    var focusedOnce by remember { mutableStateOf(false) }
    val supporting: (@Composable () -> Unit)? =
        when {
            errorRes != null -> {
                { Text(text = stringResource(errorRes)) }
            }
            !supportingHint.isNullOrBlank() -> {
                { Text(text = supportingHint) }
            }
            else -> null
        }

    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        label = { Text(label) },
        leadingIcon =
            leadingIconRes?.let { res ->
                {
                    Icon(
                        painter = painterResource(res),
                        contentDescription = null,
                        tint = leadingIconTint ?: MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(AmberDimens.ListIcon),
                    )
                }
            },
        enabled = enabled,
        isError = errorRes != null,
        supportingText = supporting,
        singleLine = singleLine,
        keyboardOptions = KeyboardOptions(keyboardType = keyboardType),
        shape = RoundedCornerShape(AmberCorners.Medium),
        modifier =
            Modifier
                .fillMaxWidth()
                .onFocusChanged { focusState ->
                    if (focusedOnce && !focusState.isFocused) {
                        onBlur()
                    }
                    focusedOnce = focusState.isFocused
                },
    )
}

@Composable
private fun DialogFormErrorText(
    errorRes: StringResource?,
    errorRaw: String?,
) {
    val text = errorRes?.let { stringResource(it) } ?: errorRaw
    if (!text.isNullOrBlank()) {
        Text(
            text = text,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.error,
        )
    }
}

private fun RestrictionType.companyLabelRes(): StringResource =
    when (this) {
        RestrictionType.BILLING_DEBT -> Res.string.restriction_billing_debt
        RestrictionType.MAINTENANCE -> Res.string.restriction_maintenance
        RestrictionType.ADMIN_BLOCKED -> Res.string.restriction_admin_blocked
        RestrictionType.TERMS_VIOLATION -> Res.string.restriction_terms_violation
        RestrictionType.SECURITY_COMPROMISE -> Res.string.restriction_security_compromise
        RestrictionType.OTHER -> Res.string.restriction_other
        RestrictionType.UNKNOWN -> Res.string.restriction_unknown
    }
