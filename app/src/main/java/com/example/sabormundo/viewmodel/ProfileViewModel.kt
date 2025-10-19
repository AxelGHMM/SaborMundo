package com.example.sabormundo.viewmodel

import android.util.Log
import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.sabormundo.data.model.Meal
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await

class ProfileViewModel : ViewModel() {

    private val auth = FirebaseAuth.getInstance()
    private val firestore = FirebaseFirestore.getInstance()

    // LiveData para enviar la lista de favoritos a la Activity
    private val _favoritesLiveData = MutableLiveData<List<Meal>>()
    val favoritesLiveData: LiveData<List<Meal>> get() = _favoritesLiveData

    /**
     * Busca en Firestore la lista de recetas favoritas del usuario actual.
     */
    fun fetchFavorites() {
        val userId = auth.currentUser?.uid
        if (userId == null) {
            Log.w("ProfileViewModel", "No hay usuario para buscar favoritos.")
            return
        }

        viewModelScope.launch {
            try {
                // Va a /users/{ID_DE_USUARIO}/favorites
                val snapshot = firestore.collection("users").document(userId)
                    .collection("favorites").get().await()

                // Convierte los documentos de Firestore de nuevo a objetos Meal
                val meals = snapshot.toObjects(Meal::class.java)
                _favoritesLiveData.value = meals
                Log.d("ProfileViewModel", "Se encontraron ${meals.size} favoritos.")

            } catch (e: Exception) {
                Log.e("ProfileViewModel", "Error al buscar favoritos", e)
            }
        }
    }

    /**
     * Cierra la sesión del usuario actual.
     */
    fun logout() {
        auth.signOut()
    }
}