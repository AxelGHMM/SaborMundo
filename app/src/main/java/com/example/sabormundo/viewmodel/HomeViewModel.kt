package com.example.sabormundo.viewmodel

import android.util.Log
import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.sabormundo.data.RecipeRepository
import com.example.sabormundo.data.model.Meal
import com.example.sabormundo.utils.TranslatorHelper // Import Helper
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.async // Import async
import kotlinx.coroutines.awaitAll // Import awaitAll
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await

class HomeViewModel : ViewModel() {

    // Instancia del Repositorio para interactuar con los datos
    private val repository = RecipeRepository()
    private val firestore = FirebaseFirestore.getInstance()
    private val auth = FirebaseAuth.getInstance()

    // --- LiveData ---
    // Lista original de recetas (para Discover)
    private val _originalRecipes = MutableLiveData<List<Meal>>(emptyList())
    val originalRecipes: LiveData<List<Meal>> get() = _originalRecipes

    // Mapa de ID -> Nombre Traducido (para Discover)
    private val _translatedNames = MutableLiveData<Map<String, String>>(emptyMap())
    val translatedNames: LiveData<Map<String, String>> get() = _translatedNames

    // Detalles de una receta específica (para Detail)
    private val _recipeDetails = MutableLiveData<Meal>()
    val recipeDetails: LiveData<Meal> get() = _recipeDetails

    // Estado de carga
    private val _isLoading = MutableLiveData<Boolean>()
    val isLoading: LiveData<Boolean> get() = _isLoading

    // Estado de favorito (para Detail)
    private val _isFavorite = MutableLiveData<Boolean>()
    val isFavorite: LiveData<Boolean> get() = _isFavorite

    // IDs de recetas favoritas (para Discover y Detail)
    private val _favoriteIds = MutableLiveData<Set<String>>(emptySet())
    val favoriteIds: LiveData<Set<String>> get() = _favoriteIds

    /**
     * Carga los IDs de las recetas favoritas al iniciar el ViewModel.
     */
    init {
        loadFavoriteIds()
    }

    /**
     * Busca recetas por nombre (en inglés) usando el repositorio.
     * Actualiza la lista original y luego intenta traducir los nombres.
     */
    fun searchRecipes(query: String) {
        viewModelScope.launch {
            _isLoading.value = true
            Log.d("HomeViewModel", "Buscando recetas API para: $query")
            val result = repository.searchRecipes(query)
            val recipes = result ?: emptyList()
            _originalRecipes.value = recipes // Guarda la lista original primero
            _isLoading.value = false // Termina el loading principal aquí

            // Inicia la traducción en segundo plano
            translateRecipeNames(recipes)
        }
    }

    /**
     * Obtiene un número específico de recetas aleatorias.
     * Actualiza la lista original y luego intenta traducir los nombres.
     */
    fun fetchRandomRecipes(count: Int) {
        viewModelScope.launch {
            _isLoading.value = true
            Log.d("HomeViewModel", "Buscando $count recetas aleatorias")
            val randomRecipes = mutableListOf<Meal>()
            try {
                repeat(count) {
                    val meal = repository.getRandomRecipe()
                    if (meal != null) {
                        randomRecipes.add(meal)
                    }
                }
                _originalRecipes.value = randomRecipes // Guarda la lista original
                Log.d("HomeViewModel", "Se obtuvieron ${randomRecipes.size} recetas aleatorias")
            } catch (e: Exception) {
                Log.e("HomeViewModel", "Error al buscar recetas aleatorias", e)
                _originalRecipes.value = emptyList()
            } finally {
                _isLoading.value = false // Termina el loading principal
            }
            // Inicia la traducción en segundo plano
            translateRecipeNames(randomRecipes)
        }
    }

    /**
     * Traduce los nombres de una lista de recetas usando TranslatorHelper.
     * Actualiza el LiveData _translatedNames.
     */
    private fun translateRecipeNames(recipes: List<Meal>) {
        if (recipes.isEmpty()) {
            _translatedNames.value = emptyMap() // Limpia el mapa si no hay recetas
            return
        }
        viewModelScope.launch {
            Log.d("HomeViewModel", "Traduciendo ${recipes.size} nombres...")
            val translationMap = mutableMapOf<String, String>()
            // Usar async para lanzar traducciones en paralelo (puede ser más rápido)
            val translationJobs = recipes.map { meal ->
                async { // Lanza cada traducción en su propia corrutina
                    val translated = TranslatorHelper.translate(meal.name)
                    if (translated != null) {
                        // Sincroniza el acceso al mapa si usas async
                        synchronized(translationMap) {
                            translationMap[meal.id] = translated
                        }
                    }
                }
            }
            translationJobs.awaitAll() // Espera a que todas las corrutinas de traducción terminen
            // Usa postValue si esta corrutina pudiera ejecutarse fuera del hilo principal
            // (aunque viewModelScope suele usar Dispatchers.Main.immediate)
            _translatedNames.postValue(translationMap)
            Log.d("HomeViewModel", "Traducción de nombres completa (${translationMap.size} traducidos).")
        }
    }

    /**
     * Obtiene los detalles completos de una receta por su ID y comprueba su estado de favorito.
     * Actualiza los LiveData _recipeDetails y _isFavorite.
     */
    fun fetchRecipeDetails(id: String) {
        viewModelScope.launch {
            _isLoading.value = true
            Log.d("HomeViewModel", "Buscando detalles para la receta ID: $id")
            val result = repository.getRecipeDetails(id)
            if (result != null) {
                _recipeDetails.value = result!!
                // Comprueba estado de favorito usando el set local de IDs
                _isFavorite.value = _favoriteIds.value?.contains(id) ?: false
            } else {
                Log.w("HomeViewModel", "No se encontraron detalles para la receta ID: $id")
                _isFavorite.value = false // No puede ser favorito si no se encontró
            }
            _isLoading.value = false
        }
    }

    /**
     * Carga los IDs de las recetas favoritas desde el repositorio.
     * Actualiza el LiveData _favoriteIds.
     */
    fun loadFavoriteIds() {
        if (auth.currentUser != null) {
            viewModelScope.launch {
                Log.d("HomeViewModel", "Cargando IDs de favoritos...")
                val ids = repository.getFavoriteIds()
                _favoriteIds.value = ids
                Log.d("HomeViewModel", "IDs de favoritos cargados: ${ids.size}")
            }
        } else {
            _favoriteIds.value = emptySet() // Limpia si no hay usuario
            Log.d("HomeViewModel", "Usuario no logueado, limpiando IDs favoritos.")
        }
    }

    /**
     * Llama al repositorio para guardar una receta en favoritos.
     * Actualiza _favoriteIds y _isFavorite localmente para respuesta rápida.
     */
    fun addRecipeToFavorites(meal: Meal) {
        Log.d("HomeViewModel", "Solicitando guardar en favoritos: ${meal.name}")
        viewModelScope.launch {
            repository.addFavorite(meal)
            // Actualiza el set local inmediatamente
            val currentIds = _favoriteIds.value ?: emptySet()
            _favoriteIds.value = currentIds + meal.id
            // Si estamos viendo los detalles de esta receta, marca como favorito
            if (_recipeDetails.value?.id == meal.id) {
                _isFavorite.value = true
            }
        }
    }

    /**
     * Llama al repositorio para eliminar una receta de favoritos.
     * Actualiza _favoriteIds y _isFavorite localmente para respuesta rápida.
     */
    fun removeRecipeFromFavorites(mealId: String) {
        Log.d("HomeViewModel", "Solicitando eliminar de favoritos: $mealId")
        viewModelScope.launch {
            repository.removeFavorite(mealId)
            // Actualiza el set local inmediatamente
            val currentIds = _favoriteIds.value ?: emptySet()
            _favoriteIds.value = currentIds - mealId
            // Si estamos viendo los detalles de esta receta, marca como no favorito
            if (_recipeDetails.value?.id == mealId) {
                _isFavorite.value = false
            }
        }
    }
}