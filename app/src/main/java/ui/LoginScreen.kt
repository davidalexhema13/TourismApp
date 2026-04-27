@file:Suppress("DEPRECATION")

package com.turismomedellin.tourismapp.ui

import android.app.Activity
import android.util.Log
import android.util.Patterns
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.google.android.gms.auth.api.signin.GoogleSignIn
import com.google.android.gms.auth.api.signin.GoogleSignInOptions
import com.google.firebase.FirebaseException
import com.google.firebase.FirebaseNetworkException
import com.google.firebase.auth.*
import com.turismomedellin.tourismapp.R
import com.turismomedellin.tourismapp.viewmodel.AuthViewModel
import java.util.concurrent.TimeUnit

// Quita espacios y guiones para normalizar el número antes de enviarlo a Firebase
fun normalizePhone(raw: String): String =
    raw.trim().replace(" ", "").replace("-", "")

fun traducirErrorFirebase(exception: Exception?): String {
    val msg = exception?.message?.lowercase() ?: ""
    if (msg.contains("too many requests") || msg.contains("blocked")) {
        return "Demasiados intentos fallidos. Espera unos minutos antes de volver a intentarlo."
    }
    return when (exception) {
        is FirebaseAuthInvalidUserException -> when (exception.errorCode) {
            "ERROR_USER_DISABLED"  -> "Esta cuenta ha sido deshabilitada. Contacta soporte."
            "ERROR_USER_NOT_FOUND" -> "No existe una cuenta con este correo. ¿Quieres registrarte?"
            else                   -> "Usuario no encontrado. Verifica tu correo."
        }
        is FirebaseAuthInvalidCredentialsException -> when (exception.errorCode) {
            "ERROR_WRONG_PASSWORD"     -> "Contraseña incorrecta. Inténtalo de nuevo."
            "ERROR_INVALID_EMAIL"      -> "El correo electrónico no tiene un formato válido."
            "ERROR_INVALID_CREDENTIAL" -> "Credenciales incorrectas. Verifica tu correo y contraseña."
            else                       -> "Correo o contraseña incorrectos."
        }
        is FirebaseAuthUserCollisionException -> "Ya existe una cuenta registrada con este correo."
        is FirebaseAuthWeakPasswordException  -> "La contraseña es demasiado débil. Usa al menos 6 caracteres."
        is FirebaseNetworkException           -> "Sin conexión a internet. Verifica tu red e inténtalo de nuevo."
        else -> "Ocurrió un error inesperado. Inténtalo de nuevo.\n${exception?.message}"
    }
}

@Composable
fun LoginScreen(
    onLoginSuccess: () -> Unit,
    onNavigateToRegister: () -> Unit,
    authViewModel: AuthViewModel = viewModel()
) {
    val context  = LocalContext.current
    val activity = context as Activity

    var email           by remember { mutableStateOf("") }
    var password        by remember { mutableStateOf("") }
    var passwordVisible by remember { mutableStateOf(false) }
    var phoneNumber     by remember { mutableStateOf("") }
    var otpCode         by remember { mutableStateOf("") }
    var showPhoneInput  by remember { mutableStateOf(false) }
    var showOtpInput    by remember { mutableStateOf(false) }
    var verificationId  by remember { mutableStateOf<String?>(null) }

    var errorMessage by remember { mutableStateOf<String?>(null) }
    var infoMessage  by remember { mutableStateOf<String?>(null) }
    var isLoading    by remember { mutableStateOf(false) }

    val greenPrimary = Color(0xFF50C878)
    val blueAccent   = Color(0xFF2E8B57)
    val errorRed     = Color(0xFFD32F2F)
    val successGreen = Color(0xFF388E3C)

    fun clearMessages() { errorMessage = null; infoMessage = null }
    fun showError(msg: String) { isLoading = false; errorMessage = msg; infoMessage = null }
    fun showInfo(msg: String)  { isLoading = false; infoMessage = msg; errorMessage = null }

    // ✅ Helper: guarda en Firestore y navega al perfil
    fun finishPhoneLogin() {
        val phone = FirebaseAuth.getInstance().currentUser?.phoneNumber ?: "Usuario"
        authViewModel.savePhoneUserIfNew(phone) { onLoginSuccess() }
    }

    // ── Callbacks de Phone Auth ──────────────────────────────────────────────
    val phoneCallbacks = remember {
        object : PhoneAuthProvider.OnVerificationStateChangedCallbacks() {

            override fun onVerificationCompleted(credential: PhoneAuthCredential) {
                Log.d("PhoneAuth", "onVerificationCompleted — auto sign-in")
                FirebaseAuth.getInstance().signInWithCredential(credential)
                    .addOnCompleteListener { task ->
                        if (task.isSuccessful) {
                            isLoading = false
                            finishPhoneLogin() // ✅
                        } else {
                            Log.e("PhoneAuth", "Auto sign-in failed", task.exception)
                            showError(traducirErrorFirebase(task.exception))
                        }
                    }
            }

            override fun onVerificationFailed(e: FirebaseException) {
                Log.e("PhoneAuth", "onVerificationFailed: ${e.message}", e)
                val msg = e.message?.lowercase() ?: ""
                when {
                    msg.contains("quota")     -> showError("Límite de SMS alcanzado. Intenta más tarde.")
                    msg.contains("blocked")   -> showError("Número bloqueado temporalmente por Firebase.")
                    msg.contains("recaptcha") -> showError("Verificación reCAPTCHA fallida. Inténtalo de nuevo.")
                    msg.contains("invalid")   -> showError("Número de teléfono inválido. Usa el formato +573001112233")
                    else                      -> showError(traducirErrorFirebase(e))
                }
            }

            override fun onCodeSent(
                verId: String,
                token: PhoneAuthProvider.ForceResendingToken
            ) {
                Log.d("PhoneAuth", "onCodeSent — verificationId=$verId")
                verificationId = verId
                showOtpInput   = true
                showInfo("Código SMS enviado ✓  Ingresa el código de 6 dígitos.")
            }
        }
    }

    // ── Launcher de Google Sign-In ───────────────────────────────────────────
    val googleLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        val task = GoogleSignIn.getSignedInAccountFromIntent(result.data)
        try {
            val account    = task.result
            val credential = GoogleAuthProvider.getCredential(account.idToken, null)
            FirebaseAuth.getInstance().signInWithCredential(credential)
                .addOnCompleteListener { authResult ->
                    isLoading = false
                    if (authResult.isSuccessful) {
                        clearMessages()
                        val googleUser = authResult.result?.user
                        authViewModel.saveGoogleUserIfNew(
                            name     = googleUser?.displayName ?: "Usuario",
                            email    = googleUser?.email ?: "",
                            photoUrl = googleUser?.photoUrl?.toString() ?: ""
                        ) { onLoginSuccess() }
                    } else {
                        showError(traducirErrorFirebase(authResult.exception))
                    }
                }
        } catch (e: Exception) {
            isLoading = false
            showError("No se pudo completar el inicio con Google. Inténtalo de nuevo.")
        }
    }

    // ── UI ───────────────────────────────────────────────────────────────────
    Box(
        modifier         = Modifier.fillMaxSize().background(Color.White),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(24.dp)
        ) {
            Image(
                painter            = painterResource(id = R.drawable.profile),
                contentDescription = "Logo TourismApp",
                modifier           = Modifier.size(120.dp).padding(bottom = 16.dp)
            )

            Text(
                "Bienvenido",
                fontSize   = 28.sp,
                fontWeight = FontWeight.Bold,
                color      = greenPrimary
            )

            Spacer(modifier = Modifier.height(24.dp))

            // ── Correo ──────────────────────────────────────────────────────
            OutlinedTextField(
                value           = email,
                onValueChange   = { email = it; clearMessages() },
                label           = { Text("Correo electrónico") },
                singleLine      = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                modifier        = Modifier.fillMaxWidth(),
                colors          = OutlinedTextFieldDefaults.colors(
                    focusedTextColor     = Color.Black,
                    unfocusedTextColor   = Color.Black,
                    cursorColor          = greenPrimary,
                    focusedBorderColor   = greenPrimary,
                    unfocusedBorderColor = Color.Gray,
                    focusedLabelColor    = greenPrimary,
                    errorBorderColor     = errorRed,
                    errorLabelColor      = errorRed
                )
            )

            Spacer(modifier = Modifier.height(12.dp))

            // ── Contraseña ──────────────────────────────────────────────────
            OutlinedTextField(
                value                = password,
                onValueChange        = { password = it; clearMessages() },
                label                = { Text("Contraseña") },
                singleLine           = true,
                visualTransformation = if (passwordVisible) VisualTransformation.None
                else PasswordVisualTransformation(),
                keyboardOptions      = KeyboardOptions(keyboardType = KeyboardType.Password),
                modifier             = Modifier.fillMaxWidth(),
                trailingIcon         = {
                    IconButton(onClick = { passwordVisible = !passwordVisible }) {
                        Icon(
                            imageVector        = if (passwordVisible) Icons.Filled.Visibility
                            else Icons.Filled.VisibilityOff,
                            contentDescription = "Mostrar contraseña"
                        )
                    }
                },
                colors = OutlinedTextFieldDefaults.colors(
                    focusedTextColor     = Color.Black,
                    unfocusedTextColor   = Color.Black,
                    cursorColor          = greenPrimary,
                    focusedBorderColor   = greenPrimary,
                    unfocusedBorderColor = Color.Gray,
                    focusedLabelColor    = greenPrimary,
                    errorBorderColor     = errorRed,
                    errorLabelColor      = errorRed
                )
            )

            // ── ¿Olvidaste tu contraseña? ────────────────────────────────────
            TextButton(
                onClick  = {
                    when {
                        email.isBlank() ->
                            showError("Ingresa tu correo antes de recuperar la contraseña.")
                        !Patterns.EMAIL_ADDRESS.matcher(email).matches() ->
                            showError("El correo no tiene un formato válido.")
                        else -> {
                            isLoading = true
                            FirebaseAuth.getInstance()
                                .sendPasswordResetEmail(email.trim())
                                .addOnCompleteListener { task ->
                                    if (task.isSuccessful)
                                        showInfo("Correo de recuperación enviado. Revisa tu bandeja.")
                                    else
                                        showError(traducirErrorFirebase(task.exception))
                                }
                        }
                    }
                },
                modifier = Modifier.align(Alignment.End)
            ) {
                Text("¿Olvidaste tu contraseña?", color = blueAccent, fontSize = 14.sp)
            }

            Spacer(modifier = Modifier.height(8.dp))

            // ── Mensajes error / info ────────────────────────────────────────
            errorMessage?.let { msg ->
                Card(
                    colors   = CardDefaults.cardColors(containerColor = Color(0xFFFFEBEE)),
                    shape    = RoundedCornerShape(8.dp),
                    modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp)
                ) {
                    Text(
                        msg,
                        color    = errorRed,
                        fontSize = 13.sp,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                    )
                }
            }

            infoMessage?.let { msg ->
                Card(
                    colors   = CardDefaults.cardColors(containerColor = Color(0xFFE8F5E9)),
                    shape    = RoundedCornerShape(8.dp),
                    modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp)
                ) {
                    Text(
                        msg,
                        color    = successGreen,
                        fontSize = 13.sp,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            // ── Botón Iniciar Sesión ─────────────────────────────────────────
            Button(
                enabled  = !isLoading,
                onClick  = {
                    when {
                        email.isBlank() && password.isBlank() ->
                            showError("Ingresa tu correo y contraseña para continuar.")
                        email.isBlank() ->
                            showError("El correo electrónico es obligatorio.")
                        !Patterns.EMAIL_ADDRESS.matcher(email).matches() ->
                            showError("El correo electrónico no tiene un formato válido.")
                        password.isBlank() ->
                            showError("La contraseña es obligatoria.")
                        password.length < 6 ->
                            showError("La contraseña debe tener al menos 6 caracteres.")
                        else -> {
                            isLoading = true
                            clearMessages()
                            FirebaseAuth.getInstance()
                                .signInWithEmailAndPassword(email.trim(), password)
                                .addOnCompleteListener { task ->
                                    if (task.isSuccessful) {
                                        isLoading = false
                                        onLoginSuccess()
                                    } else {
                                        showError(traducirErrorFirebase(task.exception))
                                    }
                                }
                        }
                    }
                },
                colors   = ButtonDefaults.buttonColors(
                    containerColor         = greenPrimary,
                    disabledContainerColor = greenPrimary.copy(alpha = 0.5f)
                ),
                shape    = RoundedCornerShape(30.dp),
                modifier = Modifier.fillMaxWidth().height(55.dp)
            ) {
                if (isLoading) {
                    CircularProgressIndicator(
                        color       = Color.White,
                        strokeWidth = 2.dp,
                        modifier    = Modifier.size(22.dp)
                    )
                } else {
                    Text(
                        "Iniciar Sesión",
                        color      = Color.White,
                        fontSize   = 16.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // ════════════════════════════════════════════════════════════════
            //  SECCIÓN TELÉFONO
            // ════════════════════════════════════════════════════════════════
            if (showPhoneInput) {

                Text(
                    text     = "Formato: +573016848550 (sin espacios)",
                    fontSize = 12.sp,
                    color    = Color.Gray,
                    modifier = Modifier.fillMaxWidth().padding(bottom = 4.dp)
                )

                OutlinedTextField(
                    value           = phoneNumber,
                    onValueChange   = { phoneNumber = it },
                    label           = { Text("Número (ej: +573001112233)") },
                    singleLine      = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                    modifier        = Modifier.fillMaxWidth().padding(bottom = 8.dp),
                    colors          = OutlinedTextFieldDefaults.colors(
                        focusedTextColor     = Color.Black,
                        unfocusedTextColor   = Color.Black,
                        cursorColor          = greenPrimary,
                        focusedBorderColor   = greenPrimary,
                        unfocusedBorderColor = Color.Gray,
                        focusedLabelColor    = greenPrimary
                    )
                )

                // ── Botón Enviar SMS ─────────────────────────────────────────
                if (!showOtpInput) {
                    Button(
                        enabled  = !isLoading,
                        onClick  = {
                            val normalized = normalizePhone(phoneNumber)
                            when {
                                normalized.isBlank() ->
                                    showError("Ingresa tu número de teléfono.")
                                !normalized.startsWith("+") ->
                                    showError("Incluye el código de país. Ej: +573001112233")
                                normalized.length < 10 ->
                                    showError("El número no parece válido.")
                                else -> {
                                    isLoading = true
                                    clearMessages()
                                    Log.d("PhoneAuth", "Enviando SMS a: $normalized")
                                    val options = PhoneAuthOptions
                                        .newBuilder(FirebaseAuth.getInstance())
                                        .setPhoneNumber(normalized)
                                        .setTimeout(60L, TimeUnit.SECONDS)
                                        .setActivity(activity)
                                        .setCallbacks(phoneCallbacks)
                                        .build()
                                    PhoneAuthProvider.verifyPhoneNumber(options)
                                }
                            }
                        },
                        colors   = ButtonDefaults.buttonColors(
                            containerColor         = greenPrimary,
                            disabledContainerColor = greenPrimary.copy(alpha = 0.5f)
                        ),
                        shape    = RoundedCornerShape(30.dp),
                        modifier = Modifier.fillMaxWidth().height(50.dp)
                    ) {
                        if (isLoading) {
                            CircularProgressIndicator(
                                color       = Color.White,
                                strokeWidth = 2.dp,
                                modifier    = Modifier.size(20.dp)
                            )
                        } else {
                            Text(
                                "Enviar código SMS",
                                color      = Color.White,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                }

                // ── Campo OTP + Botón Verificar ──────────────────────────────
                if (showOtpInput) {

                    OutlinedTextField(
                        value           = otpCode,
                        onValueChange   = { otpCode = it },
                        label           = { Text("Código SMS (6 dígitos)") },
                        singleLine      = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier        = Modifier.fillMaxWidth().padding(bottom = 8.dp),
                        colors          = OutlinedTextFieldDefaults.colors(
                            focusedTextColor     = Color.Black,
                            unfocusedTextColor   = Color.Black,
                            cursorColor          = greenPrimary,
                            focusedBorderColor   = greenPrimary,
                            unfocusedBorderColor = Color.Gray,
                            focusedLabelColor    = greenPrimary
                        )
                    )

                    Button(
                        enabled  = !isLoading,
                        onClick  = {
                            when {
                                otpCode.isBlank() ->
                                    showError("Ingresa el código SMS.")
                                otpCode.length != 6 ->
                                    showError("El código debe tener 6 dígitos.")
                                verificationId == null ->
                                    showError("Error interno. Solicita el código nuevamente.")
                                else -> {
                                    isLoading = true
                                    clearMessages()
                                    val credential = PhoneAuthProvider
                                        .getCredential(verificationId!!, otpCode.trim())
                                    FirebaseAuth.getInstance()
                                        .signInWithCredential(credential)
                                        .addOnCompleteListener { task ->
                                            if (task.isSuccessful) {
                                                isLoading = false
                                                finishPhoneLogin() // ✅
                                            } else {
                                                Log.e("PhoneAuth", "OTP error", task.exception)
                                                showError(
                                                    if (task.exception?.message
                                                            ?.contains("invalid") == true)
                                                        "Código incorrecto. Verifica e intenta de nuevo."
                                                    else
                                                        traducirErrorFirebase(task.exception)
                                                )
                                            }
                                        }
                                }
                            }
                        },
                        colors   = ButtonDefaults.buttonColors(
                            containerColor         = greenPrimary,
                            disabledContainerColor = greenPrimary.copy(alpha = 0.5f)
                        ),
                        shape    = RoundedCornerShape(30.dp),
                        modifier = Modifier.fillMaxWidth().height(50.dp)
                    ) {
                        if (isLoading) {
                            CircularProgressIndicator(
                                color       = Color.White,
                                strokeWidth = 2.dp,
                                modifier    = Modifier.size(20.dp)
                            )
                        } else {
                            Text(
                                "Verificar código SMS",
                                color      = Color.White,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    TextButton(
                        onClick = {
                            showOtpInput   = false
                            otpCode        = ""
                            verificationId = null
                            clearMessages()
                        }
                    ) {
                        Text("Reenviar código", color = blueAccent, fontSize = 14.sp)
                    }

                    Spacer(modifier = Modifier.height(4.dp))
                }
            }

            // ── Toggle teléfono ──────────────────────────────────────────────
            OutlinedButton(
                onClick  = {
                    clearMessages()
                    showPhoneInput = !showPhoneInput
                    if (!showPhoneInput) {
                        showOtpInput   = false
                        phoneNumber    = ""
                        otpCode        = ""
                        verificationId = null
                    }
                },
                shape    = RoundedCornerShape(30.dp),
                modifier = Modifier.fillMaxWidth().height(55.dp)
            ) {
                Text(
                    if (showPhoneInput) "Cancelar" else "Iniciar con Teléfono",
                    color      = greenPrimary,
                    fontWeight = FontWeight.SemiBold
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            // ── Google ───────────────────────────────────────────────────────
            OutlinedButton(
                enabled  = !isLoading,
                onClick  = {
                    isLoading = true
                    clearMessages()
                    val gso = GoogleSignInOptions
                        .Builder(GoogleSignInOptions.DEFAULT_SIGN_IN)
                        .requestIdToken("398207400131-sn5lr3ckpvl421lo3r55789pj99smfia.apps.googleusercontent.com")
                        .requestEmail()
                        .build()
                    val client = GoogleSignIn.getClient(context, gso)
                    client.signOut().addOnCompleteListener {
                        googleLauncher.launch(client.signInIntent)
                    }
                },
                shape    = RoundedCornerShape(30.dp),
                modifier = Modifier.fillMaxWidth().height(55.dp)
            ) {
                Text(
                    "Iniciar con Google",
                    color      = greenPrimary,
                    fontWeight = FontWeight.SemiBold
                )
            }

            Spacer(modifier = Modifier.height(16.dp))

            // ── Registro ─────────────────────────────────────────────────────
            TextButton(onClick = onNavigateToRegister) {
                Text(
                    "¿No tienes cuenta? Regístrate",
                    color      = blueAccent,
                    fontSize   = 14.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
    }
}