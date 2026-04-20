package com.turismomedellin.tourismapp.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.StarOutline
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import java.text.SimpleDateFormat
import java.util.*

data class Comentario(
    val uid: String = "",
    val nombre: String = "",
    val fotoUrl: String = "",
    val estrellas: Int = 0,
    val texto: String = "",
    val fecha: Timestamp = Timestamp.now()
)

@Composable
fun ComentariosSection(lugarId: Int) {
    val db   = FirebaseFirestore.getInstance()
    val user = FirebaseAuth.getInstance().currentUser

    var comentarios            by remember { mutableStateOf<List<Comentario>>(emptyList()) }
    var yaComento              by remember { mutableStateOf(false) }
    var estrellasSeleccionadas by remember { mutableIntStateOf(0) }
    var textoComentario        by remember { mutableStateOf("") }
    var enviando               by remember { mutableStateOf(false) }
    var error                  by remember { mutableStateOf<String?>(null) }

    // ✅ Nombre y foto reales desde Firestore users/{uid}
    var nombreUsuario by remember { mutableStateOf("Usuario") }
    var fotoUsuario   by remember { mutableStateOf("") }

    LaunchedEffect(lugarId) {
        // Jala nombre y foto del usuario desde Firestore
        if (user != null) {
            db.collection("users")
                .document(user.uid)
                .get()
                .addOnSuccessListener { doc ->
                    nombreUsuario = doc.getString("name") ?: user.displayName ?: "Usuario"
                    fotoUsuario   = doc.getString("photo") ?: user.photoUrl?.toString() ?: ""
                }
        }

        // Escucha comentarios en tiempo real
        db.collection("comentarios")
            .document(lugarId.toString())
            .collection("reviews")
            .orderBy("fecha", Query.Direction.DESCENDING)
            .addSnapshotListener { snapshot, _ ->
                if (snapshot != null) {
                    comentarios = snapshot.documents.mapNotNull {
                        it.toObject(Comentario::class.java)
                    }
                    yaComento = comentarios.any { it.uid == user?.uid }
                }
            }
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
    ) {

        // ── Promedio estrellas ────────────────────────────────
        if (comentarios.isNotEmpty()) {
            val promedio = comentarios.map { it.estrellas }.average()
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier          = Modifier.padding(bottom = 8.dp)
            ) {
                Text(
                    text       = "%.1f".format(promedio),
                    fontSize   = 22.sp,
                    fontWeight = FontWeight.Bold,
                    color      = Color(0xFF1A1A1A)
                )
                Spacer(Modifier.width(6.dp))
                Row {
                    repeat(5) { i ->
                        Icon(
                            imageVector        = if (i < promedio.toInt()) Icons.Filled.Star
                            else Icons.Outlined.StarOutline,
                            contentDescription = null,
                            tint               = Color(0xFFFFC107),
                            modifier           = Modifier.size(18.dp)
                        )
                    }
                }
                Spacer(Modifier.width(6.dp))
                Text(
                    text     = "(${comentarios.size} reseñas)",
                    fontSize = 12.sp,
                    color    = Color.Gray
                )
            }
        }

        // ── Formulario nuevo comentario ───────────────────────
        if (user != null && !yaComento) {
            Surface(
                shape    = RoundedCornerShape(12.dp),
                color    = Color(0xFFF8F8F8),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 12.dp)
            ) {
                Column(modifier = Modifier.padding(12.dp)) {

                    Text(
                        text       = "Deja tu reseña",
                        fontWeight = FontWeight.SemiBold,
                        fontSize   = 14.sp,
                        color      = Color(0xFF1A1A1A),
                        modifier   = Modifier.padding(bottom = 8.dp)
                    )

                    // Selector estrellas
                    Row(modifier = Modifier.padding(bottom = 8.dp)) {
                        repeat(5) { i ->
                            IconButton(
                                onClick  = { estrellasSeleccionadas = i + 1 },
                                modifier = Modifier.size(32.dp)
                            ) {
                                Icon(
                                    imageVector        = if (i < estrellasSeleccionadas) Icons.Filled.Star
                                    else Icons.Outlined.StarOutline,
                                    contentDescription = null,
                                    tint               = Color(0xFFFFC107),
                                    modifier           = Modifier.size(26.dp)
                                )
                            }
                        }
                    }

                    // Campo texto — bloqueado hasta seleccionar estrellas
                    OutlinedTextField(
                        value         = textoComentario,
                        onValueChange = { textoComentario = it },
                        placeholder   = {
                            Text(
                                if (estrellasSeleccionadas == 0) "Primero selecciona una calificación ★"
                                else "Cuéntanos tu experiencia...",
                                fontSize = 13.sp
                            )
                        },
                        enabled    = estrellasSeleccionadas > 0,
                        modifier   = Modifier
                            .fillMaxWidth()
                            .height(90.dp),
                        shape      = RoundedCornerShape(10.dp),
                        textStyle  = LocalTextStyle.current.copy(fontSize = 13.sp),
                        colors     = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor     = Color(0xFF1B4332),
                            unfocusedBorderColor   = Color(0xFFDDDDDD),
                            disabledBorderColor    = Color(0xFFEEEEEE),
                            disabledContainerColor = Color(0xFFF0F0F0)
                        )
                    )

                    error?.let {
                        Text(
                            text     = it,
                            fontSize = 11.sp,
                            color    = Color(0xFFE53935),
                            modifier = Modifier.padding(top = 4.dp)
                        )
                    }

                    Spacer(Modifier.height(8.dp))

                    Button(
                        onClick  = {
                            when {
                                estrellasSeleccionadas == 0 ->
                                    error = "Debes seleccionar al menos 1 estrella"
                                textoComentario.isBlank() ->
                                    error = "Escribe un comentario"
                                else -> {
                                    error    = null
                                    enviando = true
                                    // ✅ Usa nombreUsuario y fotoUsuario de Firestore
                                    val comentario = hashMapOf(
                                        "uid"       to user.uid,
                                        "nombre"    to nombreUsuario,
                                        "fotoUrl"   to fotoUsuario,
                                        "estrellas" to estrellasSeleccionadas,
                                        "texto"     to textoComentario.trim(),
                                        "fecha"     to Timestamp.now()
                                    )
                                    db.collection("comentarios")
                                        .document(lugarId.toString())
                                        .collection("reviews")
                                        .add(comentario)
                                        .addOnSuccessListener {
                                            textoComentario        = ""
                                            estrellasSeleccionadas = 0
                                            enviando               = false
                                        }
                                        .addOnFailureListener {
                                            error    = "Error al enviar, intenta de nuevo"
                                            enviando = false
                                        }
                                }
                            }
                        },
                        enabled  = !enviando,
                        modifier = Modifier.align(Alignment.End),
                        shape    = RoundedCornerShape(10.dp),
                        colors   = ButtonDefaults.buttonColors(
                            containerColor = Color(0xFF1B4332)
                        )
                    ) {
                        if (enviando) {
                            CircularProgressIndicator(
                                color       = Color.White,
                                modifier    = Modifier.size(16.dp),
                                strokeWidth = 2.dp
                            )
                        } else {
                            Text("Publicar", color = Color.White, fontSize = 13.sp)
                        }
                    }
                }
            }
        }

        // ── Lista comentarios ─────────────────────────────────
        if (comentarios.isEmpty()) {
            Text(
                text     = "Sé el primero en comentar este lugar",
                fontSize = 13.sp,
                color    = Color.Gray,
                modifier = Modifier.padding(vertical = 8.dp)
            )
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                comentarios.take(5).forEach { c ->
                    TarjetaComentario(comentario = c)
                }
            }
        }

        Spacer(Modifier.height(8.dp))
    }
}

@Composable
fun TarjetaComentario(comentario: Comentario) {
    val fecha = remember(comentario.fecha) {
        SimpleDateFormat("d MMM yyyy", Locale("es", "CO"))
            .format(comentario.fecha.toDate())
    }

    Surface(
        shape           = RoundedCornerShape(12.dp),
        color           = Color.White,
        shadowElevation = 1.dp,
        modifier        = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(12.dp)) {

            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier          = Modifier.padding(bottom = 6.dp)
            ) {
                // Foto o inicial
                if (comentario.fotoUrl.isNotBlank()) {
                    AsyncImage(
                        model              = comentario.fotoUrl,
                        contentDescription = null,
                        contentScale       = ContentScale.Crop,
                        modifier           = Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                    )
                } else {
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                            .background(Color(0xFF1B4332)),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text       = comentario.nombre.firstOrNull()?.uppercase() ?: "U",
                            color      = Color.White,
                            fontWeight = FontWeight.Bold,
                            fontSize   = 15.sp
                        )
                    }
                }

                Spacer(Modifier.width(10.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text       = comentario.nombre,
                        fontWeight = FontWeight.SemiBold,
                        fontSize   = 13.sp,
                        color      = Color(0xFF1A1A1A)
                    )
                    Text(
                        text     = fecha,
                        fontSize = 11.sp,
                        color    = Color.Gray
                    )
                }

                // Estrellas
                Row {
                    repeat(5) { i ->
                        Icon(
                            imageVector        = if (i < comentario.estrellas) Icons.Filled.Star
                            else Icons.Outlined.StarOutline,
                            contentDescription = null,
                            tint               = Color(0xFFFFC107),
                            modifier           = Modifier.size(14.dp)
                        )
                    }
                }
            }

            Text(
                text       = comentario.texto,
                fontSize   = 13.sp,
                color      = Color(0xFF444444),
                lineHeight = 18.sp
            )
        }
    }
}