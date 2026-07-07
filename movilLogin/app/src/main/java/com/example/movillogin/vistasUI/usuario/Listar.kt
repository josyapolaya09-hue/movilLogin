package com.example.movillogin.vistasUI.usuario

import android.app.TimePickerDialog
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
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
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavController
import com.example.movillogin.data.local.entity.UsuarioEntity
import com.example.movillogin.ui.theme.*
import com.example.movillogin.viewmodel.ListarState
import com.example.movillogin.viewmodel.ListarViewModel
import com.example.movillogin.componentes.*
import com.example.movillogin.navegacion.Routes

@Composable
fun ListarUsuariosScreen(
    navController: NavController,
    viewModel: ListarViewModel = viewModel()
) {
    val state by viewModel.state.collectAsState()
    var searchQuery by remember { mutableStateOf("") }
    var usuarioAEditar by remember { mutableStateOf<UsuarioEntity?>(null) }
    var usuarioADetalle by remember { mutableStateOf<UsuarioEntity?>(null) }

    Scaffold(
        floatingActionButton = {
            FloatingActionButton(
                onClick = { navController.navigate(Routes.Registro.route) },
                containerColor = PrimaryModern,
                contentColor = Color.White,
                shape = CircleShape
            ) {
                Icon(Icons.Default.Add, "Agregar Trabajador")
            }
        },
        containerColor = MaterialTheme.colorScheme.background
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(horizontal = 16.dp)
        ) {
            Text(
                "Directorio de Personal", 
                color = MaterialTheme.colorScheme.onBackground, 
                fontSize = 26.sp, 
                fontWeight = FontWeight.ExtraBold,
                modifier = Modifier.padding(top = 16.dp),
                letterSpacing = 0.5.sp
            )
            Text("Administra los perfiles y horarios de trabajo", color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 13.sp)

            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it.trim() },
                placeholder = { Text("Buscar por nombre o DNI...", color = MaterialTheme.colorScheme.onSurfaceVariant) },
                modifier = Modifier.fillMaxWidth().padding(vertical = 20.dp).shadow(4.dp, RoundedCornerShape(16.dp)),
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

            when (val currentState = state) {
                is ListarState.Loading -> {
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(color = PrimaryModern)
                    }
                }
                is ListarState.Success -> {
                    val filteredList = currentState.usuarios.filter { 
                        (it.nombreCompleto.contains(searchQuery, ignoreCase = true) || it.dni.contains(searchQuery)) && it.cargo != "Admin"
                    }
                    if (filteredList.isEmpty()) {
                        EmptyStateRecords(mensaje = "No se encontraron trabajadores", modifier = Modifier.fillMaxSize())
                    } else {
                        LazyColumn(verticalArrangement = Arrangement.spacedBy(14.dp), contentPadding = PaddingValues(bottom = 80.dp)) {
                            items(filteredList) { usuario ->
                                UsuarioItemModern(
                                    usuario, 
                                    onDelete = { viewModel.eliminarUsuario(usuario) }, 
                                    onEdit = { usuarioAEditar = usuario },
                                    onClick = { usuarioADetalle = usuario }
                                )
                            }
                        }
                    }
                }
                else -> {}
            }
        }
    }

    usuarioAEditar?.let { usuario ->
        EditUsuarioDialogModern(usuario, { usuarioAEditar = null }, { updated ->
            viewModel.actualizarUsuario(updated)
            usuarioAEditar = null
        })
    }

    usuarioADetalle?.let { usuario ->
        PerfilDetalleDialog(usuario, onDismiss = { usuarioADetalle = null }, onEdit = {
            usuarioADetalle = null
            usuarioAEditar = usuario
        })
    }
}

@Composable
fun PerfilDetalleDialog(usuario: UsuarioEntity, onDismiss: () -> Unit, onEdit: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        confirmButton = {
            Button(onClick = onEdit, colors = ButtonDefaults.buttonColors(containerColor = PrimaryModern)) {
                Text("EDITAR PERFIL")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("CERRAR") }
        },
        title = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier.size(40.dp).clip(CircleShape).background(PrimaryModern.copy(alpha = 0.1f)),
                    contentAlignment = Alignment.Center
                ) {
                    Text(usuario.nombreCompleto.take(1).uppercase(), color = PrimaryModern, fontWeight = FontWeight.Bold)
                }
                Spacer(Modifier.width(12.dp))
                Text("Ficha del Empleado", fontSize = 18.sp, fontWeight = FontWeight.ExtraBold)
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                InfoRow("Nombre", usuario.nombreCompleto)
                InfoRow("DNI", usuario.dni)
                InfoRow("Cargo", usuario.cargo)
                InfoRow("Teléfono", usuario.telefono)
                InfoRow("Correo", usuario.correo)
                InfoRow("Turno", usuario.turno)
                InfoRow("Horario", "${usuario.horaEntradaAsignada} - ${usuario.horaSalidaAsignada}")
                InfoRow("Ingreso", usuario.fechaIngreso)
            }
        },
        containerColor = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(28.dp)
    )
}

@Composable
fun InfoRow(label: String, value: String) {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(label, color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 12.sp, fontWeight = FontWeight.Bold)
        Text(value, color = MaterialTheme.colorScheme.onSurface, fontSize = 13.sp, fontWeight = FontWeight.Medium)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EditUsuarioDialogModern(usuario: UsuarioEntity, onDismiss: () -> Unit, onConfirm: (UsuarioEntity) -> Unit) {
    val context = LocalContext.current
    var nombre by remember { mutableStateOf(usuario.nombreCompleto) }
    var dni by remember { mutableStateOf(usuario.dni) }
    var telefono by remember { mutableStateOf(usuario.telefono) }
    var correo by remember { mutableStateOf(usuario.correo) }
    var cargo by remember { mutableStateOf(usuario.cargo) }
    var turno by remember { mutableStateOf(usuario.turno) }
    var horaE by remember { mutableStateOf(usuario.horaEntradaAsignada) }
    var horaS by remember { mutableStateOf(usuario.horaSalidaAsignada) }
    
    fun showTimePicker(currentValue: String, onTimeSelected: (String) -> Unit) {
        val parts = currentValue.split(":")
        val h = parts.getOrNull(0)?.toIntOrNull() ?: 8
        val m = parts.getOrNull(1)?.toIntOrNull() ?: 0
        TimePickerDialog(context, { _, hour, minute ->
            onTimeSelected(String.format("%02d:%02d", hour, minute))
        }, h, m, false).show()
    }

    var selectedDays by remember { 
        mutableStateOf(usuario.diasTrabajados.split(",").filter { it.isNotEmpty() }.toSet()) 
    }
    val daysMap = listOf("1" to "L", "2" to "M", "3" to "M", "4" to "J", "5" to "V", "6" to "S", "7" to "D")
    val cargos = listOf("Vendedor", "Almacenero", "Cajero", "Gerente", "Pendiente")
    val turnos = listOf("Mañana", "Tarde", "Noche", "Pendiente")
    var exp by remember { mutableStateOf(false) }
    var expTurno by remember { mutableStateOf(false) }

    val fieldColors = OutlinedTextFieldDefaults.colors(
        focusedTextColor = MaterialTheme.colorScheme.onSurface,
        unfocusedTextColor = MaterialTheme.colorScheme.onSurface,
        focusedBorderColor = PrimaryModern,
        unfocusedBorderColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.1f)
    )

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Editar Información", fontWeight = FontWeight.ExtraBold, color = PrimaryModern) },
        containerColor = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(28.dp),
        text = {
            Column(modifier = Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(value = nombre, onValueChange = { nombre = it }, label = { Text("Nombre Completo") }, modifier = Modifier.fillMaxWidth(), colors = fieldColors, shape = RoundedCornerShape(12.dp))
                OutlinedTextField(value = dni, onValueChange = { if(it.length <= 8) dni = it.replace(" ", "") }, label = { Text("DNI") }, modifier = Modifier.fillMaxWidth(), colors = fieldColors, shape = RoundedCornerShape(12.dp), keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number))
                OutlinedTextField(value = telefono, onValueChange = { if(it.length <= 9) telefono = it }, label = { Text("Teléfono") }, modifier = Modifier.fillMaxWidth(), colors = fieldColors, shape = RoundedCornerShape(12.dp), keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone))
                OutlinedTextField(value = correo, onValueChange = { correo = it }, label = { Text("Correo") }, modifier = Modifier.fillMaxWidth(), colors = fieldColors, shape = RoundedCornerShape(12.dp))
                
                ExposedDropdownMenuBox(expanded = exp, onExpandedChange = { exp = !exp }) {
                    OutlinedTextField(
                        value = cargo, onValueChange = {}, readOnly = true, label = { Text("Cargo") },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(exp) },
                        modifier = Modifier.menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable).fillMaxWidth(),
                        colors = fieldColors, shape = RoundedCornerShape(12.dp)
                    )
                    ExposedDropdownMenu(expanded = exp, onDismissRequest = { exp = false }) {
                        cargos.forEach { DropdownMenuItem(text = { Text(it) }, onClick = { cargo = it; exp = false }) }
                    }
                }
                
                ExposedDropdownMenuBox(expanded = expTurno, onExpandedChange = { expTurno = !expTurno }) {
                    OutlinedTextField(
                        value = turno, onValueChange = {}, readOnly = true, label = { Text("Turno") },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expTurno) },
                        modifier = Modifier.menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable).fillMaxWidth(),
                        colors = fieldColors, shape = RoundedCornerShape(12.dp)
                    )
                    ExposedDropdownMenu(expanded = expTurno, onDismissRequest = { expTurno = false }) {
                        turnos.forEach { DropdownMenuItem(text = { Text(it) }, onClick = { turno = it; expTurno = false }) }
                    }
                }
                
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = horaE, onValueChange = {}, label = { Text("Entrada") }, 
                        modifier = Modifier.weight(1f).clickable { showTimePicker(horaE) { horaE = it } }, 
                        colors = fieldColors, shape = RoundedCornerShape(12.dp), readOnly = true
                    )
                    OutlinedTextField(
                        value = horaS, onValueChange = {}, label = { Text("Salida") }, 
                        modifier = Modifier.weight(1f).clickable { showTimePicker(horaS) { horaS = it } }, 
                        colors = fieldColors, shape = RoundedCornerShape(12.dp), readOnly = true
                    )
                }

                Text("Días Laborales:", color = MaterialTheme.colorScheme.onSurface, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    daysMap.forEach { (id, label) ->
                        val isSelected = selectedDays.contains(id)
                        Box(
                            modifier = Modifier.size(34.dp).clip(CircleShape).background(if (isSelected) PrimaryModern else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.1f)).clickable { selectedDays = if (isSelected) selectedDays - id else selectedDays + id },
                            contentAlignment = Alignment.Center
                        ) {
                            Text(label, color = if (isSelected) Color.White else MaterialTheme.colorScheme.onSurface, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        },
        confirmButton = { 
            Button(onClick = { 
                onConfirm(usuario.copy(
                    nombreCompleto = nombre, dni = dni, telefono = telefono, correo = correo,
                    cargo = cargo, turno = turno, horaEntradaAsignada = horaE, horaSalidaAsignada = horaS,
                    diasTrabajados = selectedDays.toList().sorted().joinToString(",")
                )) 
            }, colors = ButtonDefaults.buttonColors(containerColor = PrimaryModern)) { Text("GUARDAR") } 
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("CANCELAR") } }
    )
}

@Composable
fun UsuarioItemModern(usuario: UsuarioEntity, onDelete: () -> Unit, onEdit: () -> Unit, onClick: () -> Unit) {
    Surface(
        modifier = Modifier.fillMaxWidth().clickable { onClick() },
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(20.dp),
        border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.onSurface.copy(alpha = 0.05f))
    ) {
        Row(modifier = Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier.size(50.dp).clip(CircleShape).background(Brush.linearGradient(listOf(PrimaryModern.copy(alpha = 0.15f), SecondaryModern.copy(alpha = 0.15f)))),
                contentAlignment = Alignment.Center
            ) {
                Text(usuario.nombreCompleto.take(1).uppercase(), color = PrimaryModern, fontWeight = FontWeight.ExtraBold, fontSize = 20.sp)
            }
            Spacer(modifier = Modifier.width(16.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(usuario.nombreCompleto, color = MaterialTheme.colorScheme.onSurface, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                Text(usuario.cargo, color = SecondaryModern, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                Text("DNI: ${usuario.dni}", color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 11.sp)
            }
            Row {
                IconButton(onClick = onEdit) { Icon(Icons.Default.Edit, null, tint = PrimaryModern, modifier = Modifier.size(20.dp)) }
                IconButton(onClick = onDelete) { Icon(Icons.Default.Delete, null, tint = ErrorModern, modifier = Modifier.size(20.dp)) }
            }
        }
    }
}
