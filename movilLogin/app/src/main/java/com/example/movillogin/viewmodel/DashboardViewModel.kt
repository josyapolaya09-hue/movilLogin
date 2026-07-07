package com.example.movillogin.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.movillogin.data.local.AppDatabase
import com.example.movillogin.data.local.entity.AsistenciaEntity
import com.example.movillogin.data.local.entity.UsuarioEntity
import com.example.movillogin.data.repository.UsuarioRepository
import com.example.movillogin.util.CloudTime
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.*

class DashboardViewModel(app: Application) : AndroidViewModel(app) {
    private val db = AppDatabase.getInstance(app)
    private val repo = UsuarioRepository(db.usuarioDao(), db.asistenciaDao(), db.justificacionDao(), db.feriadoDao())

    private val _usuarios = MutableStateFlow<List<UsuarioEntity>>(emptyList())
    val usuarios: StateFlow<List<UsuarioEntity>> = _usuarios

    private val _asistencias = MutableStateFlow<List<AsistenciaEntity>>(emptyList())
    val asistencias: StateFlow<List<AsistenciaEntity>> = _asistencias

    private val _estadisticas = MutableStateFlow(mapOf("trabajadores" to 0, "asistencias" to 0, "tardanzas" to 0, "ausencias" to 0))
    val estadisticas: StateFlow<Map<String, Int>> = _estadisticas

    private val _mensaje = MutableStateFlow<String?>(null)
    val mensaje: StateFlow<String?> = _mensaje

    private var timeOffset: Long = 0

    init {
        sincronizarReloj()
        observarUsuarios()
        observarAsistencias()
    }

    private fun sincronizarReloj() {
        viewModelScope.launch {
            try {
                val netTime = CloudTime.getNetworkTime()
                timeOffset = netTime.time - System.currentTimeMillis()
            } catch (e: Exception) {
                timeOffset = 0
            }
        }
    }

    private fun observarUsuarios() {
        viewModelScope.launch {
            repo.listarFlow().collect {
                _usuarios.value = it
            }
        }
    }

    fun cargarDatos() {
        // Ya no es necesario cargar manualmente si observamos el Flow, 
        // pero lo dejamos vacío por compatibilidad con la UI si se llama.
    }

    private fun observarAsistencias() {
        viewModelScope.launch {
            combine(_usuarios, repo.listarAsistencias()) { usuariosActuales, listaReal ->
                val ahora = Date(System.currentTimeMillis() + timeOffset)
                val sdf = SimpleDateFormat("dd/MM/yyyy", Locale.getDefault())
                val sdfHora = SimpleDateFormat("HH:mm", Locale.getDefault())
                val hoyStr = sdf.format(ahora)
                
                if (usuariosActuales.isEmpty()) return@combine listaReal

                val listaFinal = listaReal.toMutableList()
                val workers = usuariosActuales.filter { it.cargo != "Admin" }
                
                // Revisar Hoy y Ayer para inyectar faltas si el turno ya cerró
                val dias = listOf(0, -1)
                dias.forEach { offset ->
                    val cal = Calendar.getInstance().apply { 
                        time = ahora
                        add(Calendar.DAY_OF_YEAR, offset)
                    }
                    val fechaFiltro = sdf.format(cal.time)
                    val esHoy = (offset == 0)

                    workers.forEach { user ->
                        val marcas = listaReal.filter { it.usuarioId == user.id && it.fecha.trim() == fechaFiltro.trim() }
                        
                        // --- FIX: Solo marcar falta si la fecha del calendario >= fechaIngreso del trabajador ---
                        val fechaIngreso = try { sdf.parse(user.fechaIngreso) } catch(e: Exception) { null }
                        val esFechaValida = fechaIngreso != null && !cal.time.before(fechaIngreso)

                        if (marcas.isEmpty() && esFechaValida) {
                            val limiteSalida = sdfHora.parse(user.horaSalidaAsignada)
                            val horaComparar = if (esHoy) sdfHora.parse(sdfHora.format(ahora)) else sdfHora.parse("23:59")
                            
                            if (horaComparar != null && limiteSalida != null && horaComparar.after(limiteSalida)) {
                                val dayMapped = if (cal.get(Calendar.DAY_OF_WEEK) == Calendar.SUNDAY) "7" else (cal.get(Calendar.DAY_OF_WEEK) - 1).toString()
                                if (user.diasTrabajados.split(",").contains(dayMapped)) {
                                    listaFinal.add(AsistenciaEntity(
                                        usuarioId = user.id,
                                        nombreTrabajador = user.nombreCompleto,
                                        cargo = user.cargo,
                                        fecha = fechaFiltro,
                                        hora = "--:--",
                                        tipo = "Falta",
                                        estado = "Falta",
                                        observacion = "Jornada laboral concluida automáticamente."
                                    ))
                                }
                            }
                        }
                    }
                }

                // Actualizar estadísticas de HOY basándonos en la lista final
                val entradasHoy = listaReal.count { it.fecha == hoyStr && it.tipo == "Entrada" }
                val tardanzasHoy = listaReal.count { it.fecha == hoyStr && it.estado == "Tardanza" }
                val faltasHoy = listaFinal.count { it.fecha == hoyStr && it.estado == "Falta" }

                _estadisticas.value = mapOf(
                    "trabajadores" to workers.size,
                    "asistencias" to entradasHoy,
                    "tardanzas" to tardanzasHoy,
                    "ausencias" to faltasHoy
                )

                listaFinal.sortedByDescending { 
                    try { 
                        val timeStr = if (it.hora == "--:--" || it.hora.isEmpty()) "23:59:59" else it.hora
                        SimpleDateFormat("dd/MM/yyyy HH:mm:ss", Locale.getDefault()).parse("${it.fecha} $timeStr")
                    } catch(e: Exception) { Date(0) }
                }
            }.collect {
                _asistencias.value = it
            }
        }
    }

    fun registrarAsistencia(trabajador: UsuarioEntity, tipo: String, observacion: String = "") {
        viewModelScope.launch {
            val ahora = Calendar.getInstance()
            val fecha = SimpleDateFormat("dd/MM/yyyy", Locale.getDefault()).format(ahora.time)
            val hora = SimpleDateFormat("HH:mm:ss", Locale.getDefault()).format(ahora.time)
            
            // Lógica simple de tardanza: si es entrada y después de las 08:05 AM
            var estado = "N/A"
            if (tipo == "Entrada") {
                val limite = ahora.clone() as Calendar
                limite.set(Calendar.HOUR_OF_DAY, 8)
                limite.set(Calendar.MINUTE, 5)
                estado = if (ahora.after(limite)) "Tardanza" else "Puntual"
            }

            val asistencia = AsistenciaEntity(
                usuarioId = trabajador.id,
                nombreTrabajador = trabajador.nombreCompleto,
                cargo = trabajador.cargo,
                fecha = fecha,
                hora = hora,
                tipo = tipo,
                estado = estado,
                observacion = observacion
            )

            repo.registrarAsistencia(asistencia).onSuccess {
                _mensaje.value = "Asistencia registrada: $tipo"
            }.onFailure {
                _mensaje.value = "Error: ${it.message}"
            }
        }
    }

    fun eliminarTrabajador(usuario: UsuarioEntity) {
        viewModelScope.launch {
            // Implementar en el Dao/Repo
            cargarDatos()
        }
    }

    fun clearMensaje() { _mensaje.value = null }
}
