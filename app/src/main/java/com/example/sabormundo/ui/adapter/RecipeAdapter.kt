package com.example.sabormundo.ui.adapter

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.bumptech.glide.Glide
import com.bumptech.glide.load.resource.drawable.DrawableTransitionOptions // Import for transition
import com.example.sabormundo.R
import com.example.sabormundo.data.model.Meal

class RecipeAdapter(private var recipes: List<Meal>) : RecyclerView.Adapter<RecipeAdapter.RecipeViewHolder>() {

    interface OnRecipeClickListener {
        fun onRecipeClick(meal: Meal)
        fun onFavoriteClick(meal: Meal) // <-- CAMBIO 1: Línea descomentada
    }

    private var listener: OnRecipeClickListener? = null
    private var favoriteIds: Set<String> = emptySet()
    private var translatedNames: Map<String, String> = emptyMap() // Map to hold translations

    fun setOnRecipeClickListener(listener: OnRecipeClickListener) {
        this.listener = listener
    }

    /**
     * Updates all data sources for the adapter.
     * @param newRecipes The list of Meal objects.
     * @param newFavoriteIds The set of favorite recipe IDs.
     * @param newTranslatedNames A map of Meal ID to translated name.
     */
    fun updateData(newRecipes: List<Meal>, newFavoriteIds: Set<String>, newTranslatedNames: Map<String, String>) {
        recipes = newRecipes
        favoriteIds = newFavoriteIds
        translatedNames = newTranslatedNames
        // Consider using DiffUtil here for better performance, especially with translations updating
        notifyDataSetChanged()
    }

    class RecipeViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        val recipeName: TextView = itemView.findViewById(R.id.recipeNameTextView)
        val recipeImage: ImageView = itemView.findViewById(R.id.recipeImageView)
        val favoriteIndicator: ImageView = itemView.findViewById(R.id.favoriteIndicatorImageView) // Favorite star indicator
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): RecipeViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.recipe_item, parent, false)
        return RecipeViewHolder(view)
    }

    override fun onBindViewHolder(holder: RecipeViewHolder, position: Int) {
        val recipe = recipes[position]

        // Use translated name if available, otherwise use original
        val displayName = translatedNames[recipe.id] ?: recipe.name
        holder.recipeName.text = displayName

        // Load image with Glide, placeholder, error, and transition
        Glide.with(holder.itemView.context)
            .load(recipe.imageUrl)
            .centerCrop()
            .placeholder(R.drawable.placeholder_image) // Use your placeholder
            .error(R.drawable.placeholder_image)       // Use your placeholder
            .transition(DrawableTransitionOptions.withCrossFade()) // Fade-in effect
            .into(holder.recipeImage)

        // Show or hide the favorite indicator star
        holder.favoriteIndicator.visibility = if (favoriteIds.contains(recipe.id)) View.VISIBLE else View.GONE

        // Set click listener for the entire card to open details
        holder.itemView.setOnClickListener {
            listener?.onRecipeClick(recipe)
        }

        // <-- CAMBIO 2: Añadido el listener para el botón de favorito (la estrella)
        // Esto hace que la estrella sea "clicable" y llame a la función del fragmento.
        holder.favoriteIndicator.setOnClickListener {
            listener?.onFavoriteClick(recipe)
        }
    }

    override fun getItemCount() = recipes.size

    // Removed the old updateRecipes function
}