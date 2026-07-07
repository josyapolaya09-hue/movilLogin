package com.example.movillogin.navegacion

import androidx.compose.runtime.Composable
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.movillogin.vistasUI.login.LoginScreen
import com.example.movillogin.vistasUI.main.MainScreen
import com.example.movillogin.vistasUI.main.SplashScreen
import com.example.movillogin.vistasUI.usuario.RegistroTrabajadorScreen
import com.example.movillogin.vistasUI.worker.WorkerDashboardScreen
import com.example.movillogin.vistasUI.worker.MapaScreen
import com.example.movillogin.vistasUI.worker.DetalleAsistenciaScreen

@Composable
fun AppNavigation() {

    val navController = rememberNavController()

    NavHost(
        navController = navController,
        startDestination = Routes.Splash.route
    ) {
        composable(Routes.Splash.route) {
            SplashScreen(navController)
        }

        composable(Routes.Login.route) {
            LoginScreen(navController)
        }

        composable(Routes.RegistroTrabajador.route) {
            RegistroTrabajadorScreen(
                onRegistroSuccess = {
                    navController.popBackStack()
                }
            )
        }

        composable(Routes.Dashboard.route) {
            MainScreen(onLogout = {
                navController.navigate(Routes.Login.route) {
                    popUpTo(0) { inclusive = true }
                }
            })
        }

        composable(
            route = "${Routes.WorkerDashboard.route}/{usuarioId}",
            arguments = listOf(navArgument("usuarioId") { type = NavType.IntType })
        ) { backStackEntry ->
            val usuarioId = backStackEntry.arguments?.getInt("usuarioId") ?: 0
            WorkerDashboardScreen(navController, usuarioId)
        }

        composable(Routes.Mapa.route) {
            MapaScreen(navController)
        }

        composable(
            route = "${Routes.DetalleAsistencia.route}/{usuarioId}/{fecha}",
            arguments = listOf(
                navArgument("usuarioId") { type = NavType.IntType },
                navArgument("fecha") { type = NavType.StringType }
            )
        ) { backStackEntry ->
            val usuarioId = backStackEntry.arguments?.getInt("usuarioId") ?: 0
            val fecha = backStackEntry.arguments?.getString("fecha")?.replace("-", "/") ?: ""
            DetalleAsistenciaScreen(navController, usuarioId, fecha)
        }
    }
}
