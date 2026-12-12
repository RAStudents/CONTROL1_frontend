package studio.acmenra.control.navigation

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.movableContentOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavHostController
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.toRoute
import kotlinx.coroutines.CancellationException
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.koinInject
import studio.acmenra.control.core.access.domain.model.GlobalAccessState
import studio.acmenra.control.core.access.domain.usecase.ObserveGlobalAccessUseCase
import studio.acmenra.control.core.access.domain.usecase.ObserveTenantContextUseCase
import studio.acmenra.control.core.network.auth.SessionState
import studio.acmenra.control.core.ui.components.AmberNavigationBar
import studio.acmenra.control.core.ui.components.AmberNavigationBarItem
import studio.acmenra.control.core.ui.components.AmberNavigationRail
import studio.acmenra.control.core.ui.components.AmberNavigationRailItem
import studio.acmenra.control.core.ui.components.AmberTopAppBar
import studio.acmenra.control.core.ui.components.LocalTopBarState
import studio.acmenra.control.core.ui.components.TopBarState
import studio.acmenra.control.core.ui.generated.resources.Res
import studio.acmenra.control.core.ui.generated.resources.company_switcher_all_vendor
import studio.acmenra.control.core.ui.generated.resources.company_switcher_global_users
import studio.acmenra.control.core.ui.theme.AmberDimens
import studio.acmenra.control.feature.statistics.StatisticsRepository
import studio.acmenra.control.navigation.components.CompanySelectionDialog
import studio.acmenra.control.navigation.components.DesktopCompanySelector
import studio.acmenra.control.navigation.components.MobileCompanyIconButton
import studio.acmenra.control.navigation.components.SupportOverrideBanner

@Composable
fun AppScaffold(
    navController: NavHostController,
    sessionState: SessionState,
    modifier: Modifier = Modifier,
    items: List<AppNavigationItem> = AppNavigationItem.DEFAULT_ITEMS,
    observeTenantContextUseCase: ObserveTenantContextUseCase = koinInject(),
    observeGlobalAccessUseCase: ObserveGlobalAccessUseCase = koinInject(),
    content: @Composable () -> Unit,
) {
    val backStackEntry by navController.currentBackStackEntryAsState()
    val destination = backStackEntry?.destination

    val globalState by observeGlobalAccessUseCase().collectAsState()
    val tenantState by observeTenantContextUseCase().collectAsState()
    val statisticsRepository: StatisticsRepository = koinInject()

    val isLoginDestination = destination?.hasRoute<LoginRoute>() == true
    val showNavigation =
        sessionState == SessionState.Authenticated &&
            destination != null &&
            !isLoginDestination
    val currentContent by rememberUpdatedState(content)
    val movableContent = remember { movableContentOf { currentContent() } }

    val topBarState = remember { TopBarState() }
    var isCompanyDialogOpen by remember { mutableStateOf(false) }

    CompositionLocalProvider(LocalTopBarState provides topBarState) {
        if (!showNavigation) {
            Box(modifier = modifier.fillMaxSize()) {
                movableContent()
            }
            return@CompositionLocalProvider
        }

        val globalContext = (globalState as? GlobalAccessState.Ready)?.context
        val isStatistics = destination.hasRoute<StatisticsRoute>()
        var reportCompanies by remember(globalContext, tenantState) { mutableStateOf(emptySet<String>()) }
        LaunchedEffect(globalContext, tenantState) {
            if (globalContext != null) {
                try {
                    reportCompanies =
                        statisticsRepository
                            .catalog()
                            .companies
                            .map { it.id }
                            .toSet()
                } catch (error: CancellationException) {
                    throw error
                } catch (_: Exception) {
                    reportCompanies = emptySet()
                }
            }
        }
        val openAllStatistics: (() -> Unit)? =
            if (reportCompanies.isNotEmpty()) {
                {
                    isCompanyDialogOpen = false
                    navController.navigateToRoot(StatisticsRoute())
                }
            } else {
                null
            }
        val routeCompanyId =
            when {
                destination.hasRoute<CompanyEntryRoute>() ->
                    runCatching { backStackEntry?.toRoute<CompanyEntryRoute>()?.companyId }.getOrNull()

                destination.hasRoute<EventsRoute>() ->
                    runCatching { backStackEntry?.toRoute<EventsRoute>()?.companyId }.getOrNull()

                destination.hasRoute<DevicesRoute>() ->
                    runCatching { backStackEntry?.toRoute<DevicesRoute>()?.companyId }.getOrNull()

                destination.hasRoute<AuditRoute>() ->
                    runCatching { backStackEntry?.toRoute<AuditRoute>()?.companyId }.getOrNull()

                destination.hasRoute<CompanyUsersRoute>() ->
                    runCatching { backStackEntry?.toRoute<CompanyUsersRoute>()?.companyId }.getOrNull()

                isStatistics ->
                    runCatching { backStackEntry?.toRoute<StatisticsRoute>()?.initialCompany }.getOrNull()

                else -> null
            }

        val uiState =
            remember(globalContext, tenantState, destination, items, routeCompanyId) {
                calculateAppScaffoldUiState(
                    globalContext = globalContext,
                    tenantState = tenantState,
                    destination = destination,
                    items = items,
                    routeCompanyId = routeCompanyId,
                )
            }

        val statisticsCompanyId = uiState.effectiveCompanyId?.takeIf { !uiState.isVendorMode && it in reportCompanies }
        val visibleItems =
            if (isStatistics || statisticsCompanyId != null || uiState.isVendorMode && reportCompanies.isNotEmpty()) {
                uiState.visibleItems + AppNavigationItem.Statistics
            } else {
                uiState.visibleItems
            }

        fun navigate(item: AppNavigationItem) {
            val company = if (item == AppNavigationItem.Statistics) statisticsCompanyId else uiState.effectiveCompanyId
            item.navigate(navController, companyId = company)
        }
        val currentDestinationItem = visibleItems.firstOrNull { it.isSelected(destination) }
        val defaultTitle =
            when {
                uiState.isOnVendorDashboard -> stringResource(Res.string.company_switcher_all_vendor)
                uiState.isOnGlobalUsers -> stringResource(Res.string.company_switcher_global_users)
                currentDestinationItem != null -> stringResource(currentDestinationItem.labelRes)
                else -> ""
            }
        val title = topBarState.title ?: defaultTitle

        val displayCompanyName =
            when {
                uiState.isOnVendorDashboard -> stringResource(Res.string.company_switcher_all_vendor)
                uiState.isOnGlobalUsers -> stringResource(Res.string.company_switcher_global_users)
                else -> uiState.currentCompanyName.orEmpty()
            }
        val displayIsRestricted = if (uiState.isVendorMode) false else uiState.isRestricted
        val effectiveSelectedCompanyId = if (uiState.isVendorMode) null else uiState.selectedCompanyId

        BoxWithConstraints(modifier = modifier.fillMaxSize()) {
            val isDesktopOrTablet = maxWidth >= AmberDimens.TabletBreakpoint

            if (isDesktopOrTablet) {
                Row(modifier = Modifier.fillMaxSize()) {
                    if (visibleItems.isNotEmpty()) {
                        AmberNavigationRail {
                            visibleItems.forEach { item ->
                                val selected = item.isSelected(destination)
                                AmberNavigationRailItem(
                                    selected = selected,
                                    onClick = {
                                        if (!selected) {
                                            navigate(item)
                                        }
                                    },
                                    icon = {
                                        Icon(
                                            painter = painterResource(item.iconRes),
                                            contentDescription = null,
                                            modifier = Modifier.size(AmberDimens.ListIcon),
                                        )
                                    },
                                    label = {
                                        Text(
                                            text = stringResource(item.labelRes),
                                            style = MaterialTheme.typography.labelMedium,
                                            textAlign = TextAlign.Center,
                                        )
                                    },
                                )
                            }
                        }
                    }

                    Column(
                        modifier =
                            Modifier
                                .weight(1f)
                                .fillMaxHeight(),
                    ) {
                        AmberTopAppBar(
                            title = title,
                            subtitle = null,
                            leadingAction = topBarState.leadingAction,
                            actions = topBarState.actions,
                            desktopCompanyBox =
                                if (globalContext != null) {
                                    {
                                        DesktopCompanySelector(
                                            currentCompanyName = displayCompanyName,
                                            isRestricted = displayIsRestricted,
                                            canSwitch = uiState.canSwitch,
                                            companies = globalContext.memberCompanies,
                                            selectedCompanyId = effectiveSelectedCompanyId,
                                            canOpenCompaniesDashboard =
                                                TenantAccessResolver.canOpenCompaniesDashboard(globalContext),
                                            canManageGlobalUsers =
                                                TenantAccessResolver.canManageGlobalUsers(
                                                    globalContext,
                                                ),
                                            isGlobalUsersSelected = uiState.isOnGlobalUsers,
                                            onSelectCompany = { companyId ->
                                                if (companyId != effectiveSelectedCompanyId) {
                                                    navController.navigateToCompanyEntry(
                                                        companyId,
                                                        preferAudit = destination.hasRoute<AuditRoute>(),
                                                    )
                                                }
                                            },
                                            onSelectAllCompanies = {
                                                navController.navigateToCompaniesDashboard()
                                            },
                                            onSelectGlobalUsers = {
                                                navController.navigateToGlobalUsers()
                                            },
                                            onOpenStatistics = openAllStatistics,
                                            onOpenFullDialog = {
                                                isCompanyDialogOpen = true
                                            },
                                        )
                                    }
                                } else {
                                    null
                                },
                            mobileCompanyAction = null,
                        )

                        if (uiState.activeSupportGrant != null) {
                            SupportOverrideBanner(grant = uiState.activeSupportGrant)
                        }

                        Box(
                            modifier =
                                Modifier
                                    .fillMaxWidth()
                                    .weight(1f),
                        ) {
                            movableContent()
                        }
                    }
                }
            } else {
                Scaffold(
                    modifier = Modifier.fillMaxSize(),
                    containerColor = MaterialTheme.colorScheme.surface,
                    topBar = {
                        AmberTopAppBar(
                            title = title,
                            subtitle = displayCompanyName.takeIf { it.isNotBlank() },
                            leadingAction = topBarState.leadingAction,
                            actions = topBarState.actions,
                            desktopCompanyBox = null,
                            mobileCompanyAction =
                                if (globalContext != null &&
                                    (uiState.canSwitch || openAllStatistics != null)
                                ) {
                                    {
                                        MobileCompanyIconButton(
                                            companyName = displayCompanyName,
                                            isRestricted = displayIsRestricted,
                                            onClick = { isCompanyDialogOpen = true },
                                        )
                                    }
                                } else {
                                    null
                                },
                        )
                    },
                    bottomBar = {
                        if (visibleItems.isNotEmpty()) {
                            AmberNavigationBar {
                                visibleItems.forEach { item ->
                                    val selected = item.isSelected(destination)
                                    AmberNavigationBarItem(
                                        selected = selected,
                                        onClick = {
                                            if (!selected) {
                                                navigate(item)
                                            }
                                        },
                                        icon = {
                                            Icon(
                                                painter = painterResource(item.iconRes),
                                                contentDescription = null,
                                                modifier = Modifier.size(AmberDimens.ListIcon),
                                            )
                                        },
                                        label = {
                                            Text(
                                                text = stringResource(item.labelRes),
                                                style = MaterialTheme.typography.labelMedium,
                                                textAlign = TextAlign.Center,
                                            )
                                        },
                                    )
                                }
                            }
                        }
                    },
                ) { innerPadding ->
                    Column(
                        modifier =
                            Modifier
                                .fillMaxSize()
                                .padding(innerPadding),
                    ) {
                        if (uiState.activeSupportGrant != null) {
                            SupportOverrideBanner(grant = uiState.activeSupportGrant)
                        }

                        Box(
                            modifier =
                                Modifier
                                    .fillMaxWidth()
                                    .weight(1f),
                        ) {
                            movableContent()
                        }
                    }
                }
            }

            if (isCompanyDialogOpen && globalContext != null) {
                CompanySelectionDialog(
                    companies = globalContext.memberCompanies,
                    selectedCompanyId = effectiveSelectedCompanyId,
                    canOpenCompaniesDashboard = TenantAccessResolver.canOpenCompaniesDashboard(globalContext),
                    canManageGlobalUsers = TenantAccessResolver.canManageGlobalUsers(globalContext),
                    isGlobalUsersSelected = uiState.isOnGlobalUsers,
                    onSelectCompany = { companyId ->
                        isCompanyDialogOpen = false
                        if (companyId != effectiveSelectedCompanyId) {
                            navController.navigateToCompanyEntry(
                                companyId,
                                preferAudit = destination.hasRoute<AuditRoute>(),
                            )
                        }
                    },
                    onSelectAllCompanies = {
                        isCompanyDialogOpen = false
                        navController.navigateToCompaniesDashboard()
                    },
                    onSelectGlobalUsers = {
                        isCompanyDialogOpen = false
                        navController.navigateToGlobalUsers()
                    },
                    onOpenStatistics = openAllStatistics,
                    onDismiss = { isCompanyDialogOpen = false },
                )
            }
        }
    }
}
