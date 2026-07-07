package com.example.movillogin.vistasUI.usuario

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Info
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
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
fun RegistroTrabajadorScreen(
    viewModel: RegistroViewModel = viewModel(),
    onRegistroSuccess: () -> Unit
) {
    var nombreCompleto by remember { mutableStateOf("") }
    var dni by remember { mutableStateOf("") }
    var telefono by remember { mutableStateOf("") }
    var correo by remember { mutableStateOf("") }

    // Validaciones
    val isEmailValid = android.util.Patterns.EMAIL_ADDRESS.matcher(correo).matches() || correo.isEmpty()
    val isDniValid = dni.length == 8
    val isPhoneValid = telefono.length == 9

    val canRegister = nombreCompleto.isNotBlank() && isDniValid && isPhoneValid && correo.isNotBlank() && isEmailValid

    val state by viewModel.state.collectAsState()

    LaunchedEffect(state) {
        if (state is RegistroState.Success) {
            onRegistroSuccess()
            viewModel.resetState()
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Unirse a RINS", fontWeight = FontWeight.ExtraBold, color = MaterialTheme.colorScheme.onBackground) },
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
            Spacer(modifier = Modifier.height(12.dp))
            
            SubtitleText("Crea tu perfil de trabajador")

            Spacer(modifier = Modifier.height(24.dp))

            ModernInputField("Nombre Completo", nombreCompleto) { nombreCompleto = it }
            
            ModernInputField("DNI / Documento (8 dígitos)", dni, keyboardType = KeyboardType.Number) { 
                if (it.length <= 8) dni = it.filter { it.isDigit() }
            }
            
            ModernInputField("Teléfono (9 dígitos)", telefono, keyboardType = KeyboardType.Phone) { 
                if (it.length <= 9) telefono = it.filter { it.isDigit() }
            }
            
            ModernInputField("Correo Electrónico", correo, keyboardType = KeyboardType.Email) { correo = it }
            if (!isEmailValid && correo.isNotEmpty()) {
                Text("Formato de correo inválido", color = ErrorModern, fontSize = 11.sp, modifier = Modifier.padding(bottom = 8.dp))
            }

            Surface(
                modifier = Modifier.fillMaxWidth().padding(vertical = 16.dp),
                color = SurfaceModern,
                shape = RoundedCornerShape(16.dp),
                border = androidx.compose.foundation.BorderStroke(1.dp, SecondaryModern.copy(alpha = 0.2f))
            ) {
                Row(modifier = Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.Info, null, tint = SecondaryModern, modifier = Modifier.size(20.dp))
                    Spacer(modifier = Modifier.width(12.dp))
                    Text(
                        "Tu cargo y horario serán asignados por el administrador.",
                        color = TextSecondary,
                        fontSize = 12.sp,
                        lineHeight = 18.sp
                    )
                }
            }

            Spacer(modifier = Modifier.height(24.dp))

            ModernButton(
                text = "REGISTRARME AHORA",
                isLoading = state is RegistroState.Loading,
                enabled = canRegister,
                onClick = {
                    viewModel.registrar(
                        nombreCompleto = nombreCompleto,
                        dni = dni,
                        cargo = "Pendiente",
                        telefono = telefono,
                        correo = correo,
                        fechaIngreso = SimpleDateFormat("dd/MM/yyyy", Locale.getDefault()).format(Date()),
                        turno = "Pendiente",
                        horaEntrada = "08:00",
                        horaSalida = "17:00",
                        usuario = dni,
                        contrasena = dni
                    )
                }
            )
            
            if (state is RegistroState.Error) {
                Text(
                    text = (state as RegistroState.Error).mensaje,
                    color = ErrorModern,
                    fontSize = 12.sp,
                    modifier = Modifier.padding(top = 12.dp)
                )
            }

            Spacer(modifier = Modifier.height(40.dp))
        }
    }
}
