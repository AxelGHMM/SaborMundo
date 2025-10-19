// Archivo: RetrofitClient.kt
package com.example.sabormundo.network
import com.example.sabormundo.network.TheMealDbApiService
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory

object RetrofitClient {

    // URL base de la API TheMealDB
    private const val BASE_URL = "https://www.themealdb.com/"

    // Creamos un interceptor para poder ver en el Logcat las peticiones y respuestas.
    // Es muy útil para depurar (debugging).
    private val loggingInterceptor = HttpLoggingInterceptor().apply {
        level = HttpLoggingInterceptor.Level.BODY
    }

    // Cliente OkHttp que usará el interceptor
    private val client = OkHttpClient.Builder()
        .addInterceptor(loggingInterceptor)
        .build()

    // Instancia de Retrofit configurada
    private val retrofit by lazy {
        Retrofit.Builder()
            .baseUrl(BASE_URL)
            .client(client)
            .addConverterFactory(GsonConverterFactory.create()) // Usa Gson para convertir JSON
            .build()
    }

    // Objeto que nos da acceso a la implementación de la interfaz de la API
    val apiService: TheMealDbApiService by lazy {
        retrofit.create(TheMealDbApiService::class.java)
    }
}