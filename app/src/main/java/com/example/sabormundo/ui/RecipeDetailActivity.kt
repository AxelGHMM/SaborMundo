package com.example.sabormundo.ui

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.content.res.ColorStateList // <-- ADD THIS LINE
import android.util.Log // Import Log for debugging translation
import android.view.View
import android.widget.Button
import android.widget.ImageView
import android.widget.LinearLayout // Import LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.activity.viewModels
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.lifecycle.lifecycleScope // Import lifecycleScope for coroutines
import com.bumptech.glide.Glide
import com.example.sabormundo.R
import com.example.sabormundo.data.model.Meal
import com.example.sabormundo.utils.TranslatorHelper // Import the TranslatorHelper
import com.example.sabormundo.viewmodel.HomeViewModel
import com.google.android.material.floatingactionbutton.FloatingActionButton
import com.google.firebase.auth.FirebaseAuth
import kotlinx.coroutines.launch // Import launch for coroutines

class RecipeDetailActivity : AppCompatActivity() {

    private val homeViewModel: HomeViewModel by viewModels()
    private var currentMeal: Meal? = null
    private val auth = FirebaseAuth.getInstance()

    // View References
    private lateinit var favButton: FloatingActionButton
    private lateinit var detailRecipeImage: ImageView
    private lateinit var detailRecipeName: TextView
    private lateinit var ingredientsLayoutContainer: LinearLayout
    private lateinit var detailInstructions: TextView
    private lateinit var youtubeButton: Button

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_recipe_detail)

        // Find views
        favButton = findViewById(R.id.detailFavButton)
        detailRecipeImage = findViewById(R.id.detailRecipeImage)
        detailRecipeName = findViewById(R.id.detailRecipeName)
        ingredientsLayoutContainer = findViewById(R.id.ingredientsLayoutContainer)
        detailInstructions = findViewById(R.id.detailInstructions)
        youtubeButton = findViewById(R.id.youtubeButton)

        // Get Meal ID
        val mealId = intent.getStringExtra("MEAL_ID")
        if (mealId == null) {
            Toast.makeText(this, "Error: No se encontró la receta", Toast.LENGTH_LONG).show()
            finish(); return
        }

        // Observe Recipe Details
        homeViewModel.recipeDetails.observe(this) { meal ->
            currentMeal = meal
            updateUI(meal) // Call UI update function
        }

        // Observe Favorite Status
        homeViewModel.isFavorite.observe(this) { isFav ->
            updateFavButtonAppearance(isFav)
        }

        // Fetch Recipe Details
        homeViewModel.fetchRecipeDetails(mealId)

        // Setup Favorite Button Click Listener
        favButton.setOnClickListener {
            // ... (Guest check and favorite toggle logic - no changes here) ...
            if (auth.currentUser == null) {
                showLoginPrompt()
            } else {
                currentMeal?.let { meal ->
                    if (homeViewModel.isFavorite.value == true) {
                        homeViewModel.removeRecipeFromFavorites(meal.id)
                        Toast.makeText(this, "Eliminado de favoritos", Toast.LENGTH_SHORT).show()
                    } else {
                        homeViewModel.addRecipeToFavorites(meal)
                        Toast.makeText(this, "Añadido a favoritos", Toast.LENGTH_SHORT).show()
                    }
                } ?: Toast.makeText(this, "Cargando detalles...", Toast.LENGTH_SHORT).show()
            }
        }
    }

    /**
     * Updates the screen's views with data from the fetched Meal object,
     * including attempting to translate text fields.
     */
    private fun updateUI(meal: Meal) {
        // --- Load Image (No Translation Needed) ---
        Glide.with(this).load(meal.imageUrl).centerCrop().into(detailRecipeImage)

        // --- Translate and Set Text Fields within a Coroutine ---
        lifecycleScope.launch {
            // Translate Name
            val translatedName = TranslatorHelper.translate(meal.name)
            detailRecipeName.text = translatedName ?: meal.name // Fallback to original

            // Translate Instructions
            val translatedInstructions = TranslatorHelper.translate(meal.instructions ?: "")
            detailInstructions.text = translatedInstructions ?: meal.instructions // Fallback to original

            // Translate Ingredients
            ingredientsLayoutContainer.removeAllViews() // Clear previous views
            val originalIngredients = meal.getFormattedIngredients()
            if (originalIngredients.isNotEmpty()) {
                // Attempt to translate each ingredient line
                val translatedIngredients = originalIngredients.map { line ->
                    TranslatorHelper.translate(line) ?: line // Translate, fallback to original line if fails
                }
                // Add TextViews for each (translated or original) ingredient
                translatedIngredients.forEach { addIngredientTextView(it) }
            } else {
                addIngredientTextView("No hay ingredientes listados.") // Show placeholder if none
            }
        }
        // --- End Translation Block ---

        // Setup YouTube Button (No Translation Needed)
        if (!meal.youtubeUrl.isNullOrEmpty()) {
            youtubeButton.visibility = View.VISIBLE
            youtubeButton.setOnClickListener {
                try {
                    val intent = Intent(Intent.ACTION_VIEW, Uri.parse(meal.youtubeUrl))
                    startActivity(intent)
                } catch (e: Exception) {
                    Toast.makeText(this, "No se pudo abrir el enlace de YouTube", Toast.LENGTH_SHORT).show()
                }
            }
        } else {
            youtubeButton.visibility = View.GONE
        }
    }

    /**
     * Helper function to create and add a TextView to the ingredients container.
     */
    private fun addIngredientTextView(text: String) {
        val textView = TextView(this).apply {
            this.text = text
            textSize = 16f // Example text size
            setPadding(0, dpToPx(4), 0, dpToPx(4)) // Add vertical padding
            // Optional: Set text color from theme or colors.xml
            // setTextColor(ContextCompat.getColor(context, R.color.md_theme_onSurface))
        }
        ingredientsLayoutContainer.addView(textView)
    }


    /**
     * Updates the favorite button's icon/tint based on the favorite status.
     */
    private fun updateFavButtonAppearance(isFavorite: Boolean) {
        if (isFavorite) {
            favButton.setImageResource(android.R.drawable.btn_star_big_on) // Filled star
            // Optional: Set active color tint
            favButton.imageTintList = ColorStateList.valueOf(
                ContextCompat.getColor(this, R.color.md_theme_tertiaryContainer) // Yellowish color
            )
        } else {
            favButton.setImageResource(android.R.drawable.btn_star_big_off) // Outline star
            // Optional: Set inactive color tint
            favButton.imageTintList = ColorStateList.valueOf(
                ContextCompat.getColor(this, R.color.md_theme_outline) // Gray color
            )
        }
    }

    /**
     * Shows a dialog prompting the guest user to log in or cancel.
     */
    private fun showLoginPrompt() {
        AlertDialog.Builder(this)
            .setTitle("Iniciar Sesión Requerido")
            .setMessage("Necesitas iniciar sesión o registrarte para guardar recetas favoritas.")
            .setPositiveButton("Iniciar Sesión / Registrarse") { _, _ ->
                val intent = Intent(this, LoginActivity::class.java)
                intent.flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
                startActivity(intent)
            }
            .setNegativeButton("Cancelar", null)
            .show()
    }

    /**
     * Helper function to convert DP units to Pixels.
     */
    private fun dpToPx(dp: Int): Int {
        val density = resources.displayMetrics.density
        return (dp * density).toInt()
    }
}