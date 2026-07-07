package com.example.movillogin.vistasUI.login

import com.example.movillogin.R
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavController
import androidx.compose.foundation.Image
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.movillogin.navegacion.Routes
import com.example.movillogin.ui.theme.*
import com.example.movillogin.viewmodel.LoginState
import com.example.movillogin.viewmodel.LoginViewModel
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.foundation.clickable
import androidx.compose.ui.text.style.TextAlign

@Composable
fun LoginScreen(
    navController: NavController,
    viewModel: LoginViewModel = viewModel()
) {
    var usuario by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var passwordVisible by remember { mutableStateOf(false) }
    val focusManager = LocalFocusManager.current
    val state by viewModel.state.collectAsState()

    LaunchedEffect(state) {
        if (state is LoginState.Success) {
            val user = (state as LoginState.Success).usuario
            val route = if (user.cargo == "Admin") Routes.Dashboard.route else "${Routes.WorkerDashboard.route}/${user.id}"
            navController.navigate(route) { popUpTo(Routes.Login.route) { inclusive = true } }
            viewModel.resetState()
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        Box(modifier = Modifier.size(300.dp).offset(x = (-120).dp, y = (-120).dp).background(PrimaryModern.copy(alpha = 0.08f), CircleShape))
        Box(modifier = Modifier.size(250.dp).align(Alignment.BottomEnd).offset(x = 80.dp, y = 80.dp).background(SecondaryModern.copy(alpha = 0.08f), CircleShape))

        Column(
            modifier = Modifier.fillMaxSize().padding(horizontal = 30.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Surface(
                modifier = Modifier.size(100.dp).shadow(25.dp, RoundedCornerShape(28.dp), spotColor = PrimaryModern),
                shape = RoundedCornerShape(28.dp),
                color = Color.White
            ) {
                Image(
                    painter = painterResource(id = R.drawable.logo_rins),
                    contentDescription = "Logo",
                    modifier = Modifier.padding(18.dp)
                )
            }

            Spacer(modifier = Modifier.height(24.dp))

            Text("¡Bienvenido!", color = MaterialTheme.colorScheme.onBackground, fontSize = 32.sp, fontWeight = FontWeight.ExtraBold)
            Text("Ingresa a la plataforma de RINS", color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f), fontSize = 15.sp)

            Spacer(modifier = Modifier.height(40.dp))

            Surface(
                modifier = Modifier.fillMaxWidth().shadow(15.dp, RoundedCornerShape(32.dp), ambientColor = Color.Black.copy(alpha = 0.1f)),
                shape = RoundedCornerShape(32.dp),
                color = Color.White
            ) {
                Column(modifier = Modifier.padding(24.dp)) {
                    OutlinedTextField(
                        value = usuario,
                        onValueChange = { usuario = it.trim().replace("\n", "").replace(" ", "") },
                        label = { Text("Usuario / DNI") },
                        modifier = Modifier
                            .fillMaxWidth()
                            .shadow(elevation = 10.dp, shape = RoundedCornerShape(20.dp), spotColor = PrimaryModern.copy(alpha = 0.4f)),
                        leadingIcon = { Icon(painterResource(R.drawable.user), null, modifier = Modifier.size(22.dp), tint = PrimaryModern) },
                        shape = RoundedCornerShape(20.dp),
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                        keyboardActions = KeyboardActions(onNext = { focusManager.moveFocus(FocusDirection.Down) }),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = PrimaryModern,
                            unfocusedBorderColor = PrimaryModern.copy(alpha = 0.6f),
                            focusedContainerColor = Color.White,
                            unfocusedContainerColor = Color.White,
                            cursorColor = PrimaryModern
                        )
                    )

                    Spacer(modifier = Modifier.height(20.dp))

                    OutlinedTextField(
                        value = password,
                        onValueChange = { password = it.replace("\n", "").replace(" ", "") },
                        label = { Text("Contraseña") },
                        modifier = Modifier
                            .fillMaxWidth()
                            .shadow(elevation = 10.dp, shape = RoundedCornerShape(20.dp), spotColor = PrimaryModern.copy(alpha = 0.4f)),
                        leadingIcon = { Icon(painterResource(R.drawable.candado), null, modifier = Modifier.size(22.dp), tint = PrimaryModern) },
                        trailingIcon = {
                            IconButton(onClick = { passwordVisible = !passwordVisible }) {
                                Icon(painterResource(if (passwordVisible) R.drawable.view else R.drawable.hide), null, modifier = Modifier.size(20.dp), tint = PrimaryModern.copy(alpha = 0.6f))
                            }
                        },
                        visualTransformation = if (passwordVisible) VisualTransformation.None else PasswordVisualTransformation(),
                        shape = RoundedCornerShape(20.dp),
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                        keyboardActions = KeyboardActions(onDone = { viewModel.login(usuario, password) }),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = PrimaryModern,
                            unfocusedBorderColor = PrimaryModern.copy(alpha = 0.6f),
                            focusedContainerColor = Color.White,
                            unfocusedContainerColor = Color.White,
                            cursorColor = PrimaryModern
                        )
                    )
                    
                    if (state is LoginState.Error) {
                        Text(
                            text = (state as LoginState.Error).mensaje,
                            color = ErrorModern,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(32.dp))

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(58.dp)
                    .shadow(12.dp, RoundedCornerShape(20.dp), spotColor = PrimaryModern)
                    .clip(RoundedCornerShape(20.dp))
                    .background(Brush.horizontalGradient(PrimaryGradient))
                    .clickable(enabled = state !is LoginState.Loading) { viewModel.login(usuario, password) },
                contentAlignment = Alignment.Center
            ) {
                if (state is LoginState.Loading) CircularProgressIndicator(modifier = Modifier.size(24.dp), color = Color.White, strokeWidth = 3.dp)
                else Text("INGRESAR AL PORTAL", color = Color.White, fontWeight = FontWeight.ExtraBold, letterSpacing = 1.sp)
            }

            Spacer(modifier = Modifier.height(32.dp))

            Text(
                text = "¿Nuevo trabajador? Regístrate aquí",
                color = PrimaryModern,
                fontWeight = FontWeight.ExtraBold,
                fontSize = 15.sp,
                modifier = Modifier
                    .clickable { navController.navigate(Routes.RegistroTrabajador.route) }
                    .padding(8.dp)
            )
        }
    }
}

