package studio.acmenra.control.feature.companies.domain.usecase

import studio.acmenra.control.feature.companies.domain.model.CompaniesOperationResult
import studio.acmenra.control.feature.companies.domain.model.CompanyDashboardItem
import studio.acmenra.control.feature.companies.domain.model.CreateCompanyRequest

interface CreateCompanyUseCase {
    suspend operator fun invoke(request: CreateCompanyRequest): CompaniesOperationResult<CompanyDashboardItem>
}
