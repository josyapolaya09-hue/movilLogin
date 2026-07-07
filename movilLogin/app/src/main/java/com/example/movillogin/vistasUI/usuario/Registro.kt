package com.example.movillogin.vistasUI.usuario

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.foundation.clickable
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.movillogin.ui.theme.*
import com.example.movillogin.viewmodel.RegistroState
import com.example.movillogin.viewmodel.RegistroViewModel
import com.example.movillogin.componentes.*
import java.text.SimpleDateFormat
import java.util.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RegistroScreen(
    viewModel: RegistroViewModel = viewModel(),
    onRegistroSuccess: () -> Unit
) {
    val context = LocalContext.current
    var nombreCompleto by remember { mutableStateOf("") }
    var dni by remember { mutableStateOf("") }
    var telefono by remember { mutableStateOf("") }
    var correo by remember { mutableStateOf("") }
    var cargo by remember { mutableStateOf("Pendiente") }
    var horaEntrada by remember { mutableStateOf("08:00") }
    var horaSalida by remember { mutableStateOf("17:00") }
    var turno by remember { mutableStateOf("Mañana") }

    val cargos = listOf("Vendedor", "Almacenero", "Cajero", "Gerente", "Pendiente")
    val turnos = listOf("Mañana", "Tarde", "Noche", "Pendiente")
    var expCargo by remember { mutableStateOf(false) }
    var expTurno by remember { mutableStateOf(false) }

    // Validaciones
    val isEmailValid = android.util.Patterns.EMAIL_ADDRESS.matcher(correo).matches() || correo.isEmpty()
    val isPhoneValid = telefono.length == 9 || telefono.isEmpty()
    val isDniValid = dni.length == 8

    val canRegister = nombreCompleto.isNotBlank() && 
                      isDniValid && 
                      telefono.length == 9 && 
                      correo.isNotBlank() && 
                      isEmailValid &&
                      cargo.isNotBlank()

    fun showTimePicker(currentValue: String, onTimeSelected: (String) -> Unit) {
        val parts = currentValue.split(":")
        val h = parts.getOrNull(0)?.toIntOrNull() ?: 8
        val m = parts.getOrNull(1)?.toIntOrNull() ?: 0
        android.app.TimePickerDialog(context, { _, hour, minute ->
            onTimeSelected(String.format(Locale.getDefault(), "%02d:%02d", hour, minute))
        }, h, m, false).show()
    }

    val state by viewModel.state.collectAsState()

    LaunchedEffect(state) {
        if (state is RegistroState.Success) {
            onRegistroSuccess()
            viewModel.resetState()
        }
    }

    val fieldColors = OutlinedTextFieldDefaults.colors(
        focusedTextColor = MaterialTheme.colorScheme.onSurface,
        unfocusedTextColor = MaterialTheme.colorScheme.onSurface,
        focusedContainerColor = MaterialTheme.colorScheme.surface,
        unfocusedContainerColor = MaterialTheme.colorScheme.surface,
        focusedBorderColor = PrimaryModern,
        unfocusedBorderColor = PrimaryModern.copy(alpha = 0.3f),
        focusedLabelColor = PrimaryModern,
        unfocusedLabelColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f)
    )

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Nuevo Trabajador", fontWeight = FontWeight.ExtraBold, fontSize = 20.sp, color = MaterialTheme.colorScheme.onBackground) },
                navigationIcon = {
                    IconButton(onClick = onRegistroSuccess) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, null, tint = MaterialTheme.colorScheme.onBackground)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background)
            )
        },
        containerColor = MaterialTheme.colorScheme.background
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(horizontal = 24.dp)
                .verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.Start
        ) {
            SubtitleText("Información del Empleado", modifier = Modifier.padding(bottom = 12.dp))

            ModernInputField("Nombre Completo", nombreCompleto) { nombreCompleto = it }
            
            ModernInputField("DNI (8 dígitos)", dni, keyboardType = KeyboardType.Number) {
                if (it.length <= 8) dni = it.filter { it.isDigit() }
            }
            
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Box(modifier = Modifier.weight(1f)) {
                    ModernInputField("Teléfono (9 dígitos)", telefono, keyboardType = KeyboardType.Phone) {
                        if (it.length <= 9) telefono = it.filter { it.isDigit() }
                    }
                }
                Box(modifier = Modifier.weight(1f)) {
                    ExposedDropdownMenuBox(expanded = expTurno, onExpandedChange = { expTurno = !expTurno }) {
                        OutlinedTextField(
                            value = turno, onValueChange = {}, readOnly = true, label = { Text("Turno") },
                            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expTurno) },
                            modifier = Modifier.menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable).fillMaxWidth().padding(bottom = 12.dp).shadow(2.dp, RoundedCornerShape(14.dp)),
                            colors = fieldColors,
                            shape = RoundedCornerShape(14.dp)
                        )
                        ExposedDropdownMenu(expanded = expTurno, onDismissRequest = { expTurno = false }) {
                            turnos.forEach { t -> DropdownMenuItem(text = { Text(t) }, onClick = { turno = t; expTurno = false }) }
                        }
                    }
                }
            }

            ModernInputField("Correo Electrónico", correo, keyboardType = KeyboardType.Email) { correo = it }
            if (!isEmailValid && correo.isNotEmpty()) {
                Text("Correo inválido", color = ErrorModern, fontSize = 11.sp, modifier = Modifier.padding(bottom = 8.dp))
            }

            ExposedDropdownMenuBox(expanded = expCargo, onExpandedChange = { expCargo = !expCargo }) {
                OutlinedTextField(
                    value = cargo, onValueChange = {}, readOnly = true, label = { Text("Cargo / Puesto") },
                    trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expCargo) },
                    modifier = Modifier.menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable).fillMaxWidth().padding(bottom = 12.dp).shadow(2.dp, RoundedCornerShape(14.dp)),
                    colors = fieldColors,
                    shape = RoundedCornerShape(14.dp)
                )
                ExposedDropdownMenu(expanded = expCargo, onDismissRequest = { expCargo = false }) {
                    cargos.forEach { c -> DropdownMenuItem(text = { Text(c) }, onClick = { cargo = c; expCargo = false }) }
                }
            }
            
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Box(modifier = Modifier.weight(1f).clickable { showTimePicker(horaEntrada) { horaEntrada = it } }) {
                    OutlinedTextField(
                        value = horaEntrada, onValueChange = {}, readOnly = true, label = { Text("Entrada") },
                        modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp).shadow(2.dp, RoundedCornerShape(14.dp)),
                        colors = fieldColors,
                        shape = RoundedCornerShape(14.dp),
                        enabled = false
                    )
                }
                Box(modifier = Modifier.weight(1f).clickable { showTimePicker(horaSalida) { horaSalida = it } }) {
                    OutlinedTextField(
                        value = horaSalida, onValueChange = {}, readOnly = true, label = { Text("Salida") },
                        modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp).shadow(2.dp, RoundedCornerShape(14.dp)),
                        colors = fieldColors,
                        shape = RoundedCornerShape(14.dp),
                        enabled = false
                    )
                }
            }

            Spacer(modifier = Modifier.height(32.dp))

            ModernButton(
                text = "GUARDAR REGISTRO",
                isLoading = state is RegistroState.Loading,
                enabled = canRegister,
                onClick = {
                    viewModel.registrar(
                        nombreCompleto = nombreCompleto, dni = dni, cargo = cargo,
                        telefono = telefono, correo = correo, fechaIngreso = SimpleDateFormat("dd/MM/yyyy", Locale.getDefault()).format(Date()),
                        turno = turno, horaEntrada = horaEntrada, horaSalida = horaSalida, usuario = dni, contrasena = dni
                    )
                }
            )
            
            if (state is RegistroState.Error) {
                Text((state as RegistroState.Error).mensaje, color = ErrorModern, fontSize = 12.sp, modifier = Modifier.padding(top = 12.dp))
            }

            Spacer(modifier = Modifier.height(40.dp))
        }
    }
}
