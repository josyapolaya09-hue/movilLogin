package com.example.movillogin.data.local.dao

import androidx.room.*
import com.example.movillogin.data.local.entity.JustificacionEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface JustificacionDao {
    @Insert
    suspend fun insertar(justificacion: JustificacionEntity): Long

    @Update
    suspend fun actualizar(justificacion: JustificacionEntity)

    @Delete
    suspend fun eliminar(justificacion: JustificacionEntity)

    @Query("SELECT * FROM justificaciones ORDER BY id DESC")
    fun listarTodo(): Flow<List<JustificacionEntity>>

    @Query("SELECT * FROM justificaciones WHERE usuarioId = :usuarioId ORDER BY id DESC")
    fun listarPorUsuario(usuarioId: Int): Flow<List<JustificacionEntity>>

    @Query("SELECT * FROM justificaciones WHERE estado = 'Pendiente' ORDER BY id DESC")
    fun listarPendientes(): Flow<List<JustificacionEntity>>
}
