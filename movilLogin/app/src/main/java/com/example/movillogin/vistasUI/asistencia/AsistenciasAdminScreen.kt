package com.example.movillogin.vistasUI.asistencia

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.movillogin.data.local.entity.AsistenciaEntity
import com.example.movillogin.data.local.entity.UsuarioEntity
import com.example.movillogin.ui.theme.*
import com.example.movillogin.viewmodel.AsistenciasAdminViewModel
import com.example.movillogin.componentes.EmptyStateRecords
import com.google.android.gms.maps.model.CameraPosition
import com.google.android.gms.maps.model.LatLng
import com.google.maps.android.compose.*
import coil3.compose.AsyncImage
import androidx.compose.ui.layout.ContentScale
import java.text.SimpleDateFormat
import java.util.*

@Composable
fun AsistenciasAdminScreen(
    viewModel: AsistenciasAdminViewModel = viewModel(),
    onBackToHome: () -> Unit = {}
) {
    val usuarios by viewModel.usuarios.collectAsState()
    val asistencias by viewModel.asistenciasUsuario.collectAsState()
    val cargando by viewModel.cargando.collectAsState()
    val mensaje by viewModel.mensaje.collectAsState()
    
    var usuarioSeleccionado by remember { mutableStateOf<UsuarioEntity?>(null) }
    var asistenciaParaEditar by remember { mutableStateOf<AsistenciaEntity?>(null) }
    var showManualReg by remember { mutableStateOf(false) }
    var searchQuery by remember { mutableStateOf("") }

    Scaffold(
        floatingActionButton = {
            if (usuarioSeleccionado != null) {
                FloatingActionButton(
                    onClick = { showManualReg = true },
                    containerColor = PrimaryModern,
                    contentColor = Color.White
                ) {
                    Icon(Icons.Default.Add, contentDescription = "Registrar Manual")
                }
            }
        },
        containerColor = MaterialTheme.colorScheme.background
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(16.dp)
        ) {
            if (usuarioSeleccionado == null) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            "Gestión de Marcas", 
                            color = MaterialTheme.colorScheme.onBackground, 
                            fontSize = 26.sp, 
                            fontWeight = FontWeight.ExtraBold,
                            letterSpacing = 0.5.sp
                        )
                        Text(
                            "Selecciona un trabajador para auditar", 
                            color = MaterialTheme.colorScheme.primary, 
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    IconButton(onClick = onBackToHome) {
                        Icon(Icons.Default.Home, "Inicio", tint = PrimaryModern)
                    }
                }
                
                Spacer(modifier = Modifier.height(24.dp))

                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = { Text("Buscar personal por nombre...", color = Color.Gray) },
                    modifier = Modifier.fillMaxWidth().shadow(4.dp, RoundedCornerShape(16.dp)),
                    leadingIcon = { Icon(Icons.Default.Search, null, tint = PrimaryModern) },
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = MaterialTheme.colorScheme.onSurface,
                        unfocusedTextColor = MaterialTheme.colorScheme.onSurface,
                        focusedContainerColor = MaterialTheme.colorScheme.surface,
                        unfocusedContainerColor = MaterialTheme.colorScheme.surface,
                        focusedBorderColor = PrimaryModern,
                        unfocusedBorderColor = Color.Transparent
                    ),
                    shape = RoundedCornerShape(16.dp),
                    singleLine = true
                )

                Spacer(modifier = Modifier.height(20.dp))

                val filteredUsuarios = usuarios.filter { it.nombreCompleto.contains(searchQuery, ignoreCase = true) }

                LazyColumn(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    items(filteredUsuarios) { usuario ->
                        WorkerSelectionItemModern(usuario) {
                            usuarioSeleccionado = usuario
                            viewModel.cargarAsistenciasDeUsuario(usuario.id)
                        }
                    }
                }
            } else {
                Surface(
                    modifier = Modifier.fillMaxWidth().shadow(8.dp, RoundedCornerShape(20.dp)),
                    color = MaterialTheme.colorScheme.surface,
                    shape = RoundedCornerShape(20.dp),
                    border = androidx.compose.foundation.BorderStroke(1.dp, PrimaryModern.copy(alpha = 0.1f))
                ) {
                    Row(
                        modifier = Modifier.padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(
                            onClick = { usuarioSeleccionado = null },
                            colors = IconButtonDefaults.iconButtonColors(containerColor = MaterialTheme.colorScheme.background)
                        ) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, "Volver", tint = MaterialTheme.colorScheme.onBackground)
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column {
                            Text(usuarioSeleccionado?.nombreCompleto ?: "", color = MaterialTheme.colorScheme.onSurface, fontWeight = FontWeight.Bold, fontSize = 18.sp)
                            Text("Historial de registros", color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 12.sp)
                        }
                    }
                }

                mensaje?.let {
                    val isError = it.contains("Error", ignoreCase = true) || it.contains("Ya existe", ignoreCase = true)
                    Text(
                        text = it,
                        color = if (isError) ErrorModern else SuccessModern,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
                        textAlign = androidx.compose.ui.text.style.TextAlign.Center
                    )
                    LaunchedEffect(it) {
                        kotlinx.coroutines.delay(3000)
                        viewModel.clearMensaje()
                    }
                }

                Spacer(modifier = Modifier.height(20.dp))

                if (cargando) {
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(color = PrimaryModern)
                    }
                } else {
                    val itemsMostrables = asistencias.filter { it.tipo != "Falta" || it.estado == "Falta" }
                    if (itemsMostrables.isEmpty()) {
                        EmptyStateRecords(mensaje = "No hay registros recientes", modifier = Modifier.fillMaxSize())
                    } else {
                        LazyColumn(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            items(itemsMostrables) { item ->
                                AdminAttendanceItemModern(item) {
                                    if (item.tipo != "Falta") {
                                        asistenciaParaEditar = item
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showManualReg && usuarioSeleccionado != null) {
        ManualRegistrationDialog(
            usuario = usuarioSeleccionado!!,
            onDismiss = { showManualReg = false },
            onConfirm = { asistencia ->
                viewModel.registrarAsistenciaManual(asistencia)
                showManualReg = false
            }
        )
    }

    asistenciaParaEditar?.let { asistencia ->
        EditAsistenciaDialogModern(
            asistencia = asistencia,
            onDismiss = { asistenciaParaEditar = null },
            onConfirm = { nuevaHora, nuevaHoraSalida, nuevoEstado, nuevaObservacion ->
                viewModel.actualizarAsistencia(asistencia.copy(
                    hora = nuevaHora, 
                    horaSalida = nuevaHoraSalida,
                    estado = nuevoEstado, 
                    observacion = nuevaObservacion
                ))
                asistenciaParaEditar = null
            },
            onDelete = {
                viewModel.eliminarAsistencia(asistencia)
                asistenciaParaEditar = null
            }
        )
    }
}

@Composable
fun AdminAttendanceItemModern(asistencia: AsistenciaEntity, onClick: () -> Unit) {
    val statusColor = when(asistencia.estado) {
        "Puntual", "Asistió" -> SuccessModern
        "Salida" -> Color(0xFF2196F3) // Azul para salida
        "Tardanza" -> WarningModern
        "Falta" -> ErrorModern
        "Permiso" -> PrimaryModern
        "Descanso" -> Color.Gray
        else -> SuccessModern
    }
    
    val statusIcon = when(asistencia.estado) {
        "Puntual", "Asistió" -> "🟢"
        "Salida" -> "🔵" // Círculo azul para salida
        "Tardanza" -> "🟡"
        "Falta" -> "🔴"
        "Permiso" -> "🟣"
        "Descanso" -> "⚪"
        else -> "🟢"
    }

    Surface(
        modifier = Modifier.fillMaxWidth().shadow(4.dp, RoundedCornerShape(16.dp)).clickable { onClick() },
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(16.dp),
        border = androidx.compose.foundation.BorderStroke(1.dp, statusColor.copy(alpha = 0.1f))
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(asistencia.fecha, color = MaterialTheme.colorScheme.onSurface, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                val timeText = if (!asistencia.horaSalida.isNullOrEmpty()) {
                    "${asistencia.hora} - ${asistencia.horaSalida}"
                } else {
                    "${asistencia.tipo}: ${asistencia.hora}"
                }
                Text(timeText, color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 13.sp)
            }
            Surface(
                color = statusColor.copy(alpha = 0.1f),
                shape = RoundedCornerShape(8.dp)
            ) {
                Text(
                    "$statusIcon ${asistencia.estado}",
                    color = statusColor,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                    fontSize = 11.sp,
                    fontWeight = FontWeight.ExtraBold
                )
            }
        }
    }
}

@Composable
fun ManualRegistrationDialog(
    usuario: UsuarioEntity,
    onDismiss: () -> Unit,
    onConfirm: (AsistenciaEntity) -> Unit
) {
    val context = LocalContext.current
    var fecha by remember { mutableStateOf(SimpleDateFormat("dd/MM/yyyy", Locale.getDefault()).format(Date())) }
    var horaEntrada by remember { mutableStateOf("08:00:00") }
    var horaSalida by remember { mutableStateOf("17:00:00") }
    var estado by remember { mutableStateOf("Asistió") }
    var observacion by remember { mutableStateOf("") }
    
    fun showTimePicker(currentValue: String, onTimeSelected: (String) -> Unit) {
        val parts = currentValue.split(":")
        val h = parts.getOrNull(0)?.toIntOrNull() ?: 8
        val m = parts.getOrNull(1)?.toIntOrNull() ?: 0
        android.app.TimePickerDialog(context, { _, hour, minute ->
            onTimeSelected(String.format(Locale.getDefault(), "%02d:%02d:00", hour, minute))
        }, h, m, false).show()
    }

    val estados = listOf("Asistió", "Tardanza", "Falta", "Permiso", "Descanso")

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Registro Manual", color = MaterialTheme.colorScheme.onSurface, fontWeight = FontWeight.Bold) },
        containerColor = MaterialTheme.colorScheme.background,
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value = fecha, onValueChange = { fecha = it }, label = { Text("Fecha (dd/MM/yyyy)") },
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = MaterialTheme.colorScheme.onSurface,
                        unfocusedTextColor = MaterialTheme.colorScheme.onSurface
                    )
                )
                OutlinedTextField(
                    value = horaEntrada, onValueChange = { }, label = { Text("Hora Entrada") },
                    readOnly = true, enabled = false,
                    modifier = Modifier.fillMaxWidth().clickable { showTimePicker(horaEntrada) { horaEntrada = it } },
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = MaterialTheme.colorScheme.onSurface,
                        unfocusedTextColor = MaterialTheme.colorScheme.onSurface
                    )
                )
                OutlinedTextField(
                    value = horaSalida, onValueChange = { }, label = { Text("Hora Salida") },
                    readOnly = true, enabled = false,
                    modifier = Modifier.fillMaxWidth().clickable { showTimePicker(horaSalida) { horaSalida = it } },
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = MaterialTheme.colorScheme.onSurface,
                        unfocusedTextColor = MaterialTheme.colorScheme.onSurface
                    )
                )
                
                Text("Estado:", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)
                estados.forEach { est ->
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.clickable { estado = est }) {
                        RadioButton(selected = estado == est, onClick = { estado = est })
                        Text(est, color = MaterialTheme.colorScheme.onSurface)
                    }
                }
            }
        },
        confirmButton = {
            Button(onClick = {
                onConfirm(AsistenciaEntity(
                    usuarioId = usuario.id,
                    nombreTrabajador = usuario.nombreCompleto,
                    cargo = usuario.cargo,
                    fecha = fecha,
                    hora = horaEntrada,
                    horaSalida = horaSalida,
                    tipo = "Manual",
                    estado = estado,
                    observacion = observacion
                ))
            }) { Text("Registrar") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancelar") } }
    )
}

@Composable
fun EditAsistenciaDialogModern(
    asistencia: AsistenciaEntity, 
    onDismiss: () -> Unit, 
    onConfirm: (String, String?, String, String) -> Unit,
    onDelete: () -> Unit
) {
    var hora by remember { mutableStateOf(asistencia.hora) }
    var horaSalida by remember { mutableStateOf(asistencia.horaSalida ?: "") }
    var estado by remember { mutableStateOf(asistencia.estado) }
    var observacion by remember { mutableStateOf(asistencia.observacion) }
    val estados = listOf("Asistió", "Tardanza", "Falta", "Permiso", "Descanso")
    
    var showConfirmDelete by remember { mutableStateOf(false) }

    if (showConfirmDelete) {
        AlertDialog(
            onDismissRequest = { showConfirmDelete = false },
            title = { Text("¿Eliminar Registro?", fontWeight = FontWeight.Bold) },
            text = { Text("Esta acción no se puede deshacer y se borrará tanto del teléfono como de Firebase.") },
            confirmButton = {
                Button(onClick = onDelete, colors = ButtonDefaults.buttonColors(containerColor = ErrorModern)) {
                    Text("ELIMINAR", color = Color.White)
                }
            },
            dismissButton = {
                TextButton(onClick = { showConfirmDelete = false }) { Text("CANCELAR") }
            },
            containerColor = MaterialTheme.colorScheme.surface,
            shape = RoundedCornerShape(20.dp)
        )
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { 
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("Editar Registro", color = MaterialTheme.colorScheme.onSurface, fontWeight = FontWeight.Bold)
                IconButton(onClick = { showConfirmDelete = true }) {
                    Icon(Icons.Default.Delete, contentDescription = "Eliminar", tint = ErrorModern)
                }
            }
        },
        containerColor = MaterialTheme.colorScheme.background,
        shape = RoundedCornerShape(28.dp),
        text = {
            val scrollState = rememberScrollState()
            Column(
                verticalArrangement = Arrangement.spacedBy(16.dp),
                modifier = Modifier.verticalScroll(scrollState)
            ) {
                if (asistencia.fotoUrl != null) {
                    Text("Foto de Asistencia:", fontWeight = FontWeight.Bold, fontSize = 12.sp)
                    Surface(
                        modifier = Modifier.fillMaxWidth().height(200.dp).clip(RoundedCornerShape(16.dp)),
                        border = androidx.compose.foundation.BorderStroke(1.dp, Color.LightGray)
                    ) {
                        AsyncImage(
                            model = asistencia.fotoUrl,
                            contentDescription = "Foto del trabajador",
                            modifier = Modifier.fillMaxSize(),
                            contentScale = ContentScale.Crop
                        )
                    }
                }

                if (asistencia.latitud != null && asistencia.longitud != null) {
                    Text("Ubicación del Marcado:", fontWeight = FontWeight.Bold, fontSize = 12.sp)
                    Surface(
                        modifier = Modifier.fillMaxWidth().height(150.dp).clip(RoundedCornerShape(16.dp)),
                        border = androidx.compose.foundation.BorderStroke(1.dp, Color.LightGray)
                    ) {
                        val pos = LatLng(asistencia.latitud, asistencia.longitud)
                        GoogleMap(
                            cameraPositionState = rememberCameraPositionState {
                                position = CameraPosition.fromLatLngZoom(pos, 15f)
                            },
                            uiSettings = MapUiSettings(zoomControlsEnabled = false, scrollGesturesEnabled = false)
                        ) {
                            Marker(state = rememberMarkerState(position = pos), title = "Marcó aquí")
                        }
                    }
                    Text(
                        "Zona Horaria detectada: ${asistencia.zonaHoraria ?: "America/Lima"}",
                        fontSize = 11.sp,
                        color = PrimaryModern,
                        fontWeight = FontWeight.Bold
                    )
                }

                OutlinedTextField(
                    value = hora, 
                    onValueChange = { hora = it }, 
                    label = { Text("Hora Entrada") }, 
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = horaSalida, 
                    onValueChange = { horaSalida = it }, 
                    label = { Text("Hora Salida") }, 
                    modifier = Modifier.fillMaxWidth()
                )
                Text("Estado:", color = MaterialTheme.colorScheme.onSurface, fontWeight = FontWeight.Bold)
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    estados.forEach { est ->
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.clickable { estado = est }) {
                            RadioButton(selected = (estado == est), onClick = { estado = est })
                            Text(est, color = MaterialTheme.colorScheme.onSurface)
                        }
                    }
                }
            }
        },
        confirmButton = { 
            Button(onClick = { onConfirm(hora, if(horaSalida.isEmpty()) null else horaSalida, estado, observacion) }) { 
                Text("GUARDAR") 
            } 
        },
        dismissButton = { 
            TextButton(onClick = onDismiss) { 
                Text("CANCELAR")
            } 
        }
    )
}

@Composable
fun WorkerSelectionItemModern(usuario: UsuarioEntity, onClick: () -> Unit) {
    Surface(
        modifier = Modifier.fillMaxWidth().shadow(6.dp, RoundedCornerShape(16.dp)).clickable { onClick() },
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(16.dp),
        border = androidx.compose.foundation.BorderStroke(1.dp, PrimaryModern.copy(alpha = 0.05f))
    ) {
        Row(modifier = Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .shadow(4.dp, CircleShape)
                    .background(
                        Brush.linearGradient(listOf(PrimaryModern.copy(alpha = 0.2f), SecondaryModern.copy(alpha = 0.2f))),
                        CircleShape
                    ),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    usuario.nombreCompleto.take(1).uppercase(), 
                    color = PrimaryModern, 
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 20.sp
                )
            }
            Spacer(modifier = Modifier.width(16.dp))
            Column {
                Text(usuario.nombreCompleto, color = MaterialTheme.colorScheme.onSurface, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                Text("${usuario.dni} • ${usuario.cargo}", color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 12.sp)
            }
        }
    }
}
