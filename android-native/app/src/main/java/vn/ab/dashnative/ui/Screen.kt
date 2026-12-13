package vn.ab.dashnative.ui

sealed class Screen(val route: String) {
    data object Dashboard : Screen("dashboard")
    data object Settings : Screen("settings")
    data object Diagnostics : Screen("diagnostics")
    data object Logs : Screen("logs")
    data object Drag : Screen("drag")
    data object TripHistory : Screen("trip_history")
    data object TripResult : Screen("trip_result/{tripId}") {
        fun route(tripId: String) = "trip_result/$tripId"
    }
}
