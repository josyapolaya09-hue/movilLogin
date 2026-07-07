package com.example.movillogin.vistasUI.admin

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Info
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
import com.example.movillogin.data.local.entity.JustificacionEntity
import com.example.movillogin.ui.theme.*
import com.example.movillogin.viewmodel.AsistenciasAdminViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SolicitudesAdminScreen(
    onBack: () -> Unit,
    viewModel: AsistenciasAdminViewModel = viewModel()
) {
    val solicitudes by viewModel.justificaciones.collectAsState()
    var selectedJustificacion by remember { mutableStateOf<JustificacionEntity?>(null) }
    var showHistory by remember { mutableStateOf(false) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Gestión de Solicitudes", fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, null) }
                },
                actions = {
                    IconButton(onClick = { showHistory = !showHistory }) {
                        Icon(if(showHistory) Icons.Default.Info else Icons.Default.History, null)
                    }
                }
            )
        },
        containerColor = MaterialTheme.colorScheme.background
    ) { padding ->
        val listaFiltrada = if (showHistory) solicitudes else solicitudes.filter { it.estado == "Pendiente" }
        
        if (listaFiltrada.isEmpty()) {
            Box(Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.Center) {
                Text("No hay solicitudes ${if(showHistory) "" else "pendientes"}", color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize().padding(padding).padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(listaFiltrada) { item ->
                    SolicitudItem(item) { selectedJustificacion = item }
                }
            }
        }
    }

    selectedJustificacion?.let { just ->
        RespuestaSolicitudDialog(
            just = just,
            onDismiss = { selectedJustificacion = null },
            onConfirm = { aprobado, rpta ->
                viewModel.responderJustificacion(just, aprobado, rpta)
                selectedJustificacion = null
            }
        )
    }
}

@Composable
fun SolicitudItem(just: JustificacionEntity, onClick: () -> Unit) {
    Surface(
        modifier = Modifier.fillMaxWidth().shadow(4.dp, RoundedCornerShape(16.dp)).clickable { onClick() },
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(16.dp),
        border = androidx.compose.foundation.BorderStroke(
            1.dp, 
            when(just.estado) {
                "Aprobado" -> SuccessModern.copy(alpha = 0.3f)
                "Rechazado" -> ErrorModern.copy(alpha = 0.3f)
                else -> PrimaryModern.copy(alpha = 0.1f)
            }
        )
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(just.tipo.uppercase(), color = PrimaryModern, fontWeight = FontWeight.ExtraBold, fontSize = 11.sp, letterSpacing = 1.sp)
                Spacer(Modifier.weight(1f))
                Surface(
                    color = when(just.estado) {
                        "Aprobado" -> SuccessModern.copy(alpha = 0.1f)
                        "Rechazado" -> ErrorModern.copy(alpha = 0.1f)
                        else -> WarningModern.copy(alpha = 0.1f)
                    },
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Text(
                        just.estado, 
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                        color = when(just.estado) {
                            "Aprobado" -> SuccessModern
                            "Rechazado" -> ErrorModern
                            else -> WarningModern
                        },
                        fontSize = 10.sp, fontWeight = FontWeight.Bold
                    )
                }
            }
            Spacer(Modifier.height(8.dp))
            Text(just.nombreTrabajador, fontWeight = FontWeight.Bold, fontSize = 16.sp)
            Text("${just.fechaInicio} ${if(just.fechaInicio != just.fechaFin) "- ${just.fechaFin}" else ""}", fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(Modifier.height(4.dp))
            Text(just.motivo, fontSize = 13.sp, maxLines = 2)
        }
    }
}

@Composable
fun RespuestaSolicitudDialog(just: JustificacionEntity, onDismiss: () -> Unit, onConfirm: (Boolean, String) -> Unit) {
    var respuesta by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Responder Solicitud", fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text("Trabajador: ${just.nombreTrabajador}", fontWeight = FontWeight.Bold, fontSize = 14.sp)
                Text("Motivo: ${just.motivo}", fontSize = 13.sp)
                if(just.evidenciaUrl != null) {
                    Text("Tiene evidencia adjunta ✓", color = SuccessModern, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                }
                HorizontalDivider()
                OutlinedTextField(
                    value = respuesta, onValueChange = { respuesta = it },
                    label = { Text("Comentario o Razón") },
                    modifier = Modifier.fillMaxWidth(), minLines = 2
                )
            }
        },
        confirmButton = {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(
                    onClick = { onConfirm(false, respuesta) },
                    modifier = Modifier.weight(1f),
                    colors = ButtonDefaults.buttonColors(containerColor = ErrorModern)
                ) {
                    Icon(Icons.Default.Close, null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("RECHAZAR", fontSize = 11.sp)
                }
                Button(
                    onClick = { onConfirm(true, respuesta) },
                    modifier = Modifier.weight(1f),
                    colors = ButtonDefaults.buttonColors(containerColor = SuccessModern)
                ) {
                    Icon(Icons.Default.Check, null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("APROBAR", fontSize = 11.sp)
                }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, modifier = Modifier.fillMaxWidth()) { Text("CANCELAR", textAlign = TextAlign.Center) }
        }
    )
}
