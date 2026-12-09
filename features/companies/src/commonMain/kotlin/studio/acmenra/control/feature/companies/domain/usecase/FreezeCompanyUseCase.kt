package studio.acmenra.control.feature.companies.domain.usecase

import studio.acmenra.control.feature.companies.domain.model.CompaniesOperationResult
import studio.acmenra.control.feature.companies.domain.model.CompanyDashboardItem
import studio.acmenra.control.feature.companies.domain.model.FreezeCompanyRequest

interface FreezeCompanyUseCase {
    suspend operator fun invoke(
        companyId: String,
        request: FreezeCompanyRequest,
    ): CompaniesOperationResult<CompanyDashboardItem>
}
