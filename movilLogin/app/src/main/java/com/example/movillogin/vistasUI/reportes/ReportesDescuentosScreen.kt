package com.example.movillogin.vistasUI.reportes

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.TabRowDefaults.tabIndicatorOffset
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.movillogin.data.local.entity.AsistenciaEntity
import com.example.movillogin.ui.theme.*
import com.example.movillogin.viewmodel.ReportesViewModel
import java.text.SimpleDateFormat
import java.util.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReportesDescuentosScreen(
    onBack: () -> Unit,
    viewModel: ReportesViewModel = viewModel()
) {
    val stats by viewModel.estadisticas.collectAsState()
    val asistencias by viewModel.asistenciasMes.collectAsState()
    val fechaSeleccionada by viewModel.fechaSeleccionada.collectAsState()
    
    var selectedTab by remember { mutableIntStateOf(1) }
    var searchQuery by remember { mutableStateOf("") }
    var showDatePicker by remember { mutableStateOf(false) }
    var currentMonthYear by remember { 
        mutableStateOf(SimpleDateFormat("MM/yyyy", Locale.getDefault()).format(Date()))
    }
    var selectedWorkerIncidencias by remember { mutableStateOf<List<AsistenciaEntity>?>(null) }
    
    val totalHoursResult = remember(asistencias) {
        var totalMillis = 0L
        val sdf = SimpleDateFormat("HH:mm:ss", Locale.getDefault())
        asistencias.groupBy { it.usuarioId to it.fecha }.forEach { (_, records) ->
            val entrada = records.find { it.tipo == "Entrada" }
            val salida = records.find { it.tipo == "Salida" }
            if (entrada != null && salida != null) {
                try {
                    val d1 = sdf.parse(entrada.hora)
                    val d2 = sdf.parse(salida.hora)
                    if (d1 != null && d2 != null) totalMillis += (d2.time - d1.time)
                } catch (e: Exception) {}
            }
            records.filter { it.tipo == "Manual" && it.horaSalida != null }.forEach { m ->
                try {
                    val d1 = sdf.parse(m.hora); val d2 = sdf.parse(m.horaSalida!!)
                    if (d1 != null && d2 != null) totalMillis += (d2.time - d1.time)
                } catch (e: Exception) {}
            }
        }
        val h = totalMillis / (1000 * 60 * 60)
        val m = (totalMillis / (1000 * 60)) % 60
        "${h}h ${m}m"
    }

    val incidencias = asistencias.filter { it.estado == "Tardanza" || it.estado == "Falta" }
    val totalTardanzas = incidencias.count { it.estado == "Tardanza" }
    val totalFaltas = incidencias.count { it.estado == "Falta" }
    val totalDescuento = (totalTardanzas * 5) + (totalFaltas * 35)

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Horas y Descuentos", fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Atrás")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background,
                    titleContentColor = MaterialTheme.colorScheme.onBackground
                )
            )
        },
        containerColor = MaterialTheme.colorScheme.background
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(horizontal = 16.dp)
        ) {
            Surface(
                modifier = Modifier.fillMaxWidth().shadow(8.dp, RoundedCornerShape(24.dp)),
                color = MaterialTheme.colorScheme.surface,
                shape = RoundedCornerShape(24.dp),
                border = androidx.compose.foundation.BorderStroke(1.dp, PrimaryModern.copy(alpha = 0.1f))
            ) {
                Column(modifier = Modifier.padding(20.dp)) {
                    Text("RESUMEN MENSUAL", color = PrimaryModern, fontSize = 12.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
                    Spacer(modifier = Modifier.height(16.dp))
                    
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        DescuentoStatItem("Horas Trab.", totalHoursResult, Icons.Default.Timer, PrimaryModern)
                        DescuentoStatItem("Incidencias", "${incidencias.size}", Icons.Default.Warning, WarningModern)
                        DescuentoStatItem("Descuentos", "S/ $totalDescuento", Icons.Default.MoneyOff, ErrorModern)
                    }
                }
            }

            Spacer(modifier = Modifier.height(24.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = { Text("Buscar trabajador...", fontSize = 14.sp) },
                    modifier = Modifier.weight(1f).shadow(2.dp, RoundedCornerShape(12.dp)),
                    shape = RoundedCornerShape(12.dp),
                    leadingIcon = { Icon(Icons.Default.Search, null, tint = PrimaryModern) },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = MaterialTheme.colorScheme.surface,
                        unfocusedContainerColor = MaterialTheme.colorScheme.surface,
                        focusedBorderColor = PrimaryModern,
                        unfocusedBorderColor = PrimaryModern.copy(alpha = 0.1f)
                    )
                )
                
                IconButton(
                    onClick = { showDatePicker = true },
                    modifier = Modifier
                        .size(52.dp)
                        .background(
                            if (fechaSeleccionada != null) PrimaryModern else MaterialTheme.colorScheme.surface,
                            RoundedCornerShape(12.dp)
                        )
                        .shadow(2.dp, RoundedCornerShape(12.dp)),
                ) {
                    Icon(
                        Icons.Default.CalendarMonth, 
                        null, 
                        tint = if (fechaSeleccionada != null) Color.White else PrimaryModern
                    )
                }
                
                if (fechaSeleccionada != null) {
                    IconButton(onClick = { viewModel.cambiarFecha(null) }) {
                        Icon(Icons.Default.Close, null, tint = ErrorModern)
                    }
                }
            }

            if (showDatePicker) {
                ReportesCalendarDialog(
                    initialMonthYear = currentMonthYear,
                    onDismiss = { showDatePicker = false },
                    onDateSelected = { 
                        viewModel.cambiarFecha(it)
                        showDatePicker = false
                    },
                    onMonthYearChange = { currentMonthYear = it }
                )
            }

            Spacer(modifier = Modifier.height(16.dp))

            TabRow(
                selectedTabIndex = selectedTab,
                containerColor = Color.Transparent,
                contentColor = PrimaryModern,
                indicator = { tabPositions ->
                    TabRowDefaults.SecondaryIndicator(
                        Modifier.tabIndicatorOffset(tabPositions[selectedTab]),
                        color = PrimaryModern
                    )
                },
                divider = {}
            ) {
                Tab(
                    selected = selectedTab == 0,
                    onClick = { selectedTab = 0 },
                    text = { Text("General", fontWeight = FontWeight.Bold) }
                )
                Tab(
                    selected = selectedTab == 1,
                    onClick = { selectedTab = 1 },
                    text = { Text("Por Trabajador", fontWeight = FontWeight.Bold) }
                )
            }

            Spacer(modifier = Modifier.height(16.dp))

            if (selectedTab == 0) {
                val incidenciasFiltradas = incidencias.filter { 
                    it.nombreTrabajador.contains(searchQuery, ignoreCase = true) 
                }

                if (incidenciasFiltradas.isEmpty()) {
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Text("No hay coincidencias", color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                } else {
                    LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxSize()) {
                        items(incidenciasFiltradas) { asistencia ->
                            val monto = if (asistencia.estado == "Falta") "S/ 35.00" else "S/ 5.00*"
                            val color = if (asistencia.estado == "Falta") ErrorModern else WarningModern
                            
                            DetailItem(
                                workerName = asistencia.nombreTrabajador,
                                reason = asistencia.estado,
                                date = "${asistencia.fecha} • ${asistencia.hora}",
                                amount = "- $monto",
                                color = color
                            )
                        }
                    }
                }
            } else {
                val resumenPorUsuario = incidencias
                    .filter { it.nombreTrabajador.contains(searchQuery, ignoreCase = true) }
                    .groupBy { it.usuarioId }
                
                if (resumenPorUsuario.isEmpty()) {
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Text("Sin resultados", color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                } else {
                    LazyColumn(verticalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxSize()) {
                        items(resumenPorUsuario.keys.toList()) { userId ->
                            val registros = resumenPorUsuario[userId] ?: emptyList()
                            val nombre = registros.firstOrNull()?.nombreTrabajador ?: "Usuario"
                            val tardanzas = registros.count { it.estado == "Tardanza" }
                            val faltas = registros.count { it.estado == "Falta" }
                            val totalSoles = (tardanzas * 5) + (faltas * 35)
                            
                            val workerHours = remember(registros) {
                                var m = 0L
                                val sdf = SimpleDateFormat("HH:mm:ss", Locale.getDefault())
                                asistencias.filter { it.usuarioId == userId }.groupBy { it.fecha }.forEach { (_, dayRecs) ->
                                    val ent = dayRecs.find { it.tipo == "Entrada" }
                                    val sal = dayRecs.find { it.tipo == "Salida" }
                                    if (ent != null && sal != null) {
                                        try {
                                            val d1 = sdf.parse(ent.hora); val d2 = sdf.parse(sal.hora)
                                            if (d1 != null && d2 != null) m += (d2.time - d1.time)
                                        } catch (e: Exception) {}
                                    }
                                }
                                val h = m / (1000 * 60 * 60)
                                val min = (m / (1000 * 60)) % 60
                                "${h}h ${min}m"
                            }

                            Box(modifier = Modifier.clickable { selectedWorkerIncidencias = registros }) {
                                WorkerSummaryItem(
                                    name = nombre,
                                    tardanzas = tardanzas,
                                    faltas = faltas,
                                    totalAmount = totalSoles,
                                    hours = workerHours
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    selectedWorkerIncidencias?.let { lista ->
        AlertDialog(
            onDismissRequest = { selectedWorkerIncidencias = null },
            title = { 
                Text(
                    lista.firstOrNull()?.nombreTrabajador ?: "Detalle", 
                    fontWeight = FontWeight.ExtraBold,
                    color = PrimaryModern
                ) 
            },
            text = {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Text("Historial detallado de este periodo:", fontSize = 12.sp, modifier = Modifier.padding(bottom = 12.dp))
                    LazyColumn(modifier = Modifier.heightIn(max = 300.dp)) {
                        items(lista) { item ->
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column {
                                    Text(item.fecha, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                                    Text("${item.tipo}: ${item.hora}", fontSize = 11.sp, color = Color.Gray)
                                }
                                Text(
                                    item.estado, 
                                    color = if(item.estado == "Falta") ErrorModern else WarningModern,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 13.sp
                                )
                            }
                            HorizontalDivider(color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.05f))
                        }
                    }
                }
            },
            confirmButton = {
                Button(onClick = { selectedWorkerIncidencias = null }) { Text("CERRAR") }
            },
            containerColor = MaterialTheme.colorScheme.surface,
            shape = RoundedCornerShape(24.dp)
        )
    }
}

@Composable
fun WorkerSummaryItem(name: String, tardanzas: Int, faltas: Int, totalAmount: Int, hours: String) {
    Surface(
        modifier = Modifier.fillMaxWidth().shadow(4.dp, RoundedCornerShape(20.dp)),
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(20.dp),
        border = androidx.compose.foundation.BorderStroke(1.dp, PrimaryModern.copy(alpha = 0.1f))
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(44.dp).background(PrimaryModern.copy(alpha = 0.1f), CircleShape), contentAlignment = Alignment.Center) {
                    Text(name.take(1).uppercase(), color = PrimaryModern, fontWeight = FontWeight.Bold, fontSize = 18.sp)
                }
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text(name, color = MaterialTheme.colorScheme.onSurface, fontWeight = FontWeight.ExtraBold, fontSize = 16.sp)
                    Text("Horas trabajadas: $hours", color = PrimaryModern, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                }
                Text("S/ $totalAmount", color = ErrorModern, fontWeight = FontWeight.ExtraBold, fontSize = 18.sp)
            }
            
            Spacer(Modifier.height(16.dp))
            HorizontalDivider(color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.05f))
            Spacer(Modifier.height(12.dp))
            
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                SummaryDetailSmall("Tardanzas", "$tardanzas", WarningModern)
                SummaryDetailSmall("Faltas", "$faltas", ErrorModern)
                SummaryDetailSmall("Monto Desc.", "S/ $totalAmount", Color.Gray)
            }
        }
    }
}

@Composable
fun SummaryDetailSmall(label: String, value: String, color: Color) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(value, color = color, fontWeight = FontWeight.ExtraBold, fontSize = 15.sp)
        Text(label, color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 10.sp, fontWeight = FontWeight.Medium)
    }
}

@Composable
fun DescuentoStatItem(label: String, value: String, icon: ImageVector, color: Color) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Icon(icon, null, tint = color, modifier = Modifier.size(24.dp))
        Text(value, color = MaterialTheme.colorScheme.onSurface, fontSize = 18.sp, fontWeight = FontWeight.ExtraBold)
        Text(label, color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 10.sp)
    }
}

@Composable
fun DetailItem(workerName: String, reason: String, date: String, amount: String, color: Color) {
    Surface(
        modifier = Modifier.fillMaxWidth().shadow(2.dp, RoundedCornerShape(16.dp)),
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(16.dp),
        border = androidx.compose.foundation.BorderStroke(1.dp, color.copy(alpha = 0.1f))
    ) {
        Row(modifier = Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(40.dp).background(color.copy(alpha = 0.1f), CircleShape), contentAlignment = Alignment.Center) {
                Text(workerName.take(1).uppercase(), color = color, fontWeight = FontWeight.Bold)
            }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(workerName, color = MaterialTheme.colorScheme.onSurface, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                Text("$reason - $date", color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 12.sp)
            }
            Text(amount, color = color, fontWeight = FontWeight.ExtraBold, fontSize = 14.sp)
        }
    }
}

@Composable
private fun ReportesCalendarDialog(
    initialMonthYear: String,
    onDismiss: () -> Unit,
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
    
    var showMonthMenu by remember { mutableStateOf(false) }
    var showYearMenu by remember { mutableStateOf(false) }
    
    val meses = listOf(
        "Enero", "Febrero", "Marzo", "Abril", "Mayo", "Junio",
        "Julio", "Agosto", "Septiembre", "Octubre", "Noviembre", "Diciembre"
    )

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(28.dp),
            color = Color(0xFFFDE7E9),
            modifier = Modifier.width(340.dp)
        ) {
            Column(
                modifier = Modifier.padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    "SELECCIONAR DÍA",
                    color = Color(0xFFC2185B),
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 14.sp,
                    letterSpacing = 1.sp
                )
                
                Spacer(modifier = Modifier.height(24.dp))
                
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = {
                        cal.add(Calendar.MONTH, -1)
                        currentMY = sdf.format(cal.time)
                        onMonthYearChange(currentMY)
                    }) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Anterior", tint = Color(0xFF421D25))
                    }
                    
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
                                    fontSize = 18.sp,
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
                                    fontSize = 18.sp,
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
                    }) {
                        Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = "Siguiente", tint = Color(0xFF421D25))
                    }
                }
                
                Spacer(modifier = Modifier.height(20.dp))
                
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceAround) {
                    listOf("L", "M", "M", "J", "V", "S", "D").forEach { d ->
                        Text(d, color = Color(0xFFC2185B), fontWeight = FontWeight.Bold, fontSize = 13.sp, modifier = Modifier.weight(1f), textAlign = TextAlign.Center)
                    }
                }
                
                Spacer(modifier = Modifier.height(12.dp))
                
                val firstDayOfMonth = cal.clone() as Calendar
                firstDayOfMonth.set(Calendar.DAY_OF_MONTH, 1)
                val maxDay = cal.getActualMaximum(Calendar.DAY_OF_MONTH)
                val dayOfWeekOffset = (firstDayOfMonth.get(Calendar.DAY_OF_WEEK) + 5) % 7
                
                val totalCells = ((dayOfWeekOffset + maxDay + 6) / 7) * 7
                LazyVerticalGrid(
                    columns = GridCells.Fixed(7),
                    modifier = Modifier.height(200.dp)
                ) {
                    items(totalCells) { index ->
                        val dayNumber = index - dayOfWeekOffset + 1
                        if (dayNumber in 1..maxDay) {
                            val dateStr = String.format(Locale.getDefault(), "%02d/%s", dayNumber, currentMY)
                            Box(
                                modifier = Modifier
                                    .aspectRatio(1f)
                                    .padding(4.dp)
                                    .clip(CircleShape)
                                    .clickable { onDateSelected(dateStr) },
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = dayNumber.toString(),
                                    color = Color(0xFF421D25),
                                    fontWeight = FontWeight.Medium,
                                    fontSize = 14.sp
                                )
                            }
                        } else {
                            Spacer(modifier = Modifier.weight(1f))
                        }
                    }
                }
                
                Spacer(modifier = Modifier.height(24.dp))
                
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceAround) {
                    CalendarLegend(SuccessModern, "Puntual")
                    CalendarLegend(WarningModern, "Tardanza")
                    CalendarLegend(ErrorModern, "Falta")
                }
                
                Spacer(modifier = Modifier.height(32.dp))
                
                Text(
                    "CERRAR",
                    color = Color(0xFFC2185B),
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 16.sp,
                    modifier = Modifier
                        .align(Alignment.End)
                        .clickable { onDismiss() }
                        .padding(8.dp)
                )
            }
        }
    }
}

@Composable
private fun CalendarLegend(color: Color, text: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(6.dp).background(color, CircleShape))
        Spacer(Modifier.width(6.dp))
        Text(text, color = Color(0xFF421D25), fontSize = 10.sp, fontWeight = FontWeight.Bold)
    }
}
