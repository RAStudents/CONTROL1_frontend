package studio.acmenra.control.feature.companies.data.datasource

import studio.acmenra.control.core.network.model.NetworkResult
import studio.acmenra.control.feature.companies.data.model.CreateCompanyRequestDto
import studio.acmenra.control.feature.companies.data.model.FreezeCompanyRequestDto
import studio.acmenra.control.feature.companies.data.model.UpdateCompanyRequestDto
import studio.acmenra.control.feature.companies.data.model.VendorCompanyCardDto

class MockCompaniesRemoteDataSource(
    private val dataStore: MockCompaniesDataStore,
) : CompaniesRemoteDataSource {
    override suspend fun getDashboard(ifNoneMatch: String?): NetworkResult<DashboardFetchResult> =
        dataStore.getDashboard(ifNoneMatch)

    override suspend fun createCompany(
        request: CreateCompanyRequestDto,
        idempotencyKey: String,
    ): NetworkResult<VendorCompanyCardDto> = dataStore.createCompany(request, idempotencyKey)

    override suspend fun updateCompany(
        companyId: String,
        request: UpdateCompanyRequestDto,
    ): NetworkResult<VendorCompanyCardDto> = dataStore.updateCompany(companyId, request)

    override suspend fun freezeCompany(
        companyId: String,
        request: FreezeCompanyRequestDto,
    ): NetworkResult<VendorCompanyCardDto> = dataStore.freezeCompany(companyId, request)

    override suspend fun unfreezeCompany(companyId: String): NetworkResult<VendorCompanyCardDto> =
        dataStore.unfreezeCompany(companyId)
}
