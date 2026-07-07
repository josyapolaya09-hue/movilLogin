package com.example.movillogin.util

import com.google.firebase.database.FirebaseDatabase
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import com.google.firebase.database.DataSnapshot
import com.google.firebase.database.DatabaseError
import com.google.firebase.database.ValueEventListener

object ConfiguracionApp {
    private val database = FirebaseDatabase.getInstance().reference.child("ajustes")
    
    // Valores por defecto (Grocio Prado)
    private const val DEFAULT_LAT = -13.410468788494834
    private const val DEFAULT_LON = -76.14987543338299
    private const val DEFAULT_RADIO = 100.0

    private val _latitud = MutableStateFlow(DEFAULT_LAT)
    val latitud: StateFlow<Double> = _latitud

    private val _longitud = MutableStateFlow(DEFAULT_LON)
    val longitud: StateFlow<Double> = _longitud

    private val _radio = MutableStateFlow(DEFAULT_RADIO)
    val radio: StateFlow<Double> = _radio

    init {
        // Escuchar cambios en tiempo real desde Firebase
        database.addValueEventListener(object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                _latitud.value = snapshot.child("lat").getValue(Double::class.java) ?: DEFAULT_LAT
                _longitud.value = snapshot.child("lng").getValue(Double::class.java) ?: DEFAULT_LON
                _radio.value = snapshot.child("radio").getValue(Double::class.java) ?: DEFAULT_RADIO
            }

            override fun onCancelled(error: DatabaseError) {}
        })
    }

    fun actualizarUbicacion(lat: Double, lng: Double) {
        val updates = mapOf(
            "lat" to lat,
            "lng" to lng,
            "radio" to _radio.value
        )
        database.updateChildren(updates)
    }
}
