package com.turismomedellin.tourismapp.ui.model

import com.turismomedellin.tourismapp.model.LugarImagen

import com.turismomedellin.tourismapp.model.Lugar
import com.turismomedellin.tourismapp.model.Categoria
import com.turismomedellin.tourismapp.model.FavoritoRequest
import retrofit2.Call
import retrofit2.http.*

interface ApiService {

    // -------------------------
    // LUGARES
    // -------------------------

    @GET("lugares")
    fun obtenerLugares(): Call<List<Lugar>>

    @GET("lugares/{id}")
    fun obtenerDetalleLugar(
        @Path("id") id: Int
    ): Call<Lugar>

    // -------------------------
    // CATEGORIAS
    // -------------------------

    @GET("categorias")
    fun obtenerCategorias(): Call<List<Categoria>>

    @GET("lugares/categoria/{id}")
    fun obtenerLugaresPorCategoria(
        @Path("id") categoriaId: Int
    ): Call<List<Lugar>>

    // -------------------------
    // FAVORITOS
    // -------------------------

    @POST("favoritos/agregar")
    fun agregarFavorito(
        @Body favorito: FavoritoRequest  // ← CAMBIO: @Body en vez de @Query
    ): Call<Map<String, String>>

    @GET("favoritos/mis-lugares/{usuario_uid}")
    fun obtenerMisFavoritos(
        @Path("usuario_uid") usuarioUid: String
    ): Call<List<Lugar>>





    @GET("lugares/{id}/imagenes")
    fun obtenerImagenesLugar(
        @Path("id") id: Int
    ): Call<List<LugarImagen>>


    @POST("favoritos/eliminar")
    fun eliminarFavorito(
        @Body favorito: FavoritoRequest
    ): Call<Map<String, String>>

}