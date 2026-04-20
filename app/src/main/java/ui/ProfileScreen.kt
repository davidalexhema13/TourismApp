package com.turismomedellin.tourismapp.ui

import android.net.Uri
import android.provider.MediaStore
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.ExitToApp
import androidx.compose.material.icons.filled.Map
import androidx.compose.material.icons.filled.Place
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.rememberAsyncImagePainter
import com.turismomedellin.tourismapp.R
import com.turismomedellin.tourismapp.viewmodel.AuthViewModel

private val VerdeOscuro = Color(0xFF1B4332)
private val VerdeMedio  = Color(0xFF2D6A4F)
private val VerdeClaro  = Color(0xFF52B788)
private val VerdeSuave  = Color(0xFFD8F3DC)
private val TextoGris   = Color(0xFF6B7280)

@Composable
fun ProfileScreen(
    authViewModel: AuthViewModel,
    onLogout: () -> Unit,
    onViewMap: () -> Unit,
    onAdminClick: () -> Unit,
    onPlacesStatusClick: () -> Unit,
    onExploreClick: () -> Unit
) {
    LaunchedEffect(Unit) {
        authViewModel.loadUserRole()
    }

    val user = authViewModel.getCurrentUser()
    val userNamer = authViewModel.userName.collectAsState()
    val userPhotoUrl = authViewModel.userPhotoUrl.collectAsState() // ← URL desde Firestore
    val context = LocalContext.current

    var showDialog by remember { mutableStateOf(false) }
    var isUploadingPhoto by remember { mutableStateOf(false) }

    // ── Galería ───────────────────────────────────────────────────────────────
    val galleryLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        uri?.let {
            isUploadingPhoto = true
            authViewModel.uploadProfilePhoto(it) { success ->
                isUploadingPhoto = false
            }
        }
    }

    // ── Cámara ────────────────────────────────────────────────────────────────
    val cameraLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicturePreview()
    ) { bitmap ->
        bitmap?.let {
            val path = MediaStore.Images.Media.insertImage(
                context.contentResolver, it,
                "profile_${System.currentTimeMillis()}", null
            )
            val uri = Uri.parse(path)
            isUploadingPhoto = true
            authViewModel.uploadProfilePhoto(uri) { success ->
                isUploadingPhoto = false
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFFF8FAF9))
            .verticalScroll(rememberScrollState())
    ) {
        // ── Header ────────────────────────────────────────────────────────────
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(280.dp)
                .background(
                    Brush.verticalGradient(listOf(VerdeOscuro, VerdeMedio))
                )
        ) {
            // Círculos decorativos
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
                modifier = Modifier
                    .fillMaxSize()
                    .padding(top = 48.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // ── Foto de perfil ─────────────────────────────────────────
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
                                rememberAsyncImagePainter(userPhotoUrl.value) // ← carga desde URL
                            else
                                painterResource(id = R.drawable.profile),    // ← imagen por defecto
                            contentDescription = "Foto de perfil",
                            modifier = Modifier.fillMaxSize(),
                            contentScale = ContentScale.Crop
                        )

                        // Indicador de carga mientras sube la foto
                        if (isUploadingPhoto) {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(Color.Black.copy(alpha = 0.4f)),
                                contentAlignment = Alignment.Center
                            ) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(30.dp),
                                    color = Color.White,
                                    strokeWidth = 3.dp
                                )
                            }
                        }
                    }

                    // Botón editar
                    Box(
                        modifier = Modifier
                            .size(28.dp)
                            .clip(CircleShape)
                            .background(VerdeClaro)
                            .clickable { showDialog = true },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Edit,
                            contentDescription = "Editar foto",
                            tint = Color.White,
                            modifier = Modifier.size(14.dp)
                        )
                    }
                }

                Spacer(Modifier.height(14.dp))

                // Nombre
                Text(
                    text = userNamer.value.ifEmpty { "Usuario" },
                    fontSize = 22.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.White
                )

                Spacer(Modifier.height(4.dp))

                // Email
                Text(
                    text = user?.email ?: "Sin correo",
                    fontSize = 13.sp,
                    color = Color.White.copy(alpha = 0.75f)
                )

                Spacer(Modifier.height(10.dp))

                // Badge rol
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(999.dp))
                        .background(VerdeClaro.copy(alpha = 0.3f))
                        .padding(horizontal = 14.dp, vertical = 5.dp)
                ) {
                    //Text(
                     //   text = "Turista VIP",
                     //   fontSize = 12.sp,
                     //   color = Color.White,
                      //  fontWeight = FontWeight.SemiBold
                   // )
                }
            }
        }

        Spacer(Modifier.height(20.dp))

        // ── Explorar ──────────────────────────────────────────────────────────
        Text(
            text = "Explorar",
            fontSize = 16.sp,
            fontWeight = FontWeight.SemiBold,
            color = VerdeOscuro,
            modifier = Modifier.padding(horizontal = 20.dp)
        )

        Spacer(Modifier.height(10.dp))

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            AccionCard(
                modifier = Modifier.weight(1f),
                icono = Icons.Default.Map,
                titulo = "Ver mapa",
                color = VerdeMedio,
                onClick = onViewMap
            )
            AccionCard(
                modifier = Modifier.weight(1f),
                icono = Icons.Default.Search,
                titulo = "Explorar",
                color = VerdeMedio,
                onClick = onExploreClick
            )
        }

        Spacer(Modifier.height(12.dp))

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            //AccionCard(
              //  modifier = Modifier.weight(1f),
             //   icono = Icons.Default.Place,
             //   titulo = "Estado lugares",
               // color = Color(0xFF1565C0),
             //   onClick = onPlacesStatusClick
          //  )
          //  AccionCard(
           //     modifier = Modifier.weight(1f),
           //     icono = Icons.Default.Settings,
          //      titulo = "Admin usuarios",
          //      color = Color(0xFF1565C0),
           //     onClick = onAdminClick
          //  )
        }

        Spacer(Modifier.height(24.dp))

        // ── Cerrar sesión ─────────────────────────────────────────────────────
        Button(
            onClick = {
                authViewModel.logout()
                onLogout()
            },
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .height(52.dp),
            shape = RoundedCornerShape(14.dp),
            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFFFEBEE))
        ) {
            Icon(
                imageVector = Icons.Default.ExitToApp,
                contentDescription = null,
                tint = Color(0xFFE53935),
                modifier = Modifier.size(18.dp)
            )
            Spacer(Modifier.width(8.dp))
            Text(
                text = "Cerrar sesión",
                color = Color(0xFFE53935),
                fontWeight = FontWeight.SemiBold
            )
        }

        Spacer(Modifier.height(32.dp))
    }

    // ── Dialog foto ───────────────────────────────────────────────────────────
    if (showDialog) {
        AlertDialog(
            onDismissRequest = { showDialog = false },
            title = { Text("Cambiar foto de perfil") },
            text  = { Text("Selecciona una opción") },
            confirmButton = {
                TextButton(onClick = {
                    cameraLauncher.launch(null)
                    showDialog = false
                }) { Text("Cámara", color = VerdeMedio) }
            },
            dismissButton = {
                TextButton(onClick = {
                    galleryLauncher.launch("image/*")
                    showDialog = false
                }) { Text("Galería", color = VerdeMedio) }
            }
        )
    }
}

// ── Componentes reutilizables ─────────────────────────────────────────────────

@Composable
fun StatCard(modifier: Modifier = Modifier, valor: String, label: String) {
    Card(
        modifier = modifier,
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(2.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 14.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = valor,
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold,
                color = VerdeOscuro
            )
            Text(
                text = label,
                fontSize = 11.sp,
                color = TextoGris
            )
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
        modifier = modifier.clickable { onClick() },
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(2.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(color.copy(alpha = 0.1f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icono,
                    contentDescription = null,
                    tint = color,
                    modifier = Modifier.size(24.dp)
                )
            }
            Spacer(Modifier.height(8.dp))
            Text(
                text = titulo,
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
                color = VerdeOscuro
            )
        }
    }
}