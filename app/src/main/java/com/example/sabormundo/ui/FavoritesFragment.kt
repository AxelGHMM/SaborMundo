package com.example.sabormundo.ui

import android.content.Intent
import android.os.Bundle
import android.view.LayoutInflater
import androidx.appcompat.app.AlertDialog // Importa AlertDialog
import android.view.View
import android.view.ViewGroup
import android.widget.Button // Import Button if adding one
import android.widget.TextView // Import TextView for prompt
import android.widget.Toast
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.sabormundo.R
import com.example.sabormundo.data.model.Meal
import com.example.sabormundo.ui.adapter.RecipeAdapter
import com.example.sabormundo.viewmodel.ProfileViewModel
import com.google.firebase.auth.FirebaseAuth // Import FirebaseAuth

class FavoritesFragment : Fragment(), RecipeAdapter.OnRecipeClickListener {

    private val profileViewModel: ProfileViewModel by viewModels()
    private lateinit var favoritesRecyclerView: RecyclerView
    private lateinit var recipeAdapter: RecipeAdapter
    private val auth = FirebaseAuth.getInstance() // Get Auth instance

    // Views for guest prompt
    private lateinit var loginPromptContainer: ViewGroup // Use a ViewGroup to show/hide multiple views
    // private lateinit var loginPromptButton: Button // Optional button

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View? {
        // Inflate the layout for this fragment
        return inflater.inflate(R.layout.fragment_favorites, container, false)
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        favoritesRecyclerView = view.findViewById(R.id.favoritesRecyclerView)
        loginPromptContainer = view.findViewById(R.id.loginPromptContainer) // Find the container
        // loginPromptButton = view.findViewById(R.id.loginPromptButton) // Find the optional button

        // Check login status to decide what to show
        if (auth.currentUser == null) {
            // GUEST MODE
            favoritesRecyclerView.visibility = View.GONE // Hide the list
            loginPromptContainer.visibility = View.VISIBLE // Show the prompt message/button

            // Optional: Setup button to go to LoginActivity
            // loginPromptButton.setOnClickListener {
            //    val intent = Intent(requireContext(), LoginActivity::class.java)
            //    intent.flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
            //    startActivity(intent)
            // }

        } else {
            // LOGGED IN MODE
            favoritesRecyclerView.visibility = View.VISIBLE // Show the list
            loginPromptContainer.visibility = View.GONE // Hide the prompt

            setupRecyclerView()
            setupObservers() // Setup observers only if logged in
        }
    }

    override fun onResume() {
        super.onResume()
        // Fetch favorites ONLY if the user is logged in
        if (auth.currentUser != null) {
            profileViewModel.fetchFavorites()
        }
    }

    private fun setupRecyclerView() {
        recipeAdapter = RecipeAdapter(emptyList())
        recipeAdapter.setOnRecipeClickListener(this)
        favoritesRecyclerView.adapter = recipeAdapter
        favoritesRecyclerView.layoutManager = LinearLayoutManager(requireContext())
    }

    // This should only be called if the user is logged in
    private fun setupObservers() {
        profileViewModel.favoritesLiveData.observe(viewLifecycleOwner) { meals ->
            // --- INICIO DE LA CORRECCIÓN ---

            // 1. El nombre de la función es 'updateData', no 'updateRecipes'.
            // 2. 'updateData' espera 3 argumentos:

            // Argumento 1: La lista de recetas (la tienes: 'meals')

            // Argumento 2: Un Set<String> de IDs favoritos.
            // Como esta es la lista de favoritos, podemos crear el Set a partir de la lista 'meals'.
            val favoriteIds = meals.map { it.id }.toSet()

            // Argumento 3: Un Map<String, String> de traducciones.
            // Aquí no tenemos traducciones, así que pasamos un mapa vacío.
            val translations = emptyMap<String, String>()

            // Llamamos a la función correcta con los 3 argumentos
            recipeAdapter.updateData(meals, favoriteIds, translations)

            // --- FIN DE LA CORRECCIÓN ---
        }
    }

    override fun onRecipeClick(meal: Meal) {
        // Navigate to RecipeDetailActivity (works for guests and logged-in users)
        val intent = Intent(requireContext(), RecipeDetailActivity::class.java).apply {
            putExtra("MEAL_ID", meal.id)
        }
        startActivity(intent)
    }

    // NOTA: Esto solo funcionará si descomentaste 'onFavoriteClick'
    // en la interfaz de tu RecipeAdapter.kt, como te dije antes.
    override fun onFavoriteClick(meal: Meal) {
        // This button might not exist on the favorites list card, but if it did:
        if (auth.currentUser != null) {
            // TODO: Implement remove favorite logic in ProfileViewModel
            // profileViewModel.removeFavorite(meal.id) // Assuming function exists
            Toast.makeText(requireContext(), "Quitar de favoritos", Toast.LENGTH_SHORT).show()
        } else {
            // Should not happen if button isn't shown for guests, but good failsafe
            showLoginPromptInFragment()
        }
    }

    // Helper to show login prompt from Fragment (similar to Activity version)
    private fun showLoginPromptInFragment() {
        AlertDialog.Builder(requireContext())
            .setTitle("Iniciar Sesión Requerido")
            .setMessage("Necesitas iniciar sesión o registrarte para gestionar favoritos.")
            .setPositiveButton("Iniciar Sesión / Registrarse") { _, _ ->
                val intent = Intent(requireContext(), LoginActivity::class.java)
                intent.flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
                startActivity(intent)
            }
            .setNegativeButton("Cancelar", null)
            .show()
    }
}