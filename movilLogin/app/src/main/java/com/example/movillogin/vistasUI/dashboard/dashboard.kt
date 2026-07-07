package com.example.movillogin.vistasUI.dashboard

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ListAlt
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.movillogin.data.local.entity.AsistenciaEntity
import com.example.movillogin.ui.theme.*
import com.example.movillogin.viewmodel.DashboardViewModel

@Composable
fun DashboardContent(
    viewModel: DashboardViewModel = viewModel(),
    onNavigateToSection: (String) -> Unit
) {
    val stats by viewModel.estadisticas.collectAsState()
    val asistenciasRecientes by viewModel.asistencias.collectAsState()
    val scrollState = rememberScrollState()

    LaunchedEffect(Unit) {
        viewModel.cargarDatos()
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .verticalScroll(scrollState)
            .padding(20.dp)
    ) {
        // Cabecera con saludo dinámico
        Text(
            text = "¡Panel de Control!",
            color = MaterialTheme.colorScheme.onBackground,
            fontSize = 28.sp,
            fontWeight = FontWeight.ExtraBold
        )
        Text(
            text = "Administración Tienda RINS",
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            fontSize = 15.sp,
            letterSpacing = 0.5.sp
        )

        Spacer(modifier = Modifier.height(32.dp))

        // Tarjetas de Estadísticas Modernas
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            StatCardModern(Modifier.weight(1f).clickable { onNavigateToSection("listar") }, "Personal", stats["trabajadores"].toString(), Icons.Default.People, PrimaryModern)
            StatCardModern(Modifier.weight(1f).clickable { onNavigateToSection("asistencias") }, "Hoy", stats["asistencias"].toString(), Icons.Default.CheckCircle, SuccessModern)
            StatCardModern(Modifier.weight(1f).clickable { onNavigateToSection("reportes") }, "Tardanzas", stats["tardanzas"].toString(), Icons.Default.Warning, WarningModern)
        }

        Spacer(modifier = Modifier.height(32.dp))

        Text("Acciones Rápidas", color = MaterialTheme.colorScheme.onBackground, fontWeight = FontWeight.Bold, fontSize = 20.sp)
        Spacer(modifier = Modifier.height(16.dp))

        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            QuickActionButtonModern(Modifier.weight(1f), "Personal", Icons.Default.People, PrimaryModern) { onNavigateToSection("listar") }
            QuickActionButtonModern(Modifier.weight(1f), "Asistencias", Icons.AutoMirrored.Filled.ListAlt, SecondaryModern) { onNavigateToSection("asistencias") }
            QuickActionButtonModern(Modifier.weight(1f), "Reportes", Icons.Default.Assessment, TertiaryModern) { onNavigateToSection("reportes") }
        }

        Spacer(modifier = Modifier.height(32.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("Últimos Registros", color = MaterialTheme.colorScheme.onBackground, fontWeight = FontWeight.Bold, fontSize = 20.sp)
            TextButton(onClick = { onNavigateToSection("asistencias") }) {
                Text("Ver Todo", color = PrimaryModern, fontWeight = FontWeight.Bold)
            }
        }
        
        Spacer(modifier = Modifier.height(8.dp))

        if (asistenciasRecientes.isEmpty()) {
            EmptyStateModern()
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                asistenciasRecientes.take(4).forEach { asistencia ->
                    RecentRecordItemModern(asistencia)
                }
            }
        }
        
        Spacer(modifier = Modifier.height(24.dp))
    }
}

@Composable
fun StatCardModern(modifier: Modifier, title: String, value: String, icon: ImageVector, accentColor: Color) {
    Surface(
        modifier = modifier.shadow(4.dp, RoundedCornerShape(20.dp)),
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(20.dp),
        border = androidx.compose.foundation.BorderStroke(1.dp, accentColor.copy(alpha = 0.2f))
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            horizontalAlignment = Alignment.Start
        ) {
            Icon(icon, contentDescription = null, tint = accentColor, modifier = Modifier.size(24.dp))
            Spacer(modifier = Modifier.height(12.dp))
            Text(value, color = MaterialTheme.colorScheme.onSurface, fontSize = 24.sp, fontWeight = FontWeight.ExtraBold)
            Text(title, color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 12.sp, fontWeight = FontWeight.Medium)
        }
    }
}

@Composable
fun QuickActionButtonModern(modifier: Modifier, text: String, icon: ImageVector, color: Color, onClick: () -> Unit) {
    Surface(
        modifier = modifier.clickable { onClick() },
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(20.dp),
        border = androidx.compose.foundation.BorderStroke(1.dp, color.copy(alpha = 0.1f))
    ) {
        Column(
            modifier = Modifier.padding(vertical = 16.dp, horizontal = 4.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Box(modifier = Modifier.size(36.dp).background(color.copy(alpha = 0.1f), CircleShape), contentAlignment = Alignment.Center) {
                Icon(icon, contentDescription = null, tint = color, modifier = Modifier.size(18.dp))
            }
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = text, 
                color = MaterialTheme.colorScheme.onSurface, 
                fontSize = 11.sp, 
                fontWeight = FontWeight.Bold,
                textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                maxLines = 1
            )
        }
    }
}

@Composable
fun RecentRecordItemModern(asistencia: AsistenciaEntity) {
    val statusColor = when {
        asistencia.estado == "Falta" || asistencia.tipo == "Falta" -> ErrorModern
        asistencia.tipo == "Salida" -> Color(0xFF2196F3) // Azul para Salida
        asistencia.tipo == "Entrada" && asistencia.estado == "Tardanza" -> WarningModern
        else -> SuccessModern // Verde para Entrada puntual u otros
    }
    Surface(
        modifier = Modifier.fillMaxWidth().shadow(4.dp, RoundedCornerShape(16.dp)),
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(16.dp),
        border = androidx.compose.foundation.BorderStroke(1.dp, statusColor.copy(alpha = 0.1f))
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier.size(44.dp).background(statusColor.copy(alpha = 0.1f), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Text(asistencia.nombreTrabajador.take(1).uppercase(), color = statusColor, fontWeight = FontWeight.Bold)
            }
            Spacer(modifier = Modifier.width(16.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(asistencia.nombreTrabajador, color = MaterialTheme.colorScheme.onSurface, fontWeight = FontWeight.Bold)
                Text("${asistencia.fecha} • ${asistencia.hora}", color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 12.sp)
            }
            Surface(
                color = statusColor.copy(alpha = 0.15f),
                shape = RoundedCornerShape(8.dp)
            ) {
                Text(
                    text = asistencia.tipo,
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
fun EmptyStateModern() {
    Column(
        modifier = Modifier.fillMaxWidth().padding(40.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Icon(Icons.Default.Inbox, contentDescription = null, tint = MaterialTheme.colorScheme.surfaceVariant, modifier = Modifier.size(64.dp))
        Spacer(modifier = Modifier.height(16.dp))
        Text("No hay registros recientes", color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 14.sp)
    }
}
