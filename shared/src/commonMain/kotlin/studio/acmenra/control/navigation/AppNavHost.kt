package studio.acmenra.control.navigation

import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.toRoute
import kotlinx.coroutines.launch
import org.koin.compose.koinInject
import studio.acmenra.control.core.access.domain.model.AccessStatus
import studio.acmenra.control.core.access.domain.model.GlobalAccessState
import studio.acmenra.control.core.access.domain.model.GlobalPermission
import studio.acmenra.control.core.access.domain.model.GlobalPermissionRequirement
import studio.acmenra.control.core.access.domain.model.RoutePermissionRequirement
import studio.acmenra.control.core.access.domain.model.TenantPermission
import studio.acmenra.control.core.access.domain.usecase.ObserveGlobalAccessUseCase
import studio.acmenra.control.core.access.domain.usecase.ObserveTenantContextUseCase
import studio.acmenra.control.core.access.domain.usecase.RefreshTenantUseCase
import studio.acmenra.control.core.network.auth.SessionManager
import studio.acmenra.control.core.network.auth.SessionState
import studio.acmenra.control.feature.auth.presentation.LoginRouteContent
import studio.acmenra.control.feature.companies.presentation.CompaniesDashboardRouteContent
import studio.acmenra.control.feature.devices.presentation.DevicesRouteContent
import studio.acmenra.control.feature.events.domain.model.EventsAccessCapabilities
import studio.acmenra.control.feature.events.domain.model.EventsFilter
import studio.acmenra.control.feature.events.domain.model.EventsQuery
import studio.acmenra.control.feature.events.domain.model.EventsQueryRouteCodec
import studio.acmenra.control.feature.events.presentation.EventsRouteContent
import studio.acmenra.control.feature.statistics.StatisticsRepository
import studio.acmenra.control.feature.statistics.StatisticsScreen
import studio.acmenra.control.feature.users.presentation.company.CompanyUsersRouteContent
import studio.acmenra.control.feature.users.presentation.global.GlobalUsersRouteContent
import studio.acmenra.control.navigation.components.CompanySelectionDialog
import studio.acmenra.control.navigation.components.LoadingPlaceholder
import studio.acmenra.control.navigation.screen.NoPermissionsScreen

@Composable
fun AppNavHost(
    navController: NavHostController,
    startDestination: Any,
    sessionState: SessionState,
    modifier: Modifier = Modifier,
    urlHash: String? = null,
    onUpdateUrlHash: ((companyId: String, queryHash: String?) -> Unit)? = null,
) {
    val backStackEntry by navController.currentBackStackEntryAsState()
    val destination = backStackEntry?.destination

    LaunchedEffect(sessionState, destination) {
        when {
            sessionState == SessionState.Authenticated &&
                destination?.hasRoute<LoginRoute>() == true -> {
                navController.navigateToRoot(resolveAuthenticatedRouteFromHash(urlHash))
            }

            sessionState != SessionState.Authenticated &&
                destination != null &&
                !destination.hasRoute<LoginRoute>() -> {
                navController.navigateToLogin()
            }
        }
    }

    NavHost(
        navController = navController,
        startDestination = startDestination,
        modifier = modifier.fillMaxSize(),
    ) {
        composable<LoginRoute> {
            LoginRouteContent()
        }

        composable<CompanyEntryRoute>(
            enterTransition = { EnterTransition.None },
            exitTransition = { ExitTransition.None },
            popEnterTransition = { EnterTransition.None },
            popExitTransition = { ExitTransition.None },
        ) { entry ->
            if (sessionState == SessionState.Authenticated) {
                val route = entry.toRoute<CompanyEntryRoute>()
                val observeGlobalAccessUseCase: ObserveGlobalAccessUseCase = koinInject()
                val refreshTenantUseCase: RefreshTenantUseCase = koinInject()
                val sessionManager: SessionManager = koinInject()
                val globalState by observeGlobalAccessUseCase().collectAsState()
                val readyContext = (globalState as? GlobalAccessState.Ready)?.context
                val entryScope = rememberCoroutineScope()
                var showCompanyDialog by remember { mutableStateOf(false) }

                TenantRouteGuard(
                    requestedCompanyId = route.cleanCompanyId,
                    requirement = null,
                    onNavigateToCompany = { newCompanyId ->
                        navController.navigateToCompanyEntry(newCompanyId)
                    },
                    onNavigateToCompaniesDashboard = {
                        navController.navigateToCompaniesDashboard()
                    },
                    onNavigateToGlobalUsers = {
                        navController.navigateToGlobalUsers()
                    },
                ) { tenantContext ->
                    val targetRoute =
                        resolveCompanyEntryRoute(
                            companyId = tenantContext.companyId,
                            effectiveTenantPermissions = tenantContext.effectiveTenantPermissions,
                            preferAudit = route.preferAudit,
                        )
                    if (targetRoute != null) {
                        LaunchedEffect(tenantContext.companyId, targetRoute) {
                            navController.navigate(targetRoute) {
                                popUpTo<CompanyEntryRoute> {
                                    inclusive = true
                                }
                                launchSingleTop = true
                            }
                        }
                        LoadingPlaceholder(modifier = Modifier.fillMaxSize())
                    } else {
                        val memberCompanies = readyContext?.memberCompanies.orEmpty()
                        val canOpenCompaniesDashboard =
                            readyContext?.let { TenantAccessResolver.canOpenCompaniesDashboard(it) } == true
                        val hasMultipleCompanies = readyContext?.hasMultipleCompanies == true
                        val canSwitchCompany =
                            (hasMultipleCompanies || canOpenCompaniesDashboard) &&
                                (memberCompanies.isNotEmpty() || canOpenCompaniesDashboard)

                        if (showCompanyDialog) {
                            CompanySelectionDialog(
                                companies = memberCompanies,
                                selectedCompanyId = tenantContext.companyId,
                                canOpenCompaniesDashboard = canOpenCompaniesDashboard,
                                canManageGlobalUsers =
                                    readyContext?.let { TenantAccessResolver.canManageGlobalUsers(it) } == true,
                                onSelectCompany = { companyId ->
                                    showCompanyDialog = false
                                    if (companyId != tenantContext.companyId) {
                                        navController.navigateToCompanyEntry(companyId)
                                    }
                                },
                                onSelectAllCompanies = {
                                    showCompanyDialog = false
                                    navController.navigateToCompaniesDashboard()
                                },
                                onSelectGlobalUsers = {
                                    showCompanyDialog = false
                                    navController.navigateToGlobalUsers()
                                },
                                onDismiss = { showCompanyDialog = false },
                            )
                        }

                        NoPermissionsScreen(
                            companyName = tenantContext.companyName,
                            canSwitchCompany = canSwitchCompany,
                            onRetry = {
                                entryScope.launch {
                                    refreshTenantUseCase(force = true)
                                }
                            },
                            onSwitchCompany =
                                if (canSwitchCompany) {
                                    { showCompanyDialog = true }
                                } else {
                                    null
                                },
                            onLogout = {
                                entryScope.launch {
                                    sessionManager.logout()
                                }
                            },
                            modifier = Modifier.fillMaxSize(),
                        )
                    }
                }
            } else {
                LoadingPlaceholder(modifier = Modifier.fillMaxSize())
            }
        }

        composable<StatisticsRoute> { entry ->
            if (sessionState == SessionState.Authenticated) {
                val route = entry.toRoute<StatisticsRoute>()
                val observeGlobal: ObserveGlobalAccessUseCase = koinInject()
                val observeTenant: ObserveTenantContextUseCase = koinInject()
                val globalState by observeGlobal().collectAsState()
                val tenantState by observeTenant().collectAsState()
                val accessContext = (globalState as? GlobalAccessState.Ready)?.context
                if (accessContext != null) {
                    StatisticsScreen(
                        repository = koinInject<StatisticsRepository>(),
                        initialCompany = route.initialCompany,
                        accessRevision = tenantState to accessContext,
                        onOpenEvent = { event ->
                            val hash =
                                EventsQueryRouteCodec.encodeHash(
                                    event.companyId,
                                    EventsQuery(filter = EventsFilter(searchId = event.id)),
                                )
                            navController.navigate(
                                EventsRoute(companyId = event.companyId, queryHash = hash, initialEventId = event.id),
                            )
                        },
                    )
                } else {
                    LoadingPlaceholder(Modifier.fillMaxSize())
                }
            }
        }

        composable<EventsRoute>(
            enterTransition = { EnterTransition.None },
            exitTransition = { ExitTransition.None },
            popEnterTransition = { EnterTransition.None },
            popExitTransition = { ExitTransition.None },
        ) { entry ->
            val route = entry.toRoute<EventsRoute>()
            val rawUrlHash =
                if (!urlHash.isNullOrBlank() && (urlHash.startsWith("#events") || urlHash.startsWith("events"))) {
                    urlHash
                } else {
                    null
                }
            val decodedFromUrlHash =
                rawUrlHash?.let {
                    EventsQueryRouteCodec.decodeHash(it).first
                }

            val isCompanyMatching =
                route.cleanCompanyId == null || route.cleanCompanyId == decodedFromUrlHash

            val validRouteHash =
                route.queryHash?.takeIf { hash ->
                    val decodedCompany = EventsQueryRouteCodec.decodeHash(hash).first
                    route.cleanCompanyId == null || decodedCompany == route.cleanCompanyId
                }

            val effectiveQueryHash =
                when {
                    route.initialEventId != null && validRouteHash != null -> validRouteHash
                    rawUrlHash != null && isCompanyMatching -> rawUrlHash
                    validRouteHash != null -> validRouteHash
                    else -> null
                }

            val decodedCompany =
                if (!effectiveQueryHash.isNullOrBlank()) {
                    EventsQueryRouteCodec.decodeHash(effectiveQueryHash).first
                } else {
                    null
                }
            val effectiveCompanyId = route.cleanCompanyId ?: decodedCompany

            if (sessionState == SessionState.Authenticated) {
                TenantRouteGuard(
                    requestedCompanyId = effectiveCompanyId,
                    requirement = RoutePermissionRequirement.Tenant(TenantPermission.EVENTS_READ),
                    onNavigateToCompany = { newCompanyId ->
                        navController.navigateToEvents(newCompanyId, null)
                    },
                    onNavigateToCompaniesDashboard = {
                        navController.navigateToCompaniesDashboard()
                    },
                    onNavigateToGlobalUsers = {
                        navController.navigateToGlobalUsers()
                    },
                ) { tenantContext ->
                    val perms = tenantContext.effectiveTenantPermissions
                    val isSupportOverride = tenantContext.accessStatus == AccessStatus.ACTIVE_SUPPORT_OVERRIDE
                    val accessCapabilities =
                        EventsAccessCapabilities(
                            eventsRead = perms.contains(TenantPermission.EVENTS_READ),
                            eventsReview =
                                !isSupportOverride &&
                                    perms.contains(TenantPermission.EVENTS_READ) &&
                                    perms.contains(TenantPermission.EVENTS_REVIEW),
                            reportsExport =
                                !isSupportOverride &&
                                    perms.contains(TenantPermission.EVENTS_READ) &&
                                    perms.contains(TenantPermission.REPORTS_EXPORT),
                        )
                    LaunchedEffect(tenantContext.companyId, effectiveQueryHash, isCompanyMatching) {
                        if (onUpdateUrlHash != null && !isCompanyMatching) {
                            onUpdateUrlHash(tenantContext.companyId, effectiveQueryHash)
                        }
                    }

                    EventsRouteContent(
                        companyId = tenantContext.companyId,
                        accessCapabilities = accessCapabilities,
                        queryHash = effectiveQueryHash,
                        initialEventId = route.initialEventId,
                        onQueryHashChanged = { newHash ->
                            if (onUpdateUrlHash != null) {
                                onUpdateUrlHash(tenantContext.companyId, newHash)
                            } else if (newHash != route.queryHash) {
                                navController.navigate(
                                    EventsRoute(
                                        companyId = tenantContext.companyId,
                                        queryHash = newHash,
                                    ),
                                ) {
                                    launchSingleTop = true
                                    popUpTo<EventsRoute> {
                                        inclusive = true
                                    }
                                }
                            }
                        },
                    )
                }
            } else {
                LoadingPlaceholder(modifier = Modifier.fillMaxSize())
            }
        }

        composable<DevicesRoute> { entry ->
            if (sessionState == SessionState.Authenticated) {
                val route = entry.toRoute<DevicesRoute>()
                TenantRouteGuard(
                    requestedCompanyId = route.cleanCompanyId,
                    requirement = RoutePermissionRequirement.Tenant(TenantPermission.DEVICES_READ),
                    onNavigateToCompany = { newCompanyId ->
                        navController.navigateToDevices(newCompanyId, route.healthFilter)
                    },
                    onNavigateToCompaniesDashboard = {
                        navController.navigateToCompaniesDashboard()
                    },
                    onNavigateToGlobalUsers = {
                        navController.navigateToGlobalUsers()
                    },
                ) { tenantContext ->
                    val isCompanyMatching = route.cleanCompanyId == tenantContext.companyId
                    LaunchedEffect(tenantContext.companyId, route.healthFilter, isCompanyMatching) {
                        if (onUpdateUrlHash != null && !isCompanyMatching) {
                            onUpdateUrlHash(
                                tenantContext.companyId,
                                DevicesQueryRouteCodec.encodeHash(
                                    companyId = tenantContext.companyId,
                                    healthFilter = route.healthFilter,
                                ),
                            )
                        }
                    }

                    DevicesRouteContent(companyId = tenantContext.companyId)
                }
            } else {
                LoadingPlaceholder(modifier = Modifier.fillMaxSize())
            }
        }

        composable<AuditRoute> { entry ->
            if (sessionState == SessionState.Authenticated) {
                val route = entry.toRoute<AuditRoute>()
                AuditDestination(
                    requestedCompanyId = route.companyId ?: AuditQueryRouteCodec.decodeHash(urlHash),
                    navController = navController,
                    owner = entry,
                    onUpdateUrlHash = onUpdateUrlHash,
                )
            } else {
                LoadingPlaceholder(modifier = Modifier.fillMaxSize())
            }
        }

        composable<CompanyUsersRoute> { entry ->
            if (sessionState == SessionState.Authenticated) {
                val route = entry.toRoute<CompanyUsersRoute>()
                val (urlCompany, urlUser) = UsersQueryRouteCodec.decodeCompanyUsersHash(urlHash)
                val requestedCompanyId = route.cleanCompanyId ?: urlCompany
                val initialUserId =
                    route.cleanUserId ?: urlUser.takeIf {
                        route.cleanCompanyId == null || urlCompany == null || urlCompany == route.cleanCompanyId
                    }

                TenantRouteGuard(
                    requestedCompanyId = requestedCompanyId,
                    requirement = RoutePermissionRequirement.Tenant(TenantPermission.USERS_READ),
                    onNavigateToCompany = { newCompanyId ->
                        navController.navigateToCompanyUsers(companyId = newCompanyId, userId = null)
                    },
                    onNavigateToCompaniesDashboard = {
                        navController.navigateToCompaniesDashboard()
                    },
                    onNavigateToGlobalUsers = {
                        navController.navigateToGlobalUsers()
                    },
                ) { tenantContext ->
                    LaunchedEffect(tenantContext.companyId, initialUserId) {
                        onUpdateUrlHash?.invoke(
                            tenantContext.companyId,
                            UsersQueryRouteCodec.encodeCompanyUsersHash(
                                companyId = tenantContext.companyId,
                                userId = initialUserId,
                            ),
                        )
                    }

                    CompanyUsersRouteContent(
                        companyId = tenantContext.companyId,
                        initialUserId = initialUserId,
                        onSelectedUserChanged = { selectedUserId ->
                            onUpdateUrlHash?.invoke(
                                tenantContext.companyId,
                                UsersQueryRouteCodec.encodeCompanyUsersHash(
                                    companyId = tenantContext.companyId,
                                    userId = selectedUserId,
                                ),
                            )
                        },
                    )
                }
            } else {
                LoadingPlaceholder(modifier = Modifier.fillMaxSize())
            }
        }

        composable<CompaniesDashboardRoute> {
            if (sessionState == SessionState.Authenticated) {
                VendorRouteGuard(
                    requiredPermission =
                        GlobalPermissionRequirement.AnyOf(
                            GlobalPermission.COMPANY_DASHBOARD_PERMISSIONS,
                        ),
                    onAccessDenied = {
                        navController.navigateToCompanyEntry()
                    },
                ) {
                    CompaniesDashboardRouteContent(
                        onCompanyClick = { companyId ->
                            navController.navigateToCompanyEntry(companyId = companyId)
                        },
                    )
                }
            } else {
                LoadingPlaceholder(modifier = Modifier.fillMaxSize())
            }
        }

        composable<GlobalUsersRoute> { entry ->
            if (sessionState == SessionState.Authenticated) {
                val route = entry.toRoute<GlobalUsersRoute>()
                val initialUserId = route.cleanUserId ?: UsersQueryRouteCodec.decodeGlobalUsersHash(urlHash)
                VendorRouteGuard(
                    requiredPermission = GlobalPermissionRequirement.Single(GlobalPermission.GLOBAL_USERS_MANAGE),
                    onAccessDenied = {
                        navController.navigateToCompanyEntry()
                    },
                ) {
                    LaunchedEffect(initialUserId) {
                        onUpdateUrlHash?.invoke(
                            "",
                            UsersQueryRouteCodec.encodeGlobalUsersHash(initialUserId),
                        )
                    }

                    GlobalUsersRouteContent(
                        initialUserId = initialUserId,
                        onSelectedUserChanged = { selectedUserId ->
                            onUpdateUrlHash?.invoke(
                                "",
                                UsersQueryRouteCodec.encodeGlobalUsersHash(selectedUserId),
                            )
                        },
                    )
                }
            } else {
                LoadingPlaceholder(modifier = Modifier.fillMaxSize())
            }
        }
    }
}
