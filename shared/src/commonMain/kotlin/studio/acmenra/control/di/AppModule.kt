package studio.acmenra.control.di

import org.koin.dsl.module
import studio.acmenra.control.core.access.di.accessModule
import studio.acmenra.control.core.network.di.networkModule
import studio.acmenra.control.core.ui.notice.coreUiModule
import studio.acmenra.control.feature.auth.di.authModule
import studio.acmenra.control.feature.devices.di.devicesMockEnvironmentModule
import studio.acmenra.control.feature.devices.di.devicesModule
import studio.acmenra.control.feature.events.di.eventsModule

fun createAppModule(useMockDevices: Boolean = false) =
    module {
        includes(
            networkModule,
            accessModule,
            authModule,
            eventsModule,
            if (useMockDevices) devicesMockEnvironmentModule else devicesModule,
            coreUiModule,
        )
    }

val appModule = createAppModule(useMockDevices = false)
