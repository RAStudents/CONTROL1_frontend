package studio.acmenra.control.navigation

import androidx.navigation.NavController
import androidx.navigation.NavDestination
import androidx.navigation.NavDestination.Companion.hasRoute
import org.jetbrains.compose.resources.DrawableResource
import org.jetbrains.compose.resources.StringResource
import studio.acmenra.control.core.access.domain.model.AuthorizedTenantContext
import studio.acmenra.control.core.access.domain.model.GlobalPermission
import studio.acmenra.control.core.access.domain.model.GlobalPermissionRequirement
import studio.acmenra.control.core.access.domain.model.GlobalUserContext
import studio.acmenra.control.core.access.domain.model.RoutePermissionRequirement
import studio.acmenra.control.core.access.domain.model.TenantPermission
import studio.acmenra.control.core.ui.generated.resources.Res
import studio.acmenra.control.core.ui.generated.resources.ic_bar_chart
import studio.acmenra.control.core.ui.generated.resources.ic_company
import studio.acmenra.control.core.ui.generated.resources.ic_lock
import studio.acmenra.control.core.ui.generated.resources.ic_nav_devices
import studio.acmenra.control.core.ui.generated.resources.ic_nav_events
import studio.acmenra.control.core.ui.generated.resources.ic_nav_users
import studio.acmenra.control.core.ui.generated.resources.nav_item_audit
import studio.acmenra.control.core.ui.generated.resources.nav_item_companies_dashboard
import studio.acmenra.control.core.ui.generated.resources.nav_item_company_users
import studio.acmenra.control.core.ui.generated.resources.nav_item_devices
import studio.acmenra.control.core.ui.generated.resources.nav_item_events
import studio.acmenra.control.core.ui.generated.resources.nav_item_global_users
import studio.acmenra.control.core.ui.generated.resources.nav_item_statistics

sealed interface AppNavigationItem {
    val labelRes: StringResource
    val iconRes: DrawableResource
    val requiredPermission: RoutePermissionRequirement? get() = null
    val requiredGlobalPermission: GlobalPermissionRequirement? get() = null

    fun isSelected(destination: NavDestination?): Boolean

    fun navigate(
        navController: NavController,
        companyId: String? = null,
    )

    data object Events : AppNavigationItem {
        override val labelRes: StringResource = Res.string.nav_item_events
        override val iconRes: DrawableResource = Res.drawable.ic_nav_events
        override val requiredPermission: RoutePermissionRequirement =
            RoutePermissionRequirement.Tenant(TenantPermission.EVENTS_READ)

        override fun isSelected(destination: NavDestination?): Boolean = destination?.hasRoute<EventsRoute>() == true

        override fun navigate(
            navController: NavController,
            companyId: String?,
        ) {
            navController.navigateToEvents(companyId = companyId)
        }
    }

    data object Devices : AppNavigationItem {
        override val labelRes: StringResource = Res.string.nav_item_devices
        override val iconRes: DrawableResource = Res.drawable.ic_nav_devices
        override val requiredPermission: RoutePermissionRequirement =
            RoutePermissionRequirement.Tenant(TenantPermission.DEVICES_READ)

        override fun isSelected(destination: NavDestination?): Boolean = destination?.hasRoute<DevicesRoute>() == true

        override fun navigate(
            navController: NavController,
            companyId: String?,
        ) {
            navController.navigateToDevices(companyId = companyId)
        }
    }

    data object CompanyUsers : AppNavigationItem {
        override val labelRes: StringResource = Res.string.nav_item_company_users
        override val iconRes: DrawableResource = Res.drawable.ic_nav_users
        override val requiredPermission: RoutePermissionRequirement =
            RoutePermissionRequirement.Tenant(TenantPermission.USERS_READ)

        override fun isSelected(destination: NavDestination?): Boolean =
            destination?.hasRoute<CompanyUsersRoute>() == true

        override fun navigate(
            navController: NavController,
            companyId: String?,
        ) {
            navController.navigateToCompanyUsers(companyId = companyId)
        }
    }

    data object Statistics : AppNavigationItem {
        override val labelRes: StringResource = Res.string.nav_item_statistics
        override val iconRes: DrawableResource = Res.drawable.ic_bar_chart

        override fun isSelected(destination: NavDestination?): Boolean =
            destination?.hasRoute<StatisticsRoute>() == true

        override fun navigate(
            navController: NavController,
            companyId: String?,
        ) {
            navController.navigateToRoot(StatisticsRoute(companyId))
        }
    }

    data object Audit : AppNavigationItem {
        override val labelRes: StringResource = Res.string.nav_item_audit
        override val iconRes: DrawableResource = Res.drawable.ic_lock
        override val requiredPermission: RoutePermissionRequirement =
            RoutePermissionRequirement.Tenant(TenantPermission.AUDIT_READ)

        override fun isSelected(destination: NavDestination?): Boolean = destination?.hasRoute<AuditRoute>() == true

        override fun navigate(
            navController: NavController,
            companyId: String?,
        ) {
            navController.navigateToAudit(companyId)
        }
    }

    data object CompaniesDashboard : AppNavigationItem {
        override val labelRes: StringResource = Res.string.nav_item_companies_dashboard
        override val iconRes: DrawableResource = Res.drawable.ic_company
        override val requiredGlobalPermission: GlobalPermissionRequirement =
            GlobalPermissionRequirement.AnyOf(GlobalPermission.COMPANY_DASHBOARD_PERMISSIONS)

        override fun isSelected(destination: NavDestination?): Boolean =
            destination?.hasRoute<CompaniesDashboardRoute>() == true

        override fun navigate(
            navController: NavController,
            companyId: String?,
        ) {
            navController.navigateToCompaniesDashboard()
        }
    }

    data object GlobalUsers : AppNavigationItem {
        override val labelRes: StringResource = Res.string.nav_item_global_users
        override val iconRes: DrawableResource = Res.drawable.ic_nav_users
        override val requiredGlobalPermission: GlobalPermissionRequirement =
            GlobalPermissionRequirement.Single(GlobalPermission.GLOBAL_USERS_MANAGE)

        override fun isSelected(destination: NavDestination?): Boolean =
            destination?.hasRoute<GlobalUsersRoute>() == true

        override fun navigate(
            navController: NavController,
            companyId: String?,
        ) {
            navController.navigateToGlobalUsers()
        }
    }

    companion object {
        val DEFAULT_ITEMS: List<AppNavigationItem> by lazy { listOf(Events, Devices, CompanyUsers, Audit) }
        val VENDOR_ITEMS: List<AppNavigationItem> by lazy { listOf(CompaniesDashboard, GlobalUsers) }

        fun filterVisibleNavigationItems(
            items: List<AppNavigationItem>,
            authorizedContext: AuthorizedTenantContext?,
            globalContext: GlobalUserContext? = null,
            effectiveCompanyId: String? =
                authorizedContext?.companyId
                    ?: globalContext?.let(TenantAccessResolver::resolveFallbackCompanyId),
        ): List<AppNavigationItem> =
            items.filter { item ->
                val globalPerm = item.requiredGlobalPermission
                val perm = item.requiredPermission
                when {
                    globalPerm != null ->
                        globalContext != null && globalPerm.isSatisfiedBy(globalContext.globalPermissions)
                    perm == null -> true
                    authorizedContext != null -> perm.isSatisfiedBy(authorizedContext)
                    item == Audit -> false
                    globalContext != null && TenantAccessResolver.canBrowseAll(globalContext) ->
                        !effectiveCompanyId.isNullOrBlank()
                    else -> false
                }
            }
    }
}
