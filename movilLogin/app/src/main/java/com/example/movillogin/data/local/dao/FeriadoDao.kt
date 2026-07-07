package com.example.movillogin.data.local.dao

import androidx.room.*
import com.example.movillogin.data.local.entity.FeriadoEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface FeriadoDao {
    @Insert
    suspend fun insertar(feriado: FeriadoEntity)

    @Delete
    suspend fun eliminar(feriado: FeriadoEntity)

    @Query("SELECT * FROM feriados ORDER BY fecha ASC")
    fun listarTodo(): Flow<List<FeriadoEntity>>

    @Query("SELECT * FROM feriados WHERE fecha = :fecha LIMIT 1")
    suspend fun obtenerPorFecha(fecha: String): FeriadoEntity?
}
