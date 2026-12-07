package org.umn.utsmap.navigation

sealed class ScreenRoutes(val route: String) {
    object Landing : ScreenRoutes("landing")
    object Login : ScreenRoutes("login/{role}") {
        fun createRoute(role: String) = "login/$role"
    }
    object Register : ScreenRoutes("register/{role}") {
        fun createRoute(role: String) = "register/$role"
    }
    object Search : ScreenRoutes("search")
    object Detail : ScreenRoutes("detail/{kosId}") {
        fun createRoute(kosId: Int) = "detail/$kosId"
    }
    object Application : ScreenRoutes("application/{kosId}") {
        fun createRoute(kosId: Int) = "application/$kosId"
    }
    object Payment : ScreenRoutes("payment?invoiceId={invoiceId}") {
        fun createRoute(invoiceId: String? = null): String {
            return if (invoiceId.isNullOrBlank()) "payment" else "payment?invoiceId=$invoiceId"
        }
    }
    object RentalStatus : ScreenRoutes("rental_status")
    object Notification : ScreenRoutes("notification")
    object Account : ScreenRoutes("account")

    object OwnerDashboard : ScreenRoutes("owner_dashboard")
    object OwnerManageRooms : ScreenRoutes("owner_manage_rooms")
    object OwnerBilling : ScreenRoutes("owner_billing")
    object OwnerAccount : ScreenRoutes("owner_account")
}