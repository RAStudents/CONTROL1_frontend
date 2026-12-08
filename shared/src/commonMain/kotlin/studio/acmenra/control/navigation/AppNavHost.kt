package studio.acmenra.control.navigation

import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.toRoute
import studio.acmenra.control.core.access.domain.model.AccessStatus
import studio.acmenra.control.core.access.domain.model.GlobalPermission
import studio.acmenra.control.core.access.domain.model.RoutePermissionRequirement
import studio.acmenra.control.core.access.domain.model.TenantPermission
import studio.acmenra.control.core.network.auth.SessionState
import studio.acmenra.control.feature.auth.presentation.LoginRouteContent
import studio.acmenra.control.feature.devices.presentation.DevicesRouteContent
import studio.acmenra.control.feature.events.domain.model.EventsAccessCapabilities
import studio.acmenra.control.feature.events.domain.model.EventsQueryRouteCodec
import studio.acmenra.control.feature.events.presentation.EventsRouteContent
import studio.acmenra.control.feature.users.presentation.company.CompanyUsersRouteContent
import studio.acmenra.control.feature.users.presentation.global.GlobalUsersRouteContent
import studio.acmenra.control.navigation.components.LoadingPlaceholder
import studio.acmenra.control.navigation.screen.CompaniesDashboardScreen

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
                val normalizedHash = urlHash?.removePrefix("#")?.trimStart('/')
                when {
                    UsersQueryRouteCodec.isGlobalUsersHash(urlHash) -> {
                        navController.navigateToGlobalUsers(
                            userId = UsersQueryRouteCodec.decodeGlobalUsersHash(urlHash),
                        )
                    }

                    UsersQueryRouteCodec.isCompanyUsersHash(urlHash) -> {
                        val (company, userId) = UsersQueryRouteCodec.decodeCompanyUsersHash(urlHash)
                        navController.navigateToCompanyUsers(companyId = company, userId = userId)
                    }

                    normalizedHash == "companies_dashboard" || normalizedHash == "companies-dashboard" -> {
                        navController.navigateToCompaniesDashboard()
                    }

                    DevicesQueryRouteCodec.isDevicesHash(urlHash) -> {
                        val (company, healthFilter) = DevicesQueryRouteCodec.decodeHash(urlHash)
                        navController.navigateToDevices(companyId = company, healthFilter = healthFilter)
                    }

                    !urlHash.isNullOrBlank() &&
                        (urlHash.startsWith("#events") || urlHash.startsWith("events")) -> {
                        val (company, _) = EventsQueryRouteCodec.decodeHash(urlHash)
                        navController.navigateToEvents(companyId = company, queryHash = urlHash)
                    }

                    else -> navController.navigateToEvents()
                }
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
                    requiredPermission = GlobalPermission.COMPANIES_MANAGE,
                    onAccessDenied = {
                        navController.navigateToEvents()
                    },
                ) {
                    CompaniesDashboardScreen(
                        onSelectCompany = { companyId ->
                            navController.navigateToEvents(companyId)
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
                    requiredPermission = GlobalPermission.GLOBAL_USERS_MANAGE,
                    onAccessDenied = {
                        navController.navigateToEvents()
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
