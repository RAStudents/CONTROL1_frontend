package studio.acmenra.control.feature.companies.domain.usecase.impl

import studio.acmenra.control.feature.companies.domain.model.CompaniesOperationResult
import studio.acmenra.control.feature.companies.domain.model.CompanyDashboardItem
import studio.acmenra.control.feature.companies.domain.model.UpdateCompanyRequest
import studio.acmenra.control.feature.companies.domain.repository.CompaniesRepository
import studio.acmenra.control.feature.companies.domain.usecase.UpdateCompanyUseCase

class UpdateCompanyUseCaseImpl(
    private val repository: CompaniesRepository,
) : UpdateCompanyUseCase {
    override suspend fun invoke(
        companyId: String,
        request: UpdateCompanyRequest,
    ): CompaniesOperationResult<CompanyDashboardItem> = repository.updateCompany(companyId, request)
}
