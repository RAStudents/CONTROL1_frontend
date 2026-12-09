package studio.acmenra.control.feature.companies.domain.repository

import studio.acmenra.control.feature.companies.domain.model.CompaniesDashboardSnapshot
import studio.acmenra.control.feature.companies.domain.model.CompaniesOperationResult
import studio.acmenra.control.feature.companies.domain.model.CompanyDashboardItem
import studio.acmenra.control.feature.companies.domain.model.CreateCompanyRequest
import studio.acmenra.control.feature.companies.domain.model.FreezeCompanyRequest
import studio.acmenra.control.feature.companies.domain.model.UpdateCompanyRequest

interface CompaniesRepository {
    suspend fun getDashboard(forceRefresh: Boolean = false): CompaniesOperationResult<CompaniesDashboardSnapshot>

    suspend fun createCompany(request: CreateCompanyRequest): CompaniesOperationResult<CompanyDashboardItem>

    suspend fun updateCompany(
        companyId: String,
        request: UpdateCompanyRequest,
    ): CompaniesOperationResult<CompanyDashboardItem>

    suspend fun freezeCompany(
        companyId: String,
        request: FreezeCompanyRequest,
    ): CompaniesOperationResult<CompanyDashboardItem>

    suspend fun unfreezeCompany(companyId: String): CompaniesOperationResult<CompanyDashboardItem>
}
