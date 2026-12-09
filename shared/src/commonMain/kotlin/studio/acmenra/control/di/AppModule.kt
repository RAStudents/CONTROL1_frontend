package studio.acmenra.control.di

import org.koin.dsl.module
import studio.acmenra.control.core.access.di.createAccessModule
import studio.acmenra.control.core.network.di.networkModule
import studio.acmenra.control.core.ui.notice.coreUiModule
import studio.acmenra.control.feature.auth.di.authModule
import studio.acmenra.control.feature.companies.di.companiesMockEnvironmentModule
import studio.acmenra.control.feature.companies.di.companiesModule
import studio.acmenra.control.feature.devices.di.devicesMockEnvironmentModule
import studio.acmenra.control.feature.devices.di.devicesModule
import studio.acmenra.control.feature.events.di.eventsModule
import studio.acmenra.control.feature.users.di.usersMockEnvironmentModule
import studio.acmenra.control.feature.users.di.usersModule

fun createAppModule(
    useMockDevices: Boolean = false,
    useMockUsers: Boolean = false,
    useMockCompanies: Boolean = false,
) = module {
    includes(
        networkModule,
        createAccessModule(grantMockGlobalUsersManage = useMockUsers),
        authModule,
        eventsModule,
        if (useMockDevices) devicesMockEnvironmentModule else devicesModule,
        if (useMockUsers) usersMockEnvironmentModule else usersModule,
        if (useMockCompanies) companiesMockEnvironmentModule else companiesModule,
        coreUiModule,
    )
}

val appModule =
    createAppModule(
        useMockDevices = false,
        useMockUsers = false,
        useMockCompanies = false,
    )
