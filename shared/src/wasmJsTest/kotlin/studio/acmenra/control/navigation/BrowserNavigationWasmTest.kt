package studio.acmenra.control.navigation

import androidx.navigation.ExperimentalBrowserHistoryApi
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavHostController
import androidx.navigation.bindToBrowserNavigation
import androidx.navigation.compose.ComposeNavigator
import androidx.navigation.compose.composable
import androidx.navigation.createGraph
import androidx.navigation.toRoute
import kotlinx.browser.window
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

@OptIn(ExperimentalBrowserHistoryApi::class)
class BrowserNavigationWasmTest {
    private fun createTestNavController(): NavHostController {
        val navController =
            NavHostController().apply {
                navigatorProvider.addNavigator(ComposeNavigator())
            }
        navController.graph =
            navController.createGraph(startDestination = LoginRoute) {
                composable<LoginRoute> {}
                composable<CompanyEntryRoute> {}
                composable<CompaniesDashboardRoute> {}
                composable<EventsRoute> {}
                composable<AuditRoute> {}
                composable<CompanyUsersRoute> {}
                composable<GlobalUsersRoute> {}
            }
        return navController
    }

    private suspend fun waitUntil(
        timeoutMs: Long = 2500,
        message: String = "Condition timed out",
        condition: () -> Boolean,
    ) {
        val start = window.performance.now()
        while (!condition()) {
            if (window.performance.now() - start > timeoutMs) {
                error("$message (waited ${timeoutMs}ms, current hash=${window.location.hash})")
            }
            delay(50)
        }
    }

    @Test
    fun testBrowserHistoryIntegrationAndHashSync() =
        runTest {
            val navController = createTestNavController()

            val bindJob =
                launch {
                    navController.bindToBrowserNavigation()
                }

            // Allow initial bind to establish state
            waitUntil(message = "Initial login state") {
                window.location.hash == "#login" &&
                    navController.currentDestination?.hasRoute<LoginRoute>() == true
            }

            // 1. Navigate to Events with default null companyId
            navController.navigateToEvents()
            waitUntil(message = "Navigate to events with null companyId") {
                window.location.hash == "#events?companyId=null&queryHash=null&initialEventId=null" &&
                    navController.currentDestination?.hasRoute<EventsRoute>() == true
            }

            // 2. Navigate to Events with specific companyId
            navController.navigateToEvents(companyId = "company-123")
            waitUntil(message = "Navigate to events with companyId") {
                window.location.hash == "#events?companyId=company-123&queryHash=null&initialEventId=null" &&
                    navController.currentDestination?.hasRoute<EventsRoute>() == true
            }

            // 3. Browser Back
            window.history.back()
            waitUntil(message = "Browser back to events null companyId") {
                window.location.hash == "#events?companyId=null&queryHash=null&initialEventId=null" &&
                    navController.currentDestination?.hasRoute<EventsRoute>() == true
            }

            // 4. Browser Back again
            window.history.back()
            waitUntil(message = "Browser back to login") {
                window.location.hash == "#login" &&
                    navController.currentDestination?.hasRoute<LoginRoute>() == true
            }

            // 5. Browser Forward
            window.history.forward()
            waitUntil(message = "Browser forward to events") {
                window.location.hash == "#events?companyId=null&queryHash=null&initialEventId=null" &&
                    navController.currentDestination?.hasRoute<EventsRoute>() == true
            }

            // 6. Logout: navigateToLogin clears EventsRoute from stack
            navController.navigateToLogin()
            waitUntil(message = "Logout navigate to login") {
                window.location.hash == "#login" &&
                    navController.currentDestination?.hasRoute<LoginRoute>() == true
            }

            bindJob.cancel()
        }

    @Test
    fun testDirectUrlHashNavigationToEvents() =
        runTest {
            // Set hash before binding to simulate direct URL open in browser
            window.location.hash = "#events"

            val navController = createTestNavController()

            val bindJob =
                launch {
                    navController.bindToBrowserNavigation()
                }

            waitUntil(message = "Direct URL navigation to #events") {
                window.location.hash == "#events?companyId=null&queryHash=null&initialEventId=null" &&
                    navController.currentDestination?.hasRoute<EventsRoute>() == true
            }

            navController.navigateToCompanyUsers(companyId = "comp-1", userId = "usr-7")
            waitUntil(message = "Navigate to company users") {
                navController.currentDestination?.hasRoute<CompanyUsersRoute>() == true
            }

            navController.navigateToGlobalUsers(userId = "usr-99")
            waitUntil(message = "Navigate to global users") {
                navController.currentDestination?.hasRoute<GlobalUsersRoute>() == true
            }

            bindJob.cancel()
        }

    @Test
    fun testCompanyEntryPreservesHashUntilResolvedToEvents() =
        runTest {
            val navController = createTestNavController()

            val bindJob =
                launch {
                    navController.bindToBrowserNavigation { entry ->
                        when {
                            entry.destination.hasRoute<CompanyEntryRoute>() -> window.location.hash
                            entry.destination.hasRoute<CompaniesDashboardRoute>() -> "#companies_dashboard"
                            entry.destination.hasRoute<EventsRoute>() -> {
                                val companyId = entry.toRoute<EventsRoute>().cleanCompanyId
                                "#events?companyId=${companyId ?: "null"}"
                            }
                            entry.destination.hasRoute<LoginRoute>() -> "#login"
                            else -> "#unknown"
                        }
                    }
                }

            waitUntil(message = "Initial login hash") {
                window.location.hash == "#login" &&
                    navController.currentDestination?.hasRoute<LoginRoute>() == true
            }

            navController.navigateToCompaniesDashboard()
            waitUntil(message = "Navigate to companies dashboard") {
                window.location.hash == "#companies_dashboard" &&
                    navController.currentDestination?.hasRoute<CompaniesDashboardRoute>() == true
            }

            navController.navigateToCompanyEntry(companyId = "comp-9")
            waitUntil(message = "CompanyEntryRoute preserves dashboard hash before resolving tab") {
                window.location.hash == "#companies_dashboard" &&
                    navController.currentDestination?.hasRoute<CompanyEntryRoute>() == true
            }

            navController.navigate(EventsRoute(companyId = "comp-9")) {
                popUpTo<CompanyEntryRoute> {
                    inclusive = true
                }
                launchSingleTop = true
            }
            waitUntil(message = "Resolved tab updates browser hash") {
                window.location.hash == "#events?companyId=comp-9" &&
                    navController.currentDestination?.hasRoute<EventsRoute>() == true
            }

            bindJob.cancel()
        }

    @Test
    fun auditHashRestoresTheCompanyInBrowserNavigation() =
        runTest {
            val hash = AuditQueryRouteCodec.encodeHash("audit-company")
            window.location.hash = hash
            val controller = createTestNavController()
            val job = launch { controller.bindToBrowserNavigation() }
            waitUntil(message = "Restore audit company from hash") {
                controller.currentDestination?.hasRoute<AuditRoute>() == true
            }
            assertEquals(AuditRoute("audit-company"), controller.currentBackStackEntry?.toRoute<AuditRoute>())
            assertEquals(hash, window.location.hash)
            job.cancelAndJoin()
            window.history.replaceState(null, "", "#login")
        }
}
