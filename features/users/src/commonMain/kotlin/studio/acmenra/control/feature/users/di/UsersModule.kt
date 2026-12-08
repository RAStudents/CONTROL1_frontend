package studio.acmenra.control.feature.users.di

import org.koin.core.module.dsl.viewModel
import org.koin.core.qualifier.named
import org.koin.dsl.module
import studio.acmenra.control.core.access.domain.AccessManager
import studio.acmenra.control.core.access.domain.TenantContextCoordinator
import studio.acmenra.control.core.access.domain.model.GlobalAccessState
import studio.acmenra.control.core.access.domain.model.TenantContextState
import studio.acmenra.control.core.network.auth.SessionManager
import studio.acmenra.control.feature.users.data.datasource.KtorUsersRemoteDataSource
import studio.acmenra.control.feature.users.data.datasource.MockActorContext
import studio.acmenra.control.feature.users.data.datasource.MockUsersDataStore
import studio.acmenra.control.feature.users.data.datasource.MockUsersRemoteDataSource
import studio.acmenra.control.feature.users.data.datasource.UsersRemoteDataSource
import studio.acmenra.control.feature.users.data.mapper.UsersDtoMapper
import studio.acmenra.control.feature.users.data.repository.UsersRepositoryImpl
import studio.acmenra.control.feature.users.domain.model.CompanyPickerItem
import studio.acmenra.control.feature.users.domain.repository.UsersRepository
import studio.acmenra.control.feature.users.domain.usecase.ClearUsersCacheUseCase
import studio.acmenra.control.feature.users.domain.usecase.CreateCompanyMemberUseCase
import studio.acmenra.control.feature.users.domain.usecase.CreateGlobalMembershipUseCase
import studio.acmenra.control.feature.users.domain.usecase.CreateGlobalUserUseCase
import studio.acmenra.control.feature.users.domain.usecase.CreateSupportGrantUseCase
import studio.acmenra.control.feature.users.domain.usecase.DeleteCompanyMemberUseCase
import studio.acmenra.control.feature.users.domain.usecase.DeleteGlobalMembershipUseCase
import studio.acmenra.control.feature.users.domain.usecase.FreezeGlobalUserUseCase
import studio.acmenra.control.feature.users.domain.usecase.GetCompanyMemberHistoryUseCase
import studio.acmenra.control.feature.users.domain.usecase.GetCompanyUsersUseCase
import studio.acmenra.control.feature.users.domain.usecase.GetGlobalUserDetailUseCase
import studio.acmenra.control.feature.users.domain.usecase.GetGlobalUserHistoryUseCase
import studio.acmenra.control.feature.users.domain.usecase.GetGlobalUsersUseCase
import studio.acmenra.control.feature.users.domain.usecase.GetVendorCompaniesUseCase
import studio.acmenra.control.feature.users.domain.usecase.ResendCredentialsUseCase
import studio.acmenra.control.feature.users.domain.usecase.ResumeCompanyMemberUseCase
import studio.acmenra.control.feature.users.domain.usecase.ResumeGlobalMembershipUseCase
import studio.acmenra.control.feature.users.domain.usecase.RevokeSupportGrantUseCase
import studio.acmenra.control.feature.users.domain.usecase.SuspendCompanyMemberUseCase
import studio.acmenra.control.feature.users.domain.usecase.SuspendGlobalMembershipUseCase
import studio.acmenra.control.feature.users.domain.usecase.TransferCompanyMembershipUseCase
import studio.acmenra.control.feature.users.domain.usecase.TransferGlobalMembershipUseCase
import studio.acmenra.control.feature.users.domain.usecase.UnfreezeGlobalUserUseCase
import studio.acmenra.control.feature.users.domain.usecase.UpdateCompanyMemberUseCase
import studio.acmenra.control.feature.users.domain.usecase.UpdateGlobalMembershipUseCase
import studio.acmenra.control.feature.users.domain.usecase.UpdateGlobalUserUseCase
import studio.acmenra.control.feature.users.domain.usecase.UpdateSupportGrantUseCase
import studio.acmenra.control.feature.users.domain.usecase.impl.ClearUsersCacheUseCaseImpl
import studio.acmenra.control.feature.users.domain.usecase.impl.CreateCompanyMemberUseCaseImpl
import studio.acmenra.control.feature.users.domain.usecase.impl.CreateGlobalMembershipUseCaseImpl
import studio.acmenra.control.feature.users.domain.usecase.impl.CreateGlobalUserUseCaseImpl
import studio.acmenra.control.feature.users.domain.usecase.impl.CreateSupportGrantUseCaseImpl
import studio.acmenra.control.feature.users.domain.usecase.impl.DeleteCompanyMemberUseCaseImpl
import studio.acmenra.control.feature.users.domain.usecase.impl.DeleteGlobalMembershipUseCaseImpl
import studio.acmenra.control.feature.users.domain.usecase.impl.FreezeGlobalUserUseCaseImpl
import studio.acmenra.control.feature.users.domain.usecase.impl.GetCompanyMemberHistoryUseCaseImpl
import studio.acmenra.control.feature.users.domain.usecase.impl.GetCompanyUsersUseCaseImpl
import studio.acmenra.control.feature.users.domain.usecase.impl.GetGlobalUserDetailUseCaseImpl
import studio.acmenra.control.feature.users.domain.usecase.impl.GetGlobalUserHistoryUseCaseImpl
import studio.acmenra.control.feature.users.domain.usecase.impl.GetGlobalUsersUseCaseImpl
import studio.acmenra.control.feature.users.domain.usecase.impl.GetVendorCompaniesUseCaseImpl
import studio.acmenra.control.feature.users.domain.usecase.impl.ResendCredentialsUseCaseImpl
import studio.acmenra.control.feature.users.domain.usecase.impl.ResumeCompanyMemberUseCaseImpl
import studio.acmenra.control.feature.users.domain.usecase.impl.ResumeGlobalMembershipUseCaseImpl
import studio.acmenra.control.feature.users.domain.usecase.impl.RevokeSupportGrantUseCaseImpl
import studio.acmenra.control.feature.users.domain.usecase.impl.SuspendCompanyMemberUseCaseImpl
import studio.acmenra.control.feature.users.domain.usecase.impl.SuspendGlobalMembershipUseCaseImpl
import studio.acmenra.control.feature.users.domain.usecase.impl.TransferCompanyMembershipUseCaseImpl
import studio.acmenra.control.feature.users.domain.usecase.impl.TransferGlobalMembershipUseCaseImpl
import studio.acmenra.control.feature.users.domain.usecase.impl.UnfreezeGlobalUserUseCaseImpl
import studio.acmenra.control.feature.users.domain.usecase.impl.UpdateCompanyMemberUseCaseImpl
import studio.acmenra.control.feature.users.domain.usecase.impl.UpdateGlobalMembershipUseCaseImpl
import studio.acmenra.control.feature.users.domain.usecase.impl.UpdateGlobalUserUseCaseImpl
import studio.acmenra.control.feature.users.domain.usecase.impl.UpdateSupportGrantUseCaseImpl
import studio.acmenra.control.feature.users.presentation.company.CompanyUsersViewModel
import studio.acmenra.control.feature.users.presentation.global.GlobalUsersViewModel

val usersCommonModule =
    module {
        factory<GetCompanyUsersUseCase> { GetCompanyUsersUseCaseImpl(repository = get()) }
        factory<CreateCompanyMemberUseCase> { CreateCompanyMemberUseCaseImpl(repository = get()) }
        factory<UpdateCompanyMemberUseCase> { UpdateCompanyMemberUseCaseImpl(repository = get()) }
        factory<TransferCompanyMembershipUseCase> { TransferCompanyMembershipUseCaseImpl(repository = get()) }
        factory<SuspendCompanyMemberUseCase> { SuspendCompanyMemberUseCaseImpl(repository = get()) }
        factory<ResumeCompanyMemberUseCase> { ResumeCompanyMemberUseCaseImpl(repository = get()) }
        factory<DeleteCompanyMemberUseCase> { DeleteCompanyMemberUseCaseImpl(repository = get()) }
        factory<GetCompanyMemberHistoryUseCase> { GetCompanyMemberHistoryUseCaseImpl(repository = get()) }
        factory<GetVendorCompaniesUseCase> { GetVendorCompaniesUseCaseImpl(repository = get()) }
        factory<GetGlobalUsersUseCase> { GetGlobalUsersUseCaseImpl(repository = get()) }
        factory<GetGlobalUserDetailUseCase> { GetGlobalUserDetailUseCaseImpl(repository = get()) }
        factory<CreateGlobalUserUseCase> { CreateGlobalUserUseCaseImpl(repository = get()) }
        factory<UpdateGlobalUserUseCase> { UpdateGlobalUserUseCaseImpl(repository = get()) }
        factory<ResendCredentialsUseCase> { ResendCredentialsUseCaseImpl(repository = get()) }
        factory<FreezeGlobalUserUseCase> { FreezeGlobalUserUseCaseImpl(repository = get()) }
        factory<UnfreezeGlobalUserUseCase> { UnfreezeGlobalUserUseCaseImpl(repository = get()) }
        factory<GetGlobalUserHistoryUseCase> { GetGlobalUserHistoryUseCaseImpl(repository = get()) }
        factory<CreateGlobalMembershipUseCase> { CreateGlobalMembershipUseCaseImpl(repository = get()) }
        factory<UpdateGlobalMembershipUseCase> { UpdateGlobalMembershipUseCaseImpl(repository = get()) }
        factory<TransferGlobalMembershipUseCase> { TransferGlobalMembershipUseCaseImpl(repository = get()) }
        factory<SuspendGlobalMembershipUseCase> { SuspendGlobalMembershipUseCaseImpl(repository = get()) }
        factory<ResumeGlobalMembershipUseCase> { ResumeGlobalMembershipUseCaseImpl(repository = get()) }
        factory<DeleteGlobalMembershipUseCase> { DeleteGlobalMembershipUseCaseImpl(repository = get()) }
        factory<CreateSupportGrantUseCase> { CreateSupportGrantUseCaseImpl(repository = get()) }
        factory<UpdateSupportGrantUseCase> { UpdateSupportGrantUseCaseImpl(repository = get()) }
        factory<RevokeSupportGrantUseCase> { RevokeSupportGrantUseCaseImpl(repository = get()) }
        factory<ClearUsersCacheUseCase> { ClearUsersCacheUseCaseImpl(repository = get()) }
        viewModel { params ->
            CompanyUsersViewModel(
                initialCompanyId = params.get(),
                initialUserId = params.values.getOrNull(1) as? String,
                observeTenantContextUseCase = get(),
                getCompanyUsersUseCase = get(),
                createCompanyMemberUseCase = get(),
                updateCompanyMemberUseCase = get(),
                transferCompanyMembershipUseCase = get(),
                suspendCompanyMemberUseCase = get(),
                resumeCompanyMemberUseCase = get(),
                deleteCompanyMemberUseCase = get(),
                getCompanyMemberHistoryUseCase = get(),
            )
        }
        viewModel { params ->
            GlobalUsersViewModel(
                initialUserId = params.values.getOrNull(0) as? String,
                observeGlobalAccessUseCase = get(),
                getVendorCompaniesUseCase = get(),
                getGlobalUsersUseCase = get(),
                getGlobalUserDetailUseCase = get(),
                createGlobalUserUseCase = get(),
                updateGlobalUserUseCase = get(),
                resendCredentialsUseCase = get(),
                freezeGlobalUserUseCase = get(),
                unfreezeGlobalUserUseCase = get(),
                getGlobalUserHistoryUseCase = get(),
                createGlobalMembershipUseCase = get(),
                updateGlobalMembershipUseCase = get(),
                transferGlobalMembershipUseCase = get(),
                suspendGlobalMembershipUseCase = get(),
                resumeGlobalMembershipUseCase = get(),
                deleteGlobalMembershipUseCase = get(),
                createSupportGrantUseCase = get(),
                updateSupportGrantUseCase = get(),
                revokeSupportGrantUseCase = get(),
            )
        }
    }

val usersKtorModule =
    module {
        single { UsersDtoMapper() }
        single<UsersRemoteDataSource> {
            KtorUsersRemoteDataSource(httpClient = get(named("api")))
        }
        single<UsersRepository> {
            val sessionManager = get<SessionManager>()
            UsersRepositoryImpl(
                remoteDataSource = get(),
                mapper = get(),
                sessionRevisionProvider = { sessionManager.currentRevision() },
            )
        }
    }

val usersModule =
    module {
        includes(usersCommonModule, usersKtorModule)
    }

val usersMockModule =
    module {
        single { MockUsersDataStore() }
        single { UsersDtoMapper() }
        single<UsersRemoteDataSource>(named("mock")) {
            val accessManager = getOrNull<AccessManager>()
            val tenantCoordinator = getOrNull<TenantContextCoordinator>()
            MockUsersRemoteDataSource(
                dataStore = get(),
                actorProvider = {
                    val globalReady = (accessManager?.globalState?.value as? GlobalAccessState.Ready)?.context
                    val tenantAuth = (tenantCoordinator?.tenantState?.value as? TenantContextState.Authorized)?.context
                    if (globalReady != null || tenantAuth != null) {
                        MockActorContext(
                            actorUserId = globalReady?.userId ?: tenantAuth?.userId,
                            actorGlobalPermissions = globalReady?.globalPermissions ?: emptySet(),
                            actorTenantPermissions = tenantAuth?.effectiveTenantPermissions ?: emptySet(),
                        )
                    } else {
                        MockActorContext()
                    }
                },
                companyNameProvider = { targetCompanyId ->
                    val globalReady = (accessManager?.globalState?.value as? GlobalAccessState.Ready)?.context
                    val tenantAuth = (tenantCoordinator?.tenantState?.value as? TenantContextState.Authorized)?.context
                    tenantAuth?.takeIf { it.companyId == targetCompanyId }?.companyName
                        ?: globalReady?.memberCompanies?.firstOrNull { it.id == targetCompanyId }?.name
                },
                externalCompaniesProvider = {
                    val globalReady = (accessManager?.globalState?.value as? GlobalAccessState.Ready)?.context
                    val tenantAuth = (tenantCoordinator?.tenantState?.value as? TenantContextState.Authorized)?.context
                    buildList {
                        globalReady?.memberCompanies?.forEach { c ->
                            add(CompanyPickerItem(id = c.id, name = c.name, status = c.status))
                        }
                        if (tenantAuth != null && none { it.id == tenantAuth.companyId }) {
                            add(
                                CompanyPickerItem(
                                    id = tenantAuth.companyId,
                                    name = tenantAuth.companyName,
                                    status = tenantAuth.companyStatus,
                                ),
                            )
                        }
                    }
                },
            )
        }
        single<UsersRepository>(named("mock")) {
            val sessionManager = getOrNull<SessionManager>()
            UsersRepositoryImpl(
                remoteDataSource = get(named("mock")),
                mapper = get(),
                sessionRevisionProvider = { sessionManager?.currentRevision() ?: 0L },
            )
        }
    }

val usersMockEnvironmentModule =
    module {
        includes(usersCommonModule, usersMockModule)

        single<UsersRemoteDataSource> {
            get<UsersRemoteDataSource>(named("mock"))
        }

        single<UsersRepository> {
            get<UsersRepository>(named("mock"))
        }
    }
