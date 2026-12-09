package studio.acmenra.control.feature.companies.data.datasource

import studio.acmenra.control.core.network.model.NetworkResult
import studio.acmenra.control.feature.companies.data.model.CompaniesDashboardResponseDto
import studio.acmenra.control.feature.companies.data.model.CreateCompanyRequestDto
import studio.acmenra.control.feature.companies.data.model.FreezeCompanyRequestDto
import studio.acmenra.control.feature.companies.data.model.UpdateCompanyRequestDto
import studio.acmenra.control.feature.companies.data.model.VendorCompanyCardDto

sealed interface DashboardFetchResult {
    data class Ok(
        val snapshot: CompaniesDashboardResponseDto,
        val etag: String?,
    ) : DashboardFetchResult

    data object NotModified : DashboardFetchResult
}

interface CompaniesRemoteDataSource {
    suspend fun getDashboard(ifNoneMatch: String? = null): NetworkResult<DashboardFetchResult>

    suspend fun createCompany(
        request: CreateCompanyRequestDto,
        idempotencyKey: String,
    ): NetworkResult<VendorCompanyCardDto>

    suspend fun updateCompany(
        companyId: String,
        request: UpdateCompanyRequestDto,
    ): NetworkResult<VendorCompanyCardDto>

    suspend fun freezeCompany(
        companyId: String,
        request: FreezeCompanyRequestDto,
    ): NetworkResult<VendorCompanyCardDto>

    suspend fun unfreezeCompany(companyId: String): NetworkResult<VendorCompanyCardDto>
}
