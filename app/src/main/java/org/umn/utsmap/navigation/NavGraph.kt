package org.umn.utsmap.navigation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import org.umn.utsmap.data.repository.KostellaRepository
import org.umn.utsmap.data.repository.UserRole
import org.umn.utsmap.ui.screen.account.AccountScreen
import org.umn.utsmap.ui.screen.application.ApplicationScreen
import org.umn.utsmap.ui.screen.auth.LoginScreen
import org.umn.utsmap.ui.screen.auth.RegisterScreen
import org.umn.utsmap.ui.screen.detail.DetailScreen
import org.umn.utsmap.ui.screen.landing.LandingScreen
import org.umn.utsmap.ui.screen.notification.NotificationScreen
import org.umn.utsmap.ui.screen.owner.ManageRoomsScreen
import org.umn.utsmap.ui.screen.owner.OwnerAccountScreen
import org.umn.utsmap.ui.screen.owner.OwnerBillingScreen
import org.umn.utsmap.ui.screen.owner.OwnerDashboardScreen
import org.umn.utsmap.ui.screen.payment.PaymentScreen
import org.umn.utsmap.ui.screen.rental.RentalStatusScreen
import org.umn.utsmap.ui.screen.search.SearchScreen

@Composable
fun NavGraph(
    navController: NavHostController = rememberNavController()
) {
    val navigateToTenantTab: (Int) -> Unit = { tabIndex ->
        val destination = when (tabIndex) {
            0 -> ScreenRoutes.Search.route
            1 -> ScreenRoutes.RentalStatus.route
            2 -> ScreenRoutes.Notification.route
            else -> ScreenRoutes.Account.route
        }
        val currentRoute = navController.currentBackStackEntry?.destination?.route
        if (currentRoute != destination) {
            if (tabIndex == 0) {
                val popped = navController.popBackStack(ScreenRoutes.Search.route, inclusive = false)
                if (!popped) {
                    navController.navigate(ScreenRoutes.Search.route) {
                        popUpTo(navController.graph.id) { inclusive = true }
                        launchSingleTop = true
                    }
                }
            } else {
                navController.navigate(destination) {
                    popUpTo(ScreenRoutes.Search.route) {
                        saveState = false
                    }
                    launchSingleTop = true
                }
            }
        }
    }

    val navigateToOwnerTab: (Int) -> Unit = { tabIndex ->
        val destination = when (tabIndex) {
            0 -> ScreenRoutes.OwnerDashboard.route
            1 -> ScreenRoutes.OwnerManageRooms.route
            2 -> ScreenRoutes.OwnerBilling.route
            else -> ScreenRoutes.OwnerAccount.route
        }
        val currentRoute = navController.currentBackStackEntry?.destination?.route
        if (currentRoute != destination) {
            if (tabIndex == 0) {
                val popped = navController.popBackStack(ScreenRoutes.OwnerDashboard.route, inclusive = false)
                if (!popped) {
                    navController.navigate(ScreenRoutes.OwnerDashboard.route) {
                        popUpTo(navController.graph.id) { inclusive = true }
                        launchSingleTop = true
                    }
                }
            } else {
                navController.navigate(destination) {
                    popUpTo(ScreenRoutes.OwnerDashboard.route) {
                        saveState = false
                    }
                    launchSingleTop = true
                }
            }
        }
    }

    val openTenantLogin: () -> Unit = {
        KostellaRepository.setPendingRentKosId(null)
        navController.navigate(ScreenRoutes.Login.createRoute("TENANT"))
    }

    val openTenantRegister: () -> Unit = {
        KostellaRepository.setPendingRentKosId(null)
        navController.navigate(ScreenRoutes.Register.createRoute("TENANT"))
    }

    val onAuthSuccess: (UserRole) -> Unit = { role ->
        if (role == UserRole.OWNER) {
            navController.navigate(ScreenRoutes.OwnerDashboard.route) {
                popUpTo(navController.graph.id) { inclusive = true }
                launchSingleTop = true
            }
        } else {
            val pendingKosId = KostellaRepository.consumePendingRentKosId()
            if (pendingKosId != null) {
                navController.navigate(ScreenRoutes.Application.createRoute(pendingKosId)) {
                    popUpTo(ScreenRoutes.Detail.route) { inclusive = false }
                    launchSingleTop = true
                }
            } else {
                navController.navigate(ScreenRoutes.Search.route) {
                    popUpTo(navController.graph.id) { inclusive = true }
                    launchSingleTop = true
                }
            }
        }
    }

    NavHost(
        navController = navController,
        startDestination = ScreenRoutes.Landing.route
    ) {
        composable(route = ScreenRoutes.Landing.route) {
            val session by KostellaRepository.userSession.collectAsState()
            LaunchedEffect(session.isLoggedIn, session.role) {
                if (session.isLoggedIn) {
                    val dest = if (session.role == UserRole.OWNER) {
                        ScreenRoutes.OwnerDashboard.route
                    } else {
                        ScreenRoutes.Search.route
                    }
                    navController.navigate(dest) {
                        popUpTo(ScreenRoutes.Landing.route) { inclusive = true }
                        launchSingleTop = true
                    }
                }
            }
            LandingScreen(
                onTenantClick = {
                    navController.navigate(ScreenRoutes.Search.route) {
                        popUpTo(ScreenRoutes.Landing.route) { inclusive = true }
                    }
                },
                onOwnerClick = {
                    navController.navigate(ScreenRoutes.Register.createRoute("OWNER"))
                },
                onLoginClick = openTenantLogin
            )
        }

        composable(
            route = ScreenRoutes.Login.route,
            arguments = listOf(navArgument("role") { type = NavType.StringType })
        ) {
            LoginScreen(
                onBackClick = { navController.popBackStack() },
                onNavigateToRegister = { role ->
                    navController.navigate(ScreenRoutes.Register.createRoute(role.name)) {
                        popUpTo(ScreenRoutes.Login.route) { inclusive = true }
                    }
                },
                onLoginSuccess = onAuthSuccess
            )
        }

        composable(
            route = ScreenRoutes.Register.route,
            arguments = listOf(navArgument("role") { type = NavType.StringType })
        ) {
            RegisterScreen(
                onBackClick = { navController.popBackStack() },
                onNavigateToLogin = { role ->
                    navController.navigate(ScreenRoutes.Login.createRoute(role.name)) {
                        popUpTo(ScreenRoutes.Register.route) { inclusive = true }
                    }
                },
                onRegisterSuccess = onAuthSuccess
            )
        }

        composable(route = ScreenRoutes.Search.route) {
            SearchScreen(
                onKosClick = { kosId ->
                    navController.navigate(ScreenRoutes.Detail.createRoute(kosId))
                },
                onTabSelected = navigateToTenantTab
            )
        }

        composable(
            route = ScreenRoutes.Detail.route,
            arguments = listOf(navArgument("kosId") { type = NavType.StringType })
        ) {
            DetailScreen(
                onBackClick = { navController.popBackStack() },
                onRentClick = { kosId ->
                    navController.navigate(ScreenRoutes.Application.createRoute(kosId))
                },
                onRequireRegister = { kosId ->
                    KostellaRepository.setPendingRentKosId(kosId)
                    navController.navigate(ScreenRoutes.Register.createRoute("TENANT"))
                },
                onRequireLogin = { kosId ->
                    KostellaRepository.setPendingRentKosId(kosId)
                    navController.navigate(ScreenRoutes.Login.createRoute("TENANT"))
                }
            )
        }

        composable(
            route = ScreenRoutes.Application.route,
            arguments = listOf(navArgument("kosId") { type = NavType.StringType })
        ) {
            ApplicationScreen(
                onBackClick = { navController.popBackStack() },
                onSubmitSuccess = {
                    navController.navigate(ScreenRoutes.RentalStatus.route) {
                        popUpTo(ScreenRoutes.Search.route) { saveState = false }
                        launchSingleTop = true
                    }
                }
            )
        }

        composable(
            route = ScreenRoutes.Payment.route,
            arguments = listOf(
                navArgument("invoiceId") {
                    type = NavType.StringType
                    nullable = true
                    defaultValue = null
                }
            )
        ) {
            PaymentScreen(
                onBackClick = { navController.popBackStack() },
                onPaymentSuccess = {
                    navController.navigate(ScreenRoutes.Notification.route) {
                        popUpTo(ScreenRoutes.Search.route) { saveState = false }
                        launchSingleTop = true
                    }
                }
            )
        }

        composable(route = ScreenRoutes.RentalStatus.route) {
            RentalStatusScreen(
                onPayClick = { invoiceId ->
                    navController.navigate(ScreenRoutes.Payment.createRoute(invoiceId))
                },
                onDetailClick = { kosId ->
                    navController.navigate(ScreenRoutes.Detail.createRoute(kosId))
                },
                onExploreClick = { navigateToTenantTab(0) },
                onLoginClick = openTenantLogin,
                onRegisterClick = openTenantRegister,
                onTabSelected = navigateToTenantTab
            )
        }

        composable(route = ScreenRoutes.Notification.route) {
            NotificationScreen(
                onPayInvoiceClick = { invoiceId ->
                    navController.navigate(ScreenRoutes.Payment.createRoute(invoiceId))
                },
                onLoginClick = openTenantLogin,
                onRegisterClick = openTenantRegister,
                onTabSelected = navigateToTenantTab
            )
        }

        composable(route = ScreenRoutes.Account.route) {
            AccountScreen(
                onKosClick = { kosId ->
                    navController.navigate(ScreenRoutes.Detail.createRoute(kosId))
                },
                onLoginClick = openTenantLogin,
                onRegisterClick = openTenantRegister,
                onLogoutClick = {
                    navController.navigate(ScreenRoutes.Landing.route) {
                        popUpTo(navController.graph.id) { inclusive = true }
                        launchSingleTop = true
                    }
                },
                onTabSelected = navigateToTenantTab
            )
        }

        composable(route = ScreenRoutes.OwnerDashboard.route) {
            OwnerDashboardScreen(onTabSelected = navigateToOwnerTab)
        }

        composable(route = ScreenRoutes.OwnerManageRooms.route) {
            ManageRoomsScreen(onTabSelected = navigateToOwnerTab)
        }

        composable(route = ScreenRoutes.OwnerBilling.route) {
            OwnerBillingScreen(onTabSelected = navigateToOwnerTab)
        }

        composable(route = ScreenRoutes.OwnerAccount.route) {
            OwnerAccountScreen(
                onLogoutClick = {
                    navController.navigate(ScreenRoutes.Landing.route) {
                        popUpTo(navController.graph.id) { inclusive = true }
                        launchSingleTop = true
                    }
                },
                onTabSelected = navigateToOwnerTab
            )
        }
    }
}