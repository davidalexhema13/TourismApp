package com.turismomedellin.tourismapp.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.google.android.gms.maps.model.LatLng
import com.google.maps.android.PolyUtil
import com.turismomedellin.tourismapp.network.DirectionsService
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory

class NavigationViewModel : ViewModel() {

    private val _rutaPuntos = MutableStateFlow<List<LatLng>>(emptyList())
    val rutaPuntos: StateFlow<List<LatLng>> = _rutaPuntos

    private val _cargando = MutableStateFlow(false)
    val cargando: StateFlow<Boolean> = _cargando

    private val _error = MutableStateFlow<String?>(null)
    val error: StateFlow<String?> = _error

    private val retrofit = Retrofit.Builder()
        .baseUrl("https://maps.googleapis.com/")
        .addConverterFactory(GsonConverterFactory.create())
        .build()

    private val service = retrofit.create(DirectionsService::class.java)

    fun obtenerRuta(
        origen: LatLng,
        destino: LatLng,
        apiKey: String
    ) {

        viewModelScope.launch {

            _cargando.value = true
            _error.value = null
            _rutaPuntos.value = emptyList()

            try {

                val origenStr = "${origen.latitude},${origen.longitude}"
                val destinoStr = "${destino.latitude},${destino.longitude}"

                Log.e("RUTA_DEBUG", "ORIGEN: $origenStr")
                Log.e("RUTA_DEBUG", "DESTINO: $destinoStr")

                val response = service.getDirections(
                    origin = origenStr,
                    destination = destinoStr,
                    apiKey = apiKey
                )

                // 🔥 ESTO ES LO IMPORTANTE
                Log.e("RUTA_DEBUG", "STATUS: ${response.status}")
                Log.e("RUTA_DEBUG", "ROUTES: ${response.routes.size}")

                if (response.routes.isNotEmpty()) {

                    val polyline = response.routes[0].overview_polyline.points
                    val puntos = PolyUtil.decode(polyline)

                    _rutaPuntos.value = puntos

                    Log.d("RUTA", "Ruta OK: ${puntos.size} puntos")

                } else {

                    Log.e("RUTA", "❌ Google no devolvió rutas")
                    _error.value = "No se encontró ruta"

                }

            } catch (e: Exception) {

                Log.e("RUTA", "❌ Error obteniendo ruta", e)
                _error.value = "Error: ${e.message}"

            } finally {

                _cargando.value = false

            }
        }
    }

    fun limpiarRuta() {
        _rutaPuntos.value = emptyList()
        _error.value = null
    }
}