package studio.acmenra.control.feature.companies.domain.model

import kotlinx.datetime.LocalDate
import studio.acmenra.control.core.access.domain.model.AccessRestriction
import studio.acmenra.control.core.access.domain.model.CompanyStatus
import studio.acmenra.control.core.access.domain.model.RestrictionType
import kotlin.time.Instant

data class CompanyDevicesSummary(
    val errorCount: Int = 0,
    val warningCount: Int = 0,
    val unknownCount: Int = 0,
    val onlineOkCount: Int = 0,
) {
    val totalCount: Int
        get() = errorCount + warningCount + unknownCount + onlineOkCount
}

data class CompanyDashboardItem(
    val id: String,
    val name: String,
    val businessTimezone: String,
    val status: CompanyStatus,
    val restriction: AccessRestriction?,
    val isBillingExpired: Boolean,
    val expiresAt: LocalDate?,
    val activeEmployeesCount: Int,
    val maxEmployees: Int,
    val devicesSummary: CompanyDevicesSummary,
) {
    val isPermanent: Boolean
        get() = expiresAt == null

    val isRestricted: Boolean
        get() = status == CompanyStatus.RESTRICTED
}

data class CompaniesDashboardSnapshot(
    val serverTime: Instant,
    val companies: List<CompanyDashboardItem>,
)

data class CreateCompanyRequest(
    val name: String,
    val businessTimezone: String,
    val maxEmployees: Int,
    val expiresAt: LocalDate?,
    val responsibleEmail: String,
    val responsibleFullName: String,
    val responsiblePosition: String?,
    val idempotencyKey: String,
)

data class UpdateCompanyRequest(
    val name: String? = null,
    val businessTimezone: String? = null,
    val maxEmployees: Int? = null,
    val expiresAt: LocalDate? = null,
    val clearExpiresAt: Boolean = false,
)

data class FreezeCompanyRequest(
    val type: RestrictionType,
    val reason: String,
    val untilAt: Instant? = null,
    val supportContact: String? = null,
)

enum class CompaniesErrorCode {
    PERMISSION_DENIED,
    ACCOUNT_FROZEN,
    COMPANY_NOT_FOUND,
    STATE_CONFLICT,
    VALIDATION_ERROR,
    IDEMPOTENCY_REQUEST_IN_PROGRESS,
    IDEMPOTENCY_KEY_PAYLOAD_MISMATCH,
    RESOURCE_LOCKED,
    RATE_LIMITED,
    UNKNOWN,
}

sealed interface CompaniesOperationError {
    data class Network(
        val message: String? = null,
    ) : CompaniesOperationError

    data class PermissionDenied(
        val code: String? = null,
        val message: String? = null,
    ) : CompaniesOperationError

    data class NotFound(
        val code: String? = null,
        val message: String? = null,
    ) : CompaniesOperationError

    data class Conflict(
        val code: CompaniesErrorCode,
        val rawCode: String? = null,
        val message: String? = null,
    ) : CompaniesOperationError

    data class ValidationError(
        val message: String? = null,
        val invalidFields: Set<String> = emptySet(),
    ) : CompaniesOperationError

    data class Locked(
        val message: String? = null,
    ) : CompaniesOperationError

    data class RateLimited(
        val message: String? = null,
    ) : CompaniesOperationError

    data class Unknown(
        val message: String? = null,
    ) : CompaniesOperationError
}

sealed interface CompaniesOperationResult<out T> {
    data class Success<out T>(
        val data: T,
    ) : CompaniesOperationResult<T>

    data class Failure(
        val error: CompaniesOperationError,
    ) : CompaniesOperationResult<Nothing>
}
