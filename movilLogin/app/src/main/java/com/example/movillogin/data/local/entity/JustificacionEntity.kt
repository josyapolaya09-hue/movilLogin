package com.example.movillogin.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "justificaciones")
data class JustificacionEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Int = 0,
    val usuarioId: Int,
    val nombreTrabajador: String,
    val tipo: String, // "Permiso", "Medico", "Vacaciones", "Falta Justificada"
    val fechaInicio: String,
    val fechaFin: String,
    val motivo: String,
    val estado: String = "Pendiente", // "Pendiente", "Aprobado", "Rechazado"
    val evidenciaUrl: String? = null,
    val fechaSolicitud: String,
    val respuestaAdmin: String? = null
)
