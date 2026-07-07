package com.example.movillogin.viewmodel

import android.annotation.SuppressLint
import android.app.Application
import android.location.Location
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.movillogin.data.local.AppDatabase
import com.example.movillogin.data.local.entity.AsistenciaEntity
import com.example.movillogin.data.local.entity.UsuarioEntity
import com.example.movillogin.data.repository.UsuarioRepository
import com.example.movillogin.util.CloudTime
import com.example.movillogin.util.ConfiguracionApp
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import com.google.android.gms.tasks.Tasks
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.text.SimpleDateFormat
import java.util.*

class WorkerViewModel(app: Application) : AndroidViewModel(app) {
    private val db = AppDatabase.getInstance(app)
    private val repo = UsuarioRepository(db.usuarioDao(), db.asistenciaDao(), db.justificacionDao(), db.feriadoDao())
    private val fusedLocationClient = LocationServices.getFusedLocationProviderClient(app)

    private val _usuario = MutableStateFlow<UsuarioEntity?>(null)
    val usuario: StateFlow<UsuarioEntity?> = _usuario

    private val _asistenciasConFaltas = MutableStateFlow<List<AsistenciaEntity>>(emptyList())
    val asistenciasConFaltas: StateFlow<List<AsistenciaEntity>> = _asistenciasConFaltas

    private val _mensaje = MutableStateFlow<String?>(null)
    val mensaje: StateFlow<String?> = _mensaje

    private val _cargando = MutableStateFlow(false)
    val cargando: StateFlow<Boolean> = _cargando

    private val _errorUbicacion = MutableStateFlow(false)
    val errorUbicacion: StateFlow<Boolean> = _errorUbicacion

    private val _fueraDeRango = MutableStateFlow(false)
    val fueraDeRango: StateFlow<Boolean> = _fueraDeRango

    private val _justificaciones = MutableStateFlow<List<com.example.movillogin.data.local.entity.JustificacionEntity>>(emptyList())
    val justificaciones: StateFlow<List<com.example.movillogin.data.local.entity.JustificacionEntity>> = _justificaciones

    private val EMPRESA_LAT = -13.410468788494834
    private val EMPRESA_LON = -76.14987543338299
    private val RADIO_PERMITIDO_METROS = 100f

    private val _horasTrabajadasHoy = MutableStateFlow("0h 0m")
    val horasTrabajadasHoy: StateFlow<String> = _horasTrabajadasHoy

    private val _horasExtraMes = MutableStateFlow("0h 0m")
    val horasExtraMes: StateFlow<String> = _horasExtraMes

    private val _feriados = MutableStateFlow<List<com.example.movillogin.data.local.entity.FeriadoEntity>>(emptyList())

    private val _fechaActualRed = MutableStateFlow(SimpleDateFormat("EEEE, dd MMMM", Locale("es", "ES")).format(Date()))
    val fechaActualRed: StateFlow<String> = _fechaActualRed

    var timeOffset: Long = 0 // Ahora es pública para que la pantalla pueda sincronizar el calendario
    private var ultimaUbicacion: Location? = null
    private var updateJob: Job? = null

    fun cargarUsuario(id: Int) {
        viewModelScope.launch {
            actualizarFechaDesdeRed()
            repo.obtenerPorId(id).collectLatest { user ->
                _usuario.value = user
                observarAsistencias(id)
            }
        }
        viewModelScope.launch {
            repo.listarJustificacionesUsuario(id).collect {
                _justificaciones.value = it
            }
        }
        viewModelScope.launch {
            repo.listarFeriados().collect {
                _feriados.value = it
                observarAsistencias(id) // Re-activar para refrescar faltas si cambian feriados
            }
        }
        iniciarCronometroVivo()
    }

    private fun iniciarCronometroVivo() {
        updateJob?.cancel()
        updateJob = viewModelScope.launch {
            while (true) {
                delay(60000) // Actualizar cada minuto
                val currentList = _asistenciasConFaltas.value
                calcularHorasTrabajadas(currentList)
                generarFaltasAutomaticas(currentList)
            }
        }
    }

    private fun observarAsistencias(id: Int) {
        viewModelScope.launch {
            repo.listarAsistenciasPersonales(id).collectLatest { lista ->
                calcularHorasTrabajadas(lista)
                calcularHorasExtraMes(lista)
                generarFaltasAutomaticas(lista)
            }
        }
    }

    private fun calcularHorasExtraMes(lista: List<AsistenciaEntity>) {
        val user = _usuario.value ?: return
        val sdfHora = SimpleDateFormat("HH:mm:ss", Locale.getDefault())
        val sdfSoloHora = SimpleDateFormat("HH:mm", Locale.getDefault())
        var totalExtraMillis = 0L

        lista.groupBy { it.fecha }.forEach { (_, records) ->
            val entrada = records.find { it.tipo == "Entrada" || (it.tipo == "Manual" && it.estado == "Asistió") }
            val salida = records.find { it.tipo == "Salida" || (it.tipo == "Manual" && !it.horaSalida.isNullOrEmpty()) }
            
            if (entrada != null && salida != null) {
                try {
                    val hEntrada = sdfHora.parse(entrada.hora)
                    val hSalida = if (salida.tipo == "Salida") sdfHora.parse(salida.hora) else sdfHora.parse(salida.horaSalida!!)
                    
                    val officialSalida = sdfSoloHora.parse(user.horaSalidaAsignada)
                    
                    if (hSalida != null && officialSalida != null) {
                        // Normalizamos hSalida a la misma base de tiempo que officialSalida (1970)
                        val cal = Calendar.getInstance().apply { time = hSalida }
                        val hSalidaNorm = sdfSoloHora.parse(String.format("%02d:%02d", cal.get(Calendar.HOUR_OF_DAY), cal.get(Calendar.MINUTE)))
                        
                        if (hSalidaNorm != null && hSalidaNorm.after(officialSalida)) {
                            totalExtraMillis += (hSalidaNorm.time - officialSalida.time)
                        }
                    }
                } catch (e: Exception) {}
            }
        }
        
        val hours = totalExtraMillis / (1000 * 60 * 60)
        val minutes = (totalExtraMillis / (1000 * 60)) % 60
        _horasExtraMes.value = "${hours}h ${minutes}m"
    }

    private fun calcularHorasTrabajadas(lista: List<AsistenciaEntity>) {
        val sdfFecha = SimpleDateFormat("dd/MM/yyyy", Locale.getDefault())
        val sdfHora = SimpleDateFormat("HH:mm:ss", Locale.getDefault())
        
        // Usamos la fecha real (Internet o Sistema)
        val hoyReal = Date(System.currentTimeMillis() + timeOffset)
        val hoyStr = sdfFecha.format(hoyReal)
        
        // Buscar la entrada de HOY (ya sea manual o por botón)
        val entrada = lista.find { it.fecha == hoyStr && (it.tipo == "Entrada" || it.tipo == "Manual") && it.estado != "Falta" }
        
        if (entrada != null) {
            try {
                // Parseamos la hora de entrada (esto nos da una fecha en 1970)
                val dEntrada = sdfHora.parse(entrada.hora) ?: return
                
                // Normalizamos la hora de "ahora" también a 1970 para comparar solo tiempos
                val cal = Calendar.getInstance().apply { time = hoyReal }
                val horaActualRef = sdfHora.parse(String.format(Locale.getDefault(), "%02d:%02d:%02d", 
                    cal.get(Calendar.HOUR_OF_DAY), 
                    cal.get(Calendar.MINUTE), 
                    cal.get(Calendar.SECOND))) ?: return

                // Buscar si ya hay salida
                val salida = lista.find { it.fecha == hoyStr && it.tipo == "Salida" }
                val dSalida = if (salida != null) {
                    sdfHora.parse(salida.hora)
                } else if (entrada.tipo == "Manual" && !entrada.horaSalida.isNullOrEmpty()) {
                    // Si es manual y tiene hora de salida, la usamos
                    sdfHora.parse(entrada.horaSalida!!)
                } else {
                    // Si no ha salido, calculamos el tiempo transcurrido hasta "ahora"
                    horaActualRef
                }

                if (dSalida != null) {
                    var diff = dSalida.time - dEntrada.time
                    // Si la hora de salida es antes que la de entrada (ej. turno noche o error), ponemos 0
                    if (diff < 0) diff = 0 
                    
                    val hours = diff / (1000 * 60 * 60)
                    val minutes = (diff / (1000 * 60)) % 60
                    _horasTrabajadasHoy.value = "${hours}h ${minutes}m"
                }
            } catch (e: Exception) {
                _horasTrabajadasHoy.value = "0h 0m"
            }
        } else {
            _horasTrabajadasHoy.value = "0h 0m"
        }
    }

    private fun generarFaltasAutomaticas(lista: List<AsistenciaEntity>) {
        val user = _usuario.value ?: return
        val asistenciasCompletas = lista.toMutableList()
        val sdf = SimpleDateFormat("dd/MM/yyyy", Locale.getDefault())
        try {
            // Usamos la hora real (Internet) como referencia de "Hoy" para evitar el desfase del emulador (2026)
            val hoyReal = Date(System.currentTimeMillis() + timeOffset)
            val calHoy = Calendar.getInstance().apply { 
                time = hoyReal
                set(Calendar.HOUR_OF_DAY, 0)
                set(Calendar.MINUTE, 0)
                set(Calendar.SECOND, 0)
                set(Calendar.MILLISECOND, 0)
            }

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
                    
                    // Solo marcar falta si el trabajador debía laborar ese día según su perfil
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
                                observacion = "Inasistencia confirmada: No hubo registros de entrada ni salida en esta fecha laboral."
                            )
                        )
                    }
                }
                iterador.add(Calendar.DAY_OF_YEAR, 1)
            }

            // --- NUEVA LÓGICA: Marcar falta por el día de hoy si el turno ya terminó ---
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
                                observacion = "Jornada laboral concluida automáticamente al no encontrarse marcas registradas."
                            )
                        )
                    }
                }
            }
            // -------------------------------------------------------------------------

            _asistenciasConFaltas.value = asistenciasCompletas.sortedByDescending { 
                try { sdf.parse(it.fecha) } catch(e:Exception) { Date(0) }
            }
        } catch (e: Exception) {
            _asistenciasConFaltas.value = lista.sortedByDescending { it.fecha }
        }
    }

    @SuppressLint("MissingPermission")
    private suspend fun verificarUbicacion(): Boolean {
        return try {
            // Obtener coordenadas dinámicas
            val latPermitida = ConfiguracionApp.latitud.value
            val lonPermitida = ConfiguracionApp.longitud.value
            val radioPermitido = ConfiguracionApp.radio.value.toFloat()

            // Intentamos obtener la última ubicación conocida (es casi instantáneo)
            var location = withContext(Dispatchers.IO) {
                try {
                    Tasks.await(fusedLocationClient.lastLocation)
                } catch (e: Exception) { null }
            }

            // Si la ubicación es muy reciente (menos de 60 segundos), la usamos directamente para rapidez
            if (location != null && (System.currentTimeMillis() - location.time) < 60000) {
                ultimaUbicacion = location
            } else {
                // Si no hay o es antigua, pedimos una nueva con alta precisión pero con un tiempo máximo de espera
                location = withContext(Dispatchers.IO) {
                    try {
                        // Usamos un CancellationTokenSource para poder cancelar si tarda demasiado (opcional, aquí usaremos withTimeout)
                        withTimeoutOrNull(5000) { // Máximo 5 segundos esperando el GPS
                            Tasks.await(fusedLocationClient.getCurrentLocation(Priority.PRIORITY_HIGH_ACCURACY, null))
                        }
                    } catch (e: Exception) { null }
                }
            }

            if (location == null) {
                // Si falló getCurrentLocation, intentamos una última vez con lastLocation sin importar la edad
                location = withContext(Dispatchers.IO) {
                    try { Tasks.await(fusedLocationClient.lastLocation) } catch(e:Exception) { null }
                }
            }

            if (location == null) {
                _mensaje.value = "Error: GPS no disponible o muy lento."
                _errorUbicacion.value = true
                return false
            }
            
            ultimaUbicacion = location
            val results = FloatArray(1)
            Location.distanceBetween(location.latitude, location.longitude, latPermitida, lonPermitida, results)
            
            if (results[0] > radioPermitido) {
                _mensaje.value = "FUERA DE RANGO (${results[0].toInt()}m)"
                _errorUbicacion.value = true
                _fueraDeRango.value = true
                return false
            }
            
            _errorUbicacion.value = false
            _fueraDeRango.value = false
            return true
        } catch (e: Exception) {
            _mensaje.value = "Error de GPS: ${e.message}"
            _errorUbicacion.value = true
            false
        }
    }

    fun marcarEntrada(fotoUrl: String? = null) {
        viewModelScope.launch {
            _mensaje.value = null
            _cargando.value = true
            if (verificarUbicacion()) {
                val realTime = Date(System.currentTimeMillis() + timeOffset)
                repo.registrarEntrada(_usuario.value!!, ultimaUbicacion, realTime, fotoUrl)
                    .onSuccess { _mensaje.value = it }
                    .onFailure { _mensaje.value = "ERROR: ${it.message}" }
            }
            _cargando.value = false
        }
    }

    fun marcarSalida(fotoUrl: String? = null) {
        viewModelScope.launch {
            _mensaje.value = null
            _cargando.value = true
            if (verificarUbicacion()) {
                val realTime = Date(System.currentTimeMillis() + timeOffset)
                repo.registrarSalida(_usuario.value!!, ultimaUbicacion, realTime, fotoUrl)
                    .onSuccess { _mensaje.value = it }
                    .onFailure { _mensaje.value = "ERROR: ${it.message}" }
            }
            _cargando.value = false
        }
    }

    fun solicitarJustificacion(tipo: String, fInicio: String, fFin: String, motivo: String, evidencia: String? = null) {
        val user = _usuario.value ?: return
        viewModelScope.launch {
            val solicitud = com.example.movillogin.data.local.entity.JustificacionEntity(
                usuarioId = user.id,
                nombreTrabajador = user.nombreCompleto,
                tipo = tipo,
                fechaInicio = fInicio,
                fechaFin = fFin,
                motivo = motivo,
                evidenciaUrl = evidencia,
                fechaSolicitud = SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.getDefault()).format(Date())
            )
            repo.solicitarPermiso(solicitud).onSuccess {
                _mensaje.value = "Solicitud enviada correctamente"
            }.onFailure {
                _mensaje.value = "Error: ${it.message}"
            }
        }
    }

    fun validarHorarioParaCamara(esEntrada: Boolean): Boolean {
        val valid = verificarHorarioPermitido(esEntrada)
        return valid
    }

    private fun verificarHorarioPermitido(esEntrada: Boolean): Boolean {
        val user = _usuario.value ?: return false
        val sdf = SimpleDateFormat("HH:mm:ss", Locale.getDefault())
        val hoyReal = Date(System.currentTimeMillis() + timeOffset)
        val cal = Calendar.getInstance().apply { time = hoyReal }
        val horaActualStr = String.format(Locale.getDefault(), "%02d:%02d:%02d", cal.get(Calendar.HOUR_OF_DAY), cal.get(Calendar.MINUTE), cal.get(Calendar.SECOND))
        
        try {
            val actual = sdf.parse(horaActualStr) ?: return false
            val inicio = sdf.parse(user.horaEntradaAsignada + ":00") ?: return false
            val fin = sdf.parse(user.horaSalidaAsignada + ":00") ?: return false
            
            if (esEntrada) {
                if (actual.before(inicio)) {
                    _mensaje.value = "ENTRADA BLOQUEADA: Tu turno inicia a las ${user.horaEntradaAsignada}."
                    return false
                }
                if (actual.after(fin)) {
                    _mensaje.value = "ENTRADA BLOQUEADA: Tu turno de hoy ya terminó (${user.horaSalidaAsignada})."
                    return false
                }
            } else {
                // Validación estricta con segundos
                if (actual.before(fin)) {
                    _mensaje.value = "SALIDA BLOQUEADA: Aún no cumples tu jornada. Salida: ${user.horaSalidaAsignada}."
                    return false
                }
            }
            return true
        } catch (e: Exception) { return true }
    }

    fun setMensajeManual(t: String) { _mensaje.value = t }

    private suspend fun actualizarFechaDesdeRed() {
        try {
            val netTime = CloudTime.getNetworkTime()
            // Sincronización crucial: Calculamos la diferencia entre la hora real y la del sistema
            timeOffset = netTime.time - System.currentTimeMillis()
            
            _fechaActualRed.value = SimpleDateFormat("EEEE, dd MMMM", Locale("es", "ES")).format(netTime)
        } catch (e: Exception) {
            _fechaActualRed.value = SimpleDateFormat("EEEE, dd MMMM", Locale("es", "ES")).format(Date())
        }
    }

    fun clearMensaje() { 
        _mensaje.value = null
        _errorUbicacion.value = false
        _fueraDeRango.value = false
    }
}
