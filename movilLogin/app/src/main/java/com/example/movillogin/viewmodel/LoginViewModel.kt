package com.example.movillogin.viewmodel

import android.app.Application
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.movillogin.data.local.AppDatabase
import com.example.movillogin.data.local.entity.UsuarioEntity
import com.example.movillogin.data.repository.UsuarioRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

sealed class LoginState {
    object Idle    : LoginState()
    object Loading : LoginState()
    data class Success(val usuario: UsuarioEntity) : LoginState()
    data class Error(val mensaje: String)          : LoginState()
}

class LoginViewModel(app: Application) : AndroidViewModel(app) {

    private val db = AppDatabase.getInstance(app)
    private val repo = UsuarioRepository(db.usuarioDao(), db.asistenciaDao())

    private val _state = MutableStateFlow<LoginState>(LoginState.Idle)
    val state: StateFlow<LoginState> = _state

    fun login(usuario: String, contrasena: String) {
        val userTrimmed = usuario.trim()
        val passTrimmed = contrasena.trim()

        if (userTrimmed.isBlank() || passTrimmed.isBlank()) {
            _state.value = LoginState.Error("Ingresa usuario y contraseña")
            return
        }

        viewModelScope.launch {
            _state.value = LoginState.Loading
            
            Log.d("DEBUG_LOGIN", "Intentando login para: '$userTrimmed'")
            val result = repo.login(userTrimmed, passTrimmed)

            if (result != null) {
                if (result.cargo == "Pendiente") {
                    _state.value = LoginState.Error("Tu perfil aún no ha sido activado por el administrador.")
                } else {
                    Log.i("DEBUG_LOGIN", "Login exitoso!")
                    _state.value = LoginState.Success(result)
                }
            } else {
                Log.e("DEBUG_LOGIN", "Credenciales incorrectas.")
                _state.value = LoginState.Error("Usuario o contraseña incorrectos")
            }
        }
    }

    fun resetState() { _state.value = LoginState.Idle }
}
