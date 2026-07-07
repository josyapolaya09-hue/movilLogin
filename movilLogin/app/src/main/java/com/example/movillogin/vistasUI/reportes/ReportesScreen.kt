package com.example.movillogin.vistasUI.reportes

import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.pdf.PdfDocument
import android.os.Environment
import android.widget.Toast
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
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.movillogin.ui.theme.*
import com.example.movillogin.viewmodel.ReportesViewModel
import com.example.movillogin.data.local.entity.UsuarioEntity
import com.example.movillogin.data.local.entity.AsistenciaEntity
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.*

import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReportesScreen(
    viewModel: ReportesViewModel = viewModel(),
    onBackToHome: () -> Unit = {}
) {
    val stats by viewModel.estadisticas.collectAsState()
    val asistenciasSemanaDetalle by viewModel.asistenciasSemanaDetalle.collectAsState()
    val asistenciasMes by viewModel.asistenciasMes.collectAsState()
    val mesSeleccionado by viewModel.mesSeleccionado.collectAsState()
    val fechaSeleccionada by viewModel.fechaSeleccionada.collectAsState()
    val trabajadores by viewModel.usuarios.collectAsState()
    val trabajadorSeleccionado by viewModel.trabajadorSeleccionado.collectAsState()
    
    val context = LocalContext.current
    var showCustomCalendar by remember { mutableStateOf(false) }
    var showWorkerPicker by remember { mutableStateOf(false) }
    val scrollState = rememberScrollState()
    
    val mesesNombres = listOf(
        "Enero", "Febrero", "Marzo", "Abril", "Mayo", "Junio",
        "Julio", "Agosto", "Septiembre", "Octubre", "Noviembre", "Diciembre"
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .verticalScroll(scrollState)
            .padding(16.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(
                    "Análisis de Rendimiento",
                    color = MaterialTheme.colorScheme.onBackground,
                    fontSize = 24.sp,
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = 0.5.sp
                )
                Text(
                    "Estadísticas detalladas de asistencia mensual",
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontSize = 13.sp
                )
            }
            IconButton(onClick = onBackToHome) {
                Icon(Icons.Default.Home, "Inicio", tint = PrimaryModern)
            }
        }

        Spacer(modifier = Modifier.height(24.dp))

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            // Selector de Periodo (Calendario con Dropdown)
            Surface(
                modifier = Modifier.weight(1f),
                onClick = { showCustomCalendar = true },
                color = MaterialTheme.colorScheme.surface,
                shape = RoundedCornerShape(16.dp),
                border = androidx.compose.foundation.BorderStroke(1.dp, PrimaryModern.copy(alpha = 0.1f))
            ) {
                Row(
                    modifier = Modifier.padding(12.dp).fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    val partes = mesSeleccionado.split("/")
                    val mesNum = partes.getOrNull(0)?.toIntOrNull() ?: 1
                    val anioVal = partes.getOrNull(1) ?: ""
                    val mesLabel = mesesNombres.getOrNull(mesNum - 1) ?: "Mes"
                    
                    Column {
                        Text("PERIODO", color = PrimaryModern, fontSize = 8.sp, fontWeight = FontWeight.Bold)
                        Text("$mesLabel $anioVal", color = MaterialTheme.colorScheme.onSurface, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                    }
                    Icon(Icons.Default.CalendarMonth, null, tint = PrimaryModern, modifier = Modifier.size(16.dp))
                }
            }

            // Selector de Trabajador
            Surface(
                modifier = Modifier.weight(1f),
                onClick = { showWorkerPicker = true },
                color = MaterialTheme.colorScheme.surface,
                shape = RoundedCornerShape(16.dp),
                border = androidx.compose.foundation.BorderStroke(1.dp, PrimaryModern.copy(alpha = 0.1f))
            ) {
                Row(
                    modifier = Modifier.padding(12.dp).fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text("TRABAJADOR", color = PrimaryModern, fontSize = 8.sp, fontWeight = FontWeight.Bold)
                        Text(
                            text = trabajadorSeleccionado?.nombreCompleto?.split(" ")?.get(0) ?: "Todos",
                            color = MaterialTheme.colorScheme.onSurface,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1
                        )
                    }
                    Icon(Icons.Default.ArrowDropDown, null, tint = PrimaryModern, modifier = Modifier.size(16.dp))
                }
                
                DropdownMenu(
                    expanded = showWorkerPicker,
                    onDismissRequest = { showWorkerPicker = false },
                    modifier = Modifier.background(MaterialTheme.colorScheme.surface)
                ) {
                    DropdownMenuItem(
                        text = { Text("Todos los trabajadores", color = MaterialTheme.colorScheme.onSurface) },
                        onClick = {
                            viewModel.cambiarTrabajador(null)
                            showWorkerPicker = false
                        }
                    )
                    trabajadores.forEach { user ->
                        DropdownMenuItem(
                            text = { Text(user.nombreCompleto, color = MaterialTheme.colorScheme.onSurface) },
                            onClick = {
                                viewModel.cambiarTrabajador(user)
                                showWorkerPicker = false
                            }
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        // Selector de Día Estilo Calendario
        Surface(
            modifier = Modifier.fillMaxWidth(),
            onClick = { showCustomCalendar = true },
            color = if (fechaSeleccionada != null) PrimaryModern.copy(alpha = 0.05f) else MaterialTheme.colorScheme.surface,
            shape = RoundedCornerShape(16.dp),
            border = androidx.compose.foundation.BorderStroke(1.dp, if (fechaSeleccionada != null) PrimaryModern else PrimaryModern.copy(alpha = 0.1f))
        ) {
            Row(
                modifier = Modifier.padding(12.dp).fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text("SELECCIONAR DÍA", color = PrimaryModern, fontSize = 8.sp, fontWeight = FontWeight.Bold)
                    Text(
                        text = if (fechaSeleccionada != null) "Día: $fechaSeleccionada" else "Ver todo el mes",
                        color = if (fechaSeleccionada != null) PrimaryModern else MaterialTheme.colorScheme.onSurface,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
                if (fechaSeleccionada != null) {
                    IconButton(onClick = { viewModel.cambiarFecha(null) }, modifier = Modifier.size(24.dp)) {
                        Icon(Icons.Default.Close, null, tint = PrimaryModern)
                    }
                } else {
                    Icon(Icons.Default.DateRange, null, tint = PrimaryModern, modifier = Modifier.size(16.dp))
                }
            }
        }

        if (showCustomCalendar) {
            CustomCalendarDialog(
                initialMonthYear = mesSeleccionado,
                onDismiss = { showCustomCalendar = false },
                onDateSelected = { 
                    viewModel.cambiarFecha(it)
                    showCustomCalendar = false
                },
                onMonthYearChange = { 
                    viewModel.cambiarMes(it)
                }
            )
        }

        Spacer(modifier = Modifier.height(24.dp))

        // Grid de Estadísticas
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                ModernReportStatCard(Modifier.weight(1f), stats["trabajadores"].toString(), if (trabajadorSeleccionado == null) "Personal" else "Perfil", PrimaryModern)
                ModernReportStatCard(Modifier.weight(1f), stats["asistencias"].toString(), "Asistió", SuccessModern)
            }
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                ModernReportStatCard(Modifier.weight(1f), stats["tardanzas"].toString(), "Tardanzas", WarningModern)
                ModernReportStatCard(Modifier.weight(1f), stats["ausencias"].toString(), "Faltas", ErrorModern)
            }
        }

        Spacer(modifier = Modifier.height(32.dp))
        Text("Tendencia de Asistencia (Lun - Vie)", color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 12.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
        Spacer(modifier = Modifier.height(16.dp))

        // Gráfico de Barras con Colores Dinámicos (Asistió, Tardanza, Falta)
        
        Surface(
            modifier = Modifier.fillMaxWidth().height(220.dp),
            color = MaterialTheme.colorScheme.surface,
            shape = RoundedCornerShape(20.dp),
            border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.onSurface.copy(alpha = 0.03f))
        ) {
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 12.dp, vertical = 24.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Bottom
            ) {
                val dias = listOf("L", "M", "M", "J", "V", "S", "D")
                
                // Encontrar el máximo total diario para escalar
                val maxVal = asistenciasSemanaDetalle.maxOf { it.first + it.second + it.third }.coerceAtLeast(1)
                
                asistenciasSemanaDetalle.forEachIndexed { index, (asis, tard, falta) ->
                    val total = asis + tard + falta
                    
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.weight(1f).fillMaxHeight()
                    ) {
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .width(22.dp), 
                            contentAlignment = Alignment.BottomCenter
                        ) {
                            if (total > 0) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .fillMaxHeight(total.toFloat() / maxVal)
                                        .clip(RoundedCornerShape(topStart = 4.dp, topEnd = 4.dp))
                                ) {
                                    if (falta > 0) Box(modifier = Modifier.fillMaxWidth().weight(falta.toFloat()).background(ErrorModern))
                                    if (tard > 0) Box(modifier = Modifier.fillMaxWidth().weight(tard.toFloat()).background(WarningModern))
                                    if (asis > 0) Box(modifier = Modifier.fillMaxWidth().weight(asis.toFloat()).background(SuccessModern))
                                }
                            } else {
                                Box(modifier = Modifier.fillMaxWidth(0.15f).fillMaxHeight().background(Color.Gray.copy(alpha = 0.03f)))
                            }
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = if (index < dias.size) dias[index] else "?",
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.ExtraBold
                        )
                    }
                }
            }
        }
        
        Spacer(modifier = Modifier.height(12.dp))
        // Leyenda del gráfico
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center) {
            MiniLegend(SuccessModern, "Asistió")
            Spacer(modifier = Modifier.width(16.dp))
            MiniLegend(WarningModern, "Tardanza")
            Spacer(modifier = Modifier.width(16.dp))
            MiniLegend(ErrorModern, "Falta")
        }

        Spacer(modifier = Modifier.weight(1f))

        val workerName = trabajadorSeleccionado?.nombreCompleto?.split(" ")?.get(0) ?: ""
        val buttonLabel = when {
            fechaSeleccionada != null && trabajadorSeleccionado != null -> "EXPORTAR DÍA: $workerName (PDF)"
            fechaSeleccionada != null -> "EXPORTAR REPORTE DEL DÍA (PDF)"
            trabajadorSeleccionado != null -> "EXPORTAR MES: $workerName (PDF)"
            else -> "EXPORTAR REPORTE MENSUAL (PDF)"
        }

        Button(
            onClick = { 
                exportarReportePDF(
                    context = context, 
                    mes = mesSeleccionado, 
                    fecha = fechaSeleccionada,
                    trabajador = trabajadorSeleccionado,
                    stats = stats, 
                    detalles = asistenciasMes
                ) 
            },
            modifier = Modifier.fillMaxWidth().height(58.dp).shadow(8.dp, RoundedCornerShape(18.dp)),
            shape = RoundedCornerShape(18.dp),
            colors = ButtonDefaults.buttonColors(containerColor = PrimaryModern, contentColor = Color.White),
            border = androidx.compose.foundation.BorderStroke(1.dp, Color.White.copy(alpha = 0.1f))
        ) {
            Text(buttonLabel, fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
        }
    }
}

@Composable
fun MiniLegend(color: Color, text: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(8.dp).background(color, CircleShape))
        Spacer(Modifier.width(6.dp))
        Text(text, color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 10.sp, fontWeight = FontWeight.Bold)
    }
}

@Composable
fun ModernReportStatCard(modifier: Modifier, value: String, label: String, accent: Color) {
    Surface(
        modifier = modifier.shadow(4.dp, RoundedCornerShape(18.dp)),
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(18.dp),
        border = androidx.compose.foundation.BorderStroke(1.dp, accent.copy(alpha = 0.15f))
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(value, color = MaterialTheme.colorScheme.onSurface, fontSize = 26.sp, fontWeight = FontWeight.ExtraBold)
            Text(label, color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 11.sp, fontWeight = FontWeight.Bold, letterSpacing = 0.5.sp)
        }
    }
}

@Composable
fun CustomCalendarDialog(
    initialMonthYear: String, // "MM/yyyy"
    onDismiss: () -> Unit,
    onDateSelected: (String) -> Unit,
    onMonthYearChange: (String) -> Unit
) {
    var currentMonthYear by remember { mutableStateOf(initialMonthYear) }
    val sdf = SimpleDateFormat("MM/yyyy", Locale.getDefault())
    val cal = Calendar.getInstance().apply {
        time = try { sdf.parse(currentMonthYear) ?: Date() } catch(e: Exception) { Date() }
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
                        currentMonthYear = sdf.format(cal.time)
                        onMonthYearChange(currentMonthYear)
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
                                    fontSize = 19.sp,
                                    color = Color(0xFF421D25)
                                )
                                Icon(Icons.Default.ArrowDropDown, null, tint = Color(0xFF421D25), modifier = Modifier.size(20.dp))
                            }
                            DropdownMenu(expanded = showMonthMenu, onDismissRequest = { showMonthMenu = false }) {
                                meses.forEachIndexed { index, name ->
                                    DropdownMenuItem(
                                        text = { Text(name) },
                                        onClick = {
                                            cal.set(Calendar.MONTH, index)
                                            currentMonthYear = sdf.format(cal.time)
                                            onMonthYearChange(currentMonthYear)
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
                                    fontSize = 19.sp,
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
                                // Rango muy amplio de años
                                for (y in (2000..2100)) {
                                    DropdownMenuItem(
                                        text = { Text(y.toString()) },
                                        onClick = {
                                            cal.set(Calendar.YEAR, y)
                                            currentMonthYear = sdf.format(cal.time)
                                            onMonthYearChange(currentMonthYear)
                                            showYearMenu = false
                                        }
                                    )
                                }
                            }
                        }
                    }
                    
                    IconButton(onClick = {
                        cal.add(Calendar.MONTH, 1)
                        currentMonthYear = sdf.format(cal.time)
                        onMonthYearChange(currentMonthYear)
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
                            val dateStr = String.format(Locale.getDefault(), "%02d/%s", dayNumber, currentMonthYear)
                            Box(
                                modifier = Modifier
                                    .aspectRatio(1f)
                                    .padding(4.dp)
                                    .clip(CircleShape)
                                    .clickable { 
                                        onDateSelected(dateStr) 
                                    },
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
                            Spacer(modifier = Modifier.size(40.dp))
                        }
                    }
                }
                
                Spacer(modifier = Modifier.height(24.dp))
                
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceAround) {
                    CalendarLegendItem(SuccessModern, "Puntual")
                    CalendarLegendItem(WarningModern, "Tardanza")
                    CalendarLegendItem(ErrorModern, "Falta")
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
fun CalendarLegendItem(color: Color, text: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(6.dp).background(color, CircleShape))
        Spacer(Modifier.width(6.dp))
        Text(text, color = Color(0xFF421D25), fontSize = 10.sp, fontWeight = FontWeight.Bold)
    }
}

fun exportarReportePDF(
    context: Context, 
    mes: String, 
    fecha: String?,
    trabajador: UsuarioEntity?,
    stats: Map<String, Int>, 
    detalles: List<AsistenciaEntity>
) {
    val pdfDocument = PdfDocument()
    val pageInfo = PdfDocument.PageInfo.Builder(595, 842, 1).create()
    val page = pdfDocument.startPage(pageInfo)
    val canvas: Canvas = page.canvas
    val paint = Paint()

    // Encabezado
    paint.textSize = 24f
    paint.isFakeBoldText = true
    canvas.drawText("REPORTE DE ASISTENCIA RINS", 50f, 60f, paint)
    
    paint.textSize = 14f
    paint.isFakeBoldText = false
    var currentY = 90f
    
    canvas.drawText("Periodo: $mes", 50f, currentY, paint); currentY += 20f
    if (fecha != null) {
        canvas.drawText("Fecha Específica: $fecha", 50f, currentY, paint); currentY += 20f
    }
    if (trabajador != null) {
        canvas.drawText("Trabajador: ${trabajador.nombreCompleto}", 50f, currentY, paint); currentY += 20f
    }
    canvas.drawText("Generado el: ${SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.getDefault()).format(Date())}", 50f, currentY, paint)
    
    currentY += 40f
    paint.textSize = 18f
    paint.isFakeBoldText = true
    canvas.drawText("Resumen de Descuentos e Incidencias", 50f, currentY, paint)

    currentY += 30f
    paint.textSize = 14f
    paint.isFakeBoldText = false
    
    val tardanzas = stats["tardanzas"] ?: 0
    val faltas = stats["ausencias"] ?: 0
    val descTardanza = tardanzas * 5
    val descFalta = faltas * 35
    val descTotal = descTardanza + descFalta

    canvas.drawText("- Tardanzas: $tardanzas (S/ $descTardanza.00)", 70f, currentY, paint); currentY += 20f
    canvas.drawText("- Faltas: $faltas (S/ $descFalta.00)", 70f, currentY, paint); currentY += 20f
    paint.isFakeBoldText = true
    canvas.drawText("- TOTAL DESCUENTOS: S/ $descTotal.00", 70f, currentY, paint); currentY += 30f
    
    paint.isFakeBoldText = false
    paint.textSize = 12f
    canvas.drawText("Nota: S/ 5.00 por tardanza y S/ 35.00 por falta.", 70f, currentY, paint); currentY += 40f

    paint.textSize = 18f
    paint.isFakeBoldText = true
    canvas.drawText("Estadísticas Generales", 50f, currentY, paint)

    currentY += 30f
    paint.textSize = 14f
    paint.isFakeBoldText = false
    canvas.drawText("- Personal Evaluado: ${stats["trabajadores"]}", 70f, currentY, paint); currentY += 20f
    canvas.drawText("- Marcas Registradas: ${stats["asistencias"]}", 70f, currentY, paint)

    // Lista de marcas si es reporte diario o de trabajador
    if (detalles.isNotEmpty()) {
        currentY += 50f
        paint.textSize = 16f
        paint.isFakeBoldText = true
        canvas.drawText("Detalle de Registros", 50f, currentY, paint)
        
        currentY += 25f
        paint.textSize = 10f
        canvas.drawText("FECHA", 50f, currentY, paint)
        canvas.drawText("TRABAJADOR", 140f, currentY, paint)
        canvas.drawText("TIPO", 340f, currentY, paint)
        canvas.drawText("HORA", 410f, currentY, paint)
        canvas.drawText("ESTADO", 480f, currentY, paint)
        
        currentY += 10f
        canvas.drawLine(50f, currentY, 550f, currentY, paint)
        
        currentY += 20f
        paint.isFakeBoldText = false
        // Mostrar solo los primeros 25 registros para que quepan en una hoja
        detalles.sortedByDescending { it.fecha }.take(25).forEach { item ->
            if (currentY < 800f) {
                canvas.drawText(item.fecha, 50f, currentY, paint)
                canvas.drawText(item.nombreTrabajador.take(25), 140f, currentY, paint)
                canvas.drawText(item.tipo, 340f, currentY, paint)
                canvas.drawText(item.hora, 410f, currentY, paint)
                canvas.drawText(item.estado, 480f, currentY, paint)
                currentY += 20f
            }
        }
    }

    pdfDocument.finishPage(page)

    val downloadsDir = Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS)
    val prefix = if (fecha != null) "Dia_${fecha.replace("/", "_")}" else "Mes_${mes.replace("/", "_")}"
    val workerSuffix = if (trabajador != null) "_${trabajador.nombreCompleto.take(10)}" else ""
    val fileName = "Reporte_RINS_${prefix}${workerSuffix}.pdf"
    val file = File(downloadsDir, fileName)

    try {
        pdfDocument.writeTo(FileOutputStream(file))
        Toast.makeText(context, "PDF guardado en Descargas", Toast.LENGTH_LONG).show()
    } catch (e: Exception) {
        Toast.makeText(context, "Error al crear PDF: ${e.message}", Toast.LENGTH_SHORT).show()
    } finally {
        pdfDocument.close()
    }
}
