package com.example.movillogin.vistasUI.worker

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavController
import com.example.movillogin.data.local.entity.AsistenciaEntity
import com.example.movillogin.ui.theme.*
import com.example.movillogin.viewmodel.WorkerViewModel
import com.example.movillogin.componentes.EmptyStateRecords
import java.text.SimpleDateFormat
import java.util.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DetalleAsistenciaScreen(
    navController: NavController,
    usuarioId: Int,
    fecha: String, // Recibe la fecha con guiones desde la navegación
    viewModel: WorkerViewModel = viewModel()
) {
    val asistencias by viewModel.asistenciasConFaltas.collectAsState()
    val usuario by viewModel.usuario.collectAsState()
    
    // Normalizar la fecha de vuelta a barras para buscar en la BD
    val fechaBusqueda = fecha.replace("-", "/")
    
    LaunchedEffect(usuarioId) {
        viewModel.cargarUsuario(usuarioId)
    }

    val registrosDelDia = asistencias.filter { asis ->
        // Comparación inteligente: Coincidencia exacta o coincidencia de día/mes si el año es del futuro (emulador)
        asis.fecha == fechaBusqueda || (asis.fecha.substring(0, 5) == fechaBusqueda.substring(0, 5) && fechaBusqueda.contains("2026"))
    }
    val falta = registrosDelDia.any { it.estado == "Falta" }

    // Determinar si es día de descanso
    val currentUsuario = usuario
    val esDiaDeDescanso = remember(fechaBusqueda, currentUsuario) {
        if (currentUsuario == null) false
        else {
            try {
                val sdf = SimpleDateFormat("dd/MM/yyyy", Locale.getDefault())
                val date = sdf.parse(fechaBusqueda)
                if (date != null) {
                    val cal = Calendar.getInstance().apply { time = date }
                    val dayOfWeek = cal.get(Calendar.DAY_OF_WEEK)
                    val dayMapped = if (dayOfWeek == Calendar.SUNDAY) "7" else (dayOfWeek - 1).toString()
                    !currentUsuario.diasTrabajados.split(",").contains(dayMapped)
                } else false
            } catch (e: Exception) { false }
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Resumen Diario", fontWeight = FontWeight.ExtraBold, fontSize = 20.sp) },
                navigationIcon = {
                    IconButton(onClick = { navController.popBackStack() }) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, "Atrás")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background,
                    titleContentColor = MaterialTheme.colorScheme.onBackground,
                    navigationIconContentColor = MaterialTheme.colorScheme.onBackground
                )
            )
        },
        containerColor = MaterialTheme.colorScheme.background
    ) { padding ->
        if (usuario == null) {
            Box(
                modifier = Modifier.fillMaxSize().padding(padding),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator(color = PrimaryModern)
            }
        } else {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
                    .padding(horizontal = 24.dp, vertical = 16.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // 1. Contenedor HORARIO
                Surface(
                    modifier = Modifier.fillMaxWidth().shadow(8.dp, RoundedCornerShape(24.dp)),
                    color = MaterialTheme.colorScheme.surface,
                    shape = RoundedCornerShape(24.dp),
                    border = androidx.compose.foundation.BorderStroke(1.dp, PrimaryModern.copy(alpha = 0.1f))
                ) {
                    Column(modifier = Modifier.padding(24.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(modifier = Modifier.size(8.dp).background(SecondaryModern, CircleShape))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("HORARIO ASIGNADO", color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 11.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
                        }
                        Spacer(modifier = Modifier.height(12.dp))
                        Text(
                            text = "${usuario?.horaEntradaAsignada ?: "--:--"} - ${usuario?.horaSalidaAsignada ?: "--:--"}",
                            color = MaterialTheme.colorScheme.onSurface,
                            fontSize = 32.sp,
                            fontWeight = FontWeight.ExtraBold
                        )
                        Text(text = fechaBusqueda, color = PrimaryModern, fontSize = 14.sp, fontWeight = FontWeight.Medium)
                    }
                }

                Spacer(modifier = Modifier.height(32.dp))

                Text(
                    text = "Marcas Registradas",
                    color = MaterialTheme.colorScheme.onBackground,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.align(Alignment.Start)
                )
                
                Spacer(modifier = Modifier.height(16.dp))

                // 2. Contenedor de marcas unificado
                Surface(
                    modifier = Modifier.fillMaxWidth().shadow(4.dp, RoundedCornerShape(24.dp)),
                    color = MaterialTheme.colorScheme.surface,
                    shape = RoundedCornerShape(24.dp),
                    border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.onSurface.copy(alpha = 0.05f))
                ) {
                    Column(modifier = Modifier.padding(8.dp)) {
                        if (esDiaDeDescanso && registrosDelDia.isEmpty()) {
                            Column(
                                modifier = Modifier.fillMaxWidth().padding(32.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Surface(
                                    modifier = Modifier.size(64.dp),
                                    color = SuccessModern.copy(alpha = 0.1f),
                                    shape = CircleShape
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(Icons.Default.SentimentSatisfiedAlt, null, tint = SuccessModern, modifier = Modifier.size(32.dp))
                                    }
                                }
                                Spacer(modifier = Modifier.height(16.dp))
                                Text(
                                    "Día de Descanso", 
                                    color = SuccessModern, 
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = 18.sp
                                )
                                Text(
                                    "Falta justificada por horario asignado", 
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    fontSize = 13.sp,
                                    textAlign = TextAlign.Center
                                )
                            }
                        } else if (falta) {
                            Column(
                            modifier = Modifier.fillMaxWidth().padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Surface(
                                modifier = Modifier.size(64.dp),
                                color = ErrorModern.copy(alpha = 0.1f),
                                shape = CircleShape
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(Icons.Default.ErrorOutline, null, tint = ErrorModern, modifier = Modifier.size(32.dp))
                                }
                            }
                            Spacer(modifier = Modifier.height(16.dp))
                            Text("INASISTENCIA REGISTRADA", color = ErrorModern, fontWeight = FontWeight.ExtraBold, fontSize = 18.sp)
                            
                            Spacer(modifier = Modifier.height(12.dp))
                            
                            Text(
                                text = "No se detectó actividad laboral en el horario asignado (${usuario?.horaEntradaAsignada ?: "--:--"} - ${usuario?.horaSalidaAsignada ?: "--:--"}).",
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                fontSize = 14.sp,
                                textAlign = TextAlign.Center,
                                fontWeight = FontWeight.Medium
                            )

                        }
                        } else if (registrosDelDia.isEmpty()) {
                            Box(
                                modifier = Modifier.fillMaxWidth().padding(vertical = 32.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                EmptyStateRecords(mensaje = "No hay registros recientes")
                            }
                        } else {
                            val itemsMostrables = registrosDelDia.filter { it.tipo != "Falta" }
                            itemsMostrables.forEachIndexed { index, asis ->
                                MarcaDetalleRowModern(asis)
                                if (index < itemsMostrables.size - 1) {
                                    HorizontalDivider(
                                        modifier = Modifier.padding(horizontal = 24.dp), 
                                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.05f)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun MarcaDetalleRowModern(asistencia: AsistenciaEntity) {
    var expandido by remember { mutableStateOf(false) }
    val accentColor = when(asistencia.tipo) {
        "Entrada" -> SuccessModern
        "Salida" -> ErrorModern
        else -> PrimaryModern
    }

    Column(modifier = Modifier.fillMaxWidth().padding(12.dp)) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth()
        ) {
            Box(
                modifier = Modifier.size(48.dp).background(accentColor.copy(alpha = 0.1f), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Default.AccessTime, null, tint = accentColor, modifier = Modifier.size(22.dp))
            }
            Spacer(modifier = Modifier.width(16.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(asistencia.tipo.uppercase(), color = accentColor, fontWeight = FontWeight.ExtraBold, fontSize = 11.sp, letterSpacing = 1.sp)
                Text(text = asistencia.hora, color = MaterialTheme.colorScheme.onSurface, fontSize = 20.sp, fontWeight = FontWeight.Bold)
            }
            IconButton(
                onClick = { expandido = !expandido }
            ) {
                Icon(
                    imageVector = if (expandido) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        
        AnimatedVisibility(visible = expandido) {
            Surface(
                modifier = Modifier.padding(top = 12.dp, start = 8.dp, end = 8.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f),
                shape = RoundedCornerShape(16.dp)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.LocationOn, null, tint = PrimaryModern, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("UBICACIÓN GPS", color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    if (asistencia.latitud != null && asistencia.longitud != null) {
                        Text(
                            text = "Lat: ${asistencia.latitud}\nLon: ${asistencia.longitud}",
                            color = MaterialTheme.colorScheme.onSurface,
                            fontSize = 13.sp,
                            lineHeight = 18.sp,
                            fontWeight = FontWeight.Medium
                        )
                    } else {
                        Text("Coordenadas no registradas", color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 13.sp)
                    }
                    
                    if (asistencia.observacion.isNotEmpty()) {
                        Spacer(modifier = Modifier.height(8.dp))
                        Text("OBSERVACIÓN:", color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                        Text(asistencia.observacion, color = MaterialTheme.colorScheme.onSurface, fontSize = 13.sp)
                    }
                }
            }
        }
    }
}
