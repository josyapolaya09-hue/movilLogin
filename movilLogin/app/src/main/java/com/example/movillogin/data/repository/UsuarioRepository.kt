package com.example.movillogin.data.repository

import com.example.movillogin.data.local.dao.UsuarioDao
import com.example.movillogin.data.local.dao.AsistenciaDao
import com.example.movillogin.data.local.dao.JustificacionDao
import com.example.movillogin.data.local.dao.FeriadoDao
import com.example.movillogin.data.local.entity.UsuarioEntity
import com.example.movillogin.data.local.entity.AsistenciaEntity
import com.example.movillogin.data.local.entity.JustificacionEntity
import com.example.movillogin.data.local.entity.FeriadoEntity
import com.example.movillogin.util.CloudTime
import com.example.movillogin.util.ConfiguracionApp
import com.google.firebase.database.FirebaseDatabase
import android.location.Location
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import java.text.SimpleDateFormat
import java.util.*

class UsuarioRepository(
    private val usuarioDao: UsuarioDao,
    private val asistenciaDao: AsistenciaDao,
    private val justificacionDao: JustificacionDao? = null,
    private val feriadoDao: FeriadoDao? = null
) {
    private val firebase = FirebaseDatabase.getInstance().reference

    private fun isLocationAllowed(currentLocation: Location?): Boolean {
        if (currentLocation == null) return false
        val results = FloatArray(1)
        Location.distanceBetween(
            currentLocation.latitude, 
            currentLocation.longitude, 
            ConfiguracionApp.latitud.value, 
            ConfiguracionApp.longitud.value, 
            results
        )
        return results[0] <= ConfiguracionApp.radio.value
    }

    // --- Gestión de Usuarios ---
    suspend fun registrar(usuario: UsuarioEntity): Result<Unit> {
        return try {
            if (usuarioDao.existeUsuario(usuario.usuario) > 0)
                Result.failure(Exception("El usuario '${usuario.usuario}' ya existe"))
            else {
                usuarioDao.registrar(usuario)
                Result.success(Unit)
            }
        } catch (e: Exception) { Result.failure(e) }
    }

    suspend fun actualizar(usuario: UsuarioEntity): Result<Unit> {
        return try {
            usuarioDao.actualizar(usuario)
            Result.success(Unit)
        } catch (e: Exception) { Result.failure(e) }
    }

    suspend fun eliminar(usuario: UsuarioEntity): Result<Unit> {
        return try {
            usuarioDao.eliminar(usuario)
            Result.success(Unit)
        } catch (e: Exception) { Result.failure(e) }
    }

    suspend fun login(usuario: String, contrasena: String): UsuarioEntity? = usuarioDao.login(usuario, contrasena)

    suspend fun listar(): Result<List<UsuarioEntity>> {
        return try { Result.success(usuarioDao.listar()) } catch (e: Exception) { Result.failure(e) }
    }

    fun listarFlow(): Flow<List<UsuarioEntity>> = usuarioDao.listarFlow()

    fun obtenerPorId(id: Int): Flow<UsuarioEntity?> = usuarioDao.obtenerPorId(id)

    // --- Gestión de Asistencias ---
    suspend fun registrarAsistencia(asistencia: AsistenciaEntity): Result<Unit> {
        return try {
            val conteo = asistenciaDao.contarRegistrosEnFecha(asistencia.usuarioId, asistencia.fecha)
            if (conteo > 0) {
                return Result.failure(Exception("El usuario ya tiene registros en la fecha ${asistencia.fecha}."))
            }

            val id = asistenciaDao.registrar(asistencia)
            firebase.child("asistencias")
                .child(asistencia.usuarioId.toString())
                .child(id.toString())
                .setValue(asistencia.copy(id = id.toInt()))
            Result.success(Unit)
        } catch (e: Exception) { Result.failure(e) }
    }

    suspend fun actualizarAsistencia(asistencia: AsistenciaEntity): Result<Unit> {
        return try {
            asistenciaDao.actualizar(asistencia)
            firebase.child("asistencias")
                .child(asistencia.usuarioId.toString())
                .child(asistencia.id.toString())
                .setValue(asistencia)
            Result.success(Unit)
        } catch (e: Exception) { Result.failure(e) }
    }

    suspend fun eliminarAsistencia(asistencia: AsistenciaEntity): Result<Unit> {
        return try {
            asistenciaDao.eliminar(asistencia)
            firebase.child("asistencias")
                .child(asistencia.usuarioId.toString())
                .child(asistencia.id.toString())
                .removeValue()
            Result.success(Unit)
        } catch (e: Exception) { Result.failure(e) }
    }

    suspend fun registrarEntrada(usuario: UsuarioEntity, location: Location? = null, realTime: Date? = null, fotoUrl: String? = null): Result<String> {
        return try {
            val timeToUse = realTime ?: CloudTime.getNetworkTime()
            val cal = Calendar.getInstance().apply { time = timeToUse }
            val dayOfWeek = cal.get(Calendar.DAY_OF_WEEK)
            val dayMapped = if (dayOfWeek == Calendar.SUNDAY) "7" else (dayOfWeek - 1).toString()

            if (!usuario.diasTrabajados.split(",").contains(dayMapped)) {
                return Result.failure(Exception("Hoy es tu día de descanso."))
            }

            if (!isLocationAllowed(location)) {
                return Result.failure(Exception("Fuera de rango."))
            }

            val sdfFecha = SimpleDateFormat("dd/MM/yyyy", Locale.getDefault())
            val sdfHora = SimpleDateFormat("HH:mm:ss", Locale.getDefault())
            val sdfSoloHora = SimpleDateFormat("HH:mm", Locale.getDefault())

            val fechaHoy = sdfFecha.format(timeToUse)
            
            if (asistenciaDao.tieneDescansoEnFecha(usuario.id, fechaHoy) > 0) {
                return Result.failure(Exception("El administrador ha marcado este día como descanso."))
            }

            val yaMarco = asistenciaDao.obtenerAsistencia(usuario.id, fechaHoy, "Entrada")
            if (yaMarco != null) return Result.failure(Exception("Ya registraste tu entrada."))

            val horaActualStr = sdfSoloHora.format(timeToUse)
            val horaCompleta = sdfHora.format(timeToUse)
            val limiteStr = usuario.horaEntradaAsignada
            val limiteSalidaStr = usuario.horaSalidaAsignada
            
            val actualDate = sdfSoloHora.parse(horaActualStr)
            val limiteDate = sdfSoloHora.parse(limiteStr)
            val limiteSalidaDate = sdfSoloHora.parse(limiteSalidaStr)
            
            if (actualDate != null && limiteSalidaDate != null && actualDate.after(limiteSalidaDate)) {
                return Result.failure(Exception("Turno terminado."))
            }

            if (actualDate != null && limiteDate != null && actualDate.before(limiteDate)) {
                return Result.failure(Exception("No puedes marcar entrada antes de tu hora asignada."))
            }

            val estado = if (actualDate != null && limiteDate != null) {
                val limitePuntual = Calendar.getInstance().apply { time = limiteDate; add(Calendar.MINUTE, 5) }
                if (actualDate.after(limitePuntual.time)) "Tardanza" else "Puntual"
            } else "Puntual"

            val tzId = if (location != null) CloudTime.getTimeZoneFromCoords(location.latitude, location.longitude, timeToUse.time) else "America/Lima"

            val asistencia = AsistenciaEntity(
                usuarioId = usuario.id, nombreTrabajador = usuario.nombreCompleto, cargo = usuario.cargo,
                fecha = fechaHoy, hora = horaCompleta, tipo = "Entrada", estado = estado,
                latitud = location?.latitude, longitud = location?.longitude,
                zonaHoraria = tzId, fotoUrl = fotoUrl
            )
            val id = asistenciaDao.registrar(asistencia)
            firebase.child("asistencias").child(usuario.id.toString()).child(id.toString()).setValue(asistencia.copy(id = id.toInt()))

            Result.success("Entrada registrada: $estado a las $horaCompleta")
        } catch (e: Exception) { Result.failure(e) }
    }

    suspend fun registrarSalida(usuario: UsuarioEntity, location: Location? = null, realTime: Date? = null, fotoUrl: String? = null): Result<String> {
        return try {
            val timeToUse = realTime ?: CloudTime.getNetworkTime()
            val cal = Calendar.getInstance().apply { time = timeToUse }
            val dayOfWeek = cal.get(Calendar.DAY_OF_WEEK)
            val dayMapped = if (dayOfWeek == Calendar.SUNDAY) "7" else (dayOfWeek - 1).toString()

            if (!usuario.diasTrabajados.split(",").contains(dayMapped)) {
                return Result.failure(Exception("Hoy es tu día de descanso."))
            }

            if (!isLocationAllowed(location)) {
                return Result.failure(Exception("Fuera de rango."))
            }

            val sdfFecha = SimpleDateFormat("dd/MM/yyyy", Locale.getDefault())
            val sdfHora = SimpleDateFormat("HH:mm:ss", Locale.getDefault())
            val sdfSoloHora = SimpleDateFormat("HH:mm", Locale.getDefault())
            val fechaHoy = sdfFecha.format(timeToUse)

            if (asistenciaDao.tieneDescansoEnFecha(usuario.id, fechaHoy) > 0) {
                return Result.failure(Exception("Hoy es tu día de descanso."))
            }
            
            val entrada = asistenciaDao.obtenerAsistencia(usuario.id, fechaHoy, "Entrada")
            if (entrada == null) return Result.failure(Exception("Debe registrar su entrada primero"))

            val yaMarcoSalida = asistenciaDao.obtenerAsistencia(usuario.id, fechaHoy, "Salida")
            if (yaMarcoSalida != null) return Result.failure(Exception("Ya registraste tu salida."))

            val horaActualStr = sdfSoloHora.format(timeToUse)
            val horaCompleta = sdfHora.format(timeToUse)
            val limiteSalidaStr = usuario.horaSalidaAsignada
            val actualTimeDate = sdfSoloHora.parse(horaActualStr)
            val limiteSalidaDate = sdfSoloHora.parse(limiteSalidaStr)

            if (actualTimeDate != null && limiteSalidaDate != null) {
                val permitidoDesde = Calendar.getInstance().apply { time = limiteSalidaDate; add(Calendar.MINUTE, -5) }
                if (actualTimeDate.before(permitidoDesde.time)) {
                    return Result.failure(Exception("Aún no has cumplido tu jornada. Tu salida es a las $limiteSalidaStr"))
                }
            }

            val tzId = if (location != null) CloudTime.getTimeZoneFromCoords(location.latitude, location.longitude, timeToUse.time) else "America/Lima"

            val asistencia = AsistenciaEntity(
                usuarioId = usuario.id, nombreTrabajador = usuario.nombreCompleto, cargo = usuario.cargo,
                fecha = fechaHoy, hora = horaCompleta, tipo = "Salida", estado = "Salida",
                latitud = location?.latitude, longitud = location?.longitude,
                zonaHoraria = tzId, fotoUrl = fotoUrl
            )
            val id = asistenciaDao.registrar(asistencia)
            firebase.child("asistencias").child(usuario.id.toString()).child(id.toString()).setValue(asistencia.copy(id = id.toInt()))

            Result.success("Salida registrada a las $horaCompleta")
        } catch (e: Exception) { Result.failure(e) }
    }

    fun listarAsistencias(): Flow<List<AsistenciaEntity>> = asistenciaDao.listarTodo()
    fun listarAsistenciasPersonales(usuarioId: Int): Flow<List<AsistenciaEntity>> = asistenciaDao.listarPorUsuario(usuarioId)
    fun listarAsistenciasPorUsuarioYFecha(usuarioId: Int, fecha: String): Flow<List<AsistenciaEntity>> = asistenciaDao.listarPorUsuarioYFecha(usuarioId, fecha)

    // --- Gestión de Justificaciones ---
    fun listarJustificaciones(): Flow<List<JustificacionEntity>> = justificacionDao?.listarTodo() ?: flowOf(emptyList())
    fun listarJustificacionesUsuario(usuarioId: Int): Flow<List<JustificacionEntity>> = justificacionDao?.listarPorUsuario(usuarioId) ?: flowOf(emptyList())
    fun listarJustificacionesPendientes(): Flow<List<JustificacionEntity>> = justificacionDao?.listarPendientes() ?: flowOf(emptyList())

    suspend fun solicitarPermiso(justificacion: JustificacionEntity): Result<Unit> {
        return try {
            val id = justificacionDao?.insertar(justificacion) ?: 0
            firebase.child("justificaciones").child(justificacion.usuarioId.toString()).child(id.toString()).setValue(justificacion.copy(id = id.toInt()))
            Result.success(Unit)
        } catch (e: Exception) { Result.failure(e) }
    }

    suspend fun responderJustificacion(justificacion: JustificacionEntity, aprobado: Boolean, respuesta: String): Result<Unit> {
        return try {
            val nuevoEstado = if (aprobado) "Aprobado" else "Rechazado"
            val updated = justificacion.copy(estado = nuevoEstado, respuestaAdmin = respuesta)
            justificacionDao?.actualizar(updated)
            firebase.child("justificaciones").child(justificacion.usuarioId.toString()).child(justificacion.id.toString()).setValue(updated)
            
            if (aprobado && justificacion.tipo == "Falta Justificada") {
                // Si es una falta justificada, podríamos marcar la asistencia de ese día como "Permiso"
                // ... implementación adicional si se requiere ...
            }
            Result.success(Unit)
        } catch (e: Exception) { Result.failure(e) }
    }

    // --- Gestión de Feriados ---
    fun listarFeriados(): Flow<List<FeriadoEntity>> = feriadoDao?.listarTodo() ?: flowOf(emptyList())
    suspend fun agregarFeriado(feriado: FeriadoEntity): Result<Unit> {
        return try {
            feriadoDao?.insertar(feriado)
            firebase.child("feriados").child(feriado.fecha.replace("/", "-")).setValue(feriado)
            Result.success(Unit)
        } catch (e: Exception) { Result.failure(e) }
    }
    suspend fun eliminarFeriado(feriado: FeriadoEntity): Result<Unit> {
        return try {
            feriadoDao?.eliminar(feriado)
            firebase.child("feriados").child(feriado.fecha.replace("/", "-")).removeValue()
            Result.success(Unit)
        } catch (e: Exception) { Result.failure(e) }
    }

    suspend fun obtenerEstadisticasHoy(fecha: String): Map<String, Int> {
        val totalTrabajadores = usuarioDao.listar().filter { it.cargo != "Admin" }.size
        val asistencias = asistenciaDao.contarAsistenciasHoy(fecha)
        val tardanzas = asistenciaDao.contarTardanzasHoy(fecha)
        val ausencias = totalTrabajadores - asistencias
        return mapOf("trabajadores" to totalTrabajadores, "asistencias" to asistencias, "tardanzas" to tardanzas, "ausencias" to ausencias.coerceAtLeast(0))
    }

    suspend fun obtenerEstadisticasMes(mesAnio: String): Map<String, Int> {
        val totalTrabajadores = usuarioDao.listar().filter { it.cargo != "Admin" }.size
        val asistencias = asistenciaDao.contarAsistenciasMes(mesAnio)
        val tardanzas = asistenciaDao.contarTardanzasMes(mesAnio)
        val trabajadoresActivos = asistenciaDao.contarTrabajadoresActivosMes(mesAnio)
        val ausencias = (totalTrabajadores - trabajadoresActivos).coerceAtLeast(0)
        
        return mapOf(
            "trabajadores" to totalTrabajadores,
            "asistencias" to asistencias,
            "tardanzas" to tardanzas,
            "ausencias" to ausencias
        )
    }

    suspend fun obtenerAsistenciasPorMes(mesAnio: String) = asistenciaDao.obtenerAsistenciasMes(mesAnio)
}
