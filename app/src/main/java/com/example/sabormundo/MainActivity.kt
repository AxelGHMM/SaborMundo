package com.example.sabormundo

import android.content.Intent // <-- ESTE IMPORT YA NO SE USA
import android.os.Bundle
import android.util.Log
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import androidx.navigation.fragment.NavHostFragment
import androidx.navigation.ui.setupWithNavController
import com.example.sabormundo.ui.LoginActivity // <-- ESTE IMPORT YA NO SE USA
import com.example.sabormundo.utils.TranslatorHelper
import com.google.android.material.appbar.MaterialToolbar
import com.google.android.material.bottomnavigation.BottomNavigationView
import com.google.firebase.auth.FirebaseAuth // <-- ESTE IMPORT YA NO SE USA
import kotlinx.coroutines.launch

class MainActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // --- ELIMINA ESTE BLOQUE COMPLETO ---
        // if (FirebaseAuth.getInstance().currentUser == null) {
        //     Log.d("MainActivity", "No user logged in, redirecting to LoginActivity.")
        //     startActivity(Intent(this, LoginActivity::class.java))
        //     finish()
        //     return
        // }
        // --- FIN DEL BLOQUE ELIMINADO ---


        // --- SET LAYOUT ---
        // Esto ahora es lo primero que se ejecuta
        setContentView(R.layout.activity_main)

        // --- TOOLBAR SETUP ---
        val toolbar = findViewById<MaterialToolbar>(R.id.toolbar)
        setSupportActionBar(toolbar)

        // --- NAVIGATION SETUP ---
        val navHostFragment = supportFragmentManager
            .findFragmentById(R.id.nav_host_fragment) as NavHostFragment
        val navController = navHostFragment.navController
        val bottomNav = findViewById<BottomNavigationView>(R.id.bottom_navigation)
        bottomNav.setupWithNavController(navController)

        // ... (El resto de tu código de TranslatorHelper se queda igual) ...

        Log.d("MainActivity", "Initializing TranslatorHelper...")
        lifecycleScope.launch {
            try {
                val success = TranslatorHelper.initialize()
                if (success) {
                    Log.d("MainActivity", "Translator initialized successfully.")
                } else {
                    Log.w("MainActivity", "Translator initialization failed but continuing.")
                    Toast.makeText(
                        this@MainActivity,
                        "No se pudo descargar el modelo de traducción. La traducción puede fallar.",
                        Toast.LENGTH_LONG
                    ).show()
                }
            } catch (e: Exception) {
                Log.e("MainActivity", "Exception during Translator initialization", e)
                Toast.makeText(
                    this@MainActivity,
                    "Error al inicializar traductor: ${e.message}",
                    Toast.LENGTH_LONG
                ).show()
            }
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        Log.d("MainActivity", "Closing TranslatorHelper.")
        TranslatorHelper.close()
    }
}