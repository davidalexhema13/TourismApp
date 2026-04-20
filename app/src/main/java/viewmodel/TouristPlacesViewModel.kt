package com.turismomedellin.tourismapp.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import com.turismomedellin.tourismapp.model.*
import com.turismomedellin.tourismapp.ui.model.RetrofitClient
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import retrofit2.Call
import retrofit2.Callback
import retrofit2.Response
import java.util.Collections
import java.util.concurrent.atomic.AtomicInteger

class TouristPlacesViewModel : ViewModel() {

    private val _places = MutableStateFlow<List<TouristPlace>>(emptyList())
    val places: StateFlow<List<TouristPlace>> = _places

    fun cargarLugares() {
        RetrofitClient.apiService.obtenerLugares().enqueue(object : Callback<List<Lugar>> {
            override fun onResponse(call: Call<List<Lugar>>, response: Response<List<Lugar>>) {
                if (!response.isSuccessful) return
                val lugares = response.body() ?: return
                if (lugares.isEmpty()) { _places.value = emptyList(); return }

                val listaFinal = Collections.synchronizedList(mutableListOf<TouristPlace>())
                val pendientes = AtomicInteger(lugares.size)

                lugares.forEach { lugar ->
                    RetrofitClient.apiService.obtenerImagenesLugar(lugar.id)
                        .enqueue(object : Callback<List<LugarImagen>> {
                            override fun onResponse(
                                call: Call<List<LugarImagen>>,
                                response: Response<List<LugarImagen>>
                            ) {
                                val imagenes = if (response.isSuccessful) {
                                    response.body()
                                        ?.map { it.imagen_url }
                                        ?.filter { it.isNotBlank() }
                                        ?: emptyList()
                                } else emptyList()

                                val imagenPrincipal = imagenes.firstOrNull()
                                    ?: lugar.imagen_url?.takeIf { it.isNotBlank() }
                                    ?: ""

                                val imagenesFinales = imagenes.ifEmpty {
                                    listOf(lugar.imagen_url ?: "").filter { it.isNotBlank() }
                                }

                                listaFinal.add(
                                    TouristPlace(
                                        id           = lugar.id.toString(),
                                        name         = lugar.nombre,
                                        description  = lugar.descripcion,
                                        imageUrl     = imagenPrincipal,
                                        imagenes     = imagenesFinales,
                                        latitude     = lugar.latitud,
                                        longitude    = lugar.longitud,
                                        openHour     = "N/A",
                                        closeHour    = "N/A",
                                        manualStatus = "Activo"
                                    )
                                )

                                if (pendientes.decrementAndGet() == 0) {
                                    _places.value = listaFinal.toList()
                                }
                            }

                            override fun onFailure(call: Call<List<LugarImagen>>, t: Throwable) {
                                Log.e("VM", "Error imágenes lugar ${lugar.id}: ${t.message}")

                                listaFinal.add(
                                    TouristPlace(
                                        id           = lugar.id.toString(),
                                        name         = lugar.nombre,
                                        description  = lugar.descripcion,
                                        imageUrl     = lugar.imagen_url?.takeIf { it.isNotBlank() } ?: "",
                                        imagenes     = listOf(lugar.imagen_url ?: "").filter { it.isNotBlank() },
                                        latitude     = lugar.latitud,
                                        longitude    = lugar.longitud,
                                        openHour     = "N/A",
                                        closeHour    = "N/A",
                                        manualStatus = "Activo"
                                    )
                                )

                                if (pendientes.decrementAndGet() == 0) {
                                    _places.value = listaFinal.toList()
                                }
                            }
                        })
                }
            }

            override fun onFailure(call: Call<List<Lugar>>, t: Throwable) {
                Log.e("VM", "Error lugares: ${t.message}")
            }
        })
    }

    // ── Categorías ───────────────────────────────────────────
    private val _categorias = MutableStateFlow<List<Categoria>>(emptyList())
    val categorias: StateFlow<List<Categoria>> = _categorias

    fun cargarCategorias() {
        RetrofitClient.apiService.obtenerCategorias()
            .enqueue(object : Callback<List<Categoria>> {
                override fun onResponse(call: Call<List<Categoria>>, response: Response<List<Categoria>>) {
                    if (response.isSuccessful) _categorias.value = response.body() ?: emptyList()
                }
                override fun onFailure(call: Call<List<Categoria>>, t: Throwable) {
                    Log.e("VM", "Error categorias: ${t.message}")
                }
            })
    }

    // ── Favoritos ────────────────────────────────────────────
    private val _favoritosIds = MutableStateFlow<Set<Int>>(emptySet())
    val favoritosIds: StateFlow<Set<Int>> = _favoritosIds

    private val _cargandoFavoritos = MutableStateFlow(false)
    val cargandoFavoritos: StateFlow<Boolean> = _cargandoFavoritos

    // ✅ NUEVO: lista de TouristPlace ya enriquecidos con imágenes, solo los favoritos
    private val _favoritosPlaces = MutableStateFlow<List<TouristPlace>>(emptyList())
    val favoritosPlaces: StateFlow<List<TouristPlace>> = _favoritosPlaces

    fun cargarFavoritos(uid: String) {
        _cargandoFavoritos.value = true
        RetrofitClient.apiService.obtenerMisFavoritos(uid)
            .enqueue(object : Callback<List<Lugar>> {
                override fun onResponse(call: Call<List<Lugar>>, response: Response<List<Lugar>>) {
                    if (!response.isSuccessful) {
                        _cargandoFavoritos.value = false
                        return
                    }
                    val lugares = response.body() ?: emptyList()
                    _favoritosIds.value = lugares.map { it.id }.toSet()

                    if (lugares.isEmpty()) {
                        _favoritosPlaces.value = emptyList()
                        _cargandoFavoritos.value = false
                        return
                    }

                    // ✅ Cargar imágenes de cada favorito igual que cargarLugares()
                    val listaFinal = Collections.synchronizedList(mutableListOf<TouristPlace>())
                    val pendientes = AtomicInteger(lugares.size)

                    lugares.forEach { lugar ->
                        RetrofitClient.apiService.obtenerImagenesLugar(lugar.id)
                            .enqueue(object : Callback<List<LugarImagen>> {
                                override fun onResponse(
                                    call: Call<List<LugarImagen>>,
                                    response: Response<List<LugarImagen>>
                                ) {
                                    val imagenes = if (response.isSuccessful) {
                                        response.body()
                                            ?.map { it.imagen_url }
                                            ?.filter { it.isNotBlank() }
                                            ?: emptyList()
                                    } else emptyList()

                                    val imagenPrincipal = imagenes.firstOrNull()
                                        ?: lugar.imagen_url?.takeIf { it.isNotBlank() }
                                        ?: ""

                                    listaFinal.add(
                                        TouristPlace(
                                            id           = lugar.id.toString(),
                                            name         = lugar.nombre,
                                            description  = lugar.descripcion,
                                            imageUrl     = imagenPrincipal,
                                            imagenes     = imagenes.ifEmpty {
                                                listOf(lugar.imagen_url ?: "").filter { it.isNotBlank() }
                                            },
                                            latitude     = lugar.latitud,
                                            longitude    = lugar.longitud,
                                            openHour     = "N/A",
                                            closeHour    = "N/A",
                                            manualStatus = "Activo"
                                        )
                                    )

                                    if (pendientes.decrementAndGet() == 0) {
                                        _favoritosPlaces.value = listaFinal.toList()
                                        _cargandoFavoritos.value = false
                                    }
                                }

                                override fun onFailure(call: Call<List<LugarImagen>>, t: Throwable) {
                                    Log.e("VM", "Error imágenes favorito ${lugar.id}: ${t.message}")

                                    listaFinal.add(
                                        TouristPlace(
                                            id           = lugar.id.toString(),
                                            name         = lugar.nombre,
                                            description  = lugar.descripcion,
                                            imageUrl     = lugar.imagen_url?.takeIf { it.isNotBlank() } ?: "",
                                            imagenes     = listOf(lugar.imagen_url ?: "").filter { it.isNotBlank() },
                                            latitude     = lugar.latitud,
                                            longitude    = lugar.longitud,
                                            openHour     = "N/A",
                                            closeHour    = "N/A",
                                            manualStatus = "Activo"
                                        )
                                    )

                                    if (pendientes.decrementAndGet() == 0) {
                                        _favoritosPlaces.value = listaFinal.toList()
                                        _cargandoFavoritos.value = false
                                    }
                                }
                            })
                    }
                }

                override fun onFailure(call: Call<List<Lugar>>, t: Throwable) {
                    Log.e("VM", "Error favoritos: ${t.message}")
                    _cargandoFavoritos.value = false
                }
            })
    }

    fun agregarFavorito(usuarioUid: String, lugarId: Int) {
        _favoritosIds.value = _favoritosIds.value + lugarId
        RetrofitClient.apiService.agregarFavorito(FavoritoRequest(usuarioUid, lugarId))
            .enqueue(object : Callback<Map<String, String>> {
                override fun onResponse(call: Call<Map<String, String>>, response: Response<Map<String, String>>) {
                    if (!response.isSuccessful) _favoritosIds.value = _favoritosIds.value - lugarId
                    else cargarFavoritos(usuarioUid) // ✅ Recarga la lista con imagen
                }
                override fun onFailure(call: Call<Map<String, String>>, t: Throwable) {
                    _favoritosIds.value = _favoritosIds.value - lugarId
                }
            })
    }

    fun quitarFavorito(uid: String, lugarId: Int) {
        _favoritosIds.value = _favoritosIds.value - lugarId
        // ✅ Quitar también de favoritosPlaces inmediatamente
        _favoritosPlaces.value = _favoritosPlaces.value.filter { it.id.toInt() != lugarId }

        RetrofitClient.apiService.eliminarFavorito(FavoritoRequest(uid, lugarId))
            .enqueue(object : Callback<Map<String, String>> {
                override fun onResponse(call: Call<Map<String, String>>, response: Response<Map<String, String>>) {
                    if (!response.isSuccessful) cargarFavoritos(uid)
                }
                override fun onFailure(call: Call<Map<String, String>>, t: Throwable) {
                    cargarFavoritos(uid)
                }
            })
    }

    fun obtenerFavoritosLocales(): List<TouristPlace> {
        return _favoritosPlaces.value
    }

    fun toggleFavorito(uid: String, lugarId: Int) {
        if (_favoritosIds.value.contains(lugarId)) quitarFavorito(uid, lugarId)
        else agregarFavorito(uid, lugarId)
    }
}