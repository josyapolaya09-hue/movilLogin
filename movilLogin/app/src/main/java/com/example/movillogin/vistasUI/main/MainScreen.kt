package com.example.movillogin.vistasUI.main

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Assignment
import androidx.compose.material.icons.automirrored.filled.ExitToApp
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.movillogin.ui.theme.*
import com.example.movillogin.vistasUI.asistencia.AsistenciasAdminScreen
import com.example.movillogin.vistasUI.dashboard.DashboardContent
import com.example.movillogin.vistasUI.usuario.ListarUsuariosScreen
import com.example.movillogin.vistasUI.usuario.PerfilAdminScreen
import com.example.movillogin.vistasUI.usuario.RegistroScreen
import com.example.movillogin.vistasUI.reportes.ReportesScreen
import com.example.movillogin.vistasUI.reportes.ReportesDescuentosScreen
import com.example.movillogin.vistasUI.admin.ConfiguracionScreen
import com.example.movillogin.navegacion.Routes
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MainScreen(onLogout: () -> Unit) {
    val navController = rememberNavController()
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route
    
    val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)
    val scope = rememberCoroutineScope()

    val items = listOf(
        Triple("admin_home", "Inicio", Icons.Default.Home),
        Triple(Routes.Listar.route, "Personal", Icons.Default.People),
        Triple("asistencias", "Marcas", Icons.AutoMirrored.Filled.Assignment),
        Triple("perfil", "Perfil", Icons.Default.Person),
        Triple(Routes.Reportes.route, "Reportes", Icons.Default.Assessment),
        Triple("descuentos", "Horas y Descuentos", Icons.Default.MoneyOff),
        Triple("solicitudes", "Permisos y Faltas", Icons.Default.Rule),
        Triple("feriados", "Calendario Feriados", Icons.Default.CalendarToday),
        Triple("config", "Ajustes Local", Icons.Default.Settings)
    )

    ModalNavigationDrawer(
        drawerState = drawerState,
        drawerContent = {
            ModalDrawerSheet(
                drawerContainerColor = MaterialTheme.colorScheme.surface,
                drawerShape = RoundedCornerShape(topEnd = 24.dp, bottomEnd = 24.dp)
            ) {
                Spacer(modifier = Modifier.height(24.dp))
                Text(
                    "MENÚ ADMIN",
                    modifier = Modifier.padding(24.dp),
                    style = MaterialTheme.typography.titleLarge,
                    color = PrimaryModern,
                    fontWeight = FontWeight.ExtraBold
                )
                HorizontalDivider(modifier = Modifier.padding(horizontal = 24.dp), color = PrimaryModern.copy(alpha = 0.1f))
                Spacer(modifier = Modifier.height(12.dp))
                
                items.forEach { (route, label, icon) ->
                    val isSelected = currentRoute == route
                    NavigationDrawerItem(
                        icon = { Icon(icon, contentDescription = null) },
                        label = { Text(label, fontWeight = FontWeight.Bold) },
                        selected = isSelected,
                        onClick = {
                            scope.launch { drawerState.close() }
                            navController.navigate(route) {
                                popUpTo(navController.graph.findStartDestination().id) {
                                    saveState = true
                                }
                                launchSingleTop = true
                                restoreState = true
                            }
                        },
                        modifier = Modifier.padding(NavigationDrawerItemDefaults.ItemPadding),
                        colors = NavigationDrawerItemDefaults.colors(
                            selectedContainerColor = PrimaryModern.copy(alpha = 0.1f),
                            selectedIconColor = PrimaryModern,
                            selectedTextColor = PrimaryModern,
                            unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                            unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    )
                }
                
                Spacer(modifier = Modifier.weight(1f))
                
                NavigationDrawerItem(
                    icon = { Icon(Icons.AutoMirrored.Filled.ExitToApp, null) },
                    label = { Text("Cerrar Sesión", fontWeight = FontWeight.Bold) },
                    selected = false,
                    onClick = {
                        scope.launch { drawerState.close() }
                        onLogout()
                    },
                    modifier = Modifier.padding(NavigationDrawerItemDefaults.ItemPadding),
                    colors = NavigationDrawerItemDefaults.colors(
                        unselectedIconColor = ErrorModern,
                        unselectedTextColor = ErrorModern
                    )
                )
                Spacer(modifier = Modifier.height(24.dp))
            }
        }
    ) {
        Scaffold(
            containerColor = MaterialTheme.colorScheme.background,
            topBar = {
                TopAppBar(
                    title = { 
                        Column {
                            Text(
                                "TIENDA RINS", 
                                color = MaterialTheme.colorScheme.onBackground, 
                                fontSize = 18.sp, 
                                fontWeight = FontWeight.ExtraBold
                            )
                            Text(
                                "Panel de Control", 
                                color = PrimaryModern, 
                                fontSize = 11.sp, 
                                fontWeight = FontWeight.Bold
                            )
                        }
                    },
                    navigationIcon = {
                        IconButton(onClick = { scope.launch { drawerState.open() } }) {
                            Icon(Icons.Default.Menu, null, tint = MaterialTheme.colorScheme.onBackground)
                        }
                    },
                    actions = {
                        IconButton(onClick = {
                            navController.navigate("admin_home") {
                                popUpTo(navController.graph.startDestinationId) {
                                    inclusive = false
                                }
                                launchSingleTop = true
                            }
                        }) {
                            Icon(Icons.Default.Home, "Inicio", tint = PrimaryModern)
                        }
                        IconButton(onClick = onLogout) {
                            Icon(Icons.AutoMirrored.Filled.ExitToApp, null, tint = ErrorModern)
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background)
                )
            }
        ) { padding ->
            NavHost(
                navController = navController,
                startDestination = "admin_home",
                modifier = Modifier.fillMaxSize().padding(padding).background(MaterialTheme.colorScheme.background)
            ) {
                composable("admin_home") { DashboardContent { route -> 
                    navController.navigate(route) 
                }}
                composable(Routes.Listar.route) { ListarUsuariosScreen(navController) }
                composable("asistencias") { AsistenciasAdminScreen(onBackToHome = { 
                    navController.navigate("admin_home") { popUpTo("admin_home") { inclusive = false } } 
                }) }
                composable("perfil") { PerfilAdminScreen() }
                composable(Routes.Reportes.route) { ReportesScreen(onBackToHome = { 
                    navController.navigate("admin_home") { popUpTo("admin_home") { inclusive = false } }
                }) }
                composable("descuentos") { ReportesDescuentosScreen(onBack = { 
                    navController.navigate("admin_home") { popUpTo("admin_home") { inclusive = false } }
                }) }
                composable("solicitudes") { com.example.movillogin.vistasUI.admin.SolicitudesAdminScreen(onBack = {
                    navController.navigate("admin_home") { popUpTo("admin_home") { inclusive = false } }
                }) }
                composable("feriados") { com.example.movillogin.vistasUI.admin.FeriadosAdminScreen(onBack = {
                    navController.navigate("admin_home") { popUpTo("admin_home") { inclusive = false } }
                }) }
                composable("config") { ConfiguracionScreen() }
                composable(Routes.Registro.route) {
                    RegistroScreen(onRegistroSuccess = {
                        navController.popBackStack()
                    })
                }
            }
        }
    }
}
