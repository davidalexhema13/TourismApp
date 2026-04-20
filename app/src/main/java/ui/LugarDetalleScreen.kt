package com.turismomedellin.tourismapp.ui

import androidx.compose.ui.draw.shadow
import androidx.compose.foundation.layout.Arrangement
import android.Manifest
import android.content.pm.PackageManager
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.DirectionsCar
import androidx.compose.material.icons.filled.DirectionsWalk
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.lifecycle.viewmodel.compose.viewModel
import coil.compose.AsyncImage
import com.google.android.gms.location.LocationServices
import com.google.android.gms.maps.CameraUpdateFactory
import com.google.android.gms.maps.GoogleMapOptions
import com.google.android.gms.maps.model.BitmapDescriptorFactory
import com.google.android.gms.maps.model.CameraPosition
import com.google.android.gms.maps.model.LatLng
import com.google.firebase.auth.FirebaseAuth
import com.google.maps.android.PolyUtil
import com.google.maps.android.compose.*
import com.turismomedellin.tourismapp.model.Lugar
import com.turismomedellin.tourismapp.ui.model.RetrofitClient
import com.turismomedellin.tourismapp.viewmodel.LugaresViewModel
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import retrofit2.await


@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LugarDetalleScreen(
    lugarId: Int,
    onBack: () -> Unit,
    lugaresViewModel: LugaresViewModel = viewModel()
) {
    val context = LocalContext.current
    val uid     = FirebaseAuth.getInstance().currentUser?.uid

    // ── Estado ────────────────────────────────────────────────
    var lugar        by remember { mutableStateOf<Lugar?>(null) }
    var imagenes     by remember { mutableStateOf<List<String>>(emptyList()) }
    var paginaActual by remember { mutableIntStateOf(0) }
    var cargando     by remember { mutableStateOf(true) }

    // ── Ruta ─────────────────────────────────────────────────
    var modoTransporte by remember { mutableStateOf(ModoTransporte.CARRO) }
    var rutaPoints     by remember { mutableStateOf<List<LatLng>>(emptyList()) }
    var distancia      by remember { mutableStateOf<String?>(null) }
    var duracion       by remember { mutableStateOf<String?>(null) }
    var cargandoRuta   by remember { mutableStateOf(false) }
    var errorRuta      by remember { mutableStateOf<String?>(null) }

    val favoritos  by lugaresViewModel.favoritos.collectAsState()
    val visitados  by lugaresViewModel.visitados.collectAsState()
    val categorias by lugaresViewModel.categorias.collectAsState()

    val esFavorito  = favoritos.contains(lugarId)
    val esVisitado  = visitados.contains(lugarId)

    val apiKey = "AIzaSyDnc84dNeFcOcOauzCLpJEhDL-WBb8qXE0"

    // ── Cargar datos ──────────────────────────────────────────
    LaunchedEffect(lugarId) {
        cargando = true
        try {
            // Buscar el lugar en la lista cargada del ViewModel
            lugar = lugaresViewModel.lugares.value.firstOrNull { it.id == lugarId }
            // Cargar imágenes extra
            val imgs = RetrofitClient.apiService.obtenerImagenesLugar(lugarId).await()
            imagenes = imgs.map { it.imagen_url }.ifEmpty {
                listOf(lugar?.imagen_url ?: "")
            }
        } catch (_: Exception) {
            imagenes = listOf(lugar?.imagen_url ?: "")
        } finally {
            cargando = false
        }
    }

    LaunchedEffect(uid) {
        if (uid != null) {
            lugaresViewModel.cargarFavoritos(uid)
            lugaresViewModel.cargarVisitados(uid)
        }
    }

    // ── Limpiar ruta al cambiar modo ──────────────────────────
    LaunchedEffect(modoTransporte) {
        if (distancia != null) {
            distancia  = null
            duracion   = null
            rutaPoints = emptyList()
        }
    }

    fun solicitarRuta() {
        if (lugar == null) return
        if (ContextCompat.checkSelfPermission(
                context, Manifest.permission.ACCESS_FINE_LOCATION
            ) != PackageManager.PERMISSION_GRANTED
        ) { errorRuta = "Se necesita permiso de ubicación"; return }

        cargandoRuta = true; errorRuta = null

        LocationServices.getFusedLocationProviderClient(context).lastLocation
            .addOnSuccessListener { loc ->
                if (loc == null) {
                    cargandoRuta = false
                    errorRuta    = "No se pudo obtener tu ubicación"
                    return@addOnSuccessListener
                }
                val origin      = "${loc.latitude},${loc.longitude}"
                val destination = "${lugar!!.latitud},${lugar!!.longitud}"
                CoroutineScope(Dispatchers.IO).launch {
                    try {
                        val response = RetrofitClient.directionsApi.getDirections(
                            origin      = origin,
                            destination = destination,
                            mode        = modoTransporte.apiValue,
                            apiKey      = apiKey
                        )
                        withContext(Dispatchers.Main) {
                            if (response.status == "OK" && response.routes.isNotEmpty()) {
                                val leg      = response.routes[0].legs[0]
                                distancia    = leg.distance.text
                                duracion     = leg.duration.text
                                cargandoRuta = false
                                rutaPoints   = PolyUtil.decode(response.routes[0].overview_polyline.points)
                            } else {
                                cargandoRuta = false
                                errorRuta    = "No se encontró ruta (${response.status})"
                            }
                        }
                    } catch (e: Exception) {
                        withContext(Dispatchers.Main) {
                            cargandoRuta = false
                            errorRuta    = "Error: ${e.message}"
                        }
                    }
                }
            }
            .addOnFailureListener { cargandoRuta = false; errorRuta = "Error al acceder a la ubicación" }
    }

    if (cargando || lugar == null) {
        Box(Modifier.fillMaxSize(), Alignment.Center) {
            CircularProgressIndicator(color = Color(0xFF2D6A4F))
        }
        return
    }

    val l               = lugar!!
    val listaImagenes   = if (imagenes.isEmpty()) listOf(l.imagen_url ?: "") else imagenes
    val nombreCategoria = categorias.firstOrNull { it.id == l.categoria_id }?.nombre
        ?: "Categoría ${l.categoria_id}"
    val colorCategoria  = colorPorCategoriaId(l.categoria_id)

    val cameraState = rememberCameraPositionState {
        position = CameraPosition.fromLatLngZoom(LatLng(l.latitud, l.longitud), 15f)
    }

    Box(modifier = Modifier.fillMaxSize().background(Color(0xFFF8F8F8))) {

        Column(modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {

            // ── Carrusel de imágenes ──────────────────────────
            Box(modifier = Modifier.fillMaxWidth().height(300.dp)) {
                AsyncImage(
                    model              = listaImagenes.getOrNull(paginaActual) ?: "",
                    contentDescription = l.nombre,
                    contentScale       = ContentScale.Crop,
                    modifier           = Modifier.fillMaxSize()
                )

                // Gradiente inferior
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(120.dp)
                        .align(Alignment.BottomCenter)
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(Color.Transparent, Color.Black.copy(alpha = 0.6f))
                            )
                        )
                )

                // Flechas carrusel
                if (paginaActual > 0) Box(
                    modifier         = Modifier.align(Alignment.CenterStart).padding(start = 12.dp)
                        .size(36.dp).clip(CircleShape).background(Color.Black.copy(alpha = 0.4f))
                        .clickable { paginaActual-- },
                    contentAlignment = Alignment.Center
                ) { Text("‹", fontSize = 22.sp, color = Color.White) }

                if (paginaActual < listaImagenes.size - 1) Box(
                    modifier         = Modifier.align(Alignment.CenterEnd).padding(end = 12.dp)
                        .size(36.dp).clip(CircleShape).background(Color.Black.copy(alpha = 0.4f))
                        .clickable { paginaActual++ },
                    contentAlignment = Alignment.Center
                ) { Text("›", fontSize = 22.sp, color = Color.White) }

                // Indicadores de página
                if (listaImagenes.size > 1) Row(
                    modifier              = Modifier.align(Alignment.BottomCenter).padding(bottom = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    listaImagenes.forEachIndexed { i, _ ->
                        Box(
                            modifier = Modifier
                                .size(if (i == paginaActual) 9.dp else 6.dp)
                                .clip(CircleShape)
                                .background(if (i == paginaActual) Color.White else Color.White.copy(alpha = 0.5f))
                        )
                    }
                }

                // Badge categoría
                Box(
                    modifier = Modifier.align(Alignment.BottomStart).padding(16.dp)
                        .clip(RoundedCornerShape(999.dp)).background(colorCategoria)
                        .padding(horizontal = 12.dp, vertical = 5.dp)
                ) {
                    Text(nombreCategoria, color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                }

                // Contador imágenes
                if (listaImagenes.size > 1) Box(
                    modifier = Modifier.align(Alignment.BottomEnd).padding(16.dp)
                        .clip(RoundedCornerShape(8.dp)).background(Color.Black.copy(alpha = 0.5f))
                        .padding(horizontal = 8.dp, vertical = 4.dp)
                ) {
                    Text("${paginaActual + 1}/${listaImagenes.size}", color = Color.White, fontSize = 11.sp)
                }
            }

            // ── Contenido principal ───────────────────────────
            Column(modifier = Modifier.fillMaxWidth().padding(20.dp)) {

                // Nombre y acciones
                Row(
                    modifier              = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment     = Alignment.Top
                ) {
                    Text(
                        text       = l.nombre,
                        fontWeight = FontWeight.Bold,
                        fontSize   = 24.sp,
                        color      = Color(0xFF1A1A1A),
                        modifier   = Modifier.weight(1f).padding(end = 12.dp)
                    )

                    // Botones favorito y visitado
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        // Favorito
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .clip(CircleShape)
                                .background(if (esFavorito) Color(0xFFFFEBEE) else Color(0xFFF5F5F5))
                                .clickable { if (uid != null) lugaresViewModel.toggleFavorito(uid, lugarId) },
                            contentAlignment = Alignment.Center
                        ) {
                            Text(if (esFavorito) "❤️" else "🤍", fontSize = 20.sp)
                        }

                        // Visitado
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .clip(CircleShape)
                                .background(if (esVisitado) Color(0xFFE8F5E9) else Color(0xFFF5F5F5))
                                .clickable { if (uid != null) lugaresViewModel.toggleVisitado(uid, lugarId) },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.CheckCircle,
                                contentDescription = "Visitado",
                                tint     = if (esVisitado) Color(0xFF2E7D32) else Color(0xFFBDBDBD),
                                modifier = Modifier.size(22.dp)
                            )
                        }
                    }
                }

                // Etiquetas de estado
                Row(
                    modifier              = Modifier.padding(top = 6.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (esFavorito) Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(999.dp))
                            .background(Color(0xFFFFEBEE))
                            .padding(horizontal = 10.dp, vertical = 4.dp)
                    ) { Text("❤️ Favorito", fontSize = 11.sp, color = Color(0xFFC62828)) }

                    if (esVisitado) Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(999.dp))
                            .background(Color(0xFFE8F5E9))
                            .padding(horizontal = 10.dp, vertical = 4.dp)
                    ) { Text("✅ Visitado", fontSize = 11.sp, color = Color(0xFF2E7D32)) }
                }

                Spacer(Modifier.height(12.dp))

                // Dirección
                l.direccion?.let { dir ->
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier          = Modifier.padding(bottom = 12.dp)
                    ) {
                        Icon(
                            Icons.Default.LocationOn, null,
                            tint     = Color(0xFF1565C0),
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(Modifier.width(4.dp))
                        Text(dir, fontSize = 13.sp, color = Color(0xFF555555))
                    }
                }

                // Descripción
                Text(
                    text       = l.descripcion,
                    fontSize   = 15.sp,
                    color      = Color(0xFF444444),
                    lineHeight = 22.sp
                )

                Spacer(Modifier.height(24.dp))
                HorizontalDivider(color = Color(0xFFEEEEEE))
                Spacer(Modifier.height(20.dp))

                // ── Cómo llegar ───────────────────────────────
                Text("Cómo llegar", fontWeight = FontWeight.Bold, fontSize = 18.sp, color = Color(0xFF1A1A1A))
                Spacer(Modifier.height(12.dp))

                // Selector modo transporte
                Row(
                    modifier              = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    listOf(ModoTransporte.CARRO, ModoTransporte.CAMINANDO).forEach { modo ->
                        val seleccionado = modo == modoTransporte
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(12.dp))
                                .background(if (seleccionado) Color(0xFF1B4332) else Color(0xFFF0F0F0))
                                .clickable {
                                    modoTransporte = modo
                                    distancia = null; duracion = null
                                    rutaPoints = emptyList()
                                }
                                .padding(vertical = 12.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Row(
                                verticalAlignment     = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = if (modo == ModoTransporte.CARRO)
                                        Icons.Default.DirectionsCar else Icons.Default.DirectionsWalk,
                                    contentDescription = null,
                                    tint     = if (seleccionado) Color.White else Color.Gray,
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    modo.label,
                                    fontSize   = 14.sp,
                                    fontWeight = if (seleccionado) FontWeight.Bold else FontWeight.Normal,
                                    color      = if (seleccionado) Color.White else Color.Gray
                                )
                            }
                        }
                    }
                }

                Spacer(Modifier.height(12.dp))

                // Info distancia y duración
                if (distancia != null && duracion != null) {
                    Surface(
                        shape    = RoundedCornerShape(12.dp),
                        color    = Color(0xFFF1F8E9),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier              = Modifier.padding(horizontal = 24.dp, vertical = 14.dp),
                            horizontalArrangement = Arrangement.SpaceEvenly
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text("🕐", fontSize = 22.sp)
                                Text(duracion!!, fontSize = 15.sp, fontWeight = FontWeight.Bold, color = Color(0xFF1B4332))
                                Text("tiempo", fontSize = 12.sp, color = Color.Gray)
                            }
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text("📍", fontSize = 22.sp)
                                Text(distancia!!, fontSize = 15.sp, fontWeight = FontWeight.Bold, color = Color(0xFF1B4332))
                                Text("distancia", fontSize = 12.sp, color = Color.Gray)
                            }
                        }
                    }
                    Spacer(Modifier.height(12.dp))
                }

                errorRuta?.let {
                    Text(it, fontSize = 12.sp, color = Color(0xFFE53935), modifier = Modifier.padding(bottom = 8.dp))
                }

                // Botón calcular ruta
                Button(
                    onClick  = { solicitarRuta() },
                    enabled  = !cargandoRuta,
                    modifier = Modifier.fillMaxWidth().height(50.dp),
                    shape    = RoundedCornerShape(14.dp),
                    colors   = ButtonDefaults.buttonColors(containerColor = Color(0xFF1B4332))
                ) {
                    if (cargandoRuta) {
                        CircularProgressIndicator(color = Color.White, modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                        Spacer(Modifier.width(10.dp))
                        Text("Calculando ruta...", color = Color.White, fontWeight = FontWeight.SemiBold, fontSize = 15.sp)
                    } else {
                        Text(
                            if (distancia != null) "Recalcular ruta" else "Ver ruta",
                            color      = Color.White,
                            fontWeight = FontWeight.SemiBold,
                            fontSize   = 15.sp
                        )
                    }
                }

                Spacer(Modifier.height(20.dp))
                HorizontalDivider(color = Color(0xFFEEEEEE))
                Spacer(Modifier.height(20.dp))

                // ── Mapa mini ─────────────────────────────────
                Text("Ubicación", fontWeight = FontWeight.Bold, fontSize = 18.sp, color = Color(0xFF1A1A1A))
                Spacer(Modifier.height(12.dp))

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(220.dp)
                        .clip(RoundedCornerShape(16.dp))
                ) {
                    GoogleMap(
                        modifier            = Modifier.fillMaxSize(),
                        cameraPositionState = cameraState,
                        googleMapOptionsFactory = { GoogleMapOptions().mapId("a5db3083a819cbed1147a4c7") },
                        uiSettings = MapUiSettings(
                            zoomControlsEnabled     = false,
                            myLocationButtonEnabled = false,
                            mapToolbarEnabled       = false,
                            scrollGesturesEnabled   = false,
                            zoomGesturesEnabled     = false,
                            tiltGesturesEnabled     = false,
                            rotationGesturesEnabled = false
                        )
                    ) {
                        // Ruta si está calculada
                        if (rutaPoints.isNotEmpty()) {
                            Polyline(
                                points   = rutaPoints,
                                color    = Color(0xFF1565C0),
                                width    = 10f,
                                geodesic = true
                            )
                        }
                        Marker(
                            state = rememberMarkerState(position = LatLng(l.latitud, l.longitud)),
                            title   = l.nombre,
                            icon    = BitmapDescriptorFactory.defaultMarker(
                                when (l.categoria_id) {
                                    1, 3 -> BitmapDescriptorFactory.HUE_GREEN
                                    2    -> BitmapDescriptorFactory.HUE_VIOLET
                                    4    -> BitmapDescriptorFactory.HUE_RED
                                    5    -> BitmapDescriptorFactory.HUE_AZURE
                                    else -> BitmapDescriptorFactory.HUE_ORANGE
                                }
                            )
                        )
                    }

                    // Botón expandir mapa
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(8.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(Color.White.copy(alpha = 0.9f))
                            .clickable {
                                // Ajustar cámara si hay ruta
                                if (rutaPoints.isNotEmpty()) {
                                    val b = com.google.android.gms.maps.model.LatLngBounds.Builder()
                                    rutaPoints.forEach { b.include(it) }
                                    cameraState.move(CameraUpdateFactory.newLatLngBounds(b.build(), 60))
                                } else {
                                    cameraState.move(
                                        CameraUpdateFactory.newLatLngZoom(LatLng(l.latitud, l.longitud), 16f)
                                    )
                                }
                            }
                            .padding(horizontal = 8.dp, vertical = 4.dp)
                    ) {
                        Text("Ver más", fontSize = 11.sp, color = Color(0xFF1565C0), fontWeight = FontWeight.SemiBold)
                    }
                }

                // Coordenadas
                Text(
                    text      = "${l.latitud}, ${l.longitud}",
                    fontSize  = 11.sp,
                    color     = Color.Gray,
                    modifier  = Modifier.fillMaxWidth().padding(top = 6.dp),
                    textAlign = TextAlign.Center
                )

                Spacer(Modifier.height(32.dp))
            }
        }

        // ── Botón volver (flotante) ───────────────────────────
        Box(
            modifier = Modifier
                .statusBarsPadding()
                .padding(16.dp)
                .size(42.dp)
                .shadow(4.dp, CircleShape)
                .clip(CircleShape)
                .background(Color.White)
                .clickable { onBack() },
            contentAlignment = Alignment.Center
        ) {
            Icon(
                Icons.Default.ArrowBack, "Volver",
                tint     = Color(0xFF1A1A1A),
                modifier = Modifier.size(20.dp)
            )
        }
    }
}