package com.example.sabormundo.ui

// Imports necesarios
import android.content.Intent
import android.os.Bundle
import android.util.Log // Importa Log para depuración
import android.view.*
import android.widget.ProgressBar
import android.widget.Toast
import androidx.appcompat.app.AlertDialog // Importa AlertDialog
import androidx.appcompat.widget.SearchView // Import específico para SearchView
import androidx.core.view.MenuHost
import androidx.core.view.MenuProvider
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope // Importa lifecycleScope para Coroutines
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.sabormundo.R
import com.example.sabormundo.data.model.Meal
import com.example.sabormundo.ui.adapter.RecipeAdapter
import com.example.sabormundo.utils.TranslatorHelper // Importa TranslatorHelper
import com.example.sabormundo.viewmodel.HomeViewModel
import com.google.firebase.auth.FirebaseAuth // Importa FirebaseAuth
import kotlinx.coroutines.launch // Importa launch para Coroutines

/**
 * Fragmento principal que muestra una lista de recetas (descubrir).
 * Permite buscar recetas y añadirlas a favoritos.
 * Implementa MenuProvider para añadir la barra de búsqueda a la Toolbar.
 */
class DiscoverFragment : Fragment(), RecipeAdapter.OnRecipeClickListener, MenuProvider {

    // ViewModel asociado, gestiona la lógica de datos
    private val homeViewModel: HomeViewModel by viewModels()
    private val auth = FirebaseAuth.getInstance() // Instancia para check de guest

    // Referencias a las vistas del layout
    private lateinit var progressBar: ProgressBar
    private lateinit var recipesRecyclerView: RecyclerView
    private lateinit var recipeAdapter: RecipeAdapter

    /**
     * Infla (crea) la vista del fragmento desde el archivo XML.
     */
    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View? {
        // Carga el layout definido en R.layout.fragment_discover
        return inflater.inflate(R.layout.fragment_discover, container, false)
    }

    /**
     * Se ejecuta después de que la vista ha sido creada. Ideal para configurar
     * las vistas, listeners y observadores.
     */
    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        // Vincula las vistas del layout XML a las variables del fragmento
        progressBar = view.findViewById(R.id.progressBar)
        recipesRecyclerView = view.findViewById(R.id.recipesRecyclerView)

        // Configura el RecyclerView (lista) y su adaptador
        setupRecyclerView()
        // Configura los observadores para reaccionar a cambios en el ViewModel
        setupObservers()
        // Configura el menú de la Toolbar (para añadir la barra de búsqueda)
        setupMenu()

        // Llamada inicial para cargar datos: Pide 10 recetas aleatorias al ViewModel
        homeViewModel.fetchRandomRecipes(10)
    }

    /**
     * Carga los IDs de favoritos cada vez que el fragmento se vuelve visible o se reanuda.
     */
    override fun onResume() {
        super.onResume()
        // Asegura que la lista de IDs favoritos esté actualizada al volver a esta pantalla
        // Solo carga si el usuario está logueado
        if (auth.currentUser != null) {
            homeViewModel.loadFavoriteIds()
        }
    }


    /**
     * Inicializa el RecyclerView, crea el adaptador y asigna el LayoutManager.
     */
    private fun setupRecyclerView() {
        recipeAdapter = RecipeAdapter(emptyList()) // Crea el adaptador (inicialmente vacío)
        recipeAdapter.setOnRecipeClickListener(this) // El fragmento escuchará los clics en el adaptador
        recipesRecyclerView.adapter = recipeAdapter // Asigna el adaptador al RecyclerView
        // Define cómo se mostrarán los ítems (lista vertical)
        recipesRecyclerView.layoutManager = LinearLayoutManager(requireContext())
    }

    /**
     * Configura los observadores para los LiveData del HomeViewModel.
     * Esto permite que la UI reaccione automáticamente a los cambios de datos.
     */
    private fun setupObservers() {
        // Observa el estado de carga (isLoading)
        homeViewModel.isLoading.observe(viewLifecycleOwner) { isLoading ->
            // Muestra u oculta la barra de progreso
            progressBar.visibility = if (isLoading) View.VISIBLE else View.GONE
        }

        // Observa la lista ORIGINAL de recetas (con nombres en inglés)
        homeViewModel.originalRecipes.observe(viewLifecycleOwner) { recipes ->
            // Cuando la lista de recetas cambie, actualiza el adaptador
            // pasando también el conjunto actual de IDs favoritos y nombres traducidos.
            val currentFavoriteIds = homeViewModel.favoriteIds.value ?: emptySet()
            val currentTranslatedNames = homeViewModel.translatedNames.value ?: emptyMap()
            recipeAdapter.updateData(recipes, currentFavoriteIds, currentTranslatedNames)
        }

        // Observa el MAPA de nombres traducidos
        homeViewModel.translatedNames.observe(viewLifecycleOwner) { translatedNames ->
            // Cuando las traducciones estén listas (o cambien), actualiza el adaptador
            // usando la lista de recetas actual y los IDs favoritos actuales.
            val currentRecipes = homeViewModel.originalRecipes.value ?: emptyList()
            val currentFavoriteIds = homeViewModel.favoriteIds.value ?: emptySet()
            recipeAdapter.updateData(currentRecipes, currentFavoriteIds, translatedNames)
        }

        // Observa los cambios en los IDs favoritos
        homeViewModel.favoriteIds.observe(viewLifecycleOwner) { favoriteIds ->
            // Cuando el conjunto de IDs favoritos cambie (ej. al añadir/quitar uno),
            // vuelve a actualizar el adaptador para mostrar/ocultar los indicadores.
            val currentRecipes = homeViewModel.originalRecipes.value ?: emptyList()
            val currentTranslatedNames = homeViewModel.translatedNames.value ?: emptyMap()
            recipeAdapter.updateData(currentRecipes, favoriteIds, currentTranslatedNames)
        }
    }

    /**
     * Registra este fragmento como proveedor del menú para la Toolbar de la Activity.
     */
    private fun setupMenu() {
        val menuHost: MenuHost = requireActivity() // Obtiene la Activity contenedora
        // Añade este fragmento como proveedor del menú, asociado al ciclo de vida del fragmento
        menuHost.addMenuProvider(this, viewLifecycleOwner, Lifecycle.State.RESUMED)
    }

    // --- Implementación de la interfaz MenuProvider ---

    /**
     * Se llama cuando se necesita crear el menú de opciones en la Toolbar.
     */
    override fun onCreateMenu(menu: Menu, menuInflater: MenuInflater) {
        // Infla el menú definido en R.menu.discover_menu (que contiene la SearchView)
        menuInflater.inflate(R.menu.discover_menu, menu)

        // Obtiene el ítem de menú que contiene la SearchView
        val searchItem = menu.findItem(R.id.action_search)
        // Obtiene la SearchView desde el ítem de menú (usa 'as?' por seguridad)
        val searchView = searchItem.actionView as? SearchView

        // Si no se encuentra la SearchView, registra un error y sale
        if (searchView == null) {
            Log.e("DiscoverFragment", "SearchView no encontrado en el menú")
            return
        }

        searchView.queryHint = "Buscar receta (en español)..." // Texto de ayuda actualizado

        // Configura el listener para reaccionar a las búsquedas del usuario
        searchView.setOnQueryTextListener(object : SearchView.OnQueryTextListener {
            /**
             * Se llama cuando el usuario presiona Enter o el botón de buscar.
             * Traduce la consulta a inglés antes de buscar.
             */
            override fun onQueryTextSubmit(query: String?): Boolean {
                if (!query.isNullOrBlank()) { // Si la búsqueda no está vacía
                    searchView.clearFocus() // Oculta el teclado
                    searchItem.collapseActionView() // Cierra la barra de búsqueda

                    // Lanza una corrutina para traducir y luego buscar
                    viewLifecycleOwner.lifecycleScope.launch {
                        // homeViewModel.isLoading.postValue(true) // <-- CORRECCIÓN 1: Línea eliminada
                        Log.d("DiscoverFragment", "Traduciendo búsqueda: '$query'")
                        val englishQuery = TranslatorHelper.translateSpanishToEnglish(query)

                        if (englishQuery.isNullOrBlank()) {
                            // Si falla la traducción, busca con el original
                            Log.w("DiscoverFragment", "Traducción de búsqueda falló, usando original: '$query'")
                            homeViewModel.searchRecipes(query)
                        } else {
                            // Si la traducción funciona, busca con el resultado
                            Log.d("DiscoverFragment", "Buscando en inglés: '$englishQuery'")
                            homeViewModel.searchRecipes(englishQuery)
                        }
                        // isLoading se pondrá en false dentro de searchRecipes
                    }
                }
                return true // Indica que la acción fue manejada
            }

            /**
             * Se llama cada vez que el texto en la barra de búsqueda cambia.
             */
            override fun onQueryTextChange(newText: String?): Boolean {
                return false // No manejamos cambios en tiempo real
            }
        })
    }

    /**
     * Se llama cuando se selecciona un ítem del menú (aparte de la SearchView).
     */
    override fun onMenuItemSelected(menuItem: MenuItem): Boolean {
        // Devuelve 'true' si el clic fue manejado, 'false' en caso contrario
        return when (menuItem.itemId) {
            R.id.action_search -> true // La búsqueda ya se maneja con onQueryTextSubmit
            else -> false // No maneja otros ítems de menú
        }
    }

    // --- Implementación de la interfaz RecipeAdapter.OnRecipeClickListener ---

    /**
     * Se llama cuando el usuario toca el panel (tarjeta) de una receta en la lista.
     */
    override fun onRecipeClick(meal: Meal) {
        // Crea un Intent para abrir RecipeDetailActivity
        val intent = Intent(requireContext(), RecipeDetailActivity::class.java).apply {
            // Pasa el ID de la receta seleccionada a la nueva actividad
            putExtra("MEAL_ID", meal.id)
        }
        startActivity(intent) // Inicia la actividad de detalle
    }

    /**
     * Se llama si hubiera un botón de favorito específico en cada tarjeta de receta.
     * Maneja el toggle de favorito directamente desde la lista.
     *
     * // <-- CORRECCIÓN 2: Se eliminó 'override'.
     *
     * NOTA: Para que esto funcione, debes ir a tu archivo `RecipeAdapter.kt`
     * y añadir `fun onFavoriteClick(meal: Meal)` a la interfaz `OnRecipeClickListener`.
     * Después de hacer eso, puedes volver a poner `override` aquí.
     */
    override fun onFavoriteClick(meal: Meal) {
        // Verifica si el usuario está logueado
        if (auth.currentUser == null) {
            // Si es invitado, muestra el diálogo para iniciar sesión
            showLoginPromptInFragment()
        } else {
            // Si está logueado, realiza la acción de añadir/quitar
            val isCurrentlyFavorite = homeViewModel.favoriteIds.value?.contains(meal.id) == true
            if (isCurrentlyFavorite) {
                homeViewModel.removeRecipeFromFavorites(meal.id)
                Toast.makeText(requireContext(), "${meal.name} eliminado de favoritos", Toast.LENGTH_SHORT).show()
            } else {
                homeViewModel.addRecipeToFavorites(meal)
                Toast.makeText(requireContext(), "${meal.name} añadido a favoritos", Toast.LENGTH_SHORT).show()
            }
        }
    }

    /**
     * Muestra un diálogo para pedir al usuario invitado que inicie sesión.
     */
    private fun showLoginPromptInFragment() {
        AlertDialog.Builder(requireContext())
            .setTitle("Iniciar Sesión Requerido")
            .setMessage("Necesitas iniciar sesión para gestionar favoritos.")
            .setPositiveButton("Iniciar Sesión / Registrarse") { _, _ ->
                val intent = Intent(requireContext(), LoginActivity::class.java)
                intent.flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
                startActivity(intent)
            }
            .setNegativeButton("Cancelar", null)
            .show()
    }
}