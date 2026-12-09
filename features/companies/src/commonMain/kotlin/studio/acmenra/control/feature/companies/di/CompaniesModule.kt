package studio.acmenra.control.feature.companies.di

import org.koin.core.module.dsl.viewModel
import org.koin.core.qualifier.named
import org.koin.dsl.module
import studio.acmenra.control.core.network.auth.SessionManager
import studio.acmenra.control.feature.companies.data.datasource.CompaniesRemoteDataSource
import studio.acmenra.control.feature.companies.data.datasource.KtorCompaniesRemoteDataSource
import studio.acmenra.control.feature.companies.data.datasource.MockCompaniesDataStore
import studio.acmenra.control.feature.companies.data.datasource.MockCompaniesRemoteDataSource
import studio.acmenra.control.feature.companies.data.mapper.CompaniesDtoMapper
import studio.acmenra.control.feature.companies.data.repository.CompaniesRepositoryImpl
import studio.acmenra.control.feature.companies.domain.repository.CompaniesRepository
import studio.acmenra.control.feature.companies.domain.usecase.CreateCompanyUseCase
import studio.acmenra.control.feature.companies.domain.usecase.FreezeCompanyUseCase
import studio.acmenra.control.feature.companies.domain.usecase.GetCompaniesDashboardUseCase
import studio.acmenra.control.feature.companies.domain.usecase.UnfreezeCompanyUseCase
import studio.acmenra.control.feature.companies.domain.usecase.UpdateCompanyUseCase
import studio.acmenra.control.feature.companies.domain.usecase.impl.CreateCompanyUseCaseImpl
import studio.acmenra.control.feature.companies.domain.usecase.impl.FreezeCompanyUseCaseImpl
import studio.acmenra.control.feature.companies.domain.usecase.impl.GetCompaniesDashboardUseCaseImpl
import studio.acmenra.control.feature.companies.domain.usecase.impl.UnfreezeCompanyUseCaseImpl
import studio.acmenra.control.feature.companies.domain.usecase.impl.UpdateCompanyUseCaseImpl
import studio.acmenra.control.feature.companies.presentation.CompaniesDashboardViewModel

val companiesCommonModule =
    module {
        factory<GetCompaniesDashboardUseCase> { GetCompaniesDashboardUseCaseImpl(repository = get()) }
        factory<CreateCompanyUseCase> { CreateCompanyUseCaseImpl(repository = get()) }
        factory<UpdateCompanyUseCase> { UpdateCompanyUseCaseImpl(repository = get()) }
        factory<FreezeCompanyUseCase> { FreezeCompanyUseCaseImpl(repository = get()) }
        factory<UnfreezeCompanyUseCase> { UnfreezeCompanyUseCaseImpl(repository = get()) }
        viewModel {
            CompaniesDashboardViewModel(
                observeGlobalAccessUseCase = get(),
                refreshGlobalAccessUseCase = get(),
                observeTenantContextUseCase = get(),
                refreshTenantUseCase = get(),
                getCompaniesDashboardUseCase = get(),
                createCompanyUseCase = get(),
                updateCompanyUseCase = get(),
                freezeCompanyUseCase = get(),
                unfreezeCompanyUseCase = get(),
            )
        }
    }

val companiesKtorModule =
    module {
        single { CompaniesDtoMapper() }
        single<CompaniesRemoteDataSource> {
            KtorCompaniesRemoteDataSource(httpClient = get(named("api")))
        }
        single<CompaniesRepository> {
            val sessionManager = get<SessionManager>()
            CompaniesRepositoryImpl(
                remoteDataSource = get(),
                mapper = get(),
                sessionRevisionProvider = { sessionManager.currentRevision() },
            )
        }
    }

val companiesModule =
    module {
        includes(companiesCommonModule, companiesKtorModule)
    }

val companiesMockModule =
    module {
        single { CompaniesDtoMapper() }
        single { MockCompaniesDataStore() }
        single<CompaniesRemoteDataSource>(named("mock")) {
            MockCompaniesRemoteDataSource(dataStore = get())
        }
        single<CompaniesRepository>(named("mock")) {
            val sessionManager = getOrNull<SessionManager>()
            CompaniesRepositoryImpl(
                remoteDataSource = get(named("mock")),
                mapper = get(),
                sessionRevisionProvider = { sessionManager?.currentRevision() ?: 0L },
            )
        }
    }

val companiesMockEnvironmentModule =
    module {
        includes(companiesCommonModule, companiesMockModule)

        single<CompaniesRemoteDataSource> {
            get<CompaniesRemoteDataSource>(named("mock"))
        }

        single<CompaniesRepository> {
            get<CompaniesRepository>(named("mock"))
        }
    }
