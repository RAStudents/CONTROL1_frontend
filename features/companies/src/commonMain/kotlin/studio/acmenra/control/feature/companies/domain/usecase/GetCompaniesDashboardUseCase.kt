package studio.acmenra.control.feature.companies.domain.usecase

import studio.acmenra.control.feature.companies.domain.model.CompaniesDashboardSnapshot
import studio.acmenra.control.feature.companies.domain.model.CompaniesOperationResult

interface GetCompaniesDashboardUseCase {
    suspend operator fun invoke(forceRefresh: Boolean = false): CompaniesOperationResult<CompaniesDashboardSnapshot>
}
