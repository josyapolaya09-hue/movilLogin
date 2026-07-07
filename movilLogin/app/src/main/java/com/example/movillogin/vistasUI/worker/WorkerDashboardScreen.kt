package com.example.movillogin.vistasUI.worker

import android.Manifest
import android.app.Activity
import android.content.IntentSender
import android.content.pm.PackageManager
import android.location.Geocoder
import android.net.Uri
import android.os.Environment
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.*
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavController
import coil3.compose.AsyncImage
import com.example.movillogin.data.local.entity.AsistenciaEntity
import com.example.movillogin.data.local.entity.JustificacionEntity
import com.example.movillogin.navegacion.Routes
import com.example.movillogin.ui.theme.*
import com.example.movillogin.viewmodel.WorkerViewModel
import com.example.movillogin.componentes.EmptyStateRecords
import com.google.android.gms.common.api.ResolvableApiException
import com.google.android.gms.location.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import java.io.File
import java.text.SimpleDateFormat
import java.util.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WorkerDashboardScreen(
    navController: NavController,
    usuarioId: Int,
    viewModel: WorkerViewModel = viewModel()
) {
    val usuario by viewModel.usuario.collectAsState()
    val asistencias by viewModel.asistenciasConFaltas.collectAsState()
    val horasHoy by viewModel.horasTrabajadasHoy.collectAsState()
    val horasExtraMes by viewModel.horasExtraMes.collectAsState()
    val fechaHeader by viewModel.fechaActualRed.collectAsState()
    val mensaje by viewModel.mensaje.collectAsState()
    val cargando by viewModel.cargando.collectAsState()
    val errorUbicacion by viewModel.errorUbicacion.collectAsState()
    
    val context = LocalContext.current
    var showDatePicker by remember { mutableStateOf(false) }
    var showPermisoDialog by remember { mutableStateOf(false) }
    var showJustificarDialog by remember { mutableStateOf<AsistenciaEntity?>(null) }
    
    var currentMonthYear by remember { 
        val cal = Calendar.getInstance()
        cal.time = Date(System.currentTimeMillis() + viewModel.timeOffset)
        mutableStateOf(SimpleDateFormat("MM/yyyy", Locale.getDefault()).format(cal.time))
    }

    // --- Ubicación Dinámica ---
    var nombreUbicacion by remember { mutableStateOf("Obteniendo ubicación...") }
    val geocoder = remember { Geocoder(context, Locale.getDefault()) }

    LaunchedEffect(usuario) {
        try {
            val lat = com.example.movillogin.util.ConfiguracionApp.latitud.value
            val lon = com.example.movillogin.util.ConfiguracionApp.longitud.value
            withContext(Dispatchers.IO) {
                @Suppress("DEPRECATION")
                val addresses = geocoder.getFromLocation(lat, lon, 1)
                if (!addresses.isNullOrEmpty()) {
                    val addr = addresses[0]
                    nombreUbicacion = addr.locality ?: addr.subLocality ?: addr.adminArea ?: "Zona de Trabajo"
                }
            }
        } catch (e: Exception) {
            nombreUbicacion = "Zona de Trabajo"
        }
    }

    // --- Lógica de Cámara para Asistencia ---
    var imageUri by remember { mutableStateOf<Uri?>(null) }
    var pendingAction by remember { mutableStateOf<String?>(null) } // "Entrada" o "Salida"

    val cameraLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicture()
    ) { success ->
        if (success && imageUri != null) {
            if (pendingAction == "Entrada") viewModel.marcarEntrada(imageUri.toString())
            else if (pendingAction == "Salida") viewModel.marcarSalida(imageUri.toString())
            pendingAction = null
        }
    }

    fun startAttendanceWithPhoto(action: String) {
        if (!viewModel.validarHorarioParaCamara(action == "Entrada")) return
        pendingAction = action
        val file = File(context.getExternalFilesDir(Environment.DIRECTORY_PICTURES), "selfie_${System.currentTimeMillis()}.jpg")
        imageUri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        cameraLauncher.launch(imageUri!!)
    }

    val settingLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartIntentSenderForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            viewModel.clearMensaje()
        }
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { permissions ->
        val fineGranted = permissions[Manifest.permission.ACCESS_FINE_LOCATION] ?: false
        if (!fineGranted) {
            viewModel.setMensajeManual("Se requiere Ubicación PRECISA.")
        }
    }

    fun triggerLocationDialogs(onSuccess: () -> Unit) {
        val locationRequest = LocationRequest.Builder(Priority.PRIORITY_HIGH_ACCURACY, 1000).build()
        val builder = LocationSettingsRequest.Builder().addLocationRequest(locationRequest)
        val client: SettingsClient = LocationServices.getSettingsClient(context)
        val task = client.checkLocationSettings(builder.build())

        task.addOnSuccessListener { onSuccess() }
        task.addOnFailureListener { exception ->
            if (exception is ResolvableApiException) {
                try {
                    val intentSenderRequest = IntentSenderRequest.Builder(exception.resolution.intentSender).build()
                    settingLauncher.launch(intentSenderRequest)
                } catch (sendEx: IntentSender.SendIntentException) { }
            }
        }
    }

    LaunchedEffect(usuarioId) {
        viewModel.cargarUsuario(usuarioId)
        val permissions = arrayOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION, Manifest.permission.CAMERA)
        if (permissions.any { ContextCompat.checkSelfPermission(context, it) != PackageManager.PERMISSION_GRANTED }) {
            permissionLauncher.launch(permissions)
        }
    }

    if (showDatePicker) {
        CustomWorkerCalendarDialog(
            asistencias = asistencias,
            initialMonthYear = currentMonthYear,
            onDismissRequest = { showDatePicker = false },
            onDateSelected = { fecha ->
                showDatePicker = false
                navController.navigate("${Routes.DetalleAsistencia.route}/$usuarioId/${fecha.replace("/", "-")}")
            },
            onMonthYearChange = { currentMonthYear = it }
        )
    }

    if (showPermisoDialog) {
        SolicitudPermisoDialog(
            onDismiss = { showPermisoDialog = false },
            onConfirm = { tipo, inicio, fin, motivo ->
                viewModel.solicitarJustificacion(tipo, inicio, fin, motivo)
                showPermisoDialog = false
            }
        )
    }

    if (showJustificarDialog != null) {
        JustificarFaltaDialog(
            asistencia = showJustificarDialog!!,
            onDismiss = { showJustificarDialog = null },
            onConfirm = { motivo, evidencia ->
                viewModel.solicitarJustificacion("Falta Justificada", showJustificarDialog!!.fecha, showJustificarDialog!!.fecha, motivo, evidencia)
                showJustificarDialog = null
            }
        )
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text("¡Hola, ${usuario?.nombreCompleto?.split(" ")?.get(0) ?: "Trabajador"}!", fontSize = 20.sp, fontWeight = FontWeight.ExtraBold)
                        Text(usuario?.cargo ?: "Cargando...", fontSize = 12.sp, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
                    }
                },
                actions = {
                    IconButton(onClick = { navController.navigate(Routes.Mapa.route) }) {
                        Icon(Icons.Default.LocationOn, contentDescription = "Ver Mapa", tint = MaterialTheme.colorScheme.error)
                    }
                    IconButton(onClick = {
                        navController.navigate(Routes.Login.route) { popUpTo(0) { inclusive = true } }
                    }) {
                        Icon(Icons.AutoMirrored.Filled.ExitToApp, contentDescription = "Cerrar Sesión", tint = MaterialTheme.colorScheme.onBackground)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background, titleContentColor = MaterialTheme.colorScheme.onBackground)
            )
        },
        containerColor = MaterialTheme.colorScheme.background
    ) { padding ->
        Column(modifier = Modifier.fillMaxSize().padding(padding).padding(horizontal = 20.dp)) {
            
            if (errorUbicacion) {
                Surface(
                    modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp).shadow(4.dp, RoundedCornerShape(16.dp)),
                    color = ErrorModern.copy(alpha = 0.1f),
                    shape = RoundedCornerShape(16.dp),
                    border = androidx.compose.foundation.BorderStroke(1.dp, ErrorModern.copy(alpha = 0.3f))
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.LocationOff, null, tint = ErrorModern)
                            Spacer(Modifier.width(12.dp))
                            Text(mensaje ?: "Error de ubicación", color = ErrorModern, fontWeight = FontWeight.Bold, fontSize = 14.sp, modifier = Modifier.weight(1f))
                            Text("REINTENTAR", color = ErrorModern, fontWeight = FontWeight.ExtraBold, fontSize = 12.sp, modifier = Modifier.clickable { 
                                triggerLocationDialogs { viewModel.clearMensaje() }
                            })
                        }
                    }
                }
            }

            Surface(
                modifier = Modifier.fillMaxWidth().padding(vertical = 12.dp).shadow(8.dp, RoundedCornerShape(24.dp)).clickable { navController.navigate(Routes.Mapa.route) },
                color = MaterialTheme.colorScheme.surface,
                shape = RoundedCornerShape(24.dp),
                border = androidx.compose.foundation.BorderStroke(1.dp, PrimaryModern.copy(alpha = 0.1f))
            ) {
                    Row(modifier = Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                        Box(modifier = Modifier.size(48.dp).background(MaterialTheme.colorScheme.error.copy(alpha = 0.1f), CircleShape), contentAlignment = Alignment.Center) {
                            Icon(Icons.Default.LocationOn, contentDescription = null, tint = MaterialTheme.colorScheme.error)
                        }
                        Spacer(modifier = Modifier.width(16.dp))
                        Column {
                            Text(nombreUbicacion, color = MaterialTheme.colorScheme.onSurface, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                            Text("Pulsa para ver el rango permitido", color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 12.sp)
                        }
                    }
                }

                Surface(
                    modifier = Modifier.fillMaxWidth().padding(bottom = 20.dp).shadow(12.dp, RoundedCornerShape(24.dp)),
                    color = MaterialTheme.colorScheme.surface,
                    shape = RoundedCornerShape(24.dp)
                ) {
                    Column(modifier = Modifier.padding(20.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("CONTROL DE ASISTENCIA", color = MaterialTheme.colorScheme.onSurfaceVariant, fontWeight = FontWeight.Bold, fontSize = 12.sp, letterSpacing = 1.sp)
                        Text(fechaHeader, color = MaterialTheme.colorScheme.onSurface, fontSize = 22.sp, fontWeight = FontWeight.ExtraBold)
                        
                        Text(
                            text = "Horario: ${usuario?.horaEntradaAsignada ?: "--:--"} - ${usuario?.horaSalidaAsignada ?: "--:--"}",
                            color = MaterialTheme.colorScheme.primary,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(top = 4.dp)
                        )

                        Spacer(modifier = Modifier.height(12.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Surface(
                                color = PrimaryModern.copy(alpha = 0.1f),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Text(
                                    "Hoy: $horasHoy", 
                                    color = PrimaryModern, 
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            Surface(
                                color = SuccessModern.copy(alpha = 0.1f),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Text(
                                    "Extra: $horasExtraMes", 
                                    color = SuccessModern, 
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(24.dp))
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            Box(
                                modifier = Modifier.weight(1f).height(56.dp).shadow(6.dp, RoundedCornerShape(16.dp)).clip(RoundedCornerShape(16.dp))
                                    .background(Brush.horizontalGradient(SuccessGradient))
                                    .clickable(enabled = !cargando) { triggerLocationDialogs { startAttendanceWithPhoto("Entrada") } },
                                contentAlignment = Alignment.Center
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Default.CameraAlt, null, tint = Color.White, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(8.dp))
                                    Text("ENTRADA", color = Color.White, fontWeight = FontWeight.ExtraBold, letterSpacing = 1.sp)
                                }
                            }
                            Box(
                                modifier = Modifier.weight(1f).height(56.dp).shadow(6.dp, RoundedCornerShape(16.dp)).clip(RoundedCornerShape(16.dp))
                                    .background(Brush.horizontalGradient(ErrorGradient))
                                    .clickable(enabled = !cargando) { triggerLocationDialogs { startAttendanceWithPhoto("Salida") } },
                                contentAlignment = Alignment.Center
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Default.CameraAlt, null, tint = Color.White, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(8.dp))
                                    Text("SALIDA", color = Color.White, fontWeight = FontWeight.ExtraBold, letterSpacing = 1.sp)
                                }
                            }
                        }
                    }
                }

                // --- Botones de Acción: Permisos ---
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Button(
                        onClick = { showPermisoDialog = true },
                        modifier = Modifier.weight(1f),
                        colors = ButtonDefaults.buttonColors(containerColor = SecondaryModern),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(Icons.Default.EventNote, null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("SOLICITAR PERMISO", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    }
                }
                
                Spacer(Modifier.height(16.dp))

                mensaje?.let {
                    val isError = it.contains("fuera", ignoreCase = true) || it.contains("ERROR", ignoreCase = true)
                    Surface(
                        modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp),
                        color = (if (isError) ErrorModern else SuccessModern).copy(alpha = 0.1f),
                        shape = RoundedCornerShape(12.dp),
                        border = androidx.compose.foundation.BorderStroke(1.dp, (if (isError) ErrorModern else SuccessModern).copy(alpha = 0.2f))
                    ) {
                        Text(
                            it, 
                            color = if (isError) ErrorModern else SuccessModern, 
                            fontSize = 13.sp, 
                            fontWeight = FontWeight.Bold,
                            textAlign = TextAlign.Center, 
                            modifier = Modifier.padding(12.dp)
                        )
                    }
                    LaunchedEffect(it) { delay(4000); viewModel.clearMensaje() }
                }

                Row(modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("MI HISTORIAL", color = MaterialTheme.colorScheme.onBackground, fontWeight = FontWeight.ExtraBold, fontSize = 18.sp, letterSpacing = 0.5.sp)
                    Surface(
                        onClick = { showDatePicker = true },
                        color = MaterialTheme.colorScheme.primary.copy(alpha = 0.1f),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Row(modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.CalendarMonth, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("CALENDARIO", color = MaterialTheme.colorScheme.primary, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
                
                Spacer(modifier = Modifier.height(12.dp))

                val registros = asistencias.take(12) 
                
                if (registros.isEmpty()) {
                    EmptyStateRecords(
                        mensaje = "No hay registros recientes",
                        modifier = Modifier.fillMaxWidth().padding(top = 20.dp)
                    )
                } else {
                    LazyColumn(verticalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.weight(1f)) {
                        items(registros) { item -> 
                            ModernAttendanceItem(item, 
                                onClick = {
                                    navController.navigate("${Routes.DetalleAsistencia.route}/$usuarioId/${item.fecha.replace("/", "-")}")
                                },
                                onJustificar = { showJustificarDialog = item }
                            )
                        }
                    }
                }
            }
        }
    }

@Composable
fun SolicitudPermisoDialog(onDismiss: () -> Unit, onConfirm: (String, String, String, String) -> Unit) {
    val context = LocalContext.current
    var tipo by remember { mutableStateOf("Permiso Personal") }
    var fInicio by remember { mutableStateOf("") }
    var fFin by remember { mutableStateOf("") }
    var motivo by remember { mutableStateOf("") }
    val tipos = listOf("Permiso Personal", "Cita Médica", "Vacaciones", "Otros")

    var imageUri by remember { mutableStateOf<Uri?>(null) }
    val cameraLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicture()
    ) { success -> }

    val documentLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri ->
        if (uri != null) imageUri = uri
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Nueva Solicitud", fontWeight = FontWeight.Bold) },
        text = {
            Column(modifier = Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text("Tipo de solicitud:", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                tipos.forEach { t ->
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.clickable { tipo = t }) {
                        RadioButton(selected = tipo == t, onClick = { tipo = t })
                        Text(t, fontSize = 14.sp)
                    }
                }
                OutlinedTextField(value = fInicio, onValueChange = { fInicio = it }, label = { Text("Fecha Inicio (dd/MM/yyyy)") }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = fFin, onValueChange = { fFin = it }, label = { Text("Fecha Fin (dd/MM/yyyy)") }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = motivo, onValueChange = { motivo = it }, label = { Text("Motivo / Explicación") }, modifier = Modifier.fillMaxWidth(), minLines = 2)

                if (tipo == "Cita Médica") {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = {
                                val file = File(context.getExternalFilesDir(Environment.DIRECTORY_PICTURES), "permiso_${System.currentTimeMillis()}.jpg")
                                imageUri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
                                cameraLauncher.launch(imageUri!!)
                            },
                            modifier = Modifier.weight(1f),
                            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.secondaryContainer, contentColor = MaterialTheme.colorScheme.onSecondaryContainer)
                        ) {
                            Icon(Icons.Default.CameraAlt, null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("FOTO", fontSize = 10.sp)
                        }
                        Button(
                            onClick = { documentLauncher.launch("*/*") },
                            modifier = Modifier.weight(1.1f),
                            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.tertiaryContainer, contentColor = MaterialTheme.colorScheme.onTertiaryContainer)
                        ) {
                            Icon(Icons.Default.AttachFile, null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("DOCUMENTO", fontSize = 10.sp)
                        }
                    }
                    if (imageUri != null) {
                        Text("Evidencia adjunta ✓", color = SuccessModern, fontWeight = FontWeight.Bold, fontSize = 11.sp, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
                    }
                }
            }
        },
        confirmButton = {
            Button(onClick = { onConfirm(tipo, fInicio, fFin, motivo) }, enabled = fInicio.isNotEmpty() && motivo.isNotEmpty()) {
                Text("ENVIAR SOLICITUD")
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("CANCELAR") } }
    )
}

@Composable
fun JustificarFaltaDialog(asistencia: com.example.movillogin.data.local.entity.AsistenciaEntity, onDismiss: () -> Unit, onConfirm: (String, String?) -> Unit) {
    var motivo by remember { mutableStateOf("") }
    var evidenciaUrl by remember { mutableStateOf<String?>(null) }
    
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Justificar Falta: ${asistencia.fecha}", fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text("Explica el motivo de tu inasistencia:", fontSize = 13.sp)
                OutlinedTextField(value = motivo, onValueChange = { motivo = it }, modifier = Modifier.fillMaxWidth(), minLines = 3)
                
                Button(
                    onClick = { /* Simulación de carga de archivo */ evidenciaUrl = "vínculo_a_evidencia" },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Default.UploadFile, null)
                    Spacer(Modifier.width(8.dp))
                    Text(if(evidenciaUrl == null) "ADJUNTAR CERTIFICADO" else "ARCHIVO ADJUNTO ✓", color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        },
        confirmButton = {
            Button(onClick = { onConfirm(motivo, evidenciaUrl) }, enabled = motivo.isNotEmpty()) {
                Text("ENVIAR JUSTIFICACIÓN")
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("CANCELAR") } }
    )
}

@Composable
fun ModernAttendanceItem(asistencia: com.example.movillogin.data.local.entity.AsistenciaEntity, onClick: () -> Unit, onJustificar: () -> Unit) {
    val colorEstado = when(asistencia.estado) {
        "Puntual" -> SuccessModern
        "Salida" -> Color(0xFF2196F3)
        "Tardanza" -> WarningModern
        "Permiso", "Descanso" -> PrimaryModern
        else -> ErrorModern
    }

    Surface(
        modifier = Modifier.fillMaxWidth().shadow(4.dp, RoundedCornerShape(20.dp)).clickable { onClick() },
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(20.dp),
        border = androidx.compose.foundation.BorderStroke(1.dp, colorEstado.copy(alpha = 0.1f))
    ) {
        Row(modifier = Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(modifier = Modifier.size(6.dp).background(colorEstado, CircleShape))
            Spacer(modifier = Modifier.width(16.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(asistencia.fecha, color = MaterialTheme.colorScheme.onSurface, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                Text("${asistencia.tipo}: ${asistencia.hora}", color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 13.sp)
                
                if (asistencia.estado == "Falta") {
                    TextButton(
                        onClick = onJustificar,
                        contentPadding = PaddingValues(0.dp),
                        modifier = Modifier.height(30.dp)
                    ) {
                        Text("¿JUSTIFICAR FALTA?", color = ErrorModern, fontSize = 11.sp, fontWeight = FontWeight.ExtraBold)
                    }
                }
            }
            Surface(
                color = colorEstado.copy(alpha = 0.1f),
                shape = RoundedCornerShape(10.dp)
            ) {
                Text(
                    asistencia.estado,
                    color = colorEstado,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                    fontSize = 11.sp,
                    fontWeight = FontWeight.ExtraBold
                )
            }
        }
    }
}

@Composable
private fun CustomWorkerCalendarDialog(
    asistencias: List<AsistenciaEntity>, 
    initialMonthYear: String,
    onDismissRequest: () -> Unit, 
    onDateSelected: (String) -> Unit,
    onMonthYearChange: (String) -> Unit
) {
    var currentMY by remember { mutableStateOf(initialMonthYear) }
    val sdf = SimpleDateFormat("MM/yyyy", Locale.getDefault())
    val cal = Calendar.getInstance().apply {
        time = try { sdf.parse(currentMY) ?: Date() } catch(e: Exception) { Date() }
    }
    
    val monthName = cal.getDisplayName(Calendar.MONTH, Calendar.LONG, Locale("es", "ES"))?.uppercase() ?: ""
    val year = cal.get(Calendar.YEAR)
    
    val daysSdf = SimpleDateFormat("dd/MM/yyyy", Locale.getDefault())
    
    var showMonthMenu by remember { mutableStateOf(false) }
    var showYearMenu by remember { mutableStateOf(false) }
    
    val meses = listOf(
        "Enero", "Febrero", "Marzo", "Abril", "Mayo", "Junio",
        "Julio", "Agosto", "Septiembre", "Octubre", "Noviembre", "Diciembre"
    )

    Dialog(onDismissRequest = onDismissRequest) {
        Surface(
            shape = RoundedCornerShape(28.dp),
            color = Color(0xFFFDE7E9),
            modifier = Modifier.width(340.dp)
        ) {
            Column(
                modifier = Modifier.padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text("SELECCIONAR DÍA", color = Color(0xFFC2185B), fontWeight = FontWeight.ExtraBold, fontSize = 14.sp, letterSpacing = 1.sp)
                
                Spacer(modifier = Modifier.height(24.dp))
                
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = { 
                        cal.add(Calendar.MONTH, -1)
                        currentMY = sdf.format(cal.time)
                        onMonthYearChange(currentMY)
                    }) { Icon(Icons.AutoMirrored.Filled.ArrowBack, null, tint = Color(0xFF421D25)) }
                    
                    Row(
                        modifier = Modifier.weight(1f),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        // Selección de Mes
                        Box {
                            Row(
                                modifier = Modifier.clickable { showMonthMenu = true }.padding(horizontal = 4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    monthName,
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = 17.sp,
                                    color = Color(0xFF421D25)
                                )
                                Icon(Icons.Default.ArrowDropDown, null, tint = Color(0xFF421D25), modifier = Modifier.size(20.dp))
                            }
                            DropdownMenu(
                                expanded = showMonthMenu,
                                onDismissRequest = { showMonthMenu = false },
                                modifier = Modifier.heightIn(max = 400.dp)
                            ) {
                                meses.forEachIndexed { index, name ->
                                    DropdownMenuItem(
                                        text = { Text(name) },
                                        onClick = {
                                            cal.set(Calendar.MONTH, index)
                                            currentMY = sdf.format(cal.time)
                                            onMonthYearChange(currentMY)
                                            showMonthMenu = false
                                        }
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.width(8.dp))

                        // Selección de Año
                        Box {
                            Row(
                                modifier = Modifier.clickable { showYearMenu = true }.padding(horizontal = 4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    year.toString(),
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = 17.sp,
                                    color = Color(0xFF421D25)
                                )
                                Icon(Icons.Default.ArrowDropDown, null, tint = Color(0xFF421D25), modifier = Modifier.size(20.dp))
                            }
                            DropdownMenu(
                                expanded = showYearMenu,
                                onDismissRequest = { showYearMenu = false },
                                modifier = Modifier.heightIn(max = 400.dp)
                            ) {
                                val currentYearVal = Calendar.getInstance().get(Calendar.YEAR)
                                // Rango amplio de años
                                for (y in (currentYearVal - 20..currentYearVal + 50)) {
                                    DropdownMenuItem(
                                        text = { Text(y.toString()) },
                                        onClick = {
                                            cal.set(Calendar.YEAR, y)
                                            currentMY = sdf.format(cal.time)
                                            onMonthYearChange(currentMY)
                                            showYearMenu = false
                                        }
                                    )
                                }
                            }
                        }
                    }
                    
                    IconButton(onClick = { 
                        cal.add(Calendar.MONTH, 1)
                        currentMY = sdf.format(cal.time)
                        onMonthYearChange(currentMY)
                    }) { Icon(Icons.AutoMirrored.Filled.ArrowForward, null, tint = Color(0xFF421D25)) }
                }

                Spacer(modifier = Modifier.height(20.dp))
                Row(modifier = Modifier.fillMaxWidth()) {
                    listOf("L", "M", "M", "J", "V", "S", "D").forEach { day ->
                        Text(day, modifier = Modifier.weight(1f), textAlign = TextAlign.Center, color = Color(0xFFC2185B), fontSize = 13.sp, fontWeight = FontWeight.Bold)
                    }
                }
                Spacer(modifier = Modifier.height(12.dp))

                val firstDayOfMonth = cal.clone() as Calendar
                firstDayOfMonth.set(Calendar.DAY_OF_MONTH, 1)
                val maxDay = cal.getActualMaximum(Calendar.DAY_OF_MONTH)
                val dayOfWeekOffset = (firstDayOfMonth.get(Calendar.DAY_OF_WEEK) + 5) % 7
                
                val totalCells = ((dayOfWeekOffset + maxDay + 6) / 7) * 7
                LazyVerticalGrid(columns = GridCells.Fixed(7), modifier = Modifier.height(200.dp)) {
                    items(totalCells) { index ->
                        val dayNumber = index - dayOfWeekOffset + 1
                        if (dayNumber in 1..maxDay) {
                            val dateCal = cal.clone() as Calendar
                            dateCal.set(Calendar.DAY_OF_MONTH, dayNumber)
                            val dateStr = daysSdf.format(dateCal.time)
                            val statusColor = getStatusForDate(dateStr, asistencias)

                            Box(modifier = Modifier.aspectRatio(1f).padding(4.dp).clip(CircleShape).clickable { onDateSelected(dateStr) }, contentAlignment = Alignment.Center) {
                                if (statusColor != Color.Transparent) {
                                    Box(modifier = Modifier.fillMaxSize().padding(2.dp).background(statusColor.copy(alpha = 0.8f), CircleShape))
                                }
                                Text(text = dayNumber.toString(), color = if (statusColor != Color.Transparent) Color.White else Color(0xFF421D25), fontWeight = if (statusColor != Color.Transparent) FontWeight.ExtraBold else FontWeight.Medium, fontSize = 14.sp)
                            }
                        } else {
                            Spacer(modifier = Modifier.weight(1f))
                        }
                    }
                }
                
                Spacer(modifier = Modifier.height(24.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceAround) {
                    WorkerCalendarLegend(SuccessModern, "Puntual")
                    WorkerCalendarLegend(WarningModern, "Tardanza")
                    WorkerCalendarLegend(ErrorModern, "Falta")
                }
                
                Spacer(modifier = Modifier.height(32.dp))
                Text("CERRAR", color = Color(0xFFC2185B), fontWeight = FontWeight.ExtraBold, fontSize = 16.sp, modifier = Modifier.align(Alignment.End).clickable { onDismissRequest() }.padding(8.dp))
            }
        }
    }
}

@Composable
private fun WorkerCalendarLegend(color: Color, text: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(6.dp).background(color, CircleShape))
        Spacer(Modifier.width(6.dp))
        Text(text, color = Color(0xFF421D25), fontSize = 10.sp, fontWeight = FontWeight.Bold)
    }
}

fun getStatusForDate(date: String, asistencias: List<AsistenciaEntity>): Color {
    val records = asistencias.filter { it.fecha == date }
    if (records.isEmpty()) return Color.Transparent
    if (records.any { it.estado == "Falta" }) return ErrorModern
    if (records.any { it.estado == "Tardanza" }) return WarningModern
    return SuccessModern
}

@Composable
fun ErrorUbicacionScreen(mensaje: String, fueraDeRango: Boolean, onReintentar: () -> Unit, onVerMapa: () -> Unit) {
    Column(modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background).padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
        Text(text = mensaje, color = MaterialTheme.colorScheme.onBackground, fontSize = 22.sp, fontWeight = FontWeight.ExtraBold, textAlign = TextAlign.Center)
        Spacer(modifier = Modifier.height(32.dp))
        AsyncImage(
            model = "https://img.freepik.com/free-vector/data-analysis-concept-illustration_114360-2295.jpg",
            contentDescription = null,
            modifier = Modifier.size(280.dp),
            contentScale = ContentScale.Fit
        )
        Spacer(modifier = Modifier.height(40.dp))
        Box(
            modifier = Modifier.fillMaxWidth().height(56.dp).shadow(6.dp, RoundedCornerShape(16.dp)).clip(RoundedCornerShape(16.dp)).background(MaterialTheme.colorScheme.surfaceVariant).clickable { onReintentar() },
            contentAlignment = Alignment.Center
        ) {
            Text("REINTENTAR", color = MaterialTheme.colorScheme.onSurfaceVariant, fontWeight = FontWeight.Bold)
        }
        if (fueraDeRango) {
            Spacer(modifier = Modifier.height(12.dp))
            Box(
                modifier = Modifier.fillMaxWidth().height(56.dp).shadow(6.dp, RoundedCornerShape(16.dp)).clip(RoundedCornerShape(16.dp)).background(ErrorModern).clickable { onVerMapa() },
                contentAlignment = Alignment.Center
            ) {
                Text("VER UBICACIÓN PERMITIDA", color = Color.White, fontWeight = FontWeight.Bold)
            }
        }
    }
}
