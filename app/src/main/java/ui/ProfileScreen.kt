package com.turismomedellin.tourismapp.ui

import android.net.Uri
import android.provider.MediaStore
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ExitToApp
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Map
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.rememberAsyncImagePainter
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.turismomedellin.tourismapp.R
import com.turismomedellin.tourismapp.model.Lugar
import com.turismomedellin.tourismapp.viewmodel.AuthViewModel
import com.turismomedellin.tourismapp.viewmodel.TouristPlacesViewModel
import com.turismomedellin.tourismapp.viewmodel.LugaresViewModel
import androidx.lifecycle.viewmodel.compose.viewModel
import com.google.firebase.auth.FirebaseAuth

private val VerdeOscuro = Color(0xFF1B4332)
private val VerdeMedio  = Color(0xFF2D6A4F)
private val VerdeClaro  = Color(0xFF52B788)
private val TextoGris   = Color(0xFF6B7280)

@Composable
fun ProfileScreen(
    authViewModel: AuthViewModel,
    onLogout: () -> Unit,
    onViewMap: () -> Unit,
    @Suppress("UNUSED_PARAMETER") onAdminClick: () -> Unit,
    @Suppress("UNUSED_PARAMETER") onPlacesStatusClick: () -> Unit,
    @Suppress("UNUSED_PARAMETER") onExploreClick: () -> Unit,
    favoritosViewModel: TouristPlacesViewModel = viewModel(),
    lugaresViewModel: LugaresViewModel = viewModel()
) {
    LaunchedEffect(Unit) {
        authViewModel.loadUserRole()
        FirebaseAuth.getInstance().currentUser?.uid?.let { uid ->
            favoritosViewModel.cargarFavoritos(uid)
        }
        favoritosViewModel.cargarLugares()
        lugaresViewModel.cargarLugares()
    }

    val user         = authViewModel.getCurrentUser()
    val userNamer    = authViewModel.userName.collectAsState()
    val userPhotoUrl = authViewModel.userPhotoUrl.collectAsState()
    val context      = LocalContext.current

    val favoritosPlaces by favoritosViewModel.favoritosPlaces.collectAsState()
    val lugaresDelMapa  by lugaresViewModel.lugares.collectAsState()
    val cargandoMapa    by lugaresViewModel.cargando.collectAsState()

    // 5 recomendados: lugares del mapa excluyendo favoritos, aleatorios
    // favoritosPlaces.id es String (Firebase), lugar.id es Int → convertimos para comparar
    val recomendados = remember(lugaresDelMapa, favoritosPlaces) {
        val favIds: Set<String> = favoritosPlaces.map { it.id }.toSet()
        lugaresDelMapa
            .filter { lugar: Lugar -> lugar.id.toString() !in favIds }
            .shuffled()
            .take(5)
    }

    var showDialog       by remember { mutableStateOf(false) }
    var isUploadingPhoto by remember { mutableStateOf(false) }

    val galleryLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        uri?.let {
            isUploadingPhoto = true
            authViewModel.uploadProfilePhoto(it) { isUploadingPhoto = false }
        }
    }

    val cameraLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.TakePicturePreview()
    ) { bitmap ->
        bitmap?.let {
            @Suppress("DEPRECATION")
            val path = MediaStore.Images.Media.insertImage(
                context.contentResolver, it,
                "profile_${System.currentTimeMillis()}", null
            )
            isUploadingPhoto = true
            authViewModel.uploadProfilePhoto(Uri.parse(path)) { isUploadingPhoto = false }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFFF8FAF9))
            .verticalScroll(rememberScrollState())
    ) {
        // ── Header ────────────────────────────────────────────
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(260.dp)
                .background(Brush.verticalGradient(listOf(VerdeOscuro, VerdeMedio)))
        ) {
            Box(
                modifier = Modifier
                    .size(200.dp)
                    .offset(x = (-50).dp, y = (-50).dp)
                    .background(Color.White.copy(alpha = 0.05f), CircleShape)
            )
            Box(
                modifier = Modifier
                    .size(150.dp)
                    .align(Alignment.TopEnd)
                    .offset(x = 40.dp, y = (-20).dp)
                    .background(Color.White.copy(alpha = 0.05f), CircleShape)
            )

            Column(
                modifier            = Modifier.fillMaxSize().padding(top = 44.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // Foto de perfil
                Box(contentAlignment = Alignment.BottomEnd) {
                    Box(
                        modifier = Modifier
                            .size(100.dp)
                            .clip(CircleShape)
                            .background(VerdeClaro)
                            .clickable { showDialog = true }
                    ) {
                        Image(
                            painter = if (userPhotoUrl.value.isNotEmpty())
                                rememberAsyncImagePainter(userPhotoUrl.value)
                            else
                                painterResource(id = R.drawable.profile),
                            contentDescription = "Foto de perfil",
                            modifier     = Modifier.fillMaxSize(),
                            contentScale = ContentScale.Crop
                        )
                        if (isUploadingPhoto) {
                            Box(
                                modifier         = Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.4f)),
                                contentAlignment = Alignment.Center
                            ) {
                                CircularProgressIndicator(
                                    modifier    = Modifier.size(30.dp),
                                    color       = Color.White,
                                    strokeWidth = 3.dp
                                )
                            }
                        }
                    }
                    Box(
                        modifier = Modifier
                            .size(28.dp)
                            .clip(CircleShape)
                            .background(VerdeClaro)
                            .clickable { showDialog = true },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Default.Edit, null, tint = Color.White, modifier = Modifier.size(14.dp))
                    }
                }

                Spacer(Modifier.height(12.dp))

                Text(
                    text       = userNamer.value.ifEmpty { "Usuario" },
                    fontSize   = 22.sp,
                    fontWeight = FontWeight.Bold,
                    color      = Color.White
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text     = user?.email ?: "Sin correo",
                    fontSize = 13.sp,
                    color    = Color.White.copy(alpha = 0.75f)
                )
                Spacer(Modifier.height(10.dp))

                // Badge favoritos
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(999.dp))
                        .background(VerdeClaro.copy(alpha = 0.3f))
                        .padding(horizontal = 14.dp, vertical = 5.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.Favorite, null, tint = Color.White, modifier = Modifier.size(12.dp))
                        Spacer(Modifier.width(5.dp))
                        Text(
                            "${favoritosPlaces.size} favoritos",
                            fontSize   = 12.sp,
                            color      = Color.White,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }
        }

        Spacer(Modifier.height(20.dp))

        // ── Botón Ver mapa (ancho completo) ───────────────────
        Text(
            text       = "Explorar",
            fontSize   = 16.sp,
            fontWeight = FontWeight.SemiBold,
            color      = VerdeOscuro,
            modifier   = Modifier.padding(horizontal = 20.dp)
        )
        Spacer(Modifier.height(10.dp))

        AccionCard(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp),
            icono   = Icons.Default.Map,
            titulo  = "Ver mapa",
            color   = VerdeMedio,
            onClick = onViewMap
        )

        Spacer(Modifier.height(28.dp))

        // ── Recomendados ──────────────────────────────────────
        Row(
            modifier              = Modifier.fillMaxWidth().padding(horizontal = 20.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment     = Alignment.CenterVertically
        ) {
            Text(
                text       = "Recomendados para ti",
                fontSize   = 16.sp,
                fontWeight = FontWeight.SemiBold,
                color      = VerdeOscuro
            )
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.Star, null, tint = Color(0xFFFFC107), modifier = Modifier.size(14.dp))
                Spacer(Modifier.width(3.dp))
                Text("Destacados", fontSize = 11.sp, color = TextoGris)
            }
        }

        Spacer(Modifier.height(12.dp))

        if (cargandoMapa) {
            Box(
                modifier         = Modifier.fillMaxWidth().height(160.dp),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator(color = VerdeMedio, modifier = Modifier.size(32.dp))
            }
        } else {
            Row(
                modifier              = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                recomendados.forEach { lugar ->
                    RecomendadoCard(lugar = lugar)
                }
            }
        }

        Spacer(Modifier.height(28.dp))

        // ── Cerrar sesión ─────────────────────────────────────
        Button(
            onClick  = { authViewModel.logout(); onLogout() },
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .height(52.dp),
            shape  = RoundedCornerShape(14.dp),
            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFFFEBEE))
        ) {
            Icon(Icons.AutoMirrored.Filled.ExitToApp, null, tint = Color(0xFFE53935), modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
            Text("Cerrar sesión", color = Color(0xFFE53935), fontWeight = FontWeight.SemiBold)
        }

        Spacer(Modifier.height(32.dp))
    }

    // ── Dialog foto ───────────────────────────────────────────
    if (showDialog) {
        AlertDialog(
            onDismissRequest = { showDialog = false },
            title            = { Text("Cambiar foto de perfil") },
            text             = { Text("Selecciona una opción") },
            confirmButton    = {
                TextButton(onClick = { cameraLauncher.launch(null); showDialog = false }) {
                    Text("Cámara", color = VerdeMedio)
                }
            },
            dismissButton = {
                TextButton(onClick = { galleryLauncher.launch("image/*"); showDialog = false }) {
                    Text("Galería", color = VerdeMedio)
                }
            }
        )
    }
}

// ── Tarjeta recomendado (scroll horizontal) ───────────────────
@Composable
fun RecomendadoCard(lugar: Lugar) {
    val context = LocalContext.current

    Card(
        shape     = RoundedCornerShape(18.dp),
        colors    = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(4.dp),
        modifier  = Modifier.width(170.dp)
    ) {
        Column {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(110.dp)
            ) {
                AsyncImage(
                    model = ImageRequest.Builder(context)
                        .data(lugar.imagen_url ?: "")
                        .crossfade(true)
                        .build(),
                    contentDescription = lugar.nombre,
                    contentScale       = ContentScale.Crop,
                    modifier           = Modifier
                        .fillMaxSize()
                        .clip(RoundedCornerShape(topStart = 18.dp, topEnd = 18.dp))
                )
                Box(
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(8.dp)
                        .clip(RoundedCornerShape(999.dp))
                        .background(VerdeOscuro.copy(alpha = 0.85f))
                        .padding(horizontal = 8.dp, vertical = 3.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            Icons.Default.Star, null,
                            tint     = Color(0xFFFFC107),
                            modifier = Modifier.size(10.dp)
                        )
                        Spacer(Modifier.width(3.dp))
                        Text("Top", fontSize = 9.sp, color = Color.White, fontWeight = FontWeight.Bold)
                    }
                }
            }

            Column(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
            ) {
                Text(
                    text       = lugar.nombre,
                    fontSize   = 13.sp,
                    fontWeight = FontWeight.Bold,
                    color      = VerdeOscuro,
                    maxLines   = 1,
                    overflow   = TextOverflow.Ellipsis
                )
                Spacer(Modifier.height(4.dp))
                lugar.descripcion?.takeIf { it.isNotBlank() }?.let {
                    Text(
                        text       = it,
                        fontSize   = 11.sp,
                        color      = TextoGris,
                        maxLines   = 2,
                        overflow   = TextOverflow.Ellipsis,
                        lineHeight = 15.sp
                    )
                }
            }
        }
    }
}

// ── Componentes reutilizables ─────────────────────────────────

@Composable
fun StatCard(modifier: Modifier = Modifier, valor: String, label: String) {
    Card(
        modifier  = modifier,
        shape     = RoundedCornerShape(14.dp),
        colors    = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(2.dp)
    ) {
        Column(
            modifier            = Modifier.fillMaxWidth().padding(vertical = 14.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(valor, fontSize = 20.sp, fontWeight = FontWeight.Bold, color = VerdeOscuro)
            Text(label, fontSize = 11.sp, color = TextoGris)
        }
    }
}

@Composable
fun AccionCard(
    modifier: Modifier = Modifier,
    icono: ImageVector,
    titulo: String,
    color: Color,
    onClick: () -> Unit
) {
    Card(
        modifier  = modifier.clickable { onClick() },
        shape     = RoundedCornerShape(16.dp),
        colors    = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(2.dp)
    ) {
        Row(
            modifier          = Modifier.fillMaxWidth().padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier         = Modifier
                    .size(48.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(color.copy(alpha = 0.1f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(icono, null, tint = color, modifier = Modifier.size(24.dp))
            }
            Spacer(Modifier.width(14.dp))
            Text(titulo, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = VerdeOscuro)
        }
    }
}