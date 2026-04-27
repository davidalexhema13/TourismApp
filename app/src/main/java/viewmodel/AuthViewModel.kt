package com.turismomedellin.tourismapp.viewmodel

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.google.firebase.FirebaseNetworkException
import com.google.firebase.auth.*
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.storage.FirebaseStorage
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

fun traducirErrorAuth(exception: Exception?): String {
    val msg = exception?.message?.lowercase() ?: ""
    if (msg.contains("too many requests") || msg.contains("blocked")) {
        return "Demasiados intentos fallidos. Espera unos minutos e inténtalo de nuevo."
    }
    return when (exception) {
        is FirebaseAuthInvalidUserException -> when (exception.errorCode) {
            "ERROR_USER_DISABLED"  -> "Esta cuenta ha sido deshabilitada. Contacta soporte."
            "ERROR_USER_NOT_FOUND" -> "No existe una cuenta con este correo."
            else                   -> "Usuario no encontrado. Verifica tu correo."
        }
        is FirebaseAuthInvalidCredentialsException -> when (exception.errorCode) {
            "ERROR_WRONG_PASSWORD"     -> "Contraseña incorrecta. Inténtalo de nuevo."
            "ERROR_INVALID_EMAIL"      -> "El correo electrónico no tiene un formato válido."
            "ERROR_INVALID_CREDENTIAL" -> "Credenciales incorrectas. Verifica tu correo y contraseña."
            else                       -> "Correo o contraseña incorrectos."
        }
        is FirebaseAuthUserCollisionException -> "Ya existe una cuenta registrada con este correo."
        is FirebaseAuthWeakPasswordException  -> "La contraseña es muy débil. Usa al menos 8 caracteres, mayúsculas y números."
        is FirebaseNetworkException           -> "Sin conexión a internet. Verifica tu red e inténtalo de nuevo."
        else -> "Ocurrió un error inesperado. Inténtalo de nuevo."
    }
}

class AuthViewModel : ViewModel() {

    private val auth: FirebaseAuth = FirebaseAuth.getInstance()

    private val _isLoading    = MutableStateFlow(false)
    val isLoading: StateFlow<Boolean> = _isLoading

    private val _isAdmin      = MutableStateFlow(false)
    val isAdmin: StateFlow<Boolean> = _isAdmin

    private val _userName     = MutableStateFlow("")
    val userName: StateFlow<String> = _userName

    private val _userPhotoUrl = MutableStateFlow("")
    val userPhotoUrl: StateFlow<String> = _userPhotoUrl

    // ─────────────────────────────────────────────────────────────────────────
    // Registrar usuario con email/password
    // ─────────────────────────────────────────────────────────────────────────
    fun registerUser(
        name: String,
        email: String,
        password: String,
        onResult: (Boolean, String?) -> Unit
    ) {
        viewModelScope.launch {
            _isLoading.value = true
            auth.createUserWithEmailAndPassword(email, password)
                .addOnCompleteListener { task ->
                    if (task.isSuccessful) {
                        val uid = auth.currentUser!!.uid
                        val userData = hashMapOf(
                            "name"  to name,
                            "email" to email,
                            "photo" to "",
                            "role"  to "user"
                        )
                        FirebaseFirestore.getInstance()
                            .collection("users")
                            .document(uid)
                            .set(userData)
                            .addOnSuccessListener {
                                _isLoading.value = false
                                onResult(true, null)
                            }
                            .addOnFailureListener {
                                _isLoading.value = false
                                onResult(false, "Cuenta creada pero no se pudo guardar tu perfil. Inténtalo de nuevo.")
                            }
                    } else {
                        _isLoading.value = false
                        onResult(false, traducirErrorAuth(task.exception))
                    }
                }
        }
    }

    // ─────────────────────────────────────────────────────────────────────────
    // Login con email/password
    // ─────────────────────────────────────────────────────────────────────────
    fun loginUser(email: String, password: String, onResult: (Boolean, String?) -> Unit) {
        viewModelScope.launch {
            _isLoading.value = true
            auth.signInWithEmailAndPassword(email, password)
                .addOnCompleteListener { task ->
                    _isLoading.value = false
                    if (task.isSuccessful) {
                        loadUserRole()
                        onResult(true, null)
                    } else {
                        onResult(false, traducirErrorAuth(task.exception))
                    }
                }
        }
    }

    // ─────────────────────────────────────────────────────────────────────────
    // Cerrar sesión
    // ─────────────────────────────────────────────────────────────────────────
    fun logout() {
        auth.signOut()
        _isAdmin.value      = false
        _userName.value     = ""
        _userPhotoUrl.value = ""
    }

    fun getCurrentUser() = auth.currentUser

    // ─────────────────────────────────────────────────────────────────────────
    // Cargar rol, nombre y foto desde Firestore
    // ─────────────────────────────────────────────────────────────────────────
    fun loadUserRole() {
        val uid = auth.currentUser?.uid ?: return
        FirebaseFirestore.getInstance()
            .collection("users")
            .document(uid)
            .get()
            .addOnSuccessListener { doc ->
                _isAdmin.value      = (doc.getString("role") ?: "user") == "admin"
                _userName.value     = doc.getString("name")  ?: ""
                _userPhotoUrl.value = doc.getString("photo") ?: ""
            }
    }

    // ─────────────────────────────────────────────────────────────────────────
    // Guardar usuario de Google en Firestore si es la primera vez
    // ─────────────────────────────────────────────────────────────────────────
    fun saveGoogleUserIfNew(
        name: String,
        email: String,
        photoUrl: String,
        onResult: () -> Unit
    ) {
        val uid = auth.currentUser?.uid ?: return
        val db  = FirebaseFirestore.getInstance()

        db.collection("users").document(uid).get()
            .addOnSuccessListener { doc ->
                if (!doc.exists()) {
                    val userData = hashMapOf(
                        "name"  to name,
                        "email" to email,
                        "photo" to photoUrl,
                        "role"  to "user"
                    )
                    db.collection("users").document(uid)
                        .set(userData)
                        .addOnSuccessListener {
                            _userName.value     = name
                            _userPhotoUrl.value = photoUrl
                            onResult()
                        }
                        .addOnFailureListener { onResult() }
                } else {
                    _isAdmin.value      = (doc.getString("role") ?: "user") == "admin"
                    _userName.value     = doc.getString("name")  ?: name
                    _userPhotoUrl.value = doc.getString("photo") ?: photoUrl
                    onResult()
                }
            }
            .addOnFailureListener { onResult() }
    }

    // ─────────────────────────────────────────────────────────────────────────
    // Guardar usuario de Teléfono en Firestore si es la primera vez.
    // Usa el número de teléfono como nombre por defecto.
    // ─────────────────────────────────────────────────────────────────────────
    fun savePhoneUserIfNew(
        phoneNumber: String,
        onResult: () -> Unit
    ) {
        val uid = auth.currentUser?.uid ?: return
        val db  = FirebaseFirestore.getInstance()

        db.collection("users").document(uid).get()
            .addOnSuccessListener { doc ->
                if (!doc.exists()) {
                    // Primera vez → crear documento con el número como nombre
                    val userData = hashMapOf(
                        "name"  to phoneNumber,
                        "email" to "",
                        "photo" to "",
                        "role"  to "user"
                    )
                    db.collection("users").document(uid)
                        .set(userData)
                        .addOnSuccessListener {
                            _userName.value     = phoneNumber
                            _userPhotoUrl.value = ""
                            onResult()
                        }
                        .addOnFailureListener { onResult() }
                } else {
                    // Ya existe → solo cargar datos
                    _isAdmin.value      = (doc.getString("role") ?: "user") == "admin"
                    _userName.value     = doc.getString("name")  ?: phoneNumber
                    _userPhotoUrl.value = doc.getString("photo") ?: ""
                    onResult()
                }
            }
            .addOnFailureListener { onResult() }
    }

    // ─────────────────────────────────────────────────────────────────────────
    // Subir foto de perfil a Storage y guardar URL en Firestore
    // ─────────────────────────────────────────────────────────────────────────
    fun uploadProfilePhoto(uri: Uri, onResult: (Boolean) -> Unit) {
        val uid = auth.currentUser?.uid ?: return
        val storageRef = FirebaseStorage.getInstance()
            .reference
            .child("profile_photos/$uid.jpg")

        storageRef.putFile(uri)
            .addOnSuccessListener {
                storageRef.downloadUrl.addOnSuccessListener { downloadUrl ->
                    FirebaseFirestore.getInstance()
                        .collection("users")
                        .document(uid)
                        .update("photo", downloadUrl.toString())
                        .addOnSuccessListener {
                            _userPhotoUrl.value = downloadUrl.toString()
                            onResult(true)
                        }
                        .addOnFailureListener { onResult(false) }
                }
            }
            .addOnFailureListener { onResult(false) }
    }
}