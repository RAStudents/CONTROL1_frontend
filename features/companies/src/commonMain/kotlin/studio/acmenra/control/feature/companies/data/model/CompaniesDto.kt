package studio.acmenra.control.feature.companies.data.model

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import studio.acmenra.control.core.access.data.model.AccessRestrictionDto
import studio.acmenra.control.core.access.data.serializer.SafeCompanyStatusSerializer
import studio.acmenra.control.core.access.domain.model.CompanyStatus
import studio.acmenra.control.core.access.domain.model.RestrictionType

@Serializable
data class CompaniesDashboardResponseDto(
    @SerialName("server_time")
    val serverTime: String,
    @SerialName("companies")
    val companies: List<VendorCompanyCardDto> = emptyList(),
)

@Serializable
data class VendorCompanyCardDto(
    @SerialName("id")
    val id: String,
    @SerialName("name")
    val name: String,
    @SerialName("business_timezone")
    val businessTimezone: String = "UTC",
    @SerialName("status")
    @Serializable(with = SafeCompanyStatusSerializer::class)
    val status: CompanyStatus = CompanyStatus.UNKNOWN,
    @SerialName("restriction")
    val restriction: AccessRestrictionDto? = null,
    @SerialName("is_billing_expired")
    val isBillingExpired: Boolean = false,
    @SerialName("expires_at")
    val expiresAt: String? = null,
    @SerialName("active_employees_count")
    val activeEmployeesCount: Int = 0,
    @SerialName("max_employees")
    val maxEmployees: Int = 1,
    @SerialName("devices_summary")
    val devicesSummary: CompanyDevicesHealthDto = CompanyDevicesHealthDto(),
)

@Serializable
data class CompanyDevicesHealthDto(
    @SerialName("error_count")
    val errorCount: Int = 0,
    @SerialName("warning_count")
    val warningCount: Int = 0,
    @SerialName("unknown_count")
    val unknownCount: Int = 0,
    @SerialName("online_ok_count")
    val onlineOkCount: Int = 0,
)

@Serializable
data class CreateCompanyRequestDto(
    @SerialName("name")
    val name: String,
    @SerialName("business_timezone")
    val businessTimezone: String,
    @SerialName("max_employees")
    val maxEmployees: Int,
    @SerialName("expires_at")
    val expiresAt: String? = null,
    @SerialName("responsible_email")
    val responsibleEmail: String,
    @SerialName("responsible_full_name")
    val responsibleFullName: String,
    @SerialName("responsible_position")
    val responsiblePosition: String? = null,
)

@Serializable
data class UpdateCompanyRequestDto(
    @SerialName("name")
    val name: String? = null,
    @SerialName("business_timezone")
    val businessTimezone: String? = null,
    @SerialName("max_employees")
    val maxEmployees: Int? = null,
    @SerialName("expires_at")
    val expiresAt: String? = null,
    @SerialName("clear_expires_at")
    val clearExpiresAt: Boolean = false,
)

@Serializable
data class FreezeCompanyRequestDto(
    @SerialName("type")
    val type: RestrictionType,
    @SerialName("reason")
    val reason: String,
    @SerialName("until_at")
    val untilAt: String? = null,
    @SerialName("support_contact")
    val supportContact: String? = null,
)

@Serializable
internal data class CompaniesErrorEnvelopeDto(
    @SerialName("error")
    val error: String? = null,
    @SerialName("error_code")
    val errorCode: String? = null,
    @SerialName("message")
    val message: String? = null,
    @SerialName("invalid_fields")
    val invalidFields: List<String> = emptyList(),
)
