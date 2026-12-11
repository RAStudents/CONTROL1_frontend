package studio.acmenra.control.core.access.di

import org.koin.core.qualifier.named
import org.koin.dsl.module
import studio.acmenra.control.core.access.data.datasource.AccessLocalDataSource
import studio.acmenra.control.core.access.data.datasource.AccessRemoteDataSource
import studio.acmenra.control.core.access.data.datasource.InMemoryAccessLocalDataSource
import studio.acmenra.control.core.access.data.datasource.KtorAccessRemoteDataSource
import studio.acmenra.control.core.access.data.mapper.AccessMapper
import studio.acmenra.control.core.access.data.model.GlobalContextResponseDto
import studio.acmenra.control.core.access.data.parser.JsonAccessErrorParser
import studio.acmenra.control.core.access.data.repository.AccessRepositoryImpl
import studio.acmenra.control.core.access.domain.AccessInvalidationCoordinator
import studio.acmenra.control.core.access.domain.AccessManager
import studio.acmenra.control.core.access.domain.TenantContextCoordinator
import studio.acmenra.control.core.access.domain.concurrent.TenantSingleFlight
import studio.acmenra.control.core.access.domain.model.GlobalPermission
import studio.acmenra.control.core.access.domain.parser.AccessErrorParser
import studio.acmenra.control.core.access.domain.repository.AccessRepository
import studio.acmenra.control.core.access.domain.usecase.CheckPermissionUseCase
import studio.acmenra.control.core.access.domain.usecase.EnsureTenantContextUseCase
import studio.acmenra.control.core.access.domain.usecase.ObserveGlobalAccessUseCase
import studio.acmenra.control.core.access.domain.usecase.ObserveTenantContextUseCase
import studio.acmenra.control.core.access.domain.usecase.RefreshGlobalAccessUseCase
import studio.acmenra.control.core.access.domain.usecase.RefreshTenantUseCase
import studio.acmenra.control.core.access.domain.usecase.SelectTenantUseCase
import studio.acmenra.control.core.access.domain.usecase.impl.CheckPermissionUseCaseImpl
import studio.acmenra.control.core.access.domain.usecase.impl.EnsureTenantContextUseCaseImpl
import studio.acmenra.control.core.access.domain.usecase.impl.ObserveGlobalAccessUseCaseImpl
import studio.acmenra.control.core.access.domain.usecase.impl.ObserveTenantContextUseCaseImpl
import studio.acmenra.control.core.access.domain.usecase.impl.RefreshGlobalAccessUseCaseImpl
import studio.acmenra.control.core.access.domain.usecase.impl.RefreshTenantUseCaseImpl
import studio.acmenra.control.core.access.domain.usecase.impl.SelectTenantUseCaseImpl
import studio.acmenra.control.core.network.auth.AccessInvalidationDispatcher
import studio.acmenra.control.core.network.model.NetworkResult
import studio.acmenra.control.core.network.model.map

fun createAccessDataModule(
    grantMockGlobalUsersManage: Boolean = false,
    grantMockCompaniesPermissions: Boolean = false,
) = module {
    single { AccessMapper() }
    single<AccessErrorParser> { JsonAccessErrorParser(mapper = get()) }
    single<AccessLocalDataSource> { InMemoryAccessLocalDataSource() }
    single<AccessRemoteDataSource> {
        val remote = KtorAccessRemoteDataSource(httpClient = get(named("api")))
        val extraPermissions =
            buildSet {
                if (grantMockGlobalUsersManage) {
                    add(GlobalPermission.GLOBAL_USERS_MANAGE)
                }
                if (grantMockCompaniesPermissions) {
                    addAll(GlobalPermission.COMPANY_DASHBOARD_PERMISSIONS)
                }
            }
        if (extraPermissions.isNotEmpty()) {
            MockGlobalPermissionsAccessDecorator(
                delegate = remote,
                extraPermissions = extraPermissions,
                grantBrowseAllCompanies = grantMockCompaniesPermissions,
            )
        } else {
            remote
        }
    }
    single<AccessRepository> {
        AccessRepositoryImpl(
            remoteDataSource = get(),
            localDataSource = get(),
            mapper = get(),
        )
    }
}

val accessDataModule = createAccessDataModule()

private class MockGlobalPermissionsAccessDecorator(
    private val delegate: AccessRemoteDataSource,
    private val extraPermissions: Set<GlobalPermission>,
    private val grantBrowseAllCompanies: Boolean,
) : AccessRemoteDataSource by delegate {
    override suspend fun getGlobalContext(): NetworkResult<GlobalContextResponseDto> =
        delegate.getGlobalContext().map { dto ->
            dto.copy(
                globalPermissions = dto.globalPermissions + extraPermissions,
                canBrowseAllCompanies = dto.canBrowseAllCompanies || grantBrowseAllCompanies,
            )
        }
}

val accessDomainModule =
    module {
        single { TenantSingleFlight() }
        single {
            AccessManager(
                accessRepository = get(),
                sessionManager = get(),
                errorParser = get(),
            )
        }
        single {
            TenantContextCoordinator(
                accessRepository = get(),
                accessManager = get(),
                sessionManager = get(),
                errorParser = get(),
                singleFlight = get(),
            )
        }
        single(createdAtStart = true) {
            AccessInvalidationCoordinator(
                accessManager = get(),
                tenantCoordinator = get(),
                sessionManager = get(),
            ).also { coordinator ->
                get<AccessInvalidationDispatcher>().addListener(coordinator)
            }
        }
        factory<ObserveGlobalAccessUseCase> {
            ObserveGlobalAccessUseCaseImpl(
                accessManager = get(),
            )
        }
        factory<ObserveTenantContextUseCase> {
            ObserveTenantContextUseCaseImpl(
                coordinator = get(),
            )
        }
        factory<SelectTenantUseCase> {
            SelectTenantUseCaseImpl(
                coordinator = get(),
            )
        }
        factory<EnsureTenantContextUseCase> {
            EnsureTenantContextUseCaseImpl(
                coordinator = get(),
            )
        }
        factory<RefreshTenantUseCase> {
            RefreshTenantUseCaseImpl(
                coordinator = get(),
            )
        }
        factory<RefreshGlobalAccessUseCase> {
            RefreshGlobalAccessUseCaseImpl(
                accessManager = get(),
            )
        }
        factory<CheckPermissionUseCase> {
            CheckPermissionUseCaseImpl(
                coordinator = get(),
            )
        }
    }

fun createAccessModule(
    grantMockGlobalUsersManage: Boolean = false,
    grantMockCompaniesPermissions: Boolean = false,
) = module {
    includes(
        createAccessDataModule(
            grantMockGlobalUsersManage = grantMockGlobalUsersManage,
            grantMockCompaniesPermissions = grantMockCompaniesPermissions,
        ),
        accessDomainModule,
    )
}

val accessModule = createAccessModule()
