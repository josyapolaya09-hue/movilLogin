package com.example.movillogin.vistasUI.worker

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat
import androidx.navigation.NavController
import com.example.movillogin.util.ConfiguracionApp
import com.google.android.gms.maps.model.CameraPosition
import com.google.android.gms.maps.model.LatLng
import com.google.maps.android.compose.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MapaScreen(navController: NavController) {
    val context = LocalContext.current
    
    // Coordenadas dinámicas obtenidas de Firebase
    val currentLat by ConfiguracionApp.latitud.collectAsState()
    val currentLon by ConfiguracionApp.longitud.collectAsState()
    val currentRadio by ConfiguracionApp.radio.collectAsState()

    val uniLocation = LatLng(currentLat, currentLon)
    
    val cameraPositionState = rememberCameraPositionState {
        position = CameraPosition.fromLatLngZoom(uniLocation, 17f)
    }

    // Efecto para centrar la cámara cuando cambie la ubicación configurada
    LaunchedEffect(currentLat, currentLon) {
        cameraPositionState.position = CameraPosition.fromLatLngZoom(uniLocation, 17f)
    }

    // Estado del permiso de ubicación
    var hasLocationPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED
        )
    }

    // Pedir permisos de forma segura
    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { permissions ->
        hasLocationPermission = permissions[Manifest.permission.ACCESS_FINE_LOCATION] ?: false
    }

    LaunchedEffect(Unit) {
        if (!hasLocationPermission) {
            permissionLauncher.launch(arrayOf(
                Manifest.permission.ACCESS_FINE_LOCATION,
                Manifest.permission.ACCESS_COARSE_LOCATION
            ))
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Mi Ubicación vs Trabajo", color = MaterialTheme.colorScheme.onBackground) },
                navigationIcon = {
                    IconButton(onClick = { navController.popBackStack() }) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Atrás", tint = MaterialTheme.colorScheme.onBackground)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background)
            )
        }
    ) { padding ->
        Box(modifier = Modifier.fillMaxSize().padding(padding)) {
            GoogleMap(
                modifier = Modifier.fillMaxSize(),
                cameraPositionState = cameraPositionState,
                properties = MapProperties(
                    isMyLocationEnabled = hasLocationPermission // ACTIVA EL PUNTO AZUL
                ),
                uiSettings = MapUiSettings(
                    myLocationButtonEnabled = true, // BOTÓN PARA IR A TU POSICIÓN
                    zoomControlsEnabled = true
                )
            ) {
                // Marcador del lugar de destino (PIN ROJO)
                Marker(
                    state = rememberMarkerState(position = uniLocation),
                    title = "Zona Grocio Prado",
                    snippet = "Punto de Marcado Permitido"
                )

                // Círculo de rango dinámico
                Circle(
                    center = uniLocation,
                    radius = currentRadio,
                    fillColor = Color(0x33E91E63),
                    strokeColor = Color(0xFFE91E63),
                    strokeWidth = 2f
                )
            }
        }
    }
}
