package com.example.sabormundo.data

import android.util.Log
import com.example.sabormundo.data.model.Meal
import com.example.sabormundo.data.model.MealsResponse
import com.example.sabormundo.network.RetrofitClient
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.tasks.await

class RecipeRepository {

    private val apiService = RetrofitClient.apiService
    private val firestore = FirebaseFirestore.getInstance()
    private val auth = FirebaseAuth.getInstance()

    private val userId: String?
        get() = auth.currentUser?.uid

    suspend fun searchRecipes(query: String): List<Meal>? {
        return try {
            val response = apiService.searchByName(query)
            if (response.isSuccessful) {
                response.body()?.meals
            } else {
                Log.w("RecipeRepository", "searchRecipes API call failed with code: ${response.code()}")
                null
            }
        } catch (e: Exception) {
            Log.e("RecipeRepository", "Error en searchRecipes", e)
            null
        }
    }

    suspend fun getRandomRecipe(): Meal? {
        return try {
            val response = apiService.getRandomMeal()
            if (response.isSuccessful) {
                response.body()?.meals?.firstOrNull()
            } else {
                Log.w("RecipeRepository", "getRandomRecipe API call failed with code: ${response.code()}")
                null
            }
        } catch (e: Exception) {
            Log.e("RecipeRepository", "Error en getRandomRecipe", e)
            null
        }
    }

    suspend fun getRecipeDetails(id: String): Meal? {
        return try {
            val response = apiService.getMealDetails(id)
            if (response.isSuccessful) {
                response.body()?.meals?.firstOrNull()
            } else {
                Log.w("RecipeRepository", "getRecipeDetails API call failed with code: ${response.code()}")
                null
            }
        } catch (e: Exception) {
            Log.e("RecipeRepository", "Error en getRecipeDetails", e)
            null
        }
    }

    suspend fun addFavorite(meal: Meal) {
        val currentUserId = userId
        if (currentUserId == null) {
            Log.e("RecipeRepository", "No se puede guardar favorito, usuario no logueado.")
            return
        }
        Log.d("RecipeRepository", "Guardando receta ID: ${meal.id} para usuario: $currentUserId")
        try {
            firestore.collection("users").document(currentUserId)
                .collection("favorites").document(meal.id)
                .set(meal)
                .await()
            Log.d("RecipeRepository", "¡Éxito al guardar favorito!: ${meal.id}")
        } catch (e: Exception) {
            Log.e("RecipeRepository", "Error al guardar favorito en Firestore", e)
        }
    }

    suspend fun removeFavorite(mealId: String) {
        val currentUserId = userId
        if (currentUserId == null) {
            Log.e("RecipeRepository", "No se puede eliminar favorito, usuario no logueado.")
            return
        }
        Log.d("RecipeRepository", "Eliminando receta ID: $mealId para usuario: $currentUserId")
        try {
            firestore.collection("users").document(currentUserId)
                .collection("favorites").document(mealId)
                .delete()
                .await()
            Log.d("RecipeRepository", "¡Éxito al eliminar favorito!: $mealId")
        } catch (e: Exception) {
            Log.e("RecipeRepository", "Error al eliminar favorito en Firestore", e)
        }
    }

    /**
     * Obtiene una lista de los IDs de las recetas favoritas del usuario actual desde Firestore.
     * @return Un Set<String> con los IDs, o un Set vacío si hay error o no hay usuario.
     */
    suspend fun getFavoriteIds(): Set<String> {
        val currentUserId = userId
        if (currentUserId == null) {
            Log.w("RecipeRepository", "No se pueden obtener IDs favoritos, usuario no logueado.")
            return emptySet() // Return empty set if no user
        }

        return try {
            val snapshot = firestore.collection("users").document(currentUserId)
                .collection("favorites")
                .get()
                .await() // Wait for the result

            // Map documents to their IDs and convert to a Set for quick lookups
            snapshot.documents.map { it.id }.toSet()

        } catch (e: Exception) {
            Log.e("RecipeRepository", "Error al obtener IDs de favoritos", e)
            emptySet() // Return empty set on error
        }
    }
}