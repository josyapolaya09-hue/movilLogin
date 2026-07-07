package com.example.movillogin.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.movillogin.data.local.AppDatabase
import com.example.movillogin.data.local.entity.AsistenciaEntity
import com.example.movillogin.data.local.entity.UsuarioEntity
import com.example.movillogin.data.repository.UsuarioRepository
import com.example.movillogin.util.CloudTime
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.*

class AsistenciasAdminViewModel(app: Application) : AndroidViewModel(app) {
    private val db = AppDatabase.getInstance(app)
    private val repo = UsuarioRepository(db.usuarioDao(), db.asistenciaDao(), db.justificacionDao(), db.feriadoDao())

    private val _usuarios = MutableStateFlow<List<UsuarioEntity>>(emptyList())
    val usuarios: StateFlow<List<UsuarioEntity>> = _usuarios

    private val _asistenciasUsuario = MutableStateFlow<List<AsistenciaEntity>>(emptyList())
    val asistenciasUsuario: StateFlow<List<AsistenciaEntity>> = _asistenciasUsuario

    private val _cargando = MutableStateFlow(false)
    val cargando: StateFlow<Boolean> = _cargando

    private val _mensaje = MutableStateFlow<String?>(null)
    val mensaje: StateFlow<String?> = _mensaje

    private val _justificaciones = MutableStateFlow<List<com.example.movillogin.data.local.entity.JustificacionEntity>>(emptyList())
    val justificaciones: StateFlow<List<com.example.movillogin.data.local.entity.JustificacionEntity>> = _justificaciones

    private val _feriados = MutableStateFlow<List<com.example.movillogin.data.local.entity.FeriadoEntity>>(emptyList())
    val feriados: StateFlow<List<com.example.movillogin.data.local.entity.FeriadoEntity>> = _feriados

    private var timeOffset: Long = 0
    private var asistenciasJob: Job? = null

    init {
        sincronizarReloj()
        observarUsuarios()
    }

    private fun sincronizarReloj() {
        viewModelScope.launch {
            try {
                val netTime = CloudTime.getNetworkTime()
                timeOffset = netTime.time - System.currentTimeMillis()
            } catch (e: Exception) { timeOffset = 0 }
        }
    }

    private fun observarUsuarios() {
        viewModelScope.launch {
            repo.listarFlow().collect { lista ->
                _usuarios.value = lista.filter { it.cargo != "Admin" }
            }
        }
        viewModelScope.launch {
            repo.listarJustificaciones().collect {
                _justificaciones.value = it
            }
        }
        viewModelScope.launch {
            repo.listarFeriados().collect {
                _feriados.value = it
            }
        }
    }

    fun cargarUsuarios() {
        // No es necesario cargar manualmente si observamos el Flow
    }

    fun cargarAsistenciasDeUsuario(usuarioId: Int) {
        asistenciasJob?.cancel()
        asistenciasJob = viewModelScope.launch {
            _cargando.value = true
            try {
                val user = repo.obtenerPorId(usuarioId).first()
                val hoyReal = Date(System.currentTimeMillis() + timeOffset)
                
                repo.listarAsistenciasPersonales(usuarioId).collectLatest { lista ->
                    if (user != null) {
                        generarFaltasParaAdmin(lista, user, hoyReal)
                    } else {
                        _asistenciasUsuario.value = lista
                    }
                    _cargando.value = false
                }
            } catch (e: Exception) {
                _cargando.value = false
            }
        }
    }

    private suspend fun generarFaltasParaAdmin(lista: List<AsistenciaEntity>, user: UsuarioEntity, hoyReal: Date) {
        val asistenciasCompletas = lista.toMutableList()
        val sdf = SimpleDateFormat("dd/MM/yyyy", Locale.getDefault())
        try {
            val calHoy = Calendar.getInstance().apply { 
                time = hoyReal
                set(Calendar.HOUR_OF_DAY, 0)
                set(Calendar.MINUTE, 0)
                set(Calendar.SECOND, 0)
                set(Calendar.MILLISECOND, 0)
            }

            // También consideraremos la fecha del sistema por si el emulador está adelantado
            val hoySistema = Calendar.getInstance().apply { 
                set(Calendar.HOUR_OF_DAY, 0); set(Calendar.MINUTE, 0); set(Calendar.SECOND, 0); set(Calendar.MILLISECOND, 0) 
            }
            
            val limiteSuperior = if (hoySistema.after(calHoy)) hoySistema else calHoy

            val fechaInicioStr = user.fechaIngreso.ifEmpty { "01/01/2024" }
            val fechaInicio = try { sdf.parse(fechaInicioStr) ?: Date() } catch(e: Exception) { Date() }
            val iterador = Calendar.getInstance().apply { 
                time = fechaInicio
                set(Calendar.HOUR_OF_DAY, 0)
                set(Calendar.MINUTE, 0)
                set(Calendar.SECOND, 0)
                set(Calendar.MILLISECOND, 0)
            }

            while (iterador.before(calHoy)) {
                val fechaStr = sdf.format(iterador.time)
                val esFeriado = _feriados.value.any { it.fecha == fechaStr }

                if (lista.none { it.fecha == fechaStr } && !esFeriado) {
                    val dayOfWeek = iterador.get(Calendar.DAY_OF_WEEK)
                    val dayMapped = if (dayOfWeek == Calendar.SUNDAY) "7" else (dayOfWeek - 1).toString()
                    
                    if (user.diasTrabajados.split(",").contains(dayMapped)) {
                        asistenciasCompletas.add(
                            AsistenciaEntity(
                                usuarioId = user.id,
                                nombreTrabajador = user.nombreCompleto,
                                cargo = user.cargo,
                                fecha = fechaStr,
                                hora = "--:--",
                                tipo = "Falta",
                                estado = "Falta",
                                observacion = "Inasistencia confirmada."
                            )
                        )
                    }
                }
                iterador.add(Calendar.DAY_OF_YEAR, 1)
            }

            // --- handling TODAY for Admin ---
            val hoyStr = sdf.format(hoyReal)
            if (lista.none { it.fecha == hoyStr }) {
                val dayOfWeekHoy = calHoy.get(Calendar.DAY_OF_WEEK)
                val dayMappedHoy = if (dayOfWeekHoy == Calendar.SUNDAY) "7" else (dayOfWeekHoy - 1).toString()
                if (user.diasTrabajados.split(",").contains(dayMappedHoy)) {
                    val sdfSoloHora = SimpleDateFormat("HH:mm", Locale.getDefault())
                    val horaActualStr = sdfSoloHora.format(hoyReal)
                    val actualTimeDate = sdfSoloHora.parse(horaActualStr)
                    val limiteSalidaDate = sdfSoloHora.parse(user.horaSalidaAsignada)

                    if (actualTimeDate != null && limiteSalidaDate != null && actualTimeDate.after(limiteSalidaDate)) {
                        asistenciasCompletas.add(
                            AsistenciaEntity(
                                usuarioId = user.id,
                                nombreTrabajador = user.nombreCompleto,
                                cargo = user.cargo,
                                fecha = hoyStr,
                                hora = "--:--",
                                tipo = "Falta",
                                estado = "Falta",
                                observacion = "Falta generada: Jornada laboral finalizada."
                            )
                        )
                    }
                }
            }

            // Ordenar por fecha y hora, manejando marcas en el futuro (2026)
            _asistenciasUsuario.value = asistenciasCompletas.sortedByDescending { 
                try { 
                    val datePart = sdf.parse(it.fecha) ?: Date(0)
                    val timePart = it.hora.takeIf { h -> h != "--:--" } ?: "00:00:00"
                    datePart.time + (SimpleDateFormat("HH:mm:ss", Locale.getDefault()).parse(timePart)?.time ?: 0)
                } catch(e:Exception) { 0L }
            }
        } catch (e: Exception) {
            _asistenciasUsuario.value = lista.sortedByDescending { it.fecha }
        }
    }

    fun actualizarAsistencia(asistencia: AsistenciaEntity) {
        viewModelScope.launch {
            repo.actualizarAsistencia(asistencia).onSuccess {
                _mensaje.value = "Asistencia actualizada correctamente"
            }.onFailure {
                _mensaje.value = "Error al actualizar: ${it.message}"
            }
        }
    }

    fun registrarAsistenciaManual(asistencia: AsistenciaEntity) {
        viewModelScope.launch {
            repo.registrarAsistencia(asistencia).onSuccess {
                _mensaje.value = "Registro manual guardado"
            }.onFailure {
                _mensaje.value = "Error al guardar: ${it.message}"
            }
        }
    }

    fun eliminarAsistencia(asistencia: AsistenciaEntity) {
        viewModelScope.launch {
            repo.eliminarAsistencia(asistencia).onSuccess {
                _mensaje.value = "Registro eliminado correctamente"
            }.onFailure {
                _mensaje.value = "Error al eliminar: ${it.message}"
            }
        }
    }

    fun marcarEntrada(usuario: UsuarioEntity) {
        viewModelScope.launch {
            repo.registrarEntrada(usuario).onSuccess {
                _mensaje.value = it
            }.onFailure {
                _mensaje.value = it.message
            }
        }
    }

    fun marcarSalida(usuario: UsuarioEntity) {
        viewModelScope.launch {
            repo.registrarSalida(usuario).onSuccess {
                _mensaje.value = it
            }.onFailure {
                _mensaje.value = it.message
            }
        }
    }

    fun responderJustificacion(just: com.example.movillogin.data.local.entity.JustificacionEntity, aprobado: Boolean, rpta: String) {
        viewModelScope.launch {
            repo.responderJustificacion(just, aprobado, rpta).onSuccess {
                _mensaje.value = if(aprobado) "Aprobado" else "Rechazado"
            }
        }
    }

    fun agregarFeriado(f: String, desc: String) {
        viewModelScope.launch {
            repo.agregarFeriado(com.example.movillogin.data.local.entity.FeriadoEntity(fecha = f, descripcion = desc))
        }
    }

    fun eliminarFeriado(fer: com.example.movillogin.data.local.entity.FeriadoEntity) {
        viewModelScope.launch {
            repo.eliminarFeriado(fer)
        }
    }

    fun clearMensaje() { _mensaje.value = null }
}
