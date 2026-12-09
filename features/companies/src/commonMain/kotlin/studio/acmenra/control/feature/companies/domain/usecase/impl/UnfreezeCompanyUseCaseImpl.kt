package studio.acmenra.control.feature.companies.domain.usecase.impl

import studio.acmenra.control.feature.companies.domain.model.CompaniesOperationResult
import studio.acmenra.control.feature.companies.domain.model.CompanyDashboardItem
import studio.acmenra.control.feature.companies.domain.repository.CompaniesRepository
import studio.acmenra.control.feature.companies.domain.usecase.UnfreezeCompanyUseCase

class UnfreezeCompanyUseCaseImpl(
    private val repository: CompaniesRepository,
) : UnfreezeCompanyUseCase {
    override suspend fun invoke(companyId: String): CompaniesOperationResult<CompanyDashboardItem> =
        repository.unfreezeCompany(companyId)
}
