package studio.acmenra.control.feature.companies.domain.usecase.impl

import studio.acmenra.control.feature.companies.domain.model.CompaniesDashboardSnapshot
import studio.acmenra.control.feature.companies.domain.model.CompaniesOperationResult
import studio.acmenra.control.feature.companies.domain.repository.CompaniesRepository
import studio.acmenra.control.feature.companies.domain.usecase.GetCompaniesDashboardUseCase

class GetCompaniesDashboardUseCaseImpl(
    private val repository: CompaniesRepository,
) : GetCompaniesDashboardUseCase {
    override suspend fun invoke(forceRefresh: Boolean): CompaniesOperationResult<CompaniesDashboardSnapshot> =
        repository.getDashboard(forceRefresh = forceRefresh)
}
