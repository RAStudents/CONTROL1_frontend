package studio.acmenra.control.feature.companies.presentation

import kotlinx.datetime.LocalDate
import org.jetbrains.compose.resources.StringResource
import studio.acmenra.control.core.access.domain.model.RestrictionType
import studio.acmenra.control.core.ui.generated.resources.Res
import studio.acmenra.control.core.ui.generated.resources.companies_validation_date_format
import studio.acmenra.control.core.ui.generated.resources.companies_validation_date_past
import studio.acmenra.control.core.ui.generated.resources.companies_validation_date_required
import studio.acmenra.control.core.ui.generated.resources.companies_validation_email_invalid
import studio.acmenra.control.core.ui.generated.resources.companies_validation_extend_to_activate
import studio.acmenra.control.core.ui.generated.resources.companies_validation_freeze_reason_required
import studio.acmenra.control.core.ui.generated.resources.companies_validation_full_name_required
import studio.acmenra.control.core.ui.generated.resources.companies_validation_max_employees
import studio.acmenra.control.core.ui.generated.resources.companies_validation_name_required
import studio.acmenra.control.core.ui.generated.resources.companies_validation_timezone_required
import studio.acmenra.control.core.ui.notice.Notice
import studio.acmenra.control.core.ui.time.CalendarDateCodec
import studio.acmenra.control.core.ui.time.CalendarDateValidationResult
import studio.acmenra.control.core.ui.time.TimezoneCatalog
import studio.acmenra.control.feature.companies.domain.model.CompaniesDashboardEngine
import studio.acmenra.control.feature.companies.domain.model.CompaniesDashboardSnapshot
import studio.acmenra.control.feature.companies.domain.model.CompaniesOperationError
import studio.acmenra.control.feature.companies.domain.model.CompanyCardDisplayState
import studio.acmenra.control.feature.companies.domain.model.CompanyDashboardStatusFilter
import kotlin.time.Clock
import kotlin.time.Instant
import kotlin.uuid.ExperimentalUuidApi
import kotlin.uuid.Uuid

@OptIn(ExperimentalUuidApi::class)
internal fun generateCompanyIdempotencyKey(): String = Uuid.random().toString()

internal fun isValidCompanyEmail(raw: String): Boolean {
    val normalized = raw.trim().lowercase()
    val at = normalized.indexOf('@')
    return at > 0 && at < normalized.lastIndex && !normalized.contains(' ')
}

internal val COMPANY_FREEZE_CAUSES: List<RestrictionType> =
    listOf(
        RestrictionType.MAINTENANCE,
        RestrictionType.ADMIN_BLOCKED,
        RestrictionType.BILLING_DEBT,
        RestrictionType.TERMS_VIOLATION,
    )

data class CreateCompanyDialogState(
    val name: String = "",
    val businessTimezone: String = TimezoneCatalog.defaultTimezoneId(),
    val responsibleEmail: String = "",
    val responsibleFullName: String = "",
    val responsiblePosition: String = "",
    val maxEmployeesInput: String = "30",
    val isPermanent: Boolean = false,
    val expiresAtInput: String = "",
    val referenceNow: Instant = Clock.System.now(),
    val showNameError: Boolean = false,
    val showTimezoneError: Boolean = false,
    val showEmailError: Boolean = false,
    val showFullNameError: Boolean = false,
    val showMaxEmployeesError: Boolean = false,
    val showExpiresAtError: Boolean = false,
    val serverEmailErrorRes: StringResource? = null,
    val idempotencyKey: String = generateCompanyIdempotencyKey(),
    val isSubmitting: Boolean = false,
    val formErrorRes: StringResource? = null,
    val formErrorRaw: String? = null,
) {
    val parsedMaxEmployees: Int?
        get() = maxEmployeesInput.trim().toIntOrNull()?.takeIf { it >= 1 }

    val isTimezoneValid: Boolean
        get() = TimezoneCatalog.resolveOption(businessTimezone, referenceNow) != null

    val rawNameErrorRes: StringResource?
        get() = if (name.trim().isEmpty()) Res.string.companies_validation_name_required else null

    val rawTimezoneErrorRes: StringResource?
        get() = if (!isTimezoneValid) Res.string.companies_validation_timezone_required else null

    val rawEmailErrorRes: StringResource?
        get() =
            serverEmailErrorRes
                ?: if (!isValidCompanyEmail(responsibleEmail)) {
                    Res.string.companies_validation_email_invalid
                } else {
                    null
                }

    val rawFullNameErrorRes: StringResource?
        get() = if (responsibleFullName.trim().isEmpty()) Res.string.companies_validation_full_name_required else null

    val rawMaxEmployeesErrorRes: StringResource?
        get() = if (parsedMaxEmployees == null) Res.string.companies_validation_max_employees else null

    val rawExpiresAtErrorRes: StringResource?
        get() =
            when (
                CalendarDateCodec.validateEditableDate(
                    input = expiresAtInput,
                    isPermanent = isPermanent,
                    businessTimezone = businessTimezone,
                    initialExpiresAt = null,
                    isEdit = false,
                    allowUnchangedPast = false,
                    now = referenceNow,
                )
            ) {
                is CalendarDateValidationResult.Valid -> null
                CalendarDateValidationResult.Empty -> Res.string.companies_validation_date_required
                CalendarDateValidationResult.InvalidFormat -> Res.string.companies_validation_date_format
                CalendarDateValidationResult.InPast -> Res.string.companies_validation_date_past
            }

    val nameErrorRes: StringResource? get() = if (showNameError) rawNameErrorRes else null
    val timezoneErrorRes: StringResource? get() = if (showTimezoneError) rawTimezoneErrorRes else null
    val emailErrorRes: StringResource?
        get() = if (showEmailError || serverEmailErrorRes != null) rawEmailErrorRes else null
    val fullNameErrorRes: StringResource? get() = if (showFullNameError) rawFullNameErrorRes else null
    val maxEmployeesErrorRes: StringResource? get() = if (showMaxEmployeesError) rawMaxEmployeesErrorRes else null
    val expiresAtErrorRes: StringResource? get() = if (showExpiresAtError) rawExpiresAtErrorRes else null

    val isValid: Boolean
        get() =
            rawNameErrorRes == null &&
                rawTimezoneErrorRes == null &&
                rawEmailErrorRes == null &&
                rawFullNameErrorRes == null &&
                rawMaxEmployeesErrorRes == null &&
                rawExpiresAtErrorRes == null
}

data class EditCompanyDialogState(
    val companyId: String,
    val name: String,
    val initialName: String,
    val businessTimezone: String,
    val initialBusinessTimezone: String,
    val maxEmployeesInput: String,
    val initialMaxEmployees: Int,
    val activeEmployeesCount: Int,
    val isPermanent: Boolean,
    val initialIsPermanent: Boolean,
    val expiresAtInput: String,
    val initialExpiresAt: LocalDate?,
    val isOriginallyActive: Boolean,
    val isOriginallyDateExpired: Boolean,
    val canToggleFreeze: Boolean,
    val isActive: Boolean,
    val freezeCause: RestrictionType = RestrictionType.MAINTENANCE,
    val freezeReason: String = "",
    val freezeUntilAtInput: String = "",
    val freezeSupportContact: String = "",
    val referenceNow: Instant = Clock.System.now(),
    val showNameError: Boolean = false,
    val showTimezoneError: Boolean = false,
    val showMaxEmployeesError: Boolean = false,
    val showExpiresAtError: Boolean = false,
    val showFreezeReasonError: Boolean = false,
    val showFreezeUntilError: Boolean = false,
    val isSubmitting: Boolean = false,
    val formErrorRes: StringResource? = null,
    val formErrorRaw: String? = null,
) {
    val parsedMaxEmployees: Int?
        get() = maxEmployeesInput.trim().toIntOrNull()?.takeIf { it >= 1 }

    val isTimezoneValid: Boolean
        get() = TimezoneCatalog.resolveOption(businessTimezone, referenceNow) != null

    val requiresFreezeDetails: Boolean
        get() = canToggleFreeze && isOriginallyActive && !isActive

    val rawNameErrorRes: StringResource?
        get() = if (name.trim().isEmpty()) Res.string.companies_validation_name_required else null

    val rawTimezoneErrorRes: StringResource?
        get() = if (!isTimezoneValid) Res.string.companies_validation_timezone_required else null

    val rawMaxEmployeesErrorRes: StringResource?
        get() = if (parsedMaxEmployees == null) Res.string.companies_validation_max_employees else null

    val rawExpiresAtErrorRes: StringResource?
        get() {
            val activatingFrozenCompany = canToggleFreeze && !isOriginallyActive && isActive
            return when (
                CalendarDateCodec.validateEditableDate(
                    input = expiresAtInput,
                    isPermanent = isPermanent,
                    businessTimezone = businessTimezone,
                    initialExpiresAt = initialExpiresAt,
                    isEdit = true,
                    allowUnchangedPast = !activatingFrozenCompany,
                    now = referenceNow,
                )
            ) {
                is CalendarDateValidationResult.Valid -> null
                CalendarDateValidationResult.Empty -> Res.string.companies_validation_date_required
                CalendarDateValidationResult.InvalidFormat -> Res.string.companies_validation_date_format
                CalendarDateValidationResult.InPast -> {
                    val parsed = CalendarDateCodec.parseOrNull(expiresAtInput)
                    if (activatingFrozenCompany && initialExpiresAt != null && parsed == initialExpiresAt) {
                        Res.string.companies_validation_extend_to_activate
                    } else {
                        Res.string.companies_validation_date_past
                    }
                }
            }
        }

    val rawFreezeReasonErrorRes: StringResource?
        get() =
            if (requiresFreezeDetails && freezeReason.trim().isEmpty()) {
                Res.string.companies_validation_freeze_reason_required
            } else {
                null
            }

    val isFreezeUntilValid: Boolean
        get() =
            !requiresFreezeDetails ||
                freezeUntilAtInput.trim().isEmpty() ||
                CalendarDateCodec.parseOptionalUtcInstantEndOfDay(freezeUntilAtInput) != null

    val rawFreezeUntilErrorRes: StringResource?
        get() = if (isFreezeUntilValid) null else Res.string.companies_validation_date_format

    val nameErrorRes: StringResource? get() = if (showNameError) rawNameErrorRes else null
    val timezoneErrorRes: StringResource? get() = if (showTimezoneError) rawTimezoneErrorRes else null
    val maxEmployeesErrorRes: StringResource? get() = if (showMaxEmployeesError) rawMaxEmployeesErrorRes else null
    val expiresAtErrorRes: StringResource?
        get() {
            val activatingWithUnchangedExpired =
                canToggleFreeze &&
                    !isOriginallyActive &&
                    isActive &&
                    rawExpiresAtErrorRes == Res.string.companies_validation_extend_to_activate
            return if (showExpiresAtError || activatingWithUnchangedExpired) rawExpiresAtErrorRes else null
        }

    val freezeReasonErrorRes: StringResource? get() = if (showFreezeReasonError) rawFreezeReasonErrorRes else null
    val freezeUntilErrorRes: StringResource? get() = if (showFreezeUntilError) rawFreezeUntilErrorRes else null

    val isValid: Boolean
        get() =
            rawNameErrorRes == null &&
                rawTimezoneErrorRes == null &&
                rawMaxEmployeesErrorRes == null &&
                rawExpiresAtErrorRes == null &&
                rawFreezeReasonErrorRes == null &&
                rawFreezeUntilErrorRes == null
}

data class FreezeCompanyDialogState(
    val companyId: String,
    val companyName: String,
    val cause: RestrictionType = RestrictionType.MAINTENANCE,
    val reason: String = "",
    val untilAtInput: String = "",
    val supportContact: String = "",
    val showReasonError: Boolean = false,
    val showUntilError: Boolean = false,
    val isSubmitting: Boolean = false,
    val errorRes: StringResource? = null,
    val errorRaw: String? = null,
) {
    val rawReasonErrorRes: StringResource?
        get() = if (reason.trim().isEmpty()) Res.string.companies_validation_freeze_reason_required else null

    val rawUntilErrorRes: StringResource?
        get() =
            if (untilAtInput.trim().isEmpty() ||
                CalendarDateCodec.parseOptionalUtcInstantEndOfDay(untilAtInput) != null
            ) {
                null
            } else {
                Res.string.companies_validation_date_format
            }

    val reasonErrorRes: StringResource? get() = if (showReasonError) rawReasonErrorRes else null
    val untilErrorRes: StringResource? get() = if (showUntilError) rawUntilErrorRes else null

    val isValid: Boolean
        get() = rawReasonErrorRes == null && rawUntilErrorRes == null
}

data class UnfreezeConfirmDialogState(
    val companyId: String,
    val companyName: String,
    val isDateExpired: Boolean,
    val isSubmitting: Boolean = false,
    val errorRes: StringResource? = null,
    val errorRaw: String? = null,
) {
    val canConfirm: Boolean
        get() = !isDateExpired && !isSubmitting
}

data class CompaniesDashboardUiState(
    val isInitialLoading: Boolean = true,
    val initialLoadError: CompaniesOperationError? = null,
    val isRefreshing: Boolean = false,
    val snapshot: CompaniesDashboardSnapshot? = null,
    val searchQuery: String = "",
    val statusFilter: CompanyDashboardStatusFilter = CompanyDashboardStatusFilter.ALL,
    val canViewDashboard: Boolean = false,
    val canCreateCompanies: Boolean = false,
    val canUpdateCompanies: Boolean = false,
    val canFreezeCompanies: Boolean = false,
    val createDialog: CreateCompanyDialogState? = null,
    val editDialog: EditCompanyDialogState? = null,
    val freezeDialog: FreezeCompanyDialogState? = null,
    val unfreezeDialog: UnfreezeConfirmDialogState? = null,
    val notices: List<Notice> = emptyList(),
) {
    val visibleCards: List<CompanyCardDisplayState>
        get() =
            snapshot
                ?.let {
                    CompaniesDashboardEngine.filterAndSort(it, searchQuery, statusFilter)
                }.orEmpty()

    val hasAnyCompanies: Boolean
        get() = snapshot?.companies?.isNotEmpty() == true

    val hasOpenDialog: Boolean
        get() =
            createDialog != null ||
                editDialog != null ||
                freezeDialog != null ||
                unfreezeDialog != null
}
