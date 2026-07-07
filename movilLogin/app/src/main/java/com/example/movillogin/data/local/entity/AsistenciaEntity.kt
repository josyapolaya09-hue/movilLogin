package com.example.movillogin.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "asistencias")
data class AsistenciaEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Int = 0,
    val usuarioId: Int,
    val nombreTrabajador: String,
    val cargo: String,
    val fecha: String, // dd/MM/yyyy
    val hora: String,  // HH:mm:ss (Hora Entrada o única hora)
    val horaSalida: String? = null, // HH:mm:ss (Opcional, usado en registros manuales)
    val tipo: String,  // "Entrada", "Salida", "Manual", "Falta", "Permiso"
    val estado: String, // "Asistió", "Tardanza", "Falta", "Permiso", "Descanso"
    val observacion: String = "",
    val latitud: Double? = null,
    val longitud: Double? = null,
    val zonaHoraria: String? = null,
    val fotoUrl: String? = null,
    val justificacionEstado: String? = null // "Pendiente", "Aprobado", "Rechazado"
)
