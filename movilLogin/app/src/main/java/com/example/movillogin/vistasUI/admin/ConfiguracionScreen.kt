package com.example.movillogin.vistasUI.admin

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.MyLocation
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
import com.example.movillogin.ui.theme.PrimaryModern
import com.example.movillogin.ui.theme.SuccessModern
import com.example.movillogin.viewmodel.ConfiguracionViewModel
import kotlinx.coroutines.delay

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ConfiguracionScreen(viewModel: ConfiguracionViewModel = viewModel()) {
    val latitud by viewModel.latitudPermitida.collectAsState()
    val longitud by viewModel.longitudPermitida.collectAsState()
    val cargando by viewModel.cargando.collectAsState()
    val mensaje by viewModel.mensaje.collectAsState()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            "Ajustes de Localización",
            fontSize = 24.sp,
            fontWeight = FontWeight.ExtraBold,
            color = MaterialTheme.colorScheme.onBackground
        )
        Text(
            "Define dónde deben marcar los trabajadores",
            fontSize = 14.sp,
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier.padding(top = 4.dp)
        )

        Spacer(modifier = Modifier.height(40.dp))

        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .shadow(8.dp, RoundedCornerShape(24.dp)),
            color = MaterialTheme.colorScheme.surface,
            shape = RoundedCornerShape(24.dp),
            border = androidx.compose.foundation.BorderStroke(1.dp, PrimaryModern.copy(alpha = 0.1f))
        ) {
            Column(modifier = Modifier.padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Box(
                    modifier = Modifier
                        .size(64.dp)
                        .background(PrimaryModern.copy(alpha = 0.1f), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Default.LocationOn, null, tint = PrimaryModern, modifier = Modifier.size(32.dp))
                }
                
                Spacer(modifier = Modifier.height(20.dp))
                Text("COORDENADAS ACTUALES DEL LOCAL", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurfaceVariant)
                
                Spacer(modifier = Modifier.height(8.dp))
                Text("Lat: $latitud", fontSize = 16.sp, fontWeight = FontWeight.ExtraBold)
                Text("Lng: $longitud", fontSize = 16.sp, fontWeight = FontWeight.ExtraBold)
                
                Spacer(modifier = Modifier.height(12.dp))
                Text("Radio de tolerancia: 100 metros", fontSize = 12.sp, color = Color.Gray)
            }
        }

        Spacer(modifier = Modifier.height(40.dp))

        Button(
            onClick = { viewModel.establecerUbicacionActualComoLocal() },
            modifier = Modifier
                .fillMaxWidth()
                .height(64.dp)
                .shadow(8.dp, RoundedCornerShape(18.dp)),
            shape = RoundedCornerShape(18.dp),
            colors = ButtonDefaults.buttonColors(containerColor = PrimaryModern),
            enabled = !cargando
        ) {
            if (cargando) {
                CircularProgressIndicator(color = Color.White, modifier = Modifier.size(24.dp))
            } else {
                Icon(Icons.Default.MyLocation, null)
                Spacer(Modifier.width(12.dp))
                Text("ESTABLECER AQUÍ EL LOCAL", fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
            }
        }

        mensaje?.let {
            Spacer(modifier = Modifier.height(24.dp))
            Text(
                it,
                color = if (it.contains("Error")) Color.Red else SuccessModern,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center,
                fontSize = 14.sp
            )
            LaunchedEffect(it) {
                delay(4000)
                viewModel.clearMensaje()
            }
        }
        
        Spacer(modifier = Modifier.weight(1f))
        
        Text(
            "Para cambiar el lugar, ve físicamente al nuevo local y presiona el botón de arriba.",
            textAlign = TextAlign.Center,
            fontSize = 12.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 20.dp)
        )
    }
}
