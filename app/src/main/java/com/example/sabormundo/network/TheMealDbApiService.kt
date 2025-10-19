package com.example.sabormundo.network // <-- CORREGIDO

import com.example.sabormundo.data.model.MealsResponse // <-- CORREGIDO
import retrofit2.Response
import retrofit2.http.GET
import retrofit2.http.Query

interface TheMealDbApiService {

    // Buscar recetas por nombre [cite: 67]
    @GET("api/json/v1/1/search.php")
    suspend fun searchByName(@Query("s") query: String): Response<MealsResponse>

    // Obtener una receta aleatoria [cite: 69]
    @GET("api/json/v1/1/random.php")
    suspend fun getRandomMeal(): Response<MealsResponse>

    // Obtener los detalles completos de una receta por su ID [cite: 68]
    @GET("api/json/v1/1/lookup.php")
    suspend fun getMealDetails(@Query("i") id: String): Response<MealsResponse>

    // Puedes añadir más endpoints aquí, como la lista de categorías, etc. [cite: 66]
}