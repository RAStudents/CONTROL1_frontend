package studio.acmenra.control.feature.companies.data.datasource

import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import studio.acmenra.control.core.access.data.model.AccessRestrictionDto
import studio.acmenra.control.core.access.domain.model.CompanyStatus
import studio.acmenra.control.core.access.domain.model.RestrictionType
import studio.acmenra.control.core.network.model.NetworkError
import studio.acmenra.control.core.network.model.NetworkResult
import studio.acmenra.control.core.ui.time.CalendarDateCodec
import studio.acmenra.control.core.ui.time.ensureTimezoneDatabaseInitialized
import studio.acmenra.control.feature.companies.data.model.CompaniesDashboardResponseDto
import studio.acmenra.control.feature.companies.data.model.CompanyDevicesHealthDto
import studio.acmenra.control.feature.companies.data.model.CreateCompanyRequestDto
import studio.acmenra.control.feature.companies.data.model.FreezeCompanyRequestDto
import studio.acmenra.control.feature.companies.data.model.UpdateCompanyRequestDto
import studio.acmenra.control.feature.companies.data.model.VendorCompanyCardDto
import kotlin.time.Instant

class MockCompaniesDataStore {
    private val mutex = Mutex()
    private var revision = 1L
    private var nextCompanySeq = 10
    private var referenceNow: Instant = Instant.parse("2026-12-04T12:00:00Z")

    private val frozenEmails =
        mutableSetOf(
            "frozen@amber.ru",
            "oleg.frozen@amber.ru",
        )

    private val idempotencyStore =
        mutableMapOf<String, Pair<String, NetworkResult<VendorCompanyCardDto>>>()

    private val companies =
        linkedMapOf(
            "comp_1" to
                VendorCompanyCardDto(
                    id = "comp_1",
                    name = "Амбер Логистика",
                    businessTimezone = "Europe/Moscow",
                    status = CompanyStatus.ACTIVE,
                    restriction = null,
                    isBillingExpired = false,
                    expiresAt = "2028-08-15",
                    activeEmployeesCount = 3,
                    maxEmployees = 30,
                    devicesSummary = CompanyDevicesHealthDto(warningCount = 2, unknownCount = 1, onlineOkCount = 7),
                ),
            "comp_2" to
                VendorCompanyCardDto(
                    id = "comp_2",
                    name = "Северная Кухня",
                    businessTimezone = "Asia/Yekaterinburg",
                    status = CompanyStatus.ACTIVE,
                    restriction = null,
                    isBillingExpired = false,
                    expiresAt = "2026-12-08",
                    activeEmployeesCount = 3,
                    maxEmployees = 25,
                    devicesSummary = CompanyDevicesHealthDto(onlineOkCount = 10),
                ),
            "comp_3" to
                VendorCompanyCardDto(
                    id = "comp_3",
                    name = "ТехноСклад",
                    businessTimezone = "UTC",
                    status = CompanyStatus.RESTRICTED,
                    restriction =
                        AccessRestrictionDto(
                            type = RestrictionType.ADMIN_BLOCKED,
                            reason = "Плановая проверка доступа",
                            untilAt = null,
                            supportContact = "vendor@control.studio",
                        ),
                    isBillingExpired = false,
                    expiresAt = "2027-05-01",
                    activeEmployeesCount = 3,
                    maxEmployees = 10,
                    devicesSummary = CompanyDevicesHealthDto(onlineOkCount = 6),
                ),
            "comp_4" to
                VendorCompanyCardDto(
                    id = "comp_4",
                    name = "Альфа-Логистика",
                    businessTimezone = "Europe/Moscow",
                    status = CompanyStatus.RESTRICTED,
                    restriction =
                        AccessRestrictionDto(
                            type = RestrictionType.BILLING_DEBT,
                            reason = "Истёк оплаченный период",
                            untilAt = null,
                            supportContact = "billing@control.studio",
                        ),
                    isBillingExpired = true,
                    expiresAt = "2026-12-01",
                    activeEmployeesCount = 12,
                    maxEmployees = 15,
                    devicesSummary = CompanyDevicesHealthDto(onlineOkCount = 8),
                ),
            "comp_5" to
                VendorCompanyCardDto(
                    id = "comp_5",
                    name = "ЗИМ-Строй",
                    businessTimezone = "Europe/Moscow",
                    status = CompanyStatus.ACTIVE,
                    restriction = null,
                    isBillingExpired = false,
                    expiresAt = "2030-12-12",
                    activeEmployeesCount = 20,
                    maxEmployees = 30,
                    devicesSummary =
                        CompanyDevicesHealthDto(
                            errorCount = 2,
                            warningCount = 1,
                            unknownCount = 3,
                            onlineOkCount = 4,
                        ),
                ),
            "comp_6" to
                VendorCompanyCardDto(
                    id = "comp_6",
                    name = "Север-Транс",
                    businessTimezone = "Europe/Samara",
                    status = CompanyStatus.ACTIVE,
                    restriction = null,
                    isBillingExpired = false,
                    expiresAt = null,
                    activeEmployeesCount = 9,
                    maxEmployees = 25,
                    devicesSummary = CompanyDevicesHealthDto(onlineOkCount = 12),
                ),
        )

    suspend fun setReferenceNow(instant: Instant) {
        mutex.withLock {
            referenceNow = instant
        }
    }

    suspend fun addFrozenAccountEmail(email: String) {
        mutex.withLock {
            frozenEmails += email.trim().lowercase()
        }
    }

    suspend fun getDashboard(ifNoneMatch: String?): NetworkResult<DashboardFetchResult> =
        mutex.withLock {
            val currentEtag = currentEtag()
            if (!ifNoneMatch.isNullOrBlank() && ifNoneMatch == currentEtag) {
                return@withLock NetworkResult.Success(DashboardFetchResult.NotModified, statusCode = 304)
            }
            NetworkResult.Success(
                data =
                    DashboardFetchResult.Ok(
                        snapshot =
                            CompaniesDashboardResponseDto(
                                serverTime = referenceNow.toString(),
                                companies = companies.values.toList(),
                            ),
                        etag = currentEtag,
                    ),
                statusCode = 200,
            )
        }

    suspend fun createCompany(
        request: CreateCompanyRequestDto,
        idempotencyKey: String,
    ): NetworkResult<VendorCompanyCardDto> =
        mutex.withLock {
            val opKey = "create:$idempotencyKey"
            val sig = request.toString()
            idempotencyStore[opKey]?.let { (storedSig, storedResult) ->
                if (storedSig != sig) {
                    return@withLock validationError(
                        code = "IDEMPOTENCY_KEY_PAYLOAD_MISMATCH",
                        message = "Idempotency key payload mismatch",
                    )
                }
                return@withLock storedResult
            }

            val name = request.name.trim()
            val tz = request.businessTimezone.trim()
            val email = request.responsibleEmail.trim().lowercase()
            val fullName = request.responsibleFullName.trim()
            val invalidFields = mutableListOf<String>()
            if (name.isEmpty()) invalidFields += "name"
            if (!isValidTimezone(tz)) invalidFields += "business_timezone"
            if (request.maxEmployees < 1) invalidFields += "max_employees"
            if (!isValidEmail(email)) invalidFields += "responsible_email"
            if (fullName.isEmpty()) invalidFields += "responsible_full_name"

            val today = CalendarDateCodec.todayIn(tz.ifBlank { "UTC" }, referenceNow)
            val parsedExpiresAt = parseAndValidateDate(request.expiresAt, today, invalidFields)
            if (invalidFields.isNotEmpty()) {
                return@withLock validationError(
                    message = "Validation failed",
                    invalidFields = invalidFields,
                )
            }

            if (email in frozenEmails) {
                return@withLock error(409, "ACCOUNT_FROZEN", "Responsible account is frozen")
            }

            val created =
                VendorCompanyCardDto(
                    id = "comp_${++nextCompanySeq}",
                    name = name,
                    businessTimezone = tz,
                    status = CompanyStatus.ACTIVE,
                    restriction = null,
                    isBillingExpired = false,
                    expiresAt = parsedExpiresAt?.let(CalendarDateCodec::format),
                    activeEmployeesCount = 1,
                    maxEmployees = request.maxEmployees,
                    devicesSummary = CompanyDevicesHealthDto(),
                )
            companies[created.id] = created
            revision++
            val res = NetworkResult.Success(created, statusCode = 201)
            idempotencyStore[opKey] = sig to res
            res
        }

    suspend fun updateCompany(
        companyId: String,
        request: UpdateCompanyRequestDto,
    ): NetworkResult<VendorCompanyCardDto> =
        mutex.withLock {
            val existing = companies[companyId] ?: return@withLock notFound(companyId)
            val invalidFields = mutableListOf<String>()
            val nextName =
                if (request.name != null) {
                    val trimmed = request.name.trim()
                    if (trimmed.isEmpty()) invalidFields += "name"
                    trimmed
                } else {
                    existing.name
                }
            val nextTimezone =
                if (request.businessTimezone != null) {
                    val trimmed = request.businessTimezone.trim()
                    if (!isValidTimezone(trimmed)) invalidFields += "business_timezone"
                    trimmed
                } else {
                    existing.businessTimezone
                }
            val nextMaxEmployees =
                if (request.maxEmployees != null) {
                    if (request.maxEmployees < 1) invalidFields += "max_employees"
                    request.maxEmployees
                } else {
                    existing.maxEmployees
                }

            val today = CalendarDateCodec.todayIn(nextTimezone.ifBlank { "UTC" }, referenceNow)
            val existingDate = CalendarDateCodec.parseOrNull(existing.expiresAt)
            val nextDate: LocalDate? =
                when {
                    request.clearExpiresAt -> null
                    request.expiresAt != null -> {
                        val parsed = CalendarDateCodec.parseOrNull(request.expiresAt)
                        if (parsed == null) {
                            invalidFields += "expires_at"
                            null
                        } else if (parsed < today && parsed != existingDate) {
                            invalidFields += "expires_at"
                            null
                        } else {
                            parsed
                        }
                    }

                    else -> existingDate
                }

            if (invalidFields.isNotEmpty()) {
                return@withLock validationError(message = "Validation failed", invalidFields = invalidFields)
            }

            val nextDateExpired = nextDate != null && nextDate < today
            val wasBillingAutoFrozen =
                existing.isBillingExpired &&
                    (
                        existing.status != CompanyStatus.RESTRICTED ||
                            existing.restriction?.type == RestrictionType.BILLING_DEBT
                    )
            val nextStatus: CompanyStatus
            val nextRestriction: AccessRestrictionDto?
            val nextIsBillingExpired: Boolean
            if (wasBillingAutoFrozen && !nextDateExpired) {
                nextStatus = CompanyStatus.ACTIVE
                nextRestriction = null
                nextIsBillingExpired = false
            } else {
                nextStatus = existing.status
                nextRestriction = existing.restriction
                nextIsBillingExpired = nextDateExpired && existing.isBillingExpired
            }

            val updated =
                existing.copy(
                    name = nextName,
                    businessTimezone = nextTimezone,
                    maxEmployees = nextMaxEmployees,
                    expiresAt = nextDate?.let(CalendarDateCodec::format),
                    status = nextStatus,
                    restriction = nextRestriction,
                    isBillingExpired = nextIsBillingExpired,
                )
            companies[companyId] = updated
            revision++
            NetworkResult.Success(updated, statusCode = 200)
        }

    suspend fun freezeCompany(
        companyId: String,
        request: FreezeCompanyRequestDto,
    ): NetworkResult<VendorCompanyCardDto> =
        mutex.withLock {
            val existing = companies[companyId] ?: return@withLock notFound(companyId)
            val invalidFields = mutableListOf<String>()
            val reason = request.reason.trim()
            if (reason.isEmpty()) invalidFields += "reason"
            val parsedUntil =
                request.untilAt?.let { raw ->
                    runCatching { Instant.parse(raw) }.getOrNull().also { parsed ->
                        if (parsed == null) invalidFields += "until_at"
                    }
                }
            if (invalidFields.isNotEmpty()) {
                return@withLock validationError(message = "Validation failed", invalidFields = invalidFields)
            }

            val updated =
                existing.copy(
                    status = CompanyStatus.RESTRICTED,
                    restriction =
                        AccessRestrictionDto(
                            type = request.type,
                            reason = reason,
                            untilAt = parsedUntil?.toString(),
                            supportContact = request.supportContact?.trim()?.takeIf { it.isNotEmpty() },
                        ),
                )
            companies[companyId] = updated
            revision++
            NetworkResult.Success(updated, statusCode = 200)
        }

    suspend fun unfreezeCompany(companyId: String): NetworkResult<VendorCompanyCardDto> =
        mutex.withLock {
            val existing = companies[companyId] ?: return@withLock notFound(companyId)
            val today = CalendarDateCodec.todayIn(existing.businessTimezone, referenceNow)
            val existingDate = CalendarDateCodec.parseOrNull(existing.expiresAt)
            val dateExpired = existingDate != null && existingDate < today
            if (existing.isBillingExpired || dateExpired) {
                return@withLock error(
                    409,
                    "STATE_CONFLICT",
                    "Cannot unfreeze company while expiry date is in the past",
                )
            }
            val updated =
                existing.copy(
                    status = CompanyStatus.ACTIVE,
                    restriction = null,
                    isBillingExpired = false,
                )
            companies[companyId] = updated
            revision++
            NetworkResult.Success(updated, statusCode = 200)
        }

    private fun parseAndValidateDate(
        raw: String?,
        today: LocalDate,
        invalidFields: MutableList<String>,
    ): LocalDate? {
        if (raw == null) return null
        val parsed = CalendarDateCodec.parseOrNull(raw)
        if (parsed == null || parsed < today) {
            invalidFields += "expires_at"
            return null
        }
        return parsed
    }

    private fun isValidTimezone(zoneId: String): Boolean {
        if (zoneId.isBlank()) return false
        ensureTimezoneDatabaseInitialized()
        return runCatching { TimeZone.of(zoneId) }.isSuccess
    }

    private fun isValidEmail(email: String): Boolean {
        val at = email.indexOf('@')
        return at > 0 && at < email.lastIndex && !email.contains(' ')
    }

    private fun currentEtag(): String = "\"companies-rev-$revision\""

    private fun notFound(companyId: String): NetworkResult.Failure =
        error(404, "COMPANY_NOT_FOUND", "Company $companyId not found")

    private fun validationError(
        code: String = "VALIDATION_ERROR",
        message: String,
        invalidFields: List<String> = emptyList(),
    ): NetworkResult.Failure {
        val fieldsJson = invalidFields.joinToString(",") { "\"$it\"" }
        return NetworkResult.Failure(
            NetworkError.Http(
                statusCode = 422,
                message = message,
                errorBody = """{"error_code":"$code","message":"$message","invalid_fields":[$fieldsJson]}""",
            ),
        )
    }

    private fun error(
        statusCode: Int,
        code: String,
        message: String,
    ): NetworkResult.Failure =
        NetworkResult.Failure(
            NetworkError.Http(
                statusCode = statusCode,
                message = message,
                errorBody = """{"error_code":"$code","message":"$message"}""",
            ),
        )
}
