package studio.acmenra.control.di

import io.ktor.client.HttpClient
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import org.koin.core.KoinApplication
import org.koin.core.parameter.parametersOf
import org.koin.core.qualifier.named
import org.koin.dsl.koinApplication
import org.koin.dsl.module
import studio.acmenra.control.core.access.domain.AccessInvalidationCoordinator
import studio.acmenra.control.core.access.domain.AccessManager
import studio.acmenra.control.core.access.domain.TenantContextCoordinator
import studio.acmenra.control.core.access.domain.usecase.CheckPermissionUseCase
import studio.acmenra.control.core.access.domain.usecase.EnsureTenantContextUseCase
import studio.acmenra.control.core.access.domain.usecase.ObserveGlobalAccessUseCase
import studio.acmenra.control.core.access.domain.usecase.ObserveTenantContextUseCase
import studio.acmenra.control.core.access.domain.usecase.RefreshGlobalAccessUseCase
import studio.acmenra.control.core.access.domain.usecase.RefreshTenantUseCase
import studio.acmenra.control.core.access.domain.usecase.SelectTenantUseCase
import studio.acmenra.control.core.network.auth.AccessInvalidationDispatcher
import studio.acmenra.control.core.network.auth.SessionManager
import studio.acmenra.control.core.network.auth.TokenStorage
import studio.acmenra.control.core.network.client.ApiConfig
import studio.acmenra.control.core.network.model.TokenPair
import studio.acmenra.control.core.ui.notice.ConnectivityMonitor
import studio.acmenra.control.feature.audit.domain.AuditCalendar
import studio.acmenra.control.feature.audit.domain.AuditDetails
import studio.acmenra.control.feature.audit.domain.AuditOptionKind
import studio.acmenra.control.feature.audit.domain.AuditOptions
import studio.acmenra.control.feature.audit.domain.AuditPage
import studio.acmenra.control.feature.audit.domain.AuditQuery
import studio.acmenra.control.feature.audit.domain.AuditRepository
import studio.acmenra.control.feature.audit.domain.AuditResult
import studio.acmenra.control.feature.auth.presentation.LoginViewModel
import studio.acmenra.control.feature.companies.presentation.CompaniesDashboardViewModel
import studio.acmenra.control.feature.events.presentation.EventsViewModel
import studio.acmenra.control.feature.users.presentation.company.CompanyUsersViewModel
import studio.acmenra.control.feature.users.presentation.global.GlobalUsersViewModel
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNotNull
import kotlin.test.assertNotSame
import kotlin.test.assertSame
import kotlin.test.assertTrue

private class FakeTokenStorage : TokenStorage {
    private var tokenPair: TokenPair? = null

    override fun getTokens(): TokenPair? = tokenPair

    override fun saveTokens(tokens: TokenPair) {
        tokenPair = tokens
    }

    override fun clear() {
        tokenPair = null
    }
}

class DiTest {
    private lateinit var koinApp: KoinApplication

    @BeforeTest
    fun setUp() {
        koinApp =
            koinApplication {
                allowOverride(true)
                modules(
                    appModule,
                    module {
                        single<TokenStorage> { FakeTokenStorage() }
                        single<ConnectivityMonitor> {
                            object : ConnectivityMonitor {
                                override val isOnline = flowOf(true)
                            }
                        }
                        single {
                            ApiConfig(
                                apiBaseUrl = "https://api.example.com",
                            )
                        }
                    },
                )
            }
        koinApp.koin.createEagerInstances()
    }

    @AfterTest
    fun tearDown() {
        koinApp.close()
    }

    @Test
    fun testResolveDependencies() {
        val koin = koinApp.koin

        val tokenStorage: TokenStorage = koin.get()
        assertNotNull(tokenStorage)

        val sessionManager: SessionManager = koin.get()
        assertNotNull(sessionManager)

        val loginViewModel: LoginViewModel = koin.get()
        assertNotNull(loginViewModel)

        val eventsViewModel: EventsViewModel = koin.get()
        assertNotNull(eventsViewModel)

        val apiClient: HttpClient = koin.get(named("api"))
        assertNotNull(apiClient)

        val externalClient: HttpClient = koin.get(named("external"))
        assertNotNull(externalClient)
        assertNotSame(apiClient, externalClient)

        val accessManager: AccessManager = koin.get()
        assertNotNull(accessManager)

        val tenantCoordinator: TenantContextCoordinator = koin.get()
        assertNotNull(tenantCoordinator)

        val dispatcher: AccessInvalidationDispatcher = koin.get()
        assertNotNull(dispatcher)

        val invalidationCoordinator: AccessInvalidationCoordinator = koin.get()
        assertNotNull(invalidationCoordinator)

        val checkPermission: CheckPermissionUseCase = koin.get()
        assertNotNull(checkPermission)

        val selectTenant: SelectTenantUseCase = koin.get()
        assertNotNull(selectTenant)

        val ensureTenantContext: EnsureTenantContextUseCase = koin.get()
        assertNotNull(ensureTenantContext)

        val refreshTenant: RefreshTenantUseCase = koin.get()
        assertNotNull(refreshTenant)

        val observeGlobalAccess: ObserveGlobalAccessUseCase = koin.get()
        assertNotNull(observeGlobalAccess)

        val observeTenantContext: ObserveTenantContextUseCase = koin.get()
        assertNotNull(observeTenantContext)

        val refreshGlobalAccess: RefreshGlobalAccessUseCase = koin.get()
        assertNotNull(refreshGlobalAccess)
    }

    @Test
    fun testSingletons() {
        val koin = koinApp.koin

        val session1: SessionManager = koin.get()
        val session2: SessionManager = koin.get()
        assertSame(session1, session2)

        val storage1: TokenStorage = koin.get()
        val storage2: TokenStorage = koin.get()
        assertSame(storage1, storage2)
    }

    @Test
    fun testViewModelFactory() {
        val koin = koinApp.koin

        val login1: LoginViewModel = koin.get()
        val login2: LoginViewModel = koin.get()
        assertNotSame(login1, login2)

        val events1: EventsViewModel = koin.get()
        val events2: EventsViewModel = koin.get()
        assertNotSame(events1, events2)

        val companyUsersVm: CompanyUsersViewModel =
            koin.get { parametersOf("comp_1", null) }
        assertNotNull(companyUsersVm)

        val globalUsersVm: GlobalUsersViewModel =
            koin.get { parametersOf(null) }
        assertNotNull(globalUsersVm)

        val companiesDashboardVm: CompaniesDashboardViewModel = koin.get()
        assertNotNull(companiesDashboardVm)
    }

    @Test
    fun testMockUsersAppModuleResolvesViewModels() {
        val mockKoin =
            koinApplication {
                allowOverride(true)
                modules(
                    createAppModule(
                        useMockDevices = true,
                        useMockUsers = true,
                        useMockCompanies = true,
                    ),
                    module {
                        single<TokenStorage> { FakeTokenStorage() }
                        single<ConnectivityMonitor> {
                            object : ConnectivityMonitor {
                                override val isOnline = flowOf(true)
                            }
                        }
                        single { ApiConfig(apiBaseUrl = "https://api.example.com") }
                    },
                )
            }
        try {
            val companyUsersVm: CompanyUsersViewModel =
                mockKoin.koin.get { parametersOf("comp_1", null) }
            val globalUsersVm: GlobalUsersViewModel =
                mockKoin.koin.get { parametersOf("usr_vendor") }
            val companiesDashboardVm: CompaniesDashboardViewModel =
                mockKoin.koin.get()
            assertNotNull(companyUsersVm)
            assertNotNull(globalUsersVm)
            assertNotNull(companiesDashboardVm)
        } finally {
            mockKoin.close()
        }
    }

    @Test
    fun testMockAuditAppModuleServesJournalWithoutAnHttpClient() =
        runTest {
            val mockApp = koinApplication { modules(createAppModule(useMockAudit = true)) }
            try {
                val repository: AuditRepository = mockApp.koin.get()
                val calendar: AuditCalendar = mockApp.koin.get()
                val query = AuditQuery(period = calendar.period())
                val first = assertIs<AuditResult.Success<AuditPage>>(repository.events("company", query)).data
                val cursor = assertNotNull(first.nextCursor)
                val second = assertIs<AuditResult.Success<AuditPage>>(repository.events("company", query, cursor)).data
                assertTrue(second.items.isNotEmpty())
                assertTrue(first.items.intersect(second.items.toSet()).isEmpty())

                val devices =
                    assertIs<AuditResult.Success<AuditOptions>>(
                        repository.options("company", AuditOptionKind.DEVICES, "Edge-12"),
                    ).data
                val filteredQuery = query.copy(deviceIds = setOf(devices.items.single().id))
                val filtered =
                    assertIs<AuditResult.Success<AuditPage>>(repository.events("company", filteredQuery)).data
                val event = filtered.items.first()
                val details =
                    assertIs<AuditResult.Success<AuditDetails>>(
                        repository.details("company", filteredQuery, event.id),
                    ).data
                assertEquals(event, details.event)
                assertEquals("Edge-12", event.actor?.name)
            } finally {
                mockApp.close()
            }
        }

    @Test
    fun testInvalidationListenerRegisteredWithoutExplicitRequest() {
        val koin = koinApp.koin
        val dispatcher: AccessInvalidationDispatcher = koin.get()
        assertTrue(
            dispatcher.hasListeners(),
            "AccessInvalidationCoordinator must be registered in dispatcher eagerly at startup",
        )
    }
}
