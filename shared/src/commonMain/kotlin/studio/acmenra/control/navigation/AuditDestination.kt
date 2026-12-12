package studio.acmenra.control.navigation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.navigation.NavBackStackEntry
import androidx.navigation.NavHostController
import kotlinx.coroutines.launch
import org.koin.compose.koinInject
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf
import studio.acmenra.control.core.access.domain.AccessInvalidationCoordinator
import studio.acmenra.control.core.access.domain.model.RoutePermissionRequirement
import studio.acmenra.control.core.access.domain.model.TenantContextState
import studio.acmenra.control.core.access.domain.model.TenantPermission
import studio.acmenra.control.core.access.domain.usecase.ObserveTenantContextUseCase
import studio.acmenra.control.core.network.auth.SessionManager
import studio.acmenra.control.feature.audit.presentation.AuditRouteContent
import studio.acmenra.control.feature.audit.presentation.AuditViewModel
import studio.acmenra.control.navigation.components.LoadingPlaceholder
import studio.acmenra.control.navigation.screen.NoPermissionsScreen
import studio.acmenra.control.navigation.screen.TenantErrorScreen

@Composable
internal fun AuditDestination(
    requestedCompanyId: String?,
    navController: NavHostController,
    owner: NavBackStackEntry,
    onUpdateUrlHash: ((String, String?) -> Unit)?,
) {
    val observeTenant: ObserveTenantContextUseCase = koinInject()
    val session: SessionManager = koinInject()
    val revalidation: AccessInvalidationCoordinator = koinInject()
    val tenantState by observeTenant().collectAsState()
    val scope = rememberCoroutineScope()
    var company by remember(requestedCompanyId) { mutableStateOf<String?>(null) }
    var retry by remember(requestedCompanyId) { mutableIntStateOf(0) }
    var completed by remember(requestedCompanyId) { mutableStateOf(false) }
    var outcome by remember(requestedCompanyId) { mutableStateOf<TenantContextState?>(null) }

    val companyId = company
    val model: AuditViewModel? =
        if (companyId != null) {
            koinViewModel(key = companyId, parameters = { parametersOf(companyId) })
        } else {
            null
        }
    val screen = model?.state?.collectAsState()?.value
    val denial = screen?.denial

    DisposableEffect(model) {
        onDispose { model?.clearAccess() }
    }

    LaunchedEffect(denial, companyId, retry) {
        if (denial != null && companyId != null) {
            val revision = session.currentRevision()
            completed = false
            outcome =
                if (retry == 0) {
                    denial.revalidation?.await()
                } else {
                    revalidation.beginAuditRevalidation(companyId, null).await()
                }
            if (session.currentRevision() == revision &&
                navController.currentBackStackEntry === owner &&
                company == companyId
            ) {
                completed = true
                val result = outcome as? TenantContextState.Authorized
                val fallback =
                    result?.takeIf { it.context.companyId == companyId }?.let {
                        resolveCompanyEntryRoute(
                            companyId,
                            it.context.effectiveTenantPermissions - TenantPermission.AUDIT_READ,
                        )
                    }
                fallback?.let(navController::navigateToRoot)
            }
        }
    }

    LaunchedEffect(tenantState, companyId) {
        val current = tenantState
        if (companyId != null && navController.currentBackStackEntry === owner && model?.state?.value?.denial == null) {
            when {
                current is TenantContextState.Authorized &&
                    current.context.companyId == companyId &&
                    TenantPermission.AUDIT_READ !in current.context.effectiveTenantPermissions -> {
                    model?.clearAccess()
                    resolveCompanyEntryRoute(companyId, current.context.effectiveTenantPermissions)
                        ?.let(navController::navigateToRoot)
                }
                current is TenantContextState.Restricted && current.companyId == companyId -> model?.clearAccess()
            }
        }
    }

    val result = outcome
    if (denial != null && companyId != null && tenantState is TenantContextState.Authorized) {
        when {
            !completed -> LoadingPlaceholder()
            result is TenantContextState.Error ->
                TenantErrorScreen(
                    error = result.error,
                    canSwitchCompany = false,
                    onRetry = { retry++ },
                    onLogout = { scope.launch { session.logout() } },
                )
            else ->
                NoPermissionsScreen(
                    companyName = (tenantState as? TenantContextState.Authorized)?.context?.companyName,
                    canSwitchCompany = false,
                    onRetry = { retry++ },
                    onLogout = { scope.launch { session.logout() } },
                )
        }
    } else {
        TenantRouteGuard(
            requestedCompanyId = requestedCompanyId,
            requirement = RoutePermissionRequirement.Tenant(TenantPermission.AUDIT_READ),
            onNavigateToCompany = { navController.navigateToCompanyEntry(it, preferAudit = true) },
            onNavigateToCompaniesDashboard = navController::navigateToCompaniesDashboard,
            onNavigateToGlobalUsers = { navController.navigateToGlobalUsers() },
        ) { context ->
            if (companyId != context.companyId) {
                SideEffect { company = context.companyId }
                LoadingPlaceholder()
            } else if (model != null) {
                LaunchedEffect(companyId) {
                    onUpdateUrlHash?.invoke(companyId, AuditQueryRouteCodec.encodeHash(companyId))
                }
                AuditRouteContent(companyId = companyId, viewModel = model)
            }
        }
    }
}
