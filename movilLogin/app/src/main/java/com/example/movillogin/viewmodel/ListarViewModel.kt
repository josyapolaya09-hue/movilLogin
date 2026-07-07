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

sealed class ListarState {
    object Loading : ListarState()
    data class Success(val usuarios: List<UsuarioEntity>) : ListarState()
    data class Error(val mensaje: String) : ListarState()
}

class ListarViewModel(app: Application) : AndroidViewModel(app) {

    private val db = AppDatabase.getInstance(app)
    private val repo = UsuarioRepository(db.usuarioDao(), db.asistenciaDao(), db.justificacionDao(), db.feriadoDao())

    private val _state = MutableStateFlow<ListarState>(ListarState.Loading)
    val state: StateFlow<ListarState> = _state

    init {
        observarUsuarios()
    }

    private fun observarUsuarios() {
        viewModelScope.launch {
            _state.value = ListarState.Loading
            repo.listarFlow().collect { lista ->
                _state.value = if (lista.isEmpty()) {
                    ListarState.Error("No hay usuarios registrados aún")
                } else {
                    ListarState.Success(lista)
                }
            }
        }
    }

    fun eliminarUsuario(usuario: UsuarioEntity) {
        viewModelScope.launch {
            repo.eliminar(usuario)
        }
    }

    fun actualizarUsuario(usuario: UsuarioEntity) {
        viewModelScope.launch {
            repo.actualizar(usuario)
        }
    }
}
