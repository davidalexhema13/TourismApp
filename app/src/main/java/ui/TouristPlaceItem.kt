package com.turismomedellin.tourismapp.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.google.accompanist.pager.*
import com.turismomedellin.tourismapp.model.TouristPlace

@OptIn(ExperimentalPagerApi::class)
@Composable
fun TouristPlaceItem(place: TouristPlace, onClick: (TouristPlace) -> Unit) {

    // 🔥 si hay varias imágenes usa esas, si no usa la vieja
    val imagenes = if (place.imagenes.isNotEmpty()) {
        place.imagenes.take(5)
    } else if (place.imageUrl.isNotEmpty()) {
        listOf(place.imageUrl)
    } else {
        listOf("https://picsum.photos/400/300") // fallback
    }

    val pagerState = rememberPagerState()

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick(place) }
    ) {

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(220.dp)
        ) {

            // 🔥 CARRUSEL
            HorizontalPager(
                count = imagenes.size,
                state = pagerState,
                modifier = Modifier.fillMaxSize()
            ) { page ->

                AsyncImage(
                    model = imagenes[page],
                    contentDescription = place.name,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxSize()
                        .clip(RoundedCornerShape(16.dp))
                )
            }

            // 🔢 CONTADOR
            Text(
                text = "${pagerState.currentPage + 1}/${imagenes.size}",
                color = Color.White,
                fontSize = 12.sp,
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(12.dp)
                    .background(Color.Black.copy(alpha = 0.6f))
                    .padding(horizontal = 8.dp, vertical = 4.dp)
            )

            // ⚪ DOTS
            HorizontalPagerIndicator(
                pagerState = pagerState,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 8.dp),
                activeColor = Color.White,
                inactiveColor = Color.Gray
            )

            // ❤️ FAVORITO
            IconButton(
                onClick = { /* luego conectamos API */ },
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(12.dp)
                    .background(Color.White, shape = CircleShape)
            ) {
                Icon(
                    imageVector = Icons.Default.FavoriteBorder,
                    contentDescription = "Favorito"
                )
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        Text(text = place.name, style = MaterialTheme.typography.titleMedium)
        Text(text = place.description, style = MaterialTheme.typography.bodyMedium)
        Text(text = "Horario: ${place.openHour} - ${place.closeHour}")
        Text(text = "Estado: ${place.manualStatus}")
    }
}