package com.teamdrishty.cashguard.ui.navigation

import androidx.compose.runtime.Composable
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.google.gson.Gson
import com.teamdrishty.cashguard.ui.screens.EnhancedResultScreen
import com.teamdrishty.cashguard.ui.screens.HomeScreen
import com.teamdrishty.cashguard.ui.screens.ScanScreen
import com.teamdrishty.cashguard.ui.screens.SplashScreen
import com.teamdrishty.cashguard.utils.ClassificationResult

@Composable
fun Navigation() {
    val navController = rememberNavController()

    NavHost(
        navController = navController,
        startDestination = "splash"
    ) {
        composable("splash") {
            SplashScreen(navController = navController)
        }
        composable("home") {
            HomeScreen(navController = navController)
        }

        composable(
            route = "result/{resultJson}",
            arguments = listOf(navArgument("resultJson") { type = NavType.StringType })
        ) { backStackEntry ->
            val resultJson = backStackEntry.arguments?.getString("resultJson")
            val result = Gson().fromJson(resultJson, ClassificationResult::class.java)
            EnhancedResultScreen(
                navController = navController,
                result = result
            )
        }

        // FIXED: Only ONE scan route with optional denomination parameter
        composable(
            route = "scan/{denomination}?",
            arguments = listOf(
                navArgument("denomination") {
                    type = NavType.StringType
                    defaultValue = "200"  // Default to 200 Taka
                    nullable = true
                }
            )
        ) { backStackEntry ->
            val denomination = backStackEntry.arguments?.getString("denomination") ?: "200"
            ScanScreen(
                navController = navController,
                denomination = denomination
            )
        }
    }
}