package com.example.movillogin.viewmodel

import android.annotation.SuppressLint
import android.app.Application
import android.location.Location
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.movillogin.util.ConfiguracionApp
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import com.google.android.gms.tasks.Tasks
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class ConfiguracionViewModel(app: Application) : AndroidViewModel(app) {
    private val fusedLocationClient = LocationServices.getFusedLocationProviderClient(app)

    private val _cargando = MutableStateFlow(false)
    val cargando: StateFlow<Boolean> = _cargando

    private val _mensaje = MutableStateFlow<String?>(null)
    val mensaje: StateFlow<String?> = _mensaje

    val latitudPermitida = ConfiguracionApp.latitud
    val longitudPermitida = ConfiguracionApp.longitud

    @SuppressLint("MissingPermission")
    fun establecerUbicacionActualComoLocal() {
        viewModelScope.launch {
            _cargando.value = true
            _mensaje.value = "Obteniendo ubicación precisa..."
            
            try {
                val location = withContext(Dispatchers.IO) {
                    Tasks.await(fusedLocationClient.getCurrentLocation(Priority.PRIORITY_HIGH_ACCURACY, null))
                }

                if (location != null) {
                    ConfiguracionApp.actualizarUbicacion(location.latitude, location.longitude)
                    _mensaje.value = "¡Ubicación actualizada con éxito!"
                } else {
                    _mensaje.value = "Error: No se pudo obtener la ubicación GPS."
                }
            } catch (e: Exception) {
                _mensaje.value = "Error: ${e.message}"
            } finally {
                _cargando.value = false
            }
        }
    }

    fun clearMensaje() {
        _mensaje.value = null
    }
}
