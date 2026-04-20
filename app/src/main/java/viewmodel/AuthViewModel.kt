package com.turismomedellin.tourismapp.viewmodel

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.storage.FirebaseStorage
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

class AuthViewModel : ViewModel() {

    private val auth: FirebaseAuth = FirebaseAuth.getInstance()

    private val _isLoading = MutableStateFlow(false)
    val isLoading: StateFlow<Boolean> = _isLoading

    private val _isAdmin = MutableStateFlow(false)
    val isAdmin: StateFlow<Boolean> = _isAdmin

    private val _userName = MutableStateFlow("")
    val userName: StateFlow<String> = _userName

    private val _userPhotoUrl = MutableStateFlow("")
    val userPhotoUrl: StateFlow<String> = _userPhotoUrl

    /**
     * Registrar usuario
     */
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
                            "name" to name,
                            "email" to email,
                            "photo" to "",
                            "role" to "user"
                        )
                        FirebaseFirestore.getInstance()
                            .collection("users")
                            .document(uid)
                            .set(userData)
                            .addOnSuccessListener {
                                _isLoading.value = false
                                onResult(true, null)
                            }
                            .addOnFailureListener { e ->
                                _isLoading.value = false
                                onResult(false, e.message)
                            }
                    } else {
                        _isLoading.value = false
                        onResult(false, task.exception?.message)
                    }
                }
        }
    }

    /**
     * Login
     */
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
                        onResult(false, task.exception?.message)
                    }
                }
        }
    }

    fun logout() {
        auth.signOut()
        _isAdmin.value = false
        _userName.value = ""
        _userPhotoUrl.value = ""
    }

    fun getCurrentUser() = auth.currentUser

    /**
     * Cargar rol, nombre Y foto del usuario
     */
    fun loadUserRole() {
        val uid = auth.currentUser?.uid ?: return

        FirebaseFirestore.getInstance()
            .collection("users")
            .document(uid)
            .get()
            .addOnSuccessListener { doc ->
                _isAdmin.value = (doc.getString("role") ?: "user") == "admin"
                _userName.value = doc.getString("name") ?: ""
                _userPhotoUrl.value = doc.getString("photo") ?: ""
            }
    }

    /**
     * Subir foto a Storage y guardar URL en Firestore
     */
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