package com.turismomedellin.tourismapp.ui

import androidx.compose.foundation.layout.*
import androidx.compose.material3.Card
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.google.android.gms.maps.model.CameraPosition
import com.google.android.gms.maps.model.LatLng
import com.google.maps.android.compose.*
import com.turismomedellin.tourismapp.model.TouristPlace
import com.turismomedellin.tourismapp.viewmodel.TouristPlacesViewModel

@Composable
fun TouristPlacesMapScreen(
    viewModel: TouristPlacesViewModel,
    selectedPlaceId: String?
) {

    val places by viewModel.places.collectAsState()

    var selectedPlace by remember { mutableStateOf<TouristPlace?>(null) }

    LaunchedEffect(Unit) {
        viewModel.cargarLugares()
    }

    val cameraPositionState = rememberCameraPositionState {
        position = CameraPosition.fromLatLngZoom(
            LatLng(6.2442, -75.5812),
            12f
        )
    }

    Box(modifier = Modifier.fillMaxSize()) {

        // -------------------------
        // MAPA
        // -------------------------

        GoogleMap(
            modifier = Modifier.fillMaxSize(),
            cameraPositionState = cameraPositionState
        ) {

            places.forEach { place ->

                if (place.latitude != null && place.longitude != null) {

                    val location = LatLng(place.latitude, place.longitude)

                    Marker(
                        state = MarkerState(position = location),
                        title = place.name,
                        snippet = place.description,
                        onClick = {

                            selectedPlace = place // 🔥 AQUÍ GUARDAMOS EL SELECCIONADO
                            false
                        }
                    )
                }
            }
        }

        // -------------------------
        // CARD TIPO AIRBNB (ABAJO)
        // -------------------------

        selectedPlace?.let { place ->

            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp)
                    .align(androidx.compose.ui.Alignment.BottomCenter)
            ) {

                Column {

                    // 🔥 AQUÍ USAMOS TU CARRUSEL
                    TouristPlaceItem(
                        place = place,
                        onClick = {}
                    )

                }
            }
        }
    }
}