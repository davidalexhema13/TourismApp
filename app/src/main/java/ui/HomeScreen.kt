package com.turismomedellin.tourismapp.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.google.android.gms.maps.GoogleMapOptions
import com.google.android.gms.maps.model.CameraPosition
import com.google.android.gms.maps.model.LatLng
import com.google.maps.android.compose.GoogleMap
import com.google.maps.android.compose.MapProperties
import com.google.maps.android.compose.MapUiSettings
import com.google.maps.android.compose.rememberCameraPositionState

@Composable
fun HomeScreen(
    onExplorar: () -> Unit,
    onFavoritos: () -> Unit,
    onPerfil: () -> Unit
) {
    val medellin = LatLng(6.2442, -75.5812)
    val cameraState = rememberCameraPositionState {
        position = CameraPosition.fromLatLngZoom(medellin, 12f)
    }

    Box(modifier = Modifier.fillMaxSize()) {

        // Mapa de fondo
        GoogleMap(
            modifier = Modifier.fillMaxSize(),
            cameraPositionState = cameraState,
            googleMapOptionsFactory = {
                GoogleMapOptions().mapId("a5db3083a819cbed1147a4c7")
            },
            properties = MapProperties(),
            uiSettings = MapUiSettings(
                zoomControlsEnabled = false,
                myLocationButtonEnabled = false,
                mapToolbarEnabled = false,
                scrollGesturesEnabled = true,
                zoomGesturesEnabled = true
            )
        )

        // Overlay gradiente arriba
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(180.dp)
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            Color(0xFF1B4332).copy(alpha = 0.85f),
                            Color.Transparent
                        )
                    )
                )
        )

        // Texto bienvenida arriba
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(horizontal = 24.dp, vertical = 20.dp)
        ) {
            Text(
                text = "Bienvenido a",
                fontSize = 14.sp,
                color = Color.White.copy(alpha = 0.8f),
                fontWeight = FontWeight.Normal
            )
            Text(
                text = "Medellín",
                fontSize = 32.sp,
                color = Color.White,
                fontWeight = FontWeight.Bold,
                letterSpacing = (-0.5).sp
            )
            Text(
                text = "La ciudad de la eterna primavera",
                fontSize = 13.sp,
                color = Color.White.copy(alpha = 0.7f)
            )
        }

        // Overlay gradiente abajo
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(220.dp)
                .align(Alignment.BottomCenter)
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            Color.Transparent,
                            Color(0xFF1B4332).copy(alpha = 0.95f)
                        )
                    )
                )
        )

        // Barra inferior con botones
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(horizontal = 24.dp, vertical = 24.dp)
        ) {
            // Texto descriptivo
            Text(
                text = "¿Que quieres hacer hoy?",
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                color = Color.White,
                modifier = Modifier.padding(bottom = 16.dp)
            )

            // Botones de acción
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                BotonAccion(
                    modifier = Modifier.weight(1f),
                    icono = Icons.Default.Search,
                    titulo = "Explorar",
                    subtitulo = "Descubre lugares",
                    color = Color(0xFF52B788),
                    onClick = onExplorar
                )
                BotonAccion(
                    modifier = Modifier.weight(1f),
                    icono = Icons.Default.Favorite,
                    titulo = "Favoritos",
                    subtitulo = "Tus lugares",
                    color = Color(0xFFE76F51),
                    onClick = onFavoritos
                )
                BotonAccion(
                    modifier = Modifier.weight(1f),
                    icono = Icons.Default.Person,
                    titulo = "Perfil",
                    subtitulo = "Tu cuenta",
                    color = Color(0xFF457B9D),
                    onClick = onPerfil
                )
            }
        }
    }
}

@Composable
fun BotonAccion(
    modifier: Modifier = Modifier,
    icono: ImageVector,
    titulo: String,
    subtitulo: String,
    color: Color,
    onClick: () -> Unit
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(20.dp))
            .background(Color.White.copy(alpha = 0.15f))
            .clickable { onClick() }
            .padding(vertical = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier
                .size(52.dp)
                .clip(CircleShape)
                .background(color),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icono,
                contentDescription = titulo,
                tint = Color.White,
                modifier = Modifier.size(24.dp)
            )
        }
        Spacer(Modifier.height(8.dp))
        Text(
            text = titulo,
            fontSize = 13.sp,
            fontWeight = FontWeight.Bold,
            color = Color.White
        )
        Text(
            text = subtitulo,
            fontSize = 10.sp,
            color = Color.White.copy(alpha = 0.7f)
        )
    }
}