package studio.acmenra.control.navigation

import androidx.navigation.NavController
import studio.acmenra.control.core.access.domain.model.TenantPermission
import studio.acmenra.control.feature.events.domain.model.EventsQueryRouteCodec

fun NavController.navigateToRoot(route: AppRoute) {
    navigate(route) {
        popUpTo(graph.id) {
            inclusive = true
        }
        launchSingleTop = true
    }
}

internal fun resolveAuthenticatedRouteFromHash(urlHash: String?): AppRoute {
    val isEventsUrl =
        !urlHash.isNullOrBlank() &&
            (urlHash.startsWith("#events") || urlHash.startsWith("events"))
    return when {
        UsersQueryRouteCodec.isGlobalUsersHash(urlHash) -> {
            GlobalUsersRoute(userId = UsersQueryRouteCodec.decodeGlobalUsersHash(urlHash))
        }

        UsersQueryRouteCodec.isCompanyUsersHash(urlHash) -> {
            val (company, userId) = UsersQueryRouteCodec.decodeCompanyUsersHash(urlHash)
            CompanyUsersRoute(companyId = company, userId = userId)
        }

        isCompaniesDashboardHash(urlHash) -> {
            CompaniesDashboardRoute
        }

        DevicesQueryRouteCodec.isDevicesHash(urlHash) -> {
            val (company, healthFilter) = DevicesQueryRouteCodec.decodeHash(urlHash)
            DevicesRoute(companyId = company, healthFilter = healthFilter)
        }

        isEventsUrl -> {
            val (company, _) = EventsQueryRouteCodec.decodeHash(urlHash)
            EventsRoute(companyId = company, queryHash = urlHash)
        }

        else -> CompanyEntryRoute()
    }
}

internal fun resolveCompanyEntryRoute(
    companyId: String,
    effectiveTenantPermissions: Set<TenantPermission>,
): AppRoute? =
    when {
        TenantPermission.EVENTS_READ in effectiveTenantPermissions ->
            EventsRoute(companyId = companyId)
        TenantPermission.DEVICES_READ in effectiveTenantPermissions ->
            DevicesRoute(companyId = companyId)
        TenantPermission.USERS_READ in effectiveTenantPermissions ->
            CompanyUsersRoute(companyId = companyId)
        else -> null
    }

fun NavController.navigateToLogin() {
    navigate(LoginRoute) {
        popUpTo(graph.id) {
            inclusive = true
        }
        launchSingleTop = true
    }
}

fun NavController.navigateToCompanyEntry(companyId: String? = null) {
    navigate(CompanyEntryRoute(companyId = companyId)) {
        popUpTo(graph.id) {
            inclusive = true
        }
        launchSingleTop = true
    }
}

fun NavController.navigateToEvents(
    companyId: String? = null,
    queryHash: String? = null,
) {
    navigate(EventsRoute(companyId = companyId, queryHash = queryHash)) {
        popUpTo(graph.id) {
            inclusive = true
        }
        launchSingleTop = true
    }
}

fun NavController.navigateToDevices(
    companyId: String? = null,
    healthFilter: String? = null,
) {
    navigate(DevicesRoute(companyId = companyId, healthFilter = healthFilter)) {
        popUpTo(graph.id) {
            inclusive = true
        }
        launchSingleTop = true
    }
}

fun NavController.navigateToCompaniesDashboard() {
    navigate(CompaniesDashboardRoute) {
        popUpTo(graph.id) {
            inclusive = true
        }
        launchSingleTop = true
    }
}

fun NavController.navigateToCompanyUsers(
    companyId: String? = null,
    userId: String? = null,
) {
    navigate(CompanyUsersRoute(companyId = companyId, userId = userId)) {
        popUpTo(graph.id) {
            inclusive = true
        }
        launchSingleTop = true
    }
}

fun NavController.navigateToGlobalUsers(userId: String? = null) {
    navigate(GlobalUsersRoute(userId = userId)) {
        popUpTo(graph.id) {
            inclusive = true
        }
        launchSingleTop = true
    }
}
