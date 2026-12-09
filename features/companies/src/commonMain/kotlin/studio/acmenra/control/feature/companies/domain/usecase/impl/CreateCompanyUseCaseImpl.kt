package studio.acmenra.control.feature.companies.domain.usecase.impl

import studio.acmenra.control.feature.companies.domain.model.CompaniesOperationResult
import studio.acmenra.control.feature.companies.domain.model.CompanyDashboardItem
import studio.acmenra.control.feature.companies.domain.model.CreateCompanyRequest
import studio.acmenra.control.feature.companies.domain.repository.CompaniesRepository
import studio.acmenra.control.feature.companies.domain.usecase.CreateCompanyUseCase

class CreateCompanyUseCaseImpl(
    private val repository: CompaniesRepository,
) : CreateCompanyUseCase {
    override suspend fun invoke(request: CreateCompanyRequest): CompaniesOperationResult<CompanyDashboardItem> =
        repository.createCompany(request)
}
