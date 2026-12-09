package studio.acmenra.control.feature.companies.data.mapper

import kotlinx.serialization.json.Json
import studio.acmenra.control.core.access.data.mapper.AccessMapper
import studio.acmenra.control.core.network.model.NetworkError
import studio.acmenra.control.core.ui.time.CalendarDateCodec
import studio.acmenra.control.feature.companies.data.model.CompaniesDashboardResponseDto
import studio.acmenra.control.feature.companies.data.model.CompaniesErrorEnvelopeDto
import studio.acmenra.control.feature.companies.data.model.CompanyDevicesHealthDto
import studio.acmenra.control.feature.companies.data.model.CreateCompanyRequestDto
import studio.acmenra.control.feature.companies.data.model.FreezeCompanyRequestDto
import studio.acmenra.control.feature.companies.data.model.UpdateCompanyRequestDto
import studio.acmenra.control.feature.companies.data.model.VendorCompanyCardDto
import studio.acmenra.control.feature.companies.domain.model.CompaniesDashboardSnapshot
import studio.acmenra.control.feature.companies.domain.model.CompaniesErrorCode
import studio.acmenra.control.feature.companies.domain.model.CompaniesOperationError
import studio.acmenra.control.feature.companies.domain.model.CompanyDashboardItem
import studio.acmenra.control.feature.companies.domain.model.CompanyDevicesSummary
import studio.acmenra.control.feature.companies.domain.model.CreateCompanyRequest
import studio.acmenra.control.feature.companies.domain.model.FreezeCompanyRequest
import studio.acmenra.control.feature.companies.domain.model.UpdateCompanyRequest
import kotlin.time.Clock
import kotlin.time.Instant

class CompaniesDtoMapper(
    private val accessMapper: AccessMapper = AccessMapper(),
) {
    private val errorJson =
        Json {
            ignoreUnknownKeys = true
            isLenient = true
        }

    fun toDomain(dto: CompaniesDashboardResponseDto): CompaniesDashboardSnapshot =
        CompaniesDashboardSnapshot(
            serverTime = runCatching { Instant.parse(dto.serverTime) }.getOrElse { Clock.System.now() },
            companies = dto.companies.map(::toDomain),
        )

    fun toDomain(dto: VendorCompanyCardDto): CompanyDashboardItem =
        CompanyDashboardItem(
            id = dto.id,
            name = dto.name,
            businessTimezone = dto.businessTimezone.ifBlank { "UTC" },
            status = dto.status,
            restriction = dto.restriction?.let(accessMapper::mapRestriction),
            isBillingExpired = dto.isBillingExpired,
            expiresAt = CalendarDateCodec.parseOrNull(dto.expiresAt),
            activeEmployeesCount = dto.activeEmployeesCount.coerceAtLeast(0),
            maxEmployees = dto.maxEmployees.coerceAtLeast(1),
            devicesSummary = toDomain(dto.devicesSummary),
        )

    fun toDomain(dto: CompanyDevicesHealthDto): CompanyDevicesSummary =
        CompanyDevicesSummary(
            errorCount = dto.errorCount.coerceAtLeast(0),
            warningCount = dto.warningCount.coerceAtLeast(0),
            unknownCount = dto.unknownCount.coerceAtLeast(0),
            onlineOkCount = dto.onlineOkCount.coerceAtLeast(0),
        )

    fun toDto(request: CreateCompanyRequest): CreateCompanyRequestDto =
        CreateCompanyRequestDto(
            name = request.name.trim(),
            businessTimezone = request.businessTimezone.trim(),
            maxEmployees = request.maxEmployees,
            expiresAt = request.expiresAt?.let(CalendarDateCodec::format),
            responsibleEmail = request.responsibleEmail.trim().lowercase(),
            responsibleFullName = request.responsibleFullName.trim(),
            responsiblePosition = request.responsiblePosition?.trim()?.takeIf { it.isNotEmpty() },
        )

    fun toDto(request: UpdateCompanyRequest): UpdateCompanyRequestDto =
        UpdateCompanyRequestDto(
            name = request.name?.trim()?.takeIf { it.isNotEmpty() },
            businessTimezone = request.businessTimezone?.trim()?.takeIf { it.isNotEmpty() },
            maxEmployees = request.maxEmployees,
            expiresAt = request.expiresAt?.let(CalendarDateCodec::format),
            clearExpiresAt = request.clearExpiresAt,
        )

    fun toDto(request: FreezeCompanyRequest): FreezeCompanyRequestDto =
        FreezeCompanyRequestDto(
            type = request.type,
            reason = request.reason.trim(),
            untilAt = request.untilAt?.toString(),
            supportContact = request.supportContact?.trim()?.takeIf { it.isNotEmpty() },
        )

    fun toOperationError(error: NetworkError): CompaniesOperationError =
        when (error) {
            is NetworkError.Connectivity -> CompaniesOperationError.Network(error.message)
            is NetworkError.Serialization -> CompaniesOperationError.Unknown(error.message)
            is NetworkError.Unknown -> CompaniesOperationError.Unknown(error.message)
            is NetworkError.Http -> mapHttpError(error)
        }

    private fun mapHttpError(error: NetworkError.Http): CompaniesOperationError {
        val envelope =
            error.errorBody
                ?.takeIf { it.isNotBlank() }
                ?.let { raw -> runCatching { errorJson.decodeFromString<CompaniesErrorEnvelopeDto>(raw) }.getOrNull() }
        val rawCode = envelope?.error ?: envelope?.errorCode
        val message = envelope?.message ?: error.message
        val mappedCode = mapErrorCode(rawCode, error.statusCode)
        return when {
            mappedCode == CompaniesErrorCode.PERMISSION_DENIED ->
                CompaniesOperationError.PermissionDenied(code = rawCode, message = message)

            mappedCode == CompaniesErrorCode.COMPANY_NOT_FOUND || error.statusCode == 404 ->
                CompaniesOperationError.NotFound(code = rawCode, message = message)

            mappedCode == CompaniesErrorCode.VALIDATION_ERROR ||
                mappedCode == CompaniesErrorCode.IDEMPOTENCY_KEY_PAYLOAD_MISMATCH ||
                error.statusCode == 422 ->
                CompaniesOperationError.ValidationError(
                    message = message,
                    invalidFields = envelope?.invalidFields?.toSet().orEmpty(),
                )

            mappedCode == CompaniesErrorCode.RESOURCE_LOCKED || error.statusCode == 423 ->
                CompaniesOperationError.Locked(message = message)

            mappedCode == CompaniesErrorCode.RATE_LIMITED || error.statusCode == 429 ->
                CompaniesOperationError.RateLimited(message = message)

            mappedCode == CompaniesErrorCode.ACCOUNT_FROZEN ||
                mappedCode == CompaniesErrorCode.STATE_CONFLICT ||
                mappedCode == CompaniesErrorCode.IDEMPOTENCY_REQUEST_IN_PROGRESS ||
                error.statusCode == 409 ->
                CompaniesOperationError.Conflict(
                    code = mappedCode,
                    rawCode = rawCode,
                    message = message,
                )

            else -> CompaniesOperationError.Unknown(message = message)
        }
    }

    private fun mapErrorCode(
        rawCode: String?,
        statusCode: Int,
    ): CompaniesErrorCode =
        when (rawCode?.uppercase()) {
            "PERMISSION_DENIED", "ACCESS_DENIED", "FORBIDDEN" -> CompaniesErrorCode.PERMISSION_DENIED
            "ACCOUNT_FROZEN" -> CompaniesErrorCode.ACCOUNT_FROZEN
            "COMPANY_NOT_FOUND", "NOT_FOUND" -> CompaniesErrorCode.COMPANY_NOT_FOUND
            "STATE_CONFLICT" -> CompaniesErrorCode.STATE_CONFLICT
            "VALIDATION_ERROR" -> CompaniesErrorCode.VALIDATION_ERROR
            "IDEMPOTENCY_REQUEST_IN_PROGRESS" -> CompaniesErrorCode.IDEMPOTENCY_REQUEST_IN_PROGRESS
            "IDEMPOTENCY_KEY_PAYLOAD_MISMATCH" -> CompaniesErrorCode.IDEMPOTENCY_KEY_PAYLOAD_MISMATCH
            "RESOURCE_LOCKED" -> CompaniesErrorCode.RESOURCE_LOCKED
            "RATE_LIMITED" -> CompaniesErrorCode.RATE_LIMITED
            else ->
                when (statusCode) {
                    403 -> CompaniesErrorCode.PERMISSION_DENIED
                    404 -> CompaniesErrorCode.COMPANY_NOT_FOUND
                    409 -> CompaniesErrorCode.STATE_CONFLICT
                    422 -> CompaniesErrorCode.VALIDATION_ERROR
                    423 -> CompaniesErrorCode.RESOURCE_LOCKED
                    429 -> CompaniesErrorCode.RATE_LIMITED
                    else -> CompaniesErrorCode.UNKNOWN
                }
        }
}
