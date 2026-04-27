package com.turismomedellin.tourismapp.ui

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.turismomedellin.tourismapp.R
import com.turismomedellin.tourismapp.viewmodel.AuthViewModel

// ─── Helpers de seguridad ────────────────────────────────────────────────────

private fun calcStrengthReg(p: String): Int {
    var s = 0
    if (p.length >= 8)                   s++
    if (p.any { it.isUpperCase() })      s++
    if (p.any { it.isDigit() })          s++
    if (p.any { !it.isLetterOrDigit() }) s++
    return s
}

private fun strengthColorReg(score: Int) = when (score) {
    1    -> Color(0xFFE24B4A)
    2    -> Color(0xFFEF9F27)
    3    -> Color(0xFF1D9E75)
    4    -> Color(0xFF0F6E56)
    else -> Color(0xFFE0E0E0)
}

private fun strengthLabelReg(score: Int) = when (score) {
    1    -> "Débil"
    2    -> "Regular"
    3    -> "Buena"
    4    -> "Fuerte"
    else -> ""
}

// ─── Barra de seguridad ──────────────────────────────────────────────────────

@Composable
private fun PasswordStrengthBarReg(password: String) {
    if (password.isEmpty()) return

    val score = calcStrengthReg(password)
    val color = strengthColorReg(score)

    val requisitos = listOf(
        "8+ caracteres" to (password.length >= 8),
        "Mayúscula"     to password.any { it.isUpperCase() },
        "Número"        to password.any { it.isDigit() },
        "Símbolo"       to password.any { !it.isLetterOrDigit() }
    )

    Column(modifier = Modifier.padding(top = 6.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            repeat(4) { i ->
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(5.dp)
                        .background(
                            color = if (i < score) color else Color(0xFFE0E0E0),
                            shape = RoundedCornerShape(3.dp)
                        )
                )
            }
        }

        Spacer(Modifier.height(5.dp))

        if (score > 0) {
            Text(
                text       = "Seguridad: ${strengthLabelReg(score)}",
                fontSize   = 12.sp,
                color      = color,
                fontWeight = FontWeight.SemiBold
            )
        }

        Spacer(Modifier.height(8.dp))

        // Chips en dos filas para evitar que se corten
        listOf(requisitos.take(2), requisitos.drop(2)).forEach { fila ->
            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 4.dp)
            ) {
                fila.forEach { (label, met) ->
                    Box(
                        modifier = Modifier
                            .background(
                                color = if (met) Color(0xFFD8F3DC) else Color(0xFFF0F0F0),
                                shape = RoundedCornerShape(20.dp)
                            )
                            .padding(horizontal = 10.dp, vertical = 4.dp)
                    ) {
                        Text(
                            text       = label,
                            fontSize   = 11.sp,
                            color      = if (met) Color(0xFF1B4332) else Color(0xFF6B7280),
                            fontWeight = if (met) FontWeight.SemiBold else FontWeight.Normal
                        )
                    }
                }
            }
        }
    }
}

// ─── Campo reutilizable ──────────────────────────────────────────────────────

@Composable
private fun RegisterTextField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    visualTransformation: VisualTransformation = VisualTransformation.None,
    trailingIcon: @Composable (() -> Unit)? = null,
    isError: Boolean = false,
    supportingText: String? = null
) {
    OutlinedTextField(
        value                = value,
        onValueChange        = onValueChange,
        label                = { Text(label) },
        singleLine           = true,
        keyboardOptions      = keyboardOptions,
        visualTransformation = visualTransformation,
        trailingIcon         = trailingIcon,
        isError              = isError,
        supportingText       = if (supportingText != null) {
            { Text(supportingText, fontSize = 11.sp, color = Color(0xFFD32F2F)) }
        } else null,
        modifier  = Modifier.fillMaxWidth(),
        colors    = OutlinedTextFieldDefaults.colors(
            focusedTextColor     = Color.Black,
            unfocusedTextColor   = Color.Black,
            cursorColor          = Color(0xFF50C878),
            focusedBorderColor   = Color(0xFF50C878),
            unfocusedBorderColor = Color.Gray,
            focusedLabelColor    = Color(0xFF50C878),
            errorBorderColor     = Color(0xFFD32F2F),
            errorLabelColor      = Color(0xFFD32F2F)
        )
    )
}

// ─── Pantalla principal ──────────────────────────────────────────────────────

@Composable
fun RegisterScreen(
    onRegisterSuccess: () -> Unit,
    onNavigateToLogin: () -> Unit,
    authViewModel: AuthViewModel = viewModel()
) {
    val greenPrimary = Color(0xFF50C878)
    val blueAccent   = Color(0xFF2E8B57)
    val errorRed     = Color(0xFFD32F2F)

    var name            by remember { mutableStateOf("") }
    var email           by remember { mutableStateOf("") }
    var password        by remember { mutableStateOf("") }
    var confirmPassword by remember { mutableStateOf("") }

    var passwordVisible        by remember { mutableStateOf(false) }
    var confirmPasswordVisible by remember { mutableStateOf(false) }

    // Error general (viene de Firebase, ya traducido)
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var isLoading    by remember { mutableStateOf(false) }

    // Errores por campo (validación local)
    var nameError  by remember { mutableStateOf<String?>(null) }
    var emailError by remember { mutableStateOf<String?>(null) }
    var passError  by remember { mutableStateOf<String?>(null) }
    var confError  by remember { mutableStateOf<String?>(null) }

    val passwordScore = calcStrengthReg(password)

    // ── Validación local antes de llamar a Firebase ───────────────────────────
    fun validate(): Boolean {
        nameError = if (name.isBlank()) "Ingresa tu nombre completo" else null
        emailError = when {
            email.isBlank() -> "Ingresa tu correo electrónico"
            !android.util.Patterns.EMAIL_ADDRESS.matcher(email).matches() -> "El correo no tiene un formato válido"
            else -> null
        }
        passError = when {
            password.isBlank()  -> "Ingresa una contraseña"
            password.length < 8 -> "La contraseña debe tener al menos 8 caracteres"
            passwordScore < 3   -> "La contraseña es muy débil. Agrega mayúsculas, números o símbolos"
            else -> null
        }
        confError = when {
            confirmPassword.isBlank()   -> "Confirma tu contraseña"
            confirmPassword != password -> "Las contraseñas no coinciden"
            else -> null
        }
        return nameError == null && emailError == null &&
                passError == null && confError == null
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.White),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(24.dp)
        ) {

            // ── Logo ──────────────────────────────────────────────────────────
            Image(
                painter            = painterResource(id = R.drawable.profile),
                contentDescription = "Logo TourismApp",
                modifier           = Modifier
                    .size(120.dp)
                    .padding(bottom = 16.dp)
            )

            Text(
                text       = "Crear cuenta",
                fontSize   = 28.sp,
                fontWeight = FontWeight.Bold,
                color      = greenPrimary
            )

            Spacer(Modifier.height(24.dp))

            // ── Nombre ────────────────────────────────────────────────────────
            RegisterTextField(
                value         = name,
                onValueChange = {
                    name      = it
                    nameError = null
                    errorMessage = null
                },
                label         = "Nombre completo",
                isError       = nameError != null,
                supportingText = nameError
            )

            Spacer(Modifier.height(12.dp))

            // ── Email ─────────────────────────────────────────────────────────
            RegisterTextField(
                value         = email,
                onValueChange = {
                    email      = it
                    emailError = null
                    errorMessage = null
                },
                label           = "Correo electrónico",
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                isError         = emailError != null,
                supportingText  = emailError
            )

            Spacer(Modifier.height(12.dp))

            // ── Contraseña ────────────────────────────────────────────────────
            RegisterTextField(
                value         = password,
                onValueChange = {
                    password  = it
                    passError = null
                    errorMessage = null
                },
                label           = "Contraseña",
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                visualTransformation = if (passwordVisible)
                    VisualTransformation.None else PasswordVisualTransformation(),
                trailingIcon = {
                    IconButton(onClick = { passwordVisible = !passwordVisible }) {
                        Icon(
                            imageVector = if (passwordVisible)
                                Icons.Filled.Visibility else Icons.Filled.VisibilityOff,
                            contentDescription = "Mostrar contraseña"
                        )
                    }
                },
                isError        = passError != null,
                supportingText = passError
            )

            // Barra de seguridad de contraseña
            PasswordStrengthBarReg(password)

            Spacer(Modifier.height(12.dp))

            // ── Confirmar contraseña ──────────────────────────────────────────
            RegisterTextField(
                value         = confirmPassword,
                onValueChange = {
                    confirmPassword = it
                    confError       = null
                    errorMessage    = null
                },
                label           = "Confirmar contraseña",
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                visualTransformation = if (confirmPasswordVisible)
                    VisualTransformation.None else PasswordVisualTransformation(),
                trailingIcon = {
                    IconButton(onClick = { confirmPasswordVisible = !confirmPasswordVisible }) {
                        Icon(
                            imageVector = if (confirmPasswordVisible)
                                Icons.Filled.Visibility else Icons.Filled.VisibilityOff,
                            contentDescription = "Mostrar confirmación"
                        )
                    }
                },
                isError        = confError != null,
                supportingText = confError
            )

            Spacer(Modifier.height(12.dp))

            // ── Error general de Firebase (Card visual) ───────────────────────
            errorMessage?.let { msg ->
                Card(
                    colors   = CardDefaults.cardColors(containerColor = Color(0xFFFFEBEE)),
                    shape    = RoundedCornerShape(8.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 8.dp)
                ) {
                    Text(
                        text     = msg,
                        color    = errorRed,
                        fontSize = 13.sp,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                    )
                }
            }

            Spacer(Modifier.height(8.dp))

            // ── Botón Registrarse ─────────────────────────────────────────────
            Button(
                enabled  = !isLoading,
                onClick  = {
                    if (validate()) {
                        isLoading    = true
                        errorMessage = null
                        authViewModel.registerUser(name, email, password) { success, error ->
                            isLoading = false
                            if (success) {
                                onRegisterSuccess()
                            } else {
                                // El error ya llega traducido desde AuthViewModel
                                errorMessage = error ?: "Error al registrar. Inténtalo de nuevo."
                            }
                        }
                    }
                },
                colors   = ButtonDefaults.buttonColors(
                    containerColor         = greenPrimary,
                    disabledContainerColor = greenPrimary.copy(alpha = 0.5f)
                ),
                shape    = RoundedCornerShape(30.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(55.dp)
            ) {
                if (isLoading) {
                    CircularProgressIndicator(
                        color       = Color.White,
                        strokeWidth = 2.dp,
                        modifier    = Modifier.size(24.dp)
                    )
                } else {
                    Text(
                        text       = "Registrarse",
                        color      = Color.White,
                        fontSize   = 16.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            Spacer(Modifier.height(16.dp))

            // ── Link a login ──────────────────────────────────────────────────
            TextButton(onClick = onNavigateToLogin) {
                Text(
                    text       = "¿Ya tienes cuenta? Inicia sesión",
                    color      = blueAccent,
                    fontSize   = 14.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
    }
}