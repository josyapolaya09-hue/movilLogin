package com.example.movillogin.data.local.dao

import androidx.room.*
import com.example.movillogin.data.local.entity.UsuarioEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface UsuarioDao {

    @Insert
    suspend fun registrar(usuario: UsuarioEntity)

    @Update
    suspend fun actualizar(usuario: UsuarioEntity)

    @Delete
    suspend fun eliminar(usuario: UsuarioEntity)

    @Query("SELECT * FROM usuarios WHERE usuario = :usuario AND contrasena = :contrasena LIMIT 1")
    suspend fun login(usuario: String, contrasena: String): UsuarioEntity?

    @Query("SELECT * FROM usuarios ORDER BY nombreCompleto ASC")
    suspend fun listar(): List<UsuarioEntity>

    @Query("SELECT * FROM usuarios ORDER BY nombreCompleto ASC")
    fun listarFlow(): Flow<List<UsuarioEntity>>

    @Query("SELECT * FROM usuarios WHERE id = :id")
    fun obtenerPorId(id: Int): Flow<UsuarioEntity?>

    @Query("SELECT COUNT(*) FROM usuarios WHERE usuario = :usuario")
    suspend fun existeUsuario(usuario: String): Int
}
