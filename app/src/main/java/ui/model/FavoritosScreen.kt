package com.turismomedellin.tourismapp.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.StarHalf
import androidx.compose.material.icons.outlined.StarOutline
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.turismomedellin.tourismapp.R
import com.turismomedellin.tourismapp.viewmodel.TouristPlacesViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FavoritosScreen(
    onBack: () -> Unit,
    viewModel: TouristPlacesViewModel = viewModel()
) {
    val uid = FirebaseAuth.getInstance().currentUser?.uid

    val favoritos by viewModel.favoritosPlaces.collectAsState()
    val cargando  by viewModel.cargandoFavoritos.collectAsState()

    LaunchedEffect(uid) {
        if (uid != null) viewModel.cargarFavoritos(uid)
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
                LazyVerticalGrid(
                    columns             = GridCells.Fixed(2),
                    modifier            = Modifier.fillMaxSize().padding(padding),
                    contentPadding      = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalArrangement   = Arrangement.spacedBy(12.dp)
                ) {
                    item(span = { GridItemSpan(2) }) {
                        Text(
                            text     = "${favoritos.size} lugares guardados",
                            fontSize = 13.sp,
                            color    = Color(0xFF999999),
                            modifier = Modifier.padding(bottom = 4.dp)
                        )
                    }

                    items(favoritos) { lugar ->
                        TarjetaFavoritoGrid(
                            nombre           = lugar.name,
                            descripcion      = lugar.description,
                            imagenUrl        = lugar.imageUrl,
                            lugarId          = lugar.id.toInt(),
                            onQuitarFavorito = {
                                if (uid != null) viewModel.quitarFavorito(uid, lugar.id.toInt())
                            }
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun TarjetaFavoritoGrid(
    nombre: String,
    descripcion: String,
    imagenUrl: String?,
    lugarId: Int,
    onQuitarFavorito: () -> Unit
) {
    var rating by remember { mutableFloatStateOf(0f) }

    LaunchedEffect(lugarId) {
        FirebaseFirestore.getInstance()
            .collection("comentarios")
            .document(lugarId.toString())
            .collection("reviews")
            .get()
            .addOnSuccessListener { snapshot ->
                val reviews = snapshot.documents
                if (reviews.isNotEmpty()) {
                    val promedio = reviews.mapNotNull {
                        it.getLong("estrellas")?.toFloat()
                    }.average().toFloat()
                    rating = promedio
                }
            }
    }

    Surface(
        shape           = RoundedCornerShape(14.dp),
        color           = Color.White,
        shadowElevation = 2.dp,
        modifier        = Modifier.fillMaxWidth()
    ) {
        Column {
            // Imagen con overlay
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(110.dp)
            ) {
                AsyncImage(
                    model = ImageRequest.Builder(LocalContext.current)
                        .data(imagenUrl?.takeIf { it.isNotBlank() })
                        .crossfade(true)
                        .memoryCachePolicy(coil.request.CachePolicy.DISABLED)
                        .diskCachePolicy(coil.request.CachePolicy.DISABLED)
                        .build(),
                    contentDescription = nombre,
                    contentScale       = ContentScale.Crop,
                    placeholder        = painterResource(R.drawable.profile),
                    error              = painterResource(R.drawable.profile),
                    modifier           = Modifier
                        .fillMaxSize()
                        .clip(RoundedCornerShape(topStart = 14.dp, topEnd = 14.dp))
                )

                // Gradiente oscuro abajo para el rating
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .clip(RoundedCornerShape(topStart = 14.dp, topEnd = 14.dp))
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(Color.Transparent, Color(0x88000000)),
                                startY = 40f
                            )
                        )
                )

                // Botón favorito arriba a la derecha
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(6.dp)
                        .size(28.dp)
                        .clip(CircleShape)
                        .background(Color(0x33000000)),
                    contentAlignment = Alignment.Center
                ) {
                    IconButton(
                        onClick  = onQuitarFavorito,
                        modifier = Modifier.size(28.dp)
                    ) {
                        Icon(
                            imageVector        = Icons.Default.Favorite,
                            contentDescription = "Quitar de favoritos",
                            tint               = Color(0xFFE53935),
                            modifier           = Modifier.size(16.dp)
                        )
                    }
                }

                // Rating sobre la imagen abajo a la izquierda
                if (rating > 0f) {
                    Row(
                        modifier              = Modifier
                            .align(Alignment.BottomStart)
                            .padding(8.dp),
                        verticalAlignment     = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        val fullStars  = rating.toInt()
                        val hasHalf    = (rating - fullStars) >= 0.5f
                        val emptyStars = 5 - fullStars - if (hasHalf) 1 else 0

                        repeat(fullStars) {
                            Icon(
                                imageVector        = Icons.Filled.Star,
                                contentDescription = null,
                                tint               = Color(0xFFFFC107),
                                modifier           = Modifier.size(11.dp)
                            )
                        }
                        if (hasHalf) {
                            Icon(
                                imageVector        = Icons.Filled.StarHalf,
                                contentDescription = null,
                                tint               = Color(0xFFFFC107),
                                modifier           = Modifier.size(11.dp)
                            )
                        }
                        repeat(emptyStars) {
                            Icon(
                                imageVector        = Icons.Outlined.StarOutline,
                                contentDescription = null,
                                tint               = Color(0xFFDDDDDD),
                                modifier           = Modifier.size(11.dp)
                            )
                        }
                        Text(
                            text       = "%.1f".format(rating),
                            fontSize   = 10.sp,
                            color      = Color.White,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }

            // Texto debajo
            Column(
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 9.dp),
                verticalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Text(
                    text       = nombre,
                    fontWeight = FontWeight.SemiBold,
                    fontSize   = 13.sp,
                    color      = Color(0xFF1A1A1A),
                    maxLines   = 1,
                    overflow   = TextOverflow.Ellipsis
                )
                Text(
                    text       = descripcion,
                    fontSize   = 11.sp,
                    color      = Color(0xFF666666),
                    maxLines   = 2,
                    overflow   = TextOverflow.Ellipsis,
                    lineHeight = 15.sp
                )
            }
        }
    }
}