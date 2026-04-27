package com.turismomedellin.tourismapp.ui

import android.Manifest
import android.annotation.SuppressLint
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.DirectionsWalk
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DirectionsCar
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.filled.NearMe
import androidx.compose.material.icons.filled.Place
import androidx.compose.material.icons.filled.RadioButtonChecked
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.core.graphics.drawable.toBitmap
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavController
import coil.ImageLoader
import coil.compose.AsyncImage
import coil.request.CachePolicy
import coil.request.ImageRequest
import coil.request.SuccessResult
import com.google.accompanist.permissions.ExperimentalPermissionsApi
import com.google.accompanist.permissions.isGranted
import com.google.accompanist.permissions.rememberPermissionState
import com.google.android.gms.location.LocationServices
import com.google.android.gms.maps.CameraUpdateFactory
import com.google.android.gms.maps.GoogleMapOptions
import com.google.android.gms.maps.model.BitmapDescriptorFactory
import com.google.android.gms.maps.model.CameraPosition
import com.google.android.gms.maps.model.LatLng
import com.google.firebase.auth.FirebaseAuth
import com.google.maps.android.PolyUtil
import com.google.maps.android.compose.*
import com.turismomedellin.tourismapp.model.Categoria
import com.turismomedellin.tourismapp.model.Lugar
import com.turismomedellin.tourismapp.ui.model.RetrofitClient
import com.turismomedellin.tourismapp.viewmodel.LugaresViewModel
import com.turismomedellin.tourismapp.viewmodel.TouristPlacesViewModel
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import retrofit2.await
import kotlin.math.*

// ─────────────────────────────────────────────────────────────
// HELPERS
// ─────────────────────────────────────────────────────────────

fun distanciaMetros(lat1: Double, lon1: Double, lat2: Double, lon2: Double): Double {
    val r       = 6371000.0
    val phi1    = Math.toRadians(lat1); val phi2 = Math.toRadians(lat2)
    val dPhi    = Math.toRadians(lat2 - lat1)
    val dLambda = Math.toRadians(lon2 - lon1)
    val a       = sin(dPhi / 2).pow(2) + cos(phi1) * cos(phi2) * sin(dLambda / 2).pow(2)
    return r * 2 * atan2(sqrt(a), sqrt(1 - a))
}

fun formatDistancia(metros: Double): String = when {
    metros < 1000 -> "${metros.toInt()} m"
    else          -> "${"%.1f".format(metros / 1000)} km"
}

fun colorPorCategoriaId(categoriaId: Int): Color = when (categoriaId) {
    1, 3 -> Color(0xFF4CAF50)
    2    -> Color(0xFF9C27B0)
    4    -> Color(0xFFE53935)
    5    -> Color(0xFF1976D2)
    else -> Color(0xFF607D8B)
}

fun circuloComoPoligono(centro: LatLng, radioMetros: Double, puntos: Int = 64): List<LatLng> {
    val radioLat = Math.toDegrees(radioMetros / 6371000.0)
    val radioLng = radioLat / cos(Math.toRadians(centro.latitude))
    return (0 until puntos).map { i ->
        val angulo = 2 * Math.PI * i / puntos
        LatLng(centro.latitude + radioLat * sin(angulo), centro.longitude + radioLng * cos(angulo))
    } + listOf(LatLng(
        centro.latitude + radioLat * sin(0.0),
        centro.longitude + radioLng * cos(0.0)
    ))
}

fun crearPinBitmap(
    fotoBitmap: Bitmap,
    borderColorInt: Int,
    pinSizePx: Int = 160
): Bitmap {
    val puntaH = (pinSizePx * 0.28f).toInt()
    val totalH = pinSizePx + puntaH
    val radio  = pinSizePx / 2f
    val borde  = (pinSizePx * 0.07f)
    val sombra = (pinSizePx * 0.06f)

    val out = Bitmap.createBitmap(pinSizePx, totalH, Bitmap.Config.ARGB_8888)
    val cv  = Canvas(out)

    val sombraPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color      = android.graphics.Color.argb(60, 0, 0, 0)
        maskFilter = android.graphics.BlurMaskFilter(sombra * 2.5f, android.graphics.BlurMaskFilter.Blur.NORMAL)
    }
    cv.drawCircle(radio, radio + sombra * 0.8f, radio - sombra * 0.5f, sombraPaint)

    val fondoPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = android.graphics.Color.WHITE }
    cv.drawCircle(radio, radio, radio - sombra * 0.5f, fondoPaint)

    val puntaX   = radio
    val puntaY   = totalH.toFloat() - 2f
    val puntaIzq = radio - (pinSizePx * 0.13f)
    val puntaDer = radio + (pinSizePx * 0.13f)
    val baseY    = pinSizePx * 0.78f

    val sombPunta = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color      = android.graphics.Color.argb(50, 0, 0, 0)
        maskFilter = android.graphics.BlurMaskFilter(sombra * 2f, android.graphics.BlurMaskFilter.Blur.NORMAL)
    }
    val pathSombra = Path().apply {
        moveTo(puntaIzq - 2f, baseY + 2f)
        lineTo(puntaX, puntaY + 4f)
        lineTo(puntaDer + 2f, baseY + 2f)
        close()
    }
    cv.drawPath(pathSombra, sombPunta)

    val pintaPunta = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = android.graphics.Color.WHITE }
    val pathPunta  = Path().apply {
        moveTo(puntaIzq, baseY)
        lineTo(puntaX, puntaY)
        lineTo(puntaDer, baseY)
        close()
    }
    cv.drawPath(pathPunta, pintaPunta)

    val bordeR     = radio - sombra * 0.5f
    val pintaBorde = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style       = Paint.Style.STROKE
        strokeWidth = borde
        color       = borderColorInt
    }
    cv.drawCircle(radio, radio, bordeR - borde / 2f, pintaBorde)

    val margen  = sombra * 0.5f + borde + (pinSizePx * 0.04f)
    val fotoR   = radio - margen
    val fotoBmp = Bitmap.createScaledBitmap(fotoBitmap, (fotoR * 2).toInt(), (fotoR * 2).toInt(), true)

    val shader = android.graphics.BitmapShader(
        fotoBmp,
        android.graphics.Shader.TileMode.CLAMP,
        android.graphics.Shader.TileMode.CLAMP
    )
    val matrix = android.graphics.Matrix()
    matrix.setTranslate(radio - fotoR, radio - fotoR)
    shader.setLocalMatrix(matrix)

    val fotoCirculoPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { this.shader = shader }
    cv.drawCircle(radio, radio, fotoR, fotoCirculoPaint)

    return out
}

// ─────────────────────────────────────────────────────────────
// ENUM MODO TRANSPORTE
// ─────────────────────────────────────────────────────────────

enum class ModoTransporte(
    val apiValue: String,
    val label: String,
    val icon: ImageVector
) {
    CARRO("driving", "Carro", Icons.Default.DirectionsCar),
    CAMINANDO("walking", "A pie", Icons.AutoMirrored.Filled.DirectionsWalk)
}

// ─────────────────────────────────────────────────────────────
// COLORES POR MODO TRANSPORTE
// ─────────────────────────────────────────────────────────────

private val colorActivoCarro    = Color(0xFF1565C0) // Azul
private val colorActivoCaminar  = Color(0xFFE65100) // Naranja oscuro
private val colorInactivo       = Color(0xFFF0F0F0)
private val colorTextoInactivo  = Color(0xFF9E9E9E)

// ─────────────────────────────────────────────────────────────
// MAPA PRINCIPAL
// ─────────────────────────────────────────────────────────────

@SuppressLint("MissingPermission")
@OptIn(ExperimentalPermissionsApi::class)
@Composable
fun MapScreen(
    lat: Double? = null,
    lng: Double? = null,
    navController: NavController? = null,
    lugaresViewModel: LugaresViewModel = viewModel(),
    favoritosViewModel: TouristPlacesViewModel = viewModel()
) {
    val context      = LocalContext.current
    val focusManager = LocalFocusManager.current

    val centerPos = if (lat != null && lng != null) LatLng(lat, lng) else LatLng(6.2442, -75.5812)

    val cameraState = rememberCameraPositionState {
        position = CameraPosition.fromLatLngZoom(centerPos, 12f)
    }

    var lugarSeleccionado by remember { mutableStateOf<Lugar?>(null) }
    var categoriaActiva   by remember { mutableStateOf<Categoria?>(null) }
    var ubicacionActual   by remember { mutableStateOf<LatLng?>(null) }
    var rutaPoints        by remember { mutableStateOf<List<LatLng>>(emptyList()) }
    var modoTransporte    by remember { mutableStateOf(ModoTransporte.CARRO) }
    var tarjetaVisible    by remember { mutableStateOf(true) }

    var distanciaRuta  by remember { mutableStateOf<String?>(null) }
    var duracionRuta   by remember { mutableStateOf<String?>(null) }
    var modoRutaActual by remember { mutableStateOf(ModoTransporte.CARRO) }

    var textoBusqueda   by remember { mutableStateOf("") }
    var busquedaActiva  by remember { mutableStateOf(false) }
    var mostrarCercanos by remember { mutableStateOf(false) }

    val radioSteps   = listOf(500.0, 750.0, 1000.0, 1500.0, 2000.0, 3000.0, 4000.0, 5000.0)
    var mostrarRadio by remember { mutableStateOf(false) }
    var sliderValue  by remember { mutableFloatStateOf(2f) }
    val radioMetros  = radioSteps[sliderValue.toInt()]
    val radioLabel   = formatDistancia(radioMetros)

    val lugares    by lugaresViewModel.lugares.collectAsState()
    val categorias by lugaresViewModel.categorias.collectAsState()
    val cargando   by lugaresViewModel.cargando.collectAsState()
    val error      by lugaresViewModel.error.collectAsState()

    val lugaresFiltradosBusqueda = remember(textoBusqueda, lugares) {
        if (textoBusqueda.length < 2) emptyList()
        else lugares.filter { it.nombre.contains(textoBusqueda, ignoreCase = true) }
    }

    val lugaresCercanos = remember(lugares, ubicacionActual) {
        val ub = ubicacionActual ?: return@remember emptyList()
        lugares.sortedBy { distanciaMetros(ub.latitude, ub.longitude, it.latitud, it.longitud) }
    }

    val locationPermission = rememberPermissionState(Manifest.permission.ACCESS_FINE_LOCATION)
    val tienePermiso = locationPermission.status.isGranted

    LaunchedEffect(Unit) {
        if (!tienePermiso) locationPermission.launchPermissionRequest()
    }

    LaunchedEffect(tienePermiso) {
        if (tienePermiso && ContextCompat.checkSelfPermission(
                context, Manifest.permission.ACCESS_FINE_LOCATION
            ) == PackageManager.PERMISSION_GRANTED
        ) {
            LocationServices.getFusedLocationProviderClient(context)
                .lastLocation.addOnSuccessListener { loc ->
                    loc?.let { ubicacionActual = LatLng(it.latitude, it.longitude) }
                }
        }
    }

    LaunchedEffect(Unit) {
        FirebaseAuth.getInstance().currentUser?.uid?.let { uid ->
            favoritosViewModel.cargarFavoritos(uid)
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {

        GoogleMap(
            modifier                = Modifier.fillMaxSize(),
            cameraPositionState     = cameraState,
            googleMapOptionsFactory = { GoogleMapOptions().mapId("a5db3083a819cbed1147a4c7") },
            properties = MapProperties(isMyLocationEnabled = tienePermiso),
            uiSettings = MapUiSettings(
                zoomControlsEnabled     = false,
                myLocationButtonEnabled = false,
                mapToolbarEnabled       = false
            ),
            onMapClick = {
                focusManager.clearFocus()
                busquedaActiva  = false
                mostrarCercanos = false
            }
        ) {
            if (rutaPoints.isNotEmpty()) {
                Polyline(points = rutaPoints, color = Color(0xFF1565C0), width = 14f, geodesic = true)
            }

            if (mostrarRadio && ubicacionActual != null) {
                Polygon(
                    points      = circuloComoPoligono(ubicacionActual!!, radioMetros),
                    fillColor   = Color(0xFF1565C0).copy(alpha = 0.10f),
                    strokeColor = Color(0xFF1565C0).copy(alpha = 0.6f),
                    strokeWidth = 3f
                )
            }

            lugares.forEach { lugar ->
                var pinBitmap by remember { mutableStateOf<Bitmap?>(null) }

                LaunchedEffect(lugar.imagen_url) {
                    val url = lugar.imagen_url?.takeIf { it.isNotBlank() } ?: return@LaunchedEffect
                    try {
                        val result = ImageLoader(context).execute(
                            ImageRequest.Builder(context)
                                .data(url)
                                .allowHardware(false)
                                .memoryCachePolicy(CachePolicy.ENABLED)
                                .diskCachePolicy(CachePolicy.ENABLED)
                                .size(300, 300)
                                .build()
                        )
                        val fotoBmp = (result as? SuccessResult)?.drawable?.toBitmap()
                            ?: return@LaunchedEffect
                        val borderColorInt = colorPorCategoriaId(lugar.categoria_id).toArgb()
                        pinBitmap = crearPinBitmap(fotoBmp, borderColorInt, pinSizePx = 160)
                    } catch (_: Exception) { }
                }

                Marker(
                    state   = MarkerState(LatLng(lugar.latitud, lugar.longitud)),
                    title   = lugar.nombre,
                    snippet = lugar.direccion ?: "",
                    icon    = pinBitmap?.let { BitmapDescriptorFactory.fromBitmap(it) }
                        ?: BitmapDescriptorFactory.defaultMarker(
                            when (lugar.categoria_id) {
                                1, 3 -> BitmapDescriptorFactory.HUE_GREEN
                                2    -> BitmapDescriptorFactory.HUE_VIOLET
                                4    -> BitmapDescriptorFactory.HUE_RED
                                5    -> BitmapDescriptorFactory.HUE_AZURE
                                else -> BitmapDescriptorFactory.HUE_ORANGE
                            }
                        ),
                    onClick = {
                        lugarSeleccionado = lugar
                        rutaPoints        = emptyList()
                        distanciaRuta     = null
                        duracionRuta      = null
                        tarjetaVisible    = true
                        busquedaActiva    = false
                        mostrarCercanos   = false
                        focusManager.clearFocus()
                        false
                    }
                )
            }
        }

        if (cargando) Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            CircularProgressIndicator(color = Color(0xFF2D6A4F))
        }

        // ── UI superior ───────────────────────────────────────
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(horizontal = 16.dp, vertical = 12.dp)
        ) {
            Surface(
                shape           = RoundedCornerShape(14.dp),
                color           = Color.White,
                shadowElevation = 8.dp,
                modifier        = Modifier.fillMaxWidth()
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier          = Modifier.padding(horizontal = 16.dp, vertical = 13.dp)
                ) {
                    Icon(Icons.Default.Search, null, tint = Color.Gray, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(10.dp))
                    BasicTextField(
                        value         = textoBusqueda,
                        onValueChange = { textoBusqueda = it; busquedaActiva = it.isNotEmpty() },
                        singleLine    = true,
                        textStyle     = TextStyle(fontSize = 15.sp, color = Color.Black),
                        cursorBrush   = SolidColor(Color(0xFF1B4332)),
                        modifier      = Modifier
                            .weight(1f)
                            .onFocusChanged { if (it.isFocused) busquedaActiva = textoBusqueda.isNotEmpty() },
                        decorationBox = { inner ->
                            if (textoBusqueda.isEmpty()) {
                                Text("Explorar Medellín...", color = Color.Gray, fontSize = 15.sp)
                            }
                            inner()
                        }
                    )
                    if (textoBusqueda.isNotEmpty()) {
                        IconButton(
                            onClick  = { textoBusqueda = ""; busquedaActiva = false; focusManager.clearFocus() },
                            modifier = Modifier.size(20.dp)
                        ) {
                            Icon(Icons.Default.Close, null, tint = Color.Gray, modifier = Modifier.size(16.dp))
                        }
                    }
                }
            }

            if (busquedaActiva && lugaresFiltradosBusqueda.isNotEmpty()) {
                Surface(
                    shape           = RoundedCornerShape(bottomStart = 14.dp, bottomEnd = 14.dp),
                    color           = Color.White,
                    shadowElevation = 8.dp,
                    modifier        = Modifier.fillMaxWidth()
                ) {
                    LazyColumn(modifier = Modifier.heightIn(max = 220.dp)) {
                        items(lugaresFiltradosBusqueda) { lugar ->
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier          = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        lugarSeleccionado = lugar
                                        textoBusqueda     = lugar.nombre
                                        busquedaActiva    = false
                                        tarjetaVisible    = true
                                        focusManager.clearFocus()
                                        cameraState.move(
                                            CameraUpdateFactory.newLatLngZoom(
                                                LatLng(lugar.latitud, lugar.longitud), 15f
                                            )
                                        )
                                    }
                                    .padding(horizontal = 16.dp, vertical = 12.dp)
                            ) {
                                Box(
                                    modifier = Modifier.size(8.dp).clip(CircleShape)
                                        .background(colorPorCategoriaId(lugar.categoria_id))
                                )
                                Spacer(Modifier.width(10.dp))
                                Column {
                                    Text(lugar.nombre, fontSize = 14.sp, fontWeight = FontWeight.Medium, color = Color.Black)
                                    lugar.direccion?.let { Text(it, fontSize = 11.sp, color = Color.Gray) }
                                }
                            }
                            HorizontalDivider(color = Color(0xFFF0F0F0))
                        }
                    }
                }
            }

            Spacer(Modifier.height(10.dp))

            Row(
                modifier              = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(999.dp))
                        .background(if (categoriaActiva == null) Color.Black else Color.White)
                        .clickable { categoriaActiva = null; lugaresViewModel.cargarLugares() }
                        .padding(horizontal = 16.dp, vertical = 8.dp)
                ) {
                    Text(
                        "Todos",
                        color      = if (categoriaActiva == null) Color.White else Color.Black,
                        fontSize   = 13.sp,
                        fontWeight = if (categoriaActiva == null) FontWeight.SemiBold else FontWeight.Normal
                    )
                }

                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(999.dp))
                        .background(if (mostrarCercanos) Color(0xFF1B4332) else Color.White)
                        .clickable { mostrarCercanos = !mostrarCercanos; busquedaActiva = false }
                        .padding(horizontal = 12.dp, vertical = 8.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            Icons.Default.NearMe, null,
                            tint     = if (mostrarCercanos) Color.White else Color(0xFF1B4332),
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(Modifier.width(4.dp))
                        Text(
                            "Cerca de mí",
                            color      = if (mostrarCercanos) Color.White else Color.Black,
                            fontSize   = 13.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }

                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(999.dp))
                        .background(if (mostrarRadio) Color(0xFF1565C0) else Color.White)
                        .clickable { mostrarRadio = !mostrarRadio; busquedaActiva = false }
                        .padding(horizontal = 12.dp, vertical = 8.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            Icons.Default.RadioButtonChecked, null,
                            tint     = if (mostrarRadio) Color.White else Color(0xFF1565C0),
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(Modifier.width(4.dp))
                        Text(
                            if (mostrarRadio) "Radio: $radioLabel" else "Radio",
                            color      = if (mostrarRadio) Color.White else Color.Black,
                            fontSize   = 13.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }

                categorias.forEach { cat ->
                    val activo = cat.id == categoriaActiva?.id
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(999.dp))
                            .background(if (activo) Color.Black else Color.White)
                            .clickable {
                                categoriaActiva = cat
                                lugaresViewModel.filtrarPorCategoria(cat.id)
                            }
                            .padding(horizontal = 16.dp, vertical = 8.dp)
                    ) {
                        Text(
                            cat.nombre,
                            color      = if (activo) Color.White else Color.Black,
                            fontSize   = 13.sp,
                            fontWeight = if (activo) FontWeight.SemiBold else FontWeight.Normal
                        )
                    }
                }
            }

            if (mostrarRadio) {
                Spacer(Modifier.height(8.dp))
                Surface(
                    shape           = RoundedCornerShape(14.dp),
                    color           = Color.White,
                    shadowElevation = 6.dp,
                    modifier        = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)) {
                        Row(
                            modifier              = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment     = Alignment.CenterVertically
                        ) {
                            Text("Radio de búsqueda", fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                            Text(radioLabel, fontSize = 13.sp, fontWeight = FontWeight.Bold, color = Color(0xFF1565C0))
                        }
                        Slider(
                            value         = sliderValue,
                            onValueChange = { sliderValue = it },
                            valueRange    = 0f..(radioSteps.size - 1).toFloat(),
                            steps         = radioSteps.size - 2,
                            colors        = SliderDefaults.colors(
                                thumbColor         = Color(0xFF1565C0),
                                activeTrackColor   = Color(0xFF1565C0),
                                inactiveTrackColor = Color(0xFFBBDEFB)
                            )
                        )
                        Row(
                            modifier              = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("500 m", fontSize = 10.sp, color = Color.Gray)
                            Text("5 km",  fontSize = 10.sp, color = Color.Gray)
                        }
                        if (ubicacionActual == null) {
                            Text(
                                "Activa tu ubicación para ver el radio",
                                fontSize = 11.sp,
                                color    = Color(0xFFE53935),
                                modifier = Modifier.padding(top = 4.dp)
                            )
                        }
                    }
                }
            }
        }

        // ── Panel Cerca de mí ──────────────────────────────────
        if (mostrarCercanos && lugarSeleccionado == null) {
            Box(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(16.dp)
                    .navigationBarsPadding()
            ) {
                Surface(
                    shape           = RoundedCornerShape(20.dp),
                    color           = Color.White,
                    shadowElevation = 16.dp,
                    modifier        = Modifier.fillMaxWidth()
                ) {
                    Column {
                        Row(
                            modifier              = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment     = Alignment.CenterVertically
                        ) {
                            Text("Cerca de ti", fontWeight = FontWeight.Bold, fontSize = 16.sp)
                            if (ubicacionActual == null) {
                                Text("Obteniendo ubicación...", fontSize = 12.sp, color = Color.Gray)
                            }
                        }
                        HorizontalDivider(color = Color(0xFFF0F0F0))
                        LazyColumn(modifier = Modifier.heightIn(max = 280.dp)) {
                            items(lugaresCercanos.take(8)) { lugar ->
                                val dist = ubicacionActual?.let {
                                    distanciaMetros(it.latitude, it.longitude, lugar.latitud, lugar.longitud)
                                }
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier          = Modifier
                                        .fillMaxWidth()
                                        .clickable {
                                            lugarSeleccionado = lugar
                                            mostrarCercanos   = false
                                            rutaPoints        = emptyList()
                                            distanciaRuta     = null
                                            duracionRuta      = null
                                            tarjetaVisible    = true
                                            cameraState.move(
                                                CameraUpdateFactory.newLatLngZoom(
                                                    LatLng(lugar.latitud, lugar.longitud), 15f
                                                )
                                            )
                                        }
                                        .padding(horizontal = 16.dp, vertical = 10.dp)
                                ) {
                                    Box(
                                        modifier         = Modifier.size(40.dp).clip(CircleShape)
                                            .background(colorPorCategoriaId(lugar.categoria_id).copy(alpha = 0.15f)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Box(
                                            modifier = Modifier.size(12.dp).clip(CircleShape)
                                                .background(colorPorCategoriaId(lugar.categoria_id))
                                        )
                                    }
                                    Spacer(Modifier.width(12.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(lugar.nombre, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = Color.Black)
                                        lugar.direccion?.let { Text(it, fontSize = 11.sp, color = Color.Gray) }
                                    }
                                    dist?.let {
                                        Text(
                                            formatDistancia(it),
                                            fontSize   = 12.sp,
                                            fontWeight = FontWeight.Bold,
                                            color      = Color(0xFF1B4332)
                                        )
                                    }
                                }
                                HorizontalDivider(color = Color(0xFFF0F0F0))
                            }
                        }
                    }
                }
            }
        }

        // ── Botón mi ubicación ────────────────────────────────
        val bottomPadding = when {
            lugarSeleccionado != null && tarjetaVisible -> 360.dp
            rutaPoints.isNotEmpty() && !tarjetaVisible  -> 180.dp
            mostrarCercanos                             -> 320.dp
            else                                        -> 32.dp
        }
        Box(
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(end = 16.dp, bottom = bottomPadding)
        ) {
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .shadow(6.dp, CircleShape)
                    .clip(CircleShape)
                    .background(Color.White)
                    .clickable {
                        if (tienePermiso) {
                            ubicacionActual?.let {
                                cameraState.move(CameraUpdateFactory.newLatLngZoom(it, 15f))
                            }
                        } else {
                            locationPermission.launchPermissionRequest()
                        }
                    },
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    Icons.Default.MyLocation, "Mi ubicación",
                    tint     = if (tienePermiso) Color(0xFF1976D2) else Color.Gray,
                    modifier = Modifier.size(22.dp)
                )
            }
        }

        error?.let { msg ->
            Snackbar(modifier = Modifier.align(Alignment.BottomCenter).padding(16.dp)) {
                Text(msg)
            }
        }

        // ── MINI PANEL DE RUTA ────────────────────────────────
        lugarSeleccionado?.let { lugar ->
            AnimatedVisibility(
                visible  = !tarjetaVisible && rutaPoints.isNotEmpty(),
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .navigationBarsPadding(),
                enter = fadeIn() + slideInVertically(initialOffsetY = { it }),
                exit  = fadeOut() + slideOutVertically(targetOffsetY = { it })
            ) {
                Surface(
                    shape           = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
                    color           = Color.White,
                    shadowElevation = 20.dp,
                    modifier        = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(horizontal = 20.dp, vertical = 16.dp)) {
                        Row(
                            modifier              = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment     = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Box(
                                    modifier         = Modifier
                                        .size(40.dp)
                                        .clip(CircleShape)
                                        .background(colorPorCategoriaId(lugar.categoria_id).copy(alpha = 0.15f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        Icons.Default.Place, null,
                                        tint     = colorPorCategoriaId(lugar.categoria_id),
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                                Spacer(Modifier.width(10.dp))
                                Column {
                                    Text(lugar.nombre, fontWeight = FontWeight.Bold, fontSize = 14.sp, color = Color.Black)
                                    lugar.direccion?.let { Text(it, fontSize = 11.sp, color = Color.Gray) }
                                }
                            }
                            Box(
                                modifier = Modifier
                                    .size(32.dp)
                                    .clip(CircleShape)
                                    .background(Color(0xFFF5F5F5))
                                    .clickable {
                                        rutaPoints     = emptyList()
                                        distanciaRuta  = null
                                        duracionRuta   = null
                                        tarjetaVisible = true
                                    },
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.Default.Close, null, tint = Color.Gray, modifier = Modifier.size(16.dp))
                            }
                        }

                        Spacer(Modifier.height(14.dp))
                        HorizontalDivider(color = Color(0xFFF0F0F0))
                        Spacer(Modifier.height(14.dp))

                        Row(
                            modifier              = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Surface(
                                shape    = RoundedCornerShape(14.dp),
                                color    = Color(0xFF1B4332),
                                modifier = Modifier.weight(1f)
                            ) {
                                Column(
                                    modifier            = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Icon(
                                        imageVector = if (modoRutaActual == ModoTransporte.CARRO)
                                            Icons.Default.DirectionsCar
                                        else
                                            Icons.AutoMirrored.Filled.DirectionsWalk,
                                        contentDescription = null,
                                        tint     = Color.White.copy(alpha = 0.7f),
                                        modifier = Modifier.size(20.dp)
                                    )
                                    Spacer(Modifier.height(6.dp))
                                    Text(duracionRuta ?: "--", fontSize = 18.sp, fontWeight = FontWeight.Bold, color = Color.White)
                                    Text("tiempo estimado", fontSize = 10.sp, color = Color.White.copy(alpha = 0.65f))
                                }
                            }
                            Surface(
                                shape    = RoundedCornerShape(14.dp),
                                color    = Color(0xFFF1F8E9),
                                modifier = Modifier.weight(1f)
                            ) {
                                Column(
                                    modifier            = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Icon(
                                        Icons.Default.Place, null,
                                        tint     = Color(0xFF1B4332).copy(alpha = 0.7f),
                                        modifier = Modifier.size(20.dp)
                                    )
                                    Spacer(Modifier.height(6.dp))
                                    Text(distanciaRuta ?: "--", fontSize = 18.sp, fontWeight = FontWeight.Bold, color = Color(0xFF1B4332))
                                    Text("distancia", fontSize = 10.sp, color = Color(0xFF1B4332).copy(alpha = 0.65f))
                                }
                            }
                        }

                        Spacer(Modifier.height(12.dp))

                        OutlinedButton(
                            onClick  = { tarjetaVisible = true },
                            modifier = Modifier.fillMaxWidth(),
                            shape    = RoundedCornerShape(12.dp),
                            colors   = ButtonDefaults.outlinedButtonColors(contentColor = Color(0xFF1B4332)),
                            border   = androidx.compose.foundation.BorderStroke(1.5.dp, Color(0xFF1B4332))
                        ) {
                            Icon(Icons.Default.KeyboardArrowUp, null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Ver detalles del lugar", fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(vertical = 4.dp))
                        }
                    }
                }
            }
        }

        // ── Tarjeta del lugar ─────────────────────────────────
        lugarSeleccionado?.let { lugar ->
            AnimatedVisibility(
                visible  = tarjetaVisible,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(16.dp)
                    .navigationBarsPadding(),
                enter = fadeIn() + slideInVertically(initialOffsetY = { it }),
                exit  = fadeOut() + slideOutVertically(targetOffsetY = { it })
            ) {
                TarjetaLugarApi(
                    lugar              = lugar,
                    modoTransporte     = modoTransporte,
                    onModoChanged      = { modoTransporte = it },
                    onCerrar           = {
                        lugarSeleccionado = null
                        rutaPoints        = emptyList()
                        distanciaRuta     = null
                        duracionRuta      = null
                        tarjetaVisible    = true
                    },
                    favoritosViewModel = favoritosViewModel,
                    onRutaCalculada    = { points, distancia, duracion, modo ->
                        rutaPoints     = points
                        distanciaRuta  = distancia
                        duracionRuta   = duracion
                        modoRutaActual = modo
                        if (points.isNotEmpty()) {
                            tarjetaVisible = false
                            val b = com.google.android.gms.maps.model.LatLngBounds.Builder()
                            points.forEach { b.include(it) }
                            cameraState.move(CameraUpdateFactory.newLatLngBounds(b.build(), 120))
                        }
                    }
                )
            }
        }
    }
}

// ─────────────────────────────────────────────────────────────
// TARJETA DEL LUGAR
// ─────────────────────────────────────────────────────────────

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun TarjetaLugarApi(
    lugar: Lugar,
    onCerrar: () -> Unit,
    favoritosViewModel: TouristPlacesViewModel                      = viewModel(),
    modoTransporte: ModoTransporte                                  = ModoTransporte.CARRO,
    onModoChanged: (ModoTransporte) -> Unit                         = {},
    onRutaCalculada: (List<LatLng>, String, String, ModoTransporte) -> Unit = { _, _, _, _ -> }
) {
    val context = LocalContext.current

    var cargandoRuta by remember { mutableStateOf(false) }
    var errorRuta    by remember { mutableStateOf<String?>(null) }
    var imagenes     by remember { mutableStateOf<List<String>>(emptyList()) }

    val favoritosIds by favoritosViewModel.favoritosIds.collectAsState()
    val esFavorito   = favoritosIds.contains(lugar.id)
    val uid          = FirebaseAuth.getInstance().currentUser?.uid

    val nombreCategoria = when (lugar.categoria_id) {
        1    -> "Naturaleza"
        2    -> "Miradores"
        3    -> "Parques"
        4    -> "Gastronomía"
        5    -> "Museos"
        else -> "Categoría ${lugar.categoria_id}"
    }

    val apiKey = "AIzaSyDnc84dNeFcOcOauzCLpJEhDL-WBb8qXE0"

    LaunchedEffect(lugar.id) {
        errorRuta = null
        imagenes  = listOf(lugar.imagen_url ?: "").filter { it.isNotBlank() }
        try {
            val resultado = RetrofitClient.apiService.obtenerImagenesLugar(lugar.id).await()
                .map { it.imagen_url }
                .filter { it.isNotBlank() }
            if (resultado.isNotEmpty()) imagenes = resultado
        } catch (_: Exception) { }
    }

    val listaImagenes = if (imagenes.isEmpty()) listOf(lugar.imagen_url ?: "") else imagenes
    val pagerState    = rememberPagerState(pageCount = { listaImagenes.size })

    fun solicitarRuta() {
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
                val destination = "${lugar.latitud},${lugar.longitud}"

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
                                val leg = response.routes[0].legs[0]
                                cargandoRuta = false
                                onRutaCalculada(
                                    PolyUtil.decode(response.routes[0].overview_polyline.points),
                                    leg.distance.text,
                                    leg.duration.text,
                                    modoTransporte
                                )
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
            .addOnFailureListener {
                cargandoRuta = false
                errorRuta    = "Error al acceder a la ubicación"
            }
    }

    Surface(
        shape           = RoundedCornerShape(20.dp),
        color           = Color.White,
        shadowElevation = 16.dp,
        modifier        = Modifier.fillMaxWidth()
    ) {
        LazyColumn {
            // ── Imagen con pager ──────────────────────────────
            item {
                Box {
                    HorizontalPager(
                        state    = pagerState,
                        modifier = Modifier.fillMaxWidth().height(180.dp)
                    ) { page ->
                        AsyncImage(
                            model = ImageRequest.Builder(context)
                                .data(listaImagenes.getOrNull(page) ?: "")
                                .memoryCachePolicy(CachePolicy.DISABLED)
                                .diskCachePolicy(CachePolicy.DISABLED)
                                .crossfade(true)
                                .build(),
                            contentDescription = lugar.nombre,
                            contentScale       = ContentScale.Crop,
                            modifier           = Modifier
                                .fillMaxSize()
                                .clip(RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp))
                        )
                    }

                    // Botón cerrar
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(12.dp)
                            .size(32.dp)
                            .clip(CircleShape)
                            .background(Color.Black.copy(alpha = 0.5f))
                            .clickable { onCerrar() },
                        contentAlignment = Alignment.Center
                    ) { Text("✕", fontSize = 14.sp, color = Color.White) }

                    // Botón favorito
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .padding(12.dp)
                            .size(32.dp)
                            .clip(CircleShape)
                            .background(Color.White.copy(alpha = 0.9f))
                            .clickable {
                                if (uid != null) favoritosViewModel.toggleFavorito(uid, lugar.id)
                            },
                        contentAlignment = Alignment.Center
                    ) { Text(if (esFavorito) "❤️" else "🤍", fontSize = 16.sp) }

                    // Badge categoría
                    Box(
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .padding(12.dp)
                            .clip(RoundedCornerShape(999.dp))
                            .background(colorPorCategoriaId(lugar.categoria_id))
                            .padding(horizontal = 10.dp, vertical = 4.dp)
                    ) {
                        Text(nombreCategoria, color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                    }

                    // Indicadores de página
                    if (listaImagenes.size > 1) {
                        Row(
                            modifier              = Modifier
                                .align(Alignment.BottomCenter)
                                .padding(bottom = 10.dp),
                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                            verticalAlignment     = Alignment.CenterVertically
                        ) {
                            listaImagenes.forEachIndexed { i, _ ->
                                val esActual = i == pagerState.currentPage
                                Box(
                                    modifier = Modifier
                                        .size(if (esActual) 8.dp else 5.dp)
                                        .clip(CircleShape)
                                        .background(
                                            if (esActual) Color.White
                                            else Color.White.copy(alpha = 0.5f)
                                        )
                                )
                            }
                        }
                    }
                }
            }

            // ── Info + acciones ───────────────────────────────
            item {
                Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)) {

                    Text(lugar.nombre, fontWeight = FontWeight.Bold, fontSize = 17.sp, color = Color.Black)

                    lugar.direccion?.let {
                        Text(it, fontSize = 12.sp, color = Color.Gray, modifier = Modifier.padding(top = 2.dp))
                    }

                    lugar.descripcion?.takeIf { it.isNotBlank() }?.let {
                        Spacer(Modifier.height(8.dp))
                        Text(it, fontSize = 13.sp, color = Color(0xFF444444), lineHeight = 19.sp)
                    }

                    Spacer(Modifier.height(14.dp))

                    // ── Selector modo transporte MEJORADO ─────
                    Row(
                        modifier              = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        ModoTransporte.entries.forEach { modo ->
                            val seleccionado  = modo == modoTransporte
                            val colorActivo   = if (modo == ModoTransporte.CARRO)
                                colorActivoCarro else colorActivoCaminar
                            val bgColor       = if (seleccionado) colorActivo else colorInactivo
                            val contentColor  = if (seleccionado) Color.White else colorTextoInactivo

                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(bgColor)
                                    .clickable { onModoChanged(modo) }
                                    .padding(vertical = 12.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Icon(
                                        imageVector        = modo.icon,
                                        contentDescription = null,
                                        tint               = contentColor,
                                        modifier           = Modifier.size(22.dp)
                                    )
                                    Spacer(Modifier.height(4.dp))
                                    Text(
                                        text       = modo.label,
                                        fontSize   = 12.sp,
                                        color      = contentColor,
                                        fontWeight = if (seleccionado) FontWeight.Bold else FontWeight.Normal
                                    )
                                }
                            }
                        }
                    }

                    Spacer(Modifier.height(12.dp))

                    errorRuta?.let {
                        Text(it, fontSize = 12.sp, color = Color(0xFFE53935), modifier = Modifier.padding(bottom = 8.dp))
                    }

                    // ── Botón Cómo llegar ─────────────────────
                    val colorBotonRuta = if (modoTransporte == ModoTransporte.CARRO)
                        colorActivoCarro else colorActivoCaminar

                    Button(
                        onClick  = { solicitarRuta() },
                        enabled  = !cargandoRuta,
                        modifier = Modifier.fillMaxWidth(),
                        shape    = RoundedCornerShape(14.dp),
                        colors   = ButtonDefaults.buttonColors(containerColor = colorBotonRuta)
                    ) {
                        if (cargandoRuta) {
                            CircularProgressIndicator(
                                color       = Color.White,
                                modifier    = Modifier.size(18.dp),
                                strokeWidth = 2.dp
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                "Calculando ruta...",
                                color      = Color.White,
                                fontWeight = FontWeight.SemiBold,
                                modifier   = Modifier.padding(vertical = 4.dp)
                            )
                        } else {
                            Icon(
                                imageVector        = if (modoTransporte == ModoTransporte.CARRO)
                                    Icons.Default.DirectionsCar
                                else
                                    Icons.AutoMirrored.Filled.DirectionsWalk,
                                contentDescription = null,
                                modifier           = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                "Cómo llegar",
                                color      = Color.White,
                                fontWeight = FontWeight.SemiBold,
                                modifier   = Modifier.padding(vertical = 4.dp)
                            )
                        }
                    }

                    Spacer(Modifier.height(12.dp))
                    HorizontalDivider(color = Color(0xFFF0F0F0))
                    Spacer(Modifier.height(8.dp))

                    Text(
                        text       = "Reseñas",
                        fontWeight = FontWeight.Bold,
                        fontSize   = 15.sp,
                        color      = Color(0xFF1A1A1A),
                        modifier   = Modifier.padding(bottom = 8.dp)
                    )
                }
            }

            item {
                ComentariosSection(lugarId = lugar.id)
                Spacer(Modifier.height(16.dp))
            }
        }
    }
}