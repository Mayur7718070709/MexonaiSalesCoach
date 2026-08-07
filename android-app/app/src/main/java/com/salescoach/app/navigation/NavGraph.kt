package com.salescoach.app.navigation

import androidx.compose.runtime.Composable
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.salescoach.app.screens.*

object Routes {
    const val LOGIN = "login"
    const val HOME = "home"
    const val RECORDING = "recording"
    const val ANALYSIS = "analysis/{callId}"
    const val DASHBOARD = "dashboard"

    fun analysis(callId: String) = "analysis/$callId"
}

@Composable
fun AppNavGraph() {
    val navController: NavHostController = rememberNavController()

    NavHost(navController = navController, startDestination = Routes.LOGIN) {
        composable(Routes.LOGIN) {
            LoginScreen(
                onLoginSuccess = {
                    navController.navigate(Routes.HOME) {
                        popUpTo(Routes.LOGIN) { inclusive = true }
                    }
                }
            )
        }

        composable(Routes.HOME) {
            HomeScreen(
                onStartRecording = { navController.navigate(Routes.RECORDING) },
                onOpenDashboard = { navController.navigate(Routes.DASHBOARD) },
                onOpenCall = { callId -> navController.navigate(Routes.analysis(callId)) },
            )
        }

        composable(Routes.RECORDING) {
            RecordingScreen(
                onRecordingComplete = {
                    navController.popBackStack()
                }
            )
        }

        composable(Routes.ANALYSIS) { backStackEntry ->
            val callId = backStackEntry.arguments?.getString("callId") ?: return@composable
            AnalysisScreen(callId = callId)
        }

        composable(Routes.DASHBOARD) {
            DashboardScreen()
        }
    }
}
