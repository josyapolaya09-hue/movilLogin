package com.example.movillogin.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.movillogin.data.local.AppDatabase
import com.example.movillogin.data.local.entity.AsistenciaEntity
import com.example.movillogin.data.local.entity.UsuarioEntity
import com.example.movillogin.data.repository.UsuarioRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.*

class ReportesViewModel(app: Application) : AndroidViewModel(app) {
    private val db = AppDatabase.getInstance(app)
    private val repo = UsuarioRepository(db.usuarioDao(), db.asistenciaDao(), db.justificacionDao(), db.feriadoDao())

    private val _estadisticas = MutableStateFlow(mapOf("trabajadores" to 0, "asistencias" to 0, "tardanzas" to 0, "ausencias" to 0))
    val estadisticas: StateFlow<Map<String, Int>> = _estadisticas

    private val _asistenciasMes = MutableStateFlow<List<AsistenciaEntity>>(emptyList())
    val asistenciasMes: StateFlow<List<AsistenciaEntity>> = _asistenciasMes

    private val _asistenciasSemanaDetalle = MutableStateFlow<List<Triple<Int, Int, Int>>>(List(7) { Triple(0, 0, 0) })
    val asistenciasSemanaDetalle: StateFlow<List<Triple<Int, Int, Int>>> = _asistenciasSemanaDetalle

    private val _mesSeleccionado = MutableStateFlow(SimpleDateFormat("MM/yyyy", Locale.getDefault()).format(Date()))
    val mesSeleccionado: StateFlow<String> = _mesSeleccionado

    private val _fechaSeleccionada = MutableStateFlow<String?>(null) // null significa ver todo el mes
    val fechaSeleccionada: StateFlow<String?> = _fechaSeleccionada

    private val _trabajadorSeleccionado = MutableStateFlow<UsuarioEntity?>(null)
    val trabajadorSeleccionado: StateFlow<UsuarioEntity?> = _trabajadorSeleccionado

    private val _usuarios = MutableStateFlow<List<UsuarioEntity>>(emptyList())
    val usuarios: StateFlow<List<UsuarioEntity>> = _usuarios

    init {
        cargarUsuarios()
        cargarReporte(_mesSeleccionado.value)
    }

    private fun cargarUsuarios() {
        viewModelScope.launch {
            repo.listar().onSuccess {
                _usuarios.value = it.filter { user -> user.cargo != "Admin" }
            }
        }
    }

    fun cambiarTrabajador(usuario: UsuarioEntity?) {
        _trabajadorSeleccionado.value = usuario
        cargarReporte(_mesSeleccionado.value)
    }

    fun cambiarMes(nuevoMes: String) {
        _fechaSeleccionada.value = null
        _mesSeleccionado.value = nuevoMes
        cargarReporte(nuevoMes)
    }

    fun cambiarFecha(nuevaFecha: String?) {
        _fechaSeleccionada.value = nuevaFecha
        cargarReporte(_mesSeleccionado.value)
    }

    private fun cargarReporte(mesAnio: String) {
        viewModelScope.launch {
            val asistencias = repo.obtenerAsistenciasPorMes(mesAnio)
            val workers = repo.listar().getOrDefault(emptyList()).filter { it.cargo != "Admin" }
            val totalWorkers = workers.size
            
            val workerId = _trabajadorSeleccionado.value?.id
            val fechaFiltro = _fechaSeleccionada.value
            
            var filtradas = if (workerId != null) asistencias.filter { it.usuarioId == workerId } else asistencias
            if (fechaFiltro != null) {
                filtradas = filtradas.filter { it.fecha == fechaFiltro }
            }
            
            _asistenciasMes.value = filtradas
            
            // Si hay filtro de fecha o trabajador, calculamos estadísticas sobre la lista filtrada
            if (workerId != null || fechaFiltro != null) {
                val totalAsis = filtradas.count { it.estado == "Asistió" }
                val totalTard = filtradas.count { it.estado == "Tardanza" }
                val totalFaltas = filtradas.count { it.estado == "Falta" }
                
                _estadisticas.value = mapOf(
                    "trabajadores" to if (workerId != null) 1 else totalWorkers,
                    "asistencias" to totalAsis,
                    "tardanzas" to totalTard,
                    "ausencias" to totalFaltas
                )
            } else {
                _estadisticas.value = repo.obtenerEstadisticasMes(mesAnio)
            }
            
            procesarGraficoSemanalDetallado(if (fechaFiltro != null) filtradas else if (workerId != null) filtradas else asistencias, totalWorkers)
        }
    }

    private fun procesarGraficoSemanalDetallado(todas: List<AsistenciaEntity>, expectedPerDay: Int) {
        val conteoDias = MutableList(7) { Triple(0, 0, 0) } 
        val sdf = SimpleDateFormat("dd/MM/yyyy", Locale.getDefault())
        
        // Agrupar por usuario y fecha para que cada persona cuente como una marca al día
        val marcasPorUsuarioYFecha = todas.groupBy { it.usuarioId to it.fecha }

        marcasPorUsuarioYFecha.forEach { (_, asistenciasDelDia) ->
            try {
                val date = sdf.parse(asistenciasDelDia.first().fecha)
                if (date != null) {
                    val cal = Calendar.getInstance()
                    cal.time = date
                    
                    // Ajustar el índice para 7 días: Lunes=0, ..., Domingo=6
                    val dayOfWeek = cal.get(Calendar.DAY_OF_WEEK)
                    val index = if (dayOfWeek == Calendar.SUNDAY) 6 else dayOfWeek - 2
                    
                    if (index in 0..6) {
                        val estadoPrincipal = when {
                            asistenciasDelDia.any { it.estado == "Falta" } -> "Falta"
                            asistenciasDelDia.any { it.estado == "Tardanza" } -> "Tardanza"
                            asistenciasDelDia.any { it.estado == "Asistió" } -> "Asistió"
                            else -> null
                        }

                        if (estadoPrincipal != null) {
                            val current = conteoDias[index]
                            conteoDias[index] = when(estadoPrincipal) {
                                "Asistió" -> current.copy(first = current.first + 1)
                                "Tardanza" -> current.copy(second = current.second + 1)
                                "Falta" -> current.copy(third = current.third + 1)
                                else -> current
                            }
                        }
                    }
                }
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }

        _asistenciasSemanaDetalle.value = conteoDias
    }
}
