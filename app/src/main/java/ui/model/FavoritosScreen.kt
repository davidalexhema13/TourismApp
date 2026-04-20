package com.turismomedellin.tourismapp.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.google.firebase.auth.FirebaseAuth
import com.turismomedellin.tourismapp.R
import com.turismomedellin.tourismapp.viewmodel.TouristPlacesViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FavoritosScreen(
    onBack: () -> Unit,
    viewModel: TouristPlacesViewModel = viewModel()
) {
    val uid = FirebaseAuth.getInstance().currentUser?.uid

    // ✅ Ahora usa favoritosPlaces directamente (ya tienen imágenes cargadas)
    val favoritos    by viewModel.favoritosPlaces.collectAsState()
    val cargando     by viewModel.cargandoFavoritos.collectAsState()

    LaunchedEffect(uid) {
        if (uid != null) {
            viewModel.cargarFavoritos(uid)
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text       = "Mis favoritos",
                        fontWeight = FontWeight.SemiBold,
                        fontSize   = 18.sp
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(
                            imageVector        = Icons.Default.ArrowBack,
                            contentDescription = "Volver"
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.White)
            )
        },
        containerColor = Color(0xFFF8F8F8)
    ) { padding ->

        when {
            cargando -> {
                Box(
                    modifier         = Modifier.fillMaxSize().padding(padding),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator(color = Color(0xFF1B4332))
                }
            }

            favoritos.isEmpty() -> {
                Box(
                    modifier         = Modifier.fillMaxSize().padding(padding),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(
                            modifier         = Modifier
                                .size(72.dp)
                                .clip(CircleShape)
                                .background(Color(0xFFEEEEEE)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector        = Icons.Default.FavoriteBorder,
                                contentDescription = null,
                                tint               = Color(0xFFBBBBBB),
                                modifier           = Modifier.size(32.dp)
                            )
                        }
                        Text(
                            text       = "Aún no tienes favoritos",
                            fontWeight = FontWeight.SemiBold,
                            fontSize   = 16.sp,
                            color      = Color(0xFF333333)
                        )
                        Text(
                            text     = "Toca el corazón en cualquier lugar\npara guardarlo aquí",
                            fontSize = 13.sp,
                            color    = Color(0xFF999999)
                        )
                    }
                }
            }

            else -> {
                LazyColumn(
                    modifier            = Modifier.fillMaxSize().padding(padding),
                    contentPadding      = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    item {
                        Text(
                            text     = "${favoritos.size} lugares guardados",
                            fontSize = 13.sp,
                            color    = Color(0xFF999999),
                            modifier = Modifier.padding(bottom = 4.dp)
                        )
                    }

                    items(favoritos) { lugar ->
                        TarjetaFavorito(
                            nombre           = lugar.name,
                            descripcion      = lugar.description,
                            imagenUrl        = lugar.imageUrl,  // ✅ Ya viene con la URL correcta
                            onQuitarFavorito = {
                                if (uid != null) {
                                    viewModel.quitarFavorito(uid, lugar.id.toInt())
                                }
                            }
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun TarjetaFavorito(
    nombre: String,
    descripcion: String,
    imagenUrl: String?,
    onQuitarFavorito: () -> Unit
) {
    Surface(
        shape           = RoundedCornerShape(16.dp),
        color           = Color.White,
        shadowElevation = 2.dp,
        modifier        = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier          = Modifier.fillMaxWidth().height(100.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            AsyncImage(
                model = ImageRequest.Builder(LocalContext.current)
                    .data(imagenUrl?.takeIf { it.isNotBlank() })
                    .crossfade(true)
                    // ✅ Sin caché para asegurar imagen fresca
                    .memoryCachePolicy(coil.request.CachePolicy.DISABLED)
                    .diskCachePolicy(coil.request.CachePolicy.DISABLED)
                    .build(),
                contentDescription = nombre,
                contentScale       = ContentScale.Crop,
                placeholder        = painterResource(R.drawable.profile),
                error              = painterResource(R.drawable.profile),
                modifier           = Modifier
                    .width(100.dp)
                    .fillMaxHeight()
                    .clip(RoundedCornerShape(topStart = 16.dp, bottomStart = 16.dp))
            )

            Column(
                modifier            = Modifier
                    .weight(1f)
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Text(
                        text       = nombre,
                        fontWeight = FontWeight.SemiBold,
                        fontSize   = 15.sp,
                        color      = Color(0xFF1A1A1A),
                        maxLines   = 1
                    )
                    Text(
                        text     = descripcion,
                        fontSize = 12.sp,
                        color    = Color(0xFF666666),
                        maxLines = 2
                    )
                }
            }

            IconButton(
                onClick  = onQuitarFavorito,
                modifier = Modifier.padding(end = 4.dp)
            ) {
                Icon(
                    imageVector        = Icons.Default.Favorite,
                    contentDescription = "Quitar de favoritos",
                    tint               = Color(0xFFE53935),
                    modifier           = Modifier.size(22.dp)
                )
            }
        }
    }
}