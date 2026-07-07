package com.example.movillogin.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.movillogin.data.local.AppDatabase
import com.example.movillogin.data.local.entity.UsuarioEntity
import com.example.movillogin.data.repository.UsuarioRepository
import com.google.firebase.database.FirebaseDatabase
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
sealed class RegistroState {
    object Idle    : RegistroState()
    object Loading : RegistroState()
    object Success : RegistroState()
    data class Error(val mensaje: String) : RegistroState()
}

class RegistroViewModel(app: Application) : AndroidViewModel(app) {

    private val db = AppDatabase.getInstance(app)
    private val repo = UsuarioRepository(db.usuarioDao(), db.asistenciaDao(), db.justificacionDao(), db.feriadoDao())

    private val firebase = FirebaseDatabase.getInstance().reference.child("usuarios")
    private val _state = MutableStateFlow<RegistroState>(RegistroState.Idle)
    val state: StateFlow<RegistroState> = _state

    fun registrar(
        nombreCompleto: String, dni: String, cargo: String,
        telefono: String, correo: String, fechaIngreso: String,
        turno: String, horaEntrada: String, horaSalida: String,
        usuario: String, contrasena: String
    ) {
        if (nombreCompleto.isBlank() || dni.isBlank() || usuario.isBlank()) {
            _state.value = RegistroState.Error("Completa los campos obligatorios")
            return
        }

        if (telefono.length != 9 || !telefono.all { it.isDigit() }) {
            _state.value = RegistroState.Error("El teléfono debe tener 9 dígitos")
            return
        }

        if (!android.util.Patterns.EMAIL_ADDRESS.matcher(correo).matches()) {
            _state.value = RegistroState.Error("Formato de correo electrónico inválido")
            return
        }

        viewModelScope.launch {
            _state.value = RegistroState.Loading

            val usuarioEntity = UsuarioEntity(
                nombreCompleto = nombreCompleto,
                dni = dni,
                cargo = cargo,
                telefono = telefono,
                correo = correo,
                fechaIngreso = fechaIngreso,
                turno = turno,
                horaEntradaAsignada = horaEntrada,
                horaSalidaAsignada = horaSalida,
                usuario = usuario,
                contrasena = contrasena
            )

            val result = repo.registrar(usuarioEntity)

            if (result.isSuccess) {

                firebase.child(dni).setValue(usuarioEntity)

                _state.value = RegistroState.Success

            } else {

                _state.value = RegistroState.Error(
                    result.exceptionOrNull()?.message ?: "Error"
                )
            }
        }
    }

    fun resetState() { _state.value = RegistroState.Idle }
}
