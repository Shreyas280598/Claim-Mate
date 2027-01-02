package com.three.tech.claimmate.navigation

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Inventory2
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.three.tech.claimmate.R
import com.three.tech.claimmate.core.designsystem.component.DockDestination
import com.three.tech.claimmate.core.designsystem.component.FloatingClaimMateDock
import com.three.tech.claimmate.feature.claims.navigation.ComplaintDraftRoute
import com.three.tech.claimmate.feature.claims.presentation.ComplaintDraftRouteScreen
import com.three.tech.claimmate.feature.dashboard.navigation.DashboardRoute
import com.three.tech.claimmate.feature.dashboard.presentation.DashboardRouteScreen
import com.three.tech.claimmate.feature.maintenance.navigation.MaintenanceListRoute
import com.three.tech.claimmate.feature.maintenance.presentation.MaintenanceRouteScreen
import com.three.tech.claimmate.feature.onboarding.navigation.OnboardingRoute
import com.three.tech.claimmate.feature.onboarding.presentation.OnboardingRouteScreen
import com.three.tech.claimmate.feature.purchases.navigation.AddPurchaseRoute
import com.three.tech.claimmate.feature.purchases.navigation.PurchaseDetailRoute
import com.three.tech.claimmate.feature.purchases.navigation.PurchasesListRoute
import com.three.tech.claimmate.feature.purchases.presentation.AddEditPurchaseRouteScreen
import com.three.tech.claimmate.feature.purchases.presentation.PurchaseDetailRouteScreen
import com.three.tech.claimmate.feature.purchases.presentation.PurchasesRouteScreen
import com.three.tech.claimmate.feature.refunds.navigation.AddRefundRoute
import com.three.tech.claimmate.feature.refunds.navigation.RefundDetailRoute
import com.three.tech.claimmate.feature.refunds.navigation.RefundsListRoute
import com.three.tech.claimmate.feature.refunds.presentation.AddEditRefundRouteScreen
import com.three.tech.claimmate.feature.refunds.presentation.RefundDetailRouteScreen
import com.three.tech.claimmate.feature.refunds.presentation.RefundsRouteScreen
import com.three.tech.claimmate.feature.settings.navigation.SettingsRoute
import com.three.tech.claimmate.feature.settings.presentation.SettingsRouteScreen
import kotlin.reflect.KClass

data class DeepLinkTarget(
    val ownerType: String,
    val ownerId: String,
)

private data class TopLevelDestination(
    val id: String,
    val route: Any,
    val routeClass: KClass<*>,
    val labelRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
)

@Composable
fun ClaimMateAppShell(
    onboardingCompleted: Boolean,
    pendingSharedUri: String? = null,
    onSharedUriConsumed: () -> Unit = {},
    pendingDeepLink: DeepLinkTarget? = null,
    onDeepLinkConsumed: () -> Unit = {},
) {
    val navController = rememberNavController()
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentDestination = navBackStackEntry?.destination

    val topLevelDestinations = listOf(
        TopLevelDestination(
            id = "home",
            route = DashboardRoute,
            routeClass = DashboardRoute::class,
            labelRes = R.string.nav_home,
            selectedIcon = Icons.Filled.Home,
            unselectedIcon = Icons.Outlined.Home,
        ),
        TopLevelDestination(
            id = "products",
            route = PurchasesListRoute,
            routeClass = PurchasesListRoute::class,
            labelRes = R.string.nav_products,
            selectedIcon = Icons.Filled.Inventory2,
            unselectedIcon = Icons.Outlined.Inventory2,
        ),
        TopLevelDestination(
            id = "claims",
            route = RefundsListRoute,
            routeClass = RefundsListRoute::class,
            labelRes = R.string.nav_claims,
            selectedIcon = Icons.Filled.AccountBalanceWallet,
            unselectedIcon = Icons.Outlined.AccountBalanceWallet,
        ),
        TopLevelDestination(
            id = "settings",
            route = SettingsRoute,
            routeClass = SettingsRoute::class,
            labelRes = R.string.nav_settings,
            selectedIcon = Icons.Filled.Settings,
            unselectedIcon = Icons.Outlined.Settings,
        ),
    )

    LaunchedEffect(pendingSharedUri, onboardingCompleted) {
        if (pendingSharedUri != null && onboardingCompleted) {
            navController.navigate(AddPurchaseRoute(sharedUri = pendingSharedUri))
            onSharedUriConsumed()
        }
    }

    LaunchedEffect(pendingDeepLink, onboardingCompleted) {
        if (pendingDeepLink != null && onboardingCompleted) {
            when (pendingDeepLink.ownerType) {
                "REFUND" -> navController.navigate(RefundDetailRoute(refundId = pendingDeepLink.ownerId))
                "MAINTENANCE" -> navController.navigate(MaintenanceListRoute())
                "WARRANTY", "RETURN", "PURCHASE" -> navController.navigate(PurchasesListRoute)
                else -> navController.navigate(DashboardRoute)
            }
            onDeepLinkConsumed()
        }
    }

    val currentTopLevel = topLevelDestinations.firstOrNull { dest ->
        currentDestination?.hierarchy?.any { it.hasRoute(dest.routeClass) } == true
    }

    val startDestination: Any = if (onboardingCompleted) DashboardRoute else OnboardingRoute

    Box(modifier = Modifier.fillMaxSize()) {
        NavHost(
            navController = navController,
            startDestination = startDestination,
            enterTransition = {
                fadeIn(tween(240)) + scaleIn(
                    initialScale = 0.97f,
                    animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
                )
            },
            exitTransition = { fadeOut(tween(180)) },
            popEnterTransition = { fadeIn(tween(220)) },
            popExitTransition = {
                fadeOut(tween(180)) + scaleOut(
                    targetScale = 0.97f,
                    animationSpec = tween(180),
                )
            },
        ) {
            composable<OnboardingRoute> {
                OnboardingRouteScreen(
                    onFinished = {
                        navController.navigate(DashboardRoute) {
                            popUpTo<OnboardingRoute> { inclusive = true }
                        }
                    },
                )
            }

            composable<DashboardRoute> {
                DashboardRouteScreen(
                    onAddPurchase = { navController.navigate(AddPurchaseRoute()) },
                    onAddRefund = { navController.navigate(AddRefundRoute()) },
                    onPrepareFollowUp = { navController.navigate(ComplaintDraftRoute()) },
                    onOpenMaintenance = { navController.navigate(MaintenanceListRoute()) },
                    onOpenPurchase = { id -> navController.navigate(PurchaseDetailRoute(purchaseId = id)) },
                    onOpenRefund = { id -> navController.navigate(RefundDetailRoute(refundId = id)) },
                )
            }

            composable<PurchasesListRoute> {
                PurchasesRouteScreen(
                    onAddPurchase = { navController.navigate(AddPurchaseRoute()) },
                    onPurchaseSelected = { id ->
                        navController.navigate(PurchaseDetailRoute(purchaseId = id))
                    },
                )
            }

            composable<AddPurchaseRoute> {
                AddEditPurchaseRouteScreen(
                    onSaved = { purchaseId ->
                        navController.popBackStack()
                        navController.navigate(PurchaseDetailRoute(purchaseId = purchaseId))
                    },
                    onBack = { navController.popBackStack() },
                )
            }

            composable<PurchaseDetailRoute> {
                PurchaseDetailRouteScreen(
                    onBack = { navController.popBackStack() },
                    onEditPurchase = { id -> navController.navigate(AddPurchaseRoute(editPurchaseId = id)) },
                    onCreateLinkedRefund = { pId, retId, merchant ->
                        navController.navigate(
                            AddRefundRoute(purchaseId = pId, returnId = retId, merchant = merchant),
                        )
                    },
                    onOpenRefund = { id -> navController.navigate(RefundDetailRoute(refundId = id)) },
                    onDraftComplaint = { pId -> navController.navigate(ComplaintDraftRoute(purchaseId = pId)) },
                    onOpenMaintenance = { pId -> navController.navigate(MaintenanceListRoute(purchaseId = pId)) },
                )
            }

            composable<RefundsListRoute> {
                RefundsRouteScreen(
                    onAddRefund = { navController.navigate(AddRefundRoute()) },
                    onOpenRefund = { id -> navController.navigate(RefundDetailRoute(refundId = id)) },
                    onPrepareFollowUp = { navController.navigate(ComplaintDraftRoute()) },
                )
            }

            composable<AddRefundRoute> {
                AddEditRefundRouteScreen(
                    onSaved = { refundId ->
                        navController.popBackStack()
                        navController.navigate(RefundDetailRoute(refundId = refundId))
                    },
                    onBack = { navController.popBackStack() },
                )
            }

            composable<RefundDetailRoute> {
                RefundDetailRouteScreen(
                    onBack = { navController.popBackStack() },
                    onEditRefund = { id -> navController.navigate(AddRefundRoute(editRefundId = id)) },
                    onDraftFollowUp = { refId, pId ->
                        navController.navigate(ComplaintDraftRoute(purchaseId = pId, refundId = refId))
                    },
                )
            }

            composable<ComplaintDraftRoute> {
                ComplaintDraftRouteScreen(
                    onBack = { navController.popBackStack() },
                )
            }

            composable<MaintenanceListRoute> {
                MaintenanceRouteScreen(
                    onBack = { navController.popBackStack() },
                )
            }

            composable<SettingsRoute> {
                SettingsRouteScreen()
            }
        }

        AnimatedVisibility(
            visible = currentTopLevel != null,
            modifier = Modifier.align(Alignment.BottomCenter),
            enter = slideInVertically(
                initialOffsetY = { it },
                animationSpec = spring(dampingRatio = 0.8f, stiffness = Spring.StiffnessMediumLow),
            ) + fadeIn(),
            exit = slideOutVertically(targetOffsetY = { it }) + fadeOut(),
        ) {
            val dockDestinations = topLevelDestinations.map { dest ->
                DockDestination(
                    id = dest.id,
                    label = stringResource(dest.labelRes),
                    selectedIcon = dest.selectedIcon,
                    unselectedIcon = dest.unselectedIcon,
                )
            }
            val quickAction: Pair<String, () -> Unit>? = when (currentTopLevel?.id) {
                "home", "products" -> stringResource(R.string.nav_add_purchase) to {
                    navController.navigate(AddPurchaseRoute())
                }
                "claims" -> stringResource(R.string.nav_add_refund) to {
                    navController.navigate(AddRefundRoute())
                }
                else -> null
            }

            FloatingClaimMateDock(
                destinations = dockDestinations,
                selectedId = currentTopLevel?.id ?: "home",
                onSelect = { selected ->
                    val target = topLevelDestinations.first { it.id == selected.id }
                    navController.navigate(target.route) {
                        popUpTo(navController.graph.findStartDestination().id) {
                            saveState = true
                        }
                        launchSingleTop = true
                        restoreState = true
                    }
                },
                quickActionContentDescription = quickAction?.first,
                onQuickAction = quickAction?.second,
            )
        }
    }
}
