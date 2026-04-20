package com.turismomedellin.tourismapp.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.turismomedellin.tourismapp.model.Categoria
import com.turismomedellin.tourismapp.model.Lugar
import com.turismomedellin.tourismapp.ui.model.RetrofitClient
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import retrofit2.await

class LugaresViewModel : ViewModel() {

    private val db = FirebaseFirestore.getInstance()

    private val _lugares = MutableStateFlow<List<Lugar>>(emptyList())
    val lugares: StateFlow<List<Lugar>> = _lugares

    private val _categorias = MutableStateFlow<List<Categoria>>(emptyList())
    val categorias: StateFlow<List<Categoria>> = _categorias

    private val _cargando = MutableStateFlow(false)
    val cargando: StateFlow<Boolean> = _cargando

    private val _error = MutableStateFlow<String?>(null)
    val error: StateFlow<String?> = _error

    // ── Favoritos ────────────────────────────────────────────
    private val _favoritos = MutableStateFlow<Set<Int>>(emptySet())
    val favoritos: StateFlow<Set<Int>> = _favoritos

    // ── Visitados ────────────────────────────────────────────
    private val _visitados = MutableStateFlow<Set<Int>>(emptySet())
    val visitados: StateFlow<Set<Int>> = _visitados

    init {
        cargarLugares()
        cargarCategorias()
    }

    // ─────────────────────────────────────────────────────────
    // LUGARES
    // ─────────────────────────────────────────────────────────

    fun cargarLugares() {
        viewModelScope.launch {
            _cargando.value = true
            _error.value    = null
            try {
                _lugares.value = RetrofitClient.apiService.obtenerLugares().await()
            } catch (e: Exception) {
                _error.value = "Error al cargar lugares: ${e.message}"
            } finally {
                _cargando.value = false
            }
        }
    }

    fun cargarCategorias() {
        viewModelScope.launch {
            try {
                _categorias.value = RetrofitClient.apiService.obtenerCategorias().await()
            } catch (e: Exception) {
                _error.value = "Error al cargar categorías: ${e.message}"
            }
        }
    }

    fun filtrarPorCategoria(categoriaId: Int?) {
        viewModelScope.launch {
            _cargando.value = true
            try {
                _lugares.value = if (categoriaId == null) {
                    RetrofitClient.apiService.obtenerLugares().await()
                } else {
                    RetrofitClient.apiService.obtenerLugaresPorCategoria(categoriaId).await()
                }
            } catch (e: Exception) {
                _error.value = "Error: ${e.message}"
            } finally {
                _cargando.value = false
            }
        }
    }

    // ─────────────────────────────────────────────────────────
    // FAVORITOS — Firestore
    // ─────────────────────────────────────────────────────────

    fun cargarFavoritos(uid: String) {
        viewModelScope.launch {
            try {
                val doc = db.collection("users").document(uid).get().await()
                @Suppress("UNCHECKED_CAST")
                val lista = doc.get("favoritos") as? List<Long> ?: emptyList()
                _favoritos.value = lista.map { it.toInt() }.toSet()
            } catch (e: Exception) {
                _error.value = "Error al cargar favoritos: ${e.message}"
            }
        }
    }

    fun toggleFavorito(uid: String, lugarId: Int) {
        viewModelScope.launch {
            val esFavorito = _favoritos.value.contains(lugarId)

            // Optimistic update
            _favoritos.value = if (esFavorito) {
                _favoritos.value - lugarId
            } else {
                _favoritos.value + lugarId
            }

            try {
                val ref = db.collection("users").document(uid)
                if (esFavorito) {
                    ref.update("favoritos", FieldValue.arrayRemove(lugarId)).await()
                } else {
                    ref.update("favoritos", FieldValue.arrayUnion(lugarId)).await()
                }
            } catch (e: Exception) {
                // Revertir si falla
                _favoritos.value = if (esFavorito) {
                    _favoritos.value + lugarId
                } else {
                    _favoritos.value - lugarId
                }
                _error.value = "Error al actualizar favorito: ${e.message}"
            }
        }
    }

    // ─────────────────────────────────────────────────────────
    // VISITADOS — Firestore
    // ─────────────────────────────────────────────────────────

    fun cargarVisitados(uid: String) {
        viewModelScope.launch {
            try {
                val doc = db.collection("users").document(uid).get().await()
                @Suppress("UNCHECKED_CAST")
                val lista = doc.get("visitados") as? List<Long> ?: emptyList()
                _visitados.value = lista.map { it.toInt() }.toSet()
            } catch (e: Exception) {
                _error.value = "Error al cargar visitados: ${e.message}"
            }
        }
    }

    fun toggleVisitado(uid: String, lugarId: Int) {
        viewModelScope.launch {
            val esVisitado = _visitados.value.contains(lugarId)

            // Optimistic update
            _visitados.value = if (esVisitado) {
                _visitados.value - lugarId
            } else {
                _visitados.value + lugarId
            }

            try {
                val ref = db.collection("users").document(uid)
                if (esVisitado) {
                    ref.update("visitados", FieldValue.arrayRemove(lugarId)).await()
                } else {
                    ref.update("visitados", FieldValue.arrayUnion(lugarId)).await()
                }
            } catch (e: Exception) {
                // Revertir si falla
                _visitados.value = if (esVisitado) {
                    _visitados.value + lugarId
                } else {
                    _visitados.value - lugarId
                }
                _error.value = "Error al actualizar visitado: ${e.message}"
            }
        }
    }
}