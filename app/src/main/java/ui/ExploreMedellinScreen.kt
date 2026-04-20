package com.turismomedellin.tourismapp.ui

import android.util.Log
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import com.google.firebase.auth.FirebaseAuth
import com.turismomedellin.tourismapp.viewmodel.TouristPlacesViewModel

@Composable
fun ExploreMedellinScreen(
    viewModel: TouristPlacesViewModel,
    navController: NavController
) {

    val places by viewModel.places.collectAsState()
    val categorias by viewModel.categorias.collectAsState()

    val currentUser = FirebaseAuth.getInstance().currentUser
    val uid = currentUser?.uid

    LaunchedEffect(Unit) {
        viewModel.cargarLugares()
        viewModel.cargarCategorias()
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
    ) {

        // -----------------------------
        // CATEGORIAS
        // -----------------------------
        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.padding(bottom = 16.dp)
        ) {

            items(categorias) { categoria ->

                Card(
                    modifier = Modifier.clickable {
                        viewModel.cargarLugares() // luego podemos filtrar aquí 🔥
                    }
                ) {
                    Text(
                        text = categoria.nombre,
                        modifier = Modifier.padding(12.dp)
                    )
                }
            }
        }

        // -----------------------------
        // LISTA DE LUGARES
        // -----------------------------
        if (places.isEmpty()) {

            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                Text("Cargando lugares...")
            }

        } else {

            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {

                items(places) { place ->

                    Card(
                        modifier = Modifier.fillMaxWidth()
                    ) {

                        Column {

                            TouristPlaceItem(
                                place = place,
                                onClick = {
                                    navController.navigate("detalle/${place.id}")
                                }
                            )

                            // ❤️ FAVORITO
                            Text(
                                text = "❤️",
                                modifier = Modifier
                                    .padding(12.dp)
                                    .clickable {

                                        if (uid != null) {

                                            Log.d("FAVORITO", "Usuario: $uid Lugar: ${place.id}")

                                            val placeId = place.id.toIntOrNull() ?: 0

                                            viewModel.agregarFavorito(
                                                uid,
                                                placeId
                                            )

                                        } else {
                                            Log.e("FAVORITO", "Usuario no logueado")
                                        }
                                    }
                            )
                        }
                    }
                }
            }
        }
    }
}
