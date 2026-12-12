package studio.acmenra.control.di

import org.koin.core.qualifier.named
import org.koin.dsl.module
import studio.acmenra.control.core.access.di.createAccessModule
import studio.acmenra.control.core.access.domain.model.CompanyStatus
import studio.acmenra.control.core.access.domain.model.GlobalAccessState
import studio.acmenra.control.core.access.domain.usecase.ObserveGlobalAccessUseCase
import studio.acmenra.control.core.network.di.networkModule
import studio.acmenra.control.core.ui.notice.coreUiModule
import studio.acmenra.control.feature.audit.di.createAuditModule
import studio.acmenra.control.feature.auth.di.authModule
import studio.acmenra.control.feature.companies.di.companiesMockEnvironmentModule
import studio.acmenra.control.feature.companies.di.companiesModule
import studio.acmenra.control.feature.devices.di.devicesMockEnvironmentModule
import studio.acmenra.control.feature.devices.di.devicesModule
import studio.acmenra.control.feature.events.di.eventsModule
import studio.acmenra.control.feature.statistics.KtorStatisticsRepository
import studio.acmenra.control.feature.statistics.MockStatisticsRepository
import studio.acmenra.control.feature.statistics.StatisticsCompany
import studio.acmenra.control.feature.statistics.StatisticsRepository
import studio.acmenra.control.feature.users.di.usersMockEnvironmentModule
import studio.acmenra.control.feature.users.di.usersModule

fun createAppModule(
    useMockDevices: Boolean = false,
    useMockUsers: Boolean = false,
    useMockCompanies: Boolean = false,
    useMockAudit: Boolean = false,
    useMockStatistics: Boolean = false,
) = module {
    single<StatisticsRepository> {
        if (useMockStatistics) {
            val access = get<ObserveGlobalAccessUseCase>()()
            MockStatisticsRepository(companies = {
                (access.value as? GlobalAccessState.Ready)
                    ?.context
                    ?.memberCompanies
                    .orEmpty()
                    .filter { it.status == CompanyStatus.ACTIVE }
                    .map { StatisticsCompany(it.id, it.name, canExport = true) }
            })
        } else {
            KtorStatisticsRepository(get(named("api")))
        }
    }
    includes(
        networkModule,
        createAccessModule(
            grantMockGlobalUsersManage = useMockUsers,
            grantMockCompaniesPermissions = useMockCompanies,
        ),
        authModule,
        createAuditModule(useMock = useMockAudit),
        eventsModule,
        if (useMockDevices) devicesMockEnvironmentModule else devicesModule,
        if (useMockUsers) usersMockEnvironmentModule else usersModule,
        if (useMockCompanies) companiesMockEnvironmentModule else companiesModule,
        coreUiModule,
    )
}

// Enable the feature mocks here. Authentication and company access still use the server.
val appModule =
    createAppModule(
        useMockDevices = true,
        useMockUsers = true,
        useMockCompanies = true,
        useMockAudit = true,
        useMockStatistics = true,
    )
