package com.example.movillogin.vistasUI.admin

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.movillogin.data.local.entity.FeriadoEntity
import com.example.movillogin.ui.theme.*
import com.example.movillogin.viewmodel.AsistenciasAdminViewModel
import java.text.SimpleDateFormat
import java.util.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FeriadosAdminScreen(
    onBack: () -> Unit,
    viewModel: AsistenciasAdminViewModel = viewModel()
) {
    val feriados by viewModel.feriados.collectAsState()
    var showCalendarDialog by remember { mutableStateOf(false) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Calendario de Feriados", fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, null) }
                }
            )
        },
        floatingActionButton = {
            FloatingActionButton(onClick = { showCalendarDialog = true }, containerColor = PrimaryModern, contentColor = Color.White) {
                Icon(Icons.Default.Add, null)
            }
        },
        containerColor = MaterialTheme.colorScheme.background
    ) { padding ->
        if (feriados.isEmpty()) {
            Box(Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.Center) {
                Text("No hay feriados registrados", color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize().padding(padding).padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(feriados) { item ->
                    FeriadoItem(item) { viewModel.eliminarFeriado(item) }
                }
            }
        }
    }

    if (showCalendarDialog) {
        AdminFeriadoCalendarDialog(
            onDismiss = { showCalendarDialog = false },
            onDateSelected = { fecha ->
                // Al seleccionar fecha, abrir el mini diálogo para la descripción
            },
            onSaveFeriado = { fecha, desc ->
                viewModel.agregarFeriado(fecha, desc)
                showCalendarDialog = false
            }
        )
    }
}

@Composable
fun FeriadoItem(feriado: FeriadoEntity, onDelete: () -> Unit) {
    Surface(
        modifier = Modifier.fillMaxWidth().shadow(2.dp, RoundedCornerShape(12.dp)),
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(12.dp)
    ) {
        Row(modifier = Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(modifier = Modifier.weight(1f)) {
                Text(feriado.fecha, fontWeight = FontWeight.ExtraBold, color = PrimaryModern, fontSize = 16.sp)
                Text(feriado.descripcion, fontSize = 14.sp)
            }
            IconButton(onClick = onDelete) {
                Icon(Icons.Default.Delete, null, tint = ErrorModern)
            }
        }
    }
}

@Composable
fun AdminFeriadoCalendarDialog(
    onDismiss: () -> Unit,
    onDateSelected: (String) -> Unit,
    onSaveFeriado: (String, String) -> Unit
) {
    var currentMonth by remember { mutableStateOf(Calendar.getInstance()) }
    var selectedDateStr by remember { mutableStateOf<String?>(null) }
    var description by remember { mutableStateOf("") }
    var step by remember { mutableStateOf(1) } // 1: Calendario, 2: Descripción

    val sdf = SimpleDateFormat("MMMM yyyy", Locale("es", "ES"))
    val daysSdf = SimpleDateFormat("dd/MM/yyyy", Locale.getDefault())

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(28.dp),
            color = Color(0xFFFDE7E9),
            modifier = Modifier.width(340.dp)
        ) {
            Column(modifier = Modifier.padding(20.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Text(if(step == 1) "SELECCIONAR FECHA" else "DETALLES FERIADO", color = Color(0xFFC2185B), fontWeight = FontWeight.ExtraBold, fontSize = 14.sp)
                
                Spacer(modifier = Modifier.height(20.dp))

                if (step == 1) {
                    // Vista Calendario
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        IconButton(onClick = { val n = currentMonth.clone() as Calendar; n.add(Calendar.MONTH, -1); currentMonth = n }) { Icon(Icons.AutoMirrored.Filled.ArrowBack, null) }
                        Text(sdf.format(currentMonth.time).uppercase(), fontWeight = FontWeight.Bold)
                        IconButton(onClick = { val n = currentMonth.clone() as Calendar; n.add(Calendar.MONTH, 1); currentMonth = n }) { Icon(Icons.AutoMirrored.Filled.ArrowForward, null) }
                    }
                    
                    Spacer(modifier = Modifier.height(12.dp))
                    
                    // Grid simple de días
                    val calendar = currentMonth.clone() as Calendar
                    calendar.set(Calendar.DAY_OF_MONTH, 1)
                    val firstDay = (calendar.get(Calendar.DAY_OF_WEEK) + 5) % 7
                    val maxDays = calendar.getActualMaximum(Calendar.DAY_OF_MONTH)
                    
                    Column {
                        var day = 1
                        for (i in 0..5) {
                            Row(modifier = Modifier.fillMaxWidth()) {
                                for (j in 0..6) {
                                    val isDay = (i > 0 || j >= firstDay) && day <= maxDays
                                    if (isDay) {
                                        val d = day
                                        Box(
                                            modifier = Modifier.weight(1f).aspectRatio(1f).clip(CircleShape).clickable {
                                                val sel = currentMonth.clone() as Calendar
                                                sel.set(Calendar.DAY_OF_MONTH, d)
                                                selectedDateStr = daysSdf.format(sel.time)
                                                step = 2
                                            },
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text(d.toString())
                                        }
                                        day++
                                    } else { Spacer(modifier = Modifier.weight(1f)) }
                                }
                            }
                            if (day > maxDays) break
                        }
                    }
                } else {
                    // Vista Descripción
                    Text("Fecha: $selectedDateStr", fontWeight = FontWeight.Bold, color = PrimaryModern)
                    Spacer(modifier = Modifier.height(12.dp))
                    OutlinedTextField(
                        value = description, 
                        onValueChange = { description = it }, 
                        label = { Text("¿Qué se celebra?") },
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(modifier = Modifier.height(20.dp))
                    Button(
                        onClick = { onSaveFeriado(selectedDateStr!!, description) },
                        modifier = Modifier.fillMaxWidth(),
                        colors = ButtonDefaults.buttonColors(containerColor = PrimaryModern)
                    ) { Text("GUARDAR FERIADO") }
                }

                Spacer(modifier = Modifier.height(20.dp))
                TextButton(onClick = onDismiss, modifier = Modifier.align(Alignment.End)) { Text("CANCELAR", color = Color(0xFFC2185B)) }
            }
        }
    }
}
