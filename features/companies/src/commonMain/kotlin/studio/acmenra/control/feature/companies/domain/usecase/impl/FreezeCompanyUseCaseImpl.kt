package studio.acmenra.control.feature.companies.domain.usecase.impl

import studio.acmenra.control.feature.companies.domain.model.CompaniesOperationResult
import studio.acmenra.control.feature.companies.domain.model.CompanyDashboardItem
import studio.acmenra.control.feature.companies.domain.model.FreezeCompanyRequest
import studio.acmenra.control.feature.companies.domain.repository.CompaniesRepository
import studio.acmenra.control.feature.companies.domain.usecase.FreezeCompanyUseCase

class FreezeCompanyUseCaseImpl(
    private val repository: CompaniesRepository,
) : FreezeCompanyUseCase {
    override suspend fun invoke(
        companyId: String,
        request: FreezeCompanyRequest,
    ): CompaniesOperationResult<CompanyDashboardItem> = repository.freezeCompany(companyId, request)
}
