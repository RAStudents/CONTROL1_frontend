package studio.acmenra.control.feature.devices.di

import org.koin.core.module.dsl.viewModel
import org.koin.core.qualifier.named
import org.koin.dsl.module
import studio.acmenra.control.core.network.auth.SessionManager
import studio.acmenra.control.feature.devices.data.DeviceHistoryRepository
import studio.acmenra.control.feature.devices.data.datasource.DevicesRemoteDataSource
import studio.acmenra.control.feature.devices.data.datasource.KtorDevicesRemoteDataSource
import studio.acmenra.control.feature.devices.data.datasource.MockDevicesDataStore
import studio.acmenra.control.feature.devices.data.datasource.MockDevicesRemoteDataSource
import studio.acmenra.control.feature.devices.data.datasource.mockDeviceHistoryRepository
import studio.acmenra.control.feature.devices.data.repository.DevicesRepositoryImpl
import studio.acmenra.control.feature.devices.domain.repository.DevicesRepository
import studio.acmenra.control.feature.devices.domain.usecase.CreateDeviceUseCase
import studio.acmenra.control.feature.devices.domain.usecase.CreateLocationUseCase
import studio.acmenra.control.feature.devices.domain.usecase.DeleteDeviceUseCase
import studio.acmenra.control.feature.devices.domain.usecase.DeleteLocationUseCase
import studio.acmenra.control.feature.devices.domain.usecase.GetDevicesOverviewUseCase
import studio.acmenra.control.feature.devices.domain.usecase.UpdateDeviceUseCase
import studio.acmenra.control.feature.devices.domain.usecase.UpdateLocationUseCase
import studio.acmenra.control.feature.devices.domain.usecase.impl.CreateDeviceUseCaseImpl
import studio.acmenra.control.feature.devices.domain.usecase.impl.CreateLocationUseCaseImpl
import studio.acmenra.control.feature.devices.domain.usecase.impl.DeleteDeviceUseCaseImpl
import studio.acmenra.control.feature.devices.domain.usecase.impl.DeleteLocationUseCaseImpl
import studio.acmenra.control.feature.devices.domain.usecase.impl.GetDevicesOverviewUseCaseImpl
import studio.acmenra.control.feature.devices.domain.usecase.impl.UpdateDeviceUseCaseImpl
import studio.acmenra.control.feature.devices.domain.usecase.impl.UpdateLocationUseCaseImpl
import studio.acmenra.control.feature.devices.presentation.DevicesViewModel

val devicesCommonModule =
    module {
        factory<GetDevicesOverviewUseCase> { GetDevicesOverviewUseCaseImpl(repository = get()) }
        factory<CreateLocationUseCase> { CreateLocationUseCaseImpl(repository = get()) }
        factory<UpdateLocationUseCase> { UpdateLocationUseCaseImpl(repository = get()) }
        factory<DeleteLocationUseCase> { DeleteLocationUseCaseImpl(repository = get()) }
        factory<CreateDeviceUseCase> { CreateDeviceUseCaseImpl(repository = get()) }
        factory<UpdateDeviceUseCase> { UpdateDeviceUseCaseImpl(repository = get()) }
        factory<DeleteDeviceUseCase> { DeleteDeviceUseCaseImpl(repository = get()) }
        viewModel { (companyId: String) ->
            DevicesViewModel(
                initialCompanyId = companyId,
                observeTenantContextUseCase = get(),
                getDevicesOverviewUseCase = get(),
                createLocationUseCase = get(),
                updateLocationUseCase = get(),
                deleteLocationUseCase = get(),
                createDeviceUseCase = get(),
                updateDeviceUseCase = get(),
                deleteDeviceUseCase = get(),
                detailsRepository = getOrNull(),
            )
        }
    }

val devicesKtorModule =
    module {
        single<DevicesRemoteDataSource> {
            KtorDevicesRemoteDataSource(httpClient = get(named("api")))
        }
        single<DevicesRepository> {
            val sessionManager = get<SessionManager>()
            DevicesRepositoryImpl(
                remoteDataSource = get(),
                sessionRevisionProvider = { sessionManager.currentRevision() },
            )
        }
    }

val devicesModule =
    module {
        includes(devicesCommonModule, devicesKtorModule)
    }

val devicesMockModule =
    module {
        single { MockDevicesDataStore() }
        single<DevicesRemoteDataSource>(named("mock")) {
            MockDevicesRemoteDataSource(dataStore = get())
        }
        single<DevicesRepository>(named("mock")) {
            val sessionManager = getOrNull<SessionManager>()
            DevicesRepositoryImpl(
                remoteDataSource = get(named("mock")),
                sessionRevisionProvider = { sessionManager?.currentRevision() ?: 0L },
            )
        }
    }

val devicesMockEnvironmentModule =
    module {
        includes(devicesCommonModule, devicesMockModule)

        single<DeviceHistoryRepository> { mockDeviceHistoryRepository() }

        single<DevicesRemoteDataSource> {
            get<DevicesRemoteDataSource>(named("mock"))
        }

        single<DevicesRepository> {
            get<DevicesRepository>(named("mock"))
        }
    }
