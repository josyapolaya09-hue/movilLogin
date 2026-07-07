package com.example.movillogin.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Entity(tableName = "usuarios")
data class UsuarioEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Int = 0,
    val nombreCompleto: String,
    val dni: String,
    val cargo: String,
    val telefono: String,
    val correo: String,
    val fechaIngreso: String,
    val turno: String, // Mañana, Tarde, Noche
    val horaEntradaAsignada: String = "08:00", // Nueva: HH:mm
    val horaSalidaAsignada: String = "17:00",  // Nueva: HH:mm
    val diasTrabajados: String = "1,2,3,4,5", // Lunes=1 a Domingo=7. Default: Lun a Vie
    val estado: String = "Activo",
    val usuario: String,
    val contrasena: String,
    val creadoEn: String = obtenerFechaActual(),
    val actualizadoEn: String = obtenerFechaActual()
)

fun obtenerFechaActual(): String {
    val format = SimpleDateFormat("dd/MM/yyyy", Locale.getDefault())
    return format.format(Date())
}

fun obtenerFechaHoraActual(): String {
    val format = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault())
    return format.format(Date())
}
