package com.example.sabormundo.ui

import android.content.Intent
import android.os.Bundle
import android.util.Log // Importa Log
import android.widget.Button
import android.widget.TextView
import android.widget.Toast
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import com.example.sabormundo.MainActivity
import com.example.sabormundo.R
import com.example.sabormundo.viewmodel.AuthViewModel
import com.google.android.material.textfield.TextInputEditText
import com.google.firebase.auth.FirebaseAuth // <-- AÑADE ESTA LÍNEA

class LoginActivity : AppCompatActivity() {

    private val authViewModel: AuthViewModel by viewModels()
    private lateinit var emailEditText: TextInputEditText
    private lateinit var passwordEditText: TextInputEditText

    private lateinit var auth: FirebaseAuth // <-- AÑADE ESTA LÍNEA

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_login)

        // Inicializa Firebase Auth
        auth = FirebaseAuth.getInstance() // <-- AÑADE ESTA LÍNEA

        emailEditText = findViewById(R.id.emailEditText)
        passwordEditText = findViewById(R.id.passwordEditText)
        val loginBtn = findViewById<Button>(R.id.loginButton)
        val registerBtn = findViewById<Button>(R.id.registerButton)
        val guestBtn = findViewById<TextView>(R.id.guestButton)

        // Login Button Listener
        loginBtn.setOnClickListener {
            val email = emailEditText.text.toString().trim()
            val pass = passwordEditText.text.toString()

            if (email.isEmpty() || pass.isEmpty()) {
                Toast.makeText(this, "Por favor, llena todos los campos", Toast.LENGTH_SHORT).show()
            } else {
                authViewModel.login(email, pass)
            }
        }

        // Register Button Listener
        registerBtn.setOnClickListener {
            startActivity(Intent(this, RegisterActivity::class.java))
        }

        // Guest Button Listener (CORREGIDO)
        guestBtn.setOnClickListener {
            // ¡IMPORTANTE! Cierra cualquier sesión anterior
            auth.signOut() // <-- AÑADE ESTA LÍNEA

            // Navega a MainActivity como invitado
            Log.d("LoginActivity", "Entrando como invitado...")
            goToMainActivity() // <-- USA LA NUEVA FUNCIÓN
        }

        // Observe ViewModel results for login
        authViewModel.userLiveData.observe(this) { user ->
            if (user != null) {
                // Login exitoso
                Log.d("LoginActivity", "Login exitoso para: ${user.email}")
                goToMainActivity() // <-- USA LA NUEVA FUNCIÓN
            }
        }

        // Observe ViewModel results for errors
        authViewModel.errorLiveData.observe(this) { error ->
            Toast.makeText(this, error, Toast.LENGTH_LONG).show()
        }
    }

    // --- AÑADE ESTE MÉTODO COMPLETO ---
    /**
     * Se llama cuando la actividad está a punto de volverse visible.
     * Aquí es donde comprobamos si el usuario YA tiene una sesión activa.
     */
    override fun onStart() {
        super.onStart()

        val currentUser = auth.currentUser
        if (currentUser != null) {
            // ¡El usuario ya está logueado!
            // Omite esta pantalla y ve directo a MainActivity
            Log.d("LoginActivity", "Usuario ya logueado: ${currentUser.email}. Omitiendo login.")
            goToMainActivity()
        } else {
            // No hay usuario, quédate en la pantalla de login.
            Log.d("LoginActivity", "No hay usuario, esperando inicio de sesión o invitado.")
        }
    }

    // --- AÑADE ESTA FUNCIÓN ---
    /**
     * Navega a MainActivity y cierra LoginActivity.
     */
    private fun goToMainActivity() {
        val intent = Intent(this, MainActivity::class.java)
        // Estas 'flags' limpian el historial para que el usuario no pueda
        // presionar "atrás" y volver a esta pantalla de login.
        intent.flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
        startActivity(intent)
        finish() // Cierra LoginActivity
    }
}