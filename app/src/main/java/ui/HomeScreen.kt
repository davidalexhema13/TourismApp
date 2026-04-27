package com.turismomedellin.tourismapp.ui

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.google.android.gms.maps.GoogleMapOptions
import com.google.android.gms.maps.model.CameraPosition
import com.google.android.gms.maps.model.LatLng
import com.google.maps.android.compose.GoogleMap
import com.google.maps.android.compose.MapProperties
import com.google.maps.android.compose.MapUiSettings
import com.google.maps.android.compose.rememberCameraPositionState

// ── Paleta ────────────────────────────────────────────────────
private val Verde1   = Color(0xFF0B2318)
private val Verde2   = Color(0xFF1B4332)
private val Verde3   = Color(0xFF2D6A4F)
private val Menta    = Color(0xFF52B788)
private val Coral    = Color(0xFFE76F51)
private val Azul     = Color(0xFF457B9D)
private val Glass    = Color(0xFFFFFFFF)

@Composable
fun HomeScreen(
    onExplorar:  () -> Unit,
    onFavoritos: () -> Unit,
    onPerfil:    () -> Unit
) {
    val medellin    = LatLng(6.2442, -75.5812)
    val cameraState = rememberCameraPositionState {
        position = CameraPosition.fromLatLngZoom(medellin, 12.8f)
    }

    Box(modifier = Modifier.fillMaxSize()) {

        // ── Mapa de fondo ─────────────────────────────────────
        GoogleMap(
            modifier                = Modifier.fillMaxSize(),
            cameraPositionState     = cameraState,
            googleMapOptionsFactory = { GoogleMapOptions().mapId("a5db3083a819cbed1147a4c7") },
            properties              = MapProperties(),
            uiSettings              = MapUiSettings(
                zoomControlsEnabled     = false,
                myLocationButtonEnabled = false,
                mapToolbarEnabled       = false,
                scrollGesturesEnabled   = true,
                zoomGesturesEnabled     = true
            )
        )

        // ── Gradiente superior ────────────────────────────────
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(220.dp)
                .background(
                    Brush.verticalGradient(
                        colorStops = arrayOf(
                            0.0f to Verde1.copy(alpha = 0.97f),
                            0.6f to Verde2.copy(alpha = 0.70f),
                            1.0f to Color.Transparent
                        )
                    )
                )
        )

        // ── Gradiente inferior ────────────────────────────────
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(300.dp)
                .align(Alignment.BottomCenter)
                .background(
                    Brush.verticalGradient(
                        colorStops = arrayOf(
                            0.0f to Color.Transparent,
                            0.35f to Verde1.copy(alpha = 0.82f),
                            1.0f to Verde1.copy(alpha = 0.98f)
                        )
                    )
                )
        )

        // ── Contenido superior ────────────────────────────────
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(horizontal = 22.dp, vertical = 18.dp)
        ) {
            // Fila: título + avatar
            Row(
                modifier              = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment     = Alignment.Top
            ) {
                Column {
                    Text(
                        text       = "Bienvenido a",
                        fontSize   = 13.sp,
                        color      = Menta.copy(alpha = 0.9f),
                        fontWeight = FontWeight.Medium,
                        letterSpacing = 1.sp
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text          = "Medellín",
                        fontSize      = 34.sp,
                        color         = Color.White,
                        fontWeight    = FontWeight.ExtraBold,
                        letterSpacing = (-1).sp,
                        lineHeight    = 36.sp
                    )
                    Text(
                        text      = "La ciudad de la eterna primavera",
                        fontSize  = 12.sp,
                        color     = Color.White.copy(alpha = 0.55f),
                        letterSpacing = 0.2.sp
                    )
                }

                // Avatar / botón perfil
                Box(
                    modifier = Modifier
                        .padding(top = 4.dp)
                        .size(44.dp)
                        .clip(CircleShape)
                        .background(
                            Brush.radialGradient(listOf(Menta.copy(alpha = 0.3f), Verde3.copy(alpha = 0.5f)))
                        )
                        .clickable(
                            indication        = null,
                            interactionSource = remember { MutableInteractionSource() }
                        ) { onPerfil() },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        Icons.Default.Person, null,
                        tint     = Color.White,
                        modifier = Modifier.size(22.dp)
                    )
                }
            }

            Spacer(Modifier.height(18.dp))

            // ── Barra de búsqueda decorativa ──────────────────
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(Color.White.copy(alpha = 0.10f))
                    .clickable(
                        indication        = null,
                        interactionSource = remember { MutableInteractionSource() }
                    ) { onExplorar() }
                    .padding(horizontal = 16.dp, vertical = 13.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    Icons.Default.Search, null,
                    tint     = Menta,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(Modifier.width(10.dp))
                Text(
                    "Buscar lugares, parques, restaurantes...",
                    fontSize  = 13.sp,
                    color     = Color.White.copy(alpha = 0.5f)
                )
            }
        }

        // ── Panel inferior ────────────────────────────────────
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(horizontal = 20.dp, vertical = 20.dp)
        ) {
            // Etiqueta
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier          = Modifier.padding(bottom = 16.dp, start = 2.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(6.dp)
                        .clip(CircleShape)
                        .background(Menta)
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    text       = "¿Qué quieres hacer hoy?",
                    fontSize   = 16.sp,
                    fontWeight = FontWeight.Bold,
                    color      = Color.White
                )
            }

            // Tarjeta principal grande — Explorar
            PremiumBoton(
                modifier  = Modifier
                    .fillMaxWidth()
                    .height(76.dp),
                icono     = Icons.Default.Search,
                titulo    = "Explorar Medellín",
                subtitulo = "Descubre parques, miradores y más",
                gradiente = Brush.horizontalGradient(listOf(Verde3, Menta.copy(alpha = 0.9f))),
                iconoBg   = Menta,
                onClick   = onExplorar
            )

            Spacer(Modifier.height(10.dp))

            // Dos tarjetas secundarias
            Row(
                modifier              = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                PremiumBoton(
                    modifier  = Modifier
                        .weight(1f)
                        .height(72.dp),
                    icono     = Icons.Default.Favorite,
                    titulo    = "Favoritos",
                    subtitulo = "Tus lugares",
                    gradiente = Brush.horizontalGradient(
                        listOf(Color(0xFF7B2D3A), Coral.copy(alpha = 0.85f))
                    ),
                    iconoBg   = Coral,
                    onClick   = onFavoritos
                )
                PremiumBoton(
                    modifier  = Modifier
                        .weight(1f)
                        .height(72.dp),
                    icono     = Icons.Default.Person,
                    titulo    = "Mi perfil",
                    subtitulo = "Tu cuenta",
                    gradiente = Brush.horizontalGradient(
                        listOf(Color(0xFF1A3A4F), Azul.copy(alpha = 0.85f))
                    ),
                    iconoBg   = Azul,
                    onClick   = onPerfil
                )
            }

            Spacer(Modifier.height(6.dp))

            // Indicador de ciudad
            Row(
                modifier              = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment     = Alignment.CenterVertically
            ) {
                Icon(
                    Icons.Default.LocationOn, null,
                    tint     = Menta.copy(alpha = 0.7f),
                    modifier = Modifier.size(12.dp)
                )
                Spacer(Modifier.width(4.dp))
                Text(
                    "Medellín, Antioquia · Colombia",
                    fontSize  = 10.sp,
                    color     = Color.White.copy(alpha = 0.35f),
                    textAlign = TextAlign.Center
                )
            }
        }
    }
}

// ── Botón premium con gradiente y animación de press ─────────
@Composable
fun PremiumBoton(
    modifier:  Modifier,
    icono:     ImageVector,
    titulo:    String,
    subtitulo: String,
    gradiente: Brush,
    iconoBg:   Color,
    onClick:   () -> Unit
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed         by interactionSource.collectIsPressedAsState()
    val scale             by animateFloatAsState(
        targetValue   = if (isPressed) 0.96f else 1f,
        animationSpec = spring(dampingRatio = 0.5f, stiffness = 600f),
        label         = "scale"
    )

    Box(
        modifier = modifier
            .graphicsLayer { scaleX = scale; scaleY = scale }
            .shadow(elevation = 12.dp, shape = RoundedCornerShape(20.dp), clip = false)
            .clip(RoundedCornerShape(20.dp))
            .background(gradiente)
            .clickable(
                interactionSource = interactionSource,
                indication        = null
            ) { onClick() }
            .padding(horizontal = 18.dp),
        contentAlignment = Alignment.CenterStart
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            // Ícono con fondo circular semitransparente
            Box(
                modifier         = Modifier
                    .size(42.dp)
                    .clip(CircleShape)
                    .background(Color.White.copy(alpha = 0.18f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector        = icono,
                    contentDescription = titulo,
                    tint               = Color.White,
                    modifier           = Modifier.size(20.dp)
                )
            }
            Spacer(Modifier.width(14.dp))
            Column {
                Text(
                    text       = titulo,
                    fontSize   = 14.sp,
                    fontWeight = FontWeight.Bold,
                    color      = Color.White,
                    letterSpacing = (-0.2).sp
                )
                Text(
                    text     = subtitulo,
                    fontSize = 11.sp,
                    color    = Color.White.copy(alpha = 0.65f)
                )
            }
        }

        // Decoración: círculo grande semitransparente a la derecha
        Box(
            modifier = Modifier
                .size(90.dp)
                .align(Alignment.CenterEnd)
                .offset(x = 20.dp)
                .clip(CircleShape)
                .background(Color.White.copy(alpha = 0.06f))
        )
        Box(
            modifier = Modifier
                .size(55.dp)
                .align(Alignment.CenterEnd)
                .offset(x = (-10).dp)
                .clip(CircleShape)
                .background(Color.White.copy(alpha = 0.05f))
        )
    }
}