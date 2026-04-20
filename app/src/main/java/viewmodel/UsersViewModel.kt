package com.turismomedellin.tourismapp.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

data class UserModel(
    val id: String = "",
    val name: String = "",
    val email: String = "",
    val role: String = ""
)

class UsersViewModel : ViewModel() {

    private val db = FirebaseFirestore.getInstance()

    private val _users = MutableStateFlow<List<UserModel>>(emptyList())
    val users: StateFlow<List<UserModel>> = _users

    init {
        loadUsers()
    }

    /** Cargar todos los usuarios */
    fun loadUsers() {
        viewModelScope.launch {
            db.collection("users")
                .addSnapshotListener { snapshot, error ->
                    if (error != null || snapshot == null) return@addSnapshotListener

                    val list = snapshot.documents.map { doc ->
                        UserModel(
                            id = doc.id,
                            name = doc.getString("name") ?: "",
                            email = doc.getString("email") ?: "",
                            role = doc.getString("role") ?: "user"
                        )
                    }

                    _users.value = list
                }
        }
    }

    /** Convertir usuario normal en ADMIN */
    fun setAdmin(uid: String) {
        db.collection("users").document(uid)
            .update("role", "admin")
    }

    /** Convertir ADMIN en usuario normal */
    fun removeAdmin(uid: String) {
        db.collection("users").document(uid)
            .update("role", "user")
    }
}
