package com.example.movillogin.data.local.dao

import androidx.room.*
import com.example.movillogin.data.local.entity.AsistenciaEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface AsistenciaDao {
    @Insert
    suspend fun registrar(asistencia: AsistenciaEntity): Long

    @Update
    suspend fun actualizar(asistencia: AsistenciaEntity)

    @Delete
    suspend fun eliminar(asistencia: AsistenciaEntity)

    @Query("SELECT * FROM asistencias ORDER BY fecha DESC, hora DESC")
    fun listarTodo(): Flow<List<AsistenciaEntity>>

    @Query("SELECT * FROM asistencias WHERE fecha = :fecha")
    fun listarPorFecha(fecha: String): Flow<List<AsistenciaEntity>>

    @Query("SELECT * FROM asistencias WHERE usuarioId = :usuarioId ORDER BY fecha DESC, hora DESC")
    fun listarPorUsuario(usuarioId: Int): Flow<List<AsistenciaEntity>>

    @Query("SELECT * FROM asistencias WHERE usuarioId = :usuarioId AND fecha = :fecha ORDER BY hora ASC")
    fun listarPorUsuarioYFecha(usuarioId: Int, fecha: String): Flow<List<AsistenciaEntity>>

    @Query("SELECT * FROM asistencias WHERE usuarioId = :usuarioId AND fecha = :fecha AND tipo = :tipo LIMIT 1")
    suspend fun obtenerAsistencia(usuarioId: Int, fecha: String, tipo: String): AsistenciaEntity?

    @Query("SELECT COUNT(*) FROM asistencias WHERE usuarioId = :usuarioId AND fecha = :fecha")
    suspend fun contarRegistrosEnFecha(usuarioId: Int, fecha: String): Int

    @Query("SELECT COUNT(*) FROM asistencias WHERE usuarioId = :usuarioId AND fecha = :fecha AND estado = 'Descanso'")
    suspend fun tieneDescansoEnFecha(usuarioId: Int, fecha: String): Int

    @Query("SELECT COUNT(*) FROM asistencias WHERE fecha = :fecha AND tipo = 'Entrada'")
    suspend fun contarAsistenciasHoy(fecha: String): Int

    @Query("SELECT COUNT(*) FROM asistencias WHERE fecha = :fecha AND estado = 'Tardanza'")
    suspend fun contarTardanzasHoy(fecha: String): Int

    @Query("SELECT * FROM asistencias WHERE nombreTrabajador LIKE '%' || :query || '%' OR fecha = :query ORDER BY fecha DESC, hora DESC")
    fun buscarAsistencias(query: String): Flow<List<AsistenciaEntity>>

    @Query("SELECT * FROM asistencias WHERE fecha LIKE '%/' || :mesAnio")
    suspend fun obtenerAsistenciasMes(mesAnio: String): List<AsistenciaEntity>

    @Query("SELECT COUNT(DISTINCT usuarioId) FROM asistencias WHERE fecha LIKE '%/' || :mesAnio")
    suspend fun contarTrabajadoresActivosMes(mesAnio: String): Int

    @Query("SELECT COUNT(*) FROM asistencias WHERE fecha LIKE '%/' || :mesAnio AND tipo = 'Entrada'")
    suspend fun contarAsistenciasMes(mesAnio: String): Int

    @Query("SELECT COUNT(*) FROM asistencias WHERE fecha LIKE '%/' || :mesAnio AND estado = 'Tardanza'")
    suspend fun contarTardanzasMes(mesAnio: String): Int
}
