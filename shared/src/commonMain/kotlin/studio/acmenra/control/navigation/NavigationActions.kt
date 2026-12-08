package studio.acmenra.control.navigation

import androidx.navigation.NavController

fun NavController.navigateToLogin() {
    navigate(LoginRoute) {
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
