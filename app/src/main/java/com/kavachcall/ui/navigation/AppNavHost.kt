package com.kavachcall.ui.navigation

import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.kavachcall.KavachCallApplication
import com.kavachcall.ui.screens.DashboardScreen
import com.kavachcall.ui.screens.DemoScreen
import com.kavachcall.ui.screens.EmergencyScreen
import com.kavachcall.ui.screens.GuardianSetupScreen
import com.kavachcall.ui.screens.IncidentHistoryScreen
import com.kavachcall.ui.screens.CoolOffScreen
import com.kavachcall.ui.screens.ModelStatusScreen
import com.kavachcall.ui.screens.MonitoringScreen
import com.kavachcall.ui.screens.PrivacyConsentScreen
import com.kavachcall.ui.screens.RiskGaugeScreen
import com.kavachcall.ui.screens.SettingsScreen
import com.kavachcall.ui.screens.WelcomeScreen

@Composable
fun AppNavHost() {
    val navController = rememberNavController()
    val app = LocalContext.current.applicationContext as KavachCallApplication
    val start = if (app.preferences.onboardingComplete) Routes.DASHBOARD else Routes.WELCOME

    NavHost(navController = navController, startDestination = start) {
        composable(Routes.WELCOME) {
            WelcomeScreen(onGetStarted = { navController.navigate(Routes.PRIVACY) })
        }
        composable(Routes.PRIVACY) {
            PrivacyConsentScreen(
                onDone = {
                    app.preferences.onboardingComplete = true
                    navController.navigate(Routes.DASHBOARD) {
                        popUpTo(Routes.WELCOME) { inclusive = true }
                    }
                },
                onBack = { navController.popBackStack() },
            )
        }
        composable(Routes.DASHBOARD) {
            DashboardScreen(onNavigate = { route -> navController.navigate(route) })
        }
        composable(Routes.MONITORING) {
            MonitoringScreen(onBack = { navController.popBackStack() })
        }
        composable(Routes.RISK) {
            RiskGaugeScreen(
                onBack = { navController.popBackStack() },
                onNavigate = { route -> navController.navigate(route) },
            )
        }
        composable(Routes.GUARDIAN) {
            GuardianSetupScreen(onBack = { navController.popBackStack() })
        }
        composable(Routes.INCIDENTS) {
            IncidentHistoryScreen(onBack = { navController.popBackStack() })
        }
        composable(Routes.COOL_OFF) {
            CoolOffScreen(onBack = { navController.popBackStack() })
        }
        composable(Routes.EMERGENCY) {
            EmergencyScreen(onBack = { navController.popBackStack() })
        }
        composable(Routes.MODEL_STATUS) {
            ModelStatusScreen(onBack = { navController.popBackStack() })
        }
        composable(Routes.SETTINGS) {
            SettingsScreen(onBack = { navController.popBackStack() })
        }
        composable(Routes.DEMO) {
            DemoScreen(onBack = { navController.popBackStack() })
        }
    }
}
