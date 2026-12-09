package studio.acmenra.control.feature.companies.domain.usecase

import studio.acmenra.control.feature.companies.domain.model.CompaniesOperationResult
import studio.acmenra.control.feature.companies.domain.model.CompanyDashboardItem

interface UnfreezeCompanyUseCase {
    suspend operator fun invoke(companyId: String): CompaniesOperationResult<CompanyDashboardItem>
}
