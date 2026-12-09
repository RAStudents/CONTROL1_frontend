package studio.acmenra.control.navigation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import kotlinx.coroutines.launch
import org.koin.compose.koinInject
import studio.acmenra.control.core.access.domain.model.GlobalAccessState
import studio.acmenra.control.core.access.domain.model.GlobalPermission
import studio.acmenra.control.core.access.domain.model.GlobalPermissionRequirement
import studio.acmenra.control.core.access.domain.model.GlobalUserContext
import studio.acmenra.control.core.access.domain.usecase.ObserveGlobalAccessUseCase
import studio.acmenra.control.core.access.domain.usecase.RefreshGlobalAccessUseCase
import studio.acmenra.control.core.network.auth.SessionManager
import studio.acmenra.control.navigation.components.LoadingPlaceholder
import studio.acmenra.control.navigation.screen.TenantErrorScreen

sealed interface VendorGuardDecision {
    data object ShowLoading : VendorGuardDecision

    data class RenderContent(
        val context: GlobalUserContext,
    ) : VendorGuardDecision

    data class GlobalError(
        val state: GlobalAccessState.Error,
    ) : VendorGuardDecision

    data object AccessDenied : VendorGuardDecision
}

fun resolveVendorGuardDecision(
    globalState: GlobalAccessState,
    requiredPermission: GlobalPermissionRequirement =
        GlobalPermissionRequirement.AnyOf(GlobalPermission.COMPANY_DASHBOARD_PERMISSIONS),
): VendorGuardDecision =
    when (globalState) {
        is GlobalAccessState.Idle, is GlobalAccessState.InitialLoading -> VendorGuardDecision.ShowLoading
        is GlobalAccessState.Ready ->
            if (requiredPermission.isSatisfiedBy(globalState.context.globalPermissions)) {
                VendorGuardDecision.RenderContent(globalState.context)
            } else {
                VendorGuardDecision.AccessDenied
            }
        is GlobalAccessState.Error -> VendorGuardDecision.GlobalError(globalState)
        is GlobalAccessState.Restricted -> VendorGuardDecision.AccessDenied
    }

@Composable
fun VendorRouteGuard(
    onAccessDenied: () -> Unit,
    modifier: Modifier = Modifier,
    requiredPermission: GlobalPermissionRequirement =
        GlobalPermissionRequirement.AnyOf(GlobalPermission.COMPANY_DASHBOARD_PERMISSIONS),
    observeGlobalAccessUseCase: ObserveGlobalAccessUseCase = koinInject(),
    refreshGlobalAccessUseCase: RefreshGlobalAccessUseCase = koinInject(),
    sessionManager: SessionManager = koinInject(),
    content: @Composable (GlobalUserContext) -> Unit,
) {
    val globalState by observeGlobalAccessUseCase().collectAsState()
    val scope = rememberCoroutineScope()

    when (val decision = resolveVendorGuardDecision(globalState, requiredPermission)) {
        is VendorGuardDecision.ShowLoading -> {
            LoadingPlaceholder(modifier)
        }

        is VendorGuardDecision.RenderContent -> {
            content(decision.context)
        }

        is VendorGuardDecision.GlobalError -> {
            TenantErrorScreen(
                error = decision.state.error,
                canSwitchCompany = false,
                onRetry = {
                    scope.launch {
                        refreshGlobalAccessUseCase(force = true)
                    }
                },
                onLogout = {
                    scope.launch {
                        sessionManager.logout()
                    }
                },
                modifier = modifier,
            )
        }

        is VendorGuardDecision.AccessDenied -> {
            LaunchedEffect(Unit) {
                onAccessDenied()
            }
            LoadingPlaceholder(modifier)
        }
    }
}
