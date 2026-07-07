package com.example.movillogin.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.movillogin.data.local.AppDatabase
import com.example.movillogin.data.local.entity.UsuarioEntity
import com.example.movillogin.data.repository.UsuarioRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

class PerfilAdminViewModel(app: Application) : AndroidViewModel(app) {
    private val db = AppDatabase.getInstance(app)
    private val repo = UsuarioRepository(db.usuarioDao(), db.asistenciaDao())

    private val _admin = MutableStateFlow<UsuarioEntity?>(null)
    val admin: StateFlow<UsuarioEntity?> = _admin

    private val _mensaje = MutableStateFlow<String?>(null)
    val mensaje: StateFlow<String?> = _mensaje

    init {
        cargarAdmin()
    }

    private fun cargarAdmin() {
        viewModelScope.launch {
            val lista = db.usuarioDao().listar()
            val adminUser = lista.find { it.cargo == "Admin" }
            if (adminUser != null) {
                _admin.value = adminUser
            } else {
                // Si no existe (primera vez), se asume que se creó por base de datos o script
                // Pero para efectos de edición, intentamos buscarlo
            }
        }
    }

    fun actualizarPerfil(nombreUsuario: String, contrasena: String, correo: String) {
        viewModelScope.launch {
            val actual = _admin.value
            if (actual != null) {
                val actualizado = actual.copy(
                    usuario = nombreUsuario,
                    contrasena = contrasena,
                    correo = correo,
                    actualizadoEn = com.example.movillogin.data.local.entity.obtenerFechaActual()
                )
                repo.actualizar(actualizado).onSuccess {
                    _admin.value = actualizado
                    _mensaje.value = "Perfil actualizado correctamente"
                }.onFailure {
                    _mensaje.value = "Error al actualizar perfil"
                }
            }
        }
    }

    fun clearMensaje() { _mensaje.value = null }
}
