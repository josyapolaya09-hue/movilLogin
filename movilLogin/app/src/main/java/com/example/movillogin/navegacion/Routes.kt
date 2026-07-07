package com.example.movillogin.navegacion

sealed class Routes(val route: String) {
    object Splash : Routes("splash")
    object Login : Routes("login")
    object Registro : Routes("registro") // Admin context
    object RegistroTrabajador : Routes("registro_trabajador") // Worker context
    object Dashboard : Routes("dashboard") // Admin flow
    object WorkerDashboard : Routes("worker_dashboard")
    object Listar : Routes("listar")
    object Reportes : Routes("reportes")
    object Mapa : Routes("mapa")
    object DetalleAsistencia : Routes("detalle_asistencia")
}