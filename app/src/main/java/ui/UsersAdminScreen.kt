package com.turismomedellin.tourismapp.ui

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.turismomedellin.tourismapp.viewmodel.UsersViewModel
import com.turismomedellin.tourismapp.viewmodel.UserModel

@Composable
fun UsersAdminScreen(
    usersViewModel: UsersViewModel = viewModel()
) {
    val users by usersViewModel.users.collectAsState()

    Column(modifier = Modifier.padding(16.dp)) {

        Text("Administrar Usuarios", style = MaterialTheme.typography.titleLarge)

        Spacer(modifier = Modifier.height(16.dp))

        LazyColumn {
            items(users) { user ->
                UserItem(
                    user = user,
                    onSetAdmin = { usersViewModel.setAdmin(user.id) },
                    onRemoveAdmin = { usersViewModel.removeAdmin(user.id) }
                )
            }
        }
    }
}

@Composable
fun UserItem(
    user: UserModel,
    onSetAdmin: () -> Unit,
    onRemoveAdmin: () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text("Nombre: ${user.name}")
            Text("Correo: ${user.email}")
            Text("Rol: ${user.role}")

            Row(Modifier.padding(top = 8.dp)) {
                if (user.role != "admin") {
                    Button(onClick = onSetAdmin) {
                        Text("Hacer Admin")
                    }
                } else {
                    OutlinedButton(onClick = onRemoveAdmin) {
                        Text("Quitar Admin")
                    }
                }
            }
        }
    }
}
