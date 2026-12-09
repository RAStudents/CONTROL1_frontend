package studio.acmenra.control.feature.users.domain.model

import kotlinx.datetime.LocalDate
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import studio.acmenra.control.core.access.domain.model.GlobalPermission
import studio.acmenra.control.core.access.domain.model.RestrictionType
import studio.acmenra.control.core.access.domain.model.SupportMode
import studio.acmenra.control.core.access.domain.model.SupportPermission
import studio.acmenra.control.core.access.domain.model.TenantPermission
import studio.acmenra.control.core.network.model.NetworkError
import kotlin.time.Instant

data class CreateCompanyMemberRequest(
    val email: String,
    val fullName: String,
    val position: String?,
    val expiresAt: LocalDate?,
    val tenantPermissions: Set<TenantPermission>,
    val idempotencyKey: String,
)

data class UpdateCompanyMemberRequest(
    val fullName: String?,
    val position: String?,
    val expiresAt: LocalDate?,
    val clearExpiresAt: Boolean = false,
    val tenantPermissions: Set<TenantPermission>?,
)

data class TransferMembershipRequest(
    val targetEmail: String,
    val idempotencyKey: String,
)

data class InitialMembershipInput(
    val companyId: String,
    val fullName: String,
    val position: String?,
    val expiresAt: LocalDate?,
    val tenantPermissions: Set<TenantPermission>,
)

data class CreateGlobalUserRequest(
    val email: String,
    val adminNote: String?,
    val globalPermissions: Set<GlobalPermission>,
    val initialMembership: InitialMembershipInput?,
    val idempotencyKey: String,
)

data class UpdateGlobalUserRequest(
    val adminNote: String?,
    val globalPermissions: Set<GlobalPermission>?,
)

data class FreezeAccountRequest(
    val type: RestrictionType,
    val reason: String,
    val untilAt: Instant? = null,
    val supportContact: String? = null,
)

data class CreateGlobalMembershipRequest(
    val companyId: String,
    val fullName: String,
    val position: String?,
    val expiresAt: LocalDate?,
    val tenantPermissions: Set<TenantPermission>,
    val idempotencyKey: String,
)

data class UpdateGlobalMembershipRequest(
    val fullName: String?,
    val position: String?,
    val expiresAt: LocalDate?,
    val clearExpiresAt: Boolean = false,
    val tenantPermissions: Set<TenantPermission>?,
)

data class CreateSupportGrantRequest(
    val companyId: String,
    val mode: SupportMode,
    val supportPermissions: Set<SupportPermission>,
    val ticketReference: String?,
    val allowBillingOverride: Boolean,
    val expiresAt: Instant?,
    val idempotencyKey: String,
)

data class UpdateSupportGrantRequest(
    val mode: SupportMode?,
    val supportPermissions: Set<SupportPermission>?,
    val ticketReference: String?,
    val allowBillingOverride: Boolean?,
    val expiresAt: Instant?,
    val clearExpiresAt: Boolean = false,
)

enum class UsersErrorCode {
    PRIVILEGE_ESCALATION,
    SELF_MODIFICATION_FORBIDDEN,
    PERMISSION_DENIED,
    USER_NOT_FOUND,
    COMPANY_NOT_FOUND,
    ALREADY_IN_COMPANY,
    EMPLOYEE_LIMIT_REACHED,
    ACCOUNT_FROZEN,
    STATE_CONFLICT,
    SUPPORT_GRANT_ALREADY_EXISTS,
    IDEMPOTENCY_REQUEST_IN_PROGRESS,
    IDEMPOTENCY_KEY_PAYLOAD_MISMATCH,
    VALIDATION_ERROR,
    INVALID_PAGINATION_CURSOR,
    FILTER_INVALID,
    RESOURCE_LOCKED,
    RATE_LIMITED,
    UNKNOWN,
}

data class UsersParsedError(
    val statusCode: Int?,
    val code: UsersErrorCode,
    val rawCode: String?,
    val message: String?,
    val invalidFields: Set<String> = emptySet(),
)

@Serializable
private data class UsersErrorBodyDto(
    @SerialName("error")
    val error: String? = null,
    @SerialName("error_code")
    val errorCode: String? = null,
    @SerialName("message")
    val message: String? = null,
    @SerialName("invalid_fields")
    val invalidFields: List<String> = emptyList(),
)

object UsersErrorParser {
    private val json =
        Json {
            ignoreUnknownKeys = true
            isLenient = true
        }

    fun parse(error: NetworkError): UsersParsedError {
        if (error !is NetworkError.Http) {
            val fallbackMessage =
                when (error) {
                    is NetworkError.Connectivity -> error.message
                    is NetworkError.Serialization -> error.message
                    is NetworkError.Unknown -> error.message
                }
            return UsersParsedError(
                statusCode = null,
                code = UsersErrorCode.UNKNOWN,
                rawCode = null,
                message = fallbackMessage,
            )
        }
        val bodyDto =
            error.errorBody
                ?.takeIf { it.isNotBlank() }
                ?.let { raw -> runCatching { json.decodeFromString<UsersErrorBodyDto>(raw) }.getOrNull() }
        val rawCode = bodyDto?.error ?: bodyDto?.errorCode
        val code = mapErrorCode(rawCode, error.statusCode)
        return UsersParsedError(
            statusCode = error.statusCode,
            code = code,
            rawCode = rawCode,
            message = bodyDto?.message ?: error.message,
            invalidFields = bodyDto?.invalidFields?.toSet().orEmpty(),
        )
    }

    private fun mapErrorCode(
        rawCode: String?,
        statusCode: Int,
    ): UsersErrorCode =
        when (rawCode) {
            "PRIVILEGE_ESCALATION" -> UsersErrorCode.PRIVILEGE_ESCALATION
            "SELF_MODIFICATION_FORBIDDEN" -> UsersErrorCode.SELF_MODIFICATION_FORBIDDEN
            "PERMISSION_DENIED", "ACCESS_DENIED", "COMPANY_ACCESS_DENIED" -> UsersErrorCode.PERMISSION_DENIED
            "USER_NOT_FOUND" -> UsersErrorCode.USER_NOT_FOUND
            "COMPANY_NOT_FOUND" -> UsersErrorCode.COMPANY_NOT_FOUND
            "ALREADY_IN_COMPANY" -> UsersErrorCode.ALREADY_IN_COMPANY
            "EMPLOYEE_LIMIT_REACHED" -> UsersErrorCode.EMPLOYEE_LIMIT_REACHED
            "ACCOUNT_FROZEN" -> UsersErrorCode.ACCOUNT_FROZEN
            "STATE_CONFLICT" -> UsersErrorCode.STATE_CONFLICT
            "SUPPORT_GRANT_ALREADY_EXISTS" -> UsersErrorCode.SUPPORT_GRANT_ALREADY_EXISTS
            "IDEMPOTENCY_REQUEST_IN_PROGRESS" -> UsersErrorCode.IDEMPOTENCY_REQUEST_IN_PROGRESS
            "IDEMPOTENCY_KEY_PAYLOAD_MISMATCH" -> UsersErrorCode.IDEMPOTENCY_KEY_PAYLOAD_MISMATCH
            "VALIDATION_ERROR" -> UsersErrorCode.VALIDATION_ERROR
            "INVALID_PAGINATION_CURSOR" -> UsersErrorCode.INVALID_PAGINATION_CURSOR
            "FILTER_INVALID" -> UsersErrorCode.FILTER_INVALID
            "RESOURCE_LOCKED" -> UsersErrorCode.RESOURCE_LOCKED
            "RATE_LIMITED" -> UsersErrorCode.RATE_LIMITED
            else ->
                when (statusCode) {
                    403 -> UsersErrorCode.PERMISSION_DENIED
                    409 -> UsersErrorCode.STATE_CONFLICT
                    422 -> UsersErrorCode.VALIDATION_ERROR
                    423 -> UsersErrorCode.RESOURCE_LOCKED
                    429 -> UsersErrorCode.RATE_LIMITED
                    else -> UsersErrorCode.UNKNOWN
                }
        }
}
